package com.cleartune.app.player

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.cleartune.app.MainActivity
import com.cleartune.app.R
import com.cleartune.app.auth.AccountViewModels
import com.cleartune.app.auth.AuthUiState
import com.cleartune.app.auth.AuthViewModel
import com.cleartune.app.download.DownloadViewModel
import com.cleartune.app.library.MusicViewModel
import com.cleartune.core.database.DatabaseFactory
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.datastore.CredentialsStore
import com.cleartune.core.datastore.MobileAudioQuality
import com.cleartune.core.datastore.ThemeMode
import com.cleartune.core.model.DownloadState
import com.cleartune.core.model.PlaybackMode
import com.cleartune.core.model.ChartEntry
import com.cleartune.core.model.MusicChart
import com.cleartune.core.model.fromChart
import com.cleartune.core.model.accountStorageKey
import com.cleartune.core.player.PlaybackStatus
import java.io.File
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Opt-in acceptance on an empty disposable device. The cold-start pair runs in separate processes. */
class PlaybackAcceptanceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private lateinit var auth: AuthViewModel
    private lateinit var player: PlayerViewModel
    private lateinit var music: MusicViewModel
    private lateinit var downloads: DownloadViewModel

    @Before fun optIn() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("playbackAcceptance") == "true")
        instrumentation.runOnMainSync { auth = ViewModelProvider(ui.activity)[AuthViewModel::class.java] }
        await("authentication restore") { auth.state.value !is AuthUiState.Restoring }
        shell("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
    }

    @Test fun mobileCachedPlaybackSurvivesSignalLossAndRecovery() = connected { server ->
        shell("svc wifi disable")
        shell("svc data enable")
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        await("cellular transport") {
            connectivity.getNetworkCapabilities(connectivity.activeNetwork)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        }
        runBlocking { AppPreferences(context).setMobileAudioQuality(MobileAudioQuality.RATE_192) }
        instrumentation.runOnMainSync { player.play(music.libraryState.value.songs) }
        awaitPlaying()
        await("full audio buffer") { player.state.value.bufferedPositionMs >= 11_500 }
        assertTrue(server.requests.any { it.contains("stream") && it.contains("maxBitRate=192") })
        server.online = false
        server.disconnectClients()
        shell("svc data disable")
        await("no network") { connectivity.activeNetwork == null }
        instrumentation.runOnMainSync { player.play(music.libraryState.value.songs) }
        awaitPlaying()
        val position = player.state.value.positionMs
        await("offline playback progress") { player.state.value.positionMs > position + 1_000 }
        server.online = true
        shell("svc data enable")
        await("network recovery") { connectivity.activeNetwork != null }
        instrumentation.runOnMainSync { player.play(music.libraryState.value.songs, 1) }
        awaitPlaying("accept-1")
    }

    @Test fun failedStreamCanBeRetriedAfterConnectionReturns() = connected { server ->
        server.online = false
        instrumentation.runOnMainSync { player.play(music.libraryState.value.songs) }
        await("network failure", 30_000) { player.state.value.status == PlaybackStatus.ERROR }
        server.online = true
        // The visible play button must actually retry a failed preparation.
        instrumentation.runOnMainSync { player.togglePlayPause() }
        awaitPlaying()
    }

    @Test fun selectingCurrentSongRebuildsEvenWhilePausedOrPlaying() = connected { _ ->
        val songs = music.libraryState.value.songs
        instrumentation.runOnMainSync { player.play(songs, 1) }
        awaitPlaying(songs[1].id)
        for (pause in listOf(false, true)) {
            instrumentation.runOnMainSync { if (pause) player.togglePlayPause(); player.seekTo(8000) }
            await("seek before reselecting") { player.state.value.positionMs >= 8000 }
            instrumentation.runOnMainSync { player.play(songs, 1) }
            await("selected row starts at zero") { player.state.value.currentSong?.id == songs[1].id &&
                player.state.value.currentIndex == 1 && player.state.value.status == PlaybackStatus.PLAYING &&
                player.state.value.positionMs < 3000 }
            assertEquals(songs.map { it.id }, player.state.value.queue.map { it.id })
        }
    }

    @Test fun lyricsModeSurvivesNextTrack() = connected { _ ->
        val songs = music.libraryState.value.songs
        instrumentation.runOnMainSync { player.play(songs) }
        awaitPlaying("accept-0")

        ui.onNodeWithText(context.getString(R.string.now_playing_compact, songs[0].title)).performClick()
        ui.onNodeWithContentDescription(context.getString(R.string.lyrics)).performClick()
        ui.onNodeWithText(context.getString(R.string.lyrics)).assertExists()

        ui.onNodeWithContentDescription(context.getString(R.string.next_song)).performClick()
        awaitPlaying("accept-1")
        ui.onNodeWithText(context.getString(R.string.lyrics)).assertExists()
    }

    @Test fun playNextOverridesEveryPlaybackModeOnce() = connected { _ ->
        val songs = music.libraryState.value.songs
        for (mode in PlaybackMode.entries) {
            instrumentation.runOnMainSync { player.play(songs) }
            awaitPlaying("accept-0")
            instrumentation.runOnMainSync {
                player.setMode(mode)
                player.playNext(songs[2])
            }
            await("forced next is physically queued in $mode") {
                val state = player.state.value
                state.queue.getOrNull(state.currentIndex + 1)?.id == "accept-2"
            }
            instrumentation.runOnMainSync { player.next() }
            awaitPlaying("accept-2")
            assertEquals(mode, player.state.value.mode)
        }
    }

    @Test fun externalPreviousSkipsAfterFiveSecondsAndRepeatedly() = connected { _ ->
        instrumentation.runOnMainSync {
            player.play(music.libraryState.value.songs, 2)
            player.setMode(PlaybackMode.REPEAT_ALL)
        }
        awaitPlaying("accept-2")
        shell("input keyevent KEYCODE_HOME")
        // Each operation used to restart the same song after the three-second threshold.
        for (id in listOf("accept-1", "accept-0", "accept-2")) {
            instrumentation.runOnMainSync { player.seekTo(5_000) }
            await("five seconds before previous") { player.state.value.positionMs >= 5_000 }
            shell("cmd media_session dispatch previous")
            awaitPlaying(id)
            android.util.Log.i("ClearTunePrev", "previous at five seconds -> $id")
        }
        for (id in listOf("accept-1", "accept-0", "accept-2")) {
            shell("cmd media_session dispatch previous")
            awaitPlaying(id)
        }
    }

    @Test fun externalPreviousMatchesPhoneInEveryPlaybackMode() = connected { _ ->
        instrumentation.runOnMainSync { player.play(music.libraryState.value.songs, 1) }
        awaitPlaying("accept-1")
        for (mode in PlaybackMode.entries) {
            instrumentation.runOnMainSync { player.setMode(mode); player.playAt(1) }
            awaitPlaying("accept-1")
            instrumentation.runOnMainSync { player.seekTo(5_000) }
            await("phone comparison position") { player.state.value.positionMs >= 5_000 }
            instrumentation.runOnMainSync { player.previous() }
            await("phone previous in $mode") { player.state.value.currentSong?.id != "accept-1" }
            val expectedId = player.state.value.currentSong!!.id
            // Keep the same queue/shuffle order when comparing the external command.
            instrumentation.runOnMainSync { player.playAt(1) }
            awaitPlaying("accept-1")
            instrumentation.runOnMainSync { player.seekTo(5_000) }
            await("external comparison position") { player.state.value.positionMs >= 5_000 }
            shell("cmd media_session dispatch previous")
            awaitPlaying(expectedId)
            android.util.Log.i("ClearTunePrev", "$mode: external and phone previous -> $expectedId")
        }
    }

    @Test fun externalPreviousAtQueueStartDoesNotRestartOrResumePausedAudio() = connected { _ ->
        val songs = music.libraryState.value.songs
        for (queue in listOf(songs, songs.take(1))) {
            instrumentation.runOnMainSync {
                player.setMode(PlaybackMode.SEQUENTIAL)
                player.play(queue)
            }
            awaitPlaying("accept-0")
            instrumentation.runOnMainSync { player.togglePlayPause(); player.seekTo(5_000) }
            await("paused at five seconds") {
                // Wait for the seek to settle, rather than accepting the last playing snapshot.
                player.state.value.status == PlaybackStatus.PAUSED && player.state.value.positionMs == 5_000L
            }
            val position = player.state.value.positionMs
            repeat(3) { shell("cmd media_session dispatch previous") }
            val dispatchedAt = android.os.SystemClock.elapsedRealtime()
            ui.waitUntil(5_000) { android.os.SystemClock.elapsedRealtime() - dispatchedAt >= 1_000 }
            assertEquals("accept-0", player.state.value.currentSong?.id)
            assertEquals(PlaybackStatus.PAUSED, player.state.value.status)
            assertEquals(position, player.state.value.positionMs)
            android.util.Log.i("ClearTunePrev", "queue size=${queue.size}: paused boundary preserved at $position ms")
        }
    }

    @Test fun playbackContinuesInBackgroundAndScreenOff() = connected { _ ->
        instrumentation.runOnMainSync { player.play(music.libraryState.value.songs) }
        awaitPlaying()
        shell("input keyevent KEYCODE_HOME")
        var position = player.state.value.positionMs
        await("background progress") { player.state.value.positionMs > position + 1_000 }
        shell("input keyevent KEYCODE_SLEEP")
        position = player.state.value.positionMs
        await("screen-off progress") { player.state.value.positionMs > position + 1_000 }
        shell("input keyevent KEYCODE_WAKEUP")
        shell("wm dismiss-keyguard")
        shell("am start -n ${context.packageName}/.MainActivity")
        awaitPlaying()
    }

    @Test fun explicitLoginOnEmptyDeviceRestoresServerLibraryQueuePaused() {
        val server = AcceptanceAudioServer(withServerQueue = true)
        try {
            connect(server)
            await("server queue imported without starting playback") {
                val state = player.state.value
                state.queue.size == 3 && state.currentIndex == 1 && state.positionMs == 4200L &&
                    state.status in setOf(PlaybackStatus.IDLE, PlaybackStatus.PAUSED)
            }
            assertEquals(listOf("accept-0", "accept-1", "accept-2"), player.state.value.queue.map { it.id })
            assertTrue(server.requests.none { it.contains("/rest/stream") })
        } finally {
            if (::player.isInitialized) logout()
            server.close()
        }
    }

    @Test fun libraryPlayNextStillStartsFromEmptyOrRadioButCannotInterruptCharts() = connected { server ->
        val songs = music.libraryState.value.songs
        fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)
        assertTrue(player.state.value.queue.isEmpty())
        main { player.playNext(songs[0]) }
        awaitPlaying(songs[0].id)
        assertEquals(listOf(songs[0].id), player.state.value.queue.map { it.id })
        val station = com.cleartune.core.model.InternetRadioStation("test", "测试电台", "${server.url}stream/radio.wav")
        main { player.playRadio(station) }
        awaitPlaying(station.playbackId)
        main { player.playNext(songs[1]) }
        awaitPlaying(songs[1].id)
        assertEquals(listOf(songs[1].id), player.state.value.queue.map { it.id })
        val chart = songs[0].fromChart(ChartEntry(MusicChart.TOP, "top", songs[0].title, songs[0].artistName))
        main { player.playChart(listOf(chart), 0, false) }
        await("chart playing") { player.state.value.currentSong?.chart == chart.chart && player.state.value.status == PlaybackStatus.PLAYING }
        main { player.playNext(songs[1]) }
        await("reject library insertion") { player.message.value == "先播放曲库歌曲，再安排下一首" }
        assertEquals(listOf(chart.chart), player.state.value.queue.map { it.chart })
    }

    @Test fun chartPlayerAndQueueRowsSkipWithoutRebuildingEditedQueue() = connected { _ ->
        val chart = music.libraryState.value.songs.map {
            it.fromChart(ChartEntry(MusicChart.TOP, it.id, it.title, it.artistName))
        }
        fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)
        main { player.playChart(chart, 0, false) }
        awaitPlaying(chart[0].id)
        main { player.move(2, 0); player.setMode(PlaybackMode.REPEAT_ALL) }
        val order = listOf(chart[2], chart[0], chart[1])
        fun checkTrack(index: Int) {
            awaitPlaying(order[index].id)
            val state = player.state.value
            assertEquals(index, state.currentIndex)
            assertEquals(order[index].chart, state.currentSong?.chart)
            assertEquals(order.map { it.chart }, state.queue.map { it.chart })
            assertEquals(PlaybackMode.REPEAT_ALL, state.mode)
        }
        await("edited chart queue") { player.state.value.currentIndex == 1 && player.state.value.mode == PlaybackMode.REPEAT_ALL }
        ui.onNodeWithText(context.getString(R.string.now_playing_compact, chart[0].title)).performClick()
        ui.onNodeWithContentDescription(context.getString(R.string.next_song)).performClick()
        checkTrack(2)
        ui.onNodeWithContentDescription(context.getString(R.string.previous_song)).performClick()
        checkTrack(1)
        ui.onNodeWithContentDescription(context.getString(R.string.play_queue)).performClick()
        ui.onNode(hasText(order[0].title) and hasClickAction() and hasAnyAncestor(hasScrollAction())).performClick()
        checkTrack(0)
    }

    @Test fun chartAndLibrarySwitchWithoutMixingEvenForIdenticalRecordingIds() = connected { _ ->
        val songs = music.libraryState.value.songs
        val chart = songs.take(2).map { it.fromChart(ChartEntry(MusicChart.TOP, it.id, it.title, it.artistName)) }
        fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)
        main { player.play(songs) }
        awaitPlaying(songs[0].id)
        main { player.togglePlayPause(); player.seekTo(8400); player.setMode(PlaybackMode.REPEAT_ONE) }
        await("library pause") { player.state.value.positionMs == 8400L && player.state.value.status == PlaybackStatus.PAUSED }
        main {
            player.charts.update(player.charts.settings.copy(enabled = true, visible = setOf(MusicChart.TOP.source), automatic = false))
            player.charts.pages[MusicChart.TOP] = com.cleartune.app.charts.ChartPage(
                chart.map { requireNotNull(it.chart).entry }, updated = System.currentTimeMillis())
            player.append(chart[0])
        }
        await("cannot enqueue unseen music") { player.message.value == "先播放榜单歌曲，再安排下一首" }
        assertTrue(player.state.value.queue.all { it.chart == null })
        ui.onNode((hasText("排行榜") or hasText("音乐排行榜")) and hasClickAction()).performClick()
        ui.onNode(hasText(MusicChart.TOP.title) and hasClickAction()).performClick()
        await("explicit chart play") { player.state.value.queue.map { it.chart } == chart.map { it.chart } &&
            player.state.value.status == PlaybackStatus.PLAYING }
        main { player.togglePlayPause(); player.seekTo(1700) }
        await("chart pause") { player.state.value.positionMs == 1700L && player.state.value.status == PlaybackStatus.PAUSED }
        ui.onNode(hasText(chart[0].title) and hasClickAction() and hasAnyAncestor(hasScrollAction())).performClick()
        await("tapping current chart row rebuilds") { player.state.value.status == PlaybackStatus.PLAYING &&
            player.state.value.positionMs < 1500 && player.state.value.currentSong?.chart == chart[0].chart }
        main { player.togglePlayPause(); player.seekTo(1700) }
        await("pause for navigation") { player.state.value.positionMs == 1700L && player.state.value.status == PlaybackStatus.PAUSED }
        shell("input keyevent KEYCODE_BACK")
        ui.onNode(hasText(MusicChart.TOP.title) and hasClickAction()).assertExists()
        shell("input keyevent KEYCODE_BACK")
        ui.onNodeWithContentDescription(context.getString(R.string.nav_library), useUnmergedTree = true).performClick()
        ui.onNode(hasText(context.getString(R.string.songs)) and hasClickAction()).performClick()
        assertTrue(ui.onAllNodes(hasText("继续收听") and hasClickAction()).fetchSemanticsNodes().isEmpty())
        assertEquals(chart[0].chart, player.state.value.currentSong?.chart)
        assertEquals(1700L, player.state.value.positionMs)
        ui.onNode(hasText(songs[0].title) and hasClickAction() and hasAnyAncestor(hasScrollAction())).performClick()
        await("song row starts fresh library queue") { player.state.value.queue.all { it.chart == null } &&
            player.state.value.queue.map { it.id } == songs.map { it.id } && player.state.value.currentIndex == 0 &&
            player.state.value.positionMs < 3000L &&
            player.state.value.status == PlaybackStatus.PLAYING }
        assertEquals(PlaybackMode.REPEAT_ONE, player.state.value.mode)
        val subset = listOf(songs[0], songs.last())
        main { player.play(subset) }
        await("same recording updates following songs") { player.state.value.queue.map { it.id } == subset.map { it.id } }
        val reordered = chart.reversed()
        main { player.playChart(reordered, 1, false) }
        await("chart starts fresh in its new order") { player.state.value.queue.map { it.chart } == reordered.map { it.chart } &&
            player.state.value.currentIndex == 1 && player.state.value.positionMs < 1500L &&
            player.state.value.status == PlaybackStatus.PLAYING }
        var undo: Long? = null
        main { undo = player.clearQueueUndoable() }
        await("chart cleared") { player.state.value.queue.isEmpty() }
        main { player.play(subset, 1) }
        awaitPlaying(subset[1].id)
        assertEquals(subset.map { it.id }, player.state.value.queue.map { it.id })
        main { player.undoQueueMutation(requireNotNull(undo)) }
        assertEquals(subset.map { it.id }, player.state.value.queue.map { it.id })
        assertTrue(player.state.value.queue.all { it.chart == null })
    }

    @Test fun rapidQueueEditsSeekingAndReturningToLibraryKeepPlaybackConsistent() = connected { _ ->
        val songs = music.libraryState.value.songs
        instrumentation.runOnMainSync {
            player.play(songs)
            player.setMode(PlaybackMode.SEQUENTIAL)
        }
        awaitPlaying()
        for (index in listOf(1, 2, 0, 2, 1)) {
            instrumentation.runOnMainSync { player.playAt(index); player.seekTo(3_000) }
            awaitPlaying(songs[index].id)
        }
        instrumentation.runOnMainSync { player.move(2, 0) }
        await("queue move") { player.state.value.queue.map { it.id } == listOf("accept-2", "accept-0", "accept-1") }
        assertEquals("accept-1", player.state.value.currentSong?.id)
        var undo: Long? = null
        instrumentation.runOnMainSync { undo = player.removeUndoable(1) }
        await("queue removal") { player.state.value.queue.size == 2 }
        instrumentation.runOnMainSync { player.undoQueueMutation(undo!!) }
        await("queue undo") { player.state.value.queue.size == 3 }
        instrumentation.runOnMainSync { player.seekTo(5_000) }
        await("seek target") { player.state.value.positionMs >= 5_000 }
        ui.onNode(hasText("音乐库") and hasClickAction()).performClick()
        awaitPlaying("accept-1")
        ui.onNode(hasText("音乐库") and hasClickAction()).assertExists()
        assertEquals(listOf("accept-2", "accept-0", "accept-1"), player.state.value.queue.map { it.id })
    }

    @Test fun prepareDownloadForColdRestart() {
        val server = AcceptanceAudioServer()
        try {
            connect(server)
            runBlocking {
                AppPreferences(context).apply {
                    setWifiOnlyDownloads(false)
                    setMobileAudioQuality(MobileAudioQuality.RATE_128)
                    setThemeMode(ThemeMode.DARK)
                }
            }
            val songs = music.libraryState.value.songs
            instrumentation.runOnMainSync { downloads.download(songs); player.play(songs, 1) }
            await("three completed downloads", 45_000) {
                downloads.downloads.value.count { it.state == DownloadState.COMPLETED } == 3
            }
            awaitPlaying("accept-1")
            instrumentation.runOnMainSync {
                player.setMode(PlaybackMode.REPEAT_ALL)
                player.seekTo(4_000)
            }
            await("position before restart") { player.state.value.positionMs >= 4_000 }
            instrumentation.runOnMainSync { player.togglePlayPause(); player.persistNow() }
            val credentials = runBlocking { CredentialsStore(context).credentials.first()!! }
            val db = DatabaseFactory.create(context, accountStorageKey(credentials.baseUrl, credentials.username))
            try { await("persisted queue") { runBlocking { db.queueDao().queue().any { it.isCurrent && it.songId == "accept-1" && it.playbackPositionMs >= 4_000 } } } }
            finally { db.close() }
            File(context.filesDir, "playback-acceptance-cold-start").writeText("ready")
        } finally { server.close() }
        // Intentionally retain this synthetic account, downloads and queue for the next process.
    }

    @Test fun downloadedQueueAndSettingsSurviveColdRestartWithServerStopped() {
        assertTrue(File(context.filesDir, "playback-acceptance-cold-start").exists())
        assertTrue(auth.state.value is AuthUiState.Connected)
        assertTrue((auth.state.value as AuthUiState.Connected).restoredOffline)
        models()
        await("restored queue") { player.state.value.queue.size == 3 }
        assertEquals("accept-1", player.state.value.currentSong?.id)
        assertTrue("Saved position must survive process death", player.state.value.positionMs >= 3_500)
        assertEquals(PlaybackMode.REPEAT_ALL, player.state.value.mode)
        runBlocking {
            val settings = AppPreferences(context).settings.first()
            assertEquals(MobileAudioQuality.RATE_128, settings.mobileAudioQuality)
            assertEquals(ThemeMode.DARK, settings.themeMode)
        }
        instrumentation.runOnMainSync { player.togglePlayPause() }
        awaitPlaying("accept-1")
        val position = player.state.value.positionMs
        await("cold-start offline audio progress") { player.state.value.positionMs > position + 1_000 }
        instrumentation.runOnMainSync { player.playAt(2) }
        awaitPlaying("accept-2")
        logout()
        File(context.filesDir, "playback-acceptance-cold-start").delete()
    }

    private fun connected(block: (AcceptanceAudioServer) -> Unit) {
        val server = AcceptanceAudioServer()
        try { connect(server); block(server) } finally {
            server.online = true
            shell("input keyevent KEYCODE_WAKEUP")
            shell("wm dismiss-keyguard")
            shell("svc data enable")
            shell("svc wifi enable")
            if (::player.isInitialized) logout()
            server.close()
        }
    }

    private fun connect(server: AcceptanceAudioServer) {
        assertTrue("Use an empty disposable device", auth.state.value is AuthUiState.Login)
        instrumentation.runOnMainSync { auth.connect(server.url, "acceptance-${UUID.randomUUID()}", "test-only", true) }
        await("login") { auth.state.value is AuthUiState.Connected }
        models()
        await("test library") { music.libraryState.value.songs.size == 3 }
    }

    private fun models() = instrumentation.runOnMainSync {
        val owner = ViewModelProvider(ui.activity)[AccountViewModels::class.java]
        val provider = ViewModelProvider(owner.store, ui.activity.defaultViewModelProviderFactory, ui.activity.defaultViewModelCreationExtras)
        music = provider[MusicViewModel::class.java]
        player = provider[PlayerViewModel::class.java]
        downloads = provider[DownloadViewModel::class.java]
    }

    private fun logout() {
        instrumentation.runOnMainSync {
            val owner = ViewModelProvider(ui.activity)[AccountViewModels::class.java]
            auth.logout { try { player.endSession() } finally { owner.clearSession() } }
        }
        await("logout") { auth.state.value is AuthUiState.Login }
    }

    private fun awaitPlaying(songId: String? = null) = await("playing $songId", 20_000) {
        player.state.value.status == PlaybackStatus.PLAYING && (songId == null || player.state.value.currentSong?.id == songId)
    }

    private fun await(label: String, timeout: Long = 20_000, condition: () -> Boolean) {
        // Advance the Compose test clock as well as waiting for the actual service.
        // Otherwise the connected screen never subscribes to its WhileSubscribed flows.
        try { ui.waitUntil(timeout) { condition() } }
        catch (error: Exception) {
            throw AssertionError("Timed out: $label; player=${if (::player.isInitialized) player.state.value else "not connected"}", error)
        }
    }

    private fun shell(command: String): String = ParcelFileDescriptor.AutoCloseInputStream(
        instrumentation.uiAutomation.executeShellCommand(command),
    ).bufferedReader().use { it.readText() }
}

