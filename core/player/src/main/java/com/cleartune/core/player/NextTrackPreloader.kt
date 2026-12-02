package com.cleartune.core.player

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.Cache
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext

@UnstableApi
internal class NextTrackPreloader(
    private val scope: CoroutineScope,
    private val cache: Cache,
    private val sources: PlaybackDataSourceFactory,
    private val reviseKey: (String) -> String,
) : Player.Listener {
    private val activeAttempt = MutableStateFlow<Attempt?>(null)
    private var bufferMonitor: Job? = null

    init {
        scope.launch(Dispatchers.Main.immediate) {
            activeAttempt.collectLatest { attempt ->
                if (attempt == null) return@collectLatest
                try {
                    withContext(Dispatchers.IO) { preload(attempt) }
                } catch (_: IOException) {
                    // Playback opens the source normally if this speculative request fails.
                }
            }
        }
    }

    override fun onEvents(player: Player, events: Player.Events) {
        val request = requestFor(player)
        if (request == null) {
            close()
            return
        }
        if (events.contains(Player.EVENT_POSITION_DISCONTINUITY)) {
            // A seek can stay READY. Drop the old attempt and sample the new position
            // on the next tick, even when the current and next items have not changed.
            replaceAttempt(null)
            bufferMonitor?.cancel()
            bufferMonitor = null
        } else {
            updateAttempt(player, request)
        }
        if (bufferMonitor == null) {
            bufferMonitor = scope.launch(Dispatchers.Main.immediate) {
                // Position and buffered position can change without a player event.
                while (isActive) {
                    delay(BUFFER_CHECK_INTERVAL_MS)
                    updateAttempt(player)
                }
            }
        }
    }

    fun close() {
        bufferMonitor?.cancel()
        bufferMonitor = null
        replaceAttempt(null)
    }

    private fun updateAttempt(player: Player, request: Request? = requestFor(player)) {
        val continuing = request != null && request == activeAttempt.value?.request
        if (request == null || !hasPreloadBuffer(player.currentPosition, player.bufferedPosition, player.duration, continuing)) {
            replaceAttempt(null)
        } else if (!continuing) {
            replaceAttempt(Attempt(request, sources.createPreloadDataSource()))
        }
    }

    private fun replaceAttempt(attempt: Attempt?) {
        val previous = activeAttempt.value
        activeAttempt.value = attempt
        previous?.source?.cancel?.invoke()
    }

    private fun requestFor(player: Player): Request? {
        if (!player.isPlaying || player.repeatMode == Player.REPEAT_MODE_ONE) return null
        val currentItem = player.currentMediaItem ?: return null
        if (currentItem.isRadioStream()) return null
        val current = currentItem.localConfiguration ?: return null
        val currentKey = current.customCacheKey
        val isLocal = current.uri.scheme == "file" || current.uri.scheme == "content"
        if (!isLocal && (!current.uri.isHttpStream() || currentKey == null)) return null

        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET || nextIndex == player.currentMediaItemIndex) return null
        val next = player.getMediaItemAt(nextIndex)
        if (next.isRadioStream()) return null
        val target = next.localConfiguration ?: return null
        val targetKey = target.customCacheKey ?: return null
        if (!target.uri.isHttpStream() || targetKey == currentKey) return null

        return Request(
            currentIndex = player.currentMediaItemIndex,
            currentUri = current.uri,
            currentKey = currentKey,
            targetUri = target.uri,
            targetKey = targetKey,
            prefixBytes = prefixBytes(next, targetKey),
        )
    }

    private suspend fun preload(attempt: Attempt) {
        val request = attempt.request
        val targetKey = reviseKey(request.targetKey)
        while (activeAttempt.value === attempt) {
            val length = cache.contentLength(targetKey)
            val limit = if (length > 0) minOf(length, request.prefixBytes) else request.prefixBytes
            if (cache.isCached(targetKey, 0, limit)) return

            if (sources.canPreload()) {
                val context = currentCoroutineContext()
                runInterruptible {
                    readPrefix(attempt, targetKey, limit) {
                        context.ensureActive()
                        activeAttempt.value === attempt && sources.canPreload() && !PlaybackCacheStore.isReading(targetKey)
                    }
                }
                return
            }
            delay(1_000)
        }
    }

    private fun readPrefix(attempt: Attempt, key: String, limit: Long, shouldContinue: () -> Boolean) {
        val prefix = cache.getCachedLength(key, 0, limit).coerceAtLeast(0)
        if (prefix >= limit || !shouldContinue()) return
        val spec = DataSpec.Builder()
            .setUri(attempt.request.targetUri)
            .setKey(key)
            .setPosition(prefix)
            .setLength(limit - prefix)
            .setFlags(DataSpec.FLAG_ALLOW_CACHE_FRAGMENTATION)
            .build()
        val source = attempt.source
        try {
            source.open(spec)
            val buffer = ByteArray(32 * 1024)
            while (shouldContinue() && source.read(buffer, 0, buffer.size) != C.RESULT_END_OF_INPUT) {
                // CacheDataSource writes the bytes to the same spans playback uses.
            }
        } finally {
            source.close()
        }
    }

    private class Attempt(val request: Request, val source: PreloadDataSource)

    private data class Request(
        val currentIndex: Int,
        val currentUri: Uri,
        val currentKey: String?,
        val targetUri: Uri,
        val targetKey: String,
        val prefixBytes: Long,
    )
}

internal fun hasPreloadBuffer(positionMs: Long, bufferedPositionMs: Long, durationMs: Long, continuing: Boolean): Boolean {
    if (durationMs > 0 && bufferedPositionMs >= durationMs) return true
    val thresholdMs = if (continuing) 20_000 else 45_000
    return bufferedPositionMs - positionMs >= thresholdMs
}

private const val BUFFER_CHECK_INTERVAL_MS = 250L
private const val MAX_PRELOAD_BYTES = 2 * 1024 * 1024L
private const val FALLBACK_PRELOAD_BYTES = 512 * 1024L

private fun prefixBytes(item: MediaItem, key: String): Long {
    val songBitRate = SessionSongMetadata.bitRate(item)?.takeIf { it > 0 }
    val maxBitRate = key.substringAfterLast(":maxBitRate=", "").substringBefore(':')
        .toIntOrNull()?.takeIf { it > 0 }
    val bitRate = maxBitRate?.let { minOf(it, songBitRate ?: it) } ?: songBitRate
    return bitRate?.let { (it * 1_000L * 15 / 8).coerceAtMost(MAX_PRELOAD_BYTES) } ?: FALLBACK_PRELOAD_BYTES
}
