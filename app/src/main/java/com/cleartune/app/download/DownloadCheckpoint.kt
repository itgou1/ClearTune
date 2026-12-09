package com.cleartune.app.download

import android.content.Context
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One writable checkpoint per account and song, independent of WorkManager attempt IDs. */
internal class DownloadCheckpoint(context: Context, account: String, songId: String) {
    private val accountFolder = File(context.filesDir, "accounts/$account")
    private val folder = File(accountFolder, "download_tasks")
    private val key = MessageDigest.getInstance("SHA-256").digest(songId.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
    val partial = File(folder, "$key.part")
    private val revision = File(folder, "$key.revision")

    private class Owner(val mutex: Mutex = Mutex(), var users: Int = 0)
    private companion object { val owners = mutableMapOf<File, Owner>() }

    suspend fun <T> locked(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        val owner = synchronized(owners) { owners.getOrPut(partial) { Owner() }.also { it.users++ } }
        try { owner.mutex.withLock { block() } }
        finally { synchronized(owners) { if (--owner.users == 0) owners.remove(partial) } }
    }

    fun prepare(version: Long) {
        check(folder.isDirectory || folder.mkdirs() || folder.isDirectory) { "无法创建续传目录" }
        if (partial.exists() && revision.takeIf { it.isFile }?.readText()?.toLongOrNull() != version) clear()
        revision.writeText(version.toString())
    }

    /** Move a checkpoint created by an older build while its task still owns it. */
    fun adoptLegacy(ids: List<UUID>) {
        val legacy = File(accountFolder, "offline_music")
        for (id in ids.distinct()) {
            val old = File(legacy, "$id.part")
            val marker = File(legacy, "$id.revision")
            if (old.isFile && !partial.exists()) {
                val version = if (marker.exists()) marker.readText().toLongOrNull() ?: -1L else 0L
                prepare(version)
                check(old.renameTo(partial)) { "无法接管旧版续传文件" }
            } else old.removeChecked()
            marker.removeChecked()
        }
    }

    fun removeLegacy(ids: List<UUID>) {
        val legacy = File(accountFolder, "offline_music")
        for (id in ids.distinct()) {
            File(legacy, "$id.part").removeChecked()
            File(legacy, "$id.revision").removeChecked()
        }
    }

    fun clear() {
        partial.removeChecked()
        revision.removeChecked()
    }
}

internal fun File.removeChecked() {
    check(!exists() || (isFile && delete()) || !exists()) { "无法删除下载临时文件，请重试" }
}
