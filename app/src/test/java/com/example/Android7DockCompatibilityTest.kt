package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Rect as AndroidRect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Looper
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.example.data.cache.DockIconCache
import com.example.data.database.DmrDatabase
import com.example.data.manager.DockManager
import com.example.data.model.DockSlotContent
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.repository.LauncherRepository
import com.example.ui.components.AdaptiveIconCheckCache
import com.example.ui.components.IconBitmapCache
import com.example.ui.components.getOrRenderAppIconBitmap
import com.example.ui.components.isAdaptiveIconDrawable
import com.example.ui.components.renderAdaptiveIconBitmap
import com.example.ui.components.renderThemedAdaptiveIcon
import com.example.ui.screens.HomeScreen
import com.example.util.AppShortcutHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 25], qualifiers = "w400dp-h800dp")
class Android7DockCompatibilityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun clearCaches() {
        IconBitmapCache.clear()
        AdaptiveIconCheckCache.clear()
    }

    private fun createBitmapDrawable(color: Int = AndroidColor.BLUE, width: Int = 96, height: Int = 96): BitmapDrawable {
        val context = RuntimeEnvironment.getApplication()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }
        return BitmapDrawable(context.resources, bmp)
    }

    private fun sampleAppShortcut(
        id: String,
        label: String,
        pkg: String,
        cls: String,
        drawable: android.graphics.drawable.Drawable? = createBitmapDrawable()
    ): LauncherShortcut.App = LauncherShortcut.App(
        id = id,
        label = label,
        packageName = pkg,
        className = cls,
        icon = drawable
    )

    @Test
    fun testHomeScreenDockRendersAppsFoldersAndEmptySlotsWithNonZeroBoundsOnAndroid7() {
        val app1 = sampleAppShortcut(
            id = "com.example.dialer/Main",
            label = "Phone",
            pkg = "com.example.dialer",
            cls = "Main"
        )
        val app2 = sampleAppShortcut(
            id = "com.example.sms/Main",
            label = "Messages",
            pkg = "com.example.sms",
            cls = "Main",
            drawable = createBitmapDrawable(AndroidColor.GREEN)
        )
        val folderApp1 = sampleAppShortcut(
            id = "com.example.cam/Main",
            label = "Camera",
            pkg = "com.example.cam",
            cls = "Main",
            drawable = createBitmapDrawable(AndroidColor.RED)
        )
        val folderApp2 = sampleAppShortcut(
            id = "com.example.gallery/Main",
            label = "Gallery",
            pkg = "com.example.gallery",
            cls = "Main",
            drawable = createBitmapDrawable(AndroidColor.MAGENTA)
        )
        val webShortcut = LauncherShortcut.WebShortcut(
            id = "web_10",
            label = "Docs",
            webId = 10L,
            url = "https://example.org",
            iconColorHex = "#336699"
        )

        val populatedFolder = DockSlotContent.Folder(
            folderId = 101L,
            name = "Media",
            items = listOf(folderApp1, folderApp2, webShortcut)
        )
        val emptyFolder = DockSlotContent.Folder(
            folderId = 102L,
            name = "Empty",
            items = emptyList()
        )

        val dockSlots = listOf(
            DockSlotContent.SingleShortcut(app1),
            DockSlotContent.SingleShortcut(app2),
            populatedFolder,
            emptyFolder,
            DockSlotContent.Empty
        )

        composeTestRule.setContent {
            MaterialTheme {
                HomeScreen(
                    settings = LauncherSettings(
                        dockSlotCount = 5,
                        dockRowCount = 1,
                        showHomeAppNames = true,
                        enableAdaptiveIcons = true,
                        enableLegacyAdaptiveIcons = false,
                        enableThemedAdaptiveIcons = false,
                        enableAnimations = false
                    ),
                    burnInOffset = Offset.Zero,
                    dockSlots = dockSlots,
                    installedApps = listOf(app1, app2, folderApp1, folderApp2),
                    allShortcuts = listOf(app1, app2, folderApp1, folderApp2, webShortcut),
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
                    onOpenSearch = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dock_bar").assertIsDisplayed()

        val expectedTags = listOf(
            "app_icon_${app1.id}",
            "app_icon_${app2.id}",
            "dock_folder_101",
            "dock_folder_102",
            "dock_slot_4"
        )
        expectedTags.forEach { tag ->
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val bounds = node.fetchSemanticsNode().boundsInWindow
            assertTrue("Expected positive width for $tag on API ${Build.VERSION.SDK_INT}", bounds.width > 0f)
            assertTrue("Expected positive height for $tag on API ${Build.VERSION.SDK_INT}", bounds.height > 0f)
        }

        composeTestRule.onNodeWithText("Phone").assertIsDisplayed()
        composeTestRule.onNodeWithText("Media").assertIsDisplayed()
        composeTestRule.onNodeWithText("Empty").assertIsDisplayed()
    }

    @Test
    fun testAdaptiveIconRendererLegacyAndThemedPathsAndBoundsPreservationOnAndroid7() {
        val context = RuntimeEnvironment.getApplication()
        val bitmapDrawable = createBitmapDrawable(AndroidColor.CYAN, 64, 64)
        val initialBounds = AndroidRect(3, 5, 43, 45)
        bitmapDrawable.bounds = AndroidRect(initialBounds)

        assertFalse(isAdaptiveIconDrawable(bitmapDrawable))
        assertFalse(AdaptiveIconCheckCache.isAdaptive("com.example.nonexistent", context, bitmapDrawable))

        val legacyDisabled = renderAdaptiveIconBitmap(
            drawable = bitmapDrawable,
            size = 96,
            accentColor = Color(0xFF6366F1),
            enableLegacyReshaping = false
        )
        assertEquals(96, legacyDisabled.width)
        assertEquals(96, legacyDisabled.height)
        assertEquals(initialBounds, bitmapDrawable.bounds)

        val legacyEnabled = renderAdaptiveIconBitmap(
            drawable = bitmapDrawable,
            size = 96,
            accentColor = Color(0xFF6366F1),
            enableLegacyReshaping = true
        )
        assertEquals(96, legacyEnabled.width)
        assertEquals(initialBounds, bitmapDrawable.bounds)

        val themed = renderThemedAdaptiveIcon(
            drawable = bitmapDrawable,
            size = 96,
            primaryColor = Color(0xFF22AA88),
            containerColor = Color(0xFF112233),
            enableLegacyReshaping = true
        )
        assertEquals(96, themed.width)
        assertEquals(initialBounds, bitmapDrawable.bounds)

        // Zero-intrinsic-size drawable (e.g. ColorDrawable)
        val colorDrawable = ColorDrawable(AndroidColor.YELLOW)
        val colorBitmap = renderAdaptiveIconBitmap(
            drawable = colorDrawable,
            size = 72,
            enableLegacyReshaping = false
        )
        assertEquals(72, colorBitmap.width)
        assertEquals(72, colorBitmap.height)

        // Test all combinations of themed & legacy flags through getOrRenderAppIconBitmap
        val modes = listOf(
            Triple(true, false, false),
            Triple(true, true, false),
            Triple(true, false, true),
            Triple(true, true, true),
            Triple(false, false, false)
        )
        modes.forEachIndexed { idx, (adaptive, legacy, themedFlag) ->
            val sc = sampleAppShortcut(
                id = "com.example.mode$idx/Act",
                label = "Mode $idx",
                pkg = "com.example.mode$idx",
                cls = "Act",
                drawable = createBitmapDrawable(AndroidColor.RED)
            )
            val rendered = getOrRenderAppIconBitmap(
                shortcut = sc,
                enableAdaptiveIcons = adaptive,
                enableLegacyAdaptiveIcons = legacy,
                enableThemedAdaptiveIcons = themedFlag,
                themePrimary = Color(0xFF6366F1),
                themeContainer = Color(0xFFE0E7FF),
                targetSize = 144,
                context = context
            )
            assertNotNull("Mode $idx should render non-null bitmap on API ${Build.VERSION.SDK_INT}", rendered)
        }
    }

    @Test
    fun testDockIconCacheRoundTripOnAndroid7() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cache = DockIconCache(context)
        cache.clearCache()

        val initialBounds = AndroidRect(2, 4, 50, 52)
        val drawable = createBitmapDrawable(AndroidColor.BLUE, 72, 72).apply {
            bounds = AndroidRect(initialBounds)
        }
        val app = sampleAppShortcut(
            id = "com.example.cached/Main",
            label = "Cached App",
            pkg = "com.example.cached",
            cls = "Main",
            drawable = drawable
        )

        cache.saveDockAppsCache(listOf(app))
        assertEquals(initialBounds, drawable.bounds)

        val loaded = cache.getCachedDockApps()
        assertEquals(1, loaded.size)
        assertEquals("com.example.cached", loaded[0].packageName)
        assertEquals("Cached App", loaded[0].label)
        assertNotNull(loaded[0].icon)

        cache.clearCache()
    }

    @Test
    fun testDockResolutionAndDynamicShortcutSafetyOnAndroid7() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val prefs = context.getSharedPreferences("dmr_launcher_prefs", Context.MODE_PRIVATE)
            prefs.edit().clear().commit()

            val repo = LauncherRepository(context, db.dmrDao())
            val dockManager = DockManager(repo)

            repo.seedDefaultDockSlotsIfEmpty(slotCount = 5)
            val seededSlots = db.dmrDao().getAllDockSlotsList()

            val folderId = db.dmrDao().insertFolder(FolderEntity(name = "Work"))
            db.dmrDao().insertFolderItem(
                FolderItemEntity(folderId = folderId, itemType = "APP", targetId = "com.example.app/Main", displayOrder = 0)
            )
            db.dmrDao().insertDockSlot(
                DockSlotEntity(slotIndex = 0, itemType = "APP", targetId = "com.example.app/Main")
            )
            db.dmrDao().insertDockSlot(
                DockSlotEntity(slotIndex = 1, itemType = "FOLDER", targetId = folderId.toString())
            )

            val installedApp = sampleAppShortcut(
                id = "com.example.app/Main",
                label = "Work App",
                pkg = "com.example.app",
                cls = "Main"
            )

            val resolved = dockManager.resolveDockSlots(
                slots = db.dmrDao().getAllDockSlotsList(),
                apps = listOf(installedApp),
                webShortcuts = emptyList(),
                folders = db.dmrDao().getAllFoldersList(),
                folderItems = db.dmrDao().getAllFolderItemsList(),
                settings = LauncherSettings(dockSlotCount = 5, dockRowCount = 1),
                desatKeys = emptySet(),
                pinnedShortcuts = emptyList()
            )

            assertEquals(5, resolved.size)
            assertTrue(seededSlots.size >= 0)
            assertTrue(resolved[0] is DockSlotContent.SingleShortcut)
            assertTrue(resolved[1] is DockSlotContent.Folder)
            assertEquals("Work", (resolved[1] as DockSlotContent.Folder).name)
            assertEquals(1, (resolved[1] as DockSlotContent.Folder).items.size)

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
                val shortcuts = AppShortcutHelper.getDynamicShortcutsForPackage(context, context.packageName)
                assertTrue(shortcuts.isEmpty())
                val allShortcuts = AppShortcutHelper.getAllDynamicShortcuts(context)
                assertTrue(allShortcuts.isEmpty())
            }
        } finally {
            db.close()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 25], qualifiers = "w400dp-h800dp")
class Android7MainActivityCompatibilityTest {

    @Test
    fun testMainActivityLaunchesAndHomeWindowSetsSystemBarFlagsOnAndroid7() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("dmr_launcher_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("has_completed_tutorial", true).commit()

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val window = activity.window
        assertNotNull(window)

        val flags = window.attributes.flags
        assertTrue(
            "FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS must be set on API ${Build.VERSION.SDK_INT}",
            (flags and WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS) != 0
        )
        @Suppress("DEPRECATION")
        assertEquals(
            "FLAG_TRANSLUCENT_NAVIGATION should be cleared on HOME",
            0,
            flags and WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
        )
        @Suppress("DEPRECATION")
        assertEquals(
            "FLAG_TRANSLUCENT_STATUS should be cleared on HOME",
            0,
            flags and WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
        )
        assertEquals(AndroidColor.TRANSPARENT, window.statusBarColor)
        assertEquals(AndroidColor.TRANSPARENT, window.navigationBarColor)

        controller.pause().stop().destroy()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
}
