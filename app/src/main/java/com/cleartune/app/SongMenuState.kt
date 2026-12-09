package com.cleartune.app

import androidx.compose.runtime.compositionLocalOf
import com.cleartune.core.model.DownloadState

internal val LocalSongDownloads = compositionLocalOf<Map<String, DownloadState>> { emptyMap() }

internal val DownloadState?.menuLabel: Int get() = when (this) {
    DownloadState.COMPLETED -> R.string.menu_download_complete
    DownloadState.DOWNLOADING -> R.string.menu_download_active
    DownloadState.QUEUED -> R.string.menu_download_waiting
    DownloadState.PAUSED -> R.string.menu_download_resume
    DownloadState.FAILED -> R.string.menu_download_retry
    null -> R.string.menu_download_song
}
internal val DownloadState?.canRequest: Boolean get() = when (this) {
    DownloadState.COMPLETED, DownloadState.DOWNLOADING, DownloadState.QUEUED -> false
    else -> true
}
