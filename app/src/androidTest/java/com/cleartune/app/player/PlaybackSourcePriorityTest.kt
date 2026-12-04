package com.cleartune.app.player

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.cleartune.app.auth.AccountSession
import com.cleartune.core.database.DatabaseFactory
import com.cleartune.core.database.DownloadEntity
import com.cleartune.core.database.toEntity
import com.cleartune.core.model.ChartEntry
import com.cleartune.core.model.MusicChart
import com.cleartune.core.database.QueueItemEntity
import com.cleartune.core.model.fromChart
import com.cleartune.core.player.PlayerUiState
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.model.ServerCredentials
import com.cleartune.core.model.ServerProfile
import com.cleartune.core.model.Song
import com.cleartune.core.model.accountStorageKey
import com.cleartune.core.datastore.MobileAudioQuality
import com.cleartune.core.network.OpenSubsonicApiFactory
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PlaybackSourcePriorityTest {
    @Test fun chartPlayDoesNotKeepOrSyncAQueue() = fixture { f ->
        val entry = ChartEntry(MusicChart.TRENDING, "same", "Track", "Artist", directId = "abc")
        val external = entry.direct()!!.externalSong()
        val local = f.song.fromChart(entry)
        f.session.database.mediaDao().upsertSongs(listOf(f.song.toEntity()))
        f.repository.persistQueue(PlayerUiState(queue = listOf(f.song), currentIndex = 0, positionMs = 7800))
        assertEquals(7800L, f.repository.restoreQueue()!!.positionMs)
        f.repository.discardLibraryQueue()
        val state = PlayerUiState(queue = listOf(external, local), currentIndex = 0, positionMs = 19000)
        f.repository.persistQueue(state)
        assertNull(f.repository.restoreQueue())
        assertNull(f.repository.newerServerQueue())
        val url = Uri.parse(f.repository.urls(listOf(external), PlaybackNetwork.OTHER)!!.streams.getValue(external.id))
        assertEquals("ctchart", url.scheme)
        assertEquals(f.session.accountKey, url.host)
        assertEquals(listOf("AUDIUS", "abc"), url.pathSegments)
        f.session.revoke()
        f.repository.saveServerQueue(state)
        f.repository.saveServerQueue(PlayerUiState(queue = listOf(local), currentSong = local))
        assertTrue(f.session.database.activityDao().pendingMutations().isEmpty())
    }

    @Test fun upgradeDropsParkedAndMixedQueuesAndKeepsOnlyAnActivePureLibrary() = fixture { f ->
        val dao = f.session.database.queueDao()
        fun row(queue: String, song: String, i: Int = 0) = QueueItemEntity(queueId = queue, songId = song,
            position = i, isCurrent = i == 0, playbackPositionMs = 4200, updatedAt = 1)
        for (active in listOf("charts", "current")) {
            dao.upsert(listOf(row("current", f.song.id), row("charts", "ct-queue:0:old"), row("active-music", active)))
            repeat(2) { f.repository.discardLegacyQueues() }
            assertTrue(dao.queue("charts").isEmpty())
            assertTrue(dao.queue("active-music").isEmpty())
            assertEquals(if (active == "current") listOf(f.song.id) else emptyList(), dao.queue().map { it.songId })
        }
        dao.upsert(listOf(row("current", "ct-queue:1:old", 1)))
        f.repository.discardLegacyQueues()
        assertTrue(dao.queue().isEmpty())
    }

    @Test fun mobileBitrateSurvivesOfflineRepositoryRecreation() = fixture { f ->
        f.preferences.setMobileAudioQuality(MobileAudioQuality.RATE_192)
        assertEquals("192", f.stream(PlaybackNetwork.MOBILE).getQueryParameter("maxBitRate"))
        val restored = PlaybackRepository(f.context, f.session, OpenSubsonicApiFactory(), AppPreferences(f.context))
        val offline = restored.urls(listOf(f.song), PlaybackNetwork.OFFLINE)!!
        assertEquals("192", Uri.parse(offline.streams.getValue(f.song.id)).getQueryParameter("maxBitRate"))
        f.preferences.setMobileAudioQuality(MobileAudioQuality.RATE_128)
        assertEquals("128", f.stream(PlaybackNetwork.OFFLINE).getQueryParameter("maxBitRate"))
    }

    @Test fun wifiOriginalAndMobileRawBothKeepTheirFormatOffline() = fixture { f ->
        f.preferences.setMobileAudioQuality(MobileAudioQuality.ORIGINAL)
        assertEquals("raw", f.stream(PlaybackNetwork.MOBILE).getQueryParameter("format"))
        assertEquals("raw", f.stream(PlaybackNetwork.OFFLINE).getQueryParameter("format"))
        assertNull(f.stream(PlaybackNetwork.OTHER).getQueryParameter("format"))
        f.preferences.setMobileAudioQuality(MobileAudioQuality.RATE_320)
        assertNull(f.stream(PlaybackNetwork.OFFLINE).getQueryParameter("maxBitRate"))
        assertNull(f.stream(PlaybackNetwork.OFFLINE).getQueryParameter("format"))
    }

    @Test fun validDownloadWinsOnEveryNetworkAndDoesNotChangeStreamingPreference() = fixture { f ->
        f.preferences.setMobileAudioQuality(MobileAudioQuality.RATE_192)
        f.stream(PlaybackNetwork.MOBILE)
        f.download()
        for (network in PlaybackNetwork.entries) {
            assertEquals(Uri.fromFile(f.file), f.stream(network))
        }
        assertEquals(true, f.preferences.lastPlaybackUsedMobileQuality(f.session.accountKey))
        assertEquals("COMPLETED", f.session.database.downloadDao().forSong(f.song.id)!!.state)
    }

    @Test fun missingOrTruncatedDownloadFallsBackToCurrentBitrate() = fixture { f ->
        f.preferences.setMobileAudioQuality(MobileAudioQuality.RATE_192)
        f.stream(PlaybackNetwork.MOBILE)
        f.download()
        f.file.delete()
        assertEquals("192", f.stream(PlaybackNetwork.OFFLINE).getQueryParameter("maxBitRate"))
        assertEquals("FAILED", f.session.database.downloadDao().forSong(f.song.id)!!.state)
        f.download()
        f.file.writeBytes(byteArrayOf(1))
        assertEquals("192", f.stream(PlaybackNetwork.OFFLINE).getQueryParameter("maxBitRate"))
        assertEquals("FAILED", f.session.database.downloadDao().forSong(f.song.id)!!.state)
    }

    @Test fun unfinishedDownloadNeverOverridesPlaybackCache() = fixture { f ->
        f.preferences.setMobileAudioQuality(MobileAudioQuality.RATE_320)
        f.download(state = "PAUSED")
        assertEquals("320", f.stream(PlaybackNetwork.OFFLINE).getQueryParameter("maxBitRate"))
        assertEquals("PAUSED", f.session.database.downloadDao().forSong(f.song.id)!!.state)
    }

    @Test fun lastStreamingNetworkIsAccountScoped() = fixture { f ->
        f.preferences.setMobileAudioQuality(MobileAudioQuality.RATE_128)
        f.preferences.setLastPlaybackUsedMobileQuality("other-${f.session.accountKey}", false)
        assertEquals("128", f.stream(PlaybackNetwork.OFFLINE).getQueryParameter("maxBitRate"))
        f.stream(PlaybackNetwork.MOBILE)
        assertEquals(false, f.preferences.lastPlaybackUsedMobileQuality("other-${f.session.accountKey}"))
    }

    @Test fun revokedAccountCannotPlayItsDownload() = fixture { f ->
        f.download()
        f.session.revoke()
        assertNull(f.repository.urls(listOf(f.song), PlaybackNetwork.OFFLINE))
    }

    private fun fixture(block: suspend (Fixture) -> Unit) = runBlocking {
        val f = Fixture()
        val originalQuality = f.preferences.settings.first().mobileAudioQuality
        try { block(f) } finally {
            f.preferences.setMobileAudioQuality(originalQuality)
            f.session.database.close()
            f.context.deleteDatabase("cleartune_account_${f.session.accountKey}.db")
            f.file.delete()
        }
    }

    private class Fixture {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = AppPreferences(context)
        private val url = "https://${UUID.randomUUID()}.invalid/"
        private val credentials = ServerCredentials(url, "offline-test", "test")
        val session = AccountSession(credentials,
            ServerProfile(url, "offline-test", "test", "1", "1.16.1", true), "test",
            DatabaseFactory.create(context, accountStorageKey(url, "offline-test")))
        val repository = PlaybackRepository(context, session, OpenSubsonicApiFactory(), preferences)
        val song = Song("song", "Offline priority test")
        val file = File(context.cacheDir, "priority-${UUID.randomUUID()}.wav")

        suspend fun stream(network: PlaybackNetwork): Uri =
            Uri.parse(repository.urls(listOf(song), network)!!.streams.getValue(song.id))

        suspend fun download(state: String = "COMPLETED") {
            file.writeBytes(ByteArray(100) { 1 })
            session.database.downloadDao().upsert(DownloadEntity(
                requestId = "test", songId = song.id, state = state, bytesDownloaded = 100,
                totalBytes = 100, localUri = Uri.fromFile(file).toString(), failureReason = null,
                updatedAt = System.currentTimeMillis(),
            ))
        }
    }
}
