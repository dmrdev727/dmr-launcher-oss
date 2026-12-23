package com.example

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.DmrDatabase
import com.example.data.model.AppCategoryEntity
import com.example.data.model.CategoryMappingEntity
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.SearchHistoryItem
import com.example.data.model.WebsiteShortcutEntity
import com.example.data.repository.LauncherBackupManager
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Comprehensive verification of backup export, schema v3 round-trip completeness,
 * v1/v2/partial backward compatibility, and atomic rollback guarantees on malformed backups.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherBackupManagerTest {

    @Test
    fun testFullV3RoundTripPreservesEveryLauncherSettingEntityAndHistory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val dao = db.dmrDao()
            val backupManager = LauncherBackupManager(dao)

            // Every single one of the 109 LauncherSettings fields set to a non-default value
            val fullyCustomSettings = LauncherSettings(
                isSubscribedPro = true,
                hasCompletedTutorial = true,
                appWidgetId = 42,
                appWidgetIds = listOf(42, 84, 126),
                widgetLayoutMode = "CAROUSEL",
                disableLauncherSwipesOnWidgets = true,
                hideCarouselPageIndicator = true,
                widgetPosition = "BOTTOM",
                widgetPadding = "SMALL",
                widgetHeightDp = 360,
                widgetSlotCount = 4,
                topWidgetType = "CLOCK",
                bottomWidgetType = "CALENDAR",
                orientationMode = "FIXED_PORTRAIT",
                orientationLock = "PORTRAIT",
                showHomeAppNames = true,
                showSwipeUpIndicator = false,
                homeDockButtonsMode = "BOTH",
                hideEmptyDockIcon = true,
                disableEmptyDockTap = true,
                dockSlotCount = 6,
                dockRowCount = 2,
                folderColumns = 4,
                folderWindowLocation = "RIGHT",
                folderWindowHeightMode = "FIXED_ROWS",
                folderWindowMaxRows = 5,
                showFolderTitleName = false,
                showFolderAddButton = false,
                showFolderReorderButton = false,
                showFolderCloseButton = false,
                appDrawerRows = 8,
                appDrawerColumns = 5,
                portraitAppDrawerRows = 7,
                portraitAppDrawerColumns = 5,
                landscapeAppDrawerRows = 4,
                landscapeAppDrawerColumns = 8,
                showDrawerAppNames = false,
                enableVerticalAppDrawer = true,
                appDrawerPageLayout = "VERTICAL",
                portraitListColumns = 3,
                landscapeListColumns = 5,
                appDrawerSearchPosition = "BOTTOM",
                uncategorisedCategoryOrder = 3,
                uncategorisedCategoryName = "General",
                isBurnInProtectionEnabled = false,
                isLaunchDeterrentEnabled = false,
                deterrentSaturationPercent = 25,
                themeMode = "LIGHT",
                homeStatusBarMode = "DARK",
                uiStyle = "Hexagonal",
                wallpaperColorHex = "#112233",
                wallpaperColorLightHex = "#F8FAFC",
                useSystemWallpaper = false,
                useSystemWallpaperLight = false,
                enableWallpaperGradientTint = true,
                enableWallpaperGradientTintLight = true,
                wallpaperGradientTintColorHex = "#22C55E",
                wallpaperGradientTintColorLightHex = "#0EA5E9",
                hiddenAppPackages = setOf("com.example.hidden", "com.example.suite/com.example.suite.Alt"),
                hiddenWebShortcutIds = setOf(101L, 202L),
                hiddenAppShortcutKeys = setOf("com.example.notes_new_note"),
                customAppLabels = mapOf(
                    "com.example.camera" to "Pro Camera",
                    "com.example.suite/com.example.suite.SecondActivity" to "Spreadsheet Tool"
                ),
                themeColorHex = "#EC4899",
                themeColorLightHex = "#10B981",
                iconScalePercent = 115,
                iconLabelFontSizeSp = 14,
                enableLabelTextWrapping = false,
                iconSaturationPercent = 70,
                iconHueShiftDegrees = 18.5f,
                enableGlobalIconColorFilter = true,
                globalIconColorHex = "#F59E0B",
                iconColorFilterRedPercent = 85,
                iconColorFilterGreenPercent = 75,
                iconColorFilterBluePercent = 65,
                launchAnimationType = "Zoom",
                animationSpeedMultiplier = "Fast (0.5x)",
                folderAnimationType = "Fade",
                appDrawerTransitionCurve = "Linear Slide",
                enableIconPressAnimation = false,
                enableAnimations = false,
                navBarColorHex = "#14B8A6",
                navBarColorLightHex = "#F43F5E",
                statusBarColorHex = "#1E293B",
                statusBarOpacity = 0.75f,
                dockWidgetOpacity = 0.45f,
                dockBottomPaddingDp = 32,
                enableSwipeToSearch = false,
                searchEnterKeyAction = "Launch Web Search",
                enableSearchHistory = false,
                searchHistoryQuantity = 12,
                showSearchFilterBar = false,
                searchFilterShowHistory = false,
                searchFilterShowApps = false,
                searchFilterShowAppShortcuts = false,
                searchFilterShowLauncherSettings = false,
                searchFilterShowDeviceSettings = true,
                searchFilterShowAppActivities = true,
                searchFilterShowWebSearch = false,
                enableAdaptiveIcons = false,
                enableLegacyAdaptiveIcons = true,
                adaptiveIconShape = "Flower",
                enableThemedAdaptiveIcons = true,
                enableNotificationIndicators = true,
                notificationIndicatorStyle = "Outline",
                notificationIndicatorColorHex = "#38BDF8",
                enableDrawerNotificationIndicators = true,
                notificationDotSizePercent = 140,
                enableNotificationDotPulseAnimation = false,
                notificationFilterMessages = false,
                notificationFilterCalls = false,
                notificationFilterSystem = true,
                notificationFilterMedia = true,
                notificationFilterSilent = true,
                notificationFilterOngoing = true,
                notificationFilterOther = false,
                ignoredNotificationPackages = listOf("com.example.noisy", "com.example.spam"),
                showAppDrawerNotificationContextMenu = false,
                recentCustomColorsHex = listOf("#112233", "#445566", "#AA00FF")
            )

            // Populate all 7 Room collections, including out-of-ID category displayOrder & website timestamp
            val dockSlots = listOf(
                DockSlotEntity(slotIndex = 0, itemType = "APP", targetId = "com.example.camera"),
                DockSlotEntity(slotIndex = 1, itemType = "WEBSITE", targetId = "101"),
                DockSlotEntity(slotIndex = 2, itemType = "FOLDER", targetId = "10"),
                DockSlotEntity(slotIndex = 3, itemType = "EMPTY", targetId = "")
            )
            val folders = listOf(
                FolderEntity(id = 10L, name = "Utilities"),
                FolderEntity(id = 11L, name = "Reading")
            )
            val folderItems = listOf(
                FolderItemEntity(id = 1L, folderId = 10L, itemType = "APP", targetId = "com.example.calc", displayOrder = 0),
                FolderItemEntity(id = 2L, folderId = 10L, itemType = "WEBSITE", targetId = "101", displayOrder = 1)
            )
            val webShortcuts = listOf(
                WebsiteShortcutEntity(
                    id = 101L,
                    title = "Example News",
                    url = "https://news.example.org",
                    iconColorHex = "#0284C7",
                    createdTimestamp = 1700000123456L
                )
            )
            val pinnedShortcuts = listOf(
                PinnedShortcutEntity(
                    id = 50L,
                    shortcutId = "compose_email",
                    packageName = "com.example.mail",
                    label = "New Email",
                    appName = "Mail",
                    iconPath = "/data/user/0/com.example/files/pinned_50.png",
                    categoryId = 2L,
                    folderId = 10L,
                    isHidden = true,
                    createdTimestamp = 1700000654321L
                ),
                PinnedShortcutEntity(
                    id = 51L,
                    shortcutId = "quick_note",
                    packageName = "com.example.notes",
                    label = "Quick Note",
                    appName = "Notes",
                    iconPath = null,
                    categoryId = null,
                    folderId = null,
                    isHidden = false,
                    createdTimestamp = 1700000777888L
                )
            )
            // Custom displayOrder inverted relative to primary-key id
            val categories = listOf(
                AppCategoryEntity(id = 3L, name = "Work", displayOrder = 0),
                AppCategoryEntity(id = 2L, name = "Media", displayOrder = 2),
                AppCategoryEntity(id = 1L, name = "Games", displayOrder = 5)
            )
            val categoryMappings = listOf(
                CategoryMappingEntity(packageName = "com.example.camera", categoryId = 2L),
                CategoryMappingEntity(packageName = "com.example.suite/com.example.suite.SecondActivity", categoryId = 3L)
            )
            val searchHistory = listOf(
                SearchHistoryItem.AppItem("com.example.camera", "Pro Camera", "com.example.camera.Main", 1001L),
                SearchHistoryItem.WebItem("https://news.example.org", "Example News", 101L, 1002L),
                SearchHistoryItem.SearchQueryItem("weather", 1003L),
                SearchHistoryItem.ActivityItem("com.example.settings", "com.example.settings.Wifi", "Wi-Fi", "Settings", 1004L),
                SearchHistoryItem.SettingItem("Theme Mode", "Dark or Light", "dmr://theme", 1005L),
                SearchHistoryItem.AppShortcutItem("com.example.notes", "new_note", "New Note", "Notes", 1006L)
            )

            dao.applyBackupData(
                dockSlots = dockSlots,
                folders = folders,
                folderItems = folderItems,
                websiteShortcuts = webShortcuts,
                pinnedShortcuts = pinnedShortcuts,
                categories = categories,
                categoryMappings = categoryMappings
            )

            val exportedJson = backupManager.exportFullBackupJson(fullyCustomSettings, searchHistory)
            val parsedRoot = JSONObject(exportedJson)
            assertEquals(LauncherBackupManager.CURRENT_BACKUP_SCHEMA_VERSION, parsedRoot.getInt("backupSchemaVersion"))

            // Wipe Room DB cleanly before restoring
            dao.applyBackupData(
                dockSlots = emptyList(),
                folders = emptyList(),
                folderItems = emptyList(),
                websiteShortcuts = emptyList(),
                pinnedShortcuts = emptyList(),
                categories = emptyList(),
                categoryMappings = emptyList()
            )

            var restoredSettings = LauncherSettings()
            var restoredHistory: List<SearchHistoryItem> = emptyList()
            backupManager.importFullBackupJson(
                jsonString = exportedJson,
                updateSettings = { transform -> restoredSettings = transform(restoredSettings) },
                saveSearchHistory = { history -> restoredHistory = history }
            )

            // Every single one of the 109 LauncherSettings fields must match
            assertEquals(fullyCustomSettings, restoredSettings)

            // Every Room table and column must match
            assertEquals(dockSlots, dao.getAllDockSlotsList())
            assertEquals(folders, dao.getAllFoldersList())
            assertEquals(folderItems, dao.getAllFolderItemsList())
            assertEquals(webShortcuts, dao.getAllWebsiteShortcutsList())
            assertEquals(
                pinnedShortcuts.sortedBy { it.label },
                dao.getAllPinnedShortcutsList()
            )
            assertEquals(categories, dao.getAllCategoriesList())
            assertEquals(categoryMappings.toSet(), dao.getAllCategoryMappingsList().toSet())
            assertEquals(searchHistory, restoredHistory)
        } finally {
            db.close()
        }
    }

    @Test
    fun testBackwardCompatibilityWithLegacyV1RootLevelJson() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val backupManager = LauncherBackupManager(db.dmrDao())

            // Existing light-mode settings that were NOT present in v1 backups must survive intact
            var currentSettings = LauncherSettings(
                hasCompletedTutorial = true,
                wallpaperColorLightHex = "#E2E8F0",
                useSystemWallpaperLight = false,
                enableWallpaperGradientTintLight = true,
                wallpaperGradientTintColorLightHex = "#0284C7",
                themeColorLightHex = "#059669",
                navBarColorLightHex = "#DB2777"
            )

            val v1Json = JSONObject().apply {
                put("themeMode", "DARK")
                put("dockSlotCount", 4)
                put("appWidgetId", 77) // Legacy single widget ID without appWidgetIds array
                put("hiddenAppPackages", JSONArray(listOf("com.example.secret")))
                put("hiddenWebShortcutIds", JSONArray(listOf(5, 9))) // Numeric array in early builds
                put("dockSlots", JSONArray().apply {
                    put(JSONObject().apply {
                        put("slotIndex", 0)
                        put("itemType", "APP")
                        put("targetId", "com.example.dialer")
                    })
                })
                put("websiteShortcuts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("id", 5L)
                        put("title", "Docs")
                        put("url", "https://docs.example.com")
                    })
                })
                put("pinnedShortcuts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("id", 3L)
                        put("shortcutId", "sc_1")
                        put("packageName", "com.example.chat")
                        put("label", "Direct Chat")
                    })
                })
                put("categories", JSONArray().apply {
                    put(JSONObject().apply {
                        put("id", 1L)
                        put("name", "Social")
                    })
                    put(JSONObject().apply {
                        put("id", 2L)
                        put("name", "Tools")
                    })
                })
            }.toString()

            backupManager.importFullBackupJson(
                jsonString = v1Json,
                updateSettings = { transform -> currentSettings = transform(currentSettings) },
                saveSearchHistory = {}
            )

            assertEquals("DARK", currentSettings.themeMode)
            assertEquals(4, currentSettings.dockSlotCount)
            assertEquals(77, currentSettings.appWidgetId)
            assertEquals(listOf(77), currentSettings.appWidgetIds)
            assertEquals(setOf("com.example.secret"), currentSettings.hiddenAppPackages)
            assertEquals(setOf(5L, 9L), currentSettings.hiddenWebShortcutIds)

            // Newer omitted light-mode & tutorial fields fall back gracefully to existing state
            assertTrue(currentSettings.hasCompletedTutorial)
            assertEquals("#E2E8F0", currentSettings.wallpaperColorLightHex)
            assertFalse(currentSettings.useSystemWallpaperLight)
            assertTrue(currentSettings.enableWallpaperGradientTintLight)
            assertEquals("#0284C7", currentSettings.wallpaperGradientTintColorLightHex)
            assertEquals("#059669", currentSettings.themeColorLightHex)
            assertEquals("#DB2777", currentSettings.navBarColorLightHex)

            val restoredCats = db.dmrDao().getAllCategoriesList()
            assertEquals(2, restoredCats.size)
            assertEquals(0, restoredCats[0].displayOrder)
            assertEquals(0, restoredCats[1].displayOrder)

            val restoredWebs = db.dmrDao().getAllWebsiteShortcutsList()
            assertEquals(1, restoredWebs.size)
            assertEquals("Docs", restoredWebs[0].title)
            assertEquals("#D0BCFF", restoredWebs[0].iconColorHex)
            assertTrue(restoredWebs[0].createdTimestamp > 0L)

            val restoredPinned = db.dmrDao().getAllPinnedShortcutsList()
            assertEquals(1, restoredPinned.size)
            assertEquals("com.example.chat", restoredPinned[0].appName)
            assertFalse(restoredPinned[0].isHidden)
        } finally {
            db.close()
        }
    }

    @Test
    fun testBackwardCompatibilityWithV2PartialBackupAndExplicitEmptyWidgetId() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val dao = db.dmrDao()
            val backupManager = LauncherBackupManager(dao)

            // Seed pre-existing Room state
            val initialCategory = AppCategoryEntity(id = 9L, name = "Existing Cat", displayOrder = 1)
            dao.insertCategory(initialCategory)
            dao.insertDockSlot(DockSlotEntity(slotIndex = 0, itemType = "APP", targetId = "com.example.old"))

            var currentSettings = LauncherSettings(
                appWidgetId = 99,
                appWidgetIds = listOf(99, 100),
                widgetHeightDp = 240
            )
            var historyUpdated = false

            // v2 partial backup: explicitly clears widget via appWidgetId=-1 without appWidgetIds,
            // replaces dockSlots, and omits categories + searchHistory
            val v2PartialJson = JSONObject().apply {
                put("backupSchemaVersion", 2)
                put("settings", JSONObject().apply {
                    put("appWidgetId", -1)
                    put("widgetHeightDp", 300)
                    put("hideCarouselPageIndicator", true)
                })
                put("dockSlots", JSONArray().apply {
                    put(JSONObject().apply {
                        put("slotIndex", 0)
                        put("itemType", "APP")
                        put("targetId", "com.example.new")
                    })
                })
            }.toString()

            backupManager.importFullBackupJson(
                jsonString = v2PartialJson,
                updateSettings = { transform -> currentSettings = transform(currentSettings) },
                saveSearchHistory = { historyUpdated = true }
            )

            assertEquals(-1, currentSettings.appWidgetId)
            assertEquals(emptyList<Int>(), currentSettings.appWidgetIds)
            assertEquals(300, currentSettings.widgetHeightDp)
            assertTrue(currentSettings.hideCarouselPageIndicator)

            // Included dockSlots updated, omitted categories & searchHistory left untouched
            assertEquals(
                listOf(DockSlotEntity(slotIndex = 0, itemType = "APP", targetId = "com.example.new")),
                dao.getAllDockSlotsList()
            )
            assertEquals(listOf(initialCategory), dao.getAllCategoriesList())
            assertFalse(historyUpdated)
        } finally {
            db.close()
        }
    }

    @Test
    fun testMalformedBackupAbortsAtomicallyWithoutCorruptingExistingState() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val dao = db.dmrDao()
            val backupManager = LauncherBackupManager(dao)

            val originalSlot = DockSlotEntity(slotIndex = 0, itemType = "APP", targetId = "com.example.keep")
            val originalCategory = AppCategoryEntity(id = 4L, name = "Keep Me", displayOrder = 2)
            dao.insertDockSlot(originalSlot)
            dao.insertCategory(originalCategory)

            val originalSettings = LauncherSettings(themeMode = "LIGHT", dockSlotCount = 5)
            var currentSettings = originalSettings
            var historyCallbackInvoked = false

            // Valid settings + dockSlots, followed by invalid categoryMappings entry missing packageName
            val brokenJson = JSONObject().apply {
                put("backupSchemaVersion", 3)
                put("settings", JSONObject().apply {
                    put("themeMode", "DARK")
                    put("dockSlotCount", 7)
                })
                put("dockSlots", JSONArray().apply {
                    put(JSONObject().apply {
                        put("slotIndex", 0)
                        put("itemType", "APP")
                        put("targetId", "com.example.should_not_apply")
                    })
                })
                put("categoryMappings", JSONArray().apply {
                    put(JSONObject().apply {
                        // Intentionally omit required "packageName"
                        put("categoryId", 4L)
                    })
                })
            }.toString()

            try {
                backupManager.importFullBackupJson(
                    jsonString = brokenJson,
                    updateSettings = { transform -> currentSettings = transform(currentSettings) },
                    saveSearchHistory = { historyCallbackInvoked = true }
                )
                fail("Expected JSONException when categoryMappings element misses packageName")
            } catch (_: JSONException) {
                // Expected failure before committing any changes
            }

            assertEquals(originalSettings, currentSettings)
            assertFalse(historyCallbackInvoked)
            assertEquals(listOf(originalSlot), dao.getAllDockSlotsList())
            assertEquals(listOf(originalCategory), dao.getAllCategoriesList())
        } finally {
            db.close()
        }
    }
}
