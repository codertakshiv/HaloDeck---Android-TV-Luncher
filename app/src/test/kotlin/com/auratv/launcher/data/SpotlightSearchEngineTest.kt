package com.auratv.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotlightSearchEngineTest {

    private val engine = SpotlightSearchEngine()

    private val sampleIndex = listOf(
        SpotlightItem(
            id = "app_netflix",
            title = "Netflix",
            subtitle = "TV Application",
            category = SpotlightCategory.APPLICATIONS,
            keywords = listOf("com.netflix.ninja", "tv"),
            action = SpotlightAction.LaunchApp("com.netflix.ninja"),
        ),
        SpotlightItem(
            id = "set_wifi",
            title = "Wi-Fi & Network Settings",
            subtitle = "Open Android Wi-Fi settings",
            category = SpotlightCategory.SETTINGS,
            keywords = listOf("wifi", "wi-fi", "network", "internet"),
            action = SpotlightAction.OpenWifiSettings,
        ),
        SpotlightItem(
            id = "wp_ocean",
            title = "Ocean Reef",
            subtitle = "Bright Wallpaper",
            category = SpotlightCategory.WALLPAPERS,
            keywords = listOf("wallpaper", "wallpapers", "background"),
            action = SpotlightAction.PreviewWallpaper("ocean_reef"),
        ),
    )

    @Test
    fun search_exactAndPartialNames_returnMatchingItems() {
        val exact = engine.search("Netflix", sampleIndex)
        assertEquals("Netflix", exact[SpotlightCategory.APPLICATIONS]?.first()?.title)

        val partial = engine.search("Netf", sampleIndex)
        assertEquals("Netflix", partial[SpotlightCategory.APPLICATIONS]?.first()?.title)
    }

    @Test
    fun search_fuzzyTypo_matchesCloseWords() {
        val typoApp = engine.search("netflx", sampleIndex)
        assertEquals("Netflix", typoApp[SpotlightCategory.APPLICATIONS]?.first()?.title)

        val typoWp = engine.search("walpaper", sampleIndex)
        assertEquals("Ocean Reef", typoWp[SpotlightCategory.WALLPAPERS]?.first()?.title)
    }

    @Test
    fun search_settingsKeywords_returnsSettingsShortcut() {
        val wifi = engine.search("wi-fi", sampleIndex)
        assertEquals("Wi-Fi & Network Settings", wifi[SpotlightCategory.SETTINGS]?.first()?.title)
    }

    @Test
    fun search_emptyOrUnavailable_returnsEmptyMap() {
        assertTrue(engine.search("", sampleIndex).isEmpty())
        assertTrue(engine.search("   ", sampleIndex).isEmpty())
        assertTrue(engine.search("NonExistentApp123", sampleIndex).isEmpty())
    }
}
