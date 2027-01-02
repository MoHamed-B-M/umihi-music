package ca.ilianokokoro.umihi.music.data.repositories

import ca.ilianokokoro.umihi.music.core.UmihiHttpClient
import ca.ilianokokoro.umihi.music.extensions.toTimeString
import ca.ilianokokoro.umihi.music.models.PlaylistInfo
import ca.ilianokokoro.umihi.music.models.Song
import ca.ilianokokoro.umihi.music.models.UmihiSettings
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverChip
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverPage
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverSection
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.BrowsePage
import com.metrolist.innertubex.pages.PageContinuation
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem
import com.metrolist.innertubex.pages.browsePage
import com.metrolist.innertubex.pages.moreSections
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class DiscoverRepository {
    private val httpClient = HttpClient(OkHttp) {
        engine {
            preconfigured = UmihiHttpClient.client
        }
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private val innerTube = InnerTube(httpClient = httpClient)

    suspend fun loadHome(
        settings: UmihiSettings,
        params: String? = null,
    ): DiscoverPage {
        val loggedIn = syncSession(settings)
        return innerTube.browsePage(
            browseId = "FEmusic_home",
            params = params?.takeIf { it.isNotBlank() },
            setLogin = loggedIn,
        ).toDiscoverPage()
    }

    suspend fun loadMore(
        settings: UmihiSettings,
        continuation: PageContinuation,
    ): DiscoverPage {
        val loggedIn = syncSession(settings)
        return innerTube.moreSections(
            continuation = continuation,
            setLogin = loggedIn,
        ).toDiscoverPage()
    }

    private fun syncSession(settings: UmihiSettings): Boolean {
        val rawCookie = settings.cookies.takeIf { !it.isEmpty() }?.toRawCookie()
        val loggedIn = rawCookie != null
        val dataSyncId = if (loggedIn) {
            settings.dataSyncId?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val snapshot = innerTube.sessionSnapshot()

        if (snapshot.cookie != rawCookie ||
            snapshot.dataSyncId != dataSyncId ||
            snapshot.useLoginForBrowse != loggedIn
        ) {
            innerTube.replaceSession(
                cookie = rawCookie,
                visitorData = snapshot.visitorData,
                dataSyncId = dataSyncId,
                authUser = "0",
                useLoginForBrowse = loggedIn,
                delegatedSessionId = snapshot.delegatedSessionId,
            )
        }
        return loggedIn
    }

    private fun BrowsePage.toDiscoverPage(): DiscoverPage = DiscoverPage(
        chips = chips.map { it.toDiscoverChip() },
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
