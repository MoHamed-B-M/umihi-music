package ca.ilianokokoro.umihi.music.core.youtube;

import com.metrolist.innertubex.pages.BrowsePage;
import com.metrolist.innertubex.pages.PageParser;
import kotlinx.serialization.json.JsonObject;

/** Java bridge to innertubex's internal page parser, so home feeds can use the app's authenticated HTTP client. */
public final class DiscoverPageParser {
    private DiscoverPageParser() {
    }

    public static BrowsePage parseBrowsePage(JsonObject root) {
        return PageParser.INSTANCE.browsePage(root);
    }
}
