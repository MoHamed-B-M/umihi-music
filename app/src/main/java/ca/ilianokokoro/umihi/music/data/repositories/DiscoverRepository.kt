package ca.ilianokokoro.umihi.music.data.repositories

import ca.ilianokokoro.umihi.music.core.youtube.DiscoverPageParser
import ca.ilianokokoro.umihi.music.core.youtube.YoutubeApiClient
import ca.ilianokokoro.umihi.music.models.UmihiSettings
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverPage
import com.metrolist.innertubex.pages.BrowsePage
import com.metrolist.innertubex.pages.PageContinuation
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
        return DiscoverShelfBuilder.build(parsePage(response))
    }

    suspend fun loadMore(
        settings: UmihiSettings,
        continuation: PageContinuation,
    ): DiscoverPage {
        val response = YoutubeApiClient.requestContinuation(
            continuationToken = continuation.token,
            settings = settings,
        )
        return DiscoverShelfBuilder.build(parsePage(response))
    }

    private fun parsePage(response: String): BrowsePage =
        DiscoverPageParser.parseBrowsePage(Json.parseToJsonElement(response).jsonObject)
}
