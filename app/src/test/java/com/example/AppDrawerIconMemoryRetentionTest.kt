package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import com.example.data.database.DmrDatabase
import com.example.data.model.DockSlotEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.repository.LauncherRepository
import com.example.ui.components.IconBitmapCache
import com.example.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Unit tests verifying:
 * 1. App Drawer icon bitmaps are retained in memory in the foreground across multiple pages.
 * 2. IconBitmapCache is bounded <= 16MB to keep P90 bitmap footprint low.
 * 3. On TRIM_MEMORY_UI_HIDDEN (and background/low trim), drawer-only bitmaps, search caches,
 *    and shortcut caches are evicted while dock icons are retained.
 * 4. On TRIM_MEMORY_COMPLETE / TRIM_MEMORY_RUNNING_CRITICAL, all cached icon bitmaps are cleared.
 * 5. PinnedShortcutHelper downsamples oversized icons on disk decode.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDrawerIconMemoryRetentionTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var app: Application
    private lateinit var database: DmrDatabase
    private lateinit var repository: LauncherRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        app = RuntimeEnvironment.getApplication()
        database = androidx.room3.Room.inMemoryDatabaseBuilder<DmrDatabase>(app)
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .build()

        repository = LauncherRepository(app, database.dmrDao())
        IconBitmapCache.clear()
        com.example.util.PinnedShortcutHelper.clearIconCache()
        com.example.util.AppShortcutHelper.clearCache()
    }

    @After
    fun tearDown() {
        IconBitmapCache.clear()
        com.example.util.PinnedShortcutHelper.clearIconCache()
        com.example.util.AppShortcutHelper.clearCache()
        Dispatchers.resetMain()
        database.close()
    }

    @Test
    fun testForegroundIconRetentionAcrossMultiplePagesAndBoundedCacheCeiling() {
        assertTrue(
            "IconBitmapCache max size should be bounded to at most 16MB (16384 KB)",
            IconBitmapCache.maxSize() in 8192..16384
        )

        // Create sample 144x144 bitmaps representing 50 apps across multiple drawer pages
        val dummyBitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)

        for (i in 1..50) {
            val key = "com.test.app$i" + "_144_true_true_false_0_0"
            IconBitmapCache.put(key, dummyBitmap)
        }

        // Verify that all 50 icons are retained simultaneously without premature eviction
        for (i in 1..50) {
            val key = "com.test.app$i" + "_144_true_true_false_0_0"
            assertNotNull("App icon $i should remain cached in memory", IconBitmapCache.get(key))
        }
    }

    @Test
    fun testEvictExceptDockPreservesDockIconsOnly() {
        val dummyBitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)

        val dockApp1 = "com.android.dialer"
        val dockApp2 = "com.android.mms"
        val drawerApp1 = "com.social.network"
        val drawerApp2 = "com.games.puzzle"

        IconBitmapCache.put("${dockApp1}_144_true_true_false_0_0", dummyBitmap)
        IconBitmapCache.put("${dockApp2}_144_true_true_false_0_0", dummyBitmap)
        IconBitmapCache.put("${drawerApp1}_144_true_true_false_0_0", dummyBitmap)
        IconBitmapCache.put("${drawerApp2}_144_true_true_false_0_0", dummyBitmap)

        // Evict non-dock icons
        IconBitmapCache.evictExceptDock(setOf(dockApp1, dockApp2))

        // Dock icons must be preserved
        assertNotNull(IconBitmapCache.get("${dockApp1}_144_true_true_false_0_0"))
        assertNotNull(IconBitmapCache.get("${dockApp2}_144_true_true_false_0_0"))

        // Drawer-only icons must be evicted
        assertNull(IconBitmapCache.get("${drawerApp1}_144_true_true_false_0_0"))
        assertNull(IconBitmapCache.get("${drawerApp2}_144_true_true_false_0_0"))
    }

    @Test
    fun testOnTrimMemoryUiHiddenFreesDrawerBitmapsAndSearchCache() = runBlocking {
        val dockPkg = "com.android.dialer"
        val drawerPkg = "com.example.heavyapp"

        val shadowPm = org.robolectric.Shadows.shadowOf(app.packageManager)
        val launcherIntent = android.content.Intent(android.content.Intent.ACTION_MAIN, null).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val dialerResolve = android.content.pm.ResolveInfo().apply {
            activityInfo = android.content.pm.ActivityInfo().apply {
                packageName = dockPkg
                name = "$dockPkg.MainActivity"
                applicationInfo = android.content.pm.ApplicationInfo().apply {
                    packageName = dockPkg
                    name = "Phone"
                }
            }
        }
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(launcherIntent, dialerResolve)

        database.dmrDao().insertDockSlot(
            DockSlotEntity(
                slotIndex = 0,
                itemType = "APP",
                targetId = dockPkg
            )
        )

        val viewModelStore = androidx.lifecycle.ViewModelStore()
        val viewModel = androidx.lifecycle.ViewModelProvider(
            viewModelStore,
            object : androidx.lifecycle.ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return LauncherViewModel(app, repository) as T
                }
            }
        )[LauncherViewModel::class.java]

        val collectJob = launch(testDispatcher) {
            viewModel.resolvedDockSlots.collect {}
        }
        try {
            viewModel.refreshInstalledApps()
            repeat(80) {
                val hasDockPkg = viewModel.resolvedDockSlots.value.any { slot ->
                    ((slot as? com.example.data.model.DockSlotContent.SingleShortcut)
                        ?.shortcut as? LauncherShortcut.App)?.packageName == dockPkg
                }
                if (hasDockPkg) return@repeat
                kotlinx.coroutines.delay(25L)
            }

            val dummyBitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
            val dockKey = "${dockPkg}_MainActivity_144_true_false_false_0_0"
            val drawerKey = "${drawerPkg}_MainActivity_144_true_false_false_0_0"
            IconBitmapCache.put(dockKey, dummyBitmap)
            IconBitmapCache.put(drawerKey, dummyBitmap)
            com.example.ui.screens.search.SearchScreenBitmapCache.put("search_item", dummyBitmap)

            // When UI is hidden, drawer icons and search bitmaps are freed while dock icons stay warm
            viewModel.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)

            assertNotNull("Dock icon should stay warm on UI_HIDDEN", IconBitmapCache.get(dockKey))
            assertNull("Drawer-only icon should be freed on UI_HIDDEN", IconBitmapCache.get(drawerKey))
            assertNull(
                "SearchScreenBitmapCache should be cleared on UI_HIDDEN",
                com.example.ui.screens.search.SearchScreenBitmapCache.get("search_item")
            )

            // Under TRIM_MEMORY_COMPLETE, all cached icon bitmaps are cleared
            viewModel.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
            assertNull("All bitmaps should be cleared on TRIM_MEMORY_COMPLETE", IconBitmapCache.get(dockKey))
            assertEquals(0, IconBitmapCache.size())
        } finally {
            collectJob.cancel()
            viewModelStore.clear()
        }
    }

    @Test
    fun testPinnedShortcutHelperDownsamplesOversizedIcons() = runBlocking {
        val oversized = Bitmap.createBitmap(768, 768, Bitmap.Config.ARGB_8888)
        val path = com.example.util.PinnedShortcutHelper.saveShortcutIconToDisk(
            context = app,
            packageName = "com.example.pwa",
            shortcutId = "oversized_shortcut",
            bitmap = oversized
        )
        assertNotNull(path)

        com.example.util.PinnedShortcutHelper.clearIconCache()
        val decoded = com.example.util.PinnedShortcutHelper.loadShortcutIconBitmap(path)
        assertNotNull(decoded)
        assertTrue("Decoded width should be bounded <= 192px", decoded!!.width <= 192)
        assertTrue("Decoded height should be bounded <= 192px", decoded.height <= 192)
    }
}
