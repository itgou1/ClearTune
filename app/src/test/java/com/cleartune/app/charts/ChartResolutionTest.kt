package com.cleartune.app.charts

import com.cleartune.core.datastore.ChartSettings
import com.cleartune.core.model.*
import com.cleartune.core.network.ChartApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test

class ChartResolutionTest {
    private val settings = ChartSettings(enabled = true)
    private val entry = ChartEntry(MusicChart.GLOBAL, "id", "星空", "艺人", 180)
    private val local = Song("library", entry.title, artistName = entry.artist, durationSeconds = 180)
    private fun version(source: MusicSource, id: String) =
        ChartVersion(entry, source, id, entry.title, entry.artist, entry.duration)

    @Test fun localMatchPreservesRealLibraryIdAndRights() {
        val match = selectVersion(entry, settings, entry.libraryMatches(listOf(local)), null, emptyList())!!
        assertFalse(match.external)
        assertEquals(local.id, match.id)
        assertEquals(entry, match.chart?.entry)
        assertEquals(MusicQueue.CHART, match.musicQueue)
        assertEquals(MusicQueue.LIBRARY, local.musicQueue)
        assertFalse(listOf(match).allowsServerQueue())
        assertTrue(listOf(local).allowsServerQueue())
    }

    @Test fun ambiguousOrDifferentRecordingRequiresAChoice() {
        val copies = entry.libraryMatches(listOf(local, local.copy(id = "copy"), local.copy(id = "long", durationSeconds = 200)))
        assertEquals(2, copies.size)
        assertNull(selectVersion(entry, settings, copies, null, emptyList()))
        val selected = selectVersion(entry, settings, copies, copies.last().chart, emptyList())
        assertEquals("copy", selected?.id)
        assertTrue(entry.libraryMatches(listOf(local.copy(isRadio = true), local.copy(id = "device:4"))).isEmpty())
    }

    @Test fun rememberedExternalMustBelongToEntryAndEnabledProvider() {
        val choice = version(MusicSource.AUDIUS, "abc")
        assertTrue(selectVersion(entry, settings, emptyList(), choice, emptyList())!!.external)
        assertNull(selectVersion(entry, settings.copy(providers = emptySet()), emptyList(), choice, emptyList()))
        assertNull(selectVersion(entry.copy(key = "other"), settings, emptyList(), choice, emptyList()))
    }

    @Test fun automaticSearchRespectsPriorityAmbiguityAndOptOut() {
        val alternatives = listOf(version(MusicSource.JAMENDO, "j"), version(MusicSource.AUDIUS, "a"))
        assertEquals("a", selectVersion(entry, settings, emptyList(), null, alternatives)?.chart?.sourceId)
        assertEquals("j", selectVersion(entry, settings, emptyList(), null, alternatives + version(MusicSource.AUDIUS, "b"))?.chart?.sourceId)
        assertNull(selectVersion(entry, settings.copy(automatic = false), emptyList(), null, alternatives))
    }

    @Test fun linkedCommentaryRemainsAvailableForManualSelectionOnly() {
        val bili = entry.copy(board = MusicChart.HOT, directId = "BV1:44", videoTitle = "艺人 星空 解说")
        assertNull(selectVersion(bili, settings, emptyList(), null, emptyList()))
        assertEquals("BV1:44", selectVersion(bili, settings, emptyList(), bili.direct(), emptyList())?.chart?.sourceId)
    }

    @Test fun keyedBoardsResolveDirectAndMatchedStreamsWithSimulatedPlatformResponses() {
        val stream = "https://audio.example.invalid/rain"
        val track = """{"id":"42","name":"Rain","artist_name":"Blue","duration":180,"audio":"$stream"}"""
        val requested = mutableListOf<String>()
        val api = ChartApi { url ->
            requested += url
            val response = when {
                "chart.gettoptracks" in url -> """{"tracks":{"track":[{"url":"last-row","name":"Rain","artist":{"name":"Blue"},"duration":"180"}]}}"""
                "api.jamendo.com/" in url -> """{"headers":{"code":0},"results":[$track]}"""
                else -> error("Unexpected simulated platform")
            }
            Json.parseToJsonElement(response).jsonObject
        }
        for ((board, period) in listOf(MusicChart.WEEK to "week", MusicChart.MONTH to "month")) {
            val row = api.load(board, "fixture").single()
            assertTrue(requested.last().contains("order=popularity_$period"))
            val direct = selectVersion(row, settings, emptyList(), null, emptyList())!!.chart!!
            assertEquals(row, direct.entry)
            assertEquals(stream, api.stream(direct.source, direct.sourceId, "fixture"))
        }
        val row = api.load(MusicChart.TOP, "fixture").single()
        assertNull(selectVersion(row, settings, emptyList(), null, emptyList()))
        val candidates = api.search(row, MusicSource.JAMENDO, "fixture")
        val match = selectVersion(row, settings, emptyList(), null, candidates)!!.chart!!
        assertEquals(row, match.entry)
        assertEquals(stream, api.stream(match.source, match.sourceId, "fixture"))
        assertNull(selectVersion(row, settings, emptyList(), null, candidates + match.copy(sourceId = "another")))
    }

    @Test fun queueIdentityIncludesBoardAndDoesNotSyncMixedQueues() {
        val recording = version(MusicSource.AUDIUS, "a")
        assertNotEquals(recording.externalSong().id, recording.copy(entry = entry.copy(board = MusicChart.TOP)).externalSong().id)
        assertFalse(listOf(local, recording.externalSong()).allowsServerQueue())
    }
}
