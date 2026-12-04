package com.cleartune.core.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.cleartune.core.model.PlaybackMode
import com.cleartune.core.model.Song
import com.cleartune.core.model.musicQueue
import com.google.common.util.concurrent.ListenableFuture
import java.net.URI as JavaUri
import java.util.concurrent.Executor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

enum class PlaybackStatus { IDLE, BUFFERING, READY, PLAYING, PAUSED, ENDED, ERROR }

data class PlayerUiState(
    val connected: Boolean = false,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val bufferedPositionMs: Long = 0,
    val mode: PlaybackMode = PlaybackMode.SEQUENTIAL,
    val errorMessage: String? = null,
    val sourceUri: String? = null,
)

@OptIn(markerClass = [UnstableApi::class])
class PlayerConnection(context: Context) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val mainExecutor = Executor { command -> handler.post(command) }
    private val controllerFuture: ListenableFuture<MediaController>
    private var controller: MediaController? = null
    private var songMap: Map<String, Song> = emptyMap()
    private var sourceUris: Map<String, String> = emptyMap()
    private var mode: PlaybackMode = PlaybackMode.SEQUENTIAL
    private var pendingQueue: PendingQueue? = null
    private val queueUndoSnapshots = LinkedHashMap<Long, QueueUndoSnapshot>()
    private var nextQueueUndoToken = 1L
    private var released = false
    private data class VersionSwitch(
        val index: Int, val previous: MediaItem, val nextId: String, val position: Long,
        val onFailure: () -> Unit,
    )
    private var switching: VersionSwitch? = null
    // Media3 can retain the previous source's error while a replacement queue is idle.
    private var deferredQueueError: androidx.media3.common.PlaybackException? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            switching?.let { pending ->
                if (player.currentMediaItemIndex != pending.index || player.currentMediaItem?.mediaId != pending.nextId ||
                    (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) && player.playbackState == Player.STATE_READY)) {
                    switching = null
                }
            }
            publish(player)
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            val pending = switching
            switching = null
            val player = controller
            if (pending != null && player != null && player.currentMediaItemIndex == pending.index &&
                player.currentMediaItem?.mediaId == pending.nextId) {
                player.replaceMediaItem(pending.index, pending.previous)
                player.seekTo(pending.index, pending.position)
                player.prepare()
                pending.onFailure()
                return
            }
            deferredQueueError = null
            _state.value = _state.value.copy(
                status = PlaybackStatus.ERROR,
                errorMessage = playbackErrorMessage(error.errorCode),
            )
        }
    }

    private val progressTicker = object : Runnable {
        override fun run() {
            controller?.let(::publish)
            handler.postDelayed(this, 500)
        }
    }

    init {
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture.addListener(
            {
                if (released) return@addListener
                runCatching { controllerFuture.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(listener)
                    applyMode(mediaController, mode)
                    pendingQueue?.let { pending ->
                        pendingQueue = null
                        setQueue(
                            pending.songs,
                            pending.startIndex,
                            pending.streamUrls,
                            pending.artworkUrls,
                            pending.positionMs,
                            pending.playWhenReady,
                        )
                    }
                    publish(mediaController)
                    handler.post(progressTicker)
                }.onFailure {
                    _state.value = _state.value.copy(
                        status = PlaybackStatus.ERROR,
                        errorMessage = "无法连接后台播放服务",
                    )
                }
            },
            mainExecutor,
        )
    }

    fun setQueue(
        songs: List<Song>,
        startIndex: Int,
        streamUrls: Map<String, String>,
        artworkUrls: Map<String, String> = emptyMap(),
        positionMs: Long = 0,
        playWhenReady: Boolean = true,
    ) {
        if (songs.isEmpty() || songs.any { it.musicQueue != songs.first().musicQueue }) return
        queueUndoSnapshots.clear()
        switching = null
        if (controller == null) {
            pendingQueue = PendingQueue(
                songs,
                startIndex,
                streamUrls,
                artworkUrls,
                positionMs,
                playWhenReady,
            )
            return
        }
        sourceUris = streamUrls.toMap()
        songMap = songs.associateBy(Song::id)
        val replayGainQueue = ReplayGainMetadata.queueValues(songs)
        val items = songs.mapNotNull { song ->
            val stream = streamUrls[song.id] ?: return@mapNotNull null
            MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(stream)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artistName)
                        .setAlbumTitle(song.albumName)
                        .setArtworkUri(artworkUrls[song.id]?.let(Uri::parse))
                        .setExtras(
                            ReplayGainMetadata.extras(song, replayGainQueue).apply {
                                SessionSongMetadata.write(this, song)
                            },
                        )
                        .build(),
                )
                .apply {
                    if (song.isRadio) setCustomCacheKey("cleartune:radio:${song.id}")
                    else playbackCacheKey(song.id, stream)?.let(::setCustomCacheKey)
                }
                .build()
        }
        if (items.isEmpty()) return
        controller?.apply {
            PlaybackService.cancelForcedNext()
            deferredQueueError = if (!playWhenReady) playerError else null
            // Restoring a queue must not open the audio source until playback is requested.
            // Stop an already prepared source too, e.g. when a newer server queue replaces it.
            if (!playWhenReady) {
                pause()
                stop()
            }
            setMediaItems(items, startIndex.coerceIn(items.indices), positionMs.coerceAtLeast(0))
            applyMode(this, mode)
            if (playWhenReady) {
                prepare()
                play()
            }
            publish(this)
        }
    }

    fun togglePlayPause() {
        controller?.let { player ->
            if (player.playerError != null || player.playbackState == Player.STATE_IDLE) {
                // A failed prepare can leave playWhenReady=true. Treat a play-button
                // tap as a retry, rather than pausing an already failed player.
                if (player.mediaItemCount > 0) {
                    player.prepare()
                    player.play()
                }
            } else if (player.isPlaying || player.playWhenReady) player.pause() else player.play()
        }
    }

    fun seekTo(positionMs: Long) = controller?.seekTo(positionMs.coerceAtLeast(0)) ?: Unit
    fun playAt(index: Int) {
        controller?.let { player ->
            if (index !in 0 until player.mediaItemCount) return
            player.seekToDefaultPosition(index)
            if (player.playbackState == Player.STATE_IDLE || player.playerError != null) player.prepare()
            player.play()
        }
    }
    fun next() = controller?.seekToNextMediaItem() ?: Unit
    fun previous() = controller?.seekToPreviousMediaItem() ?: Unit
    fun remove(index: Int) = controller?.removeMediaItem(index) ?: Unit

    /** Remove every occurrence by ID so an asynchronous check cannot remove a different song. */
    fun removeSong(songId: String) {
        val player = controller ?: return
        for (index in player.mediaItemCount - 1 downTo 0) {
            if (player.getMediaItemAt(index).mediaId == songId) player.removeMediaItem(index)
        }
    }
    fun move(from: Int, to: Int) = controller?.moveMediaItem(from, to) ?: Unit
    fun clear() = controller?.clearMediaItems() ?: Unit

    fun updateSongMetadata(song: Song, artworkUrl: String?) {
        val player = controller ?: return
        if (song.id !in songMap) return
        songMap = songMap + (song.id to song)
        for (index in 0 until player.mediaItemCount) {
            val item = player.getMediaItemAt(index)
            if (item.mediaId != song.id) continue
            val updated = song.copy(chart = SessionSongMetadata.read(item).chart)
            val extras = Bundle(item.mediaMetadata.extras ?: Bundle()).apply { SessionSongMetadata.write(this, updated) }
            val metadata = item.mediaMetadata.buildUpon().setTitle(song.title).setArtist(song.artistName)
                .setAlbumTitle(song.albumName).setExtras(extras)
                .setArtworkUri(artworkUrl?.let(Uri::parse)).build()
            player.replaceMediaItem(index, item.buildUpon().setMediaMetadata(metadata).build())
        }
        publish(player)
    }

    fun removeUndoable(index: Int): Long? {
        val player = controller ?: return null
        if (index !in 0 until player.mediaItemCount) return null
        val token = captureQueueUndoSnapshot(player)
        player.removeMediaItem(index)
        return token
    }

    fun clearUndoable(): Long? {
        val player = controller ?: return null
        if (player.mediaItemCount == 0) return null
        val token = captureQueueUndoSnapshot(player)
        player.clearMediaItems()
        return token
    }

    fun undoQueueMutation(token: Long) {
        val snapshot = queueUndoSnapshots.remove(token) ?: return
        controller?.apply {
            setMediaItems(
                snapshot.items,
                snapshot.currentIndex.coerceIn(snapshot.items.indices),
                snapshot.positionMs,
            )
            prepare()
            playWhenReady = snapshot.playWhenReady
        }
    }

    fun discardQueueUndo(token: Long) {
        queueUndoSnapshots.remove(token)
    }

    fun hasActiveQueue(): Boolean = (controller?.mediaItemCount ?: 0) > 0

    private fun queueItem(song: Song, stream: String, artworkUrl: String?): MediaItem {
            val replayGainQueue = ReplayGainMetadata.queueValues(listOf(song))
            return MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(stream)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artistName)
                        .setAlbumTitle(song.albumName)
                        .setArtworkUri(artworkUrl?.let(Uri::parse))
                        .setExtras(
                            ReplayGainMetadata.extras(song, replayGainQueue).apply {
                                SessionSongMetadata.write(this, song)
                            },
                        )
                        .build(),
                )
                .apply { playbackCacheKey(song.id, stream)?.let(::setCustomCacheKey) }
                .build()
    }

    fun replaceVersion(index: Int, original: Song, version: Song, stream: String, artworkUrl: String?,
        onFailure: () -> Unit = {}): Boolean {
        val player = controller ?: return false
        if (index !in 0 until player.mediaItemCount) return false
        val previous = player.getMediaItemAt(index)
        if (previous.mediaId != original.id || SessionSongMetadata.read(previous).chart != original.chart) return false
        val item = queueItem(version, stream, artworkUrl)
        sourceUris = sourceUris + (version.id to stream)
        songMap = songMap + (version.id to version)
        val position = player.currentPosition.coerceAtLeast(0)
        val current = index == player.currentMediaItemIndex
        player.replaceMediaItem(index, item)
        if (current) {
            val restoreItem = sourceUris[original.id]?.let { previous.buildUpon().setUri(it).build() } ?: previous
            switching = VersionSwitch(index, restoreItem, version.id, position, onFailure)
            val duration = version.durationSeconds * 1000
            player.seekTo(index, if (duration > 0) position.coerceAtMost(duration - 1) else position)
            if (player.playWhenReady && player.playbackState == Player.STATE_IDLE) player.prepare()
        }
        return true
    }

    fun playNext(song: Song, streamUrl: String? = null, artworkUrl: String? = null, append: Boolean = false) {
        val current = controller?.currentMediaItem?.let(SessionSongMetadata::read)
        if (current != null && current.musicQueue != song.musicQueue) return
        if (streamUrl != null) sourceUris = sourceUris + (song.id to streamUrl)
        val mediaController = controller ?: return
        songMap = songMap + (song.id to song)
        val item = streamUrl?.let { queueItem(song, it, artworkUrl) }
        if (append && item != null) {
            mediaController.addMediaItem(item)
            return
        }
        if (PlaybackService.forceNext(song.id, item)) return

        // The local playback service normally performs the operation atomically.
        // Keep a physical-queue fallback for a controller reconnect in progress.
        val currentIndex = mediaController.currentMediaItemIndex
        val existingIndex = (0 until mediaController.mediaItemCount)
            .firstOrNull { mediaController.getMediaItemAt(it).mediaId == song.id }
        if (existingIndex != null && currentIndex in 0 until mediaController.mediaItemCount) {
            if (existingIndex != currentIndex + 1) {
                val targetIndex = if (existingIndex < currentIndex) currentIndex else currentIndex + 1
                mediaController.moveMediaItem(existingIndex, targetIndex)
            }
        } else if (item != null) {
            val insertAt = if (currentIndex in 0 until mediaController.mediaItemCount) {
                currentIndex + 1
            } else {
                mediaController.mediaItemCount
            }
            mediaController.addMediaItem(insertAt, item)
        }
    }

    fun cycleMode(): PlaybackMode {
        mode = QueuePlanner.nextMode(mode)
        controller?.let { applyMode(it, mode) }
        _state.value = _state.value.copy(mode = mode)
        return mode
    }

    fun setMode(value: PlaybackMode) {
        mode = value
        controller?.let { applyMode(it, value) }
        _state.value = _state.value.copy(mode = value)
    }

    fun release() {
        released = true
        switching = null
        pendingQueue = null
        songMap = emptyMap()
        queueUndoSnapshots.clear()
        handler.removeCallbacks(progressTicker)
        controller?.removeListener(listener)
        MediaController.releaseFuture(controllerFuture)
        controller = null
    }

    suspend fun endSession() {
        pendingQueue = null
        songMap = emptyMap()
        queueUndoSnapshots.clear()
        // Wait for an in-flight service connection as well: clearing only a nullable
        // controller leaves the previous account's background queue alive.
        suspendCancellableCoroutine<Unit> { continuation ->
            controllerFuture.addListener({
                runCatching { controllerFuture.get() }.onSuccess { player ->
                    player.stop()
                    player.clearMediaItems()
                }
                _state.value = PlayerUiState()
                if (continuation.isActive) continuation.resume(Unit)
            }, mainExecutor)
        }
    }

    private fun applyMode(player: Player, value: PlaybackMode) {
        val radio = player.currentMediaItem?.mediaMetadata?.extras
            ?.getBoolean("com.cleartune.song.is_radio", false) == true
        val effectiveMode = if (radio) {
            if (player.mediaItemCount > 1) PlaybackMode.REPEAT_ALL else PlaybackMode.SEQUENTIAL
        } else value
        val shuffle = effectiveMode == PlaybackMode.SHUFFLE
        val repeatMode = when (effectiveMode) {
            PlaybackMode.SEQUENTIAL -> Player.REPEAT_MODE_OFF
            PlaybackMode.REPEAT_ALL, PlaybackMode.SHUFFLE -> Player.REPEAT_MODE_ALL
            PlaybackMode.REPEAT_ONE -> Player.REPEAT_MODE_ONE
        }
        if (!PlaybackService.applyPlaybackMode(shuffle, repeatMode)) {
            player.shuffleModeEnabled = shuffle
            player.repeatMode = repeatMode
        }
    }

    private fun publish(player: Player) {
        val currentError = player.playerError?.takeUnless { it === deferredQueueError }
        val queue = (0 until player.mediaItemCount).map { index ->
            val item = player.getMediaItemAt(index)
            val cached = songMap[item.mediaId]
            if (cached == null || cached.chart != null || SessionSongMetadata.hasChart(item)) {
                SessionSongMetadata.read(item)
            } else cached
        }
        songMap = queue.associateBy(Song::id)
        val index = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val status = when {
            currentError != null -> PlaybackStatus.ERROR
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            player.playbackState == Player.STATE_ENDED -> PlaybackStatus.ENDED
            player.isPlaying -> PlaybackStatus.PLAYING
            player.playbackState == Player.STATE_READY && player.playWhenReady -> PlaybackStatus.READY
            player.playbackState == Player.STATE_READY -> PlaybackStatus.PAUSED
            else -> PlaybackStatus.IDLE
        }
        _state.value = PlayerUiState(
            connected = true,
            status = status,
            currentSong = queue.getOrNull(index),
            queue = queue,
            currentIndex = index,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = player.duration.takeIf { it > 0 } ?: 0,
            bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0),
            mode = mode,
            errorMessage = currentError?.let { playbackErrorMessage(it.errorCode) },
            sourceUri = player.currentMediaItem?.localConfiguration?.uri?.toString() ?: queue.getOrNull(index)?.id?.let(sourceUris::get),
        )
    }

    private fun captureQueueUndoSnapshot(player: Player): Long {
        if (queueUndoSnapshots.size >= MAX_QUEUE_UNDO_SNAPSHOTS) {
            queueUndoSnapshots.keys.firstOrNull()?.let(queueUndoSnapshots::remove)
        }
        val token = nextQueueUndoToken++
        queueUndoSnapshots[token] = QueueUndoSnapshot(
            items = (0 until player.mediaItemCount).map(player::getMediaItemAt),
            currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
            positionMs = player.currentPosition.coerceAtLeast(0),
            playWhenReady = player.playWhenReady,
        )
        return token
    }

    private data class PendingQueue(
        val songs: List<Song>,
        val startIndex: Int,
        val streamUrls: Map<String, String>,
        val artworkUrls: Map<String, String>,
        val positionMs: Long,
        val playWhenReady: Boolean,
    )

    private data class QueueUndoSnapshot(
        val items: List<MediaItem>,
        val currentIndex: Int,
        val positionMs: Long,
        val playWhenReady: Boolean,
    )

    private companion object {
        const val MAX_QUEUE_UNDO_SNAPSHOTS = 4
    }
}

