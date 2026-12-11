package com.example

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView
import com.example.ui.components.IconBitmapCache
import com.example.ui.components.buildAppIconCacheKey
import com.example.ui.components.getCachedAppIconBitmap
import com.example.ui.components.prewarmAppIconBitmaps
import com.example.ui.screens.AppDrawerScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
class AppDrawerLazyIconLoadingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        IconBitmapCache.clear()
    }

    @After
    fun tearDown() {
        IconBitmapCache.clear()
    }

    private fun sampleApps(count: Int): List<LauncherShortcut.App> =
        (1..count).map { index ->
            val padded = index.toString().padStart(2, '0')
            LauncherShortcut.App(
                id = "com.example.app$padded/MainActivity",
                label = "TestApp $padded",
                packageName = "com.example.app$padded",
                className = "MainActivity",
                icon = ColorDrawable(AndroidColor.BLUE)
            )
        }

    @Test
    fun horizontalAppDrawerOpensWithOnlyVisiblePageComposedAndZeroBeyondViewportPages() {
        val apps = sampleApps(30) // 4 cols x 5 rows = 20 per page -> Page 0: 01..20, Page 1: 21..30
        composeTestRule.setContent {
            MaterialTheme {
                AppDrawerScreen(
                    settings = LauncherSettings(
                        appDrawerPageLayout = "HORIZONTAL",
                        enableVerticalAppDrawer = false,
                        portraitAppDrawerRows = 5,
                        portraitAppDrawerColumns = 4
                    ),
                    allShortcuts = apps,
                    categories = listOf(AppCategoryEntity(id = -1L, name = "Uncategorised", displayOrder = 0)),
                    onSwipeDown = {},
                    onShortcutClick = {},
                    onOpenSearch = {},
                    onOpenSettings = {},
                    onOpenWallpaper = {},
                    onSetCategory = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("app_drawer_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("TestApp 01").assertIsDisplayed()
        composeTestRule.onNodeWithText("TestApp 20").assertIsDisplayed()
        // Page 1 items must not be composed eagerly when opening the drawer
        composeTestRule.onAllNodesWithText("TestApp 21").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("TestApp 30").assertCountEquals(0)
    }

    @Test
    fun verticalAppDrawerOpensWithOnlyVisiblePageComposedAndZeroBeyondViewportPages() {
        val apps = sampleApps(30)
        composeTestRule.setContent {
            MaterialTheme {
                AppDrawerScreen(
                    settings = LauncherSettings(
                        appDrawerPageLayout = "VERTICAL",
                        enableVerticalAppDrawer = true,
                        portraitAppDrawerRows = 5,
                        portraitAppDrawerColumns = 4
                    ),
                    allShortcuts = apps,
                    categories = listOf(AppCategoryEntity(id = -1L, name = "Uncategorised", displayOrder = 0)),
                    onSwipeDown = {},
                    onShortcutClick = {},
                    onOpenSearch = {},
                    onOpenSettings = {},
                    onOpenWallpaper = {},
                    onSetCategory = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("app_drawer_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("TestApp 01").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("TestApp 21").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("TestApp 30").assertCountEquals(0)
    }

    @Test
    fun appIconViewRendersCachedBitmapImmediatelyWithoutPlaceholder() {
        val shortcut = LauncherShortcut.App(
            id = "com.example.cached/Main",
            label = "Cached App",
            packageName = "com.example.cached",
            className = "Main",
            icon = null
        )
        val preCached = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
        var capturedPrimary = Color.Unspecified
        var capturedContainer = Color.Unspecified

        var capturedTargetSize = 144

        composeTestRule.setContent {
            MaterialTheme {
                capturedPrimary = MaterialTheme.colorScheme.primary
                capturedContainer = MaterialTheme.colorScheme.primaryContainer
                capturedTargetSize = with(LocalDensity.current) { 44.dp.roundToPx() }.coerceIn(64, 256)
                val key = buildAppIconCacheKey(
                    shortcut = shortcut,
                    enableAdaptiveIcons = true,
                    enableLegacyAdaptiveIcons = false,
                    enableThemedAdaptiveIcons = false,
                    themePrimary = capturedPrimary,
                    themeContainer = capturedContainer,
                    targetSize = capturedTargetSize
                )
                IconBitmapCache.put(key, preCached)

                AppIconView(
                    shortcut = shortcut,
                    iconSize = 44.dp
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Cached App").assertIsDisplayed()
    }

    @Test
    fun appIconViewLoadsDrawableAsynchronouslyAndCachesBitmap() {
        val shortcut = LauncherShortcut.App(
            id = "com.example.async/Main",
            label = "Async App",
            packageName = "com.example.async",
            className = "Main",
            icon = ColorDrawable(AndroidColor.GREEN)
        )
        var capturedPrimary = Color.Unspecified
        var capturedContainer = Color.Unspecified
        var capturedTargetSize = 144

        composeTestRule.setContent {
            MaterialTheme {
                capturedPrimary = MaterialTheme.colorScheme.primary
                capturedContainer = MaterialTheme.colorScheme.primaryContainer
                capturedTargetSize = with(LocalDensity.current) { 44.dp.roundToPx() }.coerceIn(64, 256)
                AppIconView(
                    shortcut = shortcut,
                    iconSize = 44.dp
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithContentDescription("Async App")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithContentDescription("Async App").assertIsDisplayed()
        val cached = getCachedAppIconBitmap(
            shortcut = shortcut,
            enableAdaptiveIcons = true,
            enableLegacyAdaptiveIcons = false,
            enableThemedAdaptiveIcons = false,
            themePrimary = capturedPrimary,
            themeContainer = capturedContainer,
            targetSize = capturedTargetSize
        )
        assertNotNull("Async-loaded bitmap should be stored in IconBitmapCache", cached)
    }

    @Test
    fun appIconViewShowsDefaultLetterFallbackAfterAsyncLoadFails() {
        val shortcut = LauncherShortcut.App(
            id = "com.example.missing.pkg/Main",
            label = "Zebra App",
            packageName = "com.example.missing.pkg",
            className = "Main",
            icon = null
        )

        composeTestRule.setContent {
            MaterialTheme {
                AppIconView(
                    shortcut = shortcut,
                    showLabel = false,
                    iconSize = 44.dp
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Z").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("Z").assertIsDisplayed()
        composeTestRule.onAllNodesWithContentDescription("Zebra App").assertCountEquals(0)
    }

    @Test
    fun prewarmAppIconBitmapsPopulatesUncachedIconsAndPreservesExistingEntries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val primary = Color(0xFF6200EE)
        val container = Color(0xFFBB86FC)

        val existingApp = LauncherShortcut.App(
            id = "com.example.existing/Main",
            label = "Existing",
            packageName = "com.example.existing",
            className = "Main",
            icon = ColorDrawable(AndroidColor.RED)
        )
        val uncachedApp = LauncherShortcut.App(
            id = "com.example.warmed/Main",
            label = "Warmed",
            packageName = "com.example.warmed",
            className = "Main",
            icon = ColorDrawable(AndroidColor.CYAN)
        )

        val sentinelBitmap = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
        val existingKey = buildAppIconCacheKey(
            shortcut = existingApp,
            enableAdaptiveIcons = true,
            enableLegacyAdaptiveIcons = false,
            enableThemedAdaptiveIcons = false,
            themePrimary = primary,
            themeContainer = container,
            targetSize = 144
        )
        IconBitmapCache.put(existingKey, sentinelBitmap)

        prewarmAppIconBitmaps(
            shortcuts = listOf(existingApp, uncachedApp),
            enableAdaptiveIcons = true,
            enableLegacyAdaptiveIcons = false,
            enableThemedAdaptiveIcons = false,
            themePrimary = primary,
            themeContainer = container,
            targetSize = 144,
            context = context
        )

        assertSame(sentinelBitmap, IconBitmapCache.get(existingKey))
        val warmedBitmap = getCachedAppIconBitmap(
            shortcut = uncachedApp,
            enableAdaptiveIcons = true,
            enableLegacyAdaptiveIcons = false,
            enableThemedAdaptiveIcons = false,
            themePrimary = primary,
            themeContainer = container,
            targetSize = 144
        )
        assertNotNull("Uncached app icon should be prewarmed into IconBitmapCache", warmedBitmap)
    }
}
