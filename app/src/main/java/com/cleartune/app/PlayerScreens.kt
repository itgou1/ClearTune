package com.cleartune.app

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleartune.core.model.DownloadState
import com.cleartune.core.model.Song
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.cleartune.app.library.MusicViewModel
import com.cleartune.app.library.LyricsUiState
import com.cleartune.app.player.PlayerViewModel
import com.cleartune.core.model.PlaybackMode
import com.cleartune.core.model.musicQueue
import com.cleartune.core.player.PlaybackStatus
import com.cleartune.core.player.PlayerUiState
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private data class PlayerHeroState(
    val songId: String,
    val title: String,
    val coverArtId: String?,
    val lyricsVisible: Boolean,
)

private data class PlayerMetadataState(
    val songId: String,
    val title: String,
    val artist: String?,
)

@Composable
internal fun MiniPlayer(
    state: PlayerUiState,
    musicViewModel: MusicViewModel,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
) {
    val song = state.currentSong ?: return
    Surface(tonalElevation = 0.dp, shadowElevation = 0.dp) {
        val durationMs = if (song.isRadio) 0 else state.durationMs.takeIf { it > 0 } ?: song.durationSeconds * 1_000
        val progress = if (durationMs > 0) {
            state.positionMs.toFloat() / durationMs
        } else {
            0f
        }
        val isBuffering = state.status in setOf(PlaybackStatus.BUFFERING, PlaybackStatus.READY)
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            if (isBuffering) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                )
            } else if (!song.isRadio) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (song.isRadio) Image(painterResource(R.drawable.radio_cover_portrait), null,
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                else CoverArt(
                    song.displayCoverArtId(),
                    song.title,
                    musicViewModel,
                    Modifier.size(42.dp),
                    fallbackSeed = song.id,
                )
                Spacer(Modifier.size(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    PlaybackTitle(
                        text = stringResource(R.string.now_playing_compact, song.title),
                        songId = song.id,
                        playing = state.status == PlaybackStatus.PLAYING,
                        fontWeight = FontWeight.Medium,
                    )
                    (if (song.isRadio) stringResource(when (state.status) {
                        PlaybackStatus.PLAYING -> R.string.radio_live
                        PlaybackStatus.BUFFERING, PlaybackStatus.READY -> R.string.radio_connecting
                        PlaybackStatus.ERROR -> R.string.radio_play_error
                        else -> R.string.radio_paused
                    }) else song.displayArtistName())?.let {
                        Text(
                            it,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ClearTuneTonalIconButton(onClick = onToggle) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            if (state.status == PlaybackStatus.PLAYING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (state.status == PlaybackStatus.PLAYING) R.string.pause_action else R.string.play_action,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NowPlayingScreen(
    state: PlayerUiState,
    playerViewModel: PlayerViewModel,
    musicViewModel: MusicViewModel,
    lyricsState: LyricsUiState,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onQueue: () -> Unit,
    onEqualizer: () -> Unit,
    onFavorite: (com.cleartune.core.model.Song, Boolean) -> Unit,
    onDownload: (com.cleartune.core.model.Song) -> Unit,
    onShare: (com.cleartune.core.model.Song) -> Unit = {},
    onAlbum: (String) -> Unit = {},
    onArtist: (String) -> Unit = {},
    downloadState: DownloadState? = null,
    keepScreenOnForLyrics: Boolean = true,
    onChart: (com.cleartune.core.model.MusicChart) -> Unit = {},
    onManageCharts: () -> Unit = {},
) {
    val musicTagActions = com.cleartune.app.metadata.LocalMusicTagActions.current
    val song = state.currentSong
    val displayCoverArtId = song?.displayCoverArtId()
    var pickSource by remember(song?.id) { mutableStateOf(false) }
    var showLyrics by remember(song?.external) { mutableStateOf(false) }
    LyricsKeepScreenOn(keepScreenOnForLyrics && showLyrics && song != null && state.status == PlaybackStatus.PLAYING)
    LaunchedEffect(showLyrics, song?.id) {
        if (showLyrics) song?.let(musicViewModel::loadLyrics)
    }
    var showDetails by remember(song?.id) { mutableStateOf(false) }
    var showMoreActions by remember(song?.id) { mutableStateOf(false) }
    var playlistSong by remember { mutableStateOf<Song?>(null) }
    val library by musicViewModel.libraryState.collectAsStateWithLifecycle()
    val playlistSubmission by musicViewModel.playlistSongAddState.collectAsStateWithLifecycle()
    LaunchedEffect(playlistSong, playlistSubmission.completed) {
        if (playlistSong != null && playlistSubmission.completed) {
            playlistSong = null
            musicViewModel.resetPlaylistSongAddState()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(clearTuneGradient()),
    ) {
        AnimatedContent(
            targetState = song?.id?.takeIf { displayCoverArtId == null },
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                fadeIn(tween(durationMillis = 900)) togetherWith
                    fadeOut(tween(durationMillis = 700))
            },
            label = "playerBackdrop",
        ) { ambientSeed ->
            if (ambientSeed != null) {
                AmbientPlayerBackdrop(
                    seed = ambientSeed,
                    isPlaying = state.status == PlaybackStatus.PLAYING,
                )
            }
        }
        if (song == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { Text(stringResource(R.string.empty_queue)) }
        } else {
            var seekPosition by remember(song.id) { mutableFloatStateOf(state.positionMs.toFloat()) }
            var isSeeking by remember(song.id) { mutableStateOf(false) }
            val seekInteractionSource = remember(song.id) { MutableInteractionSource() }
            val durationMs = state.durationMs.takeIf { it > 0 } ?: song.durationSeconds * 1_000
            LaunchedEffect(song.id, state.positionMs) {
                if (!isSeeking) seekPosition = state.positionMs.toFloat()
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                    Text(
                        stringResource(if (showLyrics) R.string.lyrics else R.string.now_playing),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(onClick = onQueue) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = stringResource(R.string.play_queue))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clickable(enabled = !song.external) { showLyrics = !showLyrics },
                    contentAlignment = Alignment.Center,
                ) {
                    val heroState = PlayerHeroState(
                        songId = song.id,
                        title = song.title,
                        coverArtId = displayCoverArtId,
                        lyricsVisible = showLyrics,
                    )
                    AnimatedContent(
                        targetState = heroState,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val lyricsChanged = initialState.lyricsVisible != targetState.lyricsVisible
                            if (lyricsChanged) {
                                (fadeIn(ClearTuneMotion.standard()) + scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = ClearTuneMotion.standard(),
                                )) togetherWith fadeOut(ClearTuneMotion.quick())
                            } else {
                                (fadeIn(tween(durationMillis = 720)) + scaleIn(
                                    initialScale = 0.96f,
                                    animationSpec = tween(durationMillis = 720),
                                )) togetherWith (fadeOut(tween(durationMillis = 480)) + scaleOut(
                                    targetScale = 1.025f,
                                    animationSpec = tween(durationMillis = 480),
                                ))
                            }
                        },
                        contentAlignment = Alignment.Center,
                        label = "artworkLyrics",
                    ) { hero ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (hero.lyricsVisible) {
                                LyricsArtwork(
                                    lyricsState = lyricsState,
                                    positionMs = state.positionMs,
                                    onRefresh = { song?.let(musicViewModel::refreshLyrics) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (hero.coverArtId == null) {
                                AmbientFallbackArtwork(
                                    isPlaying = state.status == PlaybackStatus.PLAYING,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                CoverArt(
                                    hero.coverArtId,
                                    hero.title,
                                    musicViewModel,
                                    Modifier
                                        .fillMaxWidth(0.84f)
                                        .aspectRatio(1f),
                                    fallbackSeed = hero.songId,
                                    requestSize = 768,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AnimatedContent(
                        targetState = PlayerMetadataState(song.id, song.title, listOfNotNull(song.displayArtistName(), song.chart?.source?.label).joinToString(" · ").ifBlank { null }),
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            fadeIn(tween(durationMillis = 360, delayMillis = 110)) togetherWith
                                fadeOut(tween(durationMillis = 180))
                        },
                        label = "playerMetadata",
                    ) { metadata ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            PlaybackTitle(
                                text = metadata.title,
                                songId = metadata.songId,
                                playing = state.status == PlaybackStatus.PLAYING && metadata.songId == song.id,
                                modifier = Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClickLabel = "查看歌曲信息",
                                    onLongClick = { showDetails = true },
                                ),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            metadata.artist?.let {
                                Text(
                                    it,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    IconButton(enabled = !song.external, onClick = { onFavorite(song, !isFavorite) }) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(if (isFavorite) R.string.unlike_song else R.string.like_song),
                            tint = if (song.external) MaterialTheme.colorScheme.onSurface.copy(alpha = .32f) else if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Slider(
                    value = seekPosition.coerceIn(0f, durationMs.coerceAtLeast(1).toFloat()),
                    onValueChange = {
                        isSeeking = true
                        seekPosition = it
                    },
                    onValueChangeFinished = {
                        playerViewModel.seekTo(seekPosition.toLong())
                        isSeeking = false
                    },
                    valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp),
                    interactionSource = seekInteractionSource,
                    thumb = {
                        Surface(
                            modifier = Modifier.size(14.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 1.dp,
                        ) {}
                    },
                    track = {
                        val progress = (seekPosition / durationMs.coerceAtLeast(1))
                            .coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(seekPosition.toLong()), style = MaterialTheme.typography.labelMedium)
                    Text(formatTime(durationMs), style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(8.dp))
                PlayerTransportControls(
                    playing = state.status == PlaybackStatus.PLAYING,
                    buffering = state.status in setOf(PlaybackStatus.BUFFERING, PlaybackStatus.READY),
                    previousLabel = stringResource(R.string.previous_song),
                    toggleLabel = stringResource(if (state.status in setOf(PlaybackStatus.PLAYING, PlaybackStatus.BUFFERING, PlaybackStatus.READY)) R.string.pause_action else R.string.play_action),
                    nextLabel = stringResource(R.string.next_song),
                    onPrevious = playerViewModel::previous,
                    onToggle = playerViewModel::togglePlayPause,
                    onNext = playerViewModel::next,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerSecondaryButton(
                        selected = showLyrics,
                        enabled = !song.external,
                        onClick = { showLyrics = !showLyrics },
                    ) {
                        Icon(Icons.Rounded.Lyrics, contentDescription = stringResource(R.string.lyrics))
                    }
                    PlayerSecondaryButton(onClick = onEqualizer) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = stringResource(R.string.equalizer))
                    }
                    PlayerSecondaryButton(onClick = { showMoreActions = true }) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = stringResource(R.string.more_actions))
                    }
                }
            }
        }
    }
    if (showDetails && song != null) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text(stringResource(R.string.song_details)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(song.title, style = MaterialTheme.typography.titleMedium)
                    song.displayArtistName()?.let { Text(stringResource(R.string.song_detail_artist, it)) }
                    song.displayAlbumName()?.let { Text(stringResource(R.string.song_detail_album, it)) }
                    Text(stringResource(R.string.song_detail_duration, formatTime(song.durationSeconds * 1_000)))
                    Text(
                        stringResource(
                            R.string.song_detail_format,
                            listOfNotNull(
                                song.suffix?.uppercase(),
                                song.bitRate?.let { "$it kbps" },
                            ).joinToString(" · ").ifBlank { stringResource(R.string.unknown_format) },
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDetails = false }) {
                    Text(stringResource(R.string.close_action))
                }
            },
        )
    }
    val entry = song?.chart?.entry
    if (pickSource && entry != null) {
        ChartPicker(entry, song, playerViewModel.charts, library.songs, onManageCharts, { pickSource = false }) {
            playerViewModel.switchVersion(state.currentIndex, song, it)
        }
    }
    if (showMoreActions && song != null) {
        ModalBottomSheet(
            onDismissRequest = { showMoreActions = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
          Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(
                text = stringResource(R.string.more_actions),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            if (entry != null) {
                ChartAction("切换音源", { showMoreActions = false }) { pickSource = true }
                ChartAction("查看榜单 · ${entry.board.label}", { showMoreActions = false }) { onChart(entry.board) }
                ChartAttribution(song)
            }
            if (!song.external) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.add_to_playlist)) },
                    leadingContent = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showMoreActions = false
                        musicViewModel.resetPlaylistSongAddState()
                        musicViewModel.refreshPlaylists()
                        playlistSong = song
                    },
                )
                ListItem(
                    headlineContent = { Text("查看专辑", color = MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (song.albumId.isNullOrBlank()) 0.38f else 1f,
                    )) },
                    supportingContent = { Text(if (song.albumId.isNullOrBlank()) "暂无可访问的专辑信息"
                        else song.displayAlbumName() ?: "查看所属专辑") },
                    leadingContent = { Icon(Icons.Rounded.Album, contentDescription = null) },
                    modifier = Modifier.clickable(enabled = !song.albumId.isNullOrBlank()) {
                        song.albumId?.let { showMoreActions = false; onAlbum(it) }
                    },
                )
                ListItem(
                    headlineContent = { Text("查看歌手", color = MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (song.artistId.isNullOrBlank()) 0.38f else 1f,
                    )) },
                    supportingContent = { Text(if (song.artistId.isNullOrBlank()) "暂无可访问的歌手信息"
                        else song.displayArtistName() ?: "查看所属歌手") },
                    leadingContent = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    modifier = Modifier.clickable(enabled = !song.artistId.isNullOrBlank()) {
                        song.artistId?.let { showMoreActions = false; onArtist(it) }
                    },
                )
                ListItem(
                    headlineContent = { Text(when (downloadState) {
                        DownloadState.COMPLETED -> "已下载"
                        DownloadState.DOWNLOADING -> "下载中"
                        DownloadState.QUEUED -> "等待下载"
                        DownloadState.PAUSED -> "继续下载"
                        DownloadState.FAILED -> "重试下载"
                        null -> "下载歌曲"
                    }) },
                    leadingContent = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    modifier = Modifier.clickable(enabled = downloadState !in setOf(
                        DownloadState.COMPLETED, DownloadState.DOWNLOADING, DownloadState.QUEUED,
                    )) {
                        onDownload(song)
                        showMoreActions = false
                    },
                )
                ListItem(
                    headlineContent = { Text("分享歌曲") },
                    leadingContent = { Icon(Icons.Rounded.Share, contentDescription = null) },
                    modifier = Modifier.clickable { showMoreActions = false; onShare(song) },
                )
                ListItem(
                    headlineContent = { Text("音乐标签") },
                    leadingContent = { Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null) },
                    modifier = Modifier.clickable { showMoreActions = false; musicTagActions.open(song) },
                )
            } else {
                Text("喜欢和添加到歌单仅适用于私人曲库版本", Modifier.padding(18.dp))
            }
            ListItem(
                headlineContent = { Text(stringResource(R.string.song_details)) },
                leadingContent = { Icon(Icons.Rounded.Info, contentDescription = null) },
                modifier = Modifier.clickable {
                    showMoreActions = false
                    showDetails = true
                },
            )
            Spacer(Modifier.height(24.dp))
          }
        }
    }
    playlistSong?.let { target ->
        BatchPlaylistSheet(
            playlists = library.playlists,
            count = 1,
            busy = playlistSubmission.isAdding,
            error = playlistSubmission.errorMessage,
            onSelect = { musicViewModel.addPlaylistSongs(it, listOf(target.id)) },
            onCreate = { musicViewModel.createPlaylistWithSongs(it, listOf(target.id)) },
            onDismiss = { playlistSong = null; musicViewModel.resetPlaylistSongAddState() },
            cover = { playlist -> CoverArt(playlist.coverArtId, playlist.name, musicViewModel, Modifier.size(40.dp)) },
        )
    }
}

