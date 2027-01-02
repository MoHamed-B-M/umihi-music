package ca.ilianokokoro.umihi.music.ui.components.discover

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.ilianokokoro.umihi.music.R
import ca.ilianokokoro.umihi.music.models.PlaylistInfo
import ca.ilianokokoro.umihi.music.models.Song
import ca.ilianokokoro.umihi.music.ui.components.SquareImage
import ca.ilianokokoro.umihi.music.ui.components.playlist.PlaylistCard
import ca.ilianokokoro.umihi.music.ui.icons.play_arrow
import ca.ilianokokoro.umihi.music.ui.icons.shuffle

private val CardSpacing = 12.dp
private val CarouselCoverWidth = 196.dp

@Composable
fun DiscoverSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onPlayAll: (() -> Unit)? = null,
    onShuffle: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onPlayAll != null) {
            DiscoverHeaderButton(
                icon = play_arrow,
                contentDescription = stringResource(R.string.play),
                onClick = onPlayAll,
            )
        }
        if (onShuffle != null) {
            DiscoverHeaderButton(
                icon = shuffle,
                contentDescription = stringResource(R.string.shuffle),
                onClick = onShuffle,
            )
        }
    }
}

@Composable
private fun DiscoverHeaderButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    FilledIconButton(
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shapes = IconButtonDefaults.shapes(),
        onClick = onClick,
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

@Composable
fun DiscoverGridCard(
    item: ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (item) {
        is ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem.SongItem ->
            DiscoverSongCard(song = item.song, onClick = onClick, modifier = modifier)

        is ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem.PlaylistItem ->
            PlaylistCard(
                playlistInfo = item.playlist,
                onClicked = onClick,
                modifier = modifier,
            )
    }
}

@Composable
fun DiscoverSongCard(
    song: Song,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxSize()
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SquareImage(
                uri = song.thumbnailHref,
                contentDescription = song.title,
            )
            Text(
                text = song.title,
                modifier = Modifier.padding(top = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (song.artists.isNotBlank()) {
                Text(
                    text = song.artists,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Horizontally paged multi-row song-cover grid used for Quick picks and Listen again,
 * mirroring Metrolist's HomeGridShelf while keeping Umihi's card styling.
 */
@Composable
fun DiscoverSongGrid(
    songs: List<Song>,
    onSongClick: (Song, Int) -> Unit,
    modifier: Modifier = Modifier,
    rows: Int = 2,
    columns: Int = 3,
) {
    if (songs.isEmpty()) return
    val pageSize = rows * columns
    val pages = songs.chunked(pageSize)
    val listState = rememberLazyListState()

    BoxWithConstraints(modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        val cardWidth = (maxWidth - CardSpacing * (columns - 1)) / columns
        LazyRow(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState),
            horizontalArrangement = Arrangement.spacedBy(CardSpacing),
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) {
            items(count = pages.size, key = { "page_$it" }) { pageIndex ->
                val page = pages[pageIndex]
                Column(verticalArrangement = Arrangement.spacedBy(CardSpacing)) {
                    page.chunked(columns).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(CardSpacing)) {
                            row.forEach { song ->
                                val songIndex = songs.indexOf(song)
                                DiscoverSongCard(
                                    song = song,
                                    onClick = { onSongClick(song, songIndex) },
                                    modifier = Modifier.width(cardWidth),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Expressive big-cover carousel for playlists, albums, and mixed shelves. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DiscoverBigCoverCarousel(
    items: List<ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem>,
    onSongClick: (Song, Int) -> Unit,
    onPlaylistClick: (PlaylistInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val state = rememberCarouselState { items.size }
    HorizontalMultiBrowseCarousel(
        state = state,
        preferredItemWidth = CarouselCoverWidth,
        itemSpacing = CardSpacing,
        contentPadding = PaddingValues(horizontal = 8.dp),
        modifier = modifier.fillMaxWidth(),
    ) { index ->
        val item = items[index]
        val onClick: () -> Unit = when (item) {
            is ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem.SongItem ->
                ({ onSongClick(item.song, index) })

            is ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem.PlaylistItem ->
                ({ onPlaylistClick(item.playlist) })
        }
        DiscoverGridCard(
            item = item,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Big-cover two-column grid for larger curated shelves. */
@Composable
fun DiscoverBigCoverGrid(
    items: List<ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem>,
    onSongClick: (Song, Int) -> Unit,
    onPlaylistClick: (PlaylistInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(CardSpacing)) {
                row.forEach { item ->
                    val index = items.indexOf(item)
                    val onClick: () -> Unit = when (item) {
                        is ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem.SongItem ->
                            ({ onSongClick(item.song, index) })

                        is ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem.PlaylistItem ->
                            ({ onPlaylistClick(item.playlist) })
                    }
                    DiscoverGridCard(
                        item = item,
                        onClick = onClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
