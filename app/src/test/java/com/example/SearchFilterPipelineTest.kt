package com.example

import com.example.data.model.DeviceSettingSearchItem
import com.example.data.model.LauncherShortcut
import com.example.data.model.SearchHistoryItem
import com.example.ui.screens.search.filterSearchResults
import com.example.ui.viewmodel.AppActivitySearchItem
import com.example.util.DynamicAppShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test suite verifying the extracted SearchFilterPipeline component.
 * Validates blank query behaviour, multi-domain token filtering, deduplication, and search history toggle.
 */
class SearchFilterPipelineTest {

    private val allEnabledSettings = com.example.data.model.LauncherSettings(
        searchFilterShowHistory = true,
        searchFilterShowApps = true,
        searchFilterShowAppShortcuts = true,
        searchFilterShowLauncherSettings = true,
        searchFilterShowDeviceSettings = true,
        searchFilterShowAppActivities = true,
        searchFilterShowWebSearch = true
    )

    private val sampleApps = listOf(
        LauncherShortcut.App(
            id = "com.google.android.apps.photos",
            label = "Photos",
            packageName = "com.google.android.apps.photos",
            className = "com.google.android.apps.photos.home.HomeActivity"
        ),
        LauncherShortcut.App(
            id = "com.android.chrome",
            label = "Chrome",
            packageName = "com.android.chrome",
            className = "com.google.android.apps.chrome.Main"
        ),
        LauncherShortcut.WebShortcut(
            id = "web_1",
            label = "GitHub",
            webId = 1L,
            url = "https://github.com",
            iconColorHex = "#24292E"
        )
    )

    private val sampleAppShortcuts = listOf(
        DynamicAppShortcut(
            id = "com.android.chrome_new_tab",
            packageName = "com.android.chrome",
            shortcutId = "new_tab",
            shortLabel = "New tab",
            longLabel = "Open a new tab",
            appName = "Chrome",
            intent = null
        ),
        DynamicAppShortcut(
            id = "com.google.android.apps.photos_search",
            packageName = "com.google.android.apps.photos",
            shortcutId = "search_photos",
            shortLabel = "I'm Feeling Lucky",
            longLabel = "Explore your library",
            appName = "Photos",
            intent = null
        )
    )

    private val sampleDeviceSettings = listOf(
        DeviceSettingSearchItem(
            title = "Display Settings",
            description = "Brightness, screen timeout, and font size",
            actionIntent = "android.settings.DISPLAY_SETTINGS"
        ),
        DeviceSettingSearchItem(
            title = "Battery",
            description = "Power saving mode and usage statistics",
            actionIntent = "android.intent.action.POWER_USAGE_SUMMARY"
        )
    )

    private val sampleActivities = listOf(
        AppActivitySearchItem(
            label = "Storage Management",
            packageName = "com.android.settings",
            className = "com.android.settings.Settings\$StorageSettingsActivity",
            appName = "Settings"
        ),
        AppActivitySearchItem(
            label = "Chrome Downloads",
            packageName = "com.android.chrome",
            className = "org.chromium.chrome.browser.download.DownloadActivity",
            appName = "Chrome"
        )
    )

    private val sampleHistory = listOf(
        SearchHistoryItem.AppItem(
            label = "Chrome",
            packageName = "com.android.chrome"
        ),
        SearchHistoryItem.SearchQueryItem(
            query = "wallpaper colour"
        )
    )

    @Test
    fun testBlankQueryReturnsDefaultDiscoveryResults() {
        val results = filterSearchResults(
            searchQuery = "",
            allShortcuts = sampleApps,
            allAppShortcuts = sampleAppShortcuts,
            deviceSettings = sampleDeviceSettings,
            allAppActivities = sampleActivities,
            searchHistory = sampleHistory,
            enableSearchHistory = true,
            settings = allEnabledSettings
        )

        // All apps should be present sorted alphabetically
        assertEquals(3, results.matchedShortcuts.size)
        assertEquals("Chrome", results.matchedShortcuts[0].label)
        assertEquals("GitHub", results.matchedShortcuts[1].label)
        assertEquals("Photos", results.matchedShortcuts[2].label)

        // All app shortcuts should be present sorted
        assertEquals(2, results.matchedAppShortcuts.size)

        // Launcher catalog and device settings should be present
        assertTrue(results.matchedLauncherSettings.isNotEmpty())
        assertEquals(2, results.matchedDeviceSettings.size)

        // Deep activities omitted when query is blank to optimise performance
        assertTrue(results.matchedActivities.isEmpty())

        // Search history present
        assertEquals(2, results.matchedHistory.size)
    }

