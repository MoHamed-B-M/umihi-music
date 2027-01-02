package ca.ilianokokoro.umihi.music.ui.screens.discover

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ca.ilianokokoro.umihi.music.R
import ca.ilianokokoro.umihi.music.core.Constants
import ca.ilianokokoro.umihi.music.core.managers.PlayerManager
import ca.ilianokokoro.umihi.music.models.PlaylistInfo
import ca.ilianokokoro.umihi.music.models.Song
import ca.ilianokokoro.umihi.music.ui.components.ErrorMessage
import ca.ilianokokoro.umihi.music.ui.components.LoadingAnimation
import ca.ilianokokoro.umihi.music.ui.components.LoginBanner
import ca.ilianokokoro.umihi.music.ui.components.ScreenHeader
import ca.ilianokokoro.umihi.music.ui.components.bottomsheet.addtoplaylist.AddToPlaylistBottomSheet
import ca.ilianokokoro.umihi.music.ui.components.discover.DiscoverBigCoverCarousel
import ca.ilianokokoro.umihi.music.ui.components.discover.DiscoverBigCoverGrid
import ca.ilianokokoro.umihi.music.ui.components.discover.DiscoverSectionHeader
import ca.ilianokokoro.umihi.music.ui.components.discover.DiscoverSongGrid
import ca.ilianokokoro.umihi.music.ui.components.materialu.MaterialUButton
import ca.ilianokokoro.umihi.music.ui.components.materialu.MaterialUButtonSize
import ca.ilianokokoro.umihi.music.ui.components.materialu.MaterialUButtonVariant
import ca.ilianokokoro.umihi.music.ui.components.song.SongListItem
import ca.ilianokokoro.umihi.music.ui.icons.settings
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverSectionStyle.BIG_COVER_CAROUSEL
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverSectionStyle.BIG_COVER_GRID
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverSectionStyle.SONG_GRID
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverSectionStyle.SONG_LIST

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DiscoverScreen(
    application: Application,
    onPlaylistPressed: (playlistInfo: PlaylistInfo) -> Unit,
    onLoginPressed: () -> Unit,
    openSettings: () -> Unit,
    discoverViewModel: DiscoverViewModel = viewModel(
        factory = DiscoverViewModel.Factory(application)
    ),
) {
    val uiState = discoverViewModel.uiState.collectAsStateWithLifecycle().value
    val currentSongId by PlayerManager.currentSongId.collectAsStateWithLifecycle()
    var addToPlaylistSong by remember { mutableStateOf<Song?>(null) }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    ScreenHeader(
                        title = stringResource(R.string.discover),
                        showBackButton = false
                    )
                },
                actions = {
                    FilledIconButton(
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shapes = IconButtonDefaults.shapes(),
                        onClick = openSettings
                    ) {
                        Icon(
                            imageVector = settings,
                            contentDescription = null
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets(0.dp),
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when {
                uiState.error != null -> ErrorMessage(
                    ex = uiState.error,
                    onRetry = discoverViewModel::refresh
                )

                uiState.isLoading -> LoadingAnimation()

                else -> DiscoverFeed(
                    paddingValues = paddingValues,
                    uiState = uiState,
                    currentSongId = currentSongId,
                    onPlaylistPressed = onPlaylistPressed,
                    onLoginPressed = onLoginPressed,
                    onChipSelected = discoverViewModel::selectChip,
                    onLoadMore = discoverViewModel::loadMore,
                    onRefresh = discoverViewModel::refresh,
                    onAddToPlaylist = { addToPlaylistSong = it },
                    downloadSong = discoverViewModel::downloadSong,
                    deleteSongDownload = discoverViewModel::deleteSongDownload,
                    playSongs = discoverViewModel::playSongs,
                    shuffleSongs = discoverViewModel::shuffleSongs,
                    playNext = discoverViewModel::playNext,
                    addToQueue = discoverViewModel::addToQueue,
                    startMix = discoverViewModel::startMix,
                )
            }
        }
    }

    addToPlaylistSong?.let { song ->
        AddToPlaylistBottomSheet(
            song = song,
            application = application,
            onClose = { addToPlaylistSong = null }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DiscoverFeed(
    paddingValues: PaddingValues,
    uiState: DiscoverState,
    currentSongId: String?,
    onPlaylistPressed: (PlaylistInfo) -> Unit,
    onLoginPressed: () -> Unit,
    onChipSelected: (DiscoverChip) -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    downloadSong: (Song) -> Unit,
    deleteSongDownload: (Song) -> Unit,
    playSongs: (List<Song>, Int) -> Unit,
    shuffleSongs: (List<Song>) -> Unit,
    playNext: (Song) -> Unit,
    addToQueue: (Song) -> Unit,
    startMix: (Song) -> Unit,
) {
    val pullToRefreshState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        state = pullToRefreshState,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullToRefreshState,
                isRefreshing = uiState.isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = paddingValues.calculateTopPadding())
            )
        },
        onRefresh = onRefresh
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = Constants.Ui.SCROLLABLE_BOTTOM_PADDING,
                start = 8.dp,
                end = 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!uiState.isLoggedIn) {
                item(key = "login_banner") {
                    LoginBanner(onLoginPressed = onLoginPressed)
                }
            }

            if (uiState.chips.isNotEmpty()) {
                item(key = "chips") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        itemsIndexed(items = uiState.chips, key = { index, _ -> "chip_$index" }) { _, chip ->
                            MaterialUButton(
                                text = chip.title,
                                size = MaterialUButtonSize.ExtraSmall,
                                variant = if (uiState.selectedChipId == chip.id) {
                                    MaterialUButtonVariant.Tonal
                                } else {
                                    MaterialUButtonVariant.Outlined
                                },
                                onClick = { onChipSelected(chip) }
                            )
                        }
                    }
                }
            }

            uiState.sections.forEachIndexed { sectionIndex, section ->
                val headerActions = section.songs.isNotEmpty()

                item(key = "header_${section.key}") {
                    DiscoverSectionHeader(
                        title = section.title,
                        onPlayAll = if (headerActions) {
                            { playSongs(section.songs, 0) }
                        } else {
                            null
                        },
                        onShuffle = if (section.songs.size > 1) {
                            { shuffleSongs(section.songs) }
                        } else {
                            null
                        },
                    )
                }

                when (section.style) {
                    SONG_GRID -> item(key = "song_grid_${section.key}") {
                        DiscoverSongGrid(
                            songs = section.songs,
                            onSongClick = { song, index -> playSongs(section.songs, index) },
                        )
                    }

                    BIG_COVER_CAROUSEL -> item(key = "carousel_${section.key}") {
                        DiscoverBigCoverCarousel(
                            items = section.items,
                            onSongClick = { song, _ ->
                                playSongs(section.songs, section.songs.indexOf(song).coerceAtLeast(0))
                            },
                            onPlaylistClick = onPlaylistPressed,
                        )
                    }

                    BIG_COVER_GRID -> item(key = "big_grid_${section.key}") {
                        DiscoverBigCoverGrid(
                            items = section.items,
                            onSongClick = { song, _ ->
                                playSongs(section.songs, section.songs.indexOf(song).coerceAtLeast(0))
                            },
                            onPlaylistClick = onPlaylistPressed,
                        )
                    }

                    SONG_LIST -> itemsIndexed(
                        items = section.songs,
                        key = { index, song -> "song_${section.key}_${index}_${song.entryKey}" }
                    ) { index, song ->
                        SongListItem(
                            song = song,
                            isCurrentSong = song.youtubeId == currentSongId,
                            onPress = { playSongs(section.songs, index) },
                            playNext = { playNext(song) },
                            addToQueue = { addToQueue(song) },
                            download = { downloadSong(song) },
                            deleteDownload = { deleteSongDownload(song) },
                            addToPlaylist = if (uiState.isLoggedIn) {
                                { onAddToPlaylist(song) }
                            } else {
                                null
                            },
                            startMix = { startMix(song) }
                        )
                    }
                }
            }

            if (uiState.continuation != null) {
                item(key = "load_more") {
                    LaunchedEffect(uiState.continuation) {
                        onLoadMore()
                    }
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }
        }
    }
}
