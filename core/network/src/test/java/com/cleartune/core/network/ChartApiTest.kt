package com.cleartune.core.network

import com.cleartune.core.model.*
import kotlinx.serialization.json.*
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class ChartApiTest {
    private fun json(text: String) = Json.parseToJsonElement(text).jsonObject

    @Test fun biliBoardsSelectLatestPeriodAndKeepOfficialRankOrder() {
        for ((board, type) in listOf(MusicChart.HOT to 1, MusicChart.REMIX to 3)) {
            val requests = mutableListOf<String>()
            val api = ChartApi { url ->
                requests += url
                if (url.contains("all_period")) json("""{"data":{"list":{"2025":[{"publish_time":1,"ID":51}],"2026":[{"publish_time":9,"ID":72}]}}}""")
                else json("""{"data":{"list":[{"rank":2,"music_id":9,"music_title":"Second","related_archive":{"bvid":"BVx"}},{"rank":1,"music_id":1,"music_title":"First","singer":"A","arc_list":[{"bvid":"BVabc","first_cid":88,"title":"First by A"}]}]}}""")
            }
            val rows = api.load(board)
            assertTrue(requests.first().endsWith("list_type=$type"))
            assertTrue(requests.last().endsWith("list_id=72"))
            assertEquals(listOf("First", "Second"), rows.map { it.title })
            assertEquals("BVabc:88", rows.first().direct()?.sourceId)
            assertNull(rows.last().direct())
        }
    }

    @Test fun biliOnlyAcceptsAudioAndUsesReferencedPart() {
        val api = ChartApi { url ->
            assertTrue(url.contains("cid=44"))
            json("""{"data":{"dash":{"video":[{"baseUrl":"https://video.invalid"}],"audio":[{"mimeType":"audio/mp4","bandwidth":2,"baseUrl":"https://audio.invalid/two"},{"mimeType":"audio/mp4","bandwidth":1,"baseUrl":"https://audio.invalid/one"}]}}}""")
        }
        assertEquals("https://audio.invalid/two", api.stream(MusicSource.BILI, "BVabc:44", ""))
        for (audio in listOf("[]", """[{"mimeType":"video/mp4","baseUrl":"https://video.invalid"}]""",
            """[{"mimeType":"audio/mp4","baseUrl":"http://audio.invalid"}]""")) {
            val unavailable = ChartApi { json("""{"data":{"dash":{"audio":$audio}}}""") }
            assertThrows(IOException::class.java) { unavailable.stream(MusicSource.BILI, "BVabc:44", "") }
        }
    }

    @Test fun gatedTracksAndMetadataBoardsHaveNoDirectVersion() {
        val audius = ChartApi { json("""{"data":[{"id":"a","title":"Gated","is_stream_gated":true},{"id":"b","title":"Open","is_streamable":true}]}""") }
        assertEquals(listOf(null,"b"), audius.load(MusicChart.TRENDING).map { it.direct()?.sourceId })
        val listen = ChartApi { json("""{"payload":{"recordings":[{"recording_mbid":"x","artist_name":"Alice","track_name":"Song"},{"recording_mbid":null,"artist_name":"Bob","track_name":"Song"}]}}""") }
        assertEquals(2, listen.load(MusicChart.GLOBAL).size)
        assertTrue(listen.load(MusicChart.GLOBAL).all { it.direct() == null })
        val last = ChartApi { url ->
            assertTrue(url.contains("api_key=a%26b"))
            json("""{"tracks":{"track":[{"url":"track-url","name":"Song","artist":{"name":"Alice"}}]}}""")
        }
        assertNull(last.load(MusicChart.TOP, "a&b").single().direct())
    }

    @Test fun missingCredentialsDoNotTriggerNetworkRequests() {
        val api = ChartApi { error("unexpected request") }
        for (board in listOf(MusicChart.TOP, MusicChart.WEEK, MusicChart.MONTH)) {
            assertThrows(IllegalArgumentException::class.java) { api.load(board) }
        }
    }

    @Test fun credentialRejectionsRemainDistinctFromAnEmptyChartOrNoMatch() {
        val entry = ChartEntry(MusicChart.TOP, "row", "Song", "Artist")
        val jamendo = ChartApi { json("""{"headers":{"status":"failed","code":11,"error_message":"sensitive"},"results":[]}""") }
        for (attempt in listOf<() -> Any>({ jamendo.load(MusicChart.MONTH, "secret") },
            { jamendo.search(entry, MusicSource.JAMENDO, "secret") }, { jamendo.stream(MusicSource.JAMENDO, "1", "secret") })) {
            val error = assertThrows(ChartPlatformException::class.java) { attempt() }
            assertEquals(11, error.code)
            assertFalse(error.message.orEmpty().contains("sensitive"))
        }
        val last = ChartApi { json("""{"error":10,"message":"sensitive"}""") }
        assertEquals(10, assertThrows(ChartPlatformException::class.java) { last.load(MusicChart.TOP, "secret") }.code)
        assertTrue(ChartApi { json("""{"headers":{"code":0},"results":[]}""") }.search(entry, MusicSource.JAMENDO, "valid").isEmpty())
    }

    @Test fun jamendoSearchRetainsRecordingIdAndNeverUsesDownloadAsAudio() {
        val entry = ChartEntry(MusicChart.TOP, "lastfm", "Rain", "Blue", 180)
        val api = ChartApi { json("""{"headers":{"code":0},"results":[{"id":"42","name":"Rain","artist_name":"Blue","duration":180,"audio":"https://example.invalid/stream"},{"id":"43","name":"Rain","artist_name":"Cover","audiodownload":"https://example.invalid/file"}]}""") }
        val match = api.search(entry, MusicSource.JAMENDO, "key").single()
        assertEquals(entry, match.entry)
        assertEquals("42", match.sourceId)
        assertTrue(entry.matches(match.title, match.artist, match.seconds))
        assertEquals("https://example.invalid/stream", api.stream(match.source, match.sourceId, "key"))
    }
}