    @Test
    fun testBlankQueryOmitsHistoryWhenDisabled() {
        val results = filterSearchResults(
            searchQuery = "   ",
            allShortcuts = sampleApps,
            allAppShortcuts = sampleAppShortcuts,
            deviceSettings = sampleDeviceSettings,
            allAppActivities = sampleActivities,
            searchHistory = sampleHistory,
            enableSearchHistory = false,
            settings = allEnabledSettings.copy(enableSearchHistory = false)
        )

        assertTrue(results.matchedHistory.isEmpty())
        assertEquals(3, results.matchedShortcuts.size)
    }

    @Test
    fun testQueryFilteringMatchesAcrossMultipleDomains() {
        val query = "chrome"
        val results = filterSearchResults(
            searchQuery = query,
            allShortcuts = sampleApps,
            allAppShortcuts = sampleAppShortcuts,
            deviceSettings = sampleDeviceSettings,
            allAppActivities = sampleActivities,
            searchHistory = sampleHistory,
            enableSearchHistory = true,
            settings = allEnabledSettings
        )

        // Matched app
        assertEquals(1, results.matchedShortcuts.size)
        assertEquals("Chrome", results.matchedShortcuts.first().label)

        // Matched app shortcut
        assertEquals(1, results.matchedAppShortcuts.size)
        assertEquals("New tab", results.matchedAppShortcuts.first().shortLabel)

        // Matched deep activity
        assertEquals(1, results.matchedActivities.size)
        assertEquals("Chrome Downloads", results.matchedActivities.first().label)

        // Matched history item
        assertEquals(1, results.matchedHistory.size)
        assertTrue(results.matchedHistory.first() is SearchHistoryItem.AppItem)
    }

    @Test
    fun testLauncherSettingsKeywordMatching() {
        // "colour" or "burn-in" should match internal launcher settings
        val results = filterSearchResults(
            searchQuery = "burn-in",
            allShortcuts = sampleApps,
            allAppShortcuts = sampleAppShortcuts,
            deviceSettings = sampleDeviceSettings,
            allAppActivities = sampleActivities,
            searchHistory = sampleHistory,
            enableSearchHistory = true,
            settings = allEnabledSettings
        )

        assertTrue(results.matchedLauncherSettings.isNotEmpty())
        assertTrue(results.matchedLauncherSettings.any { it.title.contains("Burn-In", ignoreCase = true) || it.keywords.contains("burn-in") })
    }

    @Test
    fun testDeviceSettingsMatching() {
        val results = filterSearchResults(
            searchQuery = "brightness",
            allShortcuts = sampleApps,
            allAppShortcuts = sampleAppShortcuts,
            deviceSettings = sampleDeviceSettings,
            allAppActivities = sampleActivities,
            searchHistory = sampleHistory,
            enableSearchHistory = true,
            settings = allEnabledSettings
        )

        assertEquals(1, results.matchedDeviceSettings.size)
        assertEquals("Display Settings", results.matchedDeviceSettings.first().title)
    }

    @Test
    fun testDeviceSettingsKeywordMatchingForWifi() {
        val wifiSetting = DeviceSettingSearchItem(
            title = "Wi-Fi & Networks",
            description = "Configure wireless connections",
            actionIntent = "android.settings.WIFI_SETTINGS",
            keywords = listOf("wifi", "wi-fi")
        )
        listOf("wifi", "wi-fi", "WiFi", "WI-FI").forEach { query ->
            val results = filterSearchResults(
                searchQuery = query,
                allShortcuts = emptyList(),
                allAppShortcuts = emptyList(),
                deviceSettings = listOf(wifiSetting),
                allAppActivities = emptyList(),
                searchHistory = emptyList(),
                enableSearchHistory = true,
                settings = allEnabledSettings
            )
            assertEquals("Expected Wi-Fi & Networks to match '$query'", 1, results.matchedDeviceSettings.size)
            assertEquals("Wi-Fi & Networks", results.matchedDeviceSettings.first().title)
        }
    }

