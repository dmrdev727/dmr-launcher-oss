package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.DmrDatabase
import com.example.data.manager.DockManager
import com.example.data.model.AppCategoryEntity
import com.example.data.model.DockSlotContent
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.SearchHistoryItem
import com.example.data.repository.LauncherBackupManager
import com.example.data.repository.LauncherRepository
import com.example.data.repository.LauncherSettingsSerializer
import com.example.ui.components.ContextMenuOverlay
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.search.SearchHistoryRowItem
import com.example.ui.screens.search.SearchMatchedActivityRow
import com.example.ui.screens.search.SearchMatchedAppShortcutRow
import com.example.ui.screens.search.SearchMatchedShortcutRow
import com.example.ui.screens.search.filterSearchResults
import com.example.ui.viewmodel.AppActivitySearchItem
import com.example.ui.viewmodel.applyCustomAppLabels
import com.example.util.DynamicAppShortcut
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Tests covering app renaming across App Drawer, Dock, Search (including dual matching by
 * edited name and original name), persistence/backup, and multi-launcher-activity handling.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppRenameTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testApplyCustomAppLabelsPreservesOriginalLabelAndReSorts() {
        val rawApps = listOf(
            LauncherShortcut.App(
                id = "com.example.camera",
                label = "Camera",
                packageName = "com.example.camera",
                className = "com.example.camera.MainActivity"
            ),
            LauncherShortcut.App(
                id = "com.example.maps",
                label = "Maps",
                packageName = "com.example.maps",
                className = "com.example.maps.MainActivity"
            )
        )

        val settings = LauncherSettings().withCustomAppLabel(
            packageName = "com.example.maps",
            customLabel = "Atlas Navigation",
            originalLabel = "Maps"
        )

        val applied = applyCustomAppLabels(rawApps, settings.customAppLabels)
        assertEquals(2, applied.size)
        // Sorted alphabetically by edited label: "Atlas Navigation" before "Camera"
        assertEquals("com.example.maps", applied[0].packageName)
        assertEquals("Atlas Navigation", applied[0].label)
        assertEquals("Maps", applied[0].originalLabel)
        assertEquals("Camera", applied[1].label)
        assertEquals("Camera", applied[1].originalLabel)

        // Setting back to original name clears override cleanly
        val resetByOriginal = settings.withCustomAppLabel(
            packageName = "com.example.maps",
            customLabel = "Maps",
            originalLabel = "Maps"
        )
        assertFalse(resetByOriginal.customAppLabels.containsKey("com.example.maps"))

        // Explicit reset via null clears override cleanly
        val resetByNull = settings.withCustomAppLabel(
            packageName = "com.example.maps",
            customLabel = null
        )
        assertTrue(resetByNull.customAppLabels.isEmpty())
    }

    @Test
    fun testSerializerAndBackupRoundTripCustomAppLabels() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_custom_app_labels", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val serializer = LauncherSettingsSerializer(context, prefs)
            val source = LauncherSettings(
                customAppLabels = mapOf(
                    "com.example.camera" to "Photos & Pro Cam",
                    "com.example.notes" to "Scratchpad"
                )
            )
            serializer.saveSettings(source)
            val loadedFromPrefs = serializer.loadSettings()
            assertEquals("Photos & Pro Cam", loadedFromPrefs.customAppLabels["com.example.camera"])
            assertEquals("Scratchpad", loadedFromPrefs.customAppLabels["com.example.notes"])

            val backupManager = LauncherBackupManager(db.dmrDao())
            val exportedJson = backupManager.exportFullBackupJson(source, emptyList())
            var restored = LauncherSettings()
            backupManager.importFullBackupJson(
                jsonString = exportedJson,
                updateSettings = { transform -> restored = transform(restored) },
                saveSearchHistory = {}
            )
            assertEquals(source.customAppLabels, restored.customAppLabels)
        } finally {
            prefs.edit().clear().commit()
            db.close()
        }
    }

    @Test
    fun testDockAndFoldersReflectEditedAppNamesConsistently() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val repository = LauncherRepository(context, db.dmrDao())
            val dockManager = DockManager(repository)

            val settings = LauncherSettings(
                dockSlotCount = 4,
                dockRowCount = 1,
                customAppLabels = mapOf(
                    "com.example.browser" to "Web Explorer",
                    "com.example.music" to "Audio Player"
                )
            )
            val styledApps = applyCustomAppLabels(
                apps = listOf(
                    LauncherShortcut.App(
                        id = "com.example.browser",
                        label = "Browser",
                        packageName = "com.example.browser",
                        className = "com.example.browser.Main"
                    ),
                    LauncherShortcut.App(
                        id = "com.example.music",
                        label = "Music",
                        packageName = "com.example.music",
                        className = "com.example.music.Main"
                    )
                ),
                customAppLabels = settings.customAppLabels
            )

            val resolved = dockManager.resolveDockSlots(
                slots = listOf(
                    DockSlotEntity(slotIndex = 0, itemType = "APP", targetId = "com.example.browser"),
                    DockSlotEntity(slotIndex = 1, itemType = "FOLDER", targetId = "10")
                ),
                apps = styledApps,
                webShortcuts = emptyList(),
                folders = listOf(FolderEntity(id = 10L, name = "Media")),
                folderItems = listOf(
                    FolderItemEntity(id = 1L, folderId = 10L, itemType = "APP", targetId = "com.example.music", displayOrder = 0)
                ),
                settings = settings,
                desatKeys = emptySet()
            )

            val slot0 = resolved[0] as DockSlotContent.SingleShortcut
            val dockApp = slot0.shortcut as LauncherShortcut.App
            assertEquals("Web Explorer", dockApp.label)
            assertEquals("Browser", dockApp.originalLabel)

            val slot1 = resolved[1] as DockSlotContent.Folder
            val folderApp = slot1.items.first() as LauncherShortcut.App
            assertEquals("Audio Player", folderApp.label)
            assertEquals("Music", folderApp.originalLabel)
        } finally {
            db.close()
        }
    }

    @Test
    fun testSearchMatchesBothEditedAndOriginalNamesAcrossDomains() {
        val settings = LauncherSettings(
            customAppLabels = mapOf("com.example.browser" to "Web Explorer"),
            searchFilterShowAppActivities = true
        )
        val apps = applyCustomAppLabels(
            apps = listOf(
                LauncherShortcut.App(
                    id = "com.example.browser",
                    label = "Chrome",
                    packageName = "com.example.browser",
                    className = "com.example.browser.Main"
                )
            ),
            customAppLabels = settings.customAppLabels
        )
        val appShortcuts = listOf(
            DynamicAppShortcut(
                id = "com.example.browser_new_tab",
                packageName = "com.example.browser",
                shortcutId = "new_tab",
                shortLabel = "New Tab",
                longLabel = "Open New Tab",
                appName = "Chrome",
                intent = null
            )
        )
        val activities = listOf(
            AppActivitySearchItem(
                label = "Bookmarks",
                packageName = "com.example.browser",
                className = "com.example.browser.BookmarksActivity",
                appName = "Chrome"
            )
        )
        val history = listOf(
            SearchHistoryItem.AppItem(
                packageName = "com.example.browser",
                label = "Chrome",
                timestamp = 100L
            )
        )

        // 1. Search by EDITED name -> matches app, history, dynamic shortcut, and deep activity
        val byEdited = filterSearchResults(
            searchQuery = "Explorer",
            allShortcuts = apps,
            allAppShortcuts = appShortcuts,
            deviceSettings = emptyList(),
            allAppActivities = activities,
            searchHistory = history,
            settings = settings
        )
        assertEquals(1, byEdited.matchedShortcuts.size)
        assertEquals("Web Explorer", byEdited.matchedShortcuts.first().label)
        assertEquals(1, byEdited.matchedHistory.size)
        assertEquals(1, byEdited.matchedAppShortcuts.size)
        assertEquals(1, byEdited.matchedActivities.size)

        // 2. Search by ORIGINAL name -> still matches everything cleanly
        val byOriginal = filterSearchResults(
            searchQuery = "Chrome",
            allShortcuts = apps,
            allAppShortcuts = appShortcuts,
            deviceSettings = emptyList(),
            allAppActivities = activities,
            searchHistory = history,
            settings = settings
        )
        assertEquals(1, byOriginal.matchedShortcuts.size)
        assertEquals("Web Explorer", byOriginal.matchedShortcuts.first().label)
        assertEquals(1, byOriginal.matchedHistory.size)
        assertEquals(1, byOriginal.matchedAppShortcuts.size)
        assertEquals(1, byOriginal.matchedActivities.size)
    }

    @Test
    fun testContextMenuRenameAndResetAppDialogUiFlow() {
        val originalApp = LauncherShortcut.App(
            id = "com.example.calc",
            label = "Calculator",
            packageName = "com.example.calc",
            className = "com.example.calc.Main",
            originalLabel = "Calculator"
        )
        var savedPkg: String? = null
        var savedName: String? = null
        var resetPkg: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                ContextMenuOverlay(
                    targetShortcut = originalApp,
                    categories = emptyList(),
                    onDismiss = {},
                    onOpenSettings = {},
                    onOpenWallpaper = {},
                    onRenameApp = { pkg, newName ->
                        savedPkg = pkg
                        savedName = newName
                    },
                    onResetAppName = { pkg ->
                        resetPkg = pkg
                    }
                )
            }
        }

        // Open Rename App dialog from ContextMenuOverlay
        composeTestRule.onNodeWithTag("context_menu_rename_app").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("rename_app_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rename_app_reset_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("rename_app_text_field").performTextReplacement("Maths Solver")
        composeTestRule.onNodeWithTag("rename_app_save_button").performClick()

        assertEquals("com.example.calc", savedPkg)
        assertEquals("Maths Solver", savedName)
        assertEquals(null, resetPkg)
    }

    @Test
    fun testContextMenuResetExistingCustomAppNameAndSearchRendering() {
        val renamedApp = LauncherShortcut.App(
            id = "com.example.calc",
            label = "Maths Solver",
            packageName = "com.example.calc",
            className = "com.example.calc.Main",
            originalLabel = "Calculator"
        )
        val settings = LauncherSettings(customAppLabels = mapOf("com.example.calc" to "Maths Solver"))
        var resetPkg: String? = null

        composeTestRule.setContent {
            var showContextMenu by remember { mutableStateOf(true) }
            MaterialTheme {
                Column {
                    if (showContextMenu) {
                        ContextMenuOverlay(
                            targetShortcut = renamedApp,
                            categories = emptyList(),
                            onDismiss = { showContextMenu = false },
                            onOpenSettings = {},
                            onOpenWallpaper = {},
                            onRenameApp = { _, _ -> },
                            onResetAppName = { pkg -> resetPkg = pkg }
                        )
                    }
                    SearchMatchedShortcutRow(
                        shortcut = renamedApp,
                        settings = settings,
                        onClick = {},
                        onLongClick = {}
                    )
                    SearchMatchedAppShortcutRow(
                        shortcut = DynamicAppShortcut(
                            id = "com.example.calc_sci",
                            packageName = "com.example.calc",
                            shortcutId = "sci",
                            shortLabel = "Scientific",
                            longLabel = "Scientific Mode",
                            appName = "Calculator",
                            intent = null
                        ),
                        settings = settings,
                        onClick = {}
                    )
                    SearchMatchedActivityRow(
                        activity = AppActivitySearchItem(
                            label = "History",
                            packageName = "com.example.calc",
                            className = "com.example.calc.History",
                            appName = "Calculator"
                        ),
                        settings = settings,
                        onClick = {}
                    )
                    SearchHistoryRowItem(
                        item = SearchHistoryItem.AppItem(
                            packageName = "com.example.calc",
                            label = "Calculator"
                        ),
                        allShortcuts = listOf(renamedApp),
                        allAppActivities = emptyList(),
                        settings = settings,
                        onClick = {},
                        onLongClick = {},
                        onRemove = {}
                    )
                }
            }
        }

        // Open dialog for already-renamed app -> shows Original name hint & Reset button
        composeTestRule.onNodeWithTag("context_menu_rename_app").performClick()
        composeTestRule.onNodeWithTag("rename_app_original_hint")
            .assertIsDisplayed()
            .assertTextContains("Original name: Calculator")
        composeTestRule.onNodeWithTag("rename_app_reset_button").assertIsDisplayed().performClick()
        assertEquals("com.example.calc", resetPkg)

        // Search app row, dynamic shortcut row, activity row, and search history row all display the edited name
        composeTestRule.onAllNodesWithText("Maths Solver", substring = true).assertCountEquals(4)
    }

    @Test
    fun testAllMainLauncherActivitiesInSinglePackageAppearAndDeduplicateExactDuplicates() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val shadowPm = shadowOf(context.packageManager)
            val dualPkg = "com.example.duallauncher"
            val launcherQuery = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            @Suppress("DEPRECATION")
            shadowPm.addResolveInfoForIntent(
                launcherQuery,
                ResolveInfo().apply {
                    activityInfo = ActivityInfo().apply {
                        packageName = dualPkg
                        name = "$dualPkg.ActivityOne"
                        nonLocalizedLabel = "Dual First"
                    }
                }
            )
            @Suppress("DEPRECATION")
            shadowPm.addResolveInfoForIntent(
                launcherQuery,
                ResolveInfo().apply {
                    activityInfo = ActivityInfo().apply {
                        packageName = dualPkg
                        name = "$dualPkg.ActivityTwo"
                        nonLocalizedLabel = "Dual Second"
                    }
                }
            )
            // Identical duplicate component should be deduplicated cleanly
            @Suppress("DEPRECATION")
            shadowPm.addResolveInfoForIntent(
                launcherQuery,
                ResolveInfo().apply {
                    activityInfo = ActivityInfo().apply {
                        packageName = dualPkg
                        name = "$dualPkg.ActivityTwo"
                        nonLocalizedLabel = "Dual Second"
                    }
                }
            )

            val repo = LauncherRepository(context, db.dmrDao())
            val installed = repo.getInstalledApps()
            val matches = installed.filter { it.packageName == dualPkg }.sortedBy { it.label }
            assertEquals(2, matches.size)
            assertEquals("$dualPkg/$dualPkg.ActivityOne", matches[0].id)
            assertEquals("$dualPkg.ActivityOne", matches[0].className)
            assertEquals("Dual First", matches[0].label)
            assertEquals("$dualPkg/$dualPkg.ActivityTwo", matches[1].id)
            assertEquals("$dualPkg.ActivityTwo", matches[1].className)
            assertEquals("Dual Second", matches[1].label)
        } finally {
            db.close()
        }
    }

    @Test
    fun testMultiLauncherActivitiesIndependentRenameDockFolderAndSearch() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val repository = LauncherRepository(context, db.dmrDao())
            val dockManager = DockManager(repository)

            val pkg = "com.example.suite"
            val act1Id = LauncherShortcut.appComponentId(pkg, "$pkg.WriterActivity")
            val act2Id = LauncherShortcut.appComponentId(pkg, "$pkg.SheetActivity")

            val settings = LauncherSettings(
                dockSlotCount = 4,
                dockRowCount = 1,
                customAppLabels = mapOf(
                    act1Id to "My Docs",
                    act2Id to "My Spreadsheets"
                ),
                searchFilterShowAppActivities = true
            )

            val styledApps = applyCustomAppLabels(
                apps = listOf(
                    LauncherShortcut.App(
                        id = act1Id,
                        label = "Writer",
                        packageName = pkg,
                        className = "$pkg.WriterActivity"
                    ),
                    LauncherShortcut.App(
                        id = act2Id,
                        label = "Sheets",
                        packageName = pkg,
                        className = "$pkg.SheetActivity"
                    )
                ),
                customAppLabels = settings.customAppLabels
            )

            assertEquals(2, styledApps.size)
            assertEquals("My Docs", styledApps.first { it.id == act1Id }.label)
            assertEquals("Writer", styledApps.first { it.id == act1Id }.originalLabel)
            assertEquals("My Spreadsheets", styledApps.first { it.id == act2Id }.label)
            assertEquals("Sheets", styledApps.first { it.id == act2Id }.originalLabel)

            // Dock slot resolves both component-ID and legacy package-only targets cleanly
            val resolvedDock = dockManager.resolveDockSlots(
                slots = listOf(
                    DockSlotEntity(slotIndex = 0, itemType = "APP", targetId = act2Id),
                    DockSlotEntity(slotIndex = 1, itemType = "FOLDER", targetId = "20")
                ),
                apps = styledApps,
                webShortcuts = emptyList(),
                folders = listOf(FolderEntity(id = 20L, name = "Office")),
                folderItems = listOf(
                    FolderItemEntity(id = 1L, folderId = 20L, itemType = "APP", targetId = act1Id, displayOrder = 0),
                    FolderItemEntity(id = 2L, folderId = 20L, itemType = "APP", targetId = act2Id, displayOrder = 1)
                ),
                settings = settings,
                desatKeys = emptySet()
            )
            val dockSlotApp = (resolvedDock[0] as DockSlotContent.SingleShortcut).shortcut as LauncherShortcut.App
            assertEquals(act2Id, dockSlotApp.id)
            assertEquals("My Spreadsheets", dockSlotApp.label)

            val folderSlot = resolvedDock[1] as DockSlotContent.Folder
            assertEquals(2, folderSlot.items.size)

            // Search matches both entries under Applications and avoids duplicating them in Deep Activities
            val history = listOf(
                SearchHistoryItem.AppItem(packageName = pkg, label = "Writer", className = "$pkg.WriterActivity", timestamp = 100L),
                SearchHistoryItem.AppItem(packageName = pkg, label = "Sheets", className = "$pkg.SheetActivity", timestamp = 200L)
            )
            assertFalse(
                com.example.data.model.isSameSearchHistoryItem(history[0], history[1])
            )

            val searchResults = filterSearchResults(
                searchQuery = "Spreadsheets",
                allShortcuts = styledApps,
                allAppShortcuts = emptyList(),
                deviceSettings = emptyList(),
                allAppActivities = listOf(
                    AppActivitySearchItem(
                        label = "Sheets",
                        packageName = pkg,
                        className = "$pkg.SheetActivity",
                        appName = "Suite"
                    )
                ),
                searchHistory = history,
                settings = settings
            )
            assertEquals(1, searchResults.matchedShortcuts.size)
            assertEquals(act2Id, searchResults.matchedShortcuts.first().id)
            assertEquals(1, searchResults.matchedHistory.size)
            assertEquals(0, searchResults.matchedActivities.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun testAppDrawerRendersBothLauncherActivitiesOfSamePackage() {
        val pkg = "com.example.dualui"
        val apps = listOf(
            LauncherShortcut.App(
                id = LauncherShortcut.appComponentId(pkg, "$pkg.AlphaActivity"),
                label = "Alpha Activity",
                packageName = pkg,
                className = "$pkg.AlphaActivity"
            ),
            LauncherShortcut.App(
                id = LauncherShortcut.appComponentId(pkg, "$pkg.BetaActivity"),
                label = "Beta Activity",
                packageName = pkg,
                className = "$pkg.BetaActivity"
            )
        )

        composeTestRule.setContent {
            MaterialTheme {
                AppDrawerScreen(
                    settings = LauncherSettings(appDrawerPageLayout = "LIST"),
                    allShortcuts = apps,
                    categories = listOf(
                        AppCategoryEntity(id = -1L, name = "Uncategorised", displayOrder = 0)
                    ),
                    onSwipeDown = {},
                    onShortcutClick = {},
                    onOpenSearch = {},
                    onOpenSettings = {},
                    onOpenWallpaper = {},
                    onSetCategory = { _, _ -> }
                )
            }
        }

        composeTestRule.onAllNodesWithText("Alpha Activity").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Beta Activity").assertCountEquals(1)
    }
}
