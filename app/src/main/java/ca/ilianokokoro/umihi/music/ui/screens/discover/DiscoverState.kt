package ca.ilianokokoro.umihi.music.ui.screens.discover

import com.metrolist.innertubex.pages.PageContinuation
import ca.ilianokokoro.umihi.music.models.PlaylistInfo
import ca.ilianokokoro.umihi.music.models.Song

data class DiscoverChip(
    val id: String,
    val title: String,
    val params: String? = null,
)

data class DiscoverPage(
    val chips: List<DiscoverChip> = emptyList(),
    val sections: List<DiscoverSection> = emptyList(),
    val continuation: PageContinuation? = null,
)

sealed interface DiscoverSection {
    val title: String

    data class Songs(
        override val title: String,
        val songs: List<Song>,
    ) : DiscoverSection

    data class Playlists(
        override val title: String,
        val playlists: List<PlaylistInfo>,
    ) : DiscoverSection
}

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