    @Test
    fun testDefaultFilterHidesActivitiesAndDeviceSettingsWhileShowingAppShortcuts() {
        val defaultSettings = com.example.data.model.LauncherSettings()
        assertFalse(defaultSettings.searchFilterShowAppActivities)
        assertFalse(defaultSettings.searchFilterShowDeviceSettings)
        assertTrue(defaultSettings.searchFilterShowAppShortcuts)
        assertTrue(defaultSettings.searchFilterShowApps)
        assertTrue(defaultSettings.searchFilterShowLauncherSettings)
        assertTrue(defaultSettings.searchFilterShowWebSearch)

        val results = filterSearchResults(
            searchQuery = "chrome",
            allShortcuts = sampleApps,
            allAppShortcuts = sampleAppShortcuts,
            deviceSettings = sampleDeviceSettings,
            allAppActivities = sampleActivities,
            searchHistory = sampleHistory,
            enableSearchHistory = true,
            settings = defaultSettings
        )

        // Apps and App Shortcuts match and are shown by default
        assertTrue(results.matchedShortcuts.isNotEmpty())
        assertTrue(results.matchedAppShortcuts.isNotEmpty())
        // Device settings and deep activities are filtered out by default
        assertTrue(results.matchedDeviceSettings.isEmpty())
        assertTrue(results.matchedActivities.isEmpty())
    }

    @Test
    fun testEnablingFilterSectionsShowsThem() {
        val customSettings = com.example.data.model.LauncherSettings(
            searchFilterShowAppActivities = true,
            searchFilterShowDeviceSettings = true,
            searchFilterShowAppShortcuts = true
        )

        val results = filterSearchResults(
            searchQuery = "chrome",
            allShortcuts = sampleApps,
            allAppShortcuts = sampleAppShortcuts,
            deviceSettings = sampleDeviceSettings,
            allAppActivities = sampleActivities,
            searchHistory = sampleHistory,
            enableSearchHistory = true,
            settings = customSettings
        )

        assertTrue(results.matchedShortcuts.isNotEmpty())
        assertTrue(results.matchedAppShortcuts.isNotEmpty())
        assertTrue(results.matchedActivities.isNotEmpty())
    }

    @Test
    fun testBlankQueryAppliesSectionFilters() {
        val defaultSettings = com.example.data.model.LauncherSettings(
            searchFilterShowApps = false,
            searchFilterShowLauncherSettings = false
        )

        val results = filterSearchResults(
            searchQuery = "",
            allShortcuts = sampleApps,
            allAppShortcuts = sampleAppShortcuts,
            deviceSettings = sampleDeviceSettings,
            allAppActivities = sampleActivities,
            searchHistory = sampleHistory,
            enableSearchHistory = true,
            settings = defaultSettings
        )

        assertTrue(results.matchedShortcuts.isEmpty())
        assertTrue(results.matchedLauncherSettings.isEmpty())
    }

    @Test
    fun testDmrLauncherAppSearchAndMatching() {
        val dmrLauncherApp = LauncherShortcut.App(
            id = "io.github.dmrdev727.dmrlauncher",
            label = "DMR Launcher",
            packageName = "io.github.dmrdev727.dmrlauncher",
            className = "com.example.LauncherTrampolineActivity"
        )
        val allShortcuts = sampleApps + dmrLauncherApp

        // Search for "dmr"
        val dmrResults = filterSearchResults(
            searchQuery = "dmr",
            allShortcuts = allShortcuts,
            allAppShortcuts = emptyList(),
            deviceSettings = emptyList(),
            allAppActivities = emptyList(),
            searchHistory = emptyList(),
            enableSearchHistory = true,
            settings = allEnabledSettings
        )
        assertEquals(1, dmrResults.matchedShortcuts.size)
        assertEquals("DMR Launcher", dmrResults.matchedShortcuts.first().label)
        assertEquals("io.github.dmrdev727.dmrlauncher", (dmrResults.matchedShortcuts.first() as LauncherShortcut.App).packageName)

        // Search for "launcher"
        val launcherResults = filterSearchResults(
            searchQuery = "launcher",
            allShortcuts = allShortcuts,
            allAppShortcuts = emptyList(),
            deviceSettings = emptyList(),
            allAppActivities = emptyList(),
            searchHistory = emptyList(),
            enableSearchHistory = true,
            settings = allEnabledSettings
        )
        assertTrue(launcherResults.matchedShortcuts.any { it.label == "DMR Launcher" })
    }
}