/** Tests the real service without logging in or changing the user's saved account. */
class DeferredQueueRestoreTest {
    private lateinit var connection: com.cleartune.core.player.PlayerConnection

    @Test fun externalChartTracksSupportTransportAndSeekingInTheSameQueue() {
        val instrument = InstrumentationRegistry.getInstrumentation()
        val server = AcceptanceAudioServer()
        // Deterministic audio for external chart entries without depending on live providers.
        val songs = (0..2).map { i ->
            ChartEntry(MusicChart.TRENDING, "key-$i", "Track $i", "Artist", directId = "audio-$i").direct()!!.externalSong()
        }
        fun main(action: () -> Unit) = instrument.runOnMainSync(action)
        fun checkTrack(index: Int, status: PlaybackStatus = PlaybackStatus.PLAYING, minPosition: Long = 0) {
            runBlocking { kotlinx.coroutines.withTimeout(15_000) {
                connection.state.first { it.currentIndex == index && it.status == status && it.positionMs >= minPosition }
            } }
            val state = connection.state.value
            assertEquals(songs.map { it.chart }, state.queue.map { it.chart })
            assertEquals(songs[index].chart, state.currentSong?.chart)
        }
        try {
            main {
                connection = com.cleartune.core.player.PlayerConnection(instrument.targetContext)
                connection.setQueue(songs, 1, songs.associate { it.id to "${server.url}stream/${it.chart!!.sourceId}.wav" })
            }
            checkTrack(1)
            main { connection.next() }
            checkTrack(2)
            main { connection.previous() }
            checkTrack(1)
            main { connection.togglePlayPause() }
            checkTrack(1, PlaybackStatus.PAUSED)
            main { connection.previous() }
            checkTrack(0, PlaybackStatus.PAUSED)
            main { connection.playAt(2) }
            checkTrack(2)
            main { connection.seekTo(4000) }
            checkTrack(2, minPosition = 4000)
        } finally {
            main { if (::connection.isInitialized) { connection.clear(); connection.release() } }
            server.close()
        }
    }

