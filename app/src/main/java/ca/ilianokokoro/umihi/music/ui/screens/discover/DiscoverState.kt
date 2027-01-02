package ca.ilianokokoro.umihi.music.ui.screens.discover

import ca.ilianokokoro.umihi.music.models.PlaylistInfo
import ca.ilianokokoro.umihi.music.models.Song
import com.metrolist.innertubex.pages.PageContinuation

data class DiscoverChip(
    val id: String,
    val title: String,
    val params: String? = null,
)

sealed interface DiscoverItem {
    val key: String
    val title: String
    val subtitle: String?
    val thumbnailHref: String

    data class SongItem(val song: Song) : DiscoverItem {
        override val key: String get() = "song_${song.youtubeId}"
        override val title: String get() = song.title
        override val subtitle: String? get() = song.artists.takeIf { it.isNotBlank() }
        override val thumbnailHref: String get() = song.thumbnailHref
    }

    data class PlaylistItem(val playlist: PlaylistInfo) : DiscoverItem {
        override val key: String get() = "playlist_${playlist.id}"
        override val title: String get() = playlist.title
        override val subtitle: String? get() = null
        override val thumbnailHref: String get() = playlist.coverHref
    }
}

enum class DiscoverSectionStyle {
    /** Multi-row horizontal grid of song covers (Quick picks, Listen again). */
    SONG_GRID,

    /** Expressive horizontal carousel with big covers. */
    BIG_COVER_CAROUSEL,

    /** Responsive grid of big covers. */
    BIG_COVER_GRID,

    /** Compact vertical song list. */
    SONG_LIST,
}

data class DiscoverSection(
    val key: String,
    val title: String,
    val style: DiscoverSectionStyle,
    val items: List<DiscoverItem>,
    val browseId: String? = null,
) {
    val songs: List<Song>
        get() = items.mapNotNull { (it as? DiscoverItem.SongItem)?.song }

    val playlists: List<PlaylistInfo>
        get() = items.mapNotNull { (it as? DiscoverItem.PlaylistItem)?.playlist }
}

data class DiscoverPage(
    val chips: List<DiscoverChip> = emptyList(),
    val sections: List<DiscoverSection> = emptyList(),
    val continuation: PageContinuation? = null,
)

data class DiscoverState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isLoggedIn: Boolean = false,
    val error: Exception? = null,
    val chips: List<DiscoverChip> = emptyList(),
    val selectedChipId: String? = null,
    val sections: List<DiscoverSection> = emptyList(),
    val continuation: PageContinuation? = null,
)