@Composable
private fun PlayerSecondaryButton(
    enabled: Boolean = true,
    selected: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(52.dp),
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.20f)
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        ),
        content = content,
    )
}

@Composable
private fun AmbientPlayerBackdrop(
    seed: String,
    isPlaying: Boolean,
) {
    val transition = rememberInfiniteTransition(label = "ambientBackdrop")
    val motionStrength by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.28f,
        animationSpec = tween(durationMillis = 1_200),
        label = "ambientBackdropActivity",
    )
    val breathingScale by transition.animateFloat(
        initialValue = 1.04f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientBackdropScale",
    )
    val driftX by transition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientBackdropDriftX",
    )
    val driftY by transition.animateFloat(
        initialValue = 12f,
        targetValue = -12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 23_000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientBackdropDriftY",
    )
    val glowProgress by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientGlowDrift",
    )
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val secondaryGlow = MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
    Image(
        painter = painterResource(clearTuneFallbackCover(seed)),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val scale = 1.04f + (breathingScale - 1.04f) * motionStrength
                scaleX = scale
                scaleY = scale
                translationX = driftX * motionStrength
                translationY = driftY * motionStrength
                rotationZ = glowProgress * 0.8f * motionStrength
                alpha = 0.68f
            }
            .blur(10.dp),
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val firstCenter = Offset(
            x = size.width * (0.34f + glowProgress * 0.08f * motionStrength),
            y = size.height * (0.38f - glowProgress * 0.05f * motionStrength),
        )
        val secondCenter = Offset(
            x = size.width * (0.72f - glowProgress * 0.07f * motionStrength),
            y = size.height * (0.66f + glowProgress * 0.04f * motionStrength),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow, Color.Transparent),
                center = firstCenter,
                radius = size.minDimension * 0.48f,
            ),
            radius = size.minDimension * 0.48f,
            center = firstCenter,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryGlow, Color.Transparent),
                center = secondCenter,
                radius = size.minDimension * 0.40f,
            ),
            radius = size.minDimension * 0.40f,
            center = secondCenter,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f),
                        MaterialTheme.colorScheme.background.copy(alpha = 0.20f),
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.62f),
                    ),
                ),
            ),
    )
}

