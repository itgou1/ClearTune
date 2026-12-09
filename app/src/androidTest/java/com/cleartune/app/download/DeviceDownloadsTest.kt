package com.cleartune.app.download

import android.net.Uri
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import com.cleartune.core.database.DatabaseFactory
import com.cleartune.core.database.DownloadEntity
import com.cleartune.core.database.toEntity
import com.cleartune.core.model.Song
import com.cleartune.core.model.accountStorageKey
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DeviceDownloadsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun oldEmptyAndShortDownloadsBecomeRetryableAndTheirFilesArePreserved() = runBlocking<Unit> {
        val account = accountStorageKey("https://legacy.example", UUID.randomUUID().toString())
        val db = DatabaseFactory.create(context, account)
        val store = DeviceDownloads(context)
        val index = context.getSharedPreferences("device_downloads_v1", android.content.Context.MODE_PRIVATE)
        val files = mutableListOf<File>()
        try {
            for (bytes in listOf(0, 192 * 1024)) {
                val id = UUID.randomUUID().toString()
                val file = File(context.cacheDir, "$id.wav").apply { writeBytes(ByteArray(bytes)) }
                files += file
                val song = Song("song-$bytes", "示例歌曲", suffix = "wav", sizeBytes = 3_000_000)
                assertTrue(runCatching { store.publish(id, account, song, file) }.exceptionOrNull() is IllegalArgumentException)
                val uri = Uri.fromFile(file).toString()
                db.mediaDao().upsertSongs(listOf(song.toEntity()))
                db.downloadDao().upsert(DownloadEntity(id, song.id, "COMPLETED", bytes.toLong(), bytes.toLong(), uri, null, 0))
                val oldEntry = org.json.JSONObject().put("account", account).put("songId", song.id).put("title", song.title)
                    .put("uri", uri).put("bytes", bytes).put("name", file.name)
                assertTrue(index.edit().putString(id, oldEntry.toString()).commit())
                assertNull(store.find(account, song.id, song.sizeBytes))
                assertNull(store.find(account, song.id))
                assertTrue(store.completedSongs().none { it.account == account })
                assertEquals("FAILED", db.downloadDao().forRequest(id)?.state)
                assertTrue(file.exists())
            }
        } finally {
            files.forEach { index.edit().remove(it.nameWithoutExtension).commit(); it.delete() }
            db.close()
            context.deleteDatabase("cleartune_account_$account.db")
        }
    }

    @Test fun publicPublicationIsVerifiedIndexedAndIndependentOfLogin() = runBlocking<Unit> {
        val store = DeviceDownloads(context)
        val account = accountStorageKey("https://test.example", UUID.randomUUID().toString())
        val id = UUID.randomUUID().toString()
        val source = File(context.cacheDir, "$id.wav").apply { writeBytes(ByteArray(4096) { it.toByte() }) }
        try {
            val item = store.publish(id, account, Song("one", "same name", suffix = "wav"), source)
            assertEquals("content", Uri.parse(item.uri).scheme)
            assertTrue(store.list().any { it.id == id && !it.legacy })
            assertEquals(item.uri, store.find(account, "one")!!.uri)
            assertNull(store.find(accountStorageKey("https://test.example", "other"), "one"))
            context.contentResolver.query(Uri.parse(item.uri), arrayOf(MediaStore.Audio.Media.RELATIVE_PATH,
                MediaStore.Audio.Media.IS_PENDING), null, null, null)!!.use {
                assertTrue(it.moveToFirst()); assertEquals("Music/ClearTune/", it.getString(0)); assertEquals(0, it.getInt(1))
            }
            assertEquals(item.uri, store.publish(id, account, item.song, source).uri)
            assertArrayEquals(source.readBytes(), context.contentResolver.openInputStream(Uri.parse(item.uri))!!.use { it.readBytes() })
            // Read a renamed and moved file through its stable MediaStore URI, then keep its last known folder.
            val movedName = "$id-renamed.wav"
            val movedFolder = "Music/Relocated/"
            context.contentResolver.update(Uri.parse(item.uri), android.content.ContentValues().apply {
                put(MediaStore.Audio.Media.RELATIVE_PATH, movedFolder)
                put(MediaStore.Audio.Media.DISPLAY_NAME, movedName)
            }, null, null)
            val details = store.fileDetails(item)
            assertEquals(movedName, details.name)
            assertEquals(movedFolder, details.directory)
            assertEquals(movedFolder, store.indexed(id)?.directory)
            store.remove(item, false)
            assertTrue(store.readable(item.uri))
            assertNull(store.find(account, "one"))
            context.contentResolver.delete(Uri.parse(item.uri), null, null)
        } finally {
            store.indexed(id)?.let { store.remove(it, store.readable(it.uri)) }
            source.delete(); context.deleteDatabase("cleartune_account_$account.db")
        }
    }

    @Test fun legacyAccountMigrationPublishesBeforeRemovingOriginalAndCanRetry() = runBlocking<Unit> {
        val store = DeviceDownloads(context)
        val account = accountStorageKey("https://legacy.example", UUID.randomUUID().toString())
        val id = UUID.randomUUID().toString()
        val folder = File(context.filesDir, "accounts/$account/offline_music").apply { mkdirs() }
        val source = File(folder, "$id.wav").apply { writeBytes(ByteArray(2048) { 42 }) }
        val partial = File(folder, "orphan.part").apply { writeBytes(byteArrayOf(1, 2)) }
        val db = DatabaseFactory.create(context, account)
        try {
            val song = Song("legacy-song", "Old song", suffix = "wav")
            db.mediaDao().upsertSongs(listOf(song.toEntity()))
            db.downloadDao().upsert(DownloadEntity(id, song.id, "COMPLETED", source.length(), source.length(),
                Uri.fromFile(source).toString(), null, System.currentTimeMillis()))
            val legacy = store.list().first { it.id == id && it.legacy }
            assertTrue(legacy.complete)
            assertFalse(store.list().first { it.uri == Uri.fromFile(partial).toString() }.complete)
            val failedId = UUID.randomUUID().toString()
            File(folder, "$failedId.revision").writeText("0")
            db.downloadDao().upsert(DownloadEntity(failedId, "failed-song", "FAILED", 0, 4096,
                null, "下载失败", System.currentTimeMillis()))
            assertEquals(listOf(legacy), store.completedSongs().filter { it.account == account })
            // Simulate interruption after public index commit but before private cleanup.
            val published = store.publish(id, account, song, source)
            assertTrue(source.exists())
            store.migrate(legacy)
            assertFalse(source.exists())
            assertEquals(published.uri, db.downloadDao().forRequest(id)!!.localUri)
            assertEquals(1, store.list().count { it.id == id })
            context.contentResolver.delete(Uri.parse(published.uri), null, null)
            assertNull(store.find(account, song.id))
            assertFalse(store.list().first { it.id == id }.available)
        } finally {
            store.indexed(id)?.let { store.remove(it, store.readable(it.uri)) }
            db.close(); context.deleteDatabase("cleartune_account_$account.db")
            folder.parentFile!!.deleteRecursively()
        }
    }
}
