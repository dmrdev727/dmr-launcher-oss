package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.DmrDatabase
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.repository.LauncherBackupManager
import com.example.data.repository.LauncherSettingsSerializer
import com.example.service.NotificationIndicatorService
import com.example.ui.components.ContextMenuOverlay
import com.example.ui.components.RearrangeFolderDialog
import com.example.ui.components.contextmenu.DynamicShortcutsSection
import com.example.ui.components.dialogs.DockSetupConfirmationDialog
import com.example.ui.components.folder.FolderContextMenuDialog
import com.example.ui.screens.SettingsSubScreen
import com.example.ui.screens.home.HomeScreenContextMenu
import com.example.ui.screens.search.DMR_LAUNCHER_SETTINGS_CATALOG
import com.example.ui.screens.search.SearchResultOptionsDialog
import com.example.ui.screens.search.filterSearchResults
import com.example.ui.screens.search.getLocalizedLauncherSettingsCatalog
import com.example.ui.screens.settings.SettingsHubContent
import com.example.util.AppLaunchHelper
import com.example.util.DynamicAppShortcut
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import java.io.File

/**
 * Verifies Google Play Console Automated Translation compliance, single default British English
 * (`en-GB`) resource packaging, quantity plurals, RTL manifest readiness, backwards-compatible
 * ignoring of legacy in-app language keys, and preserved non-language launcher CUJs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayTranslationComplianceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Resolves the module's `src/main/res` directory regardless of whether Gradle executes
     * unit tests from the module directory (`app/`) or repository root.
     */
    private fun resolveMainResDir(): File {
        val candidates = listOf(
            File("src/main/res"),
            File("app/src/main/res")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: throw AssertionError("Unable to locate src/main/res from working directory ${File(".").absolutePath}")
    }

    /**
     * Verifies `res/resources.properties` specifies `unqualifiedResLocale=en-GB`, RTL support is
     * declared in the merged manifest, and the notification listener service uses a resource label.
     */
    @Test
    fun testResourcesPropertiesEnGbAndManifestCompliance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resDir = resolveMainResDir()

        // 1. Verify unqualifiedResLocale=en-GB for Play Console source language declaration
        val resourcesPropsFile = File(resDir, "resources.properties")
        assertTrue("res/resources.properties must exist for Play Automated Translations", resourcesPropsFile.exists())
        val propsContent = resourcesPropsFile.readText()
        assertTrue(
            "resources.properties must specify unqualifiedResLocale=en-GB",
            propsContent.lineSequence().any { it.trim() == "unqualifiedResLocale=en-GB" }
        )

        // 2. Verify only default res/values directory is present (no manual locale folders)
        assertTrue("Default res/values directory must exist", File(resDir, "values").isDirectory)
        assertFalse("values-en-rGB should not exist when values/ defaults to en-GB", File(resDir, "values-en-rGB").exists())
        assertFalse("values-en-rUS should be removed for Play Automated Translations", File(resDir, "values-en-rUS").exists())
        assertFalse("values-ja should be removed for Play Automated Translations", File(resDir, "values-ja").exists())
        assertFalse("Per-app locales_config.xml should be removed", File(resDir, "xml/locales_config.xml").exists())

        // 3. Verify RTL mirroring support and string-backed NotificationIndicatorService label
        val supportsRtl = (context.applicationInfo.flags and ApplicationInfo.FLAG_SUPPORTS_RTL) != 0
        assertTrue("AndroidManifest application must set android:supportsRtl=\"true\"", supportsRtl)

        val serviceInfo = context.packageManager.getServiceInfo(
            ComponentName(context, NotificationIndicatorService::class.java),
            0
        )
        assertEquals(R.string.notification_service_label, serviceInfo.labelRes)
        assertEquals(
            "DMR Launcher Notification Service",
            serviceInfo.loadLabel(context.packageManager).toString()
        )
    }

    /**
     * Verifies that every `R.string.*` entry resolves cleanly and non-blank in the single
     * British English default `values/strings.xml`, and preserves the exact brand name.
     */
    @Test
    fun testAllDefaultBritishEnglishStringsLoadNonBlankWithoutCrash() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("DMR Launcher", context.getString(R.string.app_name))

        val stringFields = R.string::class.java.fields
        assertTrue("R.string should contain app strings", stringFields.isNotEmpty())
        for (field in stringFields) {
            val resId = field.getInt(null)
            val resolved = context.getString(resId)
            assertNotNull("String should not be null for ${field.name}", resolved)
            assertTrue("String should not be blank for ${field.name}", resolved.isNotBlank())
        }
    }

    /**
     * Verifies all `<plurals>` resources resolve non-blank across quantities `0`, `1`, `2`, and `5`,
     * and checks formatted output for current single- and two-argument plurals without hardcoding
     * the total resource count.
     */
    @Test
    fun testAllPluralsResolveAcrossQuantitiesZeroOneTwoFive() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resources = context.resources

        val pluralFields = R.plurals::class.java.fields
        assertTrue("R.plurals should contain app plurals", pluralFields.isNotEmpty())
        for (field in pluralFields) {
            val resId = field.getInt(null)
            for (count in listOf(0, 1, 2, 5)) {
                val resolved = resources.getQuantityString(resId, count)
                assertNotNull("Plural should not be null for ${field.name} ($count)", resolved)
                assertTrue("Plural should not be blank for ${field.name} ($count)", resolved.isNotBlank())
            }
        }

        // Single-argument integer plurals
        assertEquals("CURRENT CATEGORIES (0)", resources.getQuantityString(R.plurals.category_current_header, 0, 0))
        assertEquals("CURRENT CATEGORY (1)", resources.getQuantityString(R.plurals.category_current_header, 1, 1))
        assertEquals("CURRENT CATEGORIES (2)", resources.getQuantityString(R.plurals.category_current_header, 2, 2))
        assertEquals("CURRENT CATEGORIES (5)", resources.getQuantityString(R.plurals.category_current_header, 5, 5))

        for (count in listOf(0, 1, 2, 5)) {
            assertEquals("$count hidden", resources.getQuantityString(R.plurals.hidden_shortcuts_count, count, count))
            assertEquals("Add ($count)", resources.getQuantityString(R.plurals.add_to_folder_add_count, count, count))
            assertEquals("All ($count)", resources.getQuantityString(R.plurals.app_notif_tab_all_format, count, count))
            assertEquals("Active ($count)", resources.getQuantityString(R.plurals.app_notif_tab_active_format, count, count))
            assertEquals("Ignored ($count)", resources.getQuantityString(R.plurals.app_notif_tab_ignored_format, count, count))
        }

        assertEquals("EXISTING WEBSITES (0)", resources.getQuantityString(R.plurals.website_shortcuts_existing_header, 0, 0))
        assertEquals("EXISTING WEBSITE (1)", resources.getQuantityString(R.plurals.website_shortcuts_existing_header, 1, 1))
        assertEquals("EXISTING WEBSITES (2)", resources.getQuantityString(R.plurals.website_shortcuts_existing_header, 2, 2))
        assertEquals("EXISTING WEBSITES (5)", resources.getQuantityString(R.plurals.website_shortcuts_existing_header, 5, 5))

        assertEquals("0 shortcuts total", resources.getQuantityString(R.plurals.pinned_shortcuts_total, 0, 0))
        assertEquals("1 shortcut total", resources.getQuantityString(R.plurals.pinned_shortcuts_total, 1, 1))
        assertEquals("2 shortcuts total", resources.getQuantityString(R.plurals.pinned_shortcuts_total, 2, 2))
        assertEquals("5 shortcuts total", resources.getQuantityString(R.plurals.pinned_shortcuts_total, 5, 5))

        assertEquals(
            "0 applications currently ignored",
            resources.getQuantityString(R.plurals.settings_notif_per_app_ignored_count, 0, 0)
        )
        assertEquals(
            "1 application currently ignored",
            resources.getQuantityString(R.plurals.settings_notif_per_app_ignored_count, 1, 1)
        )
        assertEquals(
            "2 applications currently ignored",
            resources.getQuantityString(R.plurals.settings_notif_per_app_ignored_count, 2, 2)
        )
        assertEquals(
            "5 applications currently ignored",
            resources.getQuantityString(R.plurals.settings_notif_per_app_ignored_count, 5, 5)
        )

        assertEquals("0 items", resources.getQuantityString(R.plurals.add_to_folder_items_count, 0, 0))
        assertEquals("1 item", resources.getQuantityString(R.plurals.add_to_folder_items_count, 1, 1))
        assertEquals("2 items", resources.getQuantityString(R.plurals.add_to_folder_items_count, 2, 2))
        assertEquals("5 items", resources.getQuantityString(R.plurals.add_to_folder_items_count, 5, 5))

        assertEquals("Installed System & App Widgets (0)", resources.getQuantityString(R.plurals.widget_installed_count, 0, 0))
        assertEquals("Installed System & App Widget (1)", resources.getQuantityString(R.plurals.widget_installed_count, 1, 1))
        assertEquals("Installed System & App Widgets (2)", resources.getQuantityString(R.plurals.widget_installed_count, 2, 2))
        assertEquals("Installed System & App Widgets (5)", resources.getQuantityString(R.plurals.widget_installed_count, 5, 5))

        assertEquals("0 rows", resources.getQuantityString(R.plurals.folder_layout_rows_count_format, 0, 0))
        assertEquals("1 row", resources.getQuantityString(R.plurals.folder_layout_rows_count_format, 1, 1))
        assertEquals("2 rows", resources.getQuantityString(R.plurals.folder_layout_rows_count_format, 2, 2))
        assertEquals("5 rows", resources.getQuantityString(R.plurals.folder_layout_rows_count_format, 5, 5))

        assertEquals(
            "0 shortcuts may need to be re-added after reinstalling.",
            resources.getQuantityString(R.plurals.backup_warning_excluded_pwa_count, 0, 0)
        )
        assertEquals(
            "1 shortcut may need to be re-added after reinstalling.",
            resources.getQuantityString(R.plurals.backup_warning_excluded_pwa_count, 1, 1)
        )
        assertEquals(
            "2 shortcuts may need to be re-added after reinstalling.",
            resources.getQuantityString(R.plurals.backup_warning_excluded_pwa_count, 2, 2)
        )
        assertEquals(
            "5 shortcuts may need to be re-added after reinstalling.",
            resources.getQuantityString(R.plurals.backup_warning_excluded_pwa_count, 5, 5)
        )

        assertEquals(
            "0 widgets must be re-added after reinstalling.",
            resources.getQuantityString(R.plurals.backup_warning_excluded_widgets_count, 0, 0)
        )
        assertEquals(
            "1 widget must be re-added after reinstalling.",
            resources.getQuantityString(R.plurals.backup_warning_excluded_widgets_count, 1, 1)
        )
        assertEquals(
            "2 widgets must be re-added after reinstalling.",
            resources.getQuantityString(R.plurals.backup_warning_excluded_widgets_count, 2, 2)
        )
        assertEquals(
            "5 widgets must be re-added after reinstalling.",
            resources.getQuantityString(R.plurals.backup_warning_excluded_widgets_count, 5, 5)
        )

        // Two-argument (String, Int) plurals
        assertEquals("Work • 0 selected", resources.getQuantityString(R.plurals.add_to_folder_subtitle, 0, "Work", 0))
        assertEquals("Work • 1 selected", resources.getQuantityString(R.plurals.add_to_folder_subtitle, 1, "Work", 1))
        assertEquals("Work • 2 selected", resources.getQuantityString(R.plurals.add_to_folder_subtitle, 2, "Work", 2))
        assertEquals("Work • 5 selected", resources.getQuantityString(R.plurals.add_to_folder_subtitle, 5, "Work", 5))

        assertEquals("Games • 0 icons", resources.getQuantityString(R.plurals.rearrange_folder_subtitle, 0, "Games", 0))
        assertEquals("Games • 1 icon", resources.getQuantityString(R.plurals.rearrange_folder_subtitle, 1, "Games", 1))
        assertEquals("Games • 2 icons", resources.getQuantityString(R.plurals.rearrange_folder_subtitle, 2, "Games", 2))
        assertEquals("Games • 5 icons", resources.getQuantityString(R.plurals.rearrange_folder_subtitle, 5, "Games", 5))

        assertEquals("Carousel • 0 widgets", resources.getQuantityString(R.plurals.widget_options_subtitle_count, 0, "Carousel", 0))
        assertEquals("Carousel • 1 widget", resources.getQuantityString(R.plurals.widget_options_subtitle_count, 1, "Carousel", 1))
        assertEquals("Carousel • 2 widgets", resources.getQuantityString(R.plurals.widget_options_subtitle_count, 2, "Carousel", 2))
        assertEquals("Carousel • 5 widgets", resources.getQuantityString(R.plurals.widget_options_subtitle_count, 5, "Carousel", 5))
    }

    /**
     * Verifies that all 16 internal settings catalog items resolve resource titles, descriptions,
     * and comma-separated translatable search keywords without a LANGUAGE destination.
     */
    @Test
    fun testSearchCatalogKeywordsAndNoLanguageEntry() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals(16, DMR_LAUNCHER_SETTINGS_CATALOG.size)
        assertTrue(DMR_LAUNCHER_SETTINGS_CATALOG.none { it.destinationKey == "LANGUAGE" })

        val localizedCatalog = getLocalizedLauncherSettingsCatalog(context)
        assertEquals(16, localizedCatalog.size)
        for (item in localizedCatalog) {
            assertNotNull("titleResId missing for ${item.destinationKey}", item.titleResId)
            assertNotNull("descriptionResId missing for ${item.destinationKey}", item.descriptionResId)
            assertNotNull("keywordsResId missing for ${item.destinationKey}", item.keywordsResId)
            assertTrue("Title must be non-blank for ${item.destinationKey}", item.title.isNotBlank())
            assertTrue("Keywords must be non-empty for ${item.destinationKey}", item.keywords.isNotEmpty())
        }

        val appearanceMatch = filterSearchResults(
            searchQuery = "Launcher Appearance Settings",
            allShortcuts = emptyList(),
            allAppShortcuts = emptyList(),
            deviceSettings = emptyList(),
            allAppActivities = emptyList(),
            searchHistory = emptyList(),
            launcherSettingsCatalog = localizedCatalog
        )
        assertEquals("LAUNCHER_APPEARANCE", appearanceMatch.matchedLauncherSettings.firstOrNull()?.destinationKey)

        val burnInMatch = filterSearchResults(
            searchQuery = "burn-in",
            allShortcuts = emptyList(),
            allAppShortcuts = emptyList(),
            deviceSettings = emptyList(),
            allAppActivities = emptyList(),
            searchHistory = emptyList(),
            launcherSettingsCatalog = localizedCatalog
        )
        assertEquals("DISPLAY_BEHAVIOUR", burnInMatch.matchedLauncherSettings.firstOrNull()?.destinationKey)

        val oledMatch = filterSearchResults(
            searchQuery = "oled",
            allShortcuts = emptyList(),
            allAppShortcuts = emptyList(),
            deviceSettings = emptyList(),
            allAppActivities = emptyList(),
            searchHistory = emptyList(),
            launcherSettingsCatalog = localizedCatalog
        )
        assertTrue(oledMatch.matchedLauncherSettings.any { it.destinationKey == "DISPLAY_BEHAVIOUR" })

        val widgetConfigMatch = filterSearchResults(
            searchQuery = "Widget Configuration",
            allShortcuts = emptyList(),
            allAppShortcuts = emptyList(),
            deviceSettings = emptyList(),
            allAppActivities = emptyList(),
            searchHistory = emptyList(),
            launcherSettingsCatalog = localizedCatalog
        )
        assertEquals("WIDGET_CONFIGURATION", widgetConfigMatch.matchedLauncherSettings.firstOrNull()?.destinationKey)
    }

    /**
     * Verifies that SettingsHubContent omits any Language option and SettingsSubScreen no longer
     * exposes a LANGUAGE destination, while preserving British English section titles.
     */
    @Test
    fun testSettingsHubOmitsLanguageOptionAndPreservesBritishEnglish() {
        assertTrue(SettingsSubScreen.entries.none { it.name == "LANGUAGE" })

        composeTestRule.setContent {
            MaterialTheme {
                SettingsHubContent(
                    draftSettings = LauncherSettings(hasCompletedTutorial = true),
                    hubScrollState = rememberScrollState(),
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {},
                    onNavigateSubScreen = {},
                    onOpenTutorial = {},
                    onExportBackup = {},
                    onImportBackup = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Language").assertDoesNotExist()
        val launcherAppearanceNode = composeTestRule.onNodeWithText("Launcher Appearance").assertExists()
        val displayBehaviourNode = composeTestRule.onNodeWithText("Display & Behaviour").assertExists()
        val iconAppearanceNode = composeTestRule.onNodeWithText("Icon & Label Appearance").assertExists()
        val notificationIndicatorsNode = composeTestRule.onNodeWithText("Notification Indicators").assertExists()
        composeTestRule.onNodeWithText("Widget Configuration").assertExists()

        val launcherTop = launcherAppearanceNode.fetchSemanticsNode().positionInRoot.y
        val displayTop = displayBehaviourNode.fetchSemanticsNode().positionInRoot.y
        val iconTop = iconAppearanceNode.fetchSemanticsNode().positionInRoot.y
        val notifTop = notificationIndicatorsNode.fetchSemanticsNode().positionInRoot.y
        assertTrue(launcherTop < displayTop)
        assertTrue(displayTop < iconTop)
        assertTrue(iconTop < notifTop)
    }

    /**
     * Verifies that SettingsHubContent replaces the Play Store review button with the
     * Star on GitHub action opening the open-source repository.
     */
    @Test
    fun testSettingsHubUsesGitHubStarButtonInsteadOfPlayStore() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val startedIntents = mutableListOf<android.content.Intent>()
        val capturingContext = object : android.content.ContextWrapper(baseContext) {
            override fun startActivity(intent: android.content.Intent) {
                startedIntents.add(intent)
            }
        }

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalContext provides capturingContext
                ) {
                    SettingsHubContent(
                        draftSettings = LauncherSettings(hasCompletedTutorial = true),
                        hubScrollState = rememberScrollState(),
                        onOpenCategoryManager = {},
                        onOpenWebsiteShortcutManager = {},
                        onOpenHiddenAppsManager = {},
                        onNavigateSubScreen = {},
                        onOpenTutorial = {},
                        onExportBackup = {},
                        onImportBackup = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("leave_review_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Leave a Review on Google Play").assertDoesNotExist()

        val starButton = composeTestRule.onNodeWithTag("star_github_button")
        starButton.assertExists()
        composeTestRule.onNodeWithText("Star DMR Launcher OSS on GitHub").assertExists()

        starButton.performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val startedIntent = startedIntents.lastOrNull()
        assertNotNull("Clicking Star on GitHub should launch browser intent", startedIntent)
        assertEquals(android.content.Intent.ACTION_VIEW, startedIntent!!.action)
        assertEquals("https://github.com/dmrdev727/dmr-launcher-oss", startedIntent.dataString)
    }

    /**
     * Verifies that legacy `appLanguage` keys remaining in upgraded users' SharedPreferences or
     * JSON backup files are safely ignored during deserialisation and omitted from new exports.
     */
    @Test
    fun testLegacyAppLanguageKeysInPrefsAndBackupAreSafelyIgnored() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_legacy_lang_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .clear()
            .putString("appLanguage", "ja")
            .putString("app_language", "en-US")
            .putBoolean("hasCompletedTutorial", true)
            .commit()

        try {
            val serializer = LauncherSettingsSerializer(context, prefs)
            val loadedSettings = serializer.loadSettings()
            assertTrue(loadedSettings.hasCompletedTutorial)
            serializer.saveSettings(loadedSettings)
        } finally {
            prefs.edit().clear().commit()
        }

        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val backupManager = LauncherBackupManager(db.dmrDao())
            val legacyBackupJson = """
                {
                  "backupSchemaVersion": 2,
                  "settings": {
                    "appLanguage": "ja",
                    "uncategorisedCategoryName": "Utilities",
                    "dockSlotCount": 4
                  },
                  "dockSlots": [],
                  "folders": [],
                  "folderItems": [],
                  "websiteShortcuts": [],
                  "pinnedShortcuts": [],
                  "categories": [],
                  "categoryMappings": [],
                  "searchHistory": []
                }
            """.trimIndent()

            var restoredSettings = LauncherSettings()
            backupManager.importFullBackupJson(
                jsonString = legacyBackupJson,
                updateSettings = { transform -> restoredSettings = transform(restoredSettings) },
                saveSearchHistory = {}
            )

            assertEquals("Utilities", restoredSettings.uncategorisedCategoryName)
            assertEquals(4, restoredSettings.dockSlotCount)

            val exportedJson = backupManager.exportFullBackupJson(restoredSettings, emptyList())
            val exportedSettingsObj = JSONObject(exportedJson).getJSONObject("settings")
            assertFalse("New backups must not emit deprecated appLanguage key", exportedSettingsObj.has("appLanguage"))
        } finally {
            db.close()
        }
    }

    /**
     * Preserved CUJ: Verifies that DockSetupConfirmationDialog renders British English copy and
     * invokes both confirmation actions reliably.
     */
    @Test
    fun testDockSetupDialogRendering() {
        var populateClicked = false
        var keepEmptyClicked = false

        composeTestRule.setContent {
            MaterialTheme {
                DockSetupConfirmationDialog(
                    onConfirmPopulate = { populateClicked = true },
                    onKeepEmpty = { keepEmptyClicked = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Set Up Your Dock").assertExists()
        composeTestRule.onNodeWithTag("dock_setup_populate_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Populate button should invoke callback", populateClicked)
        assertFalse(keepEmptyClicked)
    }

    /**
     * Preserved CUJ: Verifies that SearchResultOptionsDialog exposes 'Hide app' when visible
     * and 'Unhide app' when already hidden, invoking the respective callback.
     */
    @Test
    fun testSearchResultOptionsDialogHideAndUnhideApp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testApp = LauncherShortcut.App(
            id = "com.test.sample",
            label = "Sample App",
            packageName = "com.test.sample",
            className = "com.test.sample.MainActivity"
        )

        var hideAppCalled = false
        var unhideAppCalled = false

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    SearchResultOptionsDialog(
                        shortcut = testApp,
                        context = context,
                        settings = LauncherSettings(),
                        onDismiss = {},
                        onHideApp = { hideAppCalled = true },
                        onUnhideApp = { unhideAppCalled = true },
                        isHidden = false
                    )
                    SearchResultOptionsDialog(
                        shortcut = testApp,
                        context = context,
                        settings = LauncherSettings(),
                        onDismiss = {},
                        onHideApp = { hideAppCalled = true },
                        onUnhideApp = { unhideAppCalled = true },
                        isHidden = true
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_option_hide_app").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Hide app callback should be triggered", hideAppCalled)

        composeTestRule.onNodeWithTag("dialog_option_unhide_app").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Unhide app callback should be triggered", unhideAppCalled)
    }

    /**
     * Verifies that the standalone 'Reset App Shortcuts' menu entry row is removed from all
     * long-press context menus (App Drawer, Search Results, Dock, and Dock Folder items) while
     * the compact header reset icon button and its callback remain intact.
     */
    @Test
    fun testStandaloneResetShortcutsMenuRowRemovedAcrossAllContextMenus() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testApp = LauncherShortcut.App(
            id = "com.example.browser",
            label = "Browser",
            packageName = "com.example.browser",
            className = "com.example.browser.MainActivity"
        )

        // 1. App Drawer ContextMenuOverlay
        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    ContextMenuOverlay(
                        targetShortcut = testApp,
                        categories = emptyList(),
                        onDismiss = {},
                        onOpenSettings = {},
                        onOpenWallpaper = {},
                        onResetAppShortcuts = {}
                    )
                    SearchResultOptionsDialog(
                        shortcut = testApp,
                        context = context,
                        settings = LauncherSettings(),
                        onDismiss = {},
                        onHideApp = {},
                        onResetAppShortcuts = {}
                    )
                    HomeScreenContextMenu(
                        settings = LauncherSettings(),
                        selectedDockSlotIndex = 0,
                        selectedDockContent = DockSlotContent.SingleShortcut(testApp),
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
                        onOpenWidgetConfiguration = {},
                        onResetAppShortcuts = {}
                    )
                    FolderContextMenuDialog(
                        shortcut = testApp,
                        context = context,
                        onDismiss = {},
                        onOpen = {},
                        onRemoveRequest = {},
                        onResetAppShortcuts = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("context_menu_reset_shortcuts").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dialog_option_reset_shortcuts").assertDoesNotExist()
        composeTestRule.onNodeWithText("Reset App Shortcuts").assertDoesNotExist()
        // Core menu items remain present
        composeTestRule.onNodeWithTag("dialog_option_app_info").assertExists()
        composeTestRule.onNodeWithTag("dock_menu_app_info").assertExists()
        composeTestRule.onNodeWithTag("folder_menu_app_info").assertExists()
    }

    /**
     * Preserved CUJ: Verifies that the compact header reset icon button in DynamicShortcutsSection
     * remains visible next to 'Shortcuts' and invokes the reset callback when clicked.
     */
    @Test
    fun testDynamicShortcutsHeaderResetButtonRemainsFunctional() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleShortcut = DynamicAppShortcut(
            id = "com.example.browser_new_tab",
            packageName = "com.example.browser",
            shortcutId = "new_tab",
            shortLabel = "New tab",
            longLabel = "Open a new tab",
            appName = "Browser",
            iconBitmap = null,
            intent = null
        )
        var resetInvoked = false

        composeTestRule.setContent {
            MaterialTheme {
                DynamicShortcutsSection(
                    context = context,
                    dynamicShortcuts = listOf(sampleShortcut),
                    onDismiss = {},
                    onHideShortcut = { _, _ -> },
                    onResetShortcuts = { resetInvoked = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Shortcuts").assertExists()
        composeTestRule.onNodeWithText("Open a new tab").assertExists()
        composeTestRule.onNodeWithContentDescription("Reset App Shortcuts").assertExists()
        composeTestRule.onNodeWithTag("dynamic_shortcuts_reset_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Header reset icon button should invoke onResetShortcuts", resetInvoked)
    }

    /**
     * Preserved CUJ: Verifies RearrangeFolderDialog renders pluralised icon counts and completes
     * the Save Layout confirmation flow.
     */
    @Test
    @Config(qualifiers = "w600dp-h1000dp")
    fun testRearrangeFolderDialogPluralSubtitleAndSaveConfirmation() {
        val app1 = LauncherShortcut.App(
            id = "com.example.app1",
            label = "App One",
            packageName = "com.example.app1",
            className = "com.example.app1.MainActivity"
        )
        val app2 = LauncherShortcut.App(
            id = "com.example.app2",
            label = "App Two",
            packageName = "com.example.app2",
            className = "com.example.app2.MainActivity"
        )
        val folder = DockSlotContent.Folder(
            folderId = 1L,
            name = "Games",
            items = listOf(app1, app2)
        )
        var savedCount: Int? = null
        var dismissed = false

        composeTestRule.setContent {
            MaterialTheme {
                RearrangeFolderDialog(
                    folder = folder,
                    settings = LauncherSettings(),
                    onDismiss = { dismissed = true },
                    onSaveLayout = { reordered -> savedCount = reordered.size }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Edit Folder Layout").assertExists()
        composeTestRule.onNodeWithText("Games • 2 icons").assertExists()
        composeTestRule.onNodeWithContentDescription("Close").assertExists()

        composeTestRule.onNodeWithText("Save Layout").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Confirm New Layout").assertExists()
        composeTestRule.onNodeWithText("Are you sure you want to save the new icon order for 'Games'?").assertExists()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, savedCount)
        assertTrue(dismissed)
    }

    @Test
    @Config(qualifiers = "w600dp-h1000dp")
    fun testRearrangeFolderDialogSimplifiedLayoutAndReorderingInputs() {
        val app1 = LauncherShortcut.App(
            id = "com.example.alpha",
            label = "Alpha App",
            packageName = "com.example.alpha",
            className = "com.example.alpha.MainActivity"
        )
        val app2 = LauncherShortcut.App(
            id = "com.example.beta",
            label = "Beta App",
            packageName = "com.example.beta",
            className = "com.example.beta.MainActivity"
        )
        val app3 = LauncherShortcut.App(
            id = "com.example.gamma",
            label = "Gamma App",
            packageName = "com.example.gamma",
            className = "com.example.gamma.MainActivity"
        )
        val folder = DockSlotContent.Folder(
            folderId = 2L,
            name = "Tools",
            items = listOf(app1, app2, app3)
        )
        var savedOrder: List<String> = emptyList()

        composeTestRule.setContent {
            MaterialTheme {
                RearrangeFolderDialog(
                    folder = folder,
                    settings = LauncherSettings(folderColumns = 3, enableAnimations = false),
                    onDismiss = {},
                    onSaveLayout = { reordered -> savedOrder = reordered.map { it.id } }
                )
            }
        }

        composeTestRule.waitForIdle()

        // 1. App icons and left/right arrows are displayed
        composeTestRule.onNodeWithTag("app_icon_${app1.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_icon_${app2.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_icon_${app3.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_reorder_move_earlier_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_reorder_move_later_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_reorder_move_earlier_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_reorder_move_later_1").assertIsDisplayed()

        // 2. App icon labels, location numbers, and 6-dot drag icons are removed
        composeTestRule.onNodeWithText("Alpha App").assertDoesNotExist()
        composeTestRule.onNodeWithText("Beta App").assertDoesNotExist()
        composeTestRule.onNodeWithText("Gamma App").assertDoesNotExist()
        composeTestRule.onNodeWithText("1").assertDoesNotExist()
        composeTestRule.onNodeWithText("2").assertDoesNotExist()
        composeTestRule.onNodeWithText("3").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Hold and drag").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Moving").assertDoesNotExist()

        // 3. Left/Right arrow buttons still reorder items as expected
        composeTestRule.onNodeWithTag("folder_reorder_move_later_0").performClick()
        composeTestRule.waitForIdle()
        // Order should now be: Beta (0), Alpha (1), Gamma (2)
        val card1CenterBeforeDrag = composeTestRule.onNodeWithTag("folder_reorder_card_1").fetchSemanticsNode().boundsInRoot.center
        val card2CenterBeforeDrag = composeTestRule.onNodeWithTag("folder_reorder_card_2").fetchSemanticsNode().boundsInRoot.center

        // 4. Long-press drag input still reorders items (drag item at index 1 to index 2)
        val card1Node = composeTestRule.onNodeWithTag("folder_reorder_card_1")
        val deltaX = card2CenterBeforeDrag.x - card1CenterBeforeDrag.x
        val deltaY = card2CenterBeforeDrag.y - card1CenterBeforeDrag.y
        card1Node.performTouchInput {
            down(center)
            advanceEventTime(700L)
            moveBy(androidx.compose.ui.geometry.Offset(deltaX, deltaY))
            up()
        }
        composeTestRule.waitForIdle()

        // Confirm and save -> expected final order: Beta, Gamma, Alpha
        composeTestRule.onNodeWithText("Save Layout").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf(app2.id, app3.id, app1.id), savedOrder)
    }

    /**
     * Preserved CUJ: Verifies that launching a missing application shows the British English
     * error Toast message via AppLaunchHelper.
     */
    @Test
    fun testAppLaunchHelperWarningToastShowsInBritishEnglish() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val result = AppLaunchHelper.launchApp(
            context = appContext,
            packageName = "com.nonexistent.fake.app",
            appName = "CustomApp"
        )
        assertFalse("Launch should return false for nonexistent app", result)
        assertEquals(
            "Unable to open CustomApp. Application may be updating or disabled.",
            ShadowToast.getTextOfLatestToast()
        )
    }
}