@Composable
private fun AmbientFallbackArtwork(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "ambientArtwork")
    val playbackActivity by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 720),
        label = "ambientArtworkActivity",
    )
    val breathingScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientArtworkScale",
    )
    val haloScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientHaloScale",
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(142.dp)
                .graphicsLayer {
                    val activeScale = 1f + (haloScale - 1f) * playbackActivity
                    scaleX = activeScale
                    scaleY = activeScale
                    alpha = 0.08f + 0.10f * playbackActivity
                }
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(MaterialTheme.colorScheme.surface),
        )
        Box(
            modifier = Modifier
                .size(112.dp)
                .graphicsLayer {
                    val scale = 1f + (breathingScale - 1f) * playbackActivity
                    scaleX = scale
                    scaleY = scale
                }
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.22f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            AmbientWaveform(
                isPlaying = isPlaying,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                modifier = Modifier.size(48.dp),
            )
        }
    }
}

@Composable
private fun AmbientWaveform(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "ambientWaveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_900, easing = LinearEasing),
        ),
        label = "ambientWaveformPhase",
    )
    val activity by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "ambientWaveformActivity",
    )
    Canvas(modifier = modifier) {
        val idleHeights = floatArrayOf(0.34f, 0.62f, 0.92f, 0.62f, 0.34f)
        val barWidth = size.width * 0.09f
        val gap = size.width * 0.09f
        val contentWidth = barWidth * idleHeights.size + gap * (idleHeights.size - 1)
        val startX = (size.width - contentWidth) / 2f
        idleHeights.forEachIndexed { index, idleHeight ->
            val wave = sin(phase + index * 0.92f) * 0.18f * activity
            val height = size.height * (idleHeight + wave).coerceIn(0.22f, 1f)
            val left = startX + index * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, (size.height - height) / 2f),
                size = androidx.compose.ui.geometry.Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
private fun LyricsArtwork(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lines = lyricsState.lyrics?.lines.orEmpty()
    val activeIndex = lines.indexOfLast { line ->
        line.startMs?.let { it <= positionMs } == true
    }
    val listState = rememberLazyListState()
    LaunchedEffect(lyricsState.lyrics, activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem(activeIndex, scrollOffset = -160)
        }
    }
    Column(modifier = modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                lyricsState.loading -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.loading_lyrics))
                }
                lines.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(lyricsState.message ?: stringResource(R.string.no_lyrics))
                }
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(lines) { index, line ->
                        Text(
                            text = line.text,
                            modifier = Modifier.fillMaxWidth(),
                            style = if (index == activeIndex) {
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            textAlign = TextAlign.Center,
                            color = if (index == activeIndex) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
        LyricsRefreshMenu(lyricsState, onRefresh)
    }
}

@Composable
internal fun LyricsRefreshMenu(state: LyricsUiState, onRefresh: () -> Unit) {
    var expanded by remember(state.lyrics?.songId) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val feedback = state.refreshMessage
        if (feedback != null) {
            Text(
                feedback,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { expanded = true }, enabled = !state.refreshing) {
                Icon(
                    Icons.Rounded.MoreHoriz,
                    contentDescription = "歌词选项",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("刷新歌词") },
                    onClick = { expanded = false; onRefresh() },
                    enabled = !state.refreshing,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricsScreen(
    state: LyricsUiState,
    playerState: PlayerUiState,
    onSeek: (Long) -> Unit,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    keepScreenOnForLyrics: Boolean = true,
) {
    LyricsKeepScreenOn(keepScreenOnForLyrics && playerState.currentSong != null && playerState.status == PlaybackStatus.PLAYING)
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val song = playerState.currentSong
                    if (song != null) {
                        PlaybackTitle(
                            text = song.title,
                            songId = song.id,
                            playing = playerState.status == PlaybackStatus.PLAYING,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else Text(stringResource(R.string.lyrics))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        bottomBar = {
            Box(Modifier.navigationBarsPadding()) { LyricsRefreshMenu(state, onRefresh) }
        },
    ) { padding ->
        when {
            state.loading -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.loading_lyrics))
            }
            state.lyrics?.lines.isNullOrEmpty() -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { Text(state.message ?: stringResource(R.string.no_lyrics)) }
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val lines = state.lyrics.lines
                itemsIndexed(lines) { _, line ->
                    val active = line.startMs?.let { start ->
                        val next = lines.firstOrNull { (it.startMs ?: Long.MAX_VALUE) > start }?.startMs
                        playerState.positionMs >= start && (next == null || playerState.positionMs < next)
                    } == true
                    Text(
                        text = line.text,
                        style = if (active) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = line.startMs != null) { line.startMs?.let(onSeek) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueSongActions(
    song: Song,
    isCurrent: Boolean,
    onSource: () -> Unit,
    onChart: (com.cleartune.core.model.MusicChart) -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleLike: () -> Unit,
    onDetails: () -> Unit,
    onRemove: () -> Unit,
) {
    var expanded by remember(song.id) { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_actions),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (!isCurrent) DropdownMenuItem(
                text = { Text(stringResource(R.string.play_next)) },
                leadingIcon = { Icon(Icons.Rounded.SkipNext, contentDescription = null) },
                onClick = { expanded = false; onPlayNext() },
            )
            song.chart?.let { tag ->
                DropdownMenuItem(text = { Text("切换音源") }, onClick = { expanded = false; onSource() })
                DropdownMenuItem(text = { Text("查看榜单") }, onClick = { expanded = false; onChart(tag.entry.board) })
            }
            if (!song.external) DropdownMenuItem(
                text = { Text(stringResource(R.string.add_to_playlist)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                onClick = { expanded = false; onAddToPlaylist() },
            )
            if (!song.external) DropdownMenuItem(
                text = { Text(stringResource(if (song.starredAt != null) R.string.unlike_song else R.string.like_song)) },
                leadingIcon = { Icon(if (song.starredAt != null) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null) },
                onClick = { expanded = false; onToggleLike() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.song_details)) },
                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                onClick = { expanded = false; onDetails() },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("从播放队列移除") },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                onClick = { expanded = false; onRemove() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QueueScreen(
    state: PlayerUiState,
    playerViewModel: PlayerViewModel,
    musicViewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlayback: () -> Unit,
    onBrowseLibrary: () -> Unit,
    onChart: (com.cleartune.core.model.MusicChart) -> Unit = {},
    onManageCharts: () -> Unit = {},
) {
    val activeQueue = state.currentSong?.musicQueue
    val library by musicViewModel.libraryState.collectAsStateWithLifecycle()
    val playlistSubmission by musicViewModel.playlistSongAddState.collectAsStateWithLifecycle()
    var playlistSong by remember { mutableStateOf<Song?>(null) }
    var detailsSong by remember { mutableStateOf<Song?>(null) }
    var versionTarget by remember { mutableStateOf<Pair<Int, Song>?>(null) }
    versionTarget?.let { (index, target) ->
        target.chart?.let { tag ->
            ChartPicker(tag.entry, target, playerViewModel.charts, library.songs, onManageCharts, { versionTarget = null }) {
                playerViewModel.switchVersion(index, target, it)
            }
        }
    }
    LaunchedEffect(playlistSong, playlistSubmission.completed) {
        if (playlistSong != null && playlistSubmission.completed) {
            playlistSong = null
            musicViewModel.resetPlaylistSongAddState()
        }
    }
    playlistSong?.let { target ->
        BatchPlaylistSheet(
            playlists = library.playlists,
            count = 1,
            busy = playlistSubmission.isAdding,
            error = playlistSubmission.errorMessage,
            onSelect = { musicViewModel.addPlaylistSongs(it, listOf(target.id)) },
            onCreate = { musicViewModel.createPlaylistWithSongs(it, listOf(target.id)) },
            onDismiss = { playlistSong = null; musicViewModel.resetPlaylistSongAddState() },
            cover = { playlist -> CoverArt(playlist.coverArtId, playlist.name, musicViewModel, Modifier.size(40.dp)) },
        )
    }
    detailsSong?.let { target ->
        SongDetailsDialog(song = target, onDismiss = { detailsSong = null }) { modifier ->
            CoverArt(target.displayCoverArtId(), target.title, musicViewModel, modifier,
                fallbackSeed = target.albumId ?: target.id)
        }
    }
    val listState = rememberLazyListState()
    var hasPositionedQueue by rememberSaveable(activeQueue) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val rowKeys = remember(state.queue) {
        val occurrences = mutableMapOf<String, Int>()
        state.queue.map { song ->
            val key = song.chart?.let { "${song.id.length}:${song.id}:${it.entry.identity}" } ?: "${song.id.length}:${song.id}"
            val occurrence = occurrences.getOrDefault(key, 0)
            occurrences[key] = occurrence + 1
            "$occurrence:$key"
        }
    }
    val latestKeys by rememberUpdatedState(rowKeys)
    var draggedItemIndex by remember { mutableStateOf<Int?>(null) }
    var draggedItemOffset by remember { mutableFloatStateOf(0f) }
    var showMenu by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    val moveUpLabel = stringResource(R.string.move_up)
    val moveDownLabel = stringResource(R.string.move_down)
    val removeMessage = stringResource(R.string.queue_song_removed)
    val queueClearedMessage = stringResource(R.string.queue_cleared)
    val undoLabel = stringResource(R.string.undo_action)

    val hasQueue = state.queue.isNotEmpty()
    LaunchedEffect(hasQueue, activeQueue) {
        if (hasQueue && !hasPositionedQueue) {
            hasPositionedQueue = true
            if (state.currentIndex in state.queue.indices) {
                listState.scrollToItem(state.currentIndex)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            state.currentSong?.let {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = 8.dp,
                ) {
                    Column(Modifier.navigationBarsPadding()) {
                        MiniPlayer(
                            state = state,
                            musicViewModel = musicViewModel,
                            onOpen = onOpenPlayer,
                            onToggle = onTogglePlayback,
                        )
                    }
                }
            }
        },
        topBar = {
            ClearTuneTopAppBar(
                title = stringResource(R.string.play_queue),
                onBack = onBack,
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_actions))
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.clear_queue)) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
                                enabled = state.queue.isNotEmpty(),
                                onClick = {
                                    showMenu = false
                                    showClearConfirmation = true
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            QueueModeSelector(
                mode = state.mode,
                onMode = playerViewModel::setMode,
            )
            if (!hasQueue) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        modifier = Modifier.size(52.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(stringResource(R.string.empty_queue), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(18.dp))
                    FilledTonalButton(onClick = onBrowseLibrary) {
                        Text(stringResource(R.string.browse_music))
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        state.currentSong?.chart?.entry?.board?.label ?: stringResource(R.string.queue_section),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        stringResource(
                            R.string.queue_summary,
                            state.queue.size,
                            formatQueueDuration(state.queue.sumOf { it.durationSeconds }),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        bottom = 24.dp,
                    ),
                ) {
                    itemsIndexed(state.queue, key = { index, _ -> rowKeys[index] }) { index, song ->
                        val isCurrent = index == state.currentIndex
                        val isDragging = draggedItemIndex == index
                        val dismissState = rememberSwipeToDismissBoxState()
                        val draggedScale by animateFloatAsState(
                            targetValue = if (isDragging) 1.015f else 1f,
                            animationSpec = ClearTuneMotion.quick(),
                            label = "queueItemScale",
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            modifier = Modifier
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) draggedItemOffset else 0f
                                    scaleX = draggedScale
                                    scaleY = draggedScale
                                }
                                .then(
                                    if (isDragging) {
                                        Modifier.shadow(8.dp, RoundedCornerShape(16.dp))
                                    } else {
                                        Modifier
                                    },
                                ),
                            enableDismissFromStartToEnd = false,
                            enableDismissFromEndToStart = false,
                            backgroundContent = {},
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .semantics {
                                        customActions = buildList {
                                            if (index > 0) {
                                                add(CustomAccessibilityAction(moveUpLabel) {
                                                    playerViewModel.move(index, index - 1)
                                                    true
                                                })
                                            }
                                            if (index < state.queue.lastIndex) {
                                                add(CustomAccessibilityAction(moveDownLabel) {
                                                    playerViewModel.move(index, index + 1)
                                                    true
                                                })
                                            }
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isDragging -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    isCurrent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.54f)
                                    else -> MaterialTheme.colorScheme.surface
                                },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { playerViewModel.playAt(index) }
                                        .padding(start = 8.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    QueueArtwork(
                                        song = song,
                                        isCurrent = isCurrent,
                                        positionMs = state.positionMs,
                                        durationMs = state.durationMs,
                                        musicViewModel = musicViewModel,
                                    )
                                    Spacer(Modifier.size(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                song.title,
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isCurrent) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            if (isCurrent) {
                                                Spacer(Modifier.size(6.dp))
                                                Text(
                                                    stringResource(R.string.now_playing),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            queueSongSubtitle(song),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    val actionSong = if (song.external) song else library.songs.firstOrNull { it.id == song.id }?.copy(chart = song.chart) ?: song
                                    QueueSongActions(
                                        song = actionSong,
                                        onSource = { versionTarget = index to song },
                                        onChart = onChart,
                                        isCurrent = isCurrent,
                                        onPlayNext = { playerViewModel.playNext(actionSong) },
                                        onAddToPlaylist = {
                                            musicViewModel.resetPlaylistSongAddState()
                                            musicViewModel.refreshPlaylists()
                                            playlistSong = actionSong
                                        },
                                        onToggleLike = { musicViewModel.setSongFavorite(actionSong, actionSong.starredAt == null) },
                                        onDetails = { detailsSong = actionSong },
                                        onRemove = {
                                            val currentIndex = latestKeys.indexOf(rowKeys[index])
                                            if (currentIndex >= 0) {
                                                val undoToken = playerViewModel.removeUndoable(currentIndex)
                                                if (undoToken != null) {
                                                    scope.launch {
                                                        val result = snackbarHostState.showSnackbar(
                                                            message = removeMessage,
                                                            actionLabel = undoLabel,
                                                        )
                                                        if (result == SnackbarResult.ActionPerformed) {
                                                            playerViewModel.undoQueueMutation(undoToken)
                                                        } else {
                                                            playerViewModel.discardQueueUndo(undoToken)
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    )
                                    IconButton(
                                        onClick = {},
                                        modifier = Modifier
                                            .size(40.dp)
                                            .pointerInput(rowKeys[index]) {
                                                val rowKey = rowKeys[index]
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        val currentIndex = latestKeys.indexOf(rowKey)
                                                        if (currentIndex >= 0) {
                                                            draggedItemIndex = currentIndex
                                                            draggedItemOffset = 0f
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        draggedItemIndex = null
                                                        draggedItemOffset = 0f
                                                    },
                                                    onDragEnd = {
                                                        draggedItemIndex = null
                                                        draggedItemOffset = 0f
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val currentIndex = draggedItemIndex
                                                            ?: return@detectDragGesturesAfterLongPress
                                                        draggedItemOffset += dragAmount.y
                                                        val layoutInfo = listState.layoutInfo
                                                        val draggedInfo = layoutInfo.visibleItemsInfo
                                                            .firstOrNull { it.index == currentIndex }
                                                            ?: return@detectDragGesturesAfterLongPress
                                                        val draggedTop = draggedInfo.offset + draggedItemOffset
                                                        val draggedBottom = draggedTop + draggedInfo.size
                                                        val draggedCenter = (draggedTop + draggedBottom) / 2f
                                                        val targetInfo = layoutInfo.visibleItemsInfo.firstOrNull { itemInfo ->
                                                            itemInfo.index != currentIndex &&
                                                                draggedCenter >= itemInfo.offset &&
                                                                draggedCenter <= itemInfo.offset + itemInfo.size
                                                        }
                                                        if (targetInfo != null) {
                                                            draggedItemOffset += draggedInfo.offset - targetInfo.offset
                                                            playerViewModel.move(currentIndex, targetInfo.index)
                                                            draggedItemIndex = targetInfo.index
                                                        }
                                                        val scrollAmount = when {
                                                            draggedTop < layoutInfo.viewportStartOffset -> -18f
                                                            draggedBottom > layoutInfo.viewportEndOffset -> 18f
                                                            else -> 0f
                                                        }
                                                        if (scrollAmount != 0f) {
                                                            scope.launch { listState.scrollBy(scrollAmount) }
                                                        }
                                                    },
                                                )
                                            },
                                    ) {
                                        Icon(
                                            Icons.Rounded.DragHandle,
                                            contentDescription = stringResource(R.string.drag_to_reorder),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text(stringResource(R.string.clear_queue_question)) },
            text = { Text(stringResource(R.string.clear_queue_explanation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmation = false
                        val undoToken = playerViewModel.clearQueueUndoable()
                        if (undoToken != null) {
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = queueClearedMessage,
                                    actionLabel = undoLabel,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    playerViewModel.undoQueueMutation(undoToken)
                                } else {
                                    playerViewModel.discardQueueUndo(undoToken)
                                }
                            }
                        }
                    },
                ) {
                    Text(
                        stringResource(R.string.clear_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun QueueModeSelector(
    mode: PlaybackMode,
    onMode: (PlaybackMode) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.playback_method),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PlaybackMode.entries.forEach { candidate ->
                    val selected = candidate == mode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                            )
                            .selectable(
                                selected = selected,
                                onClick = { onMode(candidate) },
                                role = Role.RadioButton,
                            )
                            .padding(horizontal = 2.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            candidate.icon(),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            candidate.queueLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueArtwork(
    song: com.cleartune.core.model.Song,
    isCurrent: Boolean,
    positionMs: Long,
    durationMs: Long,
    musicViewModel: MusicViewModel,
) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(12.dp)),
    ) {
        CoverArt(
            id = song.coverArtId,
            description = song.title,
            viewModel = musicViewModel,
            modifier = Modifier.fillMaxSize(),
            fallbackSeed = song.id,
            requestSize = 144,
        )
        if (isCurrent) {
            val fallbackDuration = song.durationSeconds * 1_000
            val duration = durationMs.takeIf { it > 0 } ?: fallbackDuration
            val progress = if (duration > 0) {
                (positionMs.toFloat() / duration).coerceIn(0f, 1f)
            } else {
                0f
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.34f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.onPrimary),
                )
            }
        }
    }
}

@Composable
private fun PlaybackMode.queueLabel(): String = stringResource(when (this) {
    PlaybackMode.SEQUENTIAL -> R.string.queue_mode_sequential
    PlaybackMode.REPEAT_ALL -> R.string.queue_mode_repeat_all
    PlaybackMode.REPEAT_ONE -> R.string.queue_mode_repeat_one
    PlaybackMode.SHUFFLE -> R.string.queue_mode_shuffle
})

private fun queueSongSubtitle(song: com.cleartune.core.model.Song): String {
    val artist = song.displayArtistName()
    val duration = song.durationSeconds.takeIf { it > 0 }?.let { formatTime(it * 1_000) }
    return listOfNotNull(artist, song.chart?.source?.label, duration).joinToString(" · ")
}

@Composable
private fun formatQueueDuration(durationSeconds: Long): String {
    val minutes = durationSeconds.coerceAtLeast(0) / 60
    val hours = minutes / 60
    return if (hours > 0) {
        stringResource(R.string.queue_duration_hours_minutes, hours, minutes % 60)
    } else {
        stringResource(R.string.queue_duration_minutes, minutes)
    }
}

@Composable
private fun ClearTuneTonalIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        ),
        content = content,
    )
}

@Composable
private fun PlaybackMode.label(): String = stringResource(when (this) {
    PlaybackMode.SEQUENTIAL -> R.string.mode_sequential
    PlaybackMode.REPEAT_ALL -> R.string.mode_repeat_all
    PlaybackMode.REPEAT_ONE -> R.string.mode_repeat_one
    PlaybackMode.SHUFFLE -> R.string.mode_shuffle
})

private fun PlaybackMode.icon(): ImageVector = when (this) {
    PlaybackMode.SEQUENTIAL -> Icons.AutoMirrored.Rounded.PlaylistPlay
    PlaybackMode.REPEAT_ALL -> Icons.Rounded.Repeat
    PlaybackMode.REPEAT_ONE -> Icons.Rounded.RepeatOne
    PlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
}

private fun formatTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0) / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
