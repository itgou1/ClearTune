package com.cleartune.app.player

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.cleartune.app.displayableArtworkId
import com.cleartune.app.auth.AccountSession
import com.cleartune.app.library.searchDocument
import com.cleartune.app.library.shouldVerifyPlayedSong
import com.cleartune.app.library.removeConfirmedMissingSong
import com.cleartune.core.database.PendingMutationEntity
import com.cleartune.core.database.PlayEventEntity
import com.cleartune.core.database.QueueItemEntity
import com.cleartune.core.database.toModel
import com.cleartune.core.database.toEntity
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.datastore.MobileAudioQuality
import com.cleartune.core.model.PlayEventType
import com.cleartune.core.model.Song
import com.cleartune.core.model.allowsServerQueue
import com.cleartune.core.datastore.ChartPreferences
import com.cleartune.core.network.LibraryRemoteDataSource
import com.cleartune.core.network.OpenSubsonicApiFactory
import com.cleartune.core.network.RemoteResult
import com.cleartune.core.player.PlayerUiState
import java.util.UUID
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class RestoredQueue(
    val songs: List<Song>,
    val currentIndex: Int,
    val positionMs: Long,
)

data class PlaybackUrls(
    val streams: Map<String, String>,
    val artwork: Map<String, String>,
)

internal enum class PlaybackNetwork { MOBILE, OTHER, OFFLINE }

class PlaybackRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val session: AccountSession,
    private val apiFactory: OpenSubsonicApiFactory,
    private val preferences: AppPreferences,
) {
    val charts = ChartPreferences(context, session.accountKey)
    private val database = session.database
    private val queueDao = database.queueDao()
    private val mediaDao = database.mediaDao()
    private val activityDao = database.activityDao()
    private val refreshingSongIds = ConcurrentHashMap.newKeySet<String>()
    private val scrobbleSyncMutex = Mutex()
    private val rejectedLocalUris = ConcurrentHashMap.newKeySet<String>()
    fun rejectLocalSource(uri: String): Boolean = rejectedLocalUris.add(uri)


    suspend fun radioStations() = remote()?.radioStations()
    fun isSessionActive() = session.active

    suspend fun urls(songs: List<Song>): PlaybackUrls? {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        val network = when {
            capabilities == null -> PlaybackNetwork.OFFLINE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> PlaybackNetwork.MOBILE
            else -> PlaybackNetwork.OTHER
        }
        return urls(songs, network)
    }

    internal suspend fun urls(songs: List<Song>, network: PlaybackNetwork): PlaybackUrls? {
        if (!session.active) return null
        val remote = remote()
        val settings = preferences.settings.first()
        // Losing the network must not change the selected cache variant. Persist the
        // previous network policy per account so cold offline starts behave the same.
        val useMobileQuality = when (network) {
            PlaybackNetwork.MOBILE -> true
            PlaybackNetwork.OTHER -> false
            PlaybackNetwork.OFFLINE -> preferences.lastPlaybackUsedMobileQuality(session.accountKey) ?: true
        }
        val serverProfile = session.profile
        val streams = mutableMapOf<String, String>()
        var usesStreaming = false
        val device = com.cleartune.app.download.DeviceDownloads(context)
        val publicFiles = device.playbackFiles(session.accountKey, songs.filterNot { it.external }.map { it.id }.toSet())
        songs.forEach { song ->
            if (song.external) {
                val version = song.chart ?: return null
                streams[song.id] = Uri.Builder().scheme("ctchart").authority(session.accountKey)
                    .appendPath(version.source.name).appendPath(version.sourceId).build().toString()
                return@forEach
            }
            val download = database.downloadDao().forSong(song.id)
            val publicFile = publicFiles[song.id]?.takeIf { it.uri !in rejectedLocalUris }
            val localUri = publicFile?.uri ?: download?.localUri?.takeIf {
                it.startsWith("file:") && it !in rejectedLocalUris && download.state == com.cleartune.core.model.DownloadState.COMPLETED.name && device.readable(it, download.totalBytes)
            }
            if (localUri != null) {
                streams[song.id] = localUri
            } else {
                if (download?.state == com.cleartune.core.model.DownloadState.COMPLETED.name && download.localUri !in rejectedLocalUris) {
                    database.downloadDao().upsert(
                        download.copy(
                            state = com.cleartune.core.model.DownloadState.FAILED.name,
                            failureReason = if (device.readable(download.localUri, download.totalBytes)) "服务器文件已更新，请更新下载" else "本地文件不存在或无法读取",
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                }
                val mobileQuality = settings.mobileAudioQuality
                streams[song.id] = (remote ?: return null).streamUrl(
                    id = song.id,
                    maxBitRate = if (useMobileQuality) mobileQuality.maxBitRate else null,
                    format = if (
                        useMobileQuality &&
                        mobileQuality == MobileAudioQuality.ORIGINAL &&
                        serverProfile.supportsRawStreaming()
                    ) {
                        "raw"
                    } else {
                        null
                    },
                )
                usesStreaming = true
            }
        }
        if (usesStreaming && network != PlaybackNetwork.OFFLINE) {
            preferences.setLastPlaybackUsedMobileQuality(session.accountKey, useMobileQuality)
        }
        return PlaybackUrls(
            streams = streams,
            artwork = songs.mapNotNull { song ->
                if (song.external) return@mapNotNull song.chart?.artwork?.let { song.id to it }
                song.coverArtId.displayableArtworkId()?.let {
                    val local = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.cleartune.app.artwork.ArtworkCache.localFile(context, session.accountKey, it)
                    }
                    val url = local?.let { file -> Uri.fromFile(file).toString() } ?: remote?.coverArtUrl(it, 768)
                    url?.let { song.id to it }
                }
            }.toMap(),
        )
    }

    suspend fun discardLegacyQueues() = queueDao.discardLegacyMusicQueues()
    suspend fun discardLibraryQueue() {
        session.consumeLoginQueueImport()
        queueDao.clear()
    }

    suspend fun restoreQueue(): RestoredQueue? {
        val rows = queueDao.queue().mapNotNull { item -> mediaDao.song(item.songId)?.toModel()?.let { item to it } }
        if (rows.isEmpty()) return null
        val current = rows.indexOfFirst { it.first.isCurrent }.coerceAtLeast(0)
        return RestoredQueue(rows.map { it.second }, current, rows[current].first.playbackPositionMs)
    }

    suspend fun newerServerQueue(): RestoredQueue? {
        // A new login may import the private server queue once. A cold start with no
        // current library queue must not resurrect the queue discarded for a chart.
        val onLogin = session.consumeLoginQueueImport()
        val localChangedAt = queueDao.queue().maxOfOrNull(QueueItemEntity::updatedAt) ?: if (onLogin) 0L else return null
        val result = remote()?.playQueue() ?: return null
        if (result !is RemoteResult.Success) return null
        val queue = result.value
        if (queue.songs.isEmpty() || (queue.changedAt ?: 0) <= localChangedAt) return null
        mediaDao.upsertSongs(queue.songs.map { it.toEntity() })
        return RestoredQueue(
            songs = queue.songs,
            currentIndex = queue.songs.indexOfFirst { it.id == queue.currentId }.takeIf { it >= 0 } ?: 0,
            positionMs = queue.positionMs,
        )
    }

    suspend fun persistQueue(state: PlayerUiState) {
        if (!state.queue.allowsServerQueue()) return
        val now = System.currentTimeMillis()
        queueDao.replace(state.queue.mapIndexed { index, song ->
            QueueItemEntity(songId = song.id, position = index, isCurrent = index == state.currentIndex,
                playbackPositionMs = if (index == state.currentIndex) state.positionMs else 0, updatedAt = now)
        })
    }

    suspend fun saveServerQueue(state: PlayerUiState) {
        if (!state.queue.allowsServerQueue()) return
        val remote = remote() ?: return queuePendingMutation(state)
        when (
            remote.saveQueue(
                ids = state.queue.map(Song::id),
                current = state.currentSong?.id,
                positionMs = state.positionMs,
            )
        ) {
            is RemoteResult.Success -> Unit
            is RemoteResult.Failure -> queuePendingMutation(state)
        }
    }

    suspend fun recordStarted(songId: String) {
        if (songId.startsWith("ct-chart:")) return
        val now = System.currentTimeMillis()
        activityDao.addPlayEvent(
            PlayEventEntity(songId = songId, type = PlayEventType.STARTED.name, occurredAt = now),
        )
        remote()?.scrobble(songId, now, submission = false)
    }

    /** An audio error alone is never evidence that a library entry should be deleted. */
    suspend fun removeMissingFailedSong(songId: String): Boolean {
        val source = remote() ?: return false
        if (!session.active) return false
        return removeConfirmedMissingSong(songId, source::song, mediaDao::removeMissingSong)
    }

    /** A best-effort metadata check that is never part of resolving or reading the audio source. */
    suspend fun refreshPlayedSong(songId: String): Song? {
        if (!session.active || !refreshingSongIds.add(songId)) return null
        return try {
            val connectivity = context.getSystemService(ConnectivityManager::class.java)
            if (connectivity.activeNetwork == null) return null
            val now = System.currentTimeMillis()
            val lastVerified = preferences.songMetadataVerificationEpochMs(session.accountKey, songId)
            val lastAttempt = preferences.songMetadataAttemptEpochMs(session.accountKey, songId)
            if (!shouldVerifyPlayedSong(lastVerified, lastAttempt, now)) return null
            preferences.markSongMetadataAttempt(session.accountKey, songId, now)
            val result = remote()?.song(songId) ?: return null
            if (result !is RemoteResult.Success) return null
            val local = mediaDao.song(songId)?.toModel()
            val fresh = result.value.let { remoteSong ->
                if (local == null) remoteSong else remoteSong.copy(
                    playCount = maxOf(local.playCount, remoteSong.playCount),
                    lastPlayedAt = listOfNotNull(local.lastPlayedAt, remoteSong.lastPlayedAt).maxOrNull(),
                    starredAt = local.starredAt,
                )
            }
            if (fresh != local) {
                mediaDao.upsertSongs(listOf(fresh.toEntity(now)))
                mediaDao.upsertSearchDocuments(listOf(searchDocument(fresh)))
            }
            preferences.markSongMetadataVerified(session.accountKey, songId, now)
            fresh.takeIf { it != local }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } finally {
            refreshingSongIds.remove(songId)
        }
    }

    suspend fun submitScrobble(songId: String) {
        if (songId.startsWith("ct-chart:")) return
        if (!session.active) return
        // Save before networking: offline listening must affect recommendations immediately.
        activityDao.recordCompletedPlay(songId, System.currentTimeMillis())
        syncPendingScrobbles()
    }

    suspend fun syncPendingScrobbles() = scrobbleSyncMutex.withLock {
        val source = remote() ?: return@withLock
        uploadPendingScrobbles(
            pending = { afterId -> activityDao.pendingCompletedPlays(afterId) },
            upload = { event ->
                if (!session.active) RemoteResult.Failure(com.cleartune.core.model.ClearTuneError.Authentication())
                else source.scrobble(event.songId, event.occurredAt, submission = true)
            },
            markSynced = activityDao::markPlaySynced,
        )
    }

    private suspend fun queuePendingMutation(state: PlayerUiState) {
        activityDao.upsertMutation(
            PendingMutationEntity(
                id = UUID.randomUUID().toString(),
                type = "SAVE_QUEUE",
                targetId = "current",
                payload = buildString {
                    append(state.currentSong?.id.orEmpty())
                    append('|')
                    append(state.positionMs)
                    append('|')
                    append(state.queue.joinToString(",", transform = Song::id))
                },
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    private suspend fun remote(): LibraryRemoteDataSource? {
        val credentials = session.credentials() ?: return null
        return runCatching { LibraryRemoteDataSource(apiFactory.authorized(credentials)) }.getOrNull()
    }

    private fun com.cleartune.core.model.ServerProfile?.supportsRawStreaming(): Boolean {
        val parts = this?.apiVersion.orEmpty().split('.')
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return false
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return major > 1 || (major == 1 && minor >= 9)
    }
}
