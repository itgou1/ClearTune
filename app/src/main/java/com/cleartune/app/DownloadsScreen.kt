package com.cleartune.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cleartune.app.download.DownloadWorker
import com.cleartune.core.model.DownloadItem
import com.cleartune.core.model.DownloadState
import com.cleartune.core.model.Song

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadsScreen(
    downloads: List<DownloadItem>,
    songs: List<Song>,
    showTasks: Boolean,
    onSelectTasks: (Boolean) -> Unit,
    onPause: (DownloadItem) -> Unit,
    onRetry: (DownloadItem, Song) -> Unit,
    onDelete: (DownloadItem) -> Unit,
    onBack: () -> Unit,
    onBrowseLibrary: () -> Unit,
) {
    val tabs: @Composable (Boolean) -> Unit = { enabled ->
        PrimaryTabRow(selectedTabIndex = if (showTasks) 1 else 0) {
            Tab(selected = !showTasks, onClick = { onSelectTasks(false) }, enabled = enabled,
                text = { Text(stringResource(R.string.menu_download_complete)) })
            Tab(selected = showTasks, onClick = { onSelectTasks(true) }, enabled = enabled,
                text = { Text(stringResource(R.string.download_tasks)) })
        }
    }
    if (!showTasks) {
        DeviceDownloadsScreen(title = R.string.my_downloads, tabs = tabs, onBack = onBack)
        return
    }
    val tasks = downloads.filter { it.state != DownloadState.COMPLETED }
    val songsById = remember(songs) { songs.associateBy(Song::id) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    Scaffold(
        topBar = {
            Column {
                ClearTuneTopAppBar(title = stringResource(R.string.my_downloads), onBack = onBack)
                tabs(true)
            }
        },
    ) { padding ->
        if (tasks.isEmpty()) {
            ClearTuneEmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                title = stringResource(R.string.my_no_download_tasks),
                description = stringResource(R.string.no_downloads),
                icon = Icons.Rounded.Download,
                action = stringResource(R.string.browse_library),
                onAction = onBrowseLibrary,
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "download-limit") {
                    Text(
                        stringResource(R.string.download_concurrency_limit, DownloadWorker.MAX_CONCURRENT_DOWNLOADS),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(tasks, key = { "song:${it.songId}" }) { item ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        val song = songsById[item.songId]
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                song?.title ?: item.songId,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                "${item.state.label()} · ${formatBytes(item.bytesDownloaded)}" +
                                    (item.totalBytes?.let { " / ${formatBytes(it)}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (item.state in setOf(DownloadState.QUEUED, DownloadState.DOWNLOADING)) {
                                if (item.state == DownloadState.DOWNLOADING && item.totalBytes == null) {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        progress = { item.progress.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                    )
                                }
                            }
                            item.failureReason?.let {
                                Text(
                                    it,
                                    color = if (item.state == DownloadState.FAILED) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                when (item.state) {
                                    DownloadState.QUEUED, DownloadState.DOWNLOADING -> {
                                        TextButton(onClick = { onPause(item) }) {
                                            Text(stringResource(R.string.download_pause))
                                        }
                                    }
                                    DownloadState.PAUSED, DownloadState.FAILED -> {
                                        song?.let {
                                            TextButton(onClick = { onRetry(item, it) }) {
                                                Text(stringResource(if (item.state == DownloadState.FAILED) R.string.retry_action else R.string.download_continue))
                                            }
                                        }
                                    }
                                    DownloadState.COMPLETED -> Unit
                                }
                                TextButton(onClick = { pendingDeleteId = item.requestId }) {
                                    val active = item.state == DownloadState.QUEUED || item.state == DownloadState.DOWNLOADING
                                    Text(stringResource(if (active) R.string.cancel_download_task else R.string.remove_download_task))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    tasks.firstOrNull { it.requestId == pendingDeleteId }?.let { item ->
        val active = item.state == DownloadState.QUEUED || item.state == DownloadState.DOWNLOADING
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(stringResource(if (active) R.string.cancel_download_question else R.string.remove_download_question)) },
            text = { Text(stringResource(R.string.cancel_download_explanation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(item)
                        pendingDeleteId = null
                    },
                ) {
                    Text(
                        stringResource(if (active) R.string.confirm_cancel_action else R.string.remove_download_task),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(stringResource(R.string.cancel_action))
                }
            },
        )
    }
}

@Composable
private fun DownloadState.label(): String = stringResource(when (this) {
    DownloadState.QUEUED -> R.string.download_queued
    DownloadState.DOWNLOADING -> R.string.download_downloading
    DownloadState.PAUSED -> R.string.download_paused
    DownloadState.FAILED -> R.string.download_failed
    DownloadState.COMPLETED -> R.string.download_completed
})

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_073_741_824 -> "%.1f GB".format(bytes / 1_073_741_824.0)
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1_024 -> "%.1f KB".format(bytes / 1_024.0)
    else -> "$bytes B"
}
