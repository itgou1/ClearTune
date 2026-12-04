package com.cleartune.app

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import com.cleartune.app.auth.AccountSession
import com.cleartune.app.library.*
import com.cleartune.app.player.*
import com.cleartune.core.database.DatabaseFactory
import com.cleartune.core.database.toEntity
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.datastore.PlaybackPreferences
import com.cleartune.core.designsystem.ClearTuneTheme
import com.cleartune.core.model.*
import com.cleartune.core.network.OpenSubsonicApiFactory
import com.cleartune.core.player.PlayerUiState
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PlayerMenusValidationTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val first = Song("first", "菜单验证甲", artistId = "artist", artistName = "测试歌手", albumId = "album", albumName = "测试专辑")
    private val second = first.copy(id = "second", title = "菜单验证乙", starredAt = 1L)
    private val state = PlayerUiState(currentSong = first, currentIndex = 0, queue = listOf(first, second))

    @Test fun mainPlayerKeepsScreenOnOnlyWhileViewingPlayingLyrics() = models { music, player ->
        var current by mutableStateOf(state.copy(status = com.cleartune.core.player.PlaybackStatus.PLAYING))
        lateinit var root: android.view.View
        ui.setContent {
            root = androidx.compose.ui.platform.LocalView.current.rootView
            ClearTuneTheme { NowPlayingScreen(current, player, music, LyricsUiState(), false,
                {}, {}, {}, { _, _ -> }, {}) }
        }
        fun hasScreenOn(view: android.view.View): Boolean = view.keepScreenOn ||
            (view is android.view.ViewGroup && (0 until view.childCount).any { hasScreenOn(view.getChildAt(it)) })
        fun check(expected: Boolean) {
            ui.waitForIdle()
            ui.runOnIdle { assertEquals(expected, hasScreenOn(root)) }
        }
        check(false)
        ui.onNodeWithContentDescription(context.getString(R.string.lyrics)).performClick()
        check(true)
        ui.runOnIdle { current = current.copy(status = com.cleartune.core.player.PlaybackStatus.PAUSED) }
        check(false)
        ui.runOnIdle { current = current.copy(status = com.cleartune.core.player.PlaybackStatus.PLAYING) }
        check(true)
        ui.onNodeWithContentDescription(context.getString(R.string.lyrics)).performClick()
        check(false)
    }

    @Test fun mainMenuHasCorrectOrderAndAlbumNavigation() = models { music, player ->
        var album: String? = null
        ui.setContent { ClearTuneTheme { NowPlayingScreen(state, player, music, LyricsUiState(), false,
            {}, {}, {}, { _, _ -> }, {}, onAlbum = { album = it }) } }
        ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        order(listOf("添加到歌单", "查看专辑", "查看歌手", "下载歌曲", "分享歌曲", "音乐标签", "歌曲详情"))
        screenshot("main-player-more.png")
        ui.onNodeWithText("查看专辑").performClick()
        ui.runOnIdle { assertEquals("album", album) }
    }

    @Test fun mainMenuPlaylistPickerOffersCreationAndKeepsTargetAfterSongChange() = models { music, player ->
        var current by mutableStateOf(state)
        ui.setContent { ClearTuneTheme { NowPlayingScreen(current, player, music, LyricsUiState(), false,
            {}, {}, {}, { _, _ -> }, {}) } }
        ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        ui.onNodeWithText("添加到歌单").performClick()
        ui.runOnIdle { current = state.copy(currentSong = second, currentIndex = 1) }
        ui.onNodeWithText(context.getString(R.string.batch_new_playlist)).performClick()
        ui.onNodeWithText(context.getString(R.string.batch_playlist_name)).assertIsDisplayed()
        screenshot("player-new-playlist.png")
    }

    @Test fun missingLinksAndCompletedDownloadAreDisabled() = models { music, player ->
        ui.setContent { ClearTuneTheme { NowPlayingScreen(state.copy(currentSong = first.copy(albumId = null, artistId = null)),
            player, music, LyricsUiState(), false, {}, {}, {}, { _, _ -> }, {}, downloadState = DownloadState.COMPLETED) } }
        ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        ui.onNodeWithText("查看专辑").assertIsNotEnabled()
        ui.onNodeWithText("查看歌手").assertIsNotEnabled()
        ui.onNodeWithText("已下载").assertIsNotEnabled()
    }

    @Test fun currentQueueMenuHidesNextAndOpensDetails() = queue {
        openQueueMenu(first.title)
        ui.onNodeWithText(context.getString(R.string.play_next)).assertDoesNotExist()
        order(listOf("添加到歌单", "喜欢", "歌曲详情", "从播放队列移除"))
        screenshot("queue-current-more.png")
        ui.onNodeWithText("歌曲详情").performClick()
        ui.onNode(isDialog()).assertExists()
        ui.onNode(hasText(first.title) and hasAnyAncestor(isDialog())).assertExists()
    }

    @Test fun otherQueueMenuOrderUsesCurrentFavoriteStateAndRetainsDrag() = queue {
        ui.onAllNodesWithContentDescription(context.getString(R.string.drag_to_reorder)).assertCountEquals(2)
        openQueueMenu(second.title)
        order(listOf("下一首播放", "添加到歌单", "取消喜欢", "歌曲详情", "从播放队列移除"))
        screenshot("queue-other-more.png")
    }

    @Test fun queueKeepsVisibleRowsInPlaceWhenCurrentSongChanges() = models { music, player ->
        val songs = List(24) { Song("queue-$it", "队列歌曲 $it") }
        val initialIndex = 8
        val nextIndex = 10
        var current by mutableStateOf(PlayerUiState())
        ui.setContent { ClearTuneTheme { QueueScreen(current, player, music, {}, {}, {}, {}) } }

        // The queue can arrive after the screen is composed.
        ui.runOnIdle {
            current = PlayerUiState(queue = songs, currentSong = songs[initialIndex], currentIndex = initialIndex)
        }
        val firstVisibleSong = ui.onNodeWithText(songs[initialIndex].title)
        val nextSong = ui.onNodeWithText(songs[nextIndex].title)
        val initialTop = firstVisibleSong.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
        val nextTop = nextSong.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
        assertTrue(nextTop > initialTop)

        ui.runOnIdle { current = current.copy(currentSong = songs[nextIndex], currentIndex = nextIndex) }

        assertEquals(initialTop, firstVisibleSong.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top, 1f)
        assertEquals(nextTop, nextSong.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top, 1f)
    }

    private val entry = ChartEntry(MusicChart.TRENDING, "row", first.title, first.artistName, directId = "audio")

    @Test fun discoveryOpensRankedListAndUnmatchedRowOffersManualChoice() = models { music, player ->
        val pending = entry.copy(key = "unknown", title = "尚未匹配的录音", directId = null)
        ui.runOnIdle {
            player.charts.update(player.charts.settings.copy(enabled = true, visible = setOf(MusicSource.AUDIUS),
                providers = setOf(MusicSource.AUDIUS), automatic = false))
            player.charts.pages[entry.board] = com.cleartune.app.charts.ChartPage(listOf(entry, pending),
                updated = System.currentTimeMillis())
        }
        var opened by mutableStateOf<MusicChart?>(null)
        ui.setContent { ClearTuneTheme {
            val board = opened
            if (board == null) ChartOverview(player.charts, {}, {}, { opened = it }, {})
            else ChartDetail(board, music, player, { opened = null }, {}, true, {}, {})
        } }
        ui.onNodeWithText("趋势榜").performClick()
        ui.onNodeWithText("1 首可播放 · 跳过待选歌曲").assertIsDisplayed()
        ui.onNodeWithText(pending.title).assertIsDisplayed()
        ui.onNode(hasContentDescription("更多操作") and hasAnyAncestor(hasClickAction() and
            hasAnyDescendant(hasText(pending.title))), useUnmergedTree = true).performClick()
        ui.onNodeWithText("选择音源").assertIsDisplayed()
        ui.onNodeWithText("加入播放队列").assertDoesNotExist()
        ui.onNodeWithText("添加到歌单").assertDoesNotExist()
    }

    @Test fun chartManagementSeparatesVisibilityFromPlaybackAndRetainsPriority() = models { _, player ->
        ui.setContent { ClearTuneTheme { ChartManagement(player.charts, {}) } }
        ui.onNodeWithText("启用第三方排行榜").assertIsOff().performClick()
        ui.onNodeWithText("Audius").performScrollTo().performClick()
        ui.runOnIdle {
            assertFalse(MusicSource.AUDIUS in player.charts.settings.visible)
            assertTrue(player.charts.settings.accepts(MusicSource.AUDIUS))
        }
        ui.onNodeWithText("播放音源与顺序").performScrollTo().performClick()
        ui.onNodeWithContentDescription("上移Audius").performScrollTo().performClick()
        ui.onNodeWithText("哔哩哔哩").performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals(MusicSource.AUDIUS, player.charts.settings.order.first())
            assertFalse(player.charts.settings.accepts(MusicSource.BILI))
            assertTrue(MusicSource.BILI in player.charts.settings.visible)
        }
    }

    @Test fun chartPlayerRestrictsExternalActionsAndRestoresLocalActions() = models { music, player ->
        val external = entry.direct()!!.externalSong()
        var current by mutableStateOf(state.copy(currentSong = external, queue = listOf(external, second.fromChart(entry))))
        ui.setContent { ClearTuneTheme { NowPlayingScreen(current, player, music, LyricsUiState(), false,
            {}, {}, {}, { _, _ -> }, {}) } }
        fun action(id: Int) = ui.onNodeWithContentDescription(context.getString(id))
        action(R.string.like_song).assertIsNotEnabled()
        action(R.string.lyrics).assertIsNotEnabled()
        action(R.string.more_actions).performClick()
        ui.onNodeWithText("切换音源").assertIsDisplayed()
        listOf("添加到歌单", "下载歌曲", "音乐标签", "分享歌曲").forEach { ui.onNodeWithText(it).assertDoesNotExist() }
        ui.onNodeWithText("查看榜单 · ${entry.board.label}").performClick()
        val local = first.fromChart(entry)
        ui.runOnIdle { current = state.copy(currentSong = local, queue = listOf(local, second.fromChart(entry))) }
        action(R.string.like_song).assertIsEnabled()
        action(R.string.lyrics).assertIsEnabled()
        action(R.string.more_actions).performClick()
        ui.onNodeWithText("添加到歌单").assertExists()
        ui.onNodeWithText("下载歌曲").assertExists()
    }

    @Test fun playerShowsOneQueueAndPreservesRowPermissions() = models { music, player ->
        val external = entry.direct()!!.externalSong()
        ui.setContent { ClearTuneTheme { QueueScreen(state.copy(queue = listOf(external, second.fromChart(entry)), currentSong = external),
            player, music, {}, {}, {}, {}) } }
        ui.onNodeWithText(entry.board.label).assertExists()
        ui.onNodeWithText("榜单队列").assertDoesNotExist()
        ui.onNodeWithText("切换到曲库队列").assertDoesNotExist()
        openQueueMenu(external.title)
        ui.onNodeWithText("切换音源").assertIsDisplayed()
        ui.onNodeWithText("添加到歌单").assertDoesNotExist()
        ui.onNodeWithText(context.getString(R.string.like_song)).assertDoesNotExist()
        ui.onNodeWithText("查看榜单").performClick()
        openQueueMenu(second.title)
        ui.onNodeWithText(context.getString(R.string.unlike_song)).assertIsDisplayed()
        ui.onNodeWithText("添加到歌单").assertIsDisplayed()
    }

    private fun queue(check: () -> Unit) = models { music, player ->
        ui.setContent { ClearTuneTheme { QueueScreen(state, player, music, {}, {}, {}, {}) } }
        check()
    }

    private fun openQueueMenu(title: String) {
        ui.onNode(
            hasContentDescription(context.getString(R.string.more_actions)) and
                hasAnyAncestor(hasClickAction() and hasAnyDescendant(hasText(title))),
            useUnmergedTree = true,
        ).performClick()
    }

    private fun order(labels: List<String>) {
        val positions = labels.map { text -> ui.onNodeWithText(text).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top }
        assertEquals(positions.sorted(), positions)
    }

    private fun screenshot(name: String) {
        ui.waitForIdle()
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        java.io.File(context.getExternalFilesDir(null), name).outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }

    private fun models(check: (MusicViewModel, PlayerViewModel) -> Unit) {
        val username = "menu-${UUID.randomUUID()}"
        val key = accountStorageKey("https://example.invalid/", username)
        val db = DatabaseFactory.create(context, key)
        val session = AccountSession(ServerCredentials("https://example.invalid/", username, "test"),
            ServerProfile("https://example.invalid/", username, "test", "1", "1.16.1", true), "test", db)
        session.revoke()
        runBlocking { db.mediaDao().upsertSongs(listOf(first.toEntity(), second.toEntity())) }
        val store = ViewModelStore()
        lateinit var music: MusicViewModel
        lateinit var player: PlayerViewModel
        ui.runOnIdle {
            music = MusicViewModel(MusicRepository(session, OpenSubsonicApiFactory()), AppPreferences(context), session, context)
            player = PlayerViewModel(context, PlaybackRepository(context, session, OpenSubsonicApiFactory(), AppPreferences(context)), PlaybackPreferences(context))
            store.put("music", music); store.put("player", player)
        }
        try { check(music, player) } finally {
            ui.runOnIdle { store.clear() }
            db.close()
            context.deleteDatabase("cleartune_account_$key.db")
        }
    }
}
