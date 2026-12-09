package com.cleartune.app

import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cleartune.app.download.DeviceDownload
import java.util.Locale

@Composable
internal fun DownloadFileInfoDialog(item: DeviceDownload, onDismiss: () -> Unit, onLocate: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    var expanded by rememberSaveable(item.uri) { mutableStateOf(false) }
    val expandedLabel = stringResource(if (expanded) R.string.download_info_expanded else R.string.download_info_collapsed)
    val directory = item.directory?.trimEnd('/')
    val location = when {
        item.legacy -> stringResource(R.string.download_info_private)
        !directory.isNullOrEmpty() -> {
            val parts = directory.split('/').toMutableList()
            if (parts.first() == "Music") parts[0] = stringResource(R.string.download_info_music)
            parts.joinToString(" / ").trim()
        }
        Uri.parse(item.uri).let { it.scheme == "content" && it.authority != android.provider.MediaStore.AUTHORITY } ->
            stringResource(R.string.download_info_document)
        else -> stringResource(R.string.download_info_unknown_folder)
    }
    val format = item.name.substringAfterLast('.', "").ifBlank { item.song.suffix.orEmpty() }
        .takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) }?.uppercase(Locale.ROOT)
    val artist = item.song.artistName.ifBlank { stringResource(R.string.unknown_artist) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.device_file_info), fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.primaryContainer) {
                        Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.MusicNote, null, tint = colors.onPrimaryContainer)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.song.title, style = type.titleLarge, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                        Text(listOfNotNull(artist, format, storageBytes(item.bytes)).joinToString(" · "),
                            style = type.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
                if (!item.available) Surface(shape = RoundedCornerShape(12.dp), color = colors.errorContainer) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Warning, null, tint = colors.onErrorContainer)
                        Column {
                            Text(stringResource(R.string.download_info_unavailable), color = colors.onErrorContainer)
                            if (!item.legacy) TextButton(onClick = onLocate, contentPadding = PaddingValues(horizontal = 0.dp)) {
                                Text(stringResource(R.string.device_relocate))
                            }
                        }
                    }
                }
                if (!item.complete) Text(stringResource(R.string.device_partial), color = colors.error)
                if (item.needsUpdate) Text(stringResource(R.string.device_needs_update), color = colors.onSurfaceVariant)
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(R.string.download_info_name), style = type.labelMedium, color = colors.onSurfaceVariant)
                    SelectionContainer { Text(item.name, style = type.bodyLarge, color = colors.onSurface) }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(if (item.available) R.string.download_info_folder else R.string.download_info_last_folder),
                        style = type.labelMedium, color = colors.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Folder, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
                        Text(location, style = type.bodyLarge, color = colors.onSurface)
                    }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = !expanded }
                    .semantics { stateDescription = expandedLabel }.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.download_info_technical), Modifier.weight(1f), color = colors.onSurfaceVariant)
                    Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = colors.onSurfaceVariant)
                }
                if (expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (item.legacy) Text(stringResource(R.string.device_legacy_account, item.account.take(8)), style = type.bodySmall)
                        val uriLabel = stringResource(R.string.download_info_uri)
                        Text(uriLabel, style = type.labelMedium)
                        SelectionContainer { Text(item.uri, style = type.bodyMedium) }
                        TextButton(onClick = {
                            context.getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText(uriLabel, item.uri))
                        }) { Text(stringResource(R.string.download_info_copy_uri)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.device_close)) } },
    )
}
