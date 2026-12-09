package com.cleartune.app

import android.view.View
import androidx.compose.ui.graphics.asAndroidBitmap
import android.view.ViewGroup
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cleartune.app.download.DeviceDownload
import com.cleartune.app.library.LyricsUiState
import com.cleartune.core.designsystem.ClearTuneTheme
import com.cleartune.core.model.DownloadItem
import com.cleartune.core.model.DownloadState
import com.cleartune.core.model.Song
import com.cleartune.core.player.PlaybackStatus
import com.cleartune.core.player.PlayerUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RecentUiChangesTest {
    @get:Rule val ui = createComposeRule()
    private val song = Song("ui-song", "测试歌曲", artistName = "测试歌手")

    @Test fun lyricsScreenReleasesScreenOnWhenPausedDisabledBackgroundedOrRemoved() {
        val owner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
        var state by mutableStateOf(PlayerUiState(currentSong = song, status = PlaybackStatus.PLAYING))
        var enabled by mutableStateOf(true)
        var visible by mutableStateOf(true)
        lateinit var root: View
        ui.runOnIdle { owner.registry.currentState = Lifecycle.State.RESUMED }
        ui.setContent {
            root = LocalView.current.rootView
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                ClearTuneTheme {
                    if (visible) LyricsScreen(LyricsUiState(), state, {}, {}, {}, enabled)
                }
            }
        }
        fun assertScreenOn(expected: Boolean) {
            ui.waitForIdle()
            ui.runOnIdle { assertEquals(expected, hasScreenOn(root)) }
        }
        assertScreenOn(true)
        ui.runOnIdle { state = state.copy(status = PlaybackStatus.PAUSED) }
        assertScreenOn(false)
        ui.runOnIdle { state = state.copy(status = PlaybackStatus.PLAYING) }
        assertScreenOn(true)
        ui.runOnIdle { enabled = false }
        assertScreenOn(false)
        ui.runOnIdle { enabled = true; owner.registry.currentState = Lifecycle.State.CREATED }
        assertScreenOn(false)
        ui.runOnIdle { owner.registry.currentState = Lifecycle.State.RESUMED }
        assertScreenOn(true)
        ui.runOnIdle { visible = false }
        assertScreenOn(false)
    }

    private fun hasScreenOn(view: View): Boolean = view.keepScreenOn ||
        (view is ViewGroup && (0 until view.childCount).any { hasScreenOn(view.getChildAt(it)) })

    @Test fun downloadTabsSeparateFilesFromUnfinishedTasks() {
        val task = DownloadItem("request", song.id, DownloadState.DOWNLOADING)
        var downloads by mutableStateOf(listOf(task))
        var showTasks by mutableStateOf(false)
        ui.setContent {
            ClearTuneTheme {
                DownloadsScreen(downloads, listOf(song), showTasks, { showTasks = it },
                    onPause = {}, onRetry = { _, _ -> }, onDelete = {}, onBack = {}, onBrowseLibrary = {})
            }
        }
        ui.onNodeWithText("已下载").assertIsSelected()
        ui.onNodeWithText("下载任务").performClick().assertIsSelected()
        ui.onNodeWithText("最多同时下载 3 首").assertIsDisplayed()
        ui.onNodeWithText(song.title).assertIsDisplayed()
        ui.onNodeWithText("取消任务").performClick()
        ui.onNode(isDialog()).assertExists()
        ui.runOnIdle { downloads = listOf(task.copy(state = DownloadState.COMPLETED)) }
        ui.onNode(isDialog()).assertDoesNotExist()
        ui.onNodeWithText(song.title).assertDoesNotExist()
        ui.onNodeWithText("暂无任务").assertIsDisplayed()
        ui.onNodeWithText("已下载").performClick().assertIsSelected()
    }

    @Test fun failedDownloadCanRetryOrRemoveFromItsTask() {
        val task = DownloadItem("request", song.id, DownloadState.FAILED, bytesDownloaded = 192L * 1024)
        var retried: DownloadItem? = null
        var removed: DownloadItem? = null
        ui.setContent {
            ClearTuneTheme {
                DownloadsScreen(listOf(task), listOf(song), true, {}, {}, { item, _ -> retried = item },
                    { removed = it }, {}, {})
            }
        }
        ui.onNodeWithText("重试").performClick()
        ui.runOnIdle { assertEquals(task, retried) }
        ui.onNodeWithText("移除任务").performClick()
        ui.onNodeWithText("此任务已下载的部分也会一并删除。").assertIsDisplayed()
        ui.onNodeWithText("取消").performClick()
        ui.runOnIdle { assertNull(removed) }
        ui.onNodeWithText("移除任务").performClick()
        ui.onNode(hasText("移除任务") and hasAnyAncestor(isDialog())).performClick()
        ui.runOnIdle { assertEquals(task, removed) }
    }

    @Test fun fileInfoShowsReadableLocationAndKeepsTechnicalDetailsCollapsed() {
        val item = DeviceDownload("id", "account", Song("song", "远山回声", artistName = "林间来信"),
            "content://media/external/audio/media/27", 4_404_019, "林间来信 - 远山回声.wav", directory = "Music/ClearTune/")
        var available by mutableStateOf(true)
        var relocations = 0
        ui.setContent { ClearTuneTheme {
            DownloadFileInfoDialog(item.copy(available = available), {}, { relocations++ })
        } }
        ui.onNodeWithText("林间来信 · WAV · 4.2 MB").assertIsDisplayed()
        ui.onNodeWithText("音乐 / ClearTune").assertIsDisplayed()
        ui.onNodeWithText(item.uri).assertDoesNotExist()
        ui.onNodeWithText("重新定位").assertDoesNotExist()
        fun capture(name: String) {
            val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
            val image = ui.onNode(isDialog()).captureToImage().asAndroidBitmap()
            java.io.File(context.cacheDir, name).outputStream().use {
                image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        capture("file-info-available.png")
        ui.onNodeWithText("技术信息").performClick()
        ui.onNodeWithText(item.uri).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("复制 URI").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("技术信息").performScrollTo().performClick()
        ui.runOnIdle { available = false }
        ui.onNodeWithText("上次保存位置").assertIsDisplayed()
        ui.onNodeWithText("无法访问此文件").assertIsDisplayed()
        capture("file-info-unavailable.png")
        ui.onNodeWithText("重新定位").performClick()
        ui.runOnIdle { assertEquals(1, relocations) }
    }

    @Test fun downloadsKeepSecondaryActionsInMenuAndShowUpdateOnlyOnce() {
        var plays = 0
        var details = 0
        val item = DeviceDownload("id", "account", song, "content://test/song", 1024, "test.flac", needsUpdate = true)
        ui.setContent { ClearTuneTheme { Column {
            DeviceDownloadRow(item, false, false, { plays++ }, {}, {}, {}, {}, { details++ }, {})
        } } }
        ui.onNodeWithText("分享").assertDoesNotExist()
        ui.onNodeWithText("content://test/song").assertDoesNotExist()
        ui.onAllNodesWithText("有新版本").assertCountEquals(1)
        ui.onNodeWithContentDescription("播放").performClick()
        ui.runOnIdle { assertEquals(1, plays) }
        ui.onNodeWithContentDescription("更多操作").performClick()
        ui.onNodeWithText("分享").assertIsDisplayed()
        ui.onNodeWithText("重新定位").assertDoesNotExist()
        ui.onNodeWithText("文件信息").performClick()
        ui.runOnIdle { assertEquals(1, details) }
    }

    @Test fun unavailableDownloadOffersRelocationInsteadOfPlaybackOrShare() {
        var relocations = 0
        val item = DeviceDownload("id", "account", song, "content://missing", 1024, "test.flac", available = false)
        ui.setContent { ClearTuneTheme { Column {
            DeviceDownloadRow(item, false, false, {}, {}, {}, {}, { relocations++ }, {}, {})
        } } }
        ui.onNodeWithText("文件不可用").assertIsDisplayed()
        ui.onNodeWithContentDescription("播放").assertDoesNotExist()
        ui.onNodeWithContentDescription("更多操作").performClick()
        ui.onNodeWithText("分享").assertDoesNotExist()
        ui.onNodeWithText("重新定位").performClick()
        ui.runOnIdle { assertEquals(1, relocations) }
    }
}