    @Test fun failedVersionSwitchRestoresOriginalAndLeavesOtherRowsAlone() {
        val instrument = InstrumentationRegistry.getInstrumentation()
        val server = AcceptanceAudioServer()
        val entry = com.cleartune.core.model.ChartEntry(com.cleartune.core.model.MusicChart.TRENDING,
            "row", "A", "Artist", directId = "external")
        val original = entry.direct()!!.externalSong()
        val version = entry.direct()!!.copy(sourceId = "broken").externalSong()
        val other = entry.direct()!!.copy(sourceId = "other", title = "Other").externalSong()
        val failed = java.util.concurrent.atomic.AtomicBoolean()
        fun await(condition: () -> Boolean) = runBlocking { kotlinx.coroutines.withTimeout(15_000) {
            while (!condition()) kotlinx.coroutines.delay(50)
        } }
        try {
            instrument.runOnMainSync {
                connection = com.cleartune.core.player.PlayerConnection(instrument.targetContext)
                connection.setQueue(listOf(original, other), 0,
                    mapOf(original.id to "${server.url}stream/a.wav", other.id to "${server.url}stream/b.wav"),
                    positionMs = 1500)
            }
            await { connection.state.value.status == PlaybackStatus.PLAYING }
            instrument.runOnMainSync {
                assertTrue(connection.replaceVersion(0, original, version, "unsupported-qa://missing/audio", null) { failed.set(true) })
            }
            await { failed.get() && connection.state.value.status == PlaybackStatus.PLAYING }
            val restored = connection.state.value
            assertEquals(listOf(original.id, other.id), restored.queue.map { it.id })
            assertEquals(original.chart, restored.currentSong?.chart)
            assertTrue(restored.positionMs >= 1500)
        } finally {
            instrument.runOnMainSync { if (::connection.isInitialized) { connection.clear(); connection.release() } }
            server.close()
        }
    }

