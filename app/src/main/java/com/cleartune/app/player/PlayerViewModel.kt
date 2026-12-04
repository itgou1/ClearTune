package com.cleartune.app.player

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cleartune.core.datastore.PlaybackPreferences
import com.cleartune.core.model.PlaybackMode
import com.cleartune.core.model.Song
import com.cleartune.core.model.InternetRadioStation
import com.cleartune.core.network.RemoteResult
import com.cleartune.app.R
import com.cleartune.core.player.PlaybackStatus
import com.cleartune.core.player.PlayerConnection
import com.cleartune.core.player.PlayerUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.cleartune.core.model.MusicQueue
import com.cleartune.core.model.allowsServerQueue
import com.cleartune.core.model.musicQueue
import com.cleartune.core.model.queueForActions
import com.cleartune.core.model.nextSongQueue

@OptIn(FlowPreview::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val repository: PlaybackRepository,
    private val preferences: PlaybackPreferences,
) : ViewModel() {
    private val connection = PlayerConnection(context)
    val charts = com.cleartune.app.charts.ChartController(repository.charts, viewModelScope)
    val state = connection.state
    private val queueMutex = Mutex()
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    private var restored = false
    // A newly connected, empty Media3 timeline is not an instruction to delete a saved queue.
    private var lastMusicSource: MusicQueue? = null
    private var submittedSongId: String? = null
    private val _radioState = MutableStateFlow(RadioUiState())
    val radioState = _radioState.asStateFlow()
    private val radioArtworkUri = "android.resource://${context.packageName}/${R.drawable.radio_cover_portrait}"
    private var playRequest = 0L

    fun refreshRadioStations() {
        if (_radioState.value.loading) return
        _radioState.value = _radioState.value.copy(loading = true, error = null)
        viewModelScope.launch {
            val result = repository.radioStations()
            if (!repository.isSessionActive()) return@launch
            _radioState.value = when (result) {
                is RemoteResult.Success -> RadioUiState(
                    stations = mergeRadioStations(_radioState.value.stations, result.value),
                )
                else -> _radioState.value.copy(loading = false, error = "电台加载失败，请检查网络后重试")
            }
        }
    }

    fun playRadio(station: InternetRadioStation) {
        if (!repository.isSessionActive()) return
        val uri = runCatching { java.net.URI(station.streamUrl) }.getOrNull()
        if (uri?.scheme?.lowercase() !in setOf("http", "https") || uri?.host.isNullOrBlank()) {
            _message.value = "电台播放地址无效，请在服务器中检查配置"
            return
        }
        ++playRequest
        if (state.value.currentSong?.id == station.playbackId) {
            connection.togglePlayPause()
        } else {
            val stations = _radioState.value.stations.let { current ->
                if (current.any { it.id == station.id }) current.map { if (it.id == station.id) station else it }
                else current + station
            }
            val songs = stations.map { it.asSong() }
            connection.setQueue(
                songs, stations.indexOfFirst { it.id == station.id },
                stations.associate { it.playbackId to it.streamUrl },
                songs.associate { it.id to radioArtworkUri },
            )
        }
    }

    init {
        viewModelScope.launch { repository.syncPendingScrobbles() }
        viewModelScope.launch {
            state.map { it.currentSong?.id to (it.status == PlaybackStatus.ERROR) }
                .distinctUntilChanged()
                .collectLatest { (songId, failed) ->
                    if (!failed) return@collectLatest
                    val snapshot = state.value
                    if (snapshot.currentSong?.external == true) {
                        _message.value = "在线音源不可用，请在更多菜单中切换音源"
                        return@collectLatest
                    }
                    val local = snapshot.sourceUri?.takeIf { it.startsWith("content:") || it.startsWith("file:") }
                    if (local != null && songId != null && !songId.startsWith("device:") && repository.rejectLocalSource(local)) {
                        val urls = repository.urls(snapshot.queue)
                        if (urls != null && state.value.currentSong?.id == songId && state.value.status == PlaybackStatus.ERROR) {
                            _message.value = "本机文件无法播放，正在尝试缓存或服务器音频"
                            connection.setQueue(snapshot.queue, snapshot.currentIndex, urls.streams, urls.artwork, snapshot.positionMs)
                            return@collectLatest
                        }
                    }
                    _message.value = state.value.errorMessage ?: "播放失败，请稍后重试"
                    if (songId != null && !songId.startsWith("device:" ) && state.value.currentSong?.isRadio != true && repository.removeMissingFailedSong(songId)) {
                        _message.value = "歌曲已从服务器移除，曲库已更新"
                        connection.removeSong(songId)
                    }
                }
        }
        viewModelScope.launch {
            state.filter { it.connected }.first()
            repository.discardLegacyQueues()
            if (playRequest == 0L && state.value.currentSong?.musicQueue != MusicQueue.CHART) {
                val mode = preferences.mode.first()
                if (playRequest == 0L) connection.setMode(mode)
            }
            if (playRequest == 0L && !connection.hasActiveQueue()) {
                repository.restoreQueue()?.let { restoredQueue ->
                    repository.urls(restoredQueue.songs)?.let { urls ->
                        if (playRequest != 0L) return@let
                        connection.setQueue(
                            songs = restoredQueue.songs,
                            startIndex = restoredQueue.currentIndex,
                            streamUrls = urls.streams,
                            artworkUrls = urls.artwork,
                            positionMs = restoredQueue.positionMs,
                            playWhenReady = false,
                        )
                    }
                }
                repository.newerServerQueue()?.takeIf { state.value.status != PlaybackStatus.PLAYING }?.let { serverQueue ->
                    repository.urls(serverQueue.songs)?.let { urls ->
                        if (playRequest != 0L) return@let
                        connection.setQueue(
                            songs = serverQueue.songs,
                            startIndex = serverQueue.currentIndex,
                            streamUrls = urls.streams,
                            artworkUrls = urls.artwork,
                            positionMs = serverQueue.positionMs,
                            playWhenReady = false,
                        )
                    }
                }
            }
            restored = true
        }
        viewModelScope.launch {
            state.map { snapshot ->
                snapshot.queue.firstOrNull()?.let { song ->
                    lastMusicSource = song.takeUnless { it.isRadio || it.id.startsWith("device:") }?.musicQueue
                }
                Triple(snapshot.queue.map { it.id to it.chart?.entry?.identity }, snapshot.currentIndex, snapshot.status)
            }.distinctUntilChanged().debounce(750).collect {
                if (restored) {
                    val snapshot = queueMutex.withLock {
                        val latest = state.value
                        if (!latest.connected) return@collect
                        if (latest.queue.isEmpty() && lastMusicSource != MusicQueue.LIBRARY) return@collect
                        if (!latest.queue.allowsServerQueue()) return@collect
                        repository.persistQueue(latest)
                        latest
                    }
                    repository.saveServerQueue(snapshot)
                }
            }
        }
        viewModelScope.launch {
            state.filter { snapshot -> snapshot.connected && snapshot.currentSong?.queueForActions == MusicQueue.LIBRARY }
                .map { snapshot ->
                    LocalPlaybackCheckpoint(
                        songId = snapshot.currentSong?.id,
                        currentIndex = snapshot.currentIndex,
                        positionBucket = snapshot.positionMs / LOCAL_CHECKPOINT_INTERVAL_MS,
                    )
                }
                .distinctUntilChanged()
                .collect {
                    if (restored) queueMutex.withLock { repository.persistQueue(state.value) }
                }
        }
        viewModelScope.launch {
            var observedSongId: String? = null
            var started = false
            state.map { it.currentSong?.id to it.status }.distinctUntilChanged().collect { (songId, status) ->
                if (songId != observedSongId) {
                    observedSongId = songId
                    submittedSongId = null
                    started = false
                }
                if (songId != null && !songId.startsWith("device:") && status == PlaybackStatus.PLAYING && !started && state.value.currentSong?.isRadio != true && !songId.startsWith("ct-chart:")) {
                    started = true
                    viewModelScope.launch { repository.recordStarted(songId) }
                    viewModelScope.launch {
                        val updated = repository.refreshPlayedSong(songId) ?: return@launch
                        val artwork = repository.urls(listOf(updated))?.artwork?.get(songId)
                        connection.updateSongMetadata(updated, artwork)
                    }
                }
            }
        }
        viewModelScope.launch {
            state.collect { snapshot ->
                val song = snapshot.currentSong ?: return@collect
                if (song.external || song.isRadio || song.id.startsWith("device:")) return@collect
                val threshold = minOf(240_000L, (snapshot.durationMs / 2).coerceAtLeast(30_000L))
                if (snapshot.positionMs >= threshold && submittedSongId != song.id) {
                    submittedSongId = song.id
                    // A slow server or pending backlog must not block observing the next song.
                    viewModelScope.launch { repository.submitScrobble(song.id) }
                }
            }
        }
    }

    fun play(songs: List<Song>, startIndex: Int = 0) = startQueue(songs, startIndex, null)

    fun playChart(songs: List<Song>, startIndex: Int, shuffle: Boolean) {
        if (songs.any { it.musicQueue != MusicQueue.CHART }) return
        startQueue(songs, startIndex, if (shuffle) PlaybackMode.SHUFFLE else PlaybackMode.SEQUENTIAL)
    }

    private fun startQueue(songs: List<Song>, index: Int, chartMode: PlaybackMode?) {
        val selected = songs.getOrNull(index) ?: return
        if (songs.any { it.musicQueue != selected.musicQueue }) return
        val request = ++playRequest
        viewModelScope.launch {
            val urls = repository.urls(songs)
            if (request != playRequest) return@launch
            if (urls == null) {
                _message.value = "无法获取播放地址，请重新登录"
                return@launch
            }
            queueMutex.withLock {
                val mode = chartMode ?: preferences.mode.first()
                if (request != playRequest || !repository.isSessionActive()) return@withLock
                if (selected.musicQueue == MusicQueue.CHART) repository.discardLibraryQueue()
                if (request != playRequest || !repository.isSessionActive()) return@withLock
                connection.setMode(mode)
                connection.setQueue(songs, index, urls.streams, urls.artwork)
            }
        }
    }

    fun playNext(song: Song) = enqueue(song, append = false)
    fun append(song: Song) = enqueue(song, append = true)

    private fun enqueue(song: Song, append: Boolean) {
        viewModelScope.launch { queueMutex.withLock {
            if (!repository.isSessionActive()) return@withLock
            val snapshot = state.value
            val current = snapshot.currentSong
            val target = song.musicQueue
            if (current.nextSongQueue != target) {
                _message.value = if (target == MusicQueue.CHART) "先播放榜单歌曲，再安排下一首" else "先播放曲库歌曲，再安排下一首"
                return@withLock
            }
            if (current?.isRadio == true || snapshot.queue.isEmpty()) {
                play(listOf(song))
                return@withLock
            }
            val index = snapshot.queue.indexOfFirst { it.id == song.id }
            if (!append && index >= 0) {
                if (index == snapshot.currentIndex) _message.value = "《${song.title}》正在播放"
                else {
                    connection.playNext(song)
                    _message.value = if (index == snapshot.currentIndex + 1) "《${song.title}》已经是下一首"
                        else "《${song.title}》将在下一首播放"
                }
                return@withLock
            }
            val request = playRequest
            val urls = repository.urls(listOf(song))
            if (request != playRequest || state.value.currentSong?.queueForActions != target) return@withLock
            val stream = urls?.streams?.get(song.id)
            if (urls == null || stream == null) {
                _message.value = "无法获取播放地址，请重新登录"
                return@withLock
            }
            connection.playNext(song, stream, urls.artwork[song.id], append)
            _message.value = if (append) "已加入播放队列" else "《${song.title}》将在下一首播放"
        } }
    }

    fun switchVersion(index: Int, original: Song, version: Song) {
        val snapshot = state.value
        val target = version.chart ?: return
        if (snapshot.queue.getOrNull(index) != original || original.chart?.entry?.identity != target.entry.identity) return
        if (original.chart == target) return
        val request = ++playRequest
        viewModelScope.launch {
            val urls = repository.urls(listOf(version))
            val stream = urls?.streams?.get(version.id)
            if (urls == null || stream == null || !charts.available(target)) {
                if (request == playRequest) _message.value = "音源暂不可用，已保留原版本"
                return@launch
            }
            val latest = state.value
            if (request != playRequest || !repository.isSessionActive() || latest.queue.getOrNull(index) != original) return@launch
            if (connection.replaceVersion(index, original, version, stream, urls.artwork[version.id]) {
                if (repository.isSessionActive()) {
                    charts.choose(original)
                    _message.value = "新音源播放失败，已恢复原版本"
                }
            }) charts.choose(version)
        }
    }

    fun togglePlayPause() = connection.togglePlayPause()
    fun next() = connection.next()
    fun previous() = connection.previous()
    fun seekTo(positionMs: Long) = connection.seekTo(positionMs)
    fun playAt(index: Int) = connection.playAt(index)
    fun remove(index: Int) = connection.remove(index)
    fun removeUndoable(index: Int): Long? = connection.removeUndoable(index)
    fun move(from: Int, to: Int) = connection.move(from, to)
    fun clearQueue() = connection.clear()

    fun metadataChanged(song: Song) = viewModelScope.launch {
        val urls = repository.urls(listOf(song)) ?: return@launch
        connection.updateSongMetadata(song, urls.artwork[song.id])
    }
    fun clearQueueUndoable(): Long? = connection.clearUndoable()
    fun undoQueueMutation(token: Long) = connection.undoQueueMutation(token)
    fun discardQueueUndo(token: Long) = connection.discardQueueUndo(token)

    fun persistNow() {
        if (!restored || state.value.queue.isEmpty()) return
        viewModelScope.launch { queueMutex.withLock { repository.persistQueue(state.value) } }
    }

    suspend fun endSession() {
        restored = false
        viewModelScope.coroutineContext.cancelChildren()
        connection.endSession()
    }

    private fun saveMode(mode: PlaybackMode) {
        if (state.value.currentSong?.musicQueue != MusicQueue.CHART) viewModelScope.launch { preferences.setMode(mode) }
    }

    fun cycleMode() {
        val mode = connection.cycleMode()
        saveMode(mode)
        _message.value = mode.chineseName()
    }

    fun setMode(mode: PlaybackMode) {
        if (state.value.mode == mode) return
        connection.setMode(mode)
        saveMode(mode)
        _message.value = mode.chineseName()
    }

    fun consumeMessage() {
        _message.value = null
    }

    override fun onCleared() {
        connection.release()
    }
}

private data class LocalPlaybackCheckpoint(
    val songId: String?,
    val currentIndex: Int,
    val positionBucket: Long,
)

private const val LOCAL_CHECKPOINT_INTERVAL_MS = 5_000L

private fun PlaybackMode.chineseName(): String = when (this) {
    PlaybackMode.SEQUENTIAL -> "顺序播放"
    PlaybackMode.REPEAT_ALL -> "列表循环"
    PlaybackMode.REPEAT_ONE -> "单曲循环"
    PlaybackMode.SHUFFLE -> "随机播放"
}
