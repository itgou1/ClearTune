package com.cleartune.app.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.*
import com.cleartune.app.displayableArtworkId
import com.cleartune.app.artwork.ArtworkCache
import com.cleartune.app.auth.AccountSession
import com.cleartune.core.database.DownloadEntity
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.model.DownloadItem
import com.cleartune.core.model.DownloadState
import com.cleartune.core.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class DownloadEnqueueResult(val queuedCount: Int, val alreadyDownloadedCount: Int,
    val waitingForWifi: Boolean, val failedCount: Int = 0, val alreadyQueuedCount: Int = 0)

class DownloadRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val session: AccountSession,
    private val preferences: AppPreferences,
    private val scheduler: DownloadScheduler,
) {
    private val dao = session.database.downloadDao()
    private val sessionTag = "download-session:${session.token}"
    val downloads: Flow<List<DownloadItem>> = dao.observeAll().map { rows ->
        rows.map { row -> DownloadItem(row.requestId, row.songId,
            runCatching { DownloadState.valueOf(row.state) }.getOrDefault(DownloadState.FAILED),
            row.bytesDownloaded, row.totalBytes, row.localUri, row.failureReason) }
    }

    /** Observe the scheduler even while the downloads page is closed. */
    suspend fun monitor() = coroutineScope {
        launch {
            preferences.settings.map { it.wifiOnlyDownloads }.distinctUntilChanged()
                .onEach {
                    applyNetworkPolicy(it)
                    if (session.active) OfflineArtworkWorker.enqueue(context, session.accountKey, session.token,
                        it, replace = true)
                }
                .retryWhen { _, _ -> delay(2_000); true }
                .collect()
        }
        launch {
            val network = flow {
                while (currentCoroutineContext().isActive) { emit(networkState()); delay(2_000) }
            }
            combine(dao.observeAll(), scheduler.observe(), network,
                preferences.settings.map { it.wifiOnlyDownloads }.distinctUntilChanged()) { rows, work, net, wifi ->
                MonitorSnapshot(rows, work, net, wifi)
            }.onEach { reconcile(it) }.retryWhen { _, _ -> delay(2_000); true }.collect()
        }
    }

    suspend fun enqueue(songs: List<Song>): DownloadEnqueueResult = operations.withLock { enqueueLocked(songs) }

    private suspend fun enqueueLocked(songs: List<Song>): DownloadEnqueueResult {
        if (!session.active) return DownloadEnqueueResult(0, 0, false)
        val wifiOnly = preferences.settings.first().wifiOnlyDownloads
        val waitingForWifi = wifiOnly && !networkState().unmetered
        var queued = 0
        var already = 0
        var alreadyQueued = 0
        var failed = 0
        val device = DeviceDownloads(context)
        for (song in songs.distinctBy { it.id }) {
            if (!session.active) break
            val existing = dao.forSong(song.id)
            if (existing?.state in ACTIVE) {
                alreadyQueued++
                continue
            }
            try {
                val checkpoint = DownloadCheckpoint(context, session.accountKey, song.id)
                existing?.requestId?.toUuid()?.let { scheduler.cancel(it) }
                checkpoint.locked {
                    if (existing != null) {
                        checkpoint.adoptLegacy(legacyOwners(existing))
                        device.discardPending(existing.requestId)
                    }
                    val published = device.find(session.accountKey, song.id, song.sizeBytes)
                    if (published != null) {
                        checkpoint.clear()
                        if (existing?.state != "COMPLETED" || existing.localUri != published.uri) {
                            dao.upsert(DownloadEntity(published.id, song.id, "COMPLETED", published.bytes,
                                published.bytes, published.uri, null, System.currentTimeMillis()))
                        }
                        already++
                    } else if (existing?.state == "COMPLETED" &&
                        device.readableLegacy(existing.localUri, song.sizeBytes, existing.totalBytes)) {
                        already++
                    } else {
                        val id = UUID.randomUUID()
                        val bytes = checkpoint.partial.length()
                        val row = DownloadEntity(id.toString(), song.id, "QUEUED", bytes,
                            song.sizeBytes?.takeIf { it > 0 } ?: existing?.totalBytes, null, null, System.currentTimeMillis())
                        if (existing == null) dao.upsert(row)
                        else check(dao.requeue(existing.requestId, row.requestId, bytes, row.totalBytes, row.updatedAt) == 1)
                        try {
                            scheduler.enqueue(request(id, song.id, wifiOnly))
                            if (!session.active) { pauseRecord(row, "已退出账号"); scheduler.cancel(id) } else queued++
                        } catch (cancelled: CancellationException) { throw cancelled
                        } catch (_: Exception) {
                            dao.updateProgress(row.requestId, "FAILED", bytes, row.totalBytes, null,
                                "无法提交后台下载任务，请点击继续重试", System.currentTimeMillis())
                            failed++
                        }
                    }
                }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { failed++ }
        }
        return DownloadEnqueueResult(queued, already, waitingForWifi && queued > 0, failed, alreadyQueued)
    }

    suspend fun pause(item: DownloadItem) = operations.withLock {
        val row = dao.forRequest(item.requestId) ?: return@withLock
        pauseRecord(row, "已暂停，可点击继续下载")
        row.requestId.toUuid()?.let { scheduler.cancel(it) }
        val checkpoint = DownloadCheckpoint(context, session.accountKey, row.songId)
        checkpoint.locked {
            checkpoint.adoptLegacy(legacyOwners(row))
            dao.setPausedBytes(row.requestId, checkpoint.partial.length())
        }
    }

    suspend fun retry(item: DownloadItem, song: Song): DownloadEnqueueResult = operations.withLock {
        if (dao.forRequest(item.requestId)?.songId != song.id) return@withLock DownloadEnqueueResult(0, 0, false)
        enqueueLocked(listOf(song))
    }

    suspend fun delete(item: DownloadItem) = operations.withLock {
        val row = dao.forRequest(item.requestId) ?: return@withLock
        check(row.localUri == null || com.cleartune.core.player.PlaybackCacheStore.currentLocalUri != row.localUri) { "文件正在播放，请切换歌曲后再删除" }
        pauseRecord(row, "正在取消下载")
        row.requestId.toUuid()?.let { scheduler.cancel(it) }
        val checkpoint = DownloadCheckpoint(context, session.accountKey, row.songId)
        checkpoint.locked {
            val stopped = dao.forRequest(row.requestId) ?: return@locked
            checkpoint.removeLegacy(legacyOwners(stopped))
            checkpoint.clear()
            val device = DeviceDownloads(context)
            device.discardPending(stopped.requestId)
            val indexed = device.indexed(stopped.requestId)
            val keepPublishedFile = stopped.state == "FAILED" && stopped.localUri != null
            if (indexed != null) device.remove(indexed, deleteFile = !keepPublishedFile)
            else stopped.localUri?.takeUnless { keepPublishedFile }?.let { device.deleteDownloadUri(it) }
            dao.delete(stopped.requestId)
        }
        ArtworkCache.pruneOffline(context, session.accountKey) {
            dao.all().mapNotNull { session.database.mediaDao().song(it.songId)?.coverArtId.displayableArtworkId() }.toSet()
        }
    }

    private suspend fun legacyOwners(row: DownloadEntity): List<UUID> {
        val id = row.requestId.toUuid() ?: return emptyList()
        if (!File(context.filesDir, "accounts/${session.accountKey}/offline_music").isDirectory) return listOf(id)
        val work = scheduler.observe().first().associateBy { it.id }
        val owners = mutableSetOf<UUID>()
        var owner: UUID? = id
        while (owner != null && owners.add(owner)) {
            owner = work[owner]?.tags?.firstOrNull { it.startsWith("download-resume:") }
                ?.removePrefix("download-resume:")?.toUuid()
        }
        return owners.toList()
    }

    private suspend fun pauseRecord(row: DownloadEntity, reason: String) {
        dao.updateProgress(row.requestId, "PAUSED", row.bytesDownloaded, row.totalBytes,
            row.localUri, reason, System.currentTimeMillis())
    }

    internal suspend fun applyNetworkPolicy(wifiOnly: Boolean) = operations.withLock {
        if (!session.active) return@withLock
        val work = scheduler.observe().first().associateBy { it.id.toString() }
        val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        for (row in dao.all().filter { it.state in ACTIVE }) {
            val info = work[row.requestId] ?: continue
            if (info.state.isFinished) continue
            try {
                if (sessionTag !in info.tags) {
                    pauseRecord(row, "旧任务需要重新安排，请点击继续")
                    scheduler.cancel(info.id)
                } else if (info.constraints.requiredNetworkType != networkType) {
                    scheduler.update(request(info.id, row.songId, wifiOnly,
                        info.tags.firstOrNull { it.startsWith("download-resume:") }?.removePrefix("download-resume:")))
                }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { pauseRecord(row, "网络限制更新失败，请点击继续重试") }
        }
    }

    private suspend fun reconcile(snapshot: MonitorSnapshot) = operations.withLock {
        if (!session.active) return@withLock
        val now = System.currentTimeMillis()
        val work = snapshot.work.associateBy { it.id.toString() }
        // A large enqueue can hold the mutex while a scheduler snapshot becomes stale.
        // Verify missing jobs before reporting a failure. The DAO compares state and
        // timestamp to avoid overwriting progress written after the row snapshot.
        var latestWork: Map<String, WorkInfo>? = null
        for (row in snapshot.rows) {
            if (row.state !in ACTIVE) continue
            var info = work[row.requestId]
            if (info == null && now - row.updatedAt >= 30_000) {
                if (latestWork == null) latestWork = scheduler.observe().first().associateBy { it.id.toString() }
                info = latestWork[row.requestId]
            }
            if (row.state == "DOWNLOADING" && info?.state == WorkInfo.State.ENQUEUED && now - row.updatedAt < 2_000) continue
            val status = downloadStatus(row, info?.state, info?.runAttemptCount ?: 0,
                info?.outputData?.getString(DownloadWorker.KEY_ERROR), snapshot.network.connected,
                snapshot.network.unmetered, snapshot.wifiOnly, now) ?: continue
            dao.reconcile(row.requestId, row.state, row.updatedAt, status.state, status.reason, now)
        }
    }

    private fun request(id: UUID, songId: String, wifiOnly: Boolean, resumeFrom: String? = null): OneTimeWorkRequest {
        val tags = buildSet {
            add(sessionTag)
            resumeFrom?.let { add("download-resume:$it") }
        }
        val data = workDataOf(DownloadWorker.KEY_SONG_ID to songId, DownloadWorker.KEY_ACCOUNT to session.accountKey,
            DownloadWorker.KEY_SESSION to session.token, DownloadWorker.KEY_RESUME to resumeFrom)
        return downloadWorkRequest(id, data, tags, wifiOnly)
    }

    private fun networkState(): DownloadNetwork {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
        return DownloadNetwork(capabilities != null,
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true)
    }
    private fun String.toUuid(): UUID? = runCatching { UUID.fromString(this) }.getOrNull()
    private data class DownloadNetwork(val connected: Boolean, val unmetered: Boolean)
    private data class MonitorSnapshot(val rows: List<DownloadEntity>, val work: List<WorkInfo>,
        val network: DownloadNetwork, val wifiOnly: Boolean)
    private companion object { val operations = Mutex(); val ACTIVE = setOf("QUEUED", "DOWNLOADING") }
}