internal object SessionSongMetadata {
    private const val PREFIX = "com.cleartune.song."
    private const val ARTIST_ID = "${PREFIX}artist_id"
    private const val ALBUM_ID = "${PREFIX}album_id"
    private const val DURATION_SECONDS = "${PREFIX}duration_seconds"
    private const val TRACK_NUMBER = "${PREFIX}track_number"
    private const val DISC_NUMBER = "${PREFIX}disc_number"
    private const val YEAR = "${PREFIX}year"
    private const val GENRE = "${PREFIX}genre"
    private const val COVER_ART_ID = "${PREFIX}cover_art_id"
    private const val CONTENT_TYPE = "${PREFIX}content_type"
    private const val SUFFIX = "${PREFIX}suffix"
    private const val BIT_RATE = "${PREFIX}bit_rate"
    private const val SIZE_BYTES = "${PREFIX}size_bytes"
    private const val PLAY_COUNT = "${PREFIX}play_count"
    private const val LAST_PLAYED_AT = "${PREFIX}last_played_at"
    private const val STARRED_AT = "${PREFIX}starred_at"
    private const val CREATED_AT = "${PREFIX}created_at"
    private const val CHART = "com.cleartune.song.chart"
    fun hasChart(item: MediaItem) = item.mediaMetadata.extras?.containsKey(CHART) == true
    private const val IS_RADIO = "${PREFIX}is_radio"

