package ca.ilianokokoro.umihi.music.data.repositories

import ca.ilianokokoro.umihi.music.extensions.toTimeString
import ca.ilianokokoro.umihi.music.models.PlaylistInfo
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverChip
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverItem
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverPage
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverSection
import ca.ilianokokoro.umihi.music.ui.screens.discover.DiscoverSectionStyle
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.BrowsePage
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem

/**
 * Turns an innertubex browse page into classified shelves, following Metrolist's
 * HomeShelfBuilder approach: identify Quick picks / Listen again / editorial shelves
 * and assign each a layout (grid, big-cover carousel, big-cover grid, or list).
 */
object DiscoverShelfBuilder {

    private val QUICK_PICKS_TITLES = listOf("quick picks", "quick picks for you")
    private val LISTEN_AGAIN_TITLES = listOf("listen again", "keep listening", "recently played")

    fun build(page: BrowsePage): DiscoverPage = DiscoverPage(
        chips = page.chips.map { it.toDiscoverChip() }.distinctBy { it.id },
        sections = buildSections(page.sections),
        continuation = page.continuation,
    )

    fun buildSections(sections: List<Section>): List<DiscoverSection> {
        val seenItemKeys = mutableSetOf<String>()
        val shelves = mutableListOf<DiscoverSection>()

        sections.forEachIndexed { index, section ->
            val title = section.title.orEmpty()
            val browseId = section.more?.id
            val isQuickPicks = browseId?.startsWith("FEmusic_quickpicks") == true ||
                QUICK_PICKS_TITLES.any { title.equals(it, ignoreCase = true) }
            val isListenAgain = browseId?.startsWith("FEmusic_listen_again") == true ||
                LISTEN_AGAIN_TITLES.any { title.equals(it, ignoreCase = true) }

            val shelfKey = when {
                isQuickPicks -> "quick_picks"
                isListenAgain -> "listen_again"
                else -> "section_${browseId ?: title}_$index"
            }

            val uniqueItems = section.items
                .mapNotNull { it.toDiscoverItemOrNull() }
                .distinctBy { it.key }
                .filterNot { isQuickPicks || isListenAgain || it.key in seenItemKeys }
                .filter { isQuickPicks || isListenAgain || seenItemKeys.add(it.key) }

            if (uniqueItems.isEmpty()) return@forEachIndexed

            val existingIndex = if (isQuickPicks || isListenAgain) {
                shelves.indexOfFirst { it.key == shelfKey }
            } else {
                -1
            }

            if (existingIndex >= 0) {
                val existing = shelves[existingIndex]
                shelves[existingIndex] = existing.copy(
                    items = existing.items + uniqueItems.filter { item ->
                        existing.items.none { it.key == item.key }
                    },
                )
                return@forEachIndexed
            }

            shelves.add(
                DiscoverSection(
                    key = shelfKey,
                    title = title,
                    style = styleFor(
                        items = uniqueItems,
                        isQuickPicks = isQuickPicks,
                        isListenAgain = isListenAgain,
                    ),
                    items = uniqueItems,
                    browseId = browseId,
                )
            )
        }

        return shelves.filter { it.items.isNotEmpty() }
    }

    private fun styleFor(
        items: List<DiscoverItem>,
        isQuickPicks: Boolean,
        isListenAgain: Boolean,
    ): DiscoverSectionStyle = when {
        isQuickPicks || isListenAgain -> DiscoverSectionStyle.SONG_GRID
        items.none { it is DiscoverItem.SongItem } && items.size >= 4 -> DiscoverSectionStyle.BIG_COVER_GRID
        items.any { it is DiscoverItem.PlaylistItem } -> DiscoverSectionStyle.BIG_COVER_CAROUSEL
        else -> DiscoverSectionStyle.SONG_LIST
    }

    private fun BrowseLink.toDiscoverChip(): DiscoverChip = DiscoverChip(
        id = id,
        title = title,
        params = params,
    )

    private fun YTItem.toDiscoverItemOrNull(): DiscoverItem? = when (this) {
        is SongItem -> DiscoverItem.SongItem(
            song = ca.ilianokokoro.umihi.music.models.Song(
                youtubeId = id,
                title = title,
                artists = artists.joinToString(", ") { it.name },
                duration = (durationSeconds ?: 0).toTimeString(),
                thumbnailHref = thumbnail.orEmpty(),
                isExplicit = explicit,
                isAvailable = true,
            )
        )

        is PlaylistItem -> DiscoverItem.PlaylistItem(
            playlist = PlaylistInfo(
                id = playlistId.ifBlank { id }.orEmpty(),
                title = title,
                coverHref = thumbnail.orEmpty(),
            )
        )

        is AlbumItem -> DiscoverItem.PlaylistItem(
            playlist = PlaylistInfo(
                id = (playlistId ?: id).orEmpty(),
                title = title,
                coverHref = thumbnail.orEmpty(),
            )
        )

        else -> null
    }
}
