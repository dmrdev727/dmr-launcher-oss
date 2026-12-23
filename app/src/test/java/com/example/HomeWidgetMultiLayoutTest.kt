package com.example

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.app.Activity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.DmrDatabase
import com.example.data.model.LauncherSettings
import com.example.data.model.WidgetLayoutMode
import com.example.data.repository.LauncherBackupManager
import com.example.data.repository.LauncherSettingsSerializer
import com.example.ui.components.WidgetSelectionDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSubScreen
import com.example.ui.screens.home.HomeScreenContextMenu
import com.example.ui.screens.home.HomeWidgetLayer
import com.example.ui.screens.home.InterceptingWidgetLayout
import com.example.ui.screens.home.homeScreenGestureDetector
import com.example.ui.screens.settings.resolveLivePreviewStageBackgroundColor
import androidx.compose.ui.test.longClick
import java.time.Duration
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Verifies multi-widget Home Screen layout modes (Single, Carousel, Stacked Vertical, Side-by-Side,
 * 2x2 Grid, and 1+2 Grid), Carousel swipe isolation, the Widget Options swipe toggle, serialisation
 * and backup migration, and Android AppWidget host integration.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeWidgetMultiLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testLauncherSettingsMultiWidgetHelpersAndCarouselSwipeLock() {
        // Legacy migration from single appWidgetId and default 300dp widget height
        val legacy = LauncherSettings(appWidgetId = 42)
        assertEquals(300, legacy.widgetHeightDp)
        assertTrue(legacy.hasAnyWidget)
        assertEquals(listOf(42), legacy.resolvedAppWidgetIds)
        assertEquals(WidgetLayoutMode.SINGLE, legacy.resolvedWidgetLayoutMode)
        assertFalse(legacy.effectiveDisableLauncherSwipesOnWidgets)

        // Adding IDs synchronises legacy primary appWidgetId
        val added = legacy.withAddedAppWidgetId(99).withAddedAppWidgetId(123)
        assertEquals(listOf(42, 99, 123), added.resolvedAppWidgetIds)
        assertEquals(42, added.appWidgetId)

        // Replacing slot 0 updates primary appWidgetId and returns replaced ID
        val (replaced, displacedId) = added.withReplacedAppWidgetId(0, 777)
        assertEquals(listOf(777, 99, 123), replaced.resolvedAppWidgetIds)
        assertEquals(777, replaced.appWidgetId)
        assertEquals(42, displacedId)

        // Moving slot 2 -> 0 updates order and primary appWidgetId
        val moved = replaced.withMovedAppWidget(2, 0)
        assertEquals(listOf(123, 777, 99), moved.resolvedAppWidgetIds)
        assertEquals(123, moved.appWidgetId)

        // Removing slot 0 updates primary appWidgetId and returns removed ID
        val (removed, removedId) = moved.withRemovedAppWidgetAt(0)
        assertEquals(listOf(777, 99), removed.resolvedAppWidgetIds)
        assertEquals(777, removed.appWidgetId)
        assertEquals(123, removedId)

        // Carousel ALWAYS forces launcher swipes disabled on widgets even when setting is false
        val carouselSettings = removed.copy(
            widgetLayoutMode = WidgetLayoutMode.CAROUSEL.key,
            disableLauncherSwipesOnWidgets = false
        )
        assertTrue(carouselSettings.effectiveDisableLauncherSwipesOnWidgets)
        assertFalse(carouselSettings.disableLauncherSwipesOnWidgets)

        // Returning to Grid restores underlying user preference unless user enabled toggle
        val gridWithToggleOff = carouselSettings.copy(widgetLayoutMode = WidgetLayoutMode.GRID_1_PLUS_2.key)
        assertFalse(gridWithToggleOff.effectiveDisableLauncherSwipesOnWidgets)

        val gridWithToggleOn = gridWithToggleOff.copy(disableLauncherSwipesOnWidgets = true)
        assertTrue(gridWithToggleOn.effectiveDisableLauncherSwipesOnWidgets)
    }

    @Test
    fun testSerializerAndBackupRoundTripWithLegacySingleWidgetMigration() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_widget_layout_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        try {
            val serializer = LauncherSettingsSerializer(context, prefs)
            val toSave = LauncherSettings(
                appWidgetId = 10,
                appWidgetIds = listOf(10, 20, 30),
                widgetLayoutMode = WidgetLayoutMode.GRID_1_PLUS_2.key,
                disableLauncherSwipesOnWidgets = true,
                hideCarouselPageIndicator = true
            )
            serializer.saveSettings(toSave)

            val loaded = serializer.loadSettings()
            assertEquals(listOf(10, 20, 30), loaded.resolvedAppWidgetIds)
            assertEquals(10, loaded.appWidgetId)
            assertEquals(WidgetLayoutMode.GRID_1_PLUS_2, loaded.resolvedWidgetLayoutMode)
            assertTrue(loaded.disableLauncherSwipesOnWidgets)
            assertTrue(loaded.hideCarouselPageIndicator)

            // Verify legacy SharedPreferences with only appWidgetId migrates cleanly & defaults to 300dp height
            prefs.edit().clear().putInt("appWidgetId", 55).commit()
            val migratedFromPrefs = serializer.loadSettings()
            assertEquals(listOf(55), migratedFromPrefs.resolvedAppWidgetIds)
            assertEquals(55, migratedFromPrefs.appWidgetId)
            assertEquals(WidgetLayoutMode.SINGLE, migratedFromPrefs.resolvedWidgetLayoutMode)
            assertEquals(300, migratedFromPrefs.widgetHeightDp)
            assertFalse(migratedFromPrefs.hideCarouselPageIndicator)
        } finally {
            prefs.edit().clear().commit()
        }

        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val backupManager = LauncherBackupManager(db.dmrDao())
            val source = LauncherSettings(
                appWidgetId = 101,
                appWidgetIds = listOf(101, 202, 303),
                widgetLayoutMode = WidgetLayoutMode.CAROUSEL.key,
                disableLauncherSwipesOnWidgets = false,
                hideCarouselPageIndicator = true
            )
            val exported = backupManager.exportFullBackupJson(source, emptyList())
            val settingsJson = JSONObject(exported).getJSONObject("settings")
            assertEquals(WidgetLayoutMode.CAROUSEL.key, settingsJson.getString("widgetLayoutMode"))
            assertTrue(settingsJson.getBoolean("hideCarouselPageIndicator"))
            assertEquals(JSONArray(listOf(101, 202, 303)).toString(), settingsJson.getJSONArray("appWidgetIds").toString())

            var restored = LauncherSettings()
            backupManager.importFullBackupJson(
                jsonString = exported,
                updateSettings = { transform -> restored = transform(restored) },
                saveSearchHistory = {}
            )
            assertEquals(listOf(101, 202, 303), restored.resolvedAppWidgetIds)
            assertEquals(WidgetLayoutMode.CAROUSEL, restored.resolvedWidgetLayoutMode)
            assertTrue(restored.effectiveDisableLauncherSwipesOnWidgets)
            assertTrue(restored.hideCarouselPageIndicator)

            // Legacy JSON backup with only scalar appWidgetId
            val legacyJson = """
                {
                  "backupSchemaVersion": 2,
                  "settings": { "appWidgetId": 77 },
                  "dockSlots": [], "folders": [], "folderItems": [],
                  "websiteShortcuts": [], "pinnedShortcuts": [],
                  "categories": [], "categoryMappings": [], "searchHistory": []
                }
            """.trimIndent()
            var legacyRestored = LauncherSettings()
            backupManager.importFullBackupJson(
                jsonString = legacyJson,
                updateSettings = { transform -> legacyRestored = transform(legacyRestored) },
                saveSearchHistory = {}
            )
            assertEquals(listOf(77), legacyRestored.resolvedAppWidgetIds)
            assertEquals(77, legacyRestored.appWidgetId)
        } finally {
            db.close()
        }
    }

    @Test
    @Config(qualifiers = "w500dp-h900dp")
    fun testWidgetConfigurationScreenLivePreviewApplyAndDiscard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deletedIds = mutableListOf<Int>()
        val trackingHost = object : AppWidgetHost(context, 2048) {
            override fun deleteAppWidgetId(appWidgetId: Int) {
                deletedIds.add(appWidgetId)
                super.deleteAppWidgetId(appWidgetId)
            }
        }
        val shadowWidgetManager = Shadows.shadowOf(AppWidgetManager.getInstance(context))
        shadowWidgetManager.addBoundWidget(
            10,
            android.appwidget.AppWidgetProviderInfo().apply {
                provider = android.content.ComponentName(context, TestWidgetProvider1::class.java)
                configure = android.content.ComponentName(context.packageName, "com.example.FakeConfigActivity")
                initialLayout = android.R.layout.simple_list_item_1
                minWidth = 200
                minHeight = 120
                widgetCategory = android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            }
        )

        val initialSettings = LauncherSettings(
            appWidgetId = 10,
            appWidgetIds = listOf(10, 20, 30),
            widgetLayoutMode = WidgetLayoutMode.SINGLE.key,
            disableLauncherSwipesOnWidgets = false,
            widgetPosition = "TOP",
            widgetPadding = "LARGE",
            widgetHeightDp = 220
        )
        var committedSettings by mutableStateOf(initialSettings)

        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    settings = committedSettings,
                    initialSubScreen = SettingsSubScreen.WIDGET_CONFIGURATION,
                    appWidgetHost = trackingHost,
                    onUpdateSettings = { transform ->
                        committedSettings = transform(committedSettings)
                    },
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        // 1. Simplified Live Preview renders configured widgets without title, meta badge, or fake dock
        composeTestRule.onNodeWithTag("widget_settings_live_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_live_preview_stage").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live Preview").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_live_preview_meta").assertDoesNotExist()

        // All 6 layout options exist
        WidgetLayoutMode.entries.forEach { mode ->
            composeTestRule.onNodeWithTag("widget_layout_option_${mode.key}").assertExists()
        }

        // Initially SINGLE mode: swipe switch is enabled and OFF; Carousel indicator toggle is hidden; Apply/Discard banner hidden
        composeTestRule.onNodeWithTag("widget_disable_swipes_switch")
            .assertIsEnabled()
            .assertIsOff()
        composeTestRule.onNodeWithTag("widget_hide_carousel_indicator_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_apply_button").assertDoesNotExist()

        // 2. Selecting CAROUSEL locks swipe switch ON, reveals Carousel indicator toggle, and updates Live Preview
        composeTestRule.onNodeWithTag("widget_layout_option_${WidgetLayoutMode.CAROUSEL.key}")
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_carousel_container").assertExists()
        composeTestRule.onNodeWithTag("widget_carousel_indicator").assertExists()
        composeTestRule.onNodeWithTag("widget_disable_swipes_switch")
            .assertIsNotEnabled()
            .assertIsOn()
        composeTestRule.onNodeWithTag("widget_hide_carousel_indicator_switch")
            .assertExists()
            .assertIsOff()
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_hide_carousel_indicator_switch").assertIsOn()
        composeTestRule.onNodeWithTag("widget_carousel_indicator").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_hide_carousel_indicator_switch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_carousel_indicator").assertExists()
        composeTestRule.onNodeWithTag("settings_apply_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_discard_button").assertIsDisplayed()

        // Unapplied draft does not overwrite committedSettings yet
        assertEquals(WidgetLayoutMode.SINGLE, committedSettings.resolvedWidgetLayoutMode)

        // 3. Switch to 1+2 Grid -> Carousel indicator option disappears; swipe switch becomes enabled again, toggle ON
        composeTestRule.onNodeWithTag("widget_layout_option_${WidgetLayoutMode.GRID_1_PLUS_2.key}")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_hide_carousel_indicator_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_disable_swipes_switch")
            .assertIsEnabled()
            .assertIsOff()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_disable_swipes_switch").assertIsOn()

        composeTestRule.onNodeWithText("Primary (Top)", substring = true).assertExists()
        composeTestRule.onNodeWithText("Bottom Left", substring = true).assertExists()
        composeTestRule.onNodeWithText("Bottom Right", substring = true).assertExists()

        // Single-row layout verification for managed widget 0 (Configure, Up, Down, Delete left-to-right on same row)
        composeTestRule.onNodeWithTag("widget_managed_item_0").performScrollTo()
        composeTestRule.waitForIdle()
        val itemBounds = composeTestRule.onNodeWithTag("widget_managed_item_0").fetchSemanticsNode().boundsInRoot
        val upBounds = composeTestRule.onNodeWithTag("widget_move_up_0").fetchSemanticsNode().boundsInRoot
        val downBounds = composeTestRule.onNodeWithTag("widget_move_down_0").fetchSemanticsNode().boundsInRoot
        val cfgBounds = composeTestRule.onNodeWithTag("widget_configure_slot_0").fetchSemanticsNode().boundsInRoot
        val delBounds = composeTestRule.onNodeWithTag("widget_remove_slot_0").fetchSemanticsNode().boundsInRoot
        assertTrue("Managed item row must stay compact vertically (${itemBounds.height}px)", itemBounds.height <= 80f)
        assertTrue(
            "Configure/Up/Down/Delete must align on one horizontal row",
            kotlin.math.abs(upBounds.center.y - delBounds.center.y) < 4f &&
                kotlin.math.abs(downBounds.center.y - delBounds.center.y) < 4f &&
                kotlin.math.abs(cfgBounds.center.y - delBounds.center.y) < 4f
        )
        assertTrue(
            "Buttons must be ordered Configure -> Move Up -> Move Down -> Delete",
            cfgBounds.left < upBounds.left &&
                upBounds.left < downBounds.left &&
                downBounds.left < delBounds.left
        )

        // Move slot 0 down and remove slot 1 in draft without deleting host IDs prematurely
        composeTestRule.onNodeWithTag("widget_move_down_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_remove_slot_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Host ID must NOT be deleted before Apply Changes", deletedIds.isEmpty())

        // Scrolling down to lower settings scrolls the Live Preview off the top of the viewport
        composeTestRule.onNodeWithTag("widget_position_CENTER").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_settings_live_preview").assertIsNotDisplayed()
        composeTestRule.onNodeWithTag("widget_live_preview_area_CENTER").assertExists()

        // Scrolling back up brings the updated preview back into view
        composeTestRule.onNodeWithTag("widget_settings_live_preview").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_settings_live_preview").assertIsDisplayed()

        // 4. Discard reverts everything back to initial settings without deleting any widgets
        composeTestRule.onNodeWithTag("settings_discard_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_live_preview_area_TOP").assertExists()
        composeTestRule.onNodeWithTag("settings_apply_button").assertDoesNotExist()
        assertEquals(listOf(10, 20, 30), committedSettings.resolvedAppWidgetIds)
        assertTrue(deletedIds.isEmpty())

        // 5. Make real edits (Carousel + hide indicator + remove widget 30) and tap Apply Changes -> commits & deletes orphan 30
        composeTestRule.onNodeWithTag("widget_layout_option_${WidgetLayoutMode.CAROUSEL.key}")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_hide_carousel_indicator_switch")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_remove_slot_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(WidgetLayoutMode.CAROUSEL, committedSettings.resolvedWidgetLayoutMode)
        assertTrue(committedSettings.hideCarouselPageIndicator)
        assertEquals(listOf(10, 20), committedSettings.resolvedAppWidgetIds)
        assertEquals(listOf(30), deletedIds)
        composeTestRule.onNodeWithTag("settings_apply_button").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w500dp-h900dp")
    fun testWidgetConfigurationLivePreviewAdaptsHeightToContentsAndDefault300Dp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = AppWidgetHost(context, 2048)
        val shadowWidgetManager = Shadows.shadowOf(AppWidgetManager.getInstance(context))
        shadowWidgetManager.addBoundWidget(
            10,
            android.appwidget.AppWidgetProviderInfo().apply {
                provider = android.content.ComponentName(context, TestWidgetProvider1::class.java)
                initialLayout = android.R.layout.simple_list_item_1
                minWidth = 200
                minHeight = 120
                widgetCategory = android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            }
        )
        shadowWidgetManager.addBoundWidget(
            20,
            android.appwidget.AppWidgetProviderInfo().apply {
                provider = android.content.ComponentName(context, TestWidgetProvider2::class.java)
                initialLayout = android.R.layout.simple_list_item_1
                minWidth = 200
                minHeight = 120
                widgetCategory = android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            }
        )

        var currentSettings by mutableStateOf(
            LauncherSettings(
                appWidgetId = -1,
                appWidgetIds = emptyList(),
                widgetLayoutMode = WidgetLayoutMode.SINGLE.key,
                widgetPadding = "SMALL"
            )
        )
        assertEquals("Default LauncherSettings widget height must be 300dp", 300, currentSettings.widgetHeightDp)

        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    settings = currentSettings,
                    initialSubScreen = SettingsSubScreen.WIDGET_CONFIGURATION,
                    appWidgetHost = host,
                    onUpdateSettings = { transform -> currentSettings = transform(currentSettings) },
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }

        val density = context.resources.displayMetrics.density

        // 1. Empty Live Preview wraps compactly around its empty prompt
        composeTestRule.waitForIdle()
        val emptyStageHeightDp = composeTestRule.onNodeWithTag("widget_live_preview_stage")
            .fetchSemanticsNode().boundsInRoot.height / density

        // 2. Populated with 1 widget at 120dp height -> preview adapts to ~120dp + stage padding
        currentSettings = currentSettings.copy(
            appWidgetId = 10,
            appWidgetIds = listOf(10),
            widgetHeightDp = 120
        )
        composeTestRule.waitForIdle()
        val compactStageHeightDp = composeTestRule.onNodeWithTag("widget_live_preview_stage")
            .fetchSemanticsNode().boundsInRoot.height / density
        assertTrue(
            "120dp widget preview ($compactStageHeightDp dp) should stay compact (< 220dp)",
            compactStageHeightDp in 120f..220f
        )

        // 3. Populated with 1 widget at default 300dp -> preview grows cleanly to >= 300dp without clamping
        currentSettings = currentSettings.copy(widgetHeightDp = LauncherSettings().widgetHeightDp)
        composeTestRule.waitForIdle()
        val defaultStageHeightDp = composeTestRule.onNodeWithTag("widget_live_preview_stage")
            .fetchSemanticsNode().boundsInRoot.height / density
        assertTrue(
            "Default 300dp widget preview ($defaultStageHeightDp dp) must adapt beyond compact ($compactStageHeightDp dp) and not clip below 300dp",
            defaultStageHeightDp >= 300f && defaultStageHeightDp > emptyStageHeightDp + 100f
        )

        // 4. Stacked layout with two 160dp widgets adapts total preview height above a single 160dp widget
        currentSettings = currentSettings.copy(
            appWidgetIds = listOf(10, 20),
            widgetLayoutMode = WidgetLayoutMode.STACKED.key,
            widgetHeightDp = 160
        )
        composeTestRule.waitForIdle()
        val stackedStageHeightDp = composeTestRule.onNodeWithTag("widget_live_preview_stage")
            .fetchSemanticsNode().boundsInRoot.height / density
        assertTrue(
            "Two stacked 160dp widgets ($stackedStageHeightDp dp) should expand preview >= 320dp",
            stackedStageHeightDp >= 320f
        )
    }

    @Test
    @Config(qualifiers = "w500dp-h900dp")
    fun testWidgetConfigurationLivePreviewTransparentBackgroundAndWallpaperWindowFlag() {
        // 1. Stage colour resolves to fully transparent when system wallpaper is active,
        //    or to the user's configured solid colour otherwise.
        assertEquals(
            Color.Transparent,
            resolveLivePreviewStageBackgroundColor(
                effectiveUseSystemWallpaper = true,
                effectiveWallpaperColorHex = "#18181B",
                fallbackBackground = Color.Gray
            )
        )
        assertEquals(
            Color(0xFF123456),
            resolveLivePreviewStageBackgroundColor(
                effectiveUseSystemWallpaper = false,
                effectiveWallpaperColorHex = "#123456",
                fallbackBackground = Color.Gray
            )
        )

        // 2. SettingsScreen sets FLAG_SHOW_WALLPAPER ONLY on WIDGET_CONFIGURATION when
        //    system wallpaper is enabled, and clears it on HUB or custom solid backgrounds.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = AppWidgetHost(context, 2048)
        var settingsState by mutableStateOf(
            LauncherSettings(
                themeMode = "DARK",
                useSystemWallpaper = true,
                useSystemWallpaperLight = true
            )
        )
        var hostActivity: Activity? = null

        composeTestRule.setContent {
            val view = LocalView.current
            hostActivity = view.context as? Activity
            MaterialTheme {
                SettingsScreen(
                    settings = settingsState,
                    initialSubScreen = SettingsSubScreen.WIDGET_CONFIGURATION,
                    appWidgetHost = host,
                    onUpdateSettings = { transform -> settingsState = transform(settingsState) },
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val window = hostActivity!!.window
        assertTrue(
            "FLAG_SHOW_WALLPAPER must be active on Widget Configuration when system wallpaper is enabled",
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER) != 0
        )

        // Disabling system wallpaper clears FLAG_SHOW_WALLPAPER immediately
        settingsState = settingsState.copy(useSystemWallpaper = false, useSystemWallpaperLight = false)
        composeTestRule.waitForIdle()
        assertEquals(
            "FLAG_SHOW_WALLPAPER must be cleared when solid wallpaper colour is selected",
            0,
            window.attributes.flags and WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER
        )

        // Re-enabling system wallpaper restores FLAG_SHOW_WALLPAPER
        settingsState = settingsState.copy(useSystemWallpaper = true, useSystemWallpaperLight = true)
        composeTestRule.waitForIdle()
        assertTrue(
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER) != 0
        )

        // Navigating back from Widget Configuration to Settings Hub clears FLAG_SHOW_WALLPAPER
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back)).performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            "FLAG_SHOW_WALLPAPER must be cleared on Settings Hub",
            0,
            window.attributes.flags and WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER
        )
    }

    private class TestWidgetProvider1 : android.appwidget.AppWidgetProvider()
    private class TestWidgetProvider2 : android.appwidget.AppWidgetProvider()
    private class TestWidgetProvider3 : android.appwidget.AppWidgetProvider()

    @Test
    @Config(qualifiers = "w450dp-h850dp")
    fun testHomeWidgetLayerRendersAllMultiWidgetLayoutsAndCarouselIndicator() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = AppWidgetHost(context, 2048)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val shadowWidgetManager = Shadows.shadowOf(appWidgetManager)

        val id1 = 11
        val id2 = 12
        val id3 = 13
        listOf(
            id1 to TestWidgetProvider1::class.java,
            id2 to TestWidgetProvider2::class.java,
            id3 to TestWidgetProvider3::class.java
        ).forEach { (id, providerClass) ->
            shadowWidgetManager.addBoundWidget(
                id,
                android.appwidget.AppWidgetProviderInfo().apply {
                    provider = android.content.ComponentName(context, providerClass)
                    initialLayout = android.R.layout.simple_list_item_1
                    minWidth = 200
                    minHeight = 120
                    widgetCategory = android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
                }
            )
        }

        var layoutMode by mutableStateOf(WidgetLayoutMode.CAROUSEL)
        var hideIndicator by mutableStateOf(false)

        composeTestRule.setContent {
            MaterialTheme {
                HomeWidgetLayer(
                    settings = LauncherSettings(
                        appWidgetId = id1,
                        appWidgetIds = listOf(id1, id2, id3),
                        widgetLayoutMode = layoutMode.key,
                        hideCarouselPageIndicator = hideIndicator,
                        enableAnimations = false
                    ),
                    appWidgetHost = host,
                    burnInOffset = Offset.Zero,
                    onLongClickWidget = {},
                    onLongPressReleased = {},
                    onSwipeUp = {},
                    onSwipeDown = {},
                    onCancelLongPress = {}
                )
            }
        }

        // 1. Carousel with dot indicator & page switching via dot indicator
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_carousel_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_carousel_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_carousel_page_0").assertExists()
        composeTestRule.onNodeWithTag("widget_carousel_dot_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_carousel_dot_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_carousel_dot_2").assertIsDisplayed()

        // Tapping dot 1 scrolls carousel to page 1
        composeTestRule.onNodeWithTag("widget_carousel_dot_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_carousel_page_1").assertExists()

        // Hiding the Carousel page indicator removes dot row while keeping the pager intact
        hideIndicator = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_carousel_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_carousel_pager").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_carousel_indicator").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_carousel_dot_0").assertDoesNotExist()

        // 2. Stacked Vertical
        layoutMode = WidgetLayoutMode.STACKED
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_stacked_layout").assertExists()

        // 3. Side-by-Side
        layoutMode = WidgetLayoutMode.SIDE_BY_SIDE
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_side_by_side_layout").assertExists()

        // 4. 2x2 Grid
        layoutMode = WidgetLayoutMode.GRID_2X2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_grid_2x2_layout").assertExists()

        // 5. 1+2 Grid
        layoutMode = WidgetLayoutMode.GRID_1_PLUS_2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_grid_1_plus_2_layout").assertExists()
    }

    @Test
    @Config(qualifiers = "w450dp-h850dp")
    fun testHomeScreenGestureDetectorIsolatesSwipesInsideWidgetBounds() {
        var disableInWidgetBounds by mutableStateOf(true)
        var swipeUpCount = 0
        var swipeDownCount = 0
        var openSearchCount = 0

        composeTestRule.setContent {
            MaterialTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("gesture_surface")
                        .homeScreenGestureDetector(
                            enableSwipeToSearch = true,
                            isWidgetLongPressActive = false,
                            isContextMenuActive = false,
                            disableSwipesInWidgetBounds = disableInWidgetBounds,
                            widgetBounds = Rect(0f, 40f, 400f, 320f),
                            onSwipeUp = { swipeUpCount++ },
                            onSwipeDown = { swipeDownCount++ },
                            onOpenSearch = { openSearchCount++ }
                        )
                )
            }
        }

        // With isolation enabled: swipes starting INSIDE widget bounds must not trigger launcher shortcuts
        composeTestRule.onNodeWithTag("gesture_surface").performTouchInput {
            swipe(start = Offset(300f, 180f), end = Offset(50f, 180f))
            swipe(start = Offset(50f, 180f), end = Offset(300f, 180f))
            swipe(start = Offset(200f, 260f), end = Offset(200f, 80f))
            swipe(start = Offset(200f, 80f), end = Offset(200f, 260f))
        }
        composeTestRule.waitForIdle()
        assertEquals(0, openSearchCount)
        assertEquals(0, swipeUpCount)
        assertEquals(0, swipeDownCount)

        // Swipes starting OUTSIDE widget bounds still work normally
        composeTestRule.onNodeWithTag("gesture_surface").performTouchInput {
            swipe(start = Offset(320f, 480f), end = Offset(40f, 480f))
            swipe(start = Offset(200f, 620f), end = Offset(200f, 420f))
            swipe(start = Offset(200f, 420f), end = Offset(200f, 620f))
        }
        composeTestRule.waitForIdle()
        assertEquals(1, openSearchCount)
        assertEquals(1, swipeUpCount)
        assertEquals(1, swipeDownCount)

        // When isolation is disabled, swipes inside widget bounds trigger normally
        disableInWidgetBounds = false
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gesture_surface").performTouchInput {
            swipe(start = Offset(300f, 180f), end = Offset(50f, 180f))
        }
        composeTestRule.waitForIdle()
        assertEquals(2, openSearchCount)
    }

    @Test
    @Config(qualifiers = "w450dp-h850dp")
    fun testHomeScreenContextMenuOpensWidgetConfigurationShortcut() {
        var openedWidgetConfigCount = 0
        var settingsState by mutableStateOf(LauncherSettings(appWidgetIds = emptyList()))

        composeTestRule.setContent {
            MaterialTheme {
                HomeScreenContextMenu(
                    settings = settingsState,
                    selectedDockSlotIndex = null,
                    selectedDockContent = null,
                    onDismiss = {},
                    onOpenFolder = {},
                    onRenameFolderRequest = {},
                    onAddAppsToFolderRequest = {},
                    onRearrangeFolderRequest = {},
                    onConfirmDockRemovalRequest = { _, _ -> },
                    onCreateFolderAtSlotRequest = {},
                    onAddShortcutToSlotRequest = {},
                    onShortcutClick = {},
                    onOpenSettings = {},
                    onOpenWallpaper = {},
                    onOpenWidgetConfiguration = { openedWidgetConfigCount++ }
                )
            }
        }

        // Empty widget state shows Widget Configuration
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Widget Configuration").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_widget").performClick()
        assertEquals(1, openedWidgetConfigCount)

        // Populated widget state also shows Widget Configuration (not the old modal popup)
        settingsState = LauncherSettings(appWidgetIds = listOf(10, 20))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Widget Configuration").assertIsDisplayed()
        composeTestRule.onNodeWithText("Widget Options").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dock_menu_widget").performClick()
        assertEquals(2, openedWidgetConfigCount)
    }

    @Test
    @Config(qualifiers = "w450dp-h850dp")
    fun testWidgetSelectionDialogTargetSlotBanner() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = AppWidgetHost(context, 2048)

        composeTestRule.setContent {
            MaterialTheme {
                WidgetSelectionDialog(
                    settings = LauncherSettings(
                        appWidgetIds = listOf(10, 20),
                        widgetLayoutMode = WidgetLayoutMode.SIDE_BY_SIDE.key
                    ),
                    appWidgetHost = host,
                    targetSlotIndex = 1,
                    onDismiss = {},
                    onWidgetSelected = {},
                    onUpdateSettings = {},
                    onRequestSelectProvider = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_mode_banner").assertIsDisplayed()
        assertNotNull(context.getString(R.string.widget_picker_replacing_mode, "Right Column"))
        composeTestRule.onNodeWithText("Replacing widget: Right Column").assertIsDisplayed()
    }

    @Test
    fun testInterceptingWidgetLayoutCancelsLongPressOnSlowSwipeAndSignificantMovement() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val layout = InterceptingWidgetLayout(context).apply {
            addView(TextView(context).apply { text = "Non-clickable widget child" })
        }

        var longClickCount = 0
        var cancelLongPressCount = 0
        var swipeUpCount = 0
        layout.onLongClickListener = { longClickCount++ }
        layout.onCancelLongPressListener = { cancelLongPressCount++ }
        layout.onSwipeUpListener = { swipeUpCount++ }

        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
        val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()
        val mainLooperShadow = Shadows.shadowOf(Looper.getMainLooper())

        // 1. Slow horizontal swipe across non-clickable widget past longPressTimeout must NOT trigger long-press
        layout.allowLauncherSwipeInterception = false
        val t0 = SystemClock.uptimeMillis()
        val downRet = layout.dispatchTouchEvent(MotionEvent.obtain(t0, t0, MotionEvent.ACTION_DOWN, 100f, 100f, 0))
        assertTrue("ACTION_DOWN must return true so Compose forwards subsequent MOVE/UP events", downRet)

        // Move gradually (~20px total) across 550ms (> longPressTimeout)
        val steps = 10
        for (i in 1..steps) {
            mainLooperShadow.idleFor(Duration.ofMillis(55L))
            val dt = SystemClock.uptimeMillis()
            layout.dispatchTouchEvent(
                MotionEvent.obtain(t0, dt, MotionEvent.ACTION_MOVE, 100f + i * (touchSlop * 0.25f), 100f, 0)
            )
        }
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 100L))
        layout.dispatchTouchEvent(
            MotionEvent.obtain(t0, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, 120f, 100f, 0)
        )
        assertEquals("Slow swipe must never fire onLongClickListener", 0, longClickCount)

        // 2. If long-press starts and user then moves significantly horizontally (even with
        //    swipe interception disabled), long-press MUST be cancelled immediately
        val t1 = SystemClock.uptimeMillis()
        layout.dispatchTouchEvent(MotionEvent.obtain(t1, t1, MotionEvent.ACTION_DOWN, 100f, 100f, 0))
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 50L))
        assertEquals(1, longClickCount)
        assertEquals(0, cancelLongPressCount)

        layout.dispatchTouchEvent(
            MotionEvent.obtain(t1, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, 100f + touchSlop * 2f, 100f, 0)
        )
        assertEquals("Horizontal movement while long-pressing must cancel long press", 1, cancelLongPressCount)
        layout.dispatchTouchEvent(
            MotionEvent.obtain(t1, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, 100f + touchSlop * 2f, 100f, 0)
        )

        // 3. Stationary long-press with tiny <= 2px jitter still triggers cleanly
        val t2 = SystemClock.uptimeMillis()
        layout.dispatchTouchEvent(MotionEvent.obtain(t2, t2, MotionEvent.ACTION_DOWN, 100f, 100f, 0))
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout / 2))
        layout.dispatchTouchEvent(MotionEvent.obtain(t2, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, 101f, 101f, 0))
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 50L))
        assertEquals("Stationary hold must still open context menu", 2, longClickCount)
        layout.dispatchTouchEvent(
            MotionEvent.obtain(t2, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, 101f, 101f, 0)
        )

        // 4. Slow vertical swipe with interception allowed triggers swipeUp cleanly with 0 long-clicks
        layout.allowLauncherSwipeInterception = true
        val prevLongClickCount = longClickCount
        val t3 = SystemClock.uptimeMillis()
        layout.dispatchTouchEvent(MotionEvent.obtain(t3, t3, MotionEvent.ACTION_DOWN, 100f, 200f, 0))
        mainLooperShadow.idleFor(Duration.ofMillis(150L))
        layout.dispatchTouchEvent(
            MotionEvent.obtain(t3, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, 100f, 200f - touchSlop * 3f, 0)
        )
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 50L))
        layout.dispatchTouchEvent(
            MotionEvent.obtain(t3, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, 100f, 200f - touchSlop * 3f, 0)
        )
        assertEquals(prevLongClickCount, longClickCount)
        assertEquals(1, swipeUpCount)
    }

    @Test
    @Config(qualifiers = "w450dp-h850dp")
    fun testHomeScreenSlowSwipeOnWidgetDoesNotOpenContextMenu() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = AppWidgetHost(context, 2048)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val shadowWidgetManager = Shadows.shadowOf(appWidgetManager)
        val widgetId1 = 1001
        val widgetId2 = 1002
        shadowWidgetManager.addBoundWidget(
            widgetId1,
            android.appwidget.AppWidgetProviderInfo().apply {
                provider = android.content.ComponentName(context, TestWidgetProvider1::class.java)
                initialLayout = android.R.layout.simple_list_item_1
                minWidth = 200
                minHeight = 120
                widgetCategory = android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            }
        )
        shadowWidgetManager.addBoundWidget(
            widgetId2,
            android.appwidget.AppWidgetProviderInfo().apply {
                provider = android.content.ComponentName(context, TestWidgetProvider2::class.java)
                initialLayout = android.R.layout.simple_list_item_1
                minWidth = 200
                minHeight = 120
                widgetCategory = android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            }
        )
        assertNotNull("getAppWidgetInfo($widgetId1) must be populated", appWidgetManager.getAppWidgetInfo(widgetId1))
        assertNotNull("getAppWidgetInfo($widgetId2) must be populated", appWidgetManager.getAppWidgetInfo(widgetId2))

        var swipeIsolation by mutableStateOf(true)
        var layoutMode by mutableStateOf(WidgetLayoutMode.SINGLE)
        var openSearchCount = 0
        var swipeUpCount = 0

        composeTestRule.setContent {
            MaterialTheme {
                HomeScreen(
                    settings = LauncherSettings(
                        appWidgetId = widgetId1,
                        appWidgetIds = listOf(widgetId1, widgetId2),
                        widgetLayoutMode = layoutMode.key,
                        widgetPosition = "TOP",
                        widgetHeightDp = 240,
                        enableSwipeToSearch = true,
                        enableAnimations = false,
                        disableLauncherSwipesOnWidgets = swipeIsolation
                    ),
                    burnInOffset = Offset.Zero,
                    dockSlots = emptyList(),
                    installedApps = emptyList(),
                    categories = emptyList(),
                    activeFolder = null,
                    onSwipeUp = { swipeUpCount++ },
                    onSwipeDown = {},
                    onShortcutClick = {},
                    onOpenFolder = {},
                    onCloseFolder = {},
                    onRemoveFolderItem = { _, _ -> },
                    onRemoveDockSlot = {},
                    onAddToDockSlot = { _, _ -> },
                    onOpenSettings = {},
                    onOpenWallpaper = {},
                    onOpenSearch = { openSearchCount++ },
                    appWidgetHost = host
                )
            }
        }

        composeTestRule.waitForIdle()
        val homeScreenNode = composeTestRule.onNodeWithTag("home_screen")
        val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()
        val mainLooperShadow = Shadows.shadowOf(Looper.getMainLooper())

        // 1. Slow horizontal & vertical swipes starting inside widget bounds with swipeIsolation = true
        //    must NEVER open Home Screen Options context menu.
        homeScreenNode.performTouchInput {
            swipe(
                start = Offset(width * 0.65f, 140f),
                end = Offset(width * 0.2f, 140f),
                durationMillis = 900L
            )
        }
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 100L))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dock_context_menu_title").assertDoesNotExist()
        assertEquals(0, openSearchCount)

        homeScreenNode.performTouchInput {
            swipe(
                start = Offset(width * 0.5f, 180f),
                end = Offset(width * 0.5f, 60f),
                durationMillis = 900L
            )
        }
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 100L))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dock_context_menu_title").assertDoesNotExist()
        assertEquals(0, swipeUpCount)

        // 2. Pressing, holding briefly, then moving significantly across the widget cancels long press
        homeScreenNode.performTouchInput {
            down(Offset(width * 0.5f, 140f))
        }
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout / 2))
        homeScreenNode.performTouchInput {
            moveTo(Offset(width * 0.7f, 140f))
        }
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 100L))
        homeScreenNode.performTouchInput { up() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dock_context_menu_title").assertDoesNotExist()

        // 3. Slow swipe in Carousel mode advances Carousel page, never triggers Search or Context Menu
        layoutMode = WidgetLayoutMode.CAROUSEL
        swipeIsolation = false // Even if user had isolation OFF, Carousel enforces it
        composeTestRule.waitForIdle()
        homeScreenNode.performTouchInput {
            swipe(
                start = Offset(width * 0.85f, 140f),
                end = Offset(width * 0.1f, 140f),
                durationMillis = 900L
            )
        }
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 100L))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dock_context_menu_title").assertDoesNotExist()
        assertEquals(0, openSearchCount)
        composeTestRule.onNodeWithTag("widget_carousel_page_1").assertIsDisplayed()

        // 4. Slow swipe inside widget bounds in Single mode when swipeIsolation = false triggers Search & NOT context menu
        layoutMode = WidgetLayoutMode.SINGLE
        swipeIsolation = false
        composeTestRule.waitForIdle()
        homeScreenNode.performTouchInput {
            swipe(
                start = Offset(width * 0.7f, 140f),
                end = Offset(width * 0.2f, 140f),
                durationMillis = 900L
            )
        }
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 100L))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dock_context_menu_title").assertDoesNotExist()
        assertEquals(1, openSearchCount)

        // 5. Stationary long press inside widget bounds STILL opens Home Screen Options context menu
        homeScreenNode.performTouchInput {
            down(Offset(width * 0.5f, 140f))
        }
        mainLooperShadow.idleFor(Duration.ofMillis(longPressTimeout + 100L))
        composeTestRule.waitForIdle()
        homeScreenNode.performTouchInput {
            up()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dock_context_menu_title").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w450dp-h850dp")
    fun testHomeScreenDockItemFolderAndEmptySlotLongPressOpensDockContextMenu() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = AppWidgetHost(context, 2048)

        val dockApp = com.example.data.model.LauncherShortcut.App(
            id = "com.example.dockapp",
            label = "Dock App",
            packageName = "com.example.dockapp",
            className = "com.example.dockapp.MainActivity"
        )
        val dockFolder = com.example.data.model.DockSlotContent.Folder(
            folderId = 77L,
            name = "Tools",
            items = listOf(dockApp)
        )
        val dockSlots = listOf(
            com.example.data.model.DockSlotContent.SingleShortcut(dockApp),
            dockFolder,
            com.example.data.model.DockSlotContent.Empty
        )

        var dismissTrigger by mutableStateOf(0L)

        composeTestRule.setContent {
            MaterialTheme {
                HomeScreen(
                    settings = LauncherSettings(
                        dockSlotCount = 3,
                        dockRowCount = 1,
                        enableAnimations = false
                    ),
                    burnInOffset = Offset.Zero,
                    dockSlots = dockSlots,
                    installedApps = listOf(dockApp),
                    categories = emptyList(),
                    activeFolder = null,
                    dismissOverlaysTrigger = dismissTrigger,
                    onSwipeUp = {},
                    onSwipeDown = {},
                    onShortcutClick = {},
                    onOpenFolder = {},
                    onCloseFolder = {},
                    onRemoveFolderItem = { _, _ -> },
                    onRemoveDockSlot = {},
                    onAddToDockSlot = { _, _ -> },
                    onOpenSettings = {},
                    onOpenWallpaper = {},
                    onOpenSearch = {},
                    appWidgetHost = host
                )
            }
        }

        composeTestRule.waitForIdle()

        fun performStationaryLongPress(node: androidx.compose.ui.test.SemanticsNodeInteraction) {
            node.performTouchInput {
                longClick(center)
            }
            composeTestRule.waitForIdle()
        }

        fun dismissOverlay() {
            dismissTrigger++
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("dock_context_menu_title").assertDoesNotExist()
        }

        // 1. Long press dock app -> opens Dock Options for that app (NOT Home Screen Options)
        performStationaryLongPress(composeTestRule.onNodeWithTag("app_icon_${dockApp.id}"))
        composeTestRule.onNodeWithText("Dock Options").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_open_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_remove_from_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_widget").assertDoesNotExist()
        dismissOverlay()

        // 2. Long press dock folder -> opens Dock Options for that folder (NOT Home Screen Options)
        performStationaryLongPress(composeTestRule.onNodeWithTag("dock_folder_${dockFolder.folderId}"))
        composeTestRule.onNodeWithText("Dock Options").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_open_folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_rename_folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_rearrange_folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_remove_folder_from_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_widget").assertDoesNotExist()
        dismissOverlay()

        // 3. Long press empty dock slot -> opens Dock Options for that slot (NOT Home Screen Options)
        performStationaryLongPress(composeTestRule.onNodeWithTag("dock_slot_2"))
        composeTestRule.onNodeWithText("Dock Options").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_create_folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_add_shortcut").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_widget").assertDoesNotExist()
        dismissOverlay()

        // 4. Long press empty Home Screen wallpaper space -> opens Home Screen Options
        composeTestRule.onNodeWithTag("home_screen").performTouchInput {
            longClick(Offset(width * 0.5f, height * 0.35f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Home Screen Options").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_widget").assertIsDisplayed()
    }

    private class TrackingAppWidgetHost(context: Context, hostId: Int) : AppWidgetHost(context, hostId) {
        val createViewCounts = mutableMapOf<Int, Int>()
        var startListeningCalls = 0

        override fun onCreateView(
            context: Context,
            appWidgetId: Int,
            appWidget: AppWidgetProviderInfo?
        ): AppWidgetHostView {
            createViewCounts[appWidgetId] = (createViewCounts[appWidgetId] ?: 0) + 1
            return super.onCreateView(context, appWidgetId, appWidget)
        }

        override fun startListening() {
            startListeningCalls++
            super.startListening()
        }
    }

    @Test
    @Config(qualifiers = "w450dp-h850dp")
    fun testCarouselSwipesRefreshEachWidgetAndHomeResumeReSyncsAndRetriesBlankWidgets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val trackingHost = TrackingAppWidgetHost(context, 2048)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val shadowWidgetManager = Shadows.shadowOf(appWidgetManager)

        fun bindWidget(id: Int, providerClass: Class<*>) {
            shadowWidgetManager.addBoundWidget(
                id,
                AppWidgetProviderInfo().apply {
                    provider = ComponentName(context, providerClass)
                    initialLayout = android.R.layout.simple_list_item_1
                    minWidth = 200
                    minHeight = 120
                    widgetCategory = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
                }
            )
        }

        val id1 = 201
        val id2 = 202
        val id3 = 203
        bindWidget(id1, TestWidgetProvider1::class.java)
        bindWidget(id2, TestWidgetProvider2::class.java)
        // Intentionally leave id3 unbound initially to verify auto-retry when provider info becomes ready

        val lifecycleOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
            override val lifecycle: Lifecycle get() = registry
        }

        var settingsState by mutableStateOf(
            LauncherSettings(
                appWidgetId = id1,
                appWidgetIds = listOf(id1, id2, id3),
                widgetLayoutMode = WidgetLayoutMode.CAROUSEL.key,
                widgetHeightDp = 240,
                enableAnimations = false
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                MaterialTheme {
                    HomeScreen(
                        settings = settingsState,
                        burnInOffset = Offset.Zero,
                        dockSlots = emptyList(),
                        installedApps = emptyList(),
                        categories = emptyList(),
                        activeFolder = null,
                        onSwipeUp = {},
                        onSwipeDown = {},
                        onShortcutClick = {},
                        onOpenFolder = {},
                        onCloseFolder = {},
                        onRemoveFolderItem = { _, _ -> },
                        onRemoveDockSlot = {},
                        onAddToDockSlot = { _, _ -> },
                        onOpenSettings = {},
                        onOpenWallpaper = {},
                        onOpenSearch = {},
                        appWidgetHost = trackingHost
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        val initialId1Creates = trackingHost.createViewCounts[id1] ?: 0
        val initialId2Creates = trackingHost.createViewCounts[id2] ?: 0
        assertTrue("Page 0 widget must be created on mount", initialId1Creates >= 1)
        assertTrue("Adjacent page 1 widget should be pre-warmed via beyondViewportPageCount", initialId2Creates >= 1)

        // 1. Swipe from page 0 to page 1 -> settling on page 1 must refresh id2 & startListening()
        val listeningBeforeSwipeTo1 = trackingHost.startListeningCalls
        composeTestRule.onNodeWithTag("widget_carousel_pager").performTouchInput {
            swipeLeft()
        }
        composeTestRule.waitForIdle()
        val afterSwipeTo1Id2Creates = trackingHost.createViewCounts[id2] ?: 0
        assertTrue(
            "Swiping to Carousel page 1 must refresh widget $id2 (before=$initialId2Creates, after=$afterSwipeTo1Id2Creates)",
            afterSwipeTo1Id2Creates > initialId2Creates
        )
        assertTrue(
            "Swiping to Carousel page 1 must call startListening()",
            trackingHost.startListeningCalls > listeningBeforeSwipeTo1
        )

        // 2. Bind id3 and swipe back to page 0 then forward -> verify page 0 refreshes on swipe back
        bindWidget(id3, TestWidgetProvider3::class.java)
        composeTestRule.onNodeWithTag("widget_carousel_pager").performTouchInput {
            swipeRight()
        }
        composeTestRule.waitForIdle()
        val afterSwipeBackTo0Id1Creates = trackingHost.createViewCounts[id1] ?: 0
        assertTrue(
            "Swiping back to Carousel page 0 must refresh widget $id1 (before=$initialId1Creates, after=$afterSwipeBackTo0Id1Creates)",
            afterSwipeBackTo0Id1Creates > initialId1Creates
        )

        // 3. Returning to HomeScreen (ON_PAUSE -> ON_RESUME) refreshes active widgets and calls startListening()
        val createsBeforeResume = trackingHost.createViewCounts[id1] ?: 0
        val listeningBeforeResume = trackingHost.startListeningCalls
        composeTestRule.runOnUiThread {
            lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "Resuming HomeScreen must re-create active host view for $id1",
            (trackingHost.createViewCounts[id1] ?: 0) > createsBeforeResume
        )
        assertTrue(
            "Resuming HomeScreen must call startListening()",
            trackingHost.startListeningCalls > listeningBeforeResume
        )

        // 4. Unbound/blank widget recovers automatically once AppWidgetProviderInfo arrives
        val idDelayed = 204
        settingsState = settingsState.copy(
            appWidgetId = idDelayed,
            appWidgetIds = listOf(idDelayed),
            widgetLayoutMode = WidgetLayoutMode.SINGLE.key
        )
        composeTestRule.waitForIdle()
        assertEquals(0, trackingHost.createViewCounts[idDelayed] ?: 0)

        bindWidget(idDelayed, TestWidgetProvider3::class.java)
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        assertTrue(
            "WidgetHostDisplay must retry once and bind delayed widget $idDelayed",
            (trackingHost.createViewCounts[idDelayed] ?: 0) >= 1
        )
    }

    @Test
    @Config(qualifiers = "w450dp-h850dp")
    fun testLongPressOnEmptyWidgetSlotInGridLayoutsOpensHomeScreenOptions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = AppWidgetHost(context, 2048)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val shadowWidgetManager = Shadows.shadowOf(appWidgetManager)
        val widgetId1 = 5001
        shadowWidgetManager.addBoundWidget(
            widgetId1,
            AppWidgetProviderInfo().apply {
                provider = ComponentName(context, TestWidgetProvider1::class.java)
                initialLayout = android.R.layout.simple_list_item_1
                minWidth = 200
                minHeight = 120
                widgetCategory = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            }
        )

        var layoutMode by mutableStateOf(WidgetLayoutMode.SIDE_BY_SIDE)
        var widgetList by mutableStateOf(listOf(widgetId1))
        var dismissTrigger by mutableStateOf(0L)

        composeTestRule.setContent {
            MaterialTheme {
                HomeScreen(
                    settings = LauncherSettings(
                        appWidgetId = widgetList.firstOrNull() ?: -1,
                        appWidgetIds = widgetList,
                        widgetLayoutMode = layoutMode.key,
                        widgetPosition = "TOP",
                        widgetHeightDp = 240,
                        enableAnimations = false
                    ),
                    burnInOffset = Offset.Zero,
                    dockSlots = emptyList(),
                    installedApps = emptyList(),
                    categories = emptyList(),
                    activeFolder = null,
                    dismissOverlaysTrigger = dismissTrigger,
                    onSwipeUp = {},
                    onSwipeDown = {},
                    onShortcutClick = {},
                    onOpenFolder = {},
                    onCloseFolder = {},
                    onRemoveFolderItem = { _, _ -> },
                    onRemoveDockSlot = {},
                    onAddToDockSlot = { _, _ -> },
                    onOpenSettings = {},
                    onOpenWallpaper = {},
                    onOpenSearch = {},
                    appWidgetHost = host
                )
            }
        }

        fun dismissOverlay() {
            dismissTrigger++
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("dock_context_menu_title").assertDoesNotExist()
        }

        // 1. SIDE_BY_SIDE layout: slot 0 has widget, slot 1 is empty
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_side_by_side_layout").assertExists()
        composeTestRule.onNodeWithTag("empty_widget_slot_1").assertExists().performTouchInput {
            longClick(center)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Home Screen Options").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_widget").assertIsDisplayed()
        dismissOverlay()

        // 2. GRID_2X2 layout: slot 0 has widget, slots 1, 2, 3 are empty
        layoutMode = WidgetLayoutMode.GRID_2X2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_grid_2x2_layout").assertExists()
        composeTestRule.onNodeWithTag("empty_widget_slot_2").assertExists().performTouchInput {
            longClick(center)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Home Screen Options").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_menu_widget").assertIsDisplayed()
        dismissOverlay()

        composeTestRule.onNodeWithTag("empty_widget_slot_3").assertExists().performTouchInput {
            longClick(center)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Home Screen Options").assertIsDisplayed()
        dismissOverlay()

        // 3. GRID_1_PLUS_2 layout: top slot (0) has widget, bottom slots (1 & 2) are empty
        layoutMode = WidgetLayoutMode.GRID_1_PLUS_2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_grid_1_plus_2_layout").assertExists()
        composeTestRule.onNodeWithTag("empty_widget_slot_1").assertExists().performTouchInput {
            longClick(center)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Home Screen Options").assertIsDisplayed()
        dismissOverlay()

        composeTestRule.onNodeWithTag("empty_widget_slot_2").assertExists().performTouchInput {
            longClick(center)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Home Screen Options").assertIsDisplayed()
        dismissOverlay()

        // 4. Test empty_widget_slot_1 in GRID_2X2 as well
        layoutMode = WidgetLayoutMode.GRID_2X2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("empty_widget_slot_1").assertExists().performTouchInput {
            longClick(center)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Home Screen Options").assertIsDisplayed()
        dismissOverlay()
    }
}
