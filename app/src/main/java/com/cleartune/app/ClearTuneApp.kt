package com.cleartune.app
import com.cleartune.app.library.PlaylistSort

import android.icu.text.AlphabeticIndex
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.cleartune.app.library.DetailUiState
import com.cleartune.app.library.DetailKind
import com.cleartune.app.library.DetailTarget
import com.cleartune.app.library.LibraryUiState
import com.cleartune.app.library.LibrarySyncStage
import com.cleartune.app.library.FolderUiState
import com.cleartune.app.library.MusicViewModel
import com.cleartune.app.library.SearchUiState
import com.cleartune.app.library.SearchCategory
import com.cleartune.app.library.genreLabelsMatch
import com.cleartune.app.library.recommendationSurfaces
import com.cleartune.app.library.recentlyAddedSongIds
import com.cleartune.app.library.resultCount
import com.cleartune.app.player.PlayerViewModel
import com.cleartune.app.download.DownloadViewModel
import com.cleartune.app.settings.SettingsViewModel
import com.cleartune.app.share.ShareKind
import com.cleartune.app.share.ShareTarget
import com.cleartune.app.share.ShareViewModel
import com.cleartune.core.model.Album
import com.cleartune.core.model.Artist
import com.cleartune.core.model.DownloadState
import com.cleartune.core.model.Playlist
import com.cleartune.core.model.ServerProfile
import com.cleartune.core.model.Song
import com.cleartune.core.model.queueForActions
import com.cleartune.core.model.nextSongQueue
import com.cleartune.core.model.MusicQueue
import com.cleartune.core.model.RecommendationShelf
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class MainDestination(
    val route: String,
    val label: Int,
    val icon: ImageVector,
)

private enum class SearchResultFilter {
    ALL,
    SONGS,
    ALBUMS,
    ARTISTS,
    PLAYLISTS,
}

internal fun Song.shareTarget() = ShareTarget(
    kind = ShareKind.SONG,
    id = id,
    title = title,
    subtitle = artistName,
    coverArtId = coverArtId,
    songCount = 1,
)

private val mainDestinations = listOf(
    MainDestination("home", R.string.nav_home, Icons.Rounded.Home),
    MainDestination("search", R.string.nav_search, Icons.Rounded.Search),
    MainDestination("library", R.string.nav_library, Icons.Rounded.LibraryMusic),
    MainDestination("my", R.string.nav_my, Icons.Rounded.Person),
)

private data class LibrarySongIndexAnchor(
    val label: String,
    val songIndex: Int,
)

private data class IndexedLibrarySongs(
    val songs: List<Song>,
    val anchors: List<LibrarySongIndexAnchor>,
)

private enum class LibrarySongSort {
    TITLE,
    PLAY_COUNT,
    RECENTLY_ADDED,
}

internal enum class FavoriteSongSort {
    TITLE,
    RECENTLY_FAVORITED,
    ARTIST,
    PLAY_COUNT,
    RECENTLY_ADDED,
}

internal val LocalNextSongQueue = androidx.compose.runtime.compositionLocalOf<MusicQueue?> { MusicQueue.LIBRARY }

