package com.cleartune.app.charts

import com.cleartune.core.datastore.ChartSettings
import com.cleartune.core.model.*
import com.cleartune.core.network.ChartApi
import com.cleartune.core.network.ChartPlatformException
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Properties

/** Host-only tests. Keys are never forwarded to Android, Gradle arguments or test output. */
class KeyedChartsLiveTest {
    private val api = ChartApi()
    private val policy = ChartSettings(enabled = true)

    @Before fun liveOnly() = assumeTrue(System.getenv("CLEARTUNE_LIVE_CHARTS") == "1")

    private fun credential(name: String): String {
        System.getenv(name)?.trim()?.takeIf(String::isNotEmpty)?.let { return it }
        val path = listOf(File("local.properties"), File("../local.properties")).firstOrNull(File::isFile)
        val props = Properties()
        path?.inputStream()?.use { props.load(it) }
        return props.getProperty(name).orEmpty().trim()
    }

    private fun required(name: String) = credential(name).also { check(it.isNotBlank()) { "请在本机配置 $name" } }

    @Test fun invalidKeysAreReportedByTheLiveServices() {
        val jamendo = assertThrows(ChartPlatformException::class.java) { api.load(MusicChart.WEEK, "not-a-valid-client") }
        assertEquals(5, jamendo.code)
        val last = assertThrows(ChartPlatformException::class.java) { api.load(MusicChart.TOP, "not-a-valid-key") }
        assertEquals(10, last.code)
    }

    @Test fun jamendoLoadsBothBoardsAndMatchesAStream() {
        val key = required("JAMENDO_CLIENT_ID")
        for (board in listOf(MusicChart.WEEK, MusicChart.MONTH)) {
            val rows = api.load(board, key)
            val direct = rows.firstNotNullOf { it.direct() }
            assertEquals(direct, selectVersion(direct.entry, policy, emptyList(), null, emptyList())?.chart)
            api.checkStream(MusicSource.JAMENDO, direct.sourceId, key)
            // Remove the direct identifier so this also exercises searching and automatic matching.
            val metadata = direct.entry.copy(directId = null)
            val candidates = api.search(metadata, MusicSource.JAMENDO, key)
            assertTrue("搜索未返回榜单中的同一录音", candidates.any {
                it.sourceId == direct.sourceId && metadata.matches(it.title, it.artist, it.seconds)
            })
            val exact = candidates.filter { metadata.matches(it.title, it.artist, it.seconds) }
            assertEquals(exact.singleOrNull(), selectVersion(metadata, policy, emptyList(), null, candidates)?.chart)
            println("Jamendo ${board.title} rows=${rows.size}, exact=${exact.size}, stream=readable")
        }
    }

    @Test fun lastFmLoadsMetadataAndResolvesSampledRows() {
        val rows = api.load(MusicChart.TOP, required("LASTFM_API_KEY"))
        assertTrue(rows.all { it.direct() == null })
        val jamendo = credential("JAMENDO_CLIENT_ID")
        val sources = listOf(MusicSource.AUDIUS) + if (jamendo.isNotEmpty()) listOf(MusicSource.JAMENDO) else emptyList()
        val configured = policy.copy(order = sources, providers = sources.toSet())
        var playable = 0
        for (entry in rows.take(3)) {
            val versions = sources.flatMap { api.search(entry, it, if (it == MusicSource.JAMENDO) jamendo else "") }
            val expected = sources.firstNotNullOfOrNull { source -> versions.singleOrNull {
                it.source == source && entry.matches(it.title, it.artist, it.seconds)
            } }
            val resolved = selectVersion(entry, configured, emptyList(), null, versions)?.chart
            assertEquals(expected, resolved)
            if (resolved != null) {
                api.checkStream(resolved.source, resolved.sourceId, if (resolved.source == MusicSource.JAMENDO) jamendo else "")
                playable++
            }
            val local = Song("local-fixture", entry.title, artistName = entry.artist, durationSeconds = entry.duration)
            assertEquals(local.id, selectVersion(entry, configured, entry.libraryMatches(listOf(local)), null, versions)?.id)
        }
        println("Last.fm rows=${rows.size}, checked=${rows.take(3).size}, externalPlayable=$playable")
    }
}
