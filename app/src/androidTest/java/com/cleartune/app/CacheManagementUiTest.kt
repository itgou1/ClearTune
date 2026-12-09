package com.cleartune.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.datastore.CacheCapacityMode
import com.cleartune.core.designsystem.ClearTuneTheme
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CacheManagementUiTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun capacityRestoresSavedModeAndUnitEvenWhenSizeMatchesAPreset() {
        val preferences = AppPreferences(context)
        fun settings() = runBlocking { preferences.settings.first() }
        val original = settings()
        runBlocking { preferences.setPlaybackCacheSizeMb(2048) }
        try {
            ui.setContent { ClearTuneTheme(darkTheme = false) { CacheManagementScreen({}, {}) } }
            openCapacity()
            capture("preset", ui.onNode(isDialog()))
            ui.onNodeWithText("固定档位").assertIsSelected()
            ui.onNodeWithText("保存").assertIsNotEnabled()
            ui.onNodeWithText("自定义").performClick()
            ui.onNode(hasSetTextAction()).assertTextContains("2")
            saveAndClose()
            assertEquals(CacheCapacityMode.CUSTOM_GB, settings().cacheCapacityMode)

            openCapacity()
            ui.onNodeWithText("自定义").assertIsSelected()
            ui.onNodeWithText("保存").assertIsNotEnabled()
            ui.onNode(hasSetTextAction()).performTextReplacement("33")
            ui.onNodeWithText("保存").assertIsNotEnabled()
            ui.onNode(hasSetTextAction()).performTextReplacement("1.5")
            saveAndClose()
            assertEquals(1536, settings().playbackCacheSizeMb)
            ui.onNodeWithText("1.5 GB").assertExists()
            openCapacity()
            ui.onNode(hasSetTextAction()).assertTextContains("1.5")
            capture("custom", ui.onNode(isDialog()))
            ui.onNodeWithText("GB").performClick()
            ui.onNodeWithText("MB").performClick()
            ui.onNode(hasSetTextAction()).assertTextContains("1536")
            saveAndClose()
            openCapacity()
            ui.onNodeWithText("MB").assertIsDisplayed()
            ui.onNode(hasSetTextAction()).assertTextContains("1536")
            ui.onNodeWithText("固定档位").performClick()
            ui.onNodeWithText("4 GB").performClick()
            ui.onNodeWithText("取消").performClick()
            assertEquals(CacheCapacityMode.CUSTOM_MB, settings().cacheCapacityMode)
            assertEquals(1536, settings().playbackCacheSizeMb)
            openCapacity()
            ui.onNodeWithText("自定义").assertIsSelected()
            ui.onNodeWithText("固定档位").performClick()
            ui.onNodeWithText("2 GB").performClick()
            saveAndClose()
            openCapacity()
            ui.onNodeWithText("固定档位").assertIsSelected()
            ui.onNodeWithText("保存").assertIsNotEnabled()
        } finally {
            runBlocking { preferences.setPlaybackCacheSizeMb(original.playbackCacheSizeMb, original.cacheCapacityMode) }
        }
    }

    @Test fun cacheOverviewShowsCleanupOnlyForNonemptyCategories() {
        org.junit.Assume.assumeTrue(runBlocking {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.cleartune.app.artwork.ArtworkCache.temporarySize(context) == 0L &&
                    com.cleartune.core.player.PlaybackCacheStore.size(context) == 0L
            }
        })
        val directory = File(context.cacheDir, "image_cache").apply { mkdirs() }
        val sample = File.createTempFile("test-cover-", ".tmp", directory)
        try {
            sample.writeBytes(ByteArray(262144))
            var visits = 0
            ui.setContent { ClearTuneTheme(darkTheme = false) { CacheManagementScreen({ visits++ }, {}) } }
            ui.waitUntil(10000) { ui.onAllNodesWithContentDescription("清理图片缓存").fetchSemanticsNodes().isNotEmpty() }
            capture("overview", ui.onRoot())
            ui.onNodeWithContentDescription("清理图片缓存").performClick()
            ui.onNodeWithText("图片可能需要重新加载，已下载歌曲和关联封面保留。").assertIsDisplayed()
            ui.onNodeWithText("取消").performClick()
            assertTrue(sample.isFile)
            ui.onNodeWithContentDescription("清理图片缓存").performClick()
            ui.onNode(hasText("清理") and hasAnyAncestor(isDialog())).performClick()
            ui.waitUntil(12000) { ui.onAllNodesWithContentDescription("清理图片缓存").fetchSemanticsNodes().isEmpty() }
            assertFalse(sample.exists())
            ui.onNodeWithText("暂无缓存需要清理").assertIsDisplayed()
            capture("empty", ui.onRoot())
            ui.onNodeWithText("已下载歌曲").performScrollTo().performClick()
            ui.runOnIdle { assertEquals(1, visits) }
        } finally { sample.delete() }
    }

    @Test fun largeTextDarkThemeKeepsControlsScrollableAndReadable() {
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2.75f, 1.6f)) {
                ClearTuneTheme(darkTheme = true) { CacheManagementScreen({}, {}) }
            }
        }
        openCapacity()
        ui.onNodeWithText("32 GB").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("自定义").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("取消").performClick()
        ui.onNodeWithText("图片缓存").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("已下载歌曲").performScrollTo().assertHasClickAction()
    }

    private fun openCapacity() {
        ui.waitUntil(10000) {
            ui.onAllNodes(hasText("播放缓存上限") and isEnabled() and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithText("播放缓存上限").performScrollTo().performClick()
    }

    private fun saveAndClose() {
        ui.onNodeWithText("保存").assertIsEnabled().performClick()
        ui.waitUntil(10000) { ui.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
    }

    private fun capture(name: String, node: SemanticsNodeInteraction) {
        val image = node.captureToImage().asAndroidBitmap()
        File(context.cacheDir, "cache-ui-$name.png").outputStream().use {
            image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
