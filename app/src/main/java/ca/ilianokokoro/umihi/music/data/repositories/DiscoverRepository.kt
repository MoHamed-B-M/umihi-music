package ca.ilianokokoro.umihi.music.data.repositories

import ca.ilianokokoro.umihi.music.core.youtube.DiscoverPageParser
import ca.ilianokokoro.umihi.music.core.youtube.YoutubeApiClient
import ca.ilianokokoro.umihi.music.extensions.toTimeString
import ca.ilianokokoro.umihi.music.models.PlaylistInfo
import ca.ilianokokoro.umihi.music.models.Song
import ca.ilianokokoro.umihi.music.models.UmihiSettings
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverChip
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverPage
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverSection
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.BrowsePage
import com.metrolist.innertubex.pages.PageContinuation
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class DiscoverRepository {
    suspend fun loadHome(
        settings: UmihiSettings,
        params: String? = null,
    ): DiscoverPage {
        val response = YoutubeApiClient.browse(
            browseId = "FEmusic_home",
            settings = settings,
            params = params?.takeIf { it.isNotBlank() },
        )
        return parsePage(response).toDiscoverPage()
    }

    suspend fun loadMore(
        settings: UmihiSettings,
        continuation: PageContinuation,
    ): DiscoverPage {
        val response = YoutubeApiClient.requestContinuation(
            continuationToken = continuation.token,
            settings = settings,
        )
        return parsePage(response).toDiscoverPage()
    }

    private fun parsePage(response: String): BrowsePage =
        DiscoverPageParser.parseBrowsePage(Json.parseToJsonElement(response).jsonObject)

    private fun BrowsePage.toDiscoverPage(): DiscoverPage = DiscoverPage(
        chips = chips.map { it.toDiscoverChip() }.distinctBy { it.id },
        sections = this.sections.mapNotNull { it.toDiscoverSection() },
        continuation = continuation,
    )

    private fun BrowseLink.toDiscoverChip(): DiscoverChip = DiscoverChip(
        id = id,
        title = title,
        params = params,
    )

    private fun Section.toDiscoverSection(): DiscoverSection? {
        val songs = items.filterIsInstance<SongItem>()
        val playlists = items.mapNotNull { it.toPlaylistInfoOrNull() }

        return when {
            songs.isNotEmpty() -> DiscoverSection.Songs(
                title = title.orEmpty(),
                songs = songs.map { it.toSong() },
            )

            playlists.isNotEmpty() -> DiscoverSection.Playlists(
                title = title.orEmpty(),
                playlists = playlists,
            )

            else -> null
        }
    }

    private fun YTItem.toPlaylistInfoOrNull(): PlaylistInfo? = when (this) {
        is PlaylistItem -> PlaylistInfo(
            id = playlistId.ifBlank { id }.orEmpty(),
            title = title,
            coverHref = thumbnail.orEmpty(),
        )

        is AlbumItem -> PlaylistInfo(
            id = (playlistId ?: id).orEmpty(),
            title = title,
            coverHref = thumbnail.orEmpty(),
        )

        else -> null
    }

    private fun SongItem.toSong(): Song = Song(
        youtubeId = id,
        title = title,
        artists = artists.joinToString(", ") { it.name },
        duration = (durationSeconds ?: 0).toTimeString(),
        thumbnailHref = thumbnail.orEmpty(),
        isExplicit = explicit,
        isAvailable = true,
    )
}
