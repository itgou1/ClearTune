package com.cleartune.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.datastore.PLAYBACK_CACHE_SIZE_OPTIONS_MB
import com.cleartune.core.player.PlaybackCacheStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import com.cleartune.core.datastore.CacheCapacityMode
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner

internal fun storageBytes(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> "%.2f GB".format(bytes / 1_073_741_824.0)
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

internal fun parseCacheCapacity(text: String, gb: Boolean): Int? = runCatching {
    val value = text.trim().toBigDecimal().multiply(if (gb) 1024.toBigDecimal() else 1.toBigDecimal()).intValueExact()
    value.takeIf { it in 512..32768 }
}.getOrNull()

private fun capacityNumber(mb: Int, gb: Boolean): String =
    if (gb) mb.toBigDecimal().divide(1024.toBigDecimal()).stripTrailingZeros().toPlainString() else mb.toString()

private fun capacityLabel(mb: Int, mode: CacheCapacityMode = CacheCapacityMode.PRESET): String {
    val gb = mode == CacheCapacityMode.CUSTOM_GB || (mode == CacheCapacityMode.PRESET && mb >= 1024)
    return "${capacityNumber(mb, gb)} ${if (gb) "GB" else "MB"}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CacheManagementScreen(onDownloads: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val preferences = remember { AppPreferences(context) }
    val settings by preferences.settings.collectAsState(initial = null)
    var preset by rememberSaveable { mutableStateOf<Int?>(null) }
    var playback by remember { mutableStateOf<Long?>(null) }
    var temporary by remember { mutableStateOf<Long?>(null) }
    var free by remember { mutableStateOf<Long?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmation by remember { mutableStateOf<String?>(null) }
    var capacityOpen by rememberSaveable { mutableStateOf(false) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    var gb by rememberSaveable { mutableStateOf(true) }
    val downloads = deviceDownloadSummary()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            message = null
        }
    }
    suspend fun refresh() {
        val sizes = withContext(Dispatchers.IO) {
            Triple(PlaybackCacheStore.size(context), com.cleartune.app.artwork.ArtworkCache.temporarySize(context),
                android.os.StatFs(context.filesDir.path).availableBytes)
        }
        playback = sizes.first; temporary = sizes.second; free = sizes.third
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        while (true) { if (!busy) runCatching { refresh() }.onFailure { message = it.message }; delay(5000) }
    } }
    val draft = if (custom) parseCacheCapacity(input, gb) else preset
    val mode = when {
        !custom -> CacheCapacityMode.PRESET
        gb -> CacheCapacityMode.CUSTOM_GB
        else -> CacheCapacityMode.CUSTOM_MB
    }
    val changed = draft != null && (draft != settings?.playbackCacheSizeMb || mode != settings?.cacheCapacityMode)
    val back = { if (!busy) onBack() }
    val closeCapacity = { if (!busy) capacityOpen = false }
    BackHandler { back() }
    fun openCapacity() {
        val current = settings ?: return
        preset = current.playbackCacheSizeMb.takeIf { it in PLAYBACK_CACHE_SIZE_OPTIONS_MB }
        custom = current.cacheCapacityMode != CacheCapacityMode.PRESET
        gb = current.cacheCapacityMode != CacheCapacityMode.CUSTOM_MB
        input = capacityNumber(current.playbackCacheSizeMb, gb)
        capacityOpen = true
    }
    fun save(confirmed: Boolean = false) {
        val value = draft ?: return
        if (busy || !changed) return
        busy = true
        scope.launch {
            try {
                val previous = settings?.playbackCacheSizeMb ?: return@launch
                if (value < previous && !confirmed) {
                    refresh()
                    if (value * 1_048_576L < (playback ?: 0)) { confirmation = "shrink"; return@launch }
                }
                preferences.setPlaybackCacheSizeMb(value, mode)
                if (value != previous) withContext(Dispatchers.IO) { PlaybackCacheStore.resize(context, value) }
                capacityOpen = false
                refresh()
                message = resources.getString(R.string.cache_saved)
            } catch (error: Exception) { message = error.message } finally { busy = false }
        }
    }
    Scaffold(
        topBar = { ClearTuneTopAppBar(stringResource(R.string.cache_management), onBack = back) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val total = playback?.let { audio -> temporary?.plus(audio) }
            val amount = total?.let(::storageBytes) ?: "…"
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.cache_total_title), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp),
                        itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(buildAnnotatedString {
                            append(amount.substringBefore(' '))
                            if (' ' in amount) withStyle(SpanStyle(fontSize = MaterialTheme.typography.titleLarge.fontSize)) {
                                append(" " + amount.substringAfter(' '))
                            }
                        }, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.SemiBold)
                        if (total == 0L) Text(stringResource(R.string.cache_empty), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(stringResource(R.string.device_free_space, free?.let(::storageBytes) ?: "…"),
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            CacheSection {
                CacheCleanupItem(Icons.Rounded.MusicNote, stringResource(R.string.cache_audio_title), playback,
                    stringResource(R.string.cache_audio_description), !busy) { confirmation = "playback" }
                HorizontalDivider()
                CacheCleanupItem(Icons.Rounded.Image, stringResource(R.string.cache_temporary_title), temporary,
                    stringResource(R.string.cache_temporary_description), !busy) { confirmation = "temporary" }
            }
            CacheSection {
                CacheNavigationRow(stringResource(R.string.cache_capacity_title),
                    settings?.let { capacityLabel(it.playbackCacheSizeMb, it.cacheCapacityMode) } ?: "…",
                    enabled = !busy && settings != null, onClick = ::openCapacity)
                HorizontalDivider()
                CacheNavigationRow(stringResource(R.string.downloaded_songs), downloads?.let { storageBytes(it.bytes) } ?: "…",
                    enabled = !busy, onClick = onDownloads, icon = Icons.Rounded.Download,
                    description = stringResource(R.string.cache_download_protection_short))
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
    if (capacityOpen && settings != null) AlertDialog(
        onDismissRequest = closeCapacity,
        title = { Text(stringResource(R.string.cache_capacity_title)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(R.string.cache_preset_mode, R.string.cache_custom_mode).forEachIndexed { index, label ->
                        SegmentedButton(selected = custom == (index == 1), enabled = !busy,
                            onClick = { custom = index == 1 }, shape = SegmentedButtonDefaults.itemShape(index, 2),
                            icon = {}) { Text(stringResource(label)) }
                    }
                }
                if (custom) {
                    var unitsOpen by remember { mutableStateOf(false) }
                    val invalid = draft == null && input.isNotEmpty()
                    OutlinedTextField(value = input, onValueChange = { input = it }, enabled = !busy,
                        modifier = Modifier.fillMaxWidth(), singleLine = true, isError = invalid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text(stringResource(R.string.cache_capacity_label)) },
                        supportingText = { Text(stringResource(when {
                            invalid -> R.string.cache_invalid_capacity
                            gb -> R.string.cache_range_gb
                            else -> R.string.cache_range_mb
                        })) },
                        trailingIcon = {
                            Box {
                                TextButton(enabled = !busy, onClick = { unitsOpen = true }) {
                                    Text(if (gb) "GB" else "MB")
                                    Icon(Icons.Rounded.ArrowDropDown, null)
                                }
                                DropdownMenu(expanded = unitsOpen, onDismissRequest = { unitsOpen = false }) {
                                    listOf(false, true).forEach { useGb ->
                                        DropdownMenuItem(text = { Text(if (useGb) "GB" else "MB") }, onClick = {
                                            draft?.let { input = capacityNumber(it, useGb) }
                                            gb = useGb
                                            unitsOpen = false
                                        })
                                    }
                                }
                            }
                        })
                } else {
                    FlowRow(maxItemsInEachRow = 3, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PLAYBACK_CACHE_SIZE_OPTIONS_MB.forEach { mb ->
                            FilterChip(selected = mb == preset, enabled = !busy,
                                onClick = { preset = mb; input = capacityNumber(mb, gb) },
                                leadingIcon = if (mb == preset) {{
                                    Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize))
                                }} else null,
                                label = { Text(capacityLabel(mb)) })
                        }
                    }
                }
                Text(stringResource(R.string.cache_limit_policy), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(enabled = changed && !busy, onClick = { save() }) { Text(stringResource(R.string.save_action)) } },
        dismissButton = { TextButton(enabled = !busy, onClick = closeCapacity) { Text(stringResource(R.string.cancel_action)) } },
    )
    confirmation?.let { kind ->
        AlertDialog(onDismissRequest = { confirmation = null },
            title = { Text(stringResource(when (kind) { "playback" -> R.string.cache_audio_title; "temporary" -> R.string.cache_temporary_title; else -> R.string.cache_capacity_title })) },
            text = { Text(stringResource(when (kind) { "shrink" -> R.string.cache_shrink_message; "playback" -> R.string.cache_audio_warning; else -> R.string.cache_temporary_warning })) },
            confirmButton = { TextButton(onClick = {
                confirmation = null
                when (kind) {
                    "shrink" -> save(true)
                    else -> scope.launch {
                        busy = true
                        try {
                            message = withContext(Dispatchers.IO) {
                                if (kind == "playback") {
                                    val result = PlaybackCacheStore.clear(context)
                                    resources.getString(R.string.cache_clear_result, storageBytes(result.bytes), result.skipped, result.failed)
                                } else {
                                    val before = com.cleartune.app.artwork.ArtworkCache.temporarySize(context)
                                    val ok = com.cleartune.app.artwork.ArtworkCache.clearTemporary(context)
                                    val after = com.cleartune.app.artwork.ArtworkCache.temporarySize(context)
                                    resources.getString(R.string.cache_clear_result, storageBytes((before - after).coerceAtLeast(0)), 0, if (ok) 0 else 1)
                                }
                            }; refresh()
                        } catch (error: Exception) { message = error.message } finally { busy = false }
                    }
                }
            }) { Text(stringResource(if (kind == "shrink") R.string.save_action else R.string.cache_cleanup_action)) } },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text(stringResource(R.string.cancel_action)) } })
    }
}

@Composable
private fun CacheSection(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

@Composable
private fun CacheCleanupItem(icon: ImageVector, title: String, bytes: Long?, description: String, enabled: Boolean, onClear: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(bytes?.let(::storageBytes) ?: "…", style = MaterialTheme.typography.titleSmall)
            if (bytes != null && bytes > 0) {
                val label = stringResource(R.string.cache_clear_category, title)
                TextButton(onClick = onClear, enabled = enabled, modifier = Modifier.semantics { contentDescription = label }) {
                    Text(stringResource(R.string.cache_cleanup_action))
                }
            }
        }
    }
}

@Composable
private fun CacheNavigationRow(title: String, value: String, enabled: Boolean, onClick: () -> Unit,
    icon: ImageVector? = null, description: String? = null) {
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.bodyMedium)
        Icon(Icons.Rounded.ChevronRight, null)
    }
}
