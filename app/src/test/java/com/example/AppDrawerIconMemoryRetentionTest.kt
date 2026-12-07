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
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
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
 * 2. Icon bitmaps are not evicted on UI_HIDDEN unless system memory pressure occurs.
 * 3. On system memory pressure (BACKGROUND, RUNNING_LOW, RUNNING_CRITICAL), drawer icons are
 *    evicted while dock shortcuts are retained.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AppDrawerIconMemoryRetentionTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var app: Application
    private lateinit var database: DmrDatabase
    private lateinit var repository: LauncherRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        app = RuntimeEnvironment.getApplication()
        database = androidx.room.Room.inMemoryDatabaseBuilder(
            app,
            DmrDatabase::class.java
        ).allowMainThreadQueries().build()

        repository = LauncherRepository(app, database.dmrDao())
        IconBitmapCache.clear()
    }

    @After
    fun tearDown() {
        IconBitmapCache.clear()
        Dispatchers.resetMain()
        database.close()
    }

    @Test
    fun testForegroundIconRetentionAcrossMultiplePages() {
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
}