    fun write(extras: Bundle, song: Song) = extras.apply {
        putBoolean(IS_RADIO, song.isRadio)
        song.chart?.let { putString(CHART, it.encode()) }
        song.artistId?.let { putString(ARTIST_ID, it) }
        song.albumId?.let { putString(ALBUM_ID, it) }
        putLong(DURATION_SECONDS, song.durationSeconds)
        song.trackNumber?.let { putInt(TRACK_NUMBER, it) }
        song.discNumber?.let { putInt(DISC_NUMBER, it) }
        song.year?.let { putInt(YEAR, it) }
        song.genre?.let { putString(GENRE, it) }
        song.coverArtId?.let { putString(COVER_ART_ID, it) }
        song.contentType?.let { putString(CONTENT_TYPE, it) }
        song.suffix?.let { putString(SUFFIX, it) }
        song.bitRate?.let { putInt(BIT_RATE, it) }
        song.sizeBytes?.let { putLong(SIZE_BYTES, it) }
        putLong(PLAY_COUNT, song.playCount)
        song.lastPlayedAt?.let { putLong(LAST_PLAYED_AT, it) }
        song.starredAt?.let { putLong(STARRED_AT, it) }
        song.createdAt?.let { putLong(CREATED_AT, it) }
    }

    fun bitRate(item: MediaItem): Int? = item.mediaMetadata.extras.optionalInt(BIT_RATE)

