package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.repository.LauncherSettingsSerializer
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.search.SearchFilterCategory
import com.example.ui.screens.settings.SettingsSearchContent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
class SearchSettingsFiltersTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun searchSettingsShowsAllSevenFilterChipsAndTogglesEachFlag() {
        var latestSettings = LauncherSettings()

        composeTestRule.setContent {
            MaterialTheme {
                var draft by remember { mutableStateOf(latestSettings) }
                SettingsSearchContent(
                    draftSettings = draft,
                    onSettingsChange = { updated ->
                        draft = updated
                        latestSettings = updated
                    }
                )
            }
        }

        // Verify all 7 filter chips are shown when Search History is enabled
        SearchFilterCategory.entries.forEach { category ->
            val node = composeTestRule.onNodeWithTag("settings_${category.testTag}")
            node.performScrollTo().assertIsDisplayed()
            if (category.isEnabled(LauncherSettings())) {
                node.assertIsSelected()
            } else {
                node.assertIsNotSelected()
            }
        }

        // Toggle Device Settings ON and Apps OFF
        composeTestRule.onNodeWithTag("settings_filter_chip_device_settings")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("settings_filter_chip_apps")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("settings_filter_chip_app_activities")
            .performScrollTo()
            .performClick()

        assertTrue(latestSettings.searchFilterShowDeviceSettings)
        assertFalse(latestSettings.searchFilterShowApps)
        assertTrue(latestSettings.searchFilterShowAppActivities)
        composeTestRule.onNodeWithTag("settings_filter_chip_device_settings").assertIsSelected()
        composeTestRule.onNodeWithTag("settings_filter_chip_apps").assertIsNotSelected()
    }

    @Test
    fun searchSettingsHidesHistoryFilterChipWhenSearchHistoryDisabled() {
        var latestSettings = LauncherSettings(enableSearchHistory = true)

        composeTestRule.setContent {
            MaterialTheme {
                var draft by remember { mutableStateOf(latestSettings) }
                SettingsSearchContent(
                    draftSettings = draft,
                    onSettingsChange = { updated ->
                        draft = updated
                        latestSettings = updated
                    }
                )
            }
        }

        // Initially visible when Search History is ON
        composeTestRule.onNodeWithTag("settings_filter_chip_search_history")
            .performScrollTo()
            .assertIsDisplayed()

        // Turn main Search History switch OFF -> Search History chip disappears
        composeTestRule.onAllNodesWithText("Search History")[0]
            .performScrollTo()
            .performClick()

        assertFalse(latestSettings.enableSearchHistory)
        composeTestRule.onNodeWithTag("settings_search_result_filters_row").performScrollTo()
        composeTestRule.onAllNodesWithTag("settings_filter_chip_search_history").assertCountEquals(0)

        // Other 6 chips remain visible
        SearchFilterCategory.entries
            .filter { it != SearchFilterCategory.SEARCH_HISTORY }
            .forEach { category ->
                composeTestRule.onNodeWithTag("settings_${category.testTag}")
                    .performScrollTo()
                    .assertIsDisplayed()
            }

        // Turn Search History switch back ON -> Search History chip reappears
        composeTestRule.onAllNodesWithText("Search History")[0]
            .performScrollTo()
            .performClick()

        assertTrue(latestSettings.enableSearchHistory)
        composeTestRule.onNodeWithTag("settings_filter_chip_search_history")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun searchSettingsHideFiltersSwitchTogglesShowSearchFilterBar() {
        var latestSettings = LauncherSettings(showSearchFilterBar = true)

        composeTestRule.setContent {
            MaterialTheme {
                var draft by remember { mutableStateOf(latestSettings) }
                SettingsSearchContent(
                    draftSettings = draft,
                    onSettingsChange = { updated ->
                        draft = updated
                        latestSettings = updated
                    }
                )
            }
        }

        val hideSwitch = composeTestRule.onNodeWithTag("search_hide_filters_switch")
        hideSwitch.performScrollTo().assertIsOff()
        hideSwitch.performClick()

        assertFalse(latestSettings.showSearchFilterBar)
        hideSwitch.assertIsOn()

        hideSwitch.performClick()
        assertTrue(latestSettings.showSearchFilterBar)
        hideSwitch.assertIsOff()
    }

    @Test
    fun searchScreenHidesFilterBarWhenDisabledWhileRespectingActiveResultFilters() {
        val sampleApps = listOf(
            LauncherShortcut.App(
                id = "com.example.alpha/Main",
                label = "Alpha Browser",
                packageName = "com.example.alpha",
                className = "Main"
            )
        )

        var currentSettings by mutableStateOf(
            LauncherSettings(
                showSearchFilterBar = false,
                searchFilterShowApps = false
            )
        )

        composeTestRule.setContent {
            MaterialTheme {
                SearchScreen(
                    searchQuery = "",
                    allShortcuts = sampleApps,
                    deviceSettings = emptyList(),
                    allAppActivities = emptyList(),
                    searchHistory = emptyList(),
                    hiddenAppPackages = emptySet(),
                    wallpaperColorHex = "#000000",
                    settings = currentSettings,
                    onQueryChange = {},
                    onBackClick = {},
                    onShortcutClick = {},
                    onRecordSearchHistory = {},
                    onAddToDock = {},
                    onHideApp = {},
                    onRemoveSearchHistory = {},
                    onOpenLauncherSetting = {},
                    onOpenSettings = {},
                    onUpdateSettings = { transform -> currentSettings = transform(currentSettings) }
                )
            }
        }

        // Wait past SearchScreen's 40ms initial population delay
        composeTestRule.mainClock.advanceTimeBy(150L)
        composeTestRule.waitForIdle()

        // Filter bar is hidden and disabled Apps filter suppresses Alpha Browser
        composeTestRule.onAllNodesWithTag("search_category_filter_bar").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Alpha Browser").assertCountEquals(0)

        // Enabling Apps filter shows Alpha Browser while keeping the filter bar hidden
        currentSettings = currentSettings.copy(searchFilterShowApps = true)
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("search_category_filter_bar").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Alpha Browser").assertCountEquals(1)
    }

    @Test
    fun searchScreenFilterBarWorksNormallyWhenNotHidden() {
        val sampleApps = listOf(
            LauncherShortcut.App(
                id = "com.example.beta/Main",
                label = "Beta Music",
                packageName = "com.example.beta",
                className = "Main"
            )
        )

        var currentSettings by mutableStateOf(
            LauncherSettings(
                showSearchFilterBar = true,
                searchFilterShowApps = true
            )
        )

        composeTestRule.setContent {
            MaterialTheme {
                SearchScreen(
                    searchQuery = "",
                    allShortcuts = sampleApps,
                    deviceSettings = emptyList(),
                    allAppActivities = emptyList(),
                    searchHistory = emptyList(),
                    hiddenAppPackages = emptySet(),
                    wallpaperColorHex = "#000000",
                    settings = currentSettings,
                    onQueryChange = {},
                    onBackClick = {},
                    onShortcutClick = {},
                    onRecordSearchHistory = {},
                    onAddToDock = {},
                    onHideApp = {},
                    onRemoveSearchHistory = {},
                    onOpenLauncherSetting = {},
                    onOpenSettings = {},
                    onUpdateSettings = { transform -> currentSettings = transform(currentSettings) }
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(150L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("search_category_filter_bar").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Beta Music").assertCountEquals(1)

        // Clicking the Apps chip on SearchScreen toggles searchFilterShowApps off and hides Beta Music
        composeTestRule.onNodeWithTag("filter_chip_apps").performClick()
        composeTestRule.waitForIdle()

        assertFalse(currentSettings.searchFilterShowApps)
        composeTestRule.onAllNodesWithText("Beta Music").assertCountEquals(0)
    }

    @Test
    fun serializerPersistsAndRestoresShowSearchFilterBar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_search_filters_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val serializer = LauncherSettingsSerializer(context, prefs)

        assertTrue(serializer.loadSettings().showSearchFilterBar)

        serializer.saveSettings(LauncherSettings(showSearchFilterBar = false))
        assertFalse(serializer.loadSettings().showSearchFilterBar)
    }
}
