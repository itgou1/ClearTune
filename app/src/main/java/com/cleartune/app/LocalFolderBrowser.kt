package com.cleartune.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cleartune.app.library.FolderLocation
import com.cleartune.app.library.FolderPage
import com.cleartune.core.model.Song

@Composable
internal fun LocalFolderBrowser(
    page: FolderPage?,
    loading: Boolean,
    error: String?,
    navigate: (FolderLocation?) -> Unit,
    retry: () -> Unit,
    play: (List<Song>, Int) -> Unit,
    songRow: @Composable (Song, () -> Unit) -> Unit,
) {
    val back = { navigate(page?.location?.parent()) }
    BackHandler(enabled = page?.canGoBack == true, onBack = back)
    key(page?.location) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
            if (page != null) item {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = if (page.canGoBack) 4.dp else 20.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (page.canGoBack) IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.folder_up))
                    }
                    Text(page.name ?: stringResource(R.string.nav_library), modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if ((page.location?.directory?.isNotEmpty() == true || page.songs.isNotEmpty()) && page.subtree.isNotEmpty()) {
                        TextButton(onClick = { play(page.subtree, 0) }) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.folder_play_count, page.subtree.size))
                        }
                    } else Text(stringResource(R.string.folder_count, page.folders.size),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (error != null) item { EmptyBlock(error, stringResource(R.string.refresh), retry) }
            if (page == null || loading && page.location == null && page.folders.isEmpty()) {
                item { LoadingBlock() }
            } else {
                if (page.folders.isEmpty() && page.songs.isEmpty() && error == null) item {
                    EmptyBlock(stringResource(R.string.empty_folders), stringResource(R.string.refresh), retry)
                }
                items(page.folders, key = { "folder:" + it.location.library + "/" + it.location.directory }) { folder ->
                    Row(Modifier.fillMaxWidth().clickable { navigate(folder.location) }
                        .padding(start = 20.dp, end = 16.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        StackedFolderIcon()
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                            Text(stringResource(R.string.song_count_compact, folder.count),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(Modifier.padding(start = 82.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
                itemsIndexed(page.songs, key = { _, song -> "song:" + song.id }) { index, song ->
                    songRow(song) { play(page.songs, index) }
                }
            }
        }
    }
}

@Composable
internal fun StackedFolderIcon() {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(50.dp).background(colors.primaryContainer.copy(alpha = 0.72f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center) {
        Box(Modifier.offset(x = (-4).dp, y = (-3).dp).size(width = 25.dp, height = 25.dp)
            .background(colors.primary.copy(alpha = 0.36f), RoundedCornerShape(5.dp)))
        Box(Modifier.offset(x = 4.dp, y = 3.dp).size(width = 31.dp, height = 23.dp)
            .background(colors.primary.copy(alpha = 0.86f), RoundedCornerShape(5.dp)))
    }
}
