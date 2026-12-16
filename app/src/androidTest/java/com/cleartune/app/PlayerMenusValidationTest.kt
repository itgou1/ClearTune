package com.cleartune.app

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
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
import com.cleartune.core.player.PlaybackStatus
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

    @Test fun capturePlayerForDocumentation() {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("documentationScreenshots") == "true")
        models { music, player ->
            val song = first.copy(title = "山间来信", artistName = "林间回声", albumName = "春日慢车",
                durationSeconds = 210, suffix = "flac", bitRate = 960, starredAt = 1L)
            val current = state.copy(currentSong = song, queue = listOf(song), connected = true,
                status = PlaybackStatus.PLAYING, positionMs = 86_000L, durationMs = 210_000L, bufferedPositionMs = 150_000L)
            val lines = listOf(
                "清晨的雾还没有散", "一列慢车绕过山弯", "窗边落下一小片蓝", "像你信纸上的海岸",
                "我把昨天折成小船", "放进雨后的溪水间", "沿着春天走了很远", "听见风吹过了山涧",
                "你说等到花开那天", "就在老车站再见面", "远处响起一声汽笛", "又有一封信寄往明天",
            ).mapIndexed { index, text -> LyricLine(60_000L + index * 4_000L, text) }
            val content = LyricsUiState(lyrics = Lyrics(song.id, true, lines))
            ui.setContent {
                ClearTuneTheme { NowPlayingScreen(current, player, music, content, false, {}, {}, {}, { _, _ -> }, {}) }
            }
            fun capture(name: String) {
                ui.waitForIdle()
                val folder = java.io.File(context.getExternalFilesDir(null), "documentation").apply { mkdirs() }
                val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
                java.io.File(folder, name).outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
                bitmap.recycle()
            }
            capture("player.png")
            ui.onNodeWithContentDescription(context.getString(R.string.lyrics)).performClick()
            ui.onNodeWithText(lines[6].text, useUnmergedTree = true).assertIsDisplayed()
            capture("lyrics.png")
        }
    }

    @Test fun tappingLyricsKeepsTheAreaOutsideTheCoverClear() = models { music, player ->
        val song = first.copy(coverArtId = "cover")
        ui.setContent { ClearTuneTheme {
            NowPlayingScreen(state.copy(currentSong = song), player, music, LyricsUiState(), false,
                {}, {}, {}, { _, _ -> }, {})
        } }
        ui.onNodeWithContentDescription(context.getString(R.string.lyrics)).performClick()
        val lyrics = hasText(context.getString(R.string.no_lyrics))
        val panel = ui.onNode(hasClickAction() and hasAnyDescendant(lyrics), useUnmergedTree = true)
        val bounds = panel.fetchSemanticsNode().boundsInRoot
        // This spot is inside the tap target but outside the 84%-wide artwork.
        val point = Offset(bounds.left + bounds.width * 0.04f, bounds.center.y)
        val root = ui.onRoot()
        fun background() = root.captureToImage().toPixelMap()[point.x.toInt(), point.y.toInt()]
        val original = background()
        ui.mainClock.autoAdvance = false
        try {
            root.performTouchInput { down(point) }
            ui.mainClock.advanceTimeBy(160)
            assertEquals("Pressing lyrics tinted the player background", original, background())
            root.performTouchInput { up() }
            for (elapsed in listOf(32L, 64L, 160L)) {
                ui.mainClock.advanceTimeBy(elapsed)
                assertEquals("Returning to artwork tinted the player background", original, background())
            }
        } finally {
            ui.mainClock.autoAdvance = true
        }
        ui.onNodeWithContentDescription(song.title, useUnmergedTree = true).assertIsDisplayed()
        ui.onNode(lyrics).assertDoesNotExist()
    }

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

    @Test fun openingLyricsStartsAtCurrentLineAndPlaybackAnimatesTheNextLine() = models { music, player ->
        val lyrics = Lyrics(first.id, true, List(80) { LyricLine(it * 1_000L, "Line $it") })
        var content by mutableStateOf(LyricsUiState(loading = true))
        var current by mutableStateOf(state.copy(positionMs = 40_000L, durationMs = 80_000L, status = PlaybackStatus.PAUSED))
        ui.setContent {
            ClearTuneTheme { NowPlayingScreen(current, player, music, content, false, {}, {}, {}, { _, _ -> }, {}) }
        }
        val toggle = ui.onNodeWithContentDescription(context.getString(R.string.lyrics))
        fun scrollPosition(): Float = ui.onNode(hasScrollAction(), useUnmergedTree = true)
            .fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        fun assertStartsAt(index: Int) {
            ui.mainClock.advanceTimeBy(32)
            ui.onNodeWithText("Line $index", useUnmergedTree = true).assertIsDisplayed()
            val initial = scrollPosition()
            ui.mainClock.advanceTimeBy(1500)
            assertEquals(initial, scrollPosition(), 0.001f)
        }
        toggle.performClick()
        ui.onNodeWithText(context.getString(R.string.loading_lyrics)).assertIsDisplayed()
        ui.mainClock.autoAdvance = false
        try {
            ui.runOnIdle { content = LyricsUiState(lyrics = lyrics) }
            assertStartsAt(40)
            toggle.performClick()
            ui.mainClock.advanceTimeBy(600)
            toggle.performClick()
            assertStartsAt(40)
            toggle.performClick()
            ui.mainClock.advanceTimeBy(600)
            ui.runOnIdle { current = current.copy(positionMs = 60_000L, status = PlaybackStatus.PLAYING) }
            toggle.performClick()
            assertStartsAt(60)
            val before = scrollPosition()
            ui.runOnIdle { current = current.copy(positionMs = 61_000L) }
            val positions = List(12) { ui.mainClock.advanceTimeBy(16); scrollPosition() }
            ui.mainClock.advanceTimeBy(1000)
            val after = scrollPosition()
            assertTrue("Expected intermediate positions when following the next line", positions.any { it > before && it < after })
            ui.onNodeWithText("Line 61", useUnmergedTree = true).assertIsDisplayed()
        } finally {
            ui.mainClock.autoAdvance = true
        }
    }

    @Test fun mainMenuHasCorrectOrderAndAlbumNavigation() = models { music, player ->
        var album: String? = null
        ui.setContent { ClearTuneTheme { NowPlayingScreen(state, player, music, LyricsUiState(), false,
            {}, {}, {}, { _, _ -> }, {}, onAlbum = { album = it }) } }
        ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        val shortcuts = listOf("加入歌单", "下载歌曲", "分享歌曲").map {
            ui.onNodeWithText(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        assertTrue(shortcuts.zipWithNext().all { (left, right) ->
            left.right <= right.left && left.center.y == right.center.y
        })
        order(listOf("分享歌曲", "查看专辑", "查看歌手", "编辑音乐标签", "歌曲详情"))
        screenshot("main-player-more.png")
        ui.onNodeWithText("查看专辑").performClick()
        ui.runOnIdle { assertEquals("album", album) }
    }

    @Test fun mainMenuPlaylistPickerOffersCreationAndKeepsTargetAfterSongChange() = models { music, player ->
        var current by mutableStateOf(state)
        ui.setContent { ClearTuneTheme { NowPlayingScreen(current, player, music, LyricsUiState(), false,
            {}, {}, {}, { _, _ -> }, {}) } }
        ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        ui.onNodeWithText("加入歌单").performClick()
        ui.runOnIdle { current = state.copy(currentSong = second, currentIndex = 1) }
        ui.onNodeWithText(first.title + " · " + first.artistName).assertIsDisplayed()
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

    @Test fun mainMenuShortcutsAndArtistKeepTheirTargets() = models { music, player ->
        var status by mutableStateOf<DownloadState?>(null)
        var downloaded: Song? = null
        var shared: Song? = null
        var artist: String? = null
        ui.setContent { ClearTuneTheme {
            NowPlayingScreen(state, player, music, LyricsUiState(), false, {}, {}, {}, { _, _ -> },
                onDownload = { downloaded = it }, onShare = { shared = it },
                onArtist = { artist = it }, downloadState = status)
        } }
        fun open() = ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        open()
        ui.onNodeWithText("下载歌曲").assertIsEnabled()
        for (next in listOf(DownloadState.QUEUED, DownloadState.DOWNLOADING, DownloadState.COMPLETED,
                DownloadState.PAUSED, DownloadState.FAILED)) {
            ui.runOnIdle { status = next }
            val tile = ui.onNodeWithText(context.getString(next.menuLabel))
            if (next == DownloadState.PAUSED || next == DownloadState.FAILED) tile.assertIsEnabled()
            else tile.assertIsNotEnabled()
        }
        ui.onNodeWithText("重试下载").performClick()
        ui.runOnIdle { assertEquals(first, downloaded) }
        open()
        ui.onNodeWithText("分享歌曲").performClick()
        ui.runOnIdle { assertEquals(first, shared) }
        open()
        ui.onNodeWithText("查看歌手").performClick()
        ui.runOnIdle { assertEquals(first.artistId, artist) }
    }

    @Test fun currentQueueMenuHidesNextAndOpensDetails() = queue {
        openQueueMenu(first.title)
        ui.onNodeWithText(context.getString(R.string.play_next)).assertDoesNotExist()
        order(listOf("加入歌单", "喜欢", "歌曲详情", "从播放队列移除"))
        screenshot("queue-current-more.png")
        ui.onNodeWithText("歌曲详情").performClick()
        ui.onNode(isDialog()).assertExists()
        ui.onNode(hasText(first.title) and hasAnyAncestor(isDialog())).assertExists()
    }

    @Test fun otherQueueMenuOrderUsesCurrentFavoriteStateAndRetainsDrag() = queue {
        ui.onAllNodesWithContentDescription(context.getString(R.string.drag_to_reorder)).assertCountEquals(2)
        openQueueMenu(second.title)
        order(listOf("下一首播放", "加入歌单", "取消喜欢", "歌曲详情", "从播放队列移除"))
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

    private val demo = Song("demo", "渡口", artistId = "artist", artistName = "林间",
        albumId = "album", albumName = "晚风来信", durationSeconds = 238, suffix = "flac",
        bitRate = 912, year = 2024, genre = "民谣")

    @Test fun compareLibraryMenus() = models { music, _ ->
        ui.setContent { ClearTuneTheme {
            LibraryScreen(remember { SongBatchSelection() }, LibraryUiState(songs = listOf(demo), isInitializing = false),
                emptyList(), FolderUiState(), music, {}, {}, {}, { _, _ -> }, {}, {}, onGenre = {})
        } }
        ui.onNodeWithText(context.getString(R.string.songs)).performClick()
        ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        screenshot("compare-library.png")
        ui.onNodeWithText(context.getString(R.string.add_to_playlist)).performClick()
        screenshot("compare-add.png")
    }

    @Test fun libraryDownloadActionTracksTheSelectedSong() = models { music, _ ->
        var status by mutableStateOf(DownloadState.COMPLETED)
        var downloads = 0
        ui.setContent { ClearTuneTheme { CompositionLocalProvider(LocalSongDownloads provides mapOf(demo.id to status)) {
            SongActionsMenu(demo, emptyList(), music, {}, {}, { downloads++ }, {})
        } } }
        ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        ui.onNodeWithText("已下载").assertIsNotEnabled()
        ui.runOnIdle { status = DownloadState.DOWNLOADING }
        ui.onNodeWithText("下载中").assertIsNotEnabled()
        ui.runOnIdle { status = DownloadState.PAUSED }
        ui.onNodeWithText("继续下载").assertIsEnabled()
        ui.runOnIdle { status = DownloadState.FAILED }
        ui.onNodeWithText("重试下载").performClick()
        ui.runOnIdle { assertEquals(1, downloads) }
    }

    @Test fun comparePlayerMenus() = models { music, player ->
        ui.setContent { ClearTuneTheme { NowPlayingScreen(state.copy(currentSong = demo, queue = listOf(demo)),
            player, music, LyricsUiState(), false, {}, {}, {}, { _, _ -> }, {}) } }
        ui.onNodeWithContentDescription(context.getString(R.string.more_actions)).performClick()
        screenshot("compare-player.png")
        ui.onNodeWithText(context.getString(R.string.song_details)).performClick()
        screenshot("compare-details.png")
    }

    @Test fun comparePlaylistMenus() = capturePlaylistMenu(true)
    @Test fun comparePlaylistManagement() = capturePlaylistMenu(false)

    private fun capturePlaylistMenu(sort: Boolean) = models { music, _ ->
        ui.setContent { ClearTuneTheme { PlaylistDetailScreen(
            DetailUiState(playlist = Playlist("demo-list", "晚归路上", 1), songs = listOf(demo)), music, {},
            { _, _ -> }, {}, listOf(demo), playlists = emptyList(), onPlayNext = {}, onRename = { _, _ -> },
            onRemoveSongs = { _, _ -> }, onDelete = { _, _ -> }) } }
        ui.waitUntil(5_000) { ui.onAllNodes(hasContentDescription("排序") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription(if (sort) "排序" else context.getString(R.string.more_short)).performClick()
        ui.onAllNodes(isPopup()).assertCountEquals(1)
        screenshot(if (sort) "compare-sort.png" else "compare-manage.png")
    }

    private fun queue(check: () -> Unit) = models { music, player ->
        ui.setContent { ClearTuneTheme { QueueScreen(state, player, music, {}, {}, {}, {}) } }
        check()
    }

    private fun openQueueMenu(title: String) {
        ui.onNode(
            hasContentDescription(context.getString(R.string.song_actions_for, title)) and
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
        Thread.sleep(400) // Allow the popup or dialog window to finish its platform animation.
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