    @Test fun restoredQueueDoesNotRequestAudioUntilPlayAndKeepsPosition() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val server = AcceptanceAudioServer()
        fun awaitState(condition: () -> Boolean) = runBlocking {
            kotlinx.coroutines.withTimeout(15_000) {
                while (!condition()) kotlinx.coroutines.delay(50)
            }
        }
        try {
            instrumentation.runOnMainSync {
                connection = com.cleartune.core.player.PlayerConnection(instrumentation.targetContext)
            }
            awaitState { connection.state.value.connected }
            val songs = (0..1).map { com.cleartune.core.model.Song("restore-${UUID.randomUUID()}", "Restore $it", durationSeconds = 12) }
            val urls = songs.associate { it.id to "${server.url}stream/${it.id}.wav" }
            instrumentation.runOnMainSync {
                connection.setQueue(listOf(songs[0]), 0, mapOf(songs[0].id to "unsupported-qa://missing/audio"))
            }
            awaitState { connection.state.value.status == PlaybackStatus.ERROR }
            instrumentation.runOnMainSync {
                connection.setQueue(songs, 1, urls, positionMs = 4_000, playWhenReady = false)
            }
            awaitState { connection.state.value.currentSong?.id == songs[1].id }
            // Observe longer than the reported startup buffering interval.
            Thread.sleep(1_200)
            assertEquals(PlaybackStatus.IDLE, connection.state.value.status)
            assertNull("Previous source error must not leak into the restored queue", connection.state.value.errorMessage)
            assertEquals(4_000L, connection.state.value.positionMs)
            assertTrue("Restoration must not fetch audio", server.requests.isEmpty())
            instrumentation.runOnMainSync { connection.togglePlayPause() }
            awaitState { connection.state.value.status == PlaybackStatus.PLAYING }
            assertTrue(server.requests.any { it.contains("/stream/") })
            assertTrue(connection.state.value.positionMs >= 4_000)
            // Replacing an already prepared queue must also defer loading.
            instrumentation.runOnMainSync {
                connection.setQueue(songs, 0, urls, positionMs = 2_000, playWhenReady = false)
            }
            awaitState { connection.state.value.status == PlaybackStatus.IDLE }
            Thread.sleep(1_200)
            assertFalse(server.requests.any { it.contains(songs[0].id) })
            assertEquals(2_000L, connection.state.value.positionMs)
            instrumentation.runOnMainSync { connection.playAt(0) }
            awaitState { connection.state.value.status == PlaybackStatus.PLAYING }
            assertTrue(server.requests.any { it.contains(songs[0].id) })
        } finally {
            instrumentation.runOnMainSync { if (::connection.isInitialized) { connection.clear(); connection.release() } }
            server.close()
        }
    }
}

