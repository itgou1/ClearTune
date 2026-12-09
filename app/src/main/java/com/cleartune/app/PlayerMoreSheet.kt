package com.cleartune.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cleartune.core.model.DownloadState
import com.cleartune.core.model.Song

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerMoreSheet(
    song: Song,
    downloadState: DownloadState?,
    artwork: @Composable (Modifier) -> Unit,
    onDismiss: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onEditTags: () -> Unit,
    onDetails: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val artist = song.displayArtistName()
    val albumId = song.albumId?.takeIf { it.isNotBlank() }
    val artistId = song.artistId?.takeIf { it.isNotBlank() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.secondary.copy(alpha = 0.65f)) },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                artwork(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(song.title, style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    artist?.let {
                        Text(it, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Icon(Icons.Rounded.Equalizer, null, Modifier.size(30.dp), tint = colors.secondary)
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Shortcut(stringResource(R.string.add_to_playlist), Icons.AutoMirrored.Rounded.PlaylistAdd,
                    onAddToPlaylist, Modifier.weight(1f), highlighted = true)
                Shortcut(stringResource(downloadState.menuLabel),
                    if (downloadState == DownloadState.COMPLETED) Icons.Outlined.CheckCircle else Icons.Rounded.Download,
                    onDownload, Modifier.weight(1f), enabled = downloadState.canRequest)
                Shortcut(stringResource(R.string.player_share_song), Icons.Rounded.Share, onShare, Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            MoreRow(stringResource(R.string.player_view_album), Icons.Rounded.Album,
                subtitle = if (albumId == null) stringResource(R.string.player_album_unavailable)
                    else song.displayAlbumName() ?: stringResource(R.string.player_song_album),
                enabled = albumId != null) { albumId?.let(onAlbum) }
            MoreRow(stringResource(R.string.player_view_artist), Icons.Rounded.Person,
                subtitle = if (artistId == null) stringResource(R.string.player_artist_unavailable)
                    else artist ?: stringResource(R.string.player_song_artist),
                enabled = artistId != null) { artistId?.let(onArtist) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.outlineVariant.copy(alpha = 0.55f))
            MoreRow(stringResource(R.string.edit_music_tags), Icons.AutoMirrored.Rounded.Label, onClick = onEditTags)
            MoreRow(stringResource(R.string.song_details), Icons.Rounded.Info, onClick = onDetails)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun Shortcut(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = if (highlighted) colors.secondaryContainer else colors.surfaceContainerHigh,
    ) {
        Column(
            Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 72.dp).padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
        ) {
            Icon(icon, null, Modifier.size(25.dp), tint = colors.secondary)
            Text(label, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun MoreRow(
    label: String,
    icon: ImageVector,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val detailColor = colors.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.6f)
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = if (subtitle == null) 52.dp else 60.dp)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, null, tint = detailColor)
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = if (enabled) colors.onSurface else detailColor)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = detailColor,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (enabled) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = detailColor)
    }
}
