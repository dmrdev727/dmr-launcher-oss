package com.example

import com.example.data.model.PinnedShortcutEntity
import com.example.util.PinnedShortcutHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class PinnedShortcutTest {

    @Test
    fun testPinnedShortcutEntityDefaultsAndCopy() {
        val entity = PinnedShortcutEntity(
            shortcutId = "shortcut_123",
            packageName = "com.android.chrome",
            label = "AI Studio",
            appName = "Google Chrome",
            iconPath = "/path/to/icon.png"
        )

        assertEquals(0L, entity.id)
        assertEquals("shortcut_123", entity.shortcutId)
        assertEquals("com.android.chrome", entity.packageName)
        assertEquals("AI Studio", entity.label)
        assertEquals("Google Chrome", entity.appName)
        assertEquals("/path/to/icon.png", entity.iconPath)
        assertNull(entity.categoryId)
        assertFalse(entity.isHidden)
        assertTrue(entity.createdTimestamp > 0)

        // Test category, folder, and hidden updates
        val updated = entity.copy(
            categoryId = 5L,
            folderId = 12L,
            isHidden = true
        )
        assertEquals(5L, updated.categoryId)
        assertEquals(12L, updated.folderId)
        assertTrue(updated.isHidden)
    }

    @Test
    fun testLauncherShortcutPinnedModel() {
        val pinned = com.example.data.model.LauncherShortcut.Pinned(
            id = "pinned_42",
            label = "BBC News",
            pinnedId = 42L,
            shortcutId = "bbc_top_stories",
            packageName = "uk.co.bbc.news",
            appName = "BBC News",
            iconPath = "/fake/path/bbc.png",
            categoryId = 3L,
            folderId = 7L,
            isHidden = false
        )

        assertEquals("pinned_42", pinned.id)
        assertEquals("BBC News", pinned.label)
        assertEquals(42L, pinned.pinnedId)
        assertEquals("bbc_top_stories", pinned.shortcutId)
        assertEquals("uk.co.bbc.news", pinned.packageName)
        assertEquals(3L, pinned.categoryId)
        assertEquals(7L, pinned.folderId)
        assertFalse(pinned.isHidden)
        assertFalse(pinned.isDesaturated)
    }

    @Test
    fun testPinnedShortcutIconCacheOperations() {
        // Clear cache should be idempotent and not crash
        PinnedShortcutHelper.clearIconCache()

        // Null and blank paths should return null from cache
        assertNull(PinnedShortcutHelper.getOrLoadShortcutIconBitmap(null))
        assertNull(PinnedShortcutHelper.getOrLoadShortcutIconBitmap(""))
        assertNull(PinnedShortcutHelper.getOrLoadShortcutIconBitmap("/non/existent/path/icon.png"))
    }

    @Test
    fun testPinnedShortcutHelperLaunchFallback() {
        val context = RuntimeEnvironment.getApplication()
        // If the package does not exist in testing runtime, it should gracefully fall back without throwing
        val launched = PinnedShortcutHelper.launchPinnedShortcut(
            context = context,
            shortcutId = "non_existent_id",
            packageName = "com.nonexistent.app"
        )
        // Should return false cleanly without crashing
        assertFalse(launched)
    }

    @Test
    fun testPinnedShortcutSearchFilter() {
        val pinned = com.example.data.model.LauncherShortcut.Pinned(
            id = "pinned_99",
            label = "GitHub Copilot",
            pinnedId = 99L,
            shortcutId = "copilot_shortcut",
            packageName = "com.github.android",
            appName = "GitHub",
            iconPath = null
        )

        val results = com.example.ui.screens.search.filterSearchResults(
            searchQuery = "Copilot",
            allShortcuts = listOf(pinned),
            allAppShortcuts = emptyList(),
            deviceSettings = emptyList(),
            allAppActivities = emptyList(),
            searchHistory = emptyList(),
            enableSearchHistory = false
        )

        assertEquals(1, results.matchedShortcuts.size)
        assertEquals("GitHub Copilot", results.matchedShortcuts.first().label)
    }

    @Test
    fun testDockManagerResolvePinnedShortcut() {
        val context = RuntimeEnvironment.getApplication()
        val db = androidx.room3.Room.inMemoryDatabaseBuilder<com.example.data.database.DmrDatabase>(context)
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .build()
        val repo = com.example.data.repository.LauncherRepository(context, db.dmrDao())
        val dockManager = com.example.data.manager.DockManager(repo)

        val slots = listOf(
            com.example.data.model.DockSlotEntity(slotIndex = 0, itemType = "PINNED_SHORTCUT", targetId = "10")
        )
        val pinned = listOf(
            com.example.data.model.PinnedShortcutEntity(
                id = 10L,
                shortcutId = "test_sc",
                packageName = "com.test.pkg",
                label = "Test Pinned Shortcut"
            )
        )

        val resolved = dockManager.resolveDockSlots(
            slots = slots,
            apps = emptyList(),
            webShortcuts = emptyList(),
            folders = emptyList(),
            folderItems = emptyList(),
            settings = com.example.data.model.LauncherSettings(dockRowCount = 1, dockSlotCount = 1),
            desatKeys = emptySet(),
            pinnedShortcuts = pinned
        )

        assertEquals(1, resolved.size)
        assertTrue(resolved[0] is com.example.data.model.DockSlotContent.SingleShortcut)
        val shortcut = (resolved[0] as com.example.data.model.DockSlotContent.SingleShortcut).shortcut
        assertTrue(shortcut is com.example.data.model.LauncherShortcut.Pinned)
        assertEquals("Test Pinned Shortcut", shortcut.label)
    }

    @Test
    fun testPinnedShortcutIconBitmapNullSafe() {
        assertNull(PinnedShortcutHelper.loadShortcutIconBitmap(null))
        assertNull(PinnedShortcutHelper.loadShortcutIconBitmap(""))
        assertNull(PinnedShortcutHelper.loadShortcutIconBitmap("/non/existent/path/to/icon.png"))
    }

    @Test
    fun testPinnedShortcutBackupExportAndImport() = kotlinx.coroutines.runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = androidx.room3.Room.inMemoryDatabaseBuilder<com.example.data.database.DmrDatabase>(context)
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .build()
        val backupManager = com.example.data.repository.LauncherBackupManager(db.dmrDao())

        // Insert pinned shortcut
        val entity = PinnedShortcutEntity(
            id = 55L,
            shortcutId = "backup_pwa",
            packageName = "com.google.chrome",
            label = "DMR Web App",
            appName = "Chrome",
            iconPath = "/fake/icon.png",
            categoryId = 2L,
            isHidden = true
        )
        db.dmrDao().insertPinnedShortcut(entity)

        // Export backup
        val backupJson = backupManager.exportFullBackupJson(
            currentSettings = com.example.data.model.LauncherSettings(),
            searchHistory = emptyList()
        )
        assertTrue(backupJson.contains("pinnedShortcuts"))
        assertTrue(backupJson.contains("DMR Web App"))
        assertTrue(backupJson.contains("backup_pwa"))

        // Clear DB and verify restoration
        db.dmrDao().clearAllPinnedShortcuts()
        assertEquals(0, db.dmrDao().getAllPinnedShortcutsList().size)

        backupManager.importFullBackupJson(
            jsonString = backupJson,
            updateSettings = {},
            saveSearchHistory = {}
        )

        val restoredList = db.dmrDao().getAllPinnedShortcutsList()
        assertEquals(1, restoredList.size)
        val restored = restoredList.first()
        assertEquals("backup_pwa", restored.shortcutId)
        assertEquals("com.google.chrome", restored.packageName)
        assertEquals("DMR Web App", restored.label)
        assertEquals(2L, restored.categoryId)
        assertTrue(restored.isHidden)
    }

    @Test
    fun testDeletePinnedShortcutsForPackage() = kotlinx.coroutines.runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = androidx.room3.Room.inMemoryDatabaseBuilder<com.example.data.database.DmrDatabase>(context)
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .build()
        val repo = com.example.data.repository.LauncherRepository(context, db.dmrDao())

        repo.insertPinnedShortcut(PinnedShortcutEntity(shortcutId = "sc1", packageName = "com.remove.pkg", label = "App 1"))
        repo.insertPinnedShortcut(PinnedShortcutEntity(shortcutId = "sc2", packageName = "com.remove.pkg", label = "App 2"))
        repo.insertPinnedShortcut(PinnedShortcutEntity(shortcutId = "sc3", packageName = "com.keep.pkg", label = "Keep App"))

        assertEquals(3, repo.getAllPinnedShortcutsList().size)

        repo.deletePinnedShortcutsForPackage("com.remove.pkg")

        val remaining = repo.getAllPinnedShortcutsList()
        assertEquals(1, remaining.size)
        assertEquals("Keep App", remaining.first().label)
    }

    @Test
    fun testUpdatePinnedShortcutLabel() = kotlinx.coroutines.runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = androidx.room3.Room.inMemoryDatabaseBuilder<com.example.data.database.DmrDatabase>(context)
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .build()
        val repo = com.example.data.repository.LauncherRepository(context, db.dmrDao())

        val id = repo.insertPinnedShortcut(PinnedShortcutEntity(shortcutId = "pwa1", packageName = "com.test", label = "Old Title"))
        val before = repo.getPinnedShortcutById(id)
        assertNotNull(before)
        assertEquals("Old Title", before?.label)

        repo.updatePinnedShortcutLabel(id, "Renamed Title")
        val after = repo.getPinnedShortcutById(id)
        assertNotNull(after)
        assertEquals("Renamed Title", after?.label)
    }

    @Test
    fun testPinnedShortcutsSearchCatalogEntry() {
        val catalogItem = com.example.ui.screens.search.DMR_LAUNCHER_SETTINGS_CATALOG.find { it.destinationKey == "PINNED_SHORTCUTS" }
        assertNotNull(catalogItem)
        assertEquals("Pinned Shortcuts Manager", catalogItem?.title)
        assertTrue(catalogItem?.keywords?.contains("pinned") == true)
    }
}
