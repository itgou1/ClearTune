package com.cleartune.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cleartune.app.charts.ChartController
import com.cleartune.core.model.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.cleartune.app.library.MusicViewModel
import com.cleartune.app.player.PlayerViewModel
import com.cleartune.app.charts.ChartPage
import java.text.DateFormat
import java.util.Date

@Composable
internal fun ChartTabs(charts: Boolean, change: () -> Unit) {
    PrimaryTabRow(selectedTabIndex = if (charts) 1 else 0) {
        Tab(selected = !charts, onClick = { if (charts) change() }, text = { Text("私人推荐") })
        Tab(selected = charts, onClick = { if (!charts) change() }, text = { Text("排行榜") })
    }
}

@Composable
private fun Poster(board: MusicChart, play: (() -> Unit)? = null) {
    val color = when (board.source) {
        MusicSource.BILI -> Color(0xffb32d64)
        MusicSource.AUDIUS -> Color(0xff4039a6)
        MusicSource.JAMENDO -> Color(0xff116957)
        MusicSource.LISTEN -> Color(0xff294e9e)
        else -> Color(0xffa42d39)
    }
    Box(Modifier.size(112.dp).clip(RoundedCornerShape(16.dp))) {
        androidx.compose.foundation.Image(painterResource(clearTuneFallbackCover(board.name)), null, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(color, color.copy(alpha = .38f)))).padding(10.dp)) {
            Text(board.source.label, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            Text(board.title, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        }
        if (play != null) FilledTonalIconButton(onClick = play, modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp).size(38.dp)) {
            Icon(Icons.Rounded.PlayArrow, "播放${board.title}")
        }
    }
}

