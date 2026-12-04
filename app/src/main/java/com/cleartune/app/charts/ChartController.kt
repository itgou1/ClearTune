package com.cleartune.app.charts

import androidx.compose.runtime.*
import com.cleartune.core.datastore.ChartPreferences
import com.cleartune.core.datastore.ChartSettings
import com.cleartune.core.model.*
import com.cleartune.core.network.ChartApi
import com.cleartune.core.network.ChartPlatformException
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class ChartPage(
    val rows: List<ChartEntry> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val updated: Long = 0L,
)

internal fun selectVersion(
    entry: ChartEntry,
    settings: ChartSettings,
    local: List<Song>,
    selected: ChartVersion?,
    candidates: List<ChartVersion>,
): Song? {
    val match = selected?.takeIf { it.entry.identity == entry.identity && settings.accepts(it.source) }
    if (match != null) {
        if (match.external) return match.externalSong()
        local.firstOrNull { it.id == match.sourceId }?.let { return it }
    }
    val direct = entry.direct()?.takeIf { settings.accepts(it.source) }
    if (direct != null) {
        if (direct.source != MusicSource.BILI) return direct.externalSong()
        // An associated video is not necessarily the ranked recording. Avoid substring matches.
        fun canonical(value: String) = value.filter { it.isLetterOrDigit() }.lowercase(java.util.Locale.ROOT)
        val song = canonical(entry.title)
        val artist = canonical(entry.artist)
        val video = canonical(entry.videoTitle)
        if (song.isNotEmpty() && artist.isNotEmpty() && (video == artist + song || video == song + artist ||
            (video == song && canonical(entry.uploader) == artist))) return direct.externalSong()
    }
    local.singleOrNull()?.let { return it }
    if (!settings.automatic) return null
    for (source in settings.order.filter(settings::accepts)) {
        candidates.filter { it.source == source && entry.matches(it.title, it.artist, it.seconds) }
            .singleOrNull()?.let { return it.externalSong() }
    }
    return null
}

/** Owned by the signed-in player's scope. No external request is made before opt-in. */
class ChartController(
    private val preferences: ChartPreferences,
    private val scope: CoroutineScope,
    private val api: ChartApi = ChartApi(),
) {
    var settings by mutableStateOf(preferences.read())
        private set
    val pages = mutableStateMapOf<MusicChart, ChartPage>()
    private val choices = mutableStateMapOf<String, ChartVersion>()
    private val matches = mutableStateMapOf<String, List<ChartVersion>>()
    private val searchErrors = mutableStateMapOf<String, String>()
    fun searchError(entry: ChartEntry) = searchErrors[entry.identity]
    private val jobs = mutableMapOf<MusicChart, Job>()
    private val requests = Semaphore(2)

    fun update(next: ChartSettings) {
        preferences.save(next)
        if (settings.rememberChoice != next.rememberChoice) choices.clear()
        if (settings.jamendoClient != next.jamendoClient || settings.lastFmKey != next.lastFmKey || !next.enabled) {
            jobs.values.forEach { it.cancel() }
            pages.clear()
        }
        jobs.filterKeys { it.source !in next.visible }.values.forEach { it.cancel() }
        pages.keys.toList().filter { it.source !in next.visible }.forEach(pages::remove)
        matches.clear()
        searchErrors.clear()
        settings = next
    }

    fun load(board: MusicChart, refresh: Boolean = false) {
        if (!settings.enabled || board.source !in settings.visible) return
        val previous = pages[board] ?: ChartPage()
        if (!refresh && (previous.loading || System.currentTimeMillis() - previous.updated < 900_000)) return
        jobs[board]?.cancel()
        pages[board] = previous.copy(loading = true, error = null)
        val key = settings.keyFor(board.source)
        jobs[board] = scope.launch {
            try {
                val rows = requests.withPermit { withContext(Dispatchers.IO) { api.load(board, key) } }
                ensureActive()
                pages[board] = ChartPage(rows, updated = System.currentTimeMillis())
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                val message = if (key.isBlank() && board.source in setOf(MusicSource.JAMENDO, MusicSource.LAST)) {
                    "请在排行榜与音源中配置平台标识"
                } else (failure as? ChartPlatformException)?.message ?: "加载失败，请检查网络或平台设置"
                pages[board] = previous.copy(loading = false, error = message)
            }
        }
    }

    fun choose(song: Song) {
        val version = song.chart ?: return
        choices[version.entry.identity] = version
        if (settings.rememberChoice) preferences.remember(version)
    }

    suspend fun available(version: ChartVersion): Boolean {
        val policy = settings
        if (!policy.accepts(version.source)) return false
        if (!version.external) return true
        return try {
            requests.withPermit { withContext(Dispatchers.IO) {
                api.checkStream(version.source, version.sourceId, policy.keyFor(version.source))
            } }
            policy == settings
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            false
        }
    }

    private fun preferred(entry: ChartEntry) = choices[entry.identity]
        ?: if (settings.rememberChoice) preferences.choice(entry) else null

    fun resolve(entry: ChartEntry, library: List<Song>): Song? =
        selectVersion(entry, settings, entry.libraryMatches(library), preferred(entry), matches[entry.identity].orEmpty())

    fun versions(entry: ChartEntry, library: List<Song>): List<Song> {
        val remote = listOfNotNull(entry.direct(), preferred(entry)) + matches[entry.identity].orEmpty()
        return entry.libraryMatches(library) + remote.filter { it.external && settings.accepts(it.source) }
            .distinctBy { it.source to it.sourceId }.map { it.externalSong() }
    }

    suspend fun search(entry: ChartEntry, manual: Boolean) {
        val policy = settings
        if (!policy.enabled || (!manual && (!policy.automatic || entry.identity in matches))) return
        val found = mutableListOf<ChartVersion>()
        val errors = mutableListOf<String>()
        for (source in policy.order.filter(policy::accepts)) {
            if (settings != policy) return
            val key = policy.keyFor(source)
            if (source == MusicSource.JAMENDO && key.isBlank()) continue
            val results = try {
                requests.withPermit { withContext(Dispatchers.IO) { api.search(entry, source, key) } }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                errors += (error as? ChartPlatformException)?.message ?: "${source.label} 查找失败，请稍后重试"
                emptyList()
            }
            found += results
            if (!manual && results.count { entry.matches(it.title, it.artist, it.seconds) } == 1) break
        }
        if (settings == policy) {
            matches[entry.identity] = found
            if (errors.isEmpty()) searchErrors.remove(entry.identity)
            else searchErrors[entry.identity] = errors.joinToString("\n")
        }
    }
}