private class AcceptanceAudioServer(withServerQueue: Boolean = false) {
    private val server = ServerSocket(0)
    val url = "http://127.0.0.1:${server.localPort}/"
    @Volatile var online = true
    val requests = CopyOnWriteArrayList<String>()
    private val clients = CopyOnWriteArrayList<Socket>()
    private val audio = ByteBuffer.allocate(384_044).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray()); putInt(384_036); put("WAVEfmt ".toByteArray())
        putInt(16); putShort(1); putShort(1); putInt(16_000); putInt(32_000)
        putShort(2); putShort(16); put("data".toByteArray()); putInt(384_000)
    }.array()
    private val songs = (0..2).joinToString(",") {
        """{"id":"accept-$it","title":"Acceptance $it","artist":"Test Artist","album":"Test Album","albumId":"test-album","duration":12,"suffix":"wav","size":${audio.size},"track":${it + 1}}"""
    }
    private val serverQueue = if (withServerQueue) """{"entry":[$songs],"current":"accept-1","position":4200,"changed":"2025-12-01T00:00:00Z"}""" else """{"entry":[]}"""
    private val json = """{"subsonic-response":{"status":"ok","version":"1.16.1","type":"test","albumList2":{"album":[]},"artists":{"index":[]},"playlists":{"playlist":[]},"searchResult3":{"song":[$songs]},"starred2":{"song":[]},"genres":{"genre":[]},"musicFolders":{"musicFolder":[]},"playQueue":$serverQueue}}""".toByteArray()
    init {
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                clients.add(socket)
                thread(isDaemon = true) {
                    try {
                        socket.use {
                            it.soTimeout = 5_000
                            val reader = it.getInputStream().bufferedReader()
                            val request = reader.readLine().orEmpty()
                            requests.add(request)
                            var range = 0
                            while (true) {
                                val line = reader.readLine() ?: break
                                if (line.isEmpty()) break
                                if (line.startsWith("Range:", true)) range = line.substringAfter("bytes=").substringBefore('-').toInt()
                            }
                            if (!online) return@thread
                            val isAudio = request.contains("/stream") || request.contains("/download")
                            val bytes = if (isAudio) audio else json
                            val from = if (isAudio) range.coerceAtMost(bytes.size) else 0
                            val status = if (from > 0) "206 Partial Content" else "200 OK"
                            val type = if (isAudio) "audio/wav" else "application/json"
                            val contentRange = if (from > 0) "Content-Range: bytes $from-${bytes.lastIndex}/${bytes.size}\r\n" else ""
                            val output = it.getOutputStream()
                            output.write("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: ${bytes.size - from}\r\n${contentRange}Connection: close\r\n\r\n".toByteArray())
                            output.write(bytes, from, bytes.size - from)
                            output.flush()
                        }
                    } catch (_: Exception) { /* Disconnections are intentional in these tests. */ }
                    finally { clients.remove(socket) }
                }
            }
        }
    }
    fun disconnectClients() { clients.forEach { runCatching { it.close() } } }
    fun close() { server.close(); disconnectClients() }
}