    fun read(item: MediaItem): Song {
        val metadata = item.mediaMetadata
        val extras = metadata.extras
        return Song(
            id = item.mediaId,
            title = metadata.title?.toString().orEmpty().ifBlank { item.mediaId },
            artistId = extras?.getString(ARTIST_ID),
            artistName = metadata.artist?.toString().orEmpty().ifBlank { "未知艺术家" },
            albumId = extras?.getString(ALBUM_ID),
            albumName = metadata.albumTitle?.toString().orEmpty().ifBlank { "未知专辑" },
            durationSeconds = extras?.getLong(DURATION_SECONDS, 0) ?: 0,
            trackNumber = extras.optionalInt(TRACK_NUMBER),
            discNumber = extras.optionalInt(DISC_NUMBER),
            year = extras.optionalInt(YEAR),
            genre = extras?.getString(GENRE),
            coverArtId = extras?.getString(COVER_ART_ID),
            contentType = extras?.getString(CONTENT_TYPE),
            suffix = extras?.getString(SUFFIX),
            bitRate = bitRate(item),
            sizeBytes = extras.optionalLong(SIZE_BYTES),
            playCount = extras?.getLong(PLAY_COUNT, 0) ?: 0,
            lastPlayedAt = extras.optionalLong(LAST_PLAYED_AT),
            starredAt = extras.optionalLong(STARRED_AT),
            createdAt = extras.optionalLong(CREATED_AT),
            replayGain = ReplayGainMetadata.values(extras).replayGain,
            isRadio = extras?.getBoolean(IS_RADIO, false) ?: false,
            chart = com.cleartune.core.model.ChartVersion.decode(extras?.getString(CHART)),
        )
    }

