package com.cleartune.core.player

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.FlagSet
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class OfflinePlaybackCacheTest {
    @Test fun lowSpaceReadsNetworkWithoutWritingAndRecovers() = fixture { f ->
        f.allowWrites = false
        assertArrayEquals(f.audio, f.read(f.key()))
        assertEquals(0L, f.cache.cacheSpace)
        f.allowWrites = true
        assertArrayEquals(f.audio, f.read(f.key()))
        assertTrue(f.cache.cacheSpace > 0)
        f.offline = true
        assertArrayEquals(f.audio, f.read(f.key()))
        assertEquals(2, f.upstreamOpens)
    }

    @Test fun radioAlwaysReadsUpstreamAndNeverCachesLiveAudio() = fixture { f ->
        val key = "cleartune:radio:radio:station-1"
        assertArrayEquals(f.audio, f.read(key))
        assertArrayEquals(f.audio, f.read(key))
        assertEquals(2, f.upstreamOpens)
        assertTrue(f.cache.keys.isEmpty())
        f.offline = true
        assertThrows(IOException::class.java) { f.read(key) }
    }

    @Test fun mobileCachePlaysOfflineAfterRestartWithOriginalQualityUrl() = fixture { f ->
        f.seed(f.key("&maxBitRate=192"))
        f.reopen()
        f.offline = true
        assertArrayEquals(f.audio, f.read(f.key()))
        assertEquals(0, f.upstreamOpens)
    }

    @Test fun rawMobileOriginalCacheAlsoPlaysOffline() = fixture { f ->
        f.seed(f.key("&format=raw"))
        f.offline = true
        assertArrayEquals(f.audio, f.read(f.key()))
        assertEquals(0, f.upstreamOpens)
    }

    @Test fun onlinePlaybackKeepsRequestedQuality() = fixture { f ->
        f.seed(f.key("&maxBitRate=192"))
        assertArrayEquals(f.audio, f.read(f.key()))
        assertEquals(1, f.upstreamOpens)
    }

    @Test fun matchingQualityRemainsPreferred() = fixture { f ->
        val mobile = f.key("&maxBitRate=192")
        val mobileAudio = f.audio.copyOf().apply { this[lastIndex] = 7 }
        f.seed(mobile, audio = mobileAudio)
        f.seed(f.key())
        assertEquals(mobile, offlinePlaybackCacheKey(f.cache, mobile))
        assertEquals(f.key(), offlinePlaybackCacheKey(f.cache, f.key()))
        f.offline = true
        assertArrayEquals(mobileAudio, f.read(mobile))
        assertEquals(0, f.upstreamOpens)
    }

    @Test fun downloadedFileBypassesExistingStreamingCacheOffline() = fixture { f ->
        f.seed(f.key())
        val downloadedAudio = f.audio.copyOf().apply { this[lastIndex] = 9 }
        val download = File(f.directory, "download.wav").apply { writeBytes(downloadedAudio) }
        val source = PlaybackDataSourceFactory(f.cache, DefaultDataSource.Factory(f.context)) { true }
            .createDataSource()
        try {
            source.open(DataSpec.Builder().setUri(Uri.fromFile(download)).build())
            val actual = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (true) {
                val count = source.read(buffer, 0, buffer.size)
                if (count == C.RESULT_END_OF_INPUT) break
                actual.write(buffer, 0, count)
            }
            assertArrayEquals(downloadedAudio, actual.toByteArray())
        } finally {
            source.close()
            download.delete()
        }
    }

    @Test fun incompleteMobileCacheIsNotUsedAsACompleteAlternative() = fixture { f ->
        f.seed(f.key("&maxBitRate=192"), length = 1024)
        f.offline = true
        assertEquals(f.key(), offlinePlaybackCacheKey(f.cache, f.key()))
        assertThrows(IOException::class.java) { f.read(f.key()) }
        assertEquals(0, f.upstreamOpens)
    }

    @Test fun preloadsActualNextItemWhenCurrentHasEnoughBufferedAudioDespiteCacheGap() = fixture { f ->
        val current = f.key()
        val sequential = f.key(song = "sequential")
        val shuffled = f.key(song = "shuffled")
        // A declared length and a cached tail still leave an uncached middle range.
        f.seed(current, length = 1024)
        f.seed(current, length = 1024, position = f.audio.size - 1024)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val job = Job()
        val listener = NextTrackPreloader(CoroutineScope(job + Dispatchers.Main.immediate), f.cache, f.factory()) { it }
        var player: ExoPlayer? = null
        lateinit var playing: Player
        val events = Player.Events(FlagSet.Builder().build())
        val durationMs = 120_000L
        var positionMs = 20_000L
        var bufferedMs = 64_999L

        try {
            instrumentation.runOnMainSync {
                val activePlayer = ExoPlayer.Builder(f.context).build()
                player = activePlayer
                // Drive the preload listener independently of the renderer's look-ahead.
                playing = object : ForwardingPlayer(activePlayer) {
                    override fun isPlaying(): Boolean = true
                    override fun getPlaybackState(): Int = Player.STATE_READY
                    override fun getCurrentPosition(): Long = positionMs
                    override fun getBufferedPosition(): Long = bufferedMs
                    override fun getDuration(): Long = durationMs
                }
                activePlayer.setMediaItems(listOf(current, sequential, shuffled).map { key ->
                    MediaItem.Builder().setUri(f.url).setCustomCacheKey(key).build()
                })
                activePlayer.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(intArrayOf(0, 2, 1), 0L))
                listener.onEvents(playing, events)
            }
            runBlocking { delay(1_250) }
            assertEquals(0, f.upstreamOpens)

            instrumentation.runOnMainSync {
                playing.shuffleModeEnabled = true
                listener.onEvents(playing, events)
                // Reaching the high watermark need not produce a player callback.
                bufferedMs = 65_000L
            }
            runBlocking {
                withTimeout(5_000) { while (!f.cache.isComplete(shuffled)) delay(20) }
            }
            assertEquals(1, f.upstreamOpens)
            assertFalse(f.cache.keys.contains(sequential))
            assertFalse(f.cache.isComplete(current))

            instrumentation.runOnMainSync {
                positionMs = 110_000L
                bufferedMs = 119_000L
                playing.shuffleModeEnabled = false
                listener.onEvents(playing, events)
            }
            runBlocking { delay(1_250) }
            assertEquals(1, f.upstreamOpens)

            // The entire last ten seconds suffice, even though they are below both watermarks.
            instrumentation.runOnMainSync { bufferedMs = durationMs }
            runBlocking {
                withTimeout(5_000) { while (!f.cache.isComplete(sequential)) delay(20) }
            }
            assertEquals(2, f.upstreamOpens)
            assertArrayEquals(f.audio, f.read(sequential))
            assertEquals(2, f.upstreamOpens)
            assertFalse(f.cache.isComplete(current))
        } finally {
            runBlocking { job.cancelAndJoin() }
            instrumentation.runOnMainSync { player?.release() }
        }
    }

    @Test fun lowBufferAndSeekCancelPreloadUntilHighWatermarkReturns() = fixture { f ->
        val current = f.key()
        val next = f.key(song = "next")
        val upstreamReading = List(2) { CountDownLatch(1) }
        val upstreamClosed = List(2) { CountDownLatch(1) }
        val releaseRead = CountDownLatch(1)
        val sources = f.factory { upstream ->
            object : DataSource by upstream {
                private var blockedAttempt: Int? = null

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    val attempt = f.upstreamOpens - 1
                    val reading = upstreamReading.getOrNull(attempt) ?: return upstream.read(buffer, offset, length)
                    blockedAttempt = attempt
                    reading.countDown()
                    try {
                        releaseRead.await(10, TimeUnit.SECONDS)
                    } catch (interrupted: InterruptedException) {
                        throw InterruptedIOException("Preload read interrupted").apply { initCause(interrupted) }
                    }
                    throw IOException("Test released the blocked read")
                }

                override fun close() {
                    try {
                        upstream.close()
                    } finally {
                        blockedAttempt?.let { upstreamClosed[it].countDown() }
                    }
                }
            }
        }
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val job = Job()
        val listener = NextTrackPreloader(CoroutineScope(job + Dispatchers.Main.immediate), f.cache, sources) { it }
        var player: ExoPlayer? = null
        lateinit var playing: Player
        var positionMs = 0L
        var bufferedMs = 45_000L

        try {
            instrumentation.runOnMainSync {
                val activePlayer = ExoPlayer.Builder(f.context).build()
                player = activePlayer
                playing = object : ForwardingPlayer(activePlayer) {
                    override fun isPlaying(): Boolean = true
                    override fun getPlaybackState(): Int = Player.STATE_READY
                    override fun getCurrentPosition(): Long = positionMs
                    override fun getBufferedPosition(): Long = bufferedMs
                    override fun getDuration(): Long = 120_000L
                }
                activePlayer.setMediaItems(listOf(current, next).map { key ->
                    MediaItem.Builder().setUri(f.url).setCustomCacheKey(key).build()
                })
                listener.onEvents(playing, Player.Events(FlagSet.Builder().build()))
            }
            assertTrue("Preload must begin with a 45-second buffer", upstreamReading[0].await(5, TimeUnit.SECONDS))

            instrumentation.runOnMainSync { positionMs = 25_000L }
            assertFalse("Exactly 20 seconds keeps the active request", upstreamClosed[0].await(750, TimeUnit.MILLISECONDS))
            instrumentation.runOnMainSync { positionMs++ }
            assertTrue("Below 20 seconds the blocked request must be released", upstreamClosed[0].await(3, TimeUnit.SECONDS))

            instrumentation.runOnMainSync { bufferedMs = positionMs + 30_000L }
            runBlocking { delay(750) }
            assertEquals(1, f.upstreamOpens)

            instrumentation.runOnMainSync { bufferedMs = positionMs + 45_000L }
            assertTrue("Refilling the buffer must restart preload", upstreamReading[1].await(5, TimeUnit.SECONDS))

            instrumentation.runOnMainSync {
                positionMs += 15_000L // 30 seconds remain buffered and playback stays READY.
                listener.onEvents(playing, Player.Events(FlagSet.Builder().add(Player.EVENT_POSITION_DISCONTINUITY).build()))
            }
            assertTrue("Seeking must release the request above the low watermark", upstreamClosed[1].await(3, TimeUnit.SECONDS))
            runBlocking { delay(750) }
            assertEquals(2, f.upstreamOpens)

            instrumentation.runOnMainSync { bufferedMs = positionMs + 45_000L }
            runBlocking {
                withTimeout(5_000) { while (!f.cache.isComplete(next)) delay(20) }
            }
            assertEquals(3, f.upstreamOpens)
        } finally {
            releaseRead.countDown()
            runBlocking { job.cancelAndJoin() }
            instrumentation.runOnMainSync { player?.release() }
        }
    }

    @Test fun otherAccountsSongsAndServersCannotSupplyOfflineAudio() = fixture { f ->
        f.seed(f.key("&maxBitRate=192", user = "bob"))
        f.seed(f.key("&maxBitRate=192", song = "another-song"))
        f.seed(f.key("&maxBitRate=192").replace("music.invalid", "another.invalid"))
        f.offline = true
        assertEquals(f.key(), offlinePlaybackCacheKey(f.cache, f.key()))
        assertThrows(IOException::class.java) { f.read(f.key()) }
        assertEquals(0, f.upstreamOpens)
    }

    @Test fun exactCachedAudioSurvivesAuthenticationRefresh() = fixture { f ->
        f.seed(playbackCacheKey("song", f.url.replace("t=fresh&s=new", "t=old&s=old"))!!)
        f.offline = true
        assertArrayEquals(f.audio, f.read(f.key()))
        assertEquals(0, f.upstreamOpens)
    }

    @Test fun cachedMobileAudioDecodesAndPlaysToEndOffline() = fixture { f ->
        f.seed(f.key("&maxBitRate=192"))
        f.offline = true
        val done = CountDownLatch(1)
        val failure = AtomicReference<PlaybackException>()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        var player: ExoPlayer? = null
        try {
            instrumentation.runOnMainSync {
                val activePlayer = ExoPlayer.Builder(f.context)
                    .setMediaSourceFactory(DefaultMediaSourceFactory(f.factory())).build()
                player = activePlayer
                activePlayer.volume = 0f
                activePlayer.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_ENDED) done.countDown()
                    }
                    override fun onPlayerError(error: PlaybackException) {
                        failure.set(error)
                        done.countDown()
                    }
                })
                activePlayer.setMediaItem(MediaItem.Builder().setUri(f.url).setCustomCacheKey(f.key()).build())
                activePlayer.prepare()
                activePlayer.play()
            }
            assertTrue("Cached audio must play to completion", done.await(15, TimeUnit.SECONDS))
            assertNull(failure.get())
            assertEquals(0, f.upstreamOpens)
        } finally { instrumentation.runOnMainSync { player?.release() } }
    }

    @Test fun disconnectDuringSeekDoesNotMixQualityByteOffsets() = fixture { f ->
        f.seed(f.key("&maxBitRate=192"))
        val source = f.factory().createDataSource()
        val request = DataSpec.Builder().setUri(f.url).setKey(f.key()).build()
        try {
            source.open(request)
            source.read(ByteArray(1024), 0, 1024)
            source.close()
            f.offline = true
            assertThrows(IOException::class.java) { source.open(request.subrange(2048)) }
            assertEquals(1, f.upstreamOpens)
        } finally { source.close() }
    }

    @Test fun evictedAlternativeCannotBeRefilledWithOriginalQualityBytes() = fixture { f ->
        val mobile = f.key("&maxBitRate=192")
        f.seed(mobile)
        f.offline = true
        val source = f.factory().createDataSource()
        val request = DataSpec.Builder().setUri(f.url).setKey(f.key()).build()
        try {
            source.open(request)
            source.read(ByteArray(1024), 0, 1024)
            source.close()
            f.offline = false
            f.cache.removeResource(mobile)
            assertThrows(IOException::class.java) { source.open(request.subrange(2048)) }
            assertEquals(0, f.upstreamOpens)
        } finally { source.close() }
    }

    private fun fixture(block: (Fixture) -> Unit) {
        val f = Fixture()
        try { block(f) } finally { f.close() }
    }

    private class Fixture {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "offline-playback-${UUID.randomUUID()}")
        val provider = StandaloneDatabaseProvider(context)
        var cache = SimpleCache(directory, NoOpCacheEvictor(), provider)
        // One second of silent PCM WAV, usable by the actual ExoPlayer decoder.
        val audio = ByteBuffer.allocate(32_044).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(32_036); put("WAVEfmt ".toByteArray())
            putInt(16); putShort(1); putShort(1); putInt(16_000); putInt(32_000)
            putShort(2); putShort(16); put("data".toByteArray()); putInt(32_000)
        }.array()
        var allowWrites = true
        var offline = false
        private val opens = AtomicInteger()
        val upstreamOpens get() = opens.get()
        val url = "https://music.invalid/rest/stream.view?u=alice&id=song&t=fresh&s=new"

        fun key(quality: String = "", song: String = "song", user: String = "alice"): String =
            playbackCacheKey(song, url.replace("u=alice", "u=$user") + quality)!!

        fun seed(key: String, audio: ByteArray = this.audio, length: Int = audio.size, position: Int = 0) {
            val source = CacheDataSource.Factory().setCache(cache)
                .setUpstreamDataSourceFactory { ByteArrayDataSource(audio) }.createDataSource()
            try {
                source.open(DataSpec.Builder().setUri(url).setKey(key).setPosition(position.toLong()).build())
                val buffer = ByteArray(length)
                var offset = 0
                while (offset < length) {
                    val count = source.read(buffer, offset, length - offset)
                    check(count != C.RESULT_END_OF_INPUT)
                    offset += count
                }
            } finally { source.close() }
        }

        fun reopen() {
            cache.release()
            cache = SimpleCache(directory, NoOpCacheEvictor(), provider)
        }

        fun factory(wrapUpstream: (DataSource) -> DataSource = { it }): PlaybackDataSourceFactory {
            val upstream = DataSource.Factory {
                val bytes = ByteArrayDataSource(audio)
                wrapUpstream(object : DataSource by bytes {
                    override fun open(dataSpec: DataSpec): Long {
                        opens.incrementAndGet()
                        if (offline) throw IOException("Test network is disconnected")
                        return bytes.open(dataSpec)
                    }
                })
            }
            return PlaybackDataSourceFactory(
                cache = cache,
                directFactory = upstream,
                isOffline = { offline },
                canWrite = { allowWrites },
            )
        }

        fun read(key: String): ByteArray {
            val source = factory().createDataSource()
            try {
                source.open(DataSpec.Builder().setUri(Uri.parse(url)).setKey(key).build())
                val result = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (true) {
                    val count = source.read(buffer, 0, buffer.size)
                    if (count == C.RESULT_END_OF_INPUT) break
                    result.write(buffer, 0, count)
                }
                return result.toByteArray()
            } finally { source.close() }
        }

        fun close() {
            cache.release()
            provider.close()
            directory.deleteRecursively()
        }
    }
}