@Composable
fun ClearTuneApp(
    profile: ServerProfile,
    restoredOffline: Boolean,
    viewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    downloadViewModel: DownloadViewModel,
    settingsViewModel: SettingsViewModel,
    shareViewModel: ShareViewModel,
    onLogout: () -> Unit,
) {
    val navController = rememberNavController()
    val manageCharts = { navController.navigate("chart-settings") { launchSingleTop = true } }
    val openChart: (com.cleartune.core.model.MusicChart) -> Unit = { board ->
        navController.navigate("charts/${board.name}") { launchSingleTop = true }
    }
    var homeEntrancePlayed by rememberSaveable { mutableStateOf(false) }
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val folderState by viewModel.folderState.collectAsStateWithLifecycle()
    val recommendations by viewModel.recommendations.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val playerState by playerViewModel.state.collectAsStateWithLifecycle()
    val playerMessage by playerViewModel.message.collectAsStateWithLifecycle()
    val radioState by playerViewModel.radioState.collectAsStateWithLifecycle()
    val downloads by downloadViewModel.downloads.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val updateState by settingsViewModel.updateState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val batchSelection = rememberSaveable(backStack?.id, saver = SongBatchSelection.Saver) { SongBatchSelection() }
    var showBatchPicker by rememberSaveable(backStack?.id) { mutableStateOf(false) }
    var batchSubmitted by rememberSaveable(backStack?.id) { mutableStateOf(false) }
    val batchSubmission by viewModel.playlistSongAddState.collectAsStateWithLifecycle()
    LaunchedEffect(batchSubmitted, batchSubmission) {
        if (batchSubmitted) {
            batchSelection.busy = batchSubmission.isAdding
            if (batchSubmission.completed) {
                showBatchPicker = false
                batchSelection.clear()
                batchSubmitted = false
                viewModel.resetPlaylistSongAddState()
            }
        }
    }
    val openNowPlaying = {
        val route = "now-playing"
        if (!navController.popBackStack(route, inclusive = false)) {
            navController.navigate(route) { launchSingleTop = true }
        }
    }
    val showNavigationBar = !batchSelection.active && currentRoute in mainDestinations.map { it.route }
    val showMiniPlayer = !batchSelection.active && playerState.currentSong != null && currentRoute !in setOf("now-playing", "queue")
    val viewDownloadsLabel = stringResource(R.string.view_downloads)
    val viewUpdateLabel = stringResource(R.string.update_available_action)
    val updateAvailableMessage = updateState.release
        ?.takeIf { it.newer && !updateState.ignored }
        ?.let { stringResource(R.string.update_available, it.version) }
    val offlineSessionMessage = stringResource(R.string.offline_session_restored)
    LaunchedEffect(restoredOffline) {
        if (restoredOffline) snackbarHostState.showSnackbar(offlineSessionMessage)
    }
    LaunchedEffect(playerMessage) {
        playerMessage?.let {
            snackbarHostState.showSnackbar(it)
            playerViewModel.consumeMessage()
        }
    }
    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeActionMessage()
        }
    }
    LaunchedEffect(updateAvailableMessage) {
        updateAvailableMessage?.let { message ->
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = viewUpdateLabel,
            )
            if (result == SnackbarResult.ActionPerformed && currentRoute != "settings") {
                navController.navigate("settings")
            }
        }
    }
    LaunchedEffect(downloadViewModel) {
        downloadViewModel.messages.collect { message ->
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = viewDownloadsLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed && currentRoute != "downloads") {
                navController.navigate("downloads")
            }
        }
    }
    LaunchedEffect(playerState.currentSong?.id) {
        viewModel.updateRecommendationExclusions(setOfNotNull(playerState.currentSong?.id))
        playerState.currentSong?.takeUnless { it.isRadio || it.external }?.let(viewModel::loadLyrics)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (batchSelection.active) {
                SongSelectionBottomBar(batchSelection.ids.size, batchSelection.busy || batchSubmission.isAdding) {
                    batchSubmitted = false
                    viewModel.resetPlaylistSongAddState()
                    showBatchPicker = true
                }
            } else {
            AnimatedVisibility(
                visible = showNavigationBar || showMiniPlayer,
                enter = slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = ClearTuneMotion.standard(),
                ) + fadeIn(ClearTuneMotion.quick()),
                exit = slideOutVertically(
                    targetOffsetY = { it / 3 },
                    animationSpec = ClearTuneMotion.standard(),
                ) + fadeOut(ClearTuneMotion.quick()),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = 8.dp,
                ) {
                    Column(
                        Modifier
                            .navigationBarsPadding()
                            .animateContentSize(animationSpec = ClearTuneMotion.standard()),
                    ) {
                        AnimatedVisibility(
                            visible = showMiniPlayer,
                            enter = slideInVertically(
                                initialOffsetY = { it / 3 },
                                animationSpec = ClearTuneMotion.standard(),
                            ) + fadeIn(ClearTuneMotion.quick()),
                            exit = slideOutVertically(
                                targetOffsetY = { it / 3 },
                                animationSpec = ClearTuneMotion.standard(),
                            ) + fadeOut(ClearTuneMotion.quick()),
                        ) {
                            playerState.currentSong?.let {
                                MiniPlayer(
                                    state = playerState,
                                    musicViewModel = viewModel,
                                    onOpen = openNowPlaying,
                                    onToggle = playerViewModel::togglePlayPause,
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = showNavigationBar,
                            enter = slideInVertically(
                                initialOffsetY = { it / 3 },
                                animationSpec = ClearTuneMotion.standard(),
                            ) + fadeIn(ClearTuneMotion.quick()),
                            exit = slideOutVertically(
                                targetOffsetY = { it / 3 },
                                animationSpec = ClearTuneMotion.standard(),
                            ) + fadeOut(ClearTuneMotion.quick()),
                        ) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets(0, 0, 0, 0),
                            ) {
                                mainDestinations.forEach { destination ->
                                    NavigationBarItem(
                                        selected = currentRoute == destination.route,
                                        onClick = {
                                            navController.navigate(destination.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(destination.icon, contentDescription = stringResource(destination.label))
                                        },
                                        label = { Text(stringResource(destination.label)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        },
    ) { padding ->
        androidx.compose.runtime.CompositionLocalProvider(LocalNextSongQueue provides playerState.currentSong.nextSongQueue) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = if (showNavigationBar || showMiniPlayer || batchSelection.active) {
                Modifier.padding(padding)
            } else {
                Modifier
            },
            enterTransition = {
                val switchesMainDestination =
                    initialState.destination.route in mainDestinations.map { it.route } &&
                        targetState.destination.route in mainDestinations.map { it.route }
                if (switchesMainDestination) {
                    fadeIn(ClearTuneMotion.standard()) + scaleIn(
                        initialScale = 0.985f,
                        animationSpec = ClearTuneMotion.standard(),
                    )
                } else {
                    fadeIn(ClearTuneMotion.standard()) + slideInHorizontally(
                        initialOffsetX = { it / 10 },
                        animationSpec = ClearTuneMotion.emphasized(),
                    )
                }
            },
            exitTransition = {
                val switchesMainDestination =
                    initialState.destination.route in mainDestinations.map { it.route } &&
                        targetState.destination.route in mainDestinations.map { it.route }
                if (switchesMainDestination) {
                    fadeOut(ClearTuneMotion.quick()) + scaleOut(
                        targetScale = 0.99f,
                        animationSpec = ClearTuneMotion.quick(),
                    )
                } else {
                    fadeOut(ClearTuneMotion.quick()) + slideOutHorizontally(
                        targetOffsetX = { -it / 16 },
                        animationSpec = ClearTuneMotion.standard(),
                    )
                }
            },
            popEnterTransition = {
                fadeIn(ClearTuneMotion.standard()) + slideInHorizontally(
                    initialOffsetX = { -it / 10 },
                    animationSpec = ClearTuneMotion.emphasized(),
                )
            },
            popExitTransition = {
                fadeOut(ClearTuneMotion.quick()) + slideOutHorizontally(
                    targetOffsetX = { it / 16 },
                    animationSpec = ClearTuneMotion.standard(),
                )
            },
        ) {
            committedBackComposable(navController, "home") {
                MainDestinationContent {
                    HomeScreen(
                        state = libraryState,
                        viewModel = viewModel,
                        onRefresh = viewModel::refresh,
                        onAlbum = { navController.navigate("album/${Uri.encode(it)}") },
                        onPlay = playerViewModel::play,
                        recommendations = recommendations,
                        onDiscovery = { navController.navigate("discovery") },
                        onCharts = { navController.navigate("charts") },
                        onRadio = { navController.navigate("radio") { launchSingleTop = true } },
                        animateEntrance = !homeEntrancePlayed,
                        onEntranceStarted = { homeEntrancePlayed = true },
                    )
                }
            }
            committedBackComposable(navController, "radio") {
                LaunchedEffect(Unit) { playerViewModel.refreshRadioStations() }
                MainDestinationContent {
                    RadioScreen(
                        state = radioState,
                        playback = playerState,
                        onPlay = playerViewModel::playRadio,
                        onRefresh = playerViewModel::refreshRadioStations,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            committedBackComposable(navController, "search") {
                MainDestinationContent {
                    SearchScreen(
                        state = searchState,
                        recentSearches = recentSearches,
                        genres = genres,
                        playlists = libraryState.playlists,
                        viewModel = viewModel,
                        onAlbum = { navController.navigate("album/${Uri.encode(it)}") },
                        onArtist = { navController.navigate("artist/${Uri.encode(it)}") },
                        onPlay = playerViewModel::play,
                        onPlayNext = playerViewModel::playNext,
                        onDownload = { song -> downloadViewModel.download(listOf(song)) },
                        onShare = { song -> shareViewModel.open(song.shareTarget()) },
                        onPlaylist = { navController.navigate("playlist/${Uri.encode(it)}") },
                    )
                }
            }
            committedBackComposable(navController, "library", navigationEnabled = { !batchSelection.active }) {
                MainDestinationContent {
                    LibraryScreen(
                        selection = batchSelection,
                        state = libraryState,
                        genres = genres,
                        folderState = folderState,
                        viewModel = viewModel,
                        onRefresh = viewModel::refresh,
                        onAlbum = { navController.navigate("album/${Uri.encode(it)}") },
                        onArtist = { navController.navigate("artist/${Uri.encode(it)}") },
                        onPlay = playerViewModel::play,
                        onPlayNext = playerViewModel::playNext,
                        onDownload = { downloadViewModel.download(listOf(it)) },
                        onShare = { song -> shareViewModel.open(song.shareTarget()) },
                        onGenre = { navController.navigate("genre/${Uri.encode(it)}") },
                    )
                }
            }
            committedBackComposable(
                navController = navController,
                route = "genre/{name}",
                arguments = listOf(navArgument("name") { type = NavType.StringType }),
            ) { entry ->
                val genre = Uri.decode(entry.arguments?.getString("name").orEmpty())
                GenreSongsScreen(
                    genre = genre,
                    songs = libraryState.songs.filter { genreLabelsMatch(it.genre, genre) },
                    playlists = libraryState.playlists,
                    viewModel = viewModel,
                    onBack = navController::popBackStack,
                    onPlay = playerViewModel::play,
                )
            }
            committedBackComposable(navController, "my") {
                val shareState by shareViewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(Unit) { shareViewModel.refresh() }
                MainDestinationContent {
                    MyScreen(
                        profile = profile,
                        playlists = libraryState.playlists,
                        viewModel = viewModel,
                        likedCount = libraryState.songs.count { it.starredAt != null },
                        offlineCount = downloads.count { it.state == DownloadState.COMPLETED },
                        downloadCount = downloads.count { it.state != DownloadState.COMPLETED },
                        shareCount = shareState.shares.size,
                        isConnecting = libraryState.isRefreshing,
                        connectionError = libraryState.errorMessage,
                        onFavorites = { navController.navigate("favorites") },
                        onListeningProfile = { navController.navigate("listening-profile") },
                        onPlaylist = { navController.navigate("playlist/${Uri.encode(it)}") },
                        onCreatePlaylist = viewModel::createPlaylist,
                        onOffline = { navController.navigate("offline") },
                        onDownloads = { navController.navigate("downloads") },
                        onMyShares = { navController.navigate("my-shares") },
                        onSettings = { navController.navigate("settings") },
                    )
                }
            }
            committedBackComposable(navController, "favorites") {
                LaunchedEffect(Unit) { viewModel.refreshFavorites() }
                FavoriteSongsScreen(
                    songs = libraryState.songs.filter { it.starredAt != null },
                    viewModel = viewModel,
                    allSongs = libraryState.songs,
                    playlists = libraryState.playlists,
                    onDownload = { downloadViewModel.download(it) },
                    onPlayNext = playerViewModel::playNext,
                    onShare = shareViewModel::open,
                    onBack = navController::popBackStack,
                    onPlay = playerViewModel::play,
                )
            }
            committedBackComposable(navController, "listening-profile") {
                ListeningProfileScreen(
                    username = profile.username,
                    songs = libraryState.songs,
                    musicViewModel = viewModel,
                    onBack = navController::popBackStack,
                    onPlay = playerViewModel::play,
                )
            }
            committedBackComposable(navController, "offline") {
                DeviceDownloadsScreen(onBack = { navController.popBackStack() })
            }
            committedBackComposable(
                navController = navController,
                route = "album/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                navigationEnabled = { !batchSelection.active },
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val detail = entryDetailViewModel(entry, viewModel, DetailTarget(DetailKind.ALBUM, id))
                val detailState by detail.state.collectAsStateWithLifecycle()
                DetailInvalidationEffect(entry, navController, detail, viewModel::reportMissingDetail)
                AlbumDetailScreen(
                    selection = detailSelection(entry.id, backStack?.id, batchSelection),
                    state = detailState,
                    playlists = libraryState.playlists,
                    viewModel = viewModel,
                    onBack = navController::popBackStack,
                    onPlay = playerViewModel::play,
                    onDownload = { downloadViewModel.download(it) },
                    onPlayNext = playerViewModel::playNext,
                    onShare = shareViewModel::open,
                )
            }
            committedBackComposable(
                navController = navController,
                route = "artist/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                navigationEnabled = { !batchSelection.active },
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val detail = entryDetailViewModel(entry, viewModel, DetailTarget(DetailKind.ARTIST, id))
                val detailState by detail.state.collectAsStateWithLifecycle()
                DetailInvalidationEffect(entry, navController, detail, viewModel::reportMissingDetail)
                ArtistDetailScreen(
                    selection = detailSelection(entry.id, backStack?.id, batchSelection),
                    state = detailState,
                    albums = libraryState.albums.filter { it.artistId == id },
                    playlists = libraryState.playlists,
                    viewModel = viewModel,
                    onAlbum = { navController.navigate("album/${Uri.encode(it)}") },
                    onBack = navController::popBackStack,
                    onPlay = playerViewModel::play,
                    onDownload = { downloadViewModel.download(it) },
                    onPlayNext = playerViewModel::playNext,
                    onShare = { song -> shareViewModel.open(song.shareTarget()) },
                )
            }
            committedBackComposable(
                navController = navController,
                route = "playlist/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val detail = entryDetailViewModel(entry, viewModel, DetailTarget(DetailKind.PLAYLIST, id))
                val detailState by detail.state.collectAsStateWithLifecycle()
                DetailInvalidationEffect(entry, navController, detail, viewModel::reportMissingDetail)
                PlaylistDetailScreen(
                    state = detailState,
                    viewModel = viewModel,
                    onBack = navController::popBackStack,
                    onPlay = playerViewModel::play,
                    onDownload = { downloadViewModel.download(it) },
                    allSongs = libraryState.songs,
                    playlists = libraryState.playlists,
                    onPlayNext = playerViewModel::playNext,
                    onShare = shareViewModel::open,
                    onRename = viewModel::renamePlaylist,
                    onRemoveSongs = viewModel::removePlaylistSongs,
                    onDelete = { playlistId, _ ->
                        viewModel.deletePlaylist(playlistId, detail::markDeleted)
                    },
                )
            }
            committedBackComposable(navController, "settings") {
                FullSettingsScreen(
                    onCharts = manageCharts,
                    profile = profile,
                    viewModel = settingsViewModel,
                    onBack = navController::popBackStack,
                    onEqualizer = { navController.navigate("equalizer") },
                    onLogout = onLogout,
                )
            }
            committedBackComposable(navController, "chart-settings") {
                ChartManagement(playerViewModel.charts, navController::popBackStack)
            }
            committedBackComposable(navController, "charts") {
                ChartOverview(playerViewModel.charts,
                    onBack = navController::popBackStack, onManage = manageCharts, onOpen = { board ->
                        openChart(board)
                        navController.currentBackStackEntry?.savedStateHandle?.set("playChartOnEntry", true)
                    },
                    onPrivate = { navController.navigate("discovery") { popUpTo("charts") { inclusive = true } } })
            }
            committedBackComposable(navController, "charts/{board}") { entry ->
                val board = com.cleartune.core.model.MusicChart.entries.firstOrNull { it.name == entry.arguments?.getString("board") }
                if (board != null) ChartDetail(board, viewModel, playerViewModel,
                    onBack = navController::popBackStack, onManage = manageCharts,
                    playOnEntry = remember(entry) { entry.savedStateHandle.remove<Boolean>("playChartOnEntry") == true },
                    download = { downloadViewModel.download(listOf(it)) },
                    share = { shareViewModel.open(it.shareTarget()) })
            }
            committedBackComposable(navController, "my-shares") {
                MySharesScreen(shareViewModel, viewModel, navController::popBackStack)
            }
            committedBackComposable(navController, "discovery") {
                val discoveryShelves = recommendationSurfaces(
                    shelves = recommendations,
                    librarySongCount = libraryState.songs.size,
                ).discovery
                DiscoveryScreen(
                    shelves = discoveryShelves,
                    onCharts = { navController.navigate("charts") { popUpTo("discovery") { inclusive = true } } },
                    viewModel = viewModel,
                    onRefresh = viewModel::refreshRecommendations,
                    onPlay = playerViewModel::play,
                    onShelf = { navController.navigate("recommendation/${Uri.encode(it)}") },
                    onBack = navController::popBackStack,
                )
            }
            committedBackComposable(
                navController = navController,
                route = "recommendation/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                RecommendationShelfScreen(
                    shelf = recommendations.firstOrNull { it.id == id },
                    viewModel = viewModel,
                    onRefresh = viewModel::refreshRecommendations,
                    onPlay = playerViewModel::play,
                    onFavorite = viewModel::toggleSongFavorite,
                    onBack = navController::popBackStack,
                )
            }
            committedBackComposable(navController, "now-playing") {
                if (playerState.currentSong?.isRadio == true) {
                    LaunchedEffect(Unit) { playerViewModel.refreshRadioStations() }
                    RadioPlayerScreen(
                        state = radioState,
                        playback = playerState,
                        onToggle = playerViewModel::togglePlayPause,
                        onSelect = playerViewModel::playRadio,
                        onRefresh = playerViewModel::refreshRadioStations,
                        onBack = { navController.popBackStack() },
                    )
                } else NowPlayingScreen(
                    keepScreenOnForLyrics = settings.keepScreenOnForLyrics,
                    onChart = openChart, onManageCharts = manageCharts,
                    state = playerState,
                    playerViewModel = playerViewModel,
                    musicViewModel = viewModel,
                    lyricsState = lyricsState,
                    isFavorite = playerState.currentSong?.let { current ->
                        libraryState.songs.firstOrNull { it.id == current.id }?.starredAt != null
                    } == true,
                    onBack = navController::popBackStack,
                    onQueue = { navController.navigate("queue") { launchSingleTop = true } },
                    onEqualizer = { navController.navigate("equalizer") },
                    onFavorite = { song, favorite -> viewModel.setSongFavorite(song, favorite) },
                    onDownload = { song -> downloadViewModel.download(listOf(song)) },
                    onShare = { song -> shareViewModel.open(song.shareTarget()) },
                    onAlbum = { navController.navigate("album/${Uri.encode(it)}") { launchSingleTop = true } },
                    onArtist = { navController.navigate("artist/${Uri.encode(it)}") { launchSingleTop = true } },
                    downloadState = downloads.firstOrNull { it.songId == playerState.currentSong?.id }?.state,
                )
            }
            committedBackComposable(navController, "queue") {
                QueueScreen(
                    onChart = openChart, onManageCharts = manageCharts,
                    state = playerState,
                    playerViewModel = playerViewModel,
                    musicViewModel = viewModel,
                    onBack = navController::popBackStack,
                    onOpenPlayer = openNowPlaying,
                    onTogglePlayback = playerViewModel::togglePlayPause,
                    onBrowseLibrary = {
                        navController.navigate("library") {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            committedBackComposable(navController, "equalizer") {
                EqualizerScreen(
                    viewModel = settingsViewModel,
                    onBack = navController::popBackStack,
                )
            }
            committedBackComposable(navController, "downloads") {
                DownloadsScreen(
                    downloads = downloads,
                    songs = libraryState.songs,
                    viewModel = downloadViewModel,
                    onBack = navController::popBackStack,
                    onPlay = playerViewModel::play,
                    onBrowseLibrary = {
                        navController.navigate("library") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            committedBackComposable(navController, "lyrics") {
                LyricsScreen(
                    keepScreenOnForLyrics = settings.keepScreenOnForLyrics,
                    state = lyricsState,
                    playerState = playerState,
                    onSeek = playerViewModel::seekTo,
                    onBack = navController::popBackStack,
                    onRefresh = { playerState.currentSong?.let(viewModel::refreshLyrics) },
                )
            }
        }
        }
    }
    ShareCreateSheet(shareViewModel, viewModel, onManage = { shareId ->
        shareViewModel.close()
        shareViewModel.select(shareId)
        navController.navigate("my-shares")
    })
    if (showBatchPicker && batchSelection.active) {
        BatchPlaylistSheet(
            playlists = libraryState.playlists,
            count = batchSelection.ids.size,
            busy = batchSelection.busy || batchSubmission.isAdding,
            error = batchSubmission.errorMessage,
            onSelect = { id ->
                if (batchSelection.ids.isNotEmpty() && !batchSubmission.isAdding) {
                    batchSelection.busy = true
                    batchSubmitted = true
                    viewModel.addPlaylistSongs(id, batchSelection.ids.toList())
                }
            },
            onCreate = { name ->
                if (batchSelection.ids.isNotEmpty() && !batchSubmission.isAdding) {
                    batchSelection.busy = true
                    batchSubmitted = true
                    viewModel.createPlaylistWithSongs(name, batchSelection.ids.toList())
                }
            },
            onDismiss = { showBatchPicker = false },
            cover = { playlist -> PlaylistCover(playlist.coverArtId, playlist.name, viewModel, Modifier.size(44.dp)) },
        )
    }
    // Selection destinations disable navigation while this app-level handler is active.
    BackHandler(enabled = batchSelection.active && !showBatchPicker) { batchSelection.clear() }
}

@Composable
private fun MainDestinationContent(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        content()
    }
}

@Composable
private fun HomeScreen(
    state: LibraryUiState,
    viewModel: MusicViewModel,
    onRefresh: () -> Unit,
    onAlbum: (String) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    recommendations: List<RecommendationShelf>,
    onDiscovery: () -> Unit,
    onCharts: () -> Unit,
    onRadio: () -> Unit,
    animateEntrance: Boolean,
    onEntranceStarted: () -> Unit,
) {
    val isLibraryEmpty = state.albums.isEmpty() && state.artists.isEmpty() && state.songs.isEmpty()
    val entranceProgress = rememberHomeEntranceProgress(
        ready = !isLibraryEmpty,
        shouldAnimate = animateEntrance,
        onStarted = onEntranceStarted,
    )
    val recommendationContent = remember(recommendations, state.songs.size) {
        recommendationSurfaces(recommendations, state.songs.size)
    }
    val heroSongs = remember(recommendationContent.discovery) {
        recommendationContent.discovery
            .flatMap { it.songs }
            .distinctBy(Song::id)
            .take(4)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.home_listen_today),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            )
        }
        if (recommendationContent.discovery.isEmpty()) {
            item {
                FilledTonalButton(onClick = onCharts, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Text("音乐排行榜")
                }
            }
        }
        if (isLibraryEmpty) {
            item { RadioHomeCard(onRadio, Modifier.fillMaxWidth().padding(horizontal = 20.dp)) }
        }
        if ((state.isInitializing || state.isRefreshing) && isLibraryEmpty) {
            item { LoadingBlock() }
        } else if (isLibraryEmpty) {
            item {
                EmptyBlock(
                    text = state.errorMessage ?: stringResource(R.string.empty_library),
                    action = stringResource(R.string.refresh),
                    onAction = onRefresh,
                )
            }
        } else {
            if (recommendationContent.discovery.isNotEmpty()) {
                item {
                    HomeEntranceSection(entranceProgress, section = 0) {
                        DiscoveryHeroCard(
                            songs = heroSongs,
                            viewModel = viewModel,
                            onDiscovery = onDiscovery,
                            onCharts = onCharts,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            item {
                HomeEntranceSection(entranceProgress, section = 1) {
                    RecommendationSceneCards(
                        frequent = recommendationContent.frequent,
                        viewModel = viewModel,
                        onPlay = onPlay,
                        onRadio = onRadio,
                    )
                }
            }
            if (state.recentlyAddedAlbums.isNotEmpty()) {
                item {
                    HomeEntranceSection(entranceProgress, section = 2) {
                        HomeSectionHeader(
                            title = stringResource(R.string.recently_added),
                            subtitle = stringResource(R.string.recently_added_subtitle),
                        )
                    }
                }
                item {
                    HomeEntranceSection(entranceProgress, section = 2) {
                        AlbumShelf(
                            albums = state.recentlyAddedAlbums,
                            viewModel = viewModel,
                            onAlbum = onAlbum,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryHeroCard(
    onCharts: () -> Unit,
    songs: List<Song>,
    viewModel: MusicViewModel,
    onDiscovery: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberHomePressScale(interactionSource)
    val gradient = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer,
        ),
    )
    ElevatedCard(
        onClick = onDiscovery,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .graphicsLayer {
                scaleX = pressScale.value
                scaleY = pressScale.value
            },
        interactionSource = interactionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.discover_music),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    stringResource(R.string.discover_music_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.go_discover), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = onCharts, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("排行榜") }
                }
            }
            RecommendationCoverMosaic(songs = songs, viewModel = viewModel)
        }
    }
}

@Composable
private fun RecommendationSceneCards(
    frequent: RecommendationShelf?,
    viewModel: MusicViewModel,
    onPlay: (List<Song>, Int) -> Unit,
    onRadio: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeRecommendationCard(
            modifier = Modifier.weight(1f),
            title = stringResource(R.string.home_frequent),
            description = stringResource(
                if (frequent?.songs.isNullOrEmpty()) {
                    R.string.home_frequent_empty
                } else {
                    R.string.home_frequent_subtitle
                },
            ),
            enabled = !frequent?.songs.isNullOrEmpty(),
            hasRearCover = (frequent?.songs?.size ?: 0) > 1,
            onPlay = { frequent?.songs?.takeIf(List<Song>::isNotEmpty)?.let { onPlay(it, 0) } },
            artwork = { index, artworkModifier ->
                RecommendationCoverCell(frequent?.songs?.getOrNull(index), viewModel, artworkModifier)
            },
        )
        RadioHomeCard(onRadio, Modifier.weight(1f))
    }
}

@Composable
private fun RecommendationCoverMosaic(songs: List<Song>, viewModel: MusicViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(2) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(2) { column ->
                    RecommendationCoverCell(
                        song = songs.getOrNull(row * 2 + column),
                        viewModel = viewModel,
                        modifier = Modifier.size(54.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendationCoverPair(songs: List<Song>, viewModel: MusicViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(2) { index ->
            RecommendationCoverCell(
                song = songs.getOrNull(index),
                viewModel = viewModel,
                modifier = Modifier.weight(1f).aspectRatio(1f),
            )
        }
    }
}

@Composable
private fun RecommendationCoverCell(
    song: Song?,
    viewModel: MusicViewModel,
    modifier: Modifier,
) {
    if (song != null) {
        CoverArt(song.displayCoverArtId(), song.title, viewModel, modifier, fallbackSeed = song.id)
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null)
            }
        }
    }
}

@Composable
private fun MyScreen(
    profile: ServerProfile,
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    likedCount: Int,
    offlineCount: Int,
    downloadCount: Int,
    shareCount: Int,
    isConnecting: Boolean,
    connectionError: String?,
    onFavorites: () -> Unit,
    onListeningProfile: () -> Unit,
    onPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOffline: () -> Unit,
    onDownloads: () -> Unit,
    onMyShares: () -> Unit,
    onSettings: () -> Unit,
) {
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    val connectionState = when {
        isConnecting -> ServerConnectionState.CONNECTING
        connectionError != null -> ServerConnectionState.ERROR
        else -> ServerConnectionState.CONNECTED
    }
    val serverStatusLabel = stringResource(connectionState.label, profile.serverType)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            ClearTunePageHeader(title = stringResource(R.string.nav_my))
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            profile.username,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(connectionState.color, CircleShape),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = serverStatusLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings))
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MyFeatureCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Insights,
                    title = stringResource(R.string.listening_profile),
                    subtitle = stringResource(R.string.my_listening_profile_subtitle),
                    onClick = onListeningProfile,
                )
                MyFeatureCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Favorite,
                    title = stringResource(R.string.favorites),
                    subtitle = stringResource(R.string.song_count, likedCount),
                    alternateArtwork = true,
                    onClick = onFavorites,
                )
            }
        }
        item { MySectionTitle(stringResource(R.string.offline_and_downloads)) }
        item {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MyDownloadEntry(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.OfflinePin,
                        title = stringResource(R.string.offline_music),
                        subtitle = stringResource(R.string.song_count, offlineCount),
                        onClick = onOffline,
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    MyDownloadEntry(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Download,
                        title = stringResource(R.string.downloads),
                        subtitle = if (downloadCount == 0) {
                            stringResource(R.string.my_no_download_tasks)
                        } else {
                            stringResource(R.string.download_task_count, downloadCount)
                        },
                        onClick = onDownloads,
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.playlists), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                    Text(
                        playlists.size.toString(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showCreatePlaylist = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.my_create_playlist))
                }
            }
        }
        if (playlists.isEmpty()) {
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Text(stringResource(R.string.empty_playlists), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.new_playlist_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { index, playlist ->
            val first = index == 0
            val last = index == playlists.lastIndex
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                shape = RoundedCornerShape(
                    topStart = if (first) 18.dp else 0.dp,
                    topEnd = if (first) 18.dp else 0.dp,
                    bottomStart = if (last) 18.dp else 0.dp,
                    bottomEnd = if (last) 18.dp else 0.dp,
                ),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    PlaylistRow(playlist = playlist, viewModel = viewModel, onClick = onPlaylist, isShared = !playlist.owner.isNullOrBlank() && playlist.owner != profile.username)
                    if (!last) HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
        }
        if (shareCount > 0) {
            item {
                MySectionTitle("分享")
                ElevatedCard(
                    onClick = onMyShares,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("我的分享", style = MaterialTheme.typography.titleMedium)
                            Text("${shareCount} 条链接 · 管理有效期",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text(stringResource(R.string.new_playlist)) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text(stringResource(R.string.playlist_name)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylist = false
                    },
                    enabled = newPlaylistName.isNotBlank(),
                ) { Text(stringResource(R.string.create_action)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun MyFeatureCard(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    alternateArtwork: Boolean = false,
    onClick: () -> Unit,
) {
    val primaryArtwork = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    val secondaryArtwork = MaterialTheme.colorScheme.secondaryContainer
    val tertiaryArtwork = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
    ElevatedCard(
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 124.dp)
                .drawBehind {
                    val radius = size.width * 0.55f
                    drawCircle(
                        color = secondaryArtwork,
                        radius = radius,
                        center = Offset(size.width * 0.5f, size.height + radius * 0.65f),
                    )
                    drawCircle(
                        color = primaryArtwork,
                        radius = radius * 0.85f,
                        center = Offset(if (alternateArtwork) size.width else 0f, size.height + radius * 0.4f),
                    )
                    drawCircle(
                        color = tertiaryArtwork,
                        radius = radius * 0.55f,
                        center = Offset(size.width * if (alternateArtwork) 0.25f else 0.9f, size.height + radius * 0.15f),
                    )
                }
                .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 48.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class ServerConnectionState(val color: Color, val label: Int) {
    CONNECTED(Color(0xFF2E7D32), R.string.server_status_connected),
    CONNECTING(Color(0xFFF9A825), R.string.server_status_connecting),
    ERROR(Color(0xFFC62828), R.string.server_status_error),
}

@Composable
private fun MySectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
    )
}

@Composable
private fun MyDownloadEntry(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SearchScreen(
    state: SearchUiState,
    recentSearches: List<String>,
    genres: List<String>,
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onShare: (Song) -> Unit = {},
    onPlaylist: (String) -> Unit,
) {
    var selectedResultFilter by rememberSaveable { mutableIntStateOf(SearchResultFilter.ALL.ordinal) }
    LaunchedEffect(state.query) { selectedResultFilter = SearchResultFilter.ALL.ordinal }
    val recommendedSuggestions = genres.ifEmpty {
        listOf(
            stringResource(R.string.genre_pop),
            stringResource(R.string.genre_rock),
            stringResource(R.string.genre_jazz),
            stringResource(R.string.genre_classical),
        )
    }
    val suggestions = (state.suggestedQueries + recommendedSuggestions).distinct().take(8)
    val selectedFilter = SearchResultFilter.entries.getOrElse(selectedResultFilter) {
        SearchResultFilter.ALL
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            val inputQuery by viewModel.searchInput.collectAsStateWithLifecycle()
            ClearTunePageHeader(title = stringResource(R.string.nav_search))
            OutlinedTextField(
                value = inputQuery,
                onValueChange = viewModel::updateSearchQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.large,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
            )
        }
        when {
            state.query.isBlank() -> {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionTitle(stringResource(R.string.recent_searches))
                            TextButton(onClick = viewModel::clearRecentSearches) {
                                Text(stringResource(R.string.clear_action))
                            }
                        }
                    }
                    items(recentSearches, key = { "recent-$it" }) { query ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.updateSearchQuery(query) }
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AssistChip(
                                onClick = { viewModel.updateSearchQuery(query) },
                                label = { Text(query) },
                            )
                            TextButton(onClick = { viewModel.removeRecentSearch(query) }) {
                                Text(stringResource(R.string.remove_action))
                            }
                        }
                    }
                }
                if (suggestions.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.search_recommended)) }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(suggestions.take(8), key = { "suggestion-$it" }) { genre ->
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.updateSearchQuery(genre) },
                                    label = { Text(genre) },
                                )
                            }
                        }
                    }
                }
            }
            state.isSearching && state.results.artists.isEmpty() && state.results.albums.isEmpty() &&
                state.results.songs.isEmpty() && state.results.playlists.isEmpty() -> {
                item { LoadingBlock(stringResource(R.string.searching)) }
            }
            state.results.artists.isEmpty() && state.results.albums.isEmpty() &&
                state.results.songs.isEmpty() && state.results.playlists.isEmpty() -> {
                if (state.suggestedQueries.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.search_did_you_mean)) }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.suggestedQueries, key = { "correction-$it" }) { suggestion ->
                                AssistChip(
                                    onClick = { viewModel.updateSearchQuery(suggestion) },
                                    label = { Text(suggestion) },
                                )
                            }
                        }
                    }
                }
                item { EmptyBlock(state.errorMessage ?: stringResource(R.string.no_results)) }
            }
            else -> {
                if (state.isSearching) {
                    item {
                        Text(
                            stringResource(R.string.searching_server_more),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                state.errorMessage?.let { message ->
                    item {
                        Surface(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                message,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                item {
                    val filters = listOf(
                        Triple(SearchResultFilter.ALL, stringResource(R.string.search_filter_all), null),
                        Triple(SearchResultFilter.SONGS, stringResource(R.string.songs), SearchCategory.SONGS),
                        Triple(SearchResultFilter.ALBUMS, stringResource(R.string.albums), SearchCategory.ALBUMS),
                        Triple(SearchResultFilter.ARTISTS, stringResource(R.string.artists), SearchCategory.ARTISTS),
                        Triple(SearchResultFilter.PLAYLISTS, stringResource(R.string.playlists), SearchCategory.PLAYLISTS),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filters, key = { it.first.name }) { (filter, label, category) ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedResultFilter = filter.ordinal },
                                label = {
                                    Text(
                                        category?.let {
                                            stringResource(
                                                R.string.search_filter_with_count,
                                                label,
                                                state.results.resultCount(it),
                                            )
                                        } ?: label,
                                    )
                                },
                            )
                        }
                    }
                }
                val selectedCategory = when (selectedFilter) {
                    SearchResultFilter.SONGS -> SearchCategory.SONGS
                    SearchResultFilter.ALBUMS -> SearchCategory.ALBUMS
                    SearchResultFilter.ARTISTS -> SearchCategory.ARTISTS
                    SearchResultFilter.PLAYLISTS -> SearchCategory.PLAYLISTS
                    SearchResultFilter.ALL -> null
                }
                if (selectedCategory != null && state.results.resultCount(selectedCategory) == 0) {
                    item {
                        EmptyBlock(
                            stringResource(
                                R.string.search_no_results_in_category,
                                when (selectedFilter) {
                                    SearchResultFilter.SONGS -> stringResource(R.string.songs)
                                    SearchResultFilter.ALBUMS -> stringResource(R.string.albums)
                                    SearchResultFilter.ARTISTS -> stringResource(R.string.artists)
                                    SearchResultFilter.PLAYLISTS -> stringResource(R.string.playlists)
                                    SearchResultFilter.ALL -> stringResource(R.string.search_filter_all)
                                },
                            ),
                        )
                    }
                }
                if (
                    state.suggestedQueries.isNotEmpty() &&
                    selectedFilter == SearchResultFilter.ALL
                ) {
                    item { SectionTitle(stringResource(R.string.search_related_suggestions)) }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.suggestedQueries, key = { "related-$it" }) { suggestion ->
                                AssistChip(
                                    onClick = { viewModel.updateSearchQuery(suggestion) },
                                    label = { Text(suggestion) },
                                )
                            }
                        }
                    }
                }
                if (
                    state.results.songs.isNotEmpty() &&
                    selectedFilter in setOf(SearchResultFilter.ALL, SearchResultFilter.SONGS)
                ) {
                    item { SectionTitle(stringResource(R.string.songs)) }
                    items(
                        state.results.songs.take(state.visibleSongCount),
                        key = { "song-${it.id}" },
                    ) { song ->
                        MusicSongRow(
                            song = song,
                            viewModel = viewModel,
                            onClick = { onPlay(state.results.songs, state.results.songs.indexOf(song)) },
                            actions = {
                                SongActionsMenu(
                                    song = song,
                                    playlists = playlists,
                                    viewModel = viewModel,
                                    onPlayNext = { onPlayNext(song) },
                                    onDownload = { onDownload(song) },
                                    onToggleLike = { viewModel.toggleSongFavorite(song) },
                                    onShare = { onShare(song) },
                                    onAddToPlaylist = { playlistId ->
                                        viewModel.addPlaylistSong(playlistId, song.id)
                                    },
                                )
                            },
                        )
                    }
                    if (state.results.songs.size > state.visibleSongCount || state.hasMoreSongs) {
                        item(key = "more-songs") {
                            SearchLoadMoreButton(
                                loading = state.loadingMoreCategory == SearchCategory.SONGS,
                                onClick = { viewModel.loadMoreSearch(SearchCategory.SONGS) },
                            )
                        }
                    }
                }
                if (
                    state.results.artists.isNotEmpty() &&
                    selectedFilter in setOf(SearchResultFilter.ALL, SearchResultFilter.ARTISTS)
                ) {
                    item { SectionTitle(stringResource(R.string.artists)) }
                    items(
                        state.results.artists.take(state.visibleArtistCount),
                        key = { "artist-${it.id}" },
                    ) {
                        ArtistRow(it, viewModel, onArtist)
                    }
                    if (state.results.artists.size > state.visibleArtistCount || state.hasMoreArtists) {
                        item(key = "more-artists") {
                            SearchLoadMoreButton(
                                loading = state.loadingMoreCategory == SearchCategory.ARTISTS,
                                onClick = { viewModel.loadMoreSearch(SearchCategory.ARTISTS) },
                            )
                        }
                    }
                }
                if (
                    state.results.albums.isNotEmpty() &&
                    selectedFilter in setOf(SearchResultFilter.ALL, SearchResultFilter.ALBUMS)
                ) {
                    item { SectionTitle(stringResource(R.string.albums)) }
                    items(
                        state.results.albums.take(state.visibleAlbumCount),
                        key = { "album-${it.id}" },
                    ) {
                        AlbumListRow(it, viewModel, onAlbum)
                    }
                    if (state.results.albums.size > state.visibleAlbumCount || state.hasMoreAlbums) {
                        item(key = "more-albums") {
                            SearchLoadMoreButton(
                                loading = state.loadingMoreCategory == SearchCategory.ALBUMS,
                                onClick = { viewModel.loadMoreSearch(SearchCategory.ALBUMS) },
                            )
                        }
                    }
                }
                if (
                    state.results.playlists.isNotEmpty() &&
                    selectedFilter in setOf(SearchResultFilter.ALL, SearchResultFilter.PLAYLISTS)
                ) {
                    item { SectionTitle(stringResource(R.string.playlists)) }
                    items(
                        state.results.playlists.take(state.visiblePlaylistCount),
                        key = { "playlist-${it.id}" },
                    ) { playlist ->
                        Text(
                            playlist.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlaylist(playlist.id) }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    if (state.results.playlists.size > state.visiblePlaylistCount) {
                        item(key = "more-playlists") {
                            SearchLoadMoreButton(
                                loading = false,
                                onClick = { viewModel.loadMoreSearch(SearchCategory.PLAYLISTS) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchLoadMoreButton(
    loading: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        } else {
            OutlinedButton(onClick = onClick) {
                Text(stringResource(R.string.load_more_results))
            }
        }
    }
}

@Composable
internal fun LibraryScreen(
    selection: SongBatchSelection,
    state: LibraryUiState,
    genres: List<String>,
    folderState: FolderUiState,
    viewModel: MusicViewModel,
    onRefresh: () -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onShare: (Song) -> Unit = {},
    onGenre: (String) -> Unit,
) {
    val labels = listOf(
        stringResource(R.string.albums),
        stringResource(R.string.songs),
        stringResource(R.string.artists),
        stringResource(R.string.genres),
        stringResource(R.string.folders),
    )
    var savedSelectedTab by rememberSaveable { mutableIntStateOf(0) }
    val selectedTab = savedSelectedTab.coerceIn(labels.indices)
    var savedSongSort by rememberSaveable { mutableIntStateOf(LibrarySongSort.TITLE.ordinal) }
    val songSort = LibrarySongSort.entries.getOrElse(savedSongSort) { LibrarySongSort.TITLE }
    var showSongSortMenu by remember { mutableStateOf(false) }
    var showAlphabetIndex by remember { mutableStateOf(false) }
    var isAlphabetIndexDragging by remember { mutableStateOf(false) }
    var alphabetIndexHeightPx by remember { mutableIntStateOf(1) }
    val indexedSongs = remember(state.songs, songSort) {
        buildLibrarySongIndex(state.songs, songSort)
    }
    val selectableIds = remember(indexedSongs.songs) { indexedSongs.songs.map(Song::id).toSet() }
    LaunchedEffect(selectedTab, selectableIds) {
        if (selectedTab != 1) selection.clear() else selection.retain(selectableIds)
    }
    val batchHint = stringResource(R.string.batch_long_press)
    LaunchedEffect(selectedTab, selectableIds.isNotEmpty()) {
        if (selectedTab == 1 && selectableIds.isNotEmpty()) viewModel.showSongBatchHint(batchHint)
    }
    val songListState = rememberLazyListState()
    val songListScope = rememberCoroutineScope()
    val showSongScrollToTop by remember {
        derivedStateOf { songListState.firstVisibleItemIndex >= 8 }
    }
    LaunchedEffect(savedSelectedTab, labels.size) {
        if (savedSelectedTab !in labels.indices) savedSelectedTab = 0
    }
    LaunchedEffect(selectedTab) {
        when (selectedTab) {
            3 -> viewModel.refreshGenres()
            4 -> viewModel.refreshFolders()
        }
    }
    LaunchedEffect(
        songListState.isScrollInProgress,
        indexedSongs.anchors,
        isAlphabetIndexDragging,
    ) {
        if (indexedSongs.anchors.isEmpty()) {
            showAlphabetIndex = false
            isAlphabetIndexDragging = false
        } else if (songListState.isScrollInProgress || isAlphabetIndexDragging) {
            showAlphabetIndex = true
        } else if (showAlphabetIndex) {
            delay(1_100)
            if (!songListState.isScrollInProgress && !isAlphabetIndexDragging) {
                showAlphabetIndex = false
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (selection.active) SongSelectionHeader(selection, selectableIds) else ClearTunePageHeader(
            title = stringResource(R.string.nav_library),
            subtitle = state.librarySyncSubtitle(),
        ) {
            FilledTonalIconButton(onClick = onRefresh, enabled = !state.isRefreshing) {
                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.sync_full_library))
            }
        }
        if (state.isRefreshing || state.errorMessage != null) {
            LibrarySyncBanner(state = state, onRefresh = onRefresh)
        }
        if (!selection.active) PrimaryTabRow(selectedTabIndex = selectedTab) {
            labels.forEachIndexed { index, label ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { savedSelectedTab = index },
                    text = {
                        Text(
                            text = label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                )
            }
        }
        val contentState = when {
            (state.isInitializing || state.isRefreshing) &&
                state.albums.isEmpty() && state.artists.isEmpty() && state.songs.isEmpty() -> -2
            state.albums.isEmpty() && state.artists.isEmpty() && state.songs.isEmpty() -> -1
            else -> selectedTab
        }
        AnimatedContent(
            targetState = contentState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            transitionSpec = {
                when {
                    initialState < 0 || targetState < 0 ->
                        fadeIn(ClearTuneMotion.standard()) togetherWith fadeOut(ClearTuneMotion.quick())
                    targetState > initialState ->
                        (fadeIn(ClearTuneMotion.standard()) + slideInHorizontally(
                            initialOffsetX = { it / 10 },
                            animationSpec = ClearTuneMotion.standard(),
                        )) togetherWith (fadeOut(ClearTuneMotion.quick()) + slideOutHorizontally(
                            targetOffsetX = { -it / 14 },
                            animationSpec = ClearTuneMotion.standard(),
                        ))
                    else ->
                        (fadeIn(ClearTuneMotion.standard()) + slideInHorizontally(
                            initialOffsetX = { -it / 10 },
                            animationSpec = ClearTuneMotion.standard(),
                        )) togetherWith (fadeOut(ClearTuneMotion.quick()) + slideOutHorizontally(
                            targetOffsetX = { it / 14 },
                            animationSpec = ClearTuneMotion.standard(),
                        ))
                }
            },
            label = "libraryContent",
        ) { visibleContent ->
            when (visibleContent) {
                -2 -> LoadingBlock()
                -1 -> EmptyBlock(
                    text = state.errorMessage ?: stringResource(R.string.empty_library),
                    action = stringResource(R.string.refresh),
                    onAction = onRefresh,
                )
                1 -> Box(Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = songListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 10.dp,
                            bottom = 80.dp,
                        ),
                    ) {
                        item {
                            if (!selection.active) Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.all_songs),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        stringResource(R.string.song_count_compact, indexedSongs.songs.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        FilledTonalButton(
                                            onClick = { showSongSortMenu = true },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Sort,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                stringResource(R.string.sort_current, songSort.label()),
                                                maxLines = 1,
                                            )
                                            Icon(
                                                Icons.Rounded.ArrowDropDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showSongSortMenu,
                                            onDismissRequest = { showSongSortMenu = false },
                                        ) {
                                            LibrarySongSort.entries.forEach { option ->
                                                val selected = option == songSort
                                                DropdownMenuItem(
                                                    text = { Text(option.label()) },
                                                    leadingIcon = {
                                                        Icon(
                                                            if (selected) {
                                                                Icons.Rounded.CheckCircle
                                                            } else {
                                                                Icons.Rounded.RadioButtonUnchecked
                                                            },
                                                            contentDescription = null,
                                                            tint = if (selected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                        )
                                                    },
                                                    onClick = {
                                                        savedSongSort = option.ordinal
                                                        showSongSortMenu = false
                                                        songListScope.launch { songListState.scrollToItem(0) }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            if (indexedSongs.songs.isNotEmpty()) {
                                                onPlay(indexedSongs.songs.shuffled(), 0)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        enabled = indexedSongs.songs.isNotEmpty(),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shuffle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.shuffle_all), maxLines = 1)
                                    }
                                }
                            }
                        }
                        itemsIndexed(indexedSongs.songs, key = { _, song -> song.id }) { index, song ->
                            MusicSongRow(
                                song = song,
                                viewModel = viewModel,
                                selected = if (selection.active) song.id in selection.ids else null,
                                enabled = !selection.busy,
                                onLongClick = { selection.start(song.id) },
                                onClick = {
                                    if (selection.active) selection.toggle(song.id) else onPlay(indexedSongs.songs, index)
                                },
                                actions = {
                                    SongActionsMenu(
                                        song = song,
                                        playlists = state.playlists,
                                        viewModel = viewModel,
                                        onAddToPlaylist = { playlistId ->
                                            viewModel.addPlaylistSong(playlistId, song.id)
                                        },
                                        onToggleLike = { viewModel.toggleSongFavorite(song) },
                                        onPlayNext = { onPlayNext(song) },
                                        onDownload = { onDownload(song) },
                                        onShare = { onShare(song) },
                                    )
                                },
                            )
                        }
                    }
                    if (showAlphabetIndex && indexedSongs.anchors.isNotEmpty()) {
                        val visibleSongIndex = (songListState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                        val activeAnchor = indexedSongs.anchors.lastOrNull {
                            it.songIndex <= visibleSongIndex
                        } ?: indexedSongs.anchors.first()
                        Surface(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 42.dp)
                                .size(56.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = activeAnchor.label,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (indexedSongs.anchors.isNotEmpty()) {
                        val visibleSongIndex = (songListState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                        val activeAnchor = indexedSongs.anchors.lastOrNull {
                            it.songIndex <= visibleSongIndex
                        } ?: indexedSongs.anchors.first()
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(if (showAlphabetIndex) 44.dp else 16.dp)
                                .heightIn(max = 440.dp)
                                .onSizeChanged { alphabetIndexHeightPx = it.height.coerceAtLeast(1) }
                                .pointerInput(indexedSongs.anchors, alphabetIndexHeightPx) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val pointerId = down.id
                                        var lastAnchorIndex = -1
                                        var scrollJob: Job? = null

                                        fun scrollToAnchorAt(y: Float) {
                                            val normalizedY = y.coerceIn(
                                                minimumValue = 0f,
                                                maximumValue = (alphabetIndexHeightPx - 1).coerceAtLeast(0).toFloat(),
                                            )
                                            val anchorIndex = (
                                                normalizedY / alphabetIndexHeightPx * indexedSongs.anchors.size
                                            ).toInt().coerceIn(indexedSongs.anchors.indices)
                                            if (anchorIndex != lastAnchorIndex) {
                                                lastAnchorIndex = anchorIndex
                                                val anchor = indexedSongs.anchors[anchorIndex]
                                                scrollJob?.cancel()
                                                scrollJob = songListScope.launch {
                                                    songListState.scrollToItem(anchor.songIndex + 1)
                                                }
                                            }
                                        }

                                        isAlphabetIndexDragging = true
                                        showAlphabetIndex = true
                                        down.consume()
                                        scrollToAnchorAt(down.position.y)
                                        try {
                                            do {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == pointerId }
                                                    ?: break
                                                if (change.pressed) {
                                                    change.consume()
                                                    scrollToAnchorAt(change.position.y)
                                                }
                                            } while (change.pressed)
                                        } finally {
                                            isAlphabetIndexDragging = false
                                        }
                                    }
                                },
                        ) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(28.dp)
                                    .alpha(if (showAlphabetIndex) 1f else 0f),
                                shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                shadowElevation = 4.dp,
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    verticalArrangement = Arrangement.SpaceEvenly,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    indexedSongs.anchors.forEach { anchor ->
                                        Text(
                                            text = anchor.label,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 1.dp),
                                            color = if (anchor == activeAnchor) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (anchor == activeAnchor) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSongScrollToTop,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 20.dp),
                        enter = fadeIn(ClearTuneMotion.standard()) + scaleIn(
                            initialScale = 0.82f,
                            animationSpec = ClearTuneMotion.standard(),
                        ),
                        exit = fadeOut(ClearTuneMotion.quick()) + scaleOut(
                            targetScale = 0.82f,
                            animationSpec = ClearTuneMotion.quick(),
                        ),
                    ) {
                        SmallFloatingActionButton(
                            onClick = {
                                songListScope.launch {
                                    songListState.animateScrollToItem(0)
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = stringResource(R.string.scroll_to_top),
                            )
                        }
                    }
                }
                0 -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    gridItems(state.albums, key = { it.id }) { album ->
                        AlbumGridCard(album = album, viewModel = viewModel, onClick = onAlbum)
                    }
                }
                2 -> LazyColumn(Modifier.fillMaxSize()) {
                    items(state.artists, key = { it.id }) { ArtistRow(it, viewModel, onArtist) }
                }
                3 -> LazyColumn(Modifier.fillMaxSize()) {
                    items(genres) { genre ->
                        ListItem(
                            headlineContent = { Text(genre) },
                            supportingContent = {
                                Text(
                                    stringResource(
                                        R.string.genre_song_count,
                                        state.songs.count { genreLabelsMatch(it.genre, genre) },
                                    ),
                                )
                            },
                            trailingContent = {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                            },
                            modifier = Modifier.clickable { onGenre(genre) },
                        )
                        HorizontalDivider()
                    }
                }
                4 -> FolderBrowser(state = folderState, viewModel = viewModel, onPlay = onPlay)
                else -> Unit
            }
        }
    }
}

@Composable
private fun LibraryUiState.librarySyncSubtitle(): String = when {
    isRefreshing -> syncStage.label()
    lastSyncedAt != null -> stringResource(
        R.string.library_last_synced,
        formatLibrarySyncTime(lastSyncedAt),
    )
    else -> stringResource(R.string.library_subtitle)
}

@Composable
private fun LibrarySyncStage.label(): String = stringResource(
    when (this) {
        LibrarySyncStage.LIBRARY -> R.string.library_syncing_media
        LibrarySyncStage.GENRES -> R.string.library_syncing_genres
        LibrarySyncStage.FOLDERS -> R.string.library_syncing_folders
        LibrarySyncStage.IDLE -> R.string.library_syncing
    },
)

@Composable
private fun LibrarySyncBanner(state: LibraryUiState, onRefresh: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (state.errorMessage == null) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            if (state.isRefreshing) {
                Text(state.syncStage.label(), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        state.errorMessage.orEmpty(),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    TextButton(onClick = onRefresh) { Text(stringResource(R.string.retry_action)) }
                }
            }
        }
    }
}

@Composable
private fun GenreSongsScreen(
    genre: String,
    songs: List<Song>,
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
) {
    Scaffold(topBar = { ClearTuneTopAppBar(title = genre, onBack = onBack) }) { padding ->
        if (songs.isEmpty()) {
            ClearTuneEmptyState(
                modifier = Modifier.fillMaxSize().padding(padding),
                title = genre,
                description = stringResource(R.string.genre_no_songs),
                icon = Icons.Rounded.MusicNote,
            )
        } else {
            LazyColumn(modifier = Modifier.padding(padding)) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.genre_song_count, songs.size))
                        FilledTonalButton(onClick = { onPlay(songs, 0) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.play_all))
                        }
                    }
                }
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SongRow(
                        song = song,
                        onClick = { onPlay(songs, index) },
                        onFavorite = { viewModel.toggleSongFavorite(song) },
                        showTrackNumber = false,
                        trailingContent = {
                            AddToPlaylistAction(
                                playlists = playlists,
                                viewModel = viewModel,
                                onAddToPlaylist = { playlistId ->
                                    viewModel.addPlaylistSong(playlistId, song.id)
                                },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibrarySongSort.label(): String = stringResource(
    when (this) {
        LibrarySongSort.TITLE -> R.string.sort_by_title
        LibrarySongSort.PLAY_COUNT -> R.string.sort_by_play_count
        LibrarySongSort.RECENTLY_ADDED -> R.string.recently_added
    },
)

@Composable
private fun FavoriteSongSort.label(): String = stringResource(
    when (this) {
        FavoriteSongSort.TITLE -> R.string.sort_by_title
        FavoriteSongSort.RECENTLY_FAVORITED -> R.string.sort_by_recently_favorited
        FavoriteSongSort.ARTIST -> R.string.sort_by_artist
        FavoriteSongSort.PLAY_COUNT -> R.string.sort_by_play_count
        FavoriteSongSort.RECENTLY_ADDED -> R.string.recently_added
    },
)

internal fun sortFavoriteSongs(
    songs: List<Song>,
    sort: FavoriteSongSort,
    locale: Locale = Locale.getDefault(),
): List<Song> {
    val collator = Collator.getInstance(locale)
    val titleComparator = Comparator<Song> { first, second ->
        collator.compare(first.title, second.title)
    }
    return when (sort) {
        FavoriteSongSort.TITLE -> songs.sortedWith(titleComparator)
        FavoriteSongSort.RECENTLY_FAVORITED -> songs.sortedWith(
            compareByDescending<Song> { it.starredAt ?: Long.MIN_VALUE }.then(titleComparator),
        )
        FavoriteSongSort.ARTIST -> songs.sortedWith(
            Comparator<Song> { first, second ->
                val firstArtist = first.displayArtistName()
                val secondArtist = second.displayArtistName()
                when {
                    firstArtist == null && secondArtist == null -> 0
                    firstArtist == null -> 1
                    secondArtist == null -> -1
                    else -> collator.compare(firstArtist, secondArtist)
                }
            }.then(titleComparator),
        )
        FavoriteSongSort.PLAY_COUNT -> songs.sortedWith(
            compareByDescending<Song> { it.playCount }.then(titleComparator),
        )
        FavoriteSongSort.RECENTLY_ADDED -> songs.sortedWith(
            compareByDescending<Song> { it.createdAt ?: Long.MIN_VALUE }.then(titleComparator),
        )
    }
}

private fun buildLibrarySongIndex(
    songs: List<Song>,
    sort: LibrarySongSort = LibrarySongSort.TITLE,
): IndexedLibrarySongs {
    if (songs.isEmpty()) return IndexedLibrarySongs(emptyList(), emptyList())

    val locale = Locale.getDefault()
    val alphabet = AlphabeticIndex<Any>(locale)
        .addLabels(Locale.ENGLISH)
        .buildImmutableIndex()
    val collator = Collator.getInstance(locale)
    val titleComparator = Comparator<Song> { first, second ->
        val firstBucket = alphabet.getBucketIndex(first.title)
        val secondBucket = alphabet.getBucketIndex(second.title)
        when {
            firstBucket != secondBucket -> firstBucket.compareTo(secondBucket)
            else -> collator.compare(first.title, second.title)
        }
    }
    val sortedSongs = when (sort) {
        LibrarySongSort.TITLE -> songs.sortedWith(titleComparator)
        LibrarySongSort.PLAY_COUNT -> songs.sortedWith(
            compareByDescending<Song> { it.playCount }.then(titleComparator),
        )
        LibrarySongSort.RECENTLY_ADDED -> songs.sortedWith(
            compareByDescending<Song> { it.createdAt ?: Long.MIN_VALUE }.then(titleComparator),
        )
    }
    if (sort != LibrarySongSort.TITLE) {
        return IndexedLibrarySongs(songs = sortedSongs, anchors = emptyList())
    }
    val anchors = buildList {
        var previousBucket = -1
        sortedSongs.forEachIndexed { index, song ->
            val bucket = alphabet.getBucketIndex(song.title)
            if (bucket != previousBucket) {
                val label = alphabet.getBucket(bucket)?.label.orEmpty().ifBlank { "#" }
                add(LibrarySongIndexAnchor(label = label, songIndex = index))
                previousBucket = bucket
            }
        }
    }
    return IndexedLibrarySongs(songs = sortedSongs, anchors = anchors)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MusicSongRow(
    song: Song,
    viewModel: MusicViewModel,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean? = null,
    enabled: Boolean = true,
    showTrackNumber: Boolean = false,
    recentlyAdded: Boolean = false,
    actions: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(enabled = enabled, onClick = onClick,
                onLongClick = if (selected == null) onLongClick else null,
                onLongClickLabel = stringResource(R.string.batch_long_press))
            .semantics { if (selected != null) { this.selected = selected; role = Role.Checkbox } }
            .padding(start = 20.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            selected != null -> Checkbox(checked = selected, onCheckedChange = null, enabled = enabled,
                modifier = Modifier.size(50.dp))
            showTrackNumber -> Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                Text(song.trackNumber?.toString() ?: "♪", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> CoverArt(
                id = song.displayCoverArtId(),
                description = song.title,
                viewModel = viewModel,
                modifier = Modifier.size(50.dp),
                fallbackSeed = song.id,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    song.title,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                )
                if (recentlyAdded) RecentlyAddedSongBadge()
            }
            val subtitle = listOfNotNull(song.displayArtistName(), song.displayAlbumName()).joinToString(" · ")
            if (subtitle.isNotEmpty() || !song.suffix.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                if (subtitle.isNotEmpty()) Text(
                    subtitle,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                song.suffix?.takeIf(String::isNotBlank)?.let { SongFormatBadge(it) }
            }
        }
        if (selected == null) actions()
    }
    HorizontalDivider(modifier = Modifier.padding(start = 82.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun FolderBrowser(
    state: FolderUiState,
    viewModel: MusicViewModel,
    onPlay: (List<Song>, Int) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize()) {
        if (state.path.isNotEmpty()) {
            item {
                TextButton(onClick = viewModel::folderBack) {
                    Text(stringResource(R.string.folder_back_path, state.path.joinToString(" / ") { it.name }))
                }
            }
        }
        if (state.loading) item { LoadingBlock() }
        if (state.physicalBrowseUnsupported) {
            item {
                EmptyBlock(
                    text = stringResource(R.string.folder_browse_unsupported),
                    action = stringResource(R.string.folder_back_to_roots),
                    onAction = viewModel::folderBack,
                )
            }
        } else {
            state.errorMessage?.let { item { EmptyBlock(it) } }
        }
        val folders = if (state.path.isEmpty()) state.roots else state.folders
        if (!state.loading && !state.physicalBrowseUnsupported && state.errorMessage == null &&
            folders.isEmpty() && state.songs.isEmpty()
        ) {
            item {
                EmptyBlock(
                    text = stringResource(R.string.empty_folders),
                    action = stringResource(R.string.refresh),
                    onAction = viewModel::refresh,
                )
            }
        }
        items(folders, key = { "folder-${it.id}" }) { folder ->
            ListItem(
                headlineContent = { Text(folder.name) },
                leadingContent = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                trailingContent = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                modifier = Modifier.clickable { viewModel.openFolder(folder) },
            )
            HorizontalDivider()
        }
        items(state.songs, key = { "folder-song-${it.id}" }) { song ->
            SongRow(
                song = song,
                onClick = { onPlay(state.songs, state.songs.indexOf(song)) },
                onFavorite = { viewModel.toggleSongFavorite(song) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlbumDetailScreen(
    selection: SongBatchSelection,
    state: DetailUiState,
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onDownload: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onShare: (ShareTarget) -> Unit = {},
) {
    val recentSongIds = recentlyAddedSongIds(state.songs)
    val batchHint = stringResource(R.string.batch_long_press)
    LaunchedEffect(state.songs.isNotEmpty()) { if (state.songs.isNotEmpty()) viewModel.showSongBatchHint(batchHint) }
    val selectableIds = remember(state.songs) { state.songs.map(Song::id).toSet() }
    LaunchedEffect(selectableIds) { selection.retain(selectableIds) }
    DetailScaffold(title = "", onBack = onBack,
        selectionHeader = if (selection.active) ({ SongSelectionHeader(selection, selectableIds) }) else null,
        actions = {
            state.album?.let { album ->
                IconButton(onClick = { onShare(ShareTarget(ShareKind.ALBUM, album.id, album.name,
                    album.artistName, album.coverArtId, album.songCount)) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "分享专辑")
                }
            }
        },
    ) {
        if (state.isLoading) {
            item { LoadingBlock() }
        } else {
            state.album?.let { album ->
                item {
                    DetailHeader(
                        album.name,
                        album.artistName,
                        album.coverArtId,
                        viewModel,
                        fallbackSeed = album.id,
                        favorite = album.starredAt != null,
                        onFavorite = if (selection.active) null else ({ viewModel.toggleAlbumFavorite(album) }),
                    )
                    if (!selection.active) DetailActions(
                        onPlay = { onPlay(state.songs, 0) },
                        onDownload = { onDownload(state.songs) },
                    )
                }
            }
            state.errorMessage?.let { message -> item { EmptyBlock(message) } }
            items(state.songs, key = { it.id }) { song ->
                MusicSongRow(
                    song = song,
                    viewModel = viewModel,
                    showTrackNumber = true,
                    recentlyAdded = song.id in recentSongIds,
                    selected = if (selection.active) song.id in selection.ids else null,
                    enabled = !selection.busy,
                    onLongClick = { selection.start(song.id) },
                    onClick = {
                        if (selection.active) selection.toggle(song.id) else onPlay(state.songs, state.songs.indexOf(song))
                    },
                    actions = {
                        SongActionsMenu(
                            song = song,
                            playlists = playlists,
                            viewModel = viewModel,
                            onToggleLike = { viewModel.toggleSongFavorite(song) },
                            onPlayNext = { onPlayNext(song) },
                            onDownload = { onDownload(listOf(song)) },
                            onShare = { onShare(song.shareTarget()) },
                            onAddToPlaylist = { playlistId ->
                                viewModel.addPlaylistSong(playlistId, song.id)
                            },
                        )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArtistDetailScreen(
    selection: SongBatchSelection,
    state: DetailUiState,
    albums: List<Album>,
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    onAlbum: (String) -> Unit,
    onBack: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onDownload: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onShare: (Song) -> Unit,
) {
    val batchHint = stringResource(R.string.batch_long_press)
    LaunchedEffect(state.songs.isNotEmpty()) { if (state.songs.isNotEmpty()) viewModel.showSongBatchHint(batchHint) }
    val selectableIds = remember(state.songs) { state.songs.map(Song::id).toSet() }
    LaunchedEffect(selectableIds) { selection.retain(selectableIds) }
    DetailScaffold(title = "", onBack = onBack,
        selectionHeader = if (selection.active) ({ SongSelectionHeader(selection, selectableIds) }) else null,
    ) {
        if (state.isLoading) item { LoadingBlock() } else {
            state.artist?.let { artist ->
                item {
                    DetailHeader(
                        artist.name,
                        stringResource(R.string.album_count, artist.albumCount),
                        artist.coverArtId,
                        viewModel,
                        favorite = artist.starredAt != null,
                        onFavorite = if (selection.active) null else ({ viewModel.toggleArtistFavorite(artist) }),
                    )
                }
            }
            state.errorMessage?.let { message -> item { EmptyBlock(message) } }
            if (state.songs.isNotEmpty()) {
                item {
                    SectionTitle(stringResource(R.string.popular_songs))
                    if (!selection.active) DetailActions(
                        onPlay = { onPlay(state.songs, 0) },
                        onDownload = { onDownload(state.songs) },
                    )
                }
                items(state.songs, key = { "artist-song-${it.id}" }) { song ->
                    MusicSongRow(
                        song = song,
                        viewModel = viewModel,
                        selected = if (selection.active) song.id in selection.ids else null,
                        enabled = !selection.busy,
                        onLongClick = { selection.start(song.id) },
                        onClick = {
                            if (selection.active) selection.toggle(song.id) else onPlay(state.songs, state.songs.indexOf(song))
                        },
                        actions = {
                            SongActionsMenu(
                                song = song,
                                playlists = playlists,
                                viewModel = viewModel,
                                onToggleLike = { viewModel.toggleSongFavorite(song) },
                                onPlayNext = { onPlayNext(song) },
                                onDownload = { onDownload(listOf(song)) },
                                onShare = { onShare(song) },
                                onAddToPlaylist = { playlistId ->
                                    viewModel.addPlaylistSong(playlistId, song.id)
                                },
                            )
                        },
                    )
                }
                if (!selection.active) item { SectionTitle(stringResource(R.string.albums)) }
            }
            if (!selection.active) items(albums, key = { it.id }) { AlbumListRow(it, viewModel, onAlbum) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaylistDetailScreen(
    state: DetailUiState,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onDownload: (List<Song>) -> Unit,
    allSongs: List<Song>,
    onShare: (ShareTarget) -> Unit = {},
    onRename: (String, String) -> Unit,
    onRemoveSongs: (String, List<Int>) -> Unit,
    onDelete: (String, () -> Unit) -> Unit,
    playlists: List<Playlist>,
    onPlayNext: (Song) -> Unit,
) {
    val playlistId = state.playlist?.id.orEmpty()
    val sortFlow = remember(viewModel, playlistId) { viewModel.playlistSort(playlistId) }
    val savedSort by androidx.compose.runtime.key(viewModel, playlistId) {
        sortFlow.collectAsStateWithLifecycle(initialValue = null)
    }
    var pendingSort by remember(playlistId) { mutableStateOf<com.cleartune.app.library.PlaylistSort?>(null) }
    LaunchedEffect(savedSort) { if (savedSort == pendingSort) pendingSort = null }
    val sort = pendingSort ?: savedSort ?: com.cleartune.app.library.PlaylistSort()
    val sortedEntries = remember(state.songs, state.playlistAddedAt, sort) {
        com.cleartune.app.library.sortedPlaylistEntries(state.songs, state.playlistAddedAt, sort)
    }
    val sortedSongs = remember(sortedEntries) { sortedEntries.map { it.value } }
    var showRename by remember { mutableStateOf(false) }
    var showAdd by rememberSaveable(state.playlist?.id) { mutableStateOf(false) }
    var isSelecting by remember(state.playlist?.id) { mutableStateOf(false) }
    var selectedIndexes by remember(state.playlist?.id) { mutableStateOf(emptySet<Int>()) }
    LaunchedEffect(state.songs.map { it.id }) { selectedIndexes = emptySet() }
    var showRemoveSelectedConfirmation by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showMoreActions by remember { mutableStateOf(false) }
    var newName by remember(state.playlist?.id) { mutableStateOf(state.playlist?.name.orEmpty()) }
    BackHandler(enabled = isSelecting) {
        isSelecting = false
        selectedIndexes = emptySet()
    }
    DetailScaffold(
        title = if (isSelecting) {
            stringResource(R.string.selected_songs_count, selectedIndexes.size)
        } else {
            state.playlist?.name.orEmpty()
        },
        onBack = {
            if (isSelecting) {
                isSelecting = false
                selectedIndexes = emptySet()
            } else {
                onBack()
            }
        },
        actions = {
            if (!isSelecting) state.playlist?.let { playlist ->
                IconButton(onClick = { onShare(ShareTarget(ShareKind.PLAYLIST, playlist.id,
                    playlist.name, "${playlist.songCount} 首歌曲", playlist.coverArtId, playlist.songCount)) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "分享歌单")
                }
            }
        },
        bottomBar = {
            if (isSelecting) {
                PlaylistSelectionBar(
                    allSelected = selectedIndexes.size == state.songs.size && state.songs.isNotEmpty(),
                    removeEnabled = selectedIndexes.isNotEmpty(),
                    onSelectAll = {
                        selectedIndexes = if (selectedIndexes.size == state.songs.size) {
                            emptySet()
                        } else {
                            state.songs.indices.toSet()
                        }
                    },
                    onRemove = { showRemoveSelectedConfirmation = true },
                )
            }
        },
    ) {
        if (state.isLoading) item { LoadingBlock() } else {
            state.playlist?.let { playlist ->
                item {
                    DetailHeader(
                        playlist.name,
                        stringResource(R.string.song_count, playlist.songCount),
                        playlist.coverArtId,
                        viewModel,
                        previewSize = 192,
                    )
                    if (!isSelecting) {
                        PlaylistDetailActions(
                            hasSongs = state.songs.isNotEmpty() && savedSort != null,
                            onPlay = { onPlay(sortedSongs, 0) },
                            onDownload = { onDownload(sortedSongs) },
                            sort = sort,
                            onSortChange = { pendingSort = it; viewModel.setPlaylistSort(playlistId, it) },
                            onAdd = {
                                viewModel.resetPlaylistSongAddState()
                                showAdd = true
                            },
                            moreExpanded = showMoreActions,
                            onMoreExpandedChange = { showMoreActions = it },
                            onManage = {
                                showMoreActions = false
                                isSelecting = true
                                selectedIndexes = emptySet()
                            },
                            onRename = {
                                showMoreActions = false
                                showRename = true
                            },
                            onDelete = {
                                showMoreActions = false
                                showDeleteConfirmation = true
                            },
                        )
                    }
                }
            }
            state.errorMessage?.let { message -> item { EmptyBlock(message) } }
            if (savedSort == null) item { LoadingBlock() }
            itemsIndexed(if (savedSort == null) emptyList() else sortedEntries,
                key = { _, entry -> "${entry.value.id}-${entry.index}" }) { displayIndex, entry ->
                val index = entry.index
                val song = entry.value
                val isSelected = index in selectedIndexes
                MusicSongRow(
                    song = song,
                    viewModel = viewModel,
                    selected = if (isSelecting) isSelected else null,
                    onClick = {
                        if (isSelecting) {
                            selectedIndexes = if (isSelected) selectedIndexes - index else selectedIndexes + index
                        } else {
                            onPlay(sortedSongs, displayIndex)
                        }
                    },
                    onLongClick = if (isSelecting) null else ({
                        isSelecting = true
                        selectedIndexes = setOf(index)
                    }),
                    actions = {
                        SongActionsMenu(
                            song = song,
                            playlists = playlists,
                            viewModel = viewModel,
                            onToggleLike = { viewModel.toggleSongFavorite(song) },
                            onAddToPlaylist = { playlistId -> viewModel.addPlaylistSong(playlistId, song.id) },
                            showAddToPlaylist = false,
                            onPlayNext = { onPlayNext(song) },
                            onDownload = { onDownload(listOf(song)) },
                            onShare = { onShare(song.shareTarget()) },
                        )
                    },
                )
            }
        }
    }
    val playlist = state.playlist
    if (showRename && playlist != null) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(stringResource(R.string.rename_playlist)) },
            text = {
                OutlinedTextField(
                    newName,
                    { newName = it },
                    label = { Text(stringResource(R.string.new_name)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onRename(playlist.id, newName); showRename = false },
                    enabled = newName.isNotBlank(),
                ) { Text(stringResource(R.string.save_action)) }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (showAdd && playlist != null) {
        PlaylistSongPicker(
            playlist = playlist,
            songs = allSongs,
            existingSongs = state.songs,
            viewModel = viewModel,
            onDismiss = {
                showAdd = false
                viewModel.resetPlaylistSongAddState()
            },
        )
    }
    if (showRemoveSelectedConfirmation && playlist != null) {
        AlertDialog(
            onDismissRequest = { showRemoveSelectedConfirmation = false },
            title = { Text(stringResource(R.string.remove_selected_songs_question)) },
            text = { Text(stringResource(R.string.remove_selected_songs_explanation, selectedIndexes.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveSongs(playlist.id, selectedIndexes.toList())
                        showRemoveSelectedConfirmation = false
                        isSelecting = false
                        selectedIndexes = emptySet()
                    },
                ) {
                    Text(stringResource(R.string.remove_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveSelectedConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
    if (showDeleteConfirmation && playlist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.delete_playlist_question)) },
            text = { Text(stringResource(R.string.delete_playlist_explanation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDelete(playlist.id, onBack)
                    },
                ) {
                    Text(
                        stringResource(R.string.delete_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscoveryScreen(
    onCharts: () -> Unit,
    shelves: List<RecommendationShelf>,
    viewModel: MusicViewModel,
    onRefresh: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShelf: (String) -> Unit,
    onBack: () -> Unit,
) {
    val byId = shelves.associateBy(RecommendationShelf::id)
    val favorites = byId["from-favorites"]
    val taste = byId["new-taste"]
    val longAbsent = byId["long-absent"]
    Scaffold(
        topBar = {
            ClearTuneTopAppBar(
                title = stringResource(R.string.discover_music),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.change_batch))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ChartTabs(false, onCharts) }
            item {
                Text(
                    text = stringResource(R.string.discover_page_subtitle),
                    modifier = Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (shelves.isEmpty()) {
                item {
                    ClearTuneEmptyState(
                        title = stringResource(R.string.discover_music),
                        description = stringResource(R.string.discovery_empty),
                        icon = Icons.Rounded.Explore,
                    )
                }
            }
            favorites?.let { shelf ->
                item(key = shelf.id) {
                    DiscoveryFavoriteHero(shelf, viewModel,
                        onOpen = { onShelf(shelf.id) },
                        onPlay = { index -> onPlay(shelf.songs, index) })
                }
            }
            taste?.let { shelf ->
                item(key = shelf.id) {
                    DiscoveryTasteSection(shelf, viewModel,
                        onOpen = { onShelf(shelf.id) },
                        onPlay = { index -> onPlay(shelf.songs, index) })
                }
            }
            longAbsent?.let { shelf ->
                item(key = shelf.id) {
                    DiscoveryLongAbsentSection(shelf, viewModel,
                        onOpen = { onShelf(shelf.id) },
                        onPlay = { index -> onPlay(shelf.songs, index) })
                }
            }
        }
    }
}

@Composable
private fun DiscoveryFavoriteHero(
    shelf: RecommendationShelf,
    viewModel: MusicViewModel,
    onOpen: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    val hasSongs = shelf.songs.isNotEmpty()
    ClearTuneGradientHeader(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                shelf.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
            )
            if (hasSongs) {
                TextButton(
                    onClick = onOpen,
                    modifier = Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                    Text(stringResource(R.string.view_all))
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (hasSongs) shelf.reason else stringResource(R.string.discover_favorites_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasSongs) {
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.recommendation_song_count, shelf.songs.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { onPlay(0) },
                        modifier = Modifier.height(40.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.discover_play_group))
                    }
                }
            }
            if (hasSongs) {
                Box(Modifier.size(width = 108.dp, height = 104.dp)) {
                    RecommendationCoverCell(shelf.songs.getOrNull(1), viewModel,
                        Modifier.offset(x = 24.dp, y = 2.dp).size(80.dp)
                            .graphicsLayer { rotationZ = 8f })
                    RecommendationCoverCell(shelf.songs.firstOrNull(), viewModel,
                        Modifier.offset(y = 14.dp).size(84.dp))
                }
            } else {
                Box(
                    modifier = Modifier.size(80.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
                            RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Explore,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        if (hasSongs) {
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
            shelf.songs.take(2).forEachIndexed { index, song ->
                DiscoverySongPreview(song, viewModel, compact = true,
                    onClick = { onPlay(index) })
            }
        }
    }
}

@Composable
private fun DiscoveryTasteSection(
    shelf: RecommendationShelf,
    viewModel: MusicViewModel,
    onOpen: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DiscoverySectionHeading(shelf.title, onOpen, shelf.songs.isNotEmpty())
        Text(stringResource(R.string.discover_taste_subtitle),
            modifier = Modifier.padding(horizontal = 20.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (shelf.songs.isEmpty()) {
            DiscoveryInlineEmpty(stringResource(R.string.discover_taste_empty))
        } else if (shelf.songs.size == 2) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                shelf.songs.forEachIndexed { index, song ->
                    Row(
                        modifier = Modifier.weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { onPlay(index) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(62.dp)) {
                            RecommendationCoverCell(song, viewModel, Modifier.fillMaxSize())
                            Box(Modifier.align(Alignment.BottomEnd).padding(5.dp).size(22.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(song.title, style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(song.displayArtistName().orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        } else {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(shelf.songs, key = { _, song -> song.id }) { index, song ->
                    Column(Modifier.width(105.dp).clickable { onPlay(index) }) {
                        Box(Modifier.size(105.dp)) {
                            RecommendationCoverCell(song, viewModel, Modifier.fillMaxSize())
                            Box(Modifier.align(Alignment.BottomEnd).padding(7.dp).size(28.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(song.title, style = MaterialTheme.typography.titleMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.displayArtistName().orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryLongAbsentSection(
    shelf: RecommendationShelf,
    viewModel: MusicViewModel,
    onOpen: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DiscoverySectionHeading(shelf.title, onOpen, shelf.songs.isNotEmpty())
        Text(stringResource(R.string.discover_long_absent_subtitle),
            modifier = Modifier.padding(horizontal = 20.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (shelf.songs.isEmpty()) {
            DiscoveryInlineEmpty(stringResource(R.string.discover_long_absent_empty))
        } else {
            shelf.songs.take(3).forEachIndexed { index, song ->
                val days = song.lastPlayedAt?.let { ((System.currentTimeMillis() - it) / 86_400_000L).coerceAtLeast(0) }
                val subtitle = listOfNotNull(song.displayArtistName(),
                    days?.let { stringResource(R.string.discover_last_played_days, it) }).joinToString(" · ")
                DiscoverySongPreview(song, viewModel, subtitle,
                    modifier = Modifier.padding(horizontal = 20.dp),
                    onClick = { onPlay(index) })
            }
        }
    }
}

@Composable
private fun DiscoverySectionHeading(title: String, onOpen: () -> Unit, showAction: Boolean) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge)
        if (showAction) {
            TextButton(
                onClick = onOpen,
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
            ) {
                Text(stringResource(R.string.view_all))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null,
                    modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun DiscoveryInlineEmpty(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DiscoverySongPreview(
    song: Song,
    viewModel: MusicViewModel,
    subtitle: String = song.displayArtistName().orEmpty(),
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val coverSize = if (compact) 38.dp else 42.dp
    val verticalPadding = if (compact) 2.dp else 4.dp
    Row(modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick).padding(vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically) {
        RecommendationCoverCell(song, viewModel, Modifier.size(coverSize))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, style = if (compact) MaterialTheme.typography.bodyLarge
                else MaterialTheme.typography.titleMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.PlayArrow, contentDescription = null,
            modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecommendationShelfScreen(
    shelf: RecommendationShelf?,
    viewModel: MusicViewModel,
    onRefresh: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onFavorite: (Song) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            ClearTuneTopAppBar(
                title = shelf?.title ?: stringResource(R.string.discover_music),
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (shelf == null) {
                item {
                    ClearTuneEmptyState(
                        title = stringResource(R.string.discover_music),
                        description = stringResource(R.string.discovery_empty),
                        icon = Icons.Rounded.Explore,
                    )
                }
            } else {
                item {
                    ClearTuneGradientHeader(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        contentPadding = PaddingValues(18.dp),
                    ) {
                        RecommendationCoverPair(songs = shelf.songs, viewModel = viewModel)
                        Text(shelf.title, style = MaterialTheme.typography.headlineSmall)
                        Text(shelf.reason, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            stringResource(R.string.recommendation_song_count, shelf.songs.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = { if (shelf.songs.isNotEmpty()) onPlay(shelf.songs, 0) },
                            enabled = shelf.songs.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.play_all))
                        }
                        OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.change_batch))
                        }
                    }
                }
                items(shelf.songs, key = Song::id) { song ->
                    SongRow(
                        song = song,
                        onClick = { onPlay(shelf.songs, shelf.songs.indexOf(song)) },
                        onFavorite = { onFavorite(song) },
                        showTrackNumber = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSongShelf(
    songs: List<Song>,
    viewModel: MusicViewModel,
    onPlay: (List<Song>, Int) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(songs, key = { it.id }) { song ->
            ElevatedCard(
                onClick = { onPlay(songs, songs.indexOf(song)) },
                modifier = Modifier.size(width = 276.dp, height = 86.dp),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverArt(song.displayCoverArtId(), song.title, viewModel, Modifier.size(66.dp), fallbackSeed = song.id)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            song.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium,
                        )
                        song.displayArtistName()?.let {
                            Text(
                                it,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        song.displayAlbumName()?.let {
                            Text(
                                it,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    selectionHeader: (@Composable () -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            if (selectionHeader != null) Column(Modifier.statusBarsPadding()) { selectionHeader() } else ClearTuneTopAppBar(
                title = title,
                onBack = onBack,
                actions = actions,
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
            content = content,
        )
    }
}

@Composable
internal fun DetailHeader(
    title: String,
    subtitle: String,
    coverArtId: String?,
    viewModel: MusicViewModel,
    fallbackSeed: String = title,
    favorite: Boolean = false,
    onFavorite: (() -> Unit)? = null,
    onEditTitle: (() -> Unit)? = null,
    previewSize: Int? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CoverArt(
                id = coverArtId,
                description = title,
                viewModel = viewModel,
                modifier = Modifier.size(220.dp),
                fallbackSeed = fallbackSeed,
                requestSize = 768,
                previewSize = previewSize,
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            onEditTitle?.let {
                FilledTonalIconButton(onClick = it) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename_playlist))
                }
            }
            onFavorite?.let {
                FilledTonalIconButton(onClick = it) {
                    Icon(
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(
                            if (favorite) R.string.unfavorite_action else R.string.favorite_action,
                        ),
                        tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DetailActions(onPlay: () -> Unit, onDownload: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(onClick = onPlay, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.play_all)) }
        OutlinedButton(onClick = onDownload, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.download_action))
        }
    }
}

@Composable
internal fun PlaylistDetailActions(
    hasSongs: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    sort: PlaylistSort,
    onSortChange: (PlaylistSort) -> Unit,
    onAdd: () -> Unit,
    moreExpanded: Boolean,
    onMoreExpandedChange: (Boolean) -> Unit,
    onManage: () -> Unit,
    onRename: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    favorites: Boolean = false,
) {
    var sortExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Button(
            onClick = onPlay,
            enabled = hasSongs,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.play_all), maxLines = 1)
        }
        Box {
            PlaylistCompactAction(
                icon = Icons.AutoMirrored.Rounded.Sort,
                label = "排序",
                enabled = hasSongs,
                onClick = { sortExpanded = true },
            )
            PlaylistSortMenu(sortExpanded, sort, onSortChange, { sortExpanded = false }, favorites)
        }
        PlaylistCompactAction(
            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
            label = stringResource(R.string.add_short),
            onClick = onAdd,
        )
        Box {
            PlaylistCompactAction(
                icon = Icons.Rounded.MoreVert,
                label = stringResource(R.string.more_short),
                onClick = { onMoreExpandedChange(true) },
            )
            DropdownMenu(
                expanded = moreExpanded,
                onDismissRequest = { onMoreExpandedChange(false) },
            ) {
                DropdownMenuItem(
                    text = { Text("下载全部") },
                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    enabled = hasSongs,
                    onClick = { onMoreExpandedChange(false); onDownload() },
                )
                if (hasSongs) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.manage_playlist_songs)) },
                        leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null) },
                        onClick = onManage,
                    )
                }
                if (onRename != null) DropdownMenuItem(
                    text = { Text(stringResource(R.string.rename_playlist)) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = onRename,
                )
                if (onDelete != null) DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(R.string.delete_playlist),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    onClick = onDelete,
                )
            }
        }
    }
}

@Composable
private fun PlaylistCompactAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilledTonalIconButton(onClick = onClick, enabled = enabled) {
            Icon(icon, contentDescription = label)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            maxLines = 1,
        )
    }
}

@Composable
internal fun PlaylistSelectionBar(
    allSelected: Boolean,
    removeEnabled: Boolean,
    onSelectAll: () -> Unit,
    onRemove: () -> Unit,
    removeLabel: String? = null,
) {
    Surface(tonalElevation = 3.dp, shadowElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onSelectAll) {
                Text(stringResource(if (allSelected) R.string.clear_selection else R.string.select_all))
            }
            FilledTonalButton(
                onClick = onRemove,
                enabled = removeEnabled,
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(removeLabel ?: stringResource(R.string.remove_from_playlist))
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp),
    )
}

@Composable
private fun HomeSectionHeader(title: String, subtitle: String? = null) {
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AlbumShelf(
    albums: List<Album>,
    viewModel: MusicViewModel,
    onAlbum: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(albums, key = { it.id }) { album ->
            val interactionSource = remember(album.id) { MutableInteractionSource() }
            val pressScale = rememberHomePressScale(interactionSource)
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .graphicsLayer {
                        scaleX = pressScale.value
                        scaleY = pressScale.value
                    }
                    .clickable(interactionSource = interactionSource, indication = LocalIndication.current) {
                        onAlbum(album.id)
                    },
            ) {
                CoverArt(
                    album.coverArtId,
                    album.name,
                    viewModel,
                    Modifier.size(96.dp),
                    fallbackSeed = album.id,
                    requestSize = 512,
                )
                Spacer(Modifier.height(9.dp))
                Text(album.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                Text(
                    album.artistName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlaylistShelf(
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    onPlaylist: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (playlists.isEmpty()) {
            item("empty-playlists") {
                ElevatedCard(modifier = Modifier.size(width = 158.dp, height = 196.dp)) {
                    Column(Modifier.padding(8.dp)) {
                        PlaylistCover(null, stringResource(R.string.playlists), viewModel, Modifier.size(142.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.empty_playlists),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(playlists, key = { it.id }) { playlist ->
                ElevatedCard(
                    onClick = { onPlaylist(playlist.id) },
                    modifier = Modifier.size(width = 158.dp, height = 210.dp),
                ) {
                    Column(Modifier.padding(8.dp)) {
                        PlaylistCover(playlist.coverArtId, playlist.name, viewModel, Modifier.size(142.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            playlist.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            stringResource(R.string.song_count, playlist.songCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumListRow(album: Album, viewModel: MusicViewModel, onClick: (String) -> Unit) {
    MediaRow(
        title = album.name,
        subtitle = album.artistName,
        coverArtId = album.coverArtId,
        viewModel = viewModel,
        onClick = { onClick(album.id) },
    )
}

@Composable
private fun AlbumGridCard(
    album: Album,
    viewModel: MusicViewModel,
    onClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(album.id) },
    ) {
        CoverArt(
            id = album.coverArtId,
            description = album.name,
            viewModel = viewModel,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            fallbackSeed = album.id,
            requestSize = 512,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            album.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            album.artistName,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ArtistRow(artist: Artist, viewModel: MusicViewModel, onClick: (String) -> Unit) {
    MediaRow(
        title = artist.name,
        subtitle = stringResource(R.string.album_count, artist.albumCount),
        coverArtId = artist.coverArtId,
        viewModel = viewModel,
        onClick = { onClick(artist.id) },
    )
}

@Composable
private fun PlaylistRow(playlist: Playlist, viewModel: MusicViewModel, onClick: (String) -> Unit, isShared: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(playlist.id) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp)) {
            PlaylistCover(playlist.coverArtId, playlist.name, viewModel, Modifier.fillMaxSize())
            if (isShared) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).size(18.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.shared_playlist_badge, playlist.owner.orEmpty()),
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(playlist.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(R.string.song_count, playlist.songCount),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SongRow(
    song: Song,
    onClick: () -> Unit,
    onFavorite: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    trailingText: String? = null,
    onTrailing: (() -> Unit)? = null,
    showTrackNumber: Boolean = true,
    useTrackNumberPlaceholder: Boolean = false,
    showFileType: Boolean = false,
    showDuration: Boolean = true,
    recentlyAdded: Boolean = false,
    selected: Boolean? = null,
    enabled: Boolean = true,
    leadingArtwork: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val fileType = song.suffix
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(enabled = enabled, onClick = onClick,
                onLongClick = if (selected == null) onLongClick else null,
                onLongClickLabel = stringResource(R.string.batch_long_press))
            .semantics { if (selected != null) { this.selected = selected; role = Role.Checkbox } }
            .padding(horizontal = 20.dp, vertical = if (leadingArtwork != null) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected != null) {
            Checkbox(checked = selected, onCheckedChange = null, enabled = enabled, modifier = Modifier.size(32.dp))
        } else if (leadingArtwork != null) {
            Box(Modifier.size(48.dp)) { leadingArtwork() }
            Spacer(Modifier.width(12.dp))
        } else if (showTrackNumber) {
            Text(
                text = if (useTrackNumberPlaceholder) "♪" else song.trackNumber?.toString() ?: "♪",
                modifier = Modifier.size(32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    song.title,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                )
                if (recentlyAdded) RecentlyAddedSongBadge()
            }
            val subtitle = listOfNotNull(song.displayArtistName(), song.displayAlbumName()).joinToString(" · ")
            if (subtitle.isNotEmpty() || showFileType && !fileType.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                if (subtitle.isNotEmpty()) Text(
                    subtitle,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (showFileType && !fileType.isNullOrBlank()) {
                    SongFormatBadge(fileType)
                }
            }
        }
        if (showDuration) {
            Text(formatDuration(song.durationSeconds), style = MaterialTheme.typography.bodySmall)
        }
        onFavorite?.takeIf { selected == null }?.let {
            val isLiked = song.starredAt != null
            IconButton(onClick = it) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(if (isLiked) R.string.unlike_song else R.string.like_song),
                    tint = if (isLiked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        if (selected == null && trailingText != null && onTrailing != null) {
            TextButton(onClick = onTrailing) { Text(trailingText) }
        }
        if (selected == null) trailingContent?.invoke(this)
    }
    HorizontalDivider(modifier = Modifier.padding(start = when {
        selected != null -> 52.dp
        leadingArtwork != null -> 80.dp
        showTrackNumber -> 52.dp
        else -> 20.dp
    }))
}

@Composable
private fun SongListCover(song: Song, viewModel: MusicViewModel) {
    CoverArt(
        id = song.displayCoverArtId(),
        description = stringResource(R.string.song_album_cover, song.title),
        viewModel = viewModel,
        modifier = Modifier.fillMaxSize(),
        fallbackSeed = song.albumId ?: song.id,
    )
}

@Composable
private fun RecentlyAddedSongBadge() {
    val description = stringResource(R.string.song_recently_added_description)
    Surface(
        modifier = Modifier.padding(start = 6.dp, end = 4.dp)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = stringResource(R.string.song_recently_added),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

@Composable
private fun SongFormatBadge(format: String) {
    Surface(
        modifier = Modifier.padding(start = 6.dp, end = 5.dp),
        shape = RoundedCornerShape(5.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            text = format.uppercase(),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun SongActionsMenu(
    song: Song,
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    onAddToPlaylist: (String) -> Unit,
    onToggleLike: () -> Unit,
    onPlayNext: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    showAddToPlaylist: Boolean = true,
) {
    val musicTagActions = com.cleartune.app.metadata.LocalMusicTagActions.current
    var expanded by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    val isLiked = song.starredAt != null

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_actions))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (showAddToPlaylist) DropdownMenuItem(
                text = { Text(stringResource(R.string.add_to_playlist)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                onClick = {
                    expanded = false
                    showPlaylistPicker = true
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (isLiked) R.string.unlike_song else R.string.like_song)) },
                leadingIcon = {
                    Icon(
                        if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                    )
                },
                onClick = {
                    expanded = false
                    onToggleLike()
                },
            )
            if (LocalNextSongQueue.current == song.queueForActions && song.queueForActions != null) DropdownMenuItem(
                text = { Text(stringResource(R.string.play_next)) },
                leadingIcon = { Icon(Icons.Rounded.SkipNext, contentDescription = null) },
                onClick = {
                    expanded = false
                    onPlayNext()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.download_action)) },
                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                onClick = {
                    expanded = false
                    onDownload()
                },
            )
            DropdownMenuItem(
                text = { Text("分享歌曲") },
                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                onClick = { expanded = false; onShare() },
            )
            DropdownMenuItem(
                text = { Text("音乐标签") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null) },
                onClick = { expanded = false; musicTagActions.open(song) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.song_details)) },
                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                onClick = {
                    expanded = false
                    showDetails = true
                },
            )
        }
    }

    if (showPlaylistPicker) {
        PlaylistPickerDialog(
            playlists = playlists,
            viewModel = viewModel,
            onSelect = { playlistId ->
                onAddToPlaylist(playlistId)
                showPlaylistPicker = false
            },
            onDismiss = { showPlaylistPicker = false },
        )
    }

    if (showDetails) {
        SongDetailsDialog(song = song, onDismiss = { showDetails = false }) { modifier ->
            CoverArt(
                id = song.displayCoverArtId(), description = song.title, viewModel = viewModel,
                modifier = modifier, fallbackSeed = song.albumId ?: song.id,
            )
        }
    }
}

@Composable
private fun AddToPlaylistAction(
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    onAddToPlaylist: (String) -> Unit,
) {
    var showPlaylistPicker by remember { mutableStateOf(false) }
    IconButton(onClick = { showPlaylistPicker = true }) {
        Icon(
            Icons.AutoMirrored.Rounded.PlaylistAdd,
            contentDescription = stringResource(R.string.add_to_playlist),
        )
    }
    if (showPlaylistPicker) {
        PlaylistPickerDialog(
            playlists = playlists,
            viewModel = viewModel,
            onSelect = { playlistId ->
                onAddToPlaylist(playlistId)
                showPlaylistPicker = false
            },
            onDismiss = { showPlaylistPicker = false },
        )
    }
}

@Composable
internal fun PlaylistPickerDialog(
    playlists: List<Playlist>,
    viewModel: MusicViewModel,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(Unit) { viewModel.refreshPlaylists() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_to_playlist)) },
        text = {
            if (playlists.isEmpty()) {
                Text(stringResource(R.string.empty_playlists))
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(playlists, key = Playlist::id) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(playlist.id) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlaylistCover(
                                id = playlist.coverArtId,
                                description = playlist.name,
                                viewModel = viewModel,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(playlist.name, fontWeight = FontWeight.Medium)
                                Text(
                                    stringResource(R.string.song_count, playlist.songCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun MediaRow(
    title: String,
    subtitle: String,
    coverArtId: String?,
    viewModel: MusicViewModel,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverArt(coverArtId, title, viewModel, Modifier.size(56.dp))
        Spacer(Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider(modifier = Modifier.padding(start = 90.dp))
}

@Composable
internal fun CoverArt(
    id: String?,
    description: String,
    viewModel: MusicViewModel,
    modifier: Modifier = Modifier,
    fallbackSeed: String = description,
    requestSize: Int = 192,
    previewSize: Int? = null,
) {
    if (id?.startsWith("ct-art:https://") == true) {
        AsyncImage(model = id.removePrefix("ct-art:"), contentDescription = description,
            modifier = modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop,
            error = painterResource(clearTuneFallbackCover(fallbackSeed)))
        return
    }
    val displayableId = id.displayableArtworkId()
    val context = LocalPlatformContext.current
    val account = viewModel.artworkAccountKey
    val revision by com.cleartune.app.artwork.ArtworkCache.revision.collectAsStateWithLifecycle()
    var source by remember(account, displayableId, requestSize) { mutableStateOf<Any?>(null) }
    val thumbnailSize = previewSize?.takeIf { it < requestSize }
    var thumbnail by remember(account, displayableId, thumbnailSize) { mutableStateOf<Any?>(null) }
    LaunchedEffect(account, displayableId, thumbnailSize, revision) {
        thumbnail = if (thumbnailSize == null) null else displayableId?.let { coverId ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.cleartune.app.artwork.ArtworkCache.localFile(context, account, coverId)
                    ?: viewModel.coverArtUrl(coverId, thumbnailSize)
            }
        }
    }
    LaunchedEffect(account, displayableId, requestSize, revision) {
        source = displayableId?.let { coverId ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.cleartune.app.artwork.ArtworkCache.localFile(context, account, coverId)
                    ?: viewModel.coverArtUrl(coverId, requestSize)
            }
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .semantics { contentDescription = description },
    ) {
        val fallbackResource = remember(fallbackSeed) { clearTuneFallbackCover(fallbackSeed) }
        val fallbackPainter = painterResource(fallbackResource)
        if (thumbnailSize != null) {
            AsyncImage(
                model = thumbnail?.let {
                    val cacheKey = com.cleartune.app.artwork.artworkCacheKey(account, displayableId!!, thumbnailSize)
                    ImageRequest.Builder(context).data(it).size(thumbnailSize)
                        .memoryCacheKey("$cacheKey:${com.cleartune.app.artwork.ArtworkCache.generation}:${it is java.io.File}")
                        .diskCacheKey(cacheKey).crossfade(false).build()
                },
                placeholder = fallbackPainter,
                error = fallbackPainter,
                fallback = fallbackPainter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        AsyncImage(
            model = source?.let {
                val cacheKey = com.cleartune.app.artwork.artworkCacheKey(account, displayableId!!, requestSize)
                ImageRequest.Builder(context)
                    .data(it)
                    .size(requestSize)
                    .memoryCacheKey("$cacheKey:${com.cleartune.app.artwork.ArtworkCache.generation}:${it is java.io.File}")
                    .diskCacheKey(cacheKey)
                    .crossfade(false)
                    .build()
            },
            // Leave the already loaded thumbnail visible while loading, or if HD fails.
            placeholder = if (thumbnailSize == null) fallbackPainter else null,
            error = if (thumbnailSize == null) fallbackPainter else null,
            fallback = if (thumbnailSize == null) fallbackPainter else null,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = if (requestSize <= 384) FilterQuality.Low else FilterQuality.Medium,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun PlaylistCover(
    id: String?,
    description: String,
    viewModel: MusicViewModel,
    modifier: Modifier = Modifier,
) {
    if (id != null) {
        CoverArt(
            id = id,
            description = description,
            viewModel = viewModel,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .semantics { contentDescription = description },
        ) {
            ClearTuneArtworkPlaceholder(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private val clearTuneFallbackCovers = intArrayOf(
    R.drawable.cleartune_cover_horizon,
    R.drawable.cleartune_cover_orb,
    R.drawable.cleartune_cover_ribbon,
    R.drawable.cleartune_cover_portal,
)

internal fun clearTuneFallbackCover(seed: String): Int =
    clearTuneFallbackCovers[(seed.hashCode() and Int.MAX_VALUE) % clearTuneFallbackCovers.size]

private fun String.knownMetadataOrNull(): String? = trim().takeUnless { value ->
    value.isBlank() ||
        value.contains("unknown", ignoreCase = true) ||
        value.contains("未知", ignoreCase = true) ||
        value.equals("n/a", ignoreCase = true) ||
        value.equals("null", ignoreCase = true)
}

internal fun Song.displayArtistName(): String? = artistName.knownMetadataOrNull()

internal fun Song.displayAlbumName(): String? = albumName.knownMetadataOrNull()

internal fun Song.displayCoverArtId(): String? {
    if (external) return chart?.artwork?.let { "ct-art:$it" }
    val hasUnknownMetadata = displayAlbumName() == null || displayArtistName() == null
    return coverArtId.takeUnless { hasUnknownMetadata }.displayableArtworkId()
}

@Composable
private fun LoadingBlock(text: String? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(12.dp))
        Text(text ?: stringResource(R.string.loading_library))
    }
}

@Composable
private fun EmptyBlock(
    text: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onAction) { Text(action) }
        }
    }
}

private fun formatDuration(seconds: Long): String {
    val minutes = seconds / 60
    val remaining = seconds % 60
    return "%d:%02d".format(minutes, remaining)
}