    private fun Bundle?.optionalInt(key: String): Int? =
        this?.takeIf { it.containsKey(key) }?.getInt(key)

    private fun Bundle?.optionalLong(key: String): Long? =
        this?.takeIf { it.containsKey(key) }?.getLong(key)
}

/** Stable across short-lived authentication tokens, but distinct per server and transcode quality. */
internal fun playbackCacheKey(songId: String, streamUrl: String): String? {
    val uri = runCatching { JavaUri(streamUrl) }.getOrNull() ?: return null
    if (!uri.scheme.equals("http", true) && !uri.scheme.equals("https", true)) return null
    val endpoint = buildString {
        append(uri.scheme?.lowercase())
        append("://")
        append(uri.host?.lowercase().orEmpty())
        if (uri.port >= 0) append(":${uri.port}")
        append(uri.rawPath.orEmpty())
    }
    val parameters = uri.rawQuery.orEmpty()
        .split('&')
        .mapNotNull { part ->
            val name = part.substringBefore('=', missingDelimiterValue = part)
            val value = part.substringAfter('=', missingDelimiterValue = "")
            name.takeIf(String::isNotEmpty)?.let { it to value }
        }
        .toMap()
    val bitRate = parameters["maxBitRate"] ?: "original"
    val format = parameters["format"] ?: "default"
    val account = parameters["u"] ?: return null
    return "cleartune:v2:$endpoint:user=$account:song=$songId:maxBitRate=$bitRate:format=$format"
}