@Composable
internal fun ChartOverview(
    controller: ChartController,
    onBack: () -> Unit, onManage: () -> Unit, onOpen: (MusicChart) -> Unit, onPrivate: () -> Unit,
) {
    val settings = controller.settings
    var filter by rememberSaveable { mutableStateOf<MusicSource?>(null) }
    val selected = filter?.takeIf { it in settings.visible }
    Scaffold(topBar = {
        ClearTuneTopAppBar("发现音乐", onBack) {
            IconButton(onClick = onManage) { Icon(Icons.Rounded.Tune, "排行榜与音源") }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ChartTabs(true, onPrivate)
            if (!settings.enabled || settings.visible.isEmpty()) {
                ChartEmpty(if (settings.enabled) "暂无展示的榜单" else "开启音乐排行榜",
                    "选择平台后，可查看热门歌曲并在线收听。", "管理排行榜", onManage)
                return@Column
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected == null, onClick = { filter = null }, label = { Text("全部") })
                settings.visible.forEach { source ->
                    FilterChip(selected == source, onClick = { filter = source }, label = { Text(source.label) })
                }
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(MusicChart.entries.filter { it.source in settings.visible && (selected == null || it.source == selected) },
                    key = { it.name }) { board ->
                    LaunchedEffect(board, settings) { controller.load(board) }
                    val page = controller.pages[board] ?: ChartPage()
                    Card(onClick = { onOpen(board) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Poster(board) { onOpen(board) }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (page.rows.isEmpty()) {
                                    Text(page.error ?: "正在加载…", style = MaterialTheme.typography.bodySmall)
                                    if (page.error != null) TextButton(onClick = { controller.load(board, true) }) { Text("重试") }
                                }
                                page.rows.take(3).forEachIndexed { i, entry ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text((i+1).toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartEmpty(title: String, text: String, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.Leaderboard, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(text)
        Button(onClick = onClick) { Text(action) }
    }
}

@Composable
internal fun ChartDetail(
    board: MusicChart, music: MusicViewModel, player: PlayerViewModel,
    onBack: () -> Unit, onManage: () -> Unit, playOnEntry: Boolean,
    download: (Song) -> Unit, share: (Song) -> Unit,
) {
    val controller = player.charts
    val settings = controller.settings
    val library by music.libraryState.collectAsStateWithLifecycle()
    val playback by player.state.collectAsStateWithLifecycle()
    val page = controller.pages[board] ?: ChartPage()
    val allowed = settings.enabled && board.source in settings.visible
    LaunchedEffect(board, settings) { if (allowed) controller.load(board) }
    var help by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf<ChartEntry?>(null) }
    var playChoice by remember { mutableStateOf(false) }
    var actions by remember { mutableStateOf<ChartEntry?>(null) }
    var details by remember { mutableStateOf<Song?>(null) }
    var add by remember { mutableStateOf<Song?>(null) }
    val rows by remember(page.rows, library.songs, settings) {
        derivedStateOf { page.rows.map { controller.resolve(it, library.songs) } }
    }
    val playable = rows.filterNotNull()
    var pendingStart by remember(board) { mutableStateOf(playOnEntry) }
    LaunchedEffect(board, page.rows, page.error, allowed) {
        if (pendingStart && (!allowed || page.rows.isNotEmpty() || page.error != null)) {
            pendingStart = false
            if (allowed && playable.isNotEmpty()) player.playChart(playable, 0, false)
        }
    }
    fun start(index: Int, shuffle: Boolean = false) {
        val position = if (shuffle) playable.indices.random() else rows.take(index).count { it != null }
        player.playChart(playable, position, shuffle)
    }
    Scaffold(topBar = {
        ClearTuneTopAppBar("排行榜", onBack) {
            IconButton(onClick = { controller.load(board, true) }, enabled = allowed && !page.loading) {
                Icon(Icons.Rounded.Refresh, "刷新榜单")
            }
            IconButton(onClick = onManage) { Icon(Icons.Rounded.Tune, "排行榜与音源") }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !allowed -> ChartEmpty("榜单未开启", board.label, "管理排行榜", onManage)
                page.rows.isEmpty() && page.error != null ->
                    ChartEmpty("榜单加载失败", page.error, "重新加载") { controller.load(board, true) }
                page.rows.isEmpty() -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Poster(board)
                            Column {
                                Text(board.source.label)
                                Text(board.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("共 ${rows.size} 首 · ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(page.updated))} 刷新",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (page.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        page.error?.let { Text("$it，正在显示上次结果", Modifier.padding(horizontal = 18.dp)) }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = { start(0) }, enabled = playable.isNotEmpty(), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.PlayArrow, null)
                                Text("播放全部")
                            }
                            FilledTonalButton(onClick = { start(0, true) }, enabled = playable.isNotEmpty()) {
                                Icon(Icons.Rounded.Shuffle, null)
                                Text("随机播放")
                            }
                        }
                        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${playable.size} 首可播放" + if (playable.size < rows.size) " · 跳过待选歌曲" else "",
                                Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { help = true }) { Text("可用操作") }
                        }
                    }
                    itemsIndexed(page.rows, key = { _, entry -> entry.identity }) { i, entry ->
                        val song = rows[i]
                        LaunchedEffect(entry, settings, library.songs) {
                            if (song == null) controller.search(entry, manual = false)
                        }
                        val active = song != null && playback.currentSong?.id == song.id &&
                            playback.currentSong?.chart?.entry?.identity == entry.identity
                        val version = song?.chart
                        val source = version?.source?.label ?: "待选音源"
                        ListItem(
                            headlineContent = { Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) },
                            supportingContent = {
                                Text("${entry.artist} · $source", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (version?.source == MusicSource.BILI) Text(version.title, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            },
                            leadingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text((i+1).toString(), Modifier.width(28.dp), color = MaterialTheme.colorScheme.primary)
                                    if (song != null && !song.external) CoverArt(song.displayCoverArtId(), entry.title, music, Modifier.size(44.dp))
                                    else ChartArt(entry.artwork, entry.title)
                                }
                            },
                            trailingContent = { IconButton(onClick = { actions = entry }) { Icon(Icons.Rounded.MoreVert, "更多操作") } },
                            modifier = Modifier.clickable {
                                when {
                                    song == null -> { playChoice = true; picker = entry }
                                    else -> start(i)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
    actions?.let { entry ->
        val song = controller.resolve(entry, library.songs)
        val tags = com.cleartune.app.metadata.LocalMusicTagActions.current
        ChartActions(entry, song, dismiss = { actions = null }, choose = { playChoice = false; picker = entry },
            canQueue = playback.currentSong?.queueForActions == MusicQueue.CHART,
            next = player::playNext, append = player::append, like = music::toggleSongFavorite, playlist = { add = it },
            download = download, share = share, tag = { tags.open(it) }, details = { details = it })
    }
    picker?.let { entry ->
        ChartPicker(entry, controller.resolve(entry, library.songs), controller, library.songs,
            onManage, { picker = null }) { choice ->
            controller.choose(choice)
            if (playChoice) {
                val selected = page.rows.indexOf(entry)
                if (selected >= 0) {
                    val updated = page.rows.mapNotNull { controller.resolve(it, library.songs) }
                    val position = updated.indexOfFirst { it.chart?.entry?.identity == entry.identity }
                    if (position >= 0) player.playChart(updated, position, false)
                }
            }
        }
    }
    add?.let { song -> PlaylistPickerDialog(library.playlists, music, { music.addPlaylistSong(it, song.id); add = null }, { add = null }) }
    details?.let { song -> SongDetailsDialog(song, { details = null }) { CoverArt(song.displayCoverArtId(), song.title, music, it) } }
    if (help) ChartHelp { help = false }
}

@Composable
private fun ChartArt(url: String?, title: String) {
    val placeholder = painterResource(clearTuneFallbackCover(title))
    AsyncImage(url, null, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)), placeholder = placeholder,
        error = placeholder, fallback = placeholder, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChartPicker(
    entry: ChartEntry, active: Song?, controller: ChartController, library: List<Song>,
    manage: () -> Unit, dismiss: () -> Unit, choose: (Song) -> Unit,
) {
    var reload by remember(entry) { mutableIntStateOf(0) }
    var loading by remember(entry) { mutableStateOf(false) }
    LaunchedEffect(entry, reload, controller.settings) {
        loading = true
        try { controller.search(entry, true) } finally { loading = false }
    }
    val versions = controller.versions(entry, library)
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            item {
                Text(if (active == null) "选择音源" else "切换音源", Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.titleLarge)
                Text("${entry.title} · ${entry.board.label}", Modifier.padding(20.dp, 8.dp))
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                else {
                    val error = controller.searchError(entry)
                    if (error != null) Text(error, Modifier.padding(20.dp))
                    else if (versions.isEmpty()) Text("没有找到可用版本，请检查播放音源设置", Modifier.padding(20.dp))
                }
            }
            items(versions, key = { it.id }) { version ->
                val tag = requireNotNull(version.chart)
                ListItem(headlineContent = { Text(version.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text("${tag.source.label} · ${version.artistName} · " +
                        if (version.external) "仅在线播放" else "可喜欢、加入歌单") },
                    leadingContent = { ChartArt(tag.artwork ?: entry.artwork, version.title) },
                    trailingContent = { if (version.id == active?.id) Icon(Icons.Rounded.Check, "当前音源") },
                    modifier = Modifier.clickable { dismiss(); choose(version) })
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(enabled = !loading, onClick = { reload++ }) { Text("重新查找") }
                    TextButton(onClick = { dismiss(); manage() }) { Text("管理音源") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChartActions(
    entry: ChartEntry, song: Song?, dismiss: () -> Unit, choose: () -> Unit,
    canQueue: Boolean,
    next: (Song) -> Unit, append: (Song) -> Unit, like: (Song) -> Unit, playlist: (Song) -> Unit,
    download: (Song) -> Unit, share: (Song) -> Unit, tag: (Song) -> Unit, details: (Song) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            ListItem(headlineContent = { Text(entry.title) }, supportingContent = { Text(song?.chart?.source?.label ?: "待选音源") },
                leadingContent = { ChartArt(entry.artwork, entry.title) })
            HorizontalDivider()
            if (song != null) {
                if (!song.external) {
                    ChartAction("添加到歌单", dismiss) { playlist(song) }
                    ChartAction(if (song.starredAt == null) "喜欢" else "取消喜欢", dismiss) { like(song) }
                }
                if (canQueue) {
                    ChartAction("下一首播放", dismiss) { next(song) }
                    ChartAction("加入播放队列", dismiss) { append(song) }
                }
            }
            ChartAction(if (song == null) "选择音源" else "切换音源", dismiss, choose)
            if (song != null && !song.external) {
                ChartAction("下载", dismiss) { download(song) }
                ChartAction("分享歌曲", dismiss) { share(song) }
                ChartAction("音乐标签", dismiss) { tag(song) }
            }
            ChartAction("歌曲详情", dismiss) {
                details(song ?: Song(entry.identity, entry.title, artistName = entry.artist, albumName = entry.board.label,
                    durationSeconds = entry.duration))
            }
            song?.let { ChartAttribution(it) }
            if (song?.external != false) Text("喜欢和添加到歌单仅适用于私人曲库版本", Modifier.padding(18.dp),
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun ChartAction(label: String, dismiss: () -> Unit, click: () -> Unit) {
    ListItem(headlineContent = { Text(label) }, modifier = Modifier.clickable { dismiss(); click() })
}

@Composable
internal fun ChartAttribution(song: Song) {
    val version = song.chart ?: return
    val link = when (version.source) {
        MusicSource.JAMENDO -> "https://www.jamendo.com/track/${version.sourceId}"
        MusicSource.BILI -> "https://www.bilibili.com/video/${version.sourceId.substringBefore(':')}"
        else -> return
    }
    val handler = LocalUriHandler.current
    TextButton(onClick = { runCatching { handler.openUri(link) } }) { Text("在 ${version.source.label} 查看原作") }
}

@Composable
private fun ChartHelp(dismiss: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Text("榜单歌曲可用操作") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("点具体榜单会从第一首可播放歌曲开始。在榜单详情点歌，会按当前排名重新建立队列。")
            Text("播放中可用上一曲、下一曲，也可以打开播放队列直接点歌。队列内切歌会保留当前顺序和播放模式。")
            Text("切换到私人曲库版本后，可喜欢、添加到歌单和查看歌词。下载、分享及音乐标签沿用服务器权限。")
            Text("待选歌曲保留排名，连续播放时跳过。点击歌曲可手动确认版本。")
        }
    }, confirmButton = { TextButton(onClick = dismiss) { Text("知道了") } })
}
