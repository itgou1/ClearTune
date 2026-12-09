package com.cleartune.app

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.test.platform.app.InstrumentationRegistry
import com.cleartune.app.auth.AccountSession
import com.cleartune.app.library.*
import com.cleartune.core.database.DatabaseFactory
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.designsystem.ClearTuneTheme
import com.cleartune.core.model.*
import com.cleartune.core.network.OpenSubsonicApiFactory
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.net.ServerSocket
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class NavidromeFolderBrowserTest {
    @get:Rule val ui = createComposeRule()

    @Test fun refreshBrowsePlayAndReopenCachedTree() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val server = ServerSocket(0)
        val moved = AtomicBoolean(false)
        val failScan = AtomicBoolean(false)
        val serving = thread(isDaemon = true) {
            while (!server.isClosed) runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    val line = reader.readLine().orEmpty()
                    while (!reader.readLine().isNullOrEmpty()) {}
                    val dir = if (moved.get()) "新目录" else "原声带"
                    val body = when {
                        "/auth/login" in line -> """{"token":"token"}"""
                        "/api/song" in line && "_start=0&" in line -> """[{"id":"a","path":"$dir/夜航.flac","libraryId":1},{"id":"b","path":"$dir/游戏/远山.flac","libraryId":1}]"""
                        "/api/song" in line && failScan.get() -> "unavailable"
                        "/api/song" in line -> "[]"
                        else -> """{"subsonic-response":{"status":"ok","version":"1.16.1","musicFolders":{"musicFolder":[{"id":1,"name":"我的测试曲库"}]},"searchResult3":{"song":[{"id":"a","title":"夜航"},{"id":"b","title":"远山"}]}}}"""
                    }.toByteArray()
                    val output = socket.getOutputStream()
                    output.write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    output.write(body)
                    output.flush()
                }
            }
        }
        val creds = ServerCredentials("http://127.0.0.1:${server.localPort}/", UUID.randomUUID().toString(), "test", true)
        val key = accountStorageKey(creds.baseUrl, creds.username)
        val db = DatabaseFactory.create(ctx, key)
        val session = AccountSession(creds, ServerProfile(creds.baseUrl, creds.username, "Navidrome", "1", "1", true), "test", db)
        val repo = MusicRepository(session, OpenSubsonicApiFactory())
        lateinit var vm: MusicViewModel
        var played = emptyList<String>()
        try {
            ui.runOnIdle { vm = MusicViewModel(repo, AppPreferences(ctx), session, ctx) }
            ui.setContent {
                val library by vm.libraryState.collectAsState()
                val folders by vm.folderState.collectAsState()
                ClearTuneTheme {
                    LibraryScreen(remember { SongBatchSelection() }, library, emptyList(), folders, vm, vm::refresh,
                        {}, {}, { songs, _ -> played = songs.map { it.id } }, {}, {}, {}, {})
                }
            }
            ui.onNodeWithText("文件夹").performClick()
            fun waitText(value: String) = ui.waitUntil(30_000) { ui.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
            fun capture(name: String) {
                if (InstrumentationRegistry.getArguments().getString("folderScreenshots") != "true") return
                val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
                java.io.File(ctx.getExternalFilesDir(null), name).outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            waitText("我的测试曲库")
            waitText("原声带")
            capture("folder-library.png")
            ui.onNodeWithText("原声带").performClick()
            waitText("夜航")
            capture("folder-detail.png")
            ui.onNodeWithText("播放 2 首").performClick()
            ui.runOnIdle { assertEquals(setOf("a","b"), played.toSet()) }
            ui.onNodeWithText("夜航").performClick()
            ui.runOnIdle { assertEquals(listOf("a"), played) }
            ui.onNodeWithText("游戏").performClick()
            ui.onNodeWithText("远山").assertIsDisplayed()
            ui.onNodeWithContentDescription("返回上一级").performClick()
            ui.onNodeWithText("夜航").assertIsDisplayed()

            moved.set(true)
            failScan.set(true)
            assertNotNull(runBlocking { repo.updateFolderIndex(force = true) })
            ui.onNodeWithText("原声带").assertIsDisplayed()
            assertTrue(runBlocking { db.folderIndexDao().observe().first().single().paths.all { it.path.startsWith("原声带/") } })
            failScan.set(false)
            ui.runOnIdle { vm.refresh() }
            waitText("新目录")
            ui.onNodeWithText("新目录").performClick()
            ui.onNodeWithText("播放 2 首").assertIsDisplayed()
            server.close()
            ui.runOnIdle { vm.viewModelScope.cancel() }
            db.close()
            val reopened = DatabaseFactory.create(ctx, key)
            try {
                val offline = AccountSession(creds, session.profile, "offline", reopened)
                val offlineRepo = MusicRepository(offline, OpenSubsonicApiFactory())
                runBlocking {
                    assertNull(offlineRepo.updateFolderIndex(force = false))
                    val cached = LocalFolderTree(reopened.folderIndexDao().observe().first(), offlineRepo.songs.first())
                    assertEquals(2, cached.page(FolderLocation("1","新目录")).subtree.size)
                }
            } finally { reopened.close() }
        } finally {
            server.close()
            serving.join(1000)
            ui.runOnIdle { vm.viewModelScope.cancel() }
            db.close()
            ctx.deleteDatabase("cleartune_account_$key.db")
        }
    }
}
