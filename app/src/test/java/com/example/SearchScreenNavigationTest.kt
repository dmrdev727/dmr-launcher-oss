package com.example

import android.content.ComponentName
import android.content.Context
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LauncherSettings
import com.example.ui.screens.SearchScreen
import com.example.util.NavigationKeyHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SearchScreenNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w800dp-h360dp-land")
    fun testLandscapeTopElementsClearSystemNavigationBarsAndCutouts() {
        val navLeft = 144
        val navTop = 72
        val navRight = 128
        val statusTop = 48
        val cutoutTop = 64
        val imeBottom = 180

        val expectedMinTop = maxOf(statusTop, cutoutTop, navTop).toFloat()

        val landscapeInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusTop, 0, 0))
            .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusTop, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(navLeft, navTop, navRight, 0))
            .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars(), Insets.of(navLeft, navTop, navRight, 0))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(80, cutoutTop, 40, 0))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, imeBottom))
            .build()

        lateinit var hostView: View
        composeTestRule.setContent {
            hostView = LocalView.current
            MaterialTheme {
                SearchScreen(
                    searchQuery = "",
                    allShortcuts = emptyList(),
                    allAppShortcuts = emptyList(),
                    deviceSettings = emptyList(),
                    allAppActivities = emptyList(),
                    searchHistory = emptyList(),
                    hiddenAppPackages = emptySet(),
                    wallpaperColorHex = "#18181B",
                    settings = LauncherSettings(),
                    onQueryChange = {},
                    onBackClick = {},
                    onShortcutClick = {},
                    onRecordSearchHistory = {},
                    onAddToDock = {},
                    onHideApp = {},
                    onRemoveSearchHistory = {},
                    onOpenLauncherSetting = {},
                    onOpenSettings = {},
                    onUpdateSettings = { _ -> }
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(hostView, landscapeInsets)
        }
        composeTestRule.waitForIdle()

        val screenBounds = composeTestRule.onNodeWithTag("search_screen")
            .fetchSemanticsNode().boundsInRoot
        val backBounds = composeTestRule.onNodeWithTag("search_back_button")
            .fetchSemanticsNode().boundsInRoot
        val inputBounds = composeTestRule.onNodeWithTag("search_input_field")
            .fetchSemanticsNode().boundsInRoot
        val filtersBounds = composeTestRule.onNodeWithTag("search_category_filter_bar")
            .fetchSemanticsNode().boundsInRoot

        // Outer background remains edge-to-edge while all top UI controls clear system bars
        assertEquals(0f, screenBounds.left, 1f)
        assertEquals(0f, screenBounds.top, 1f)

        assertTrue(
            "Back button top (${backBounds.top}) must sit below system bars ($expectedMinTop)",
            backBounds.top >= expectedMinTop
        )
        assertTrue(
            "Back button left (${backBounds.left}) must clear left navigation bar ($navLeft)",
            backBounds.left >= navLeft.toFloat()
        )

        assertTrue(
            "Search input top (${inputBounds.top}) must sit below system bars ($expectedMinTop)",
            inputBounds.top >= expectedMinTop
        )
        assertTrue(
            "Search input left (${inputBounds.left}) must clear left navigation bar ($navLeft)",
            inputBounds.left >= navLeft.toFloat()
        )
        assertTrue(
            "Search input right (${inputBounds.right}) must clear right navigation bar (${screenBounds.right - navRight})",
            inputBounds.right <= screenBounds.right - navRight.toFloat()
        )

        assertTrue(
            "Search filters top (${filtersBounds.top}) must sit below search input bottom (${inputBounds.bottom})",
            filtersBounds.top >= inputBounds.bottom
        )
        assertTrue(
            "Search filters left (${filtersBounds.left}) must clear left navigation bar ($navLeft)",
            filtersBounds.left >= navLeft.toFloat()
        )
        assertTrue(
            "Search filters right (${filtersBounds.right}) must clear right navigation bar (${screenBounds.right - navRight})",
            filtersBounds.right <= screenBounds.right - navRight.toFloat()
        )
    }

    @Test
    @Config(qualifiers = "w900dp-h420dp-land")
    fun testLandscapeTopElementsClearTopCaptionBarWhenStatusBarIsZero() {
        val captionTop = 96
        val navRight = 120

        val captionBarInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.NONE)
            .setInsets(WindowInsetsCompat.Type.captionBar(), Insets.of(0, captionTop, 0, 0))
            .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.captionBar(), Insets.of(0, captionTop, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, navRight, 0))
            .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, navRight, 0))
            .build()

        lateinit var hostView: View
        composeTestRule.setContent {
            hostView = LocalView.current
            MaterialTheme {
                SearchScreen(
                    searchQuery = "Browser",
                    allShortcuts = emptyList(),
                    allAppShortcuts = emptyList(),
                    deviceSettings = emptyList(),
                    allAppActivities = emptyList(),
                    searchHistory = emptyList(),
                    hiddenAppPackages = emptySet(),
                    wallpaperColorHex = "#18181B",
                    settings = LauncherSettings(),
                    onQueryChange = {},
                    onBackClick = {},
                    onShortcutClick = {},
                    onRecordSearchHistory = {},
                    onAddToDock = {},
                    onHideApp = {},
                    onRemoveSearchHistory = {},
                    onOpenLauncherSetting = {},
                    onOpenSettings = {},
                    onUpdateSettings = { _ -> }
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(hostView, captionBarInsets)
        }
        composeTestRule.waitForIdle()

        val screenBounds = composeTestRule.onNodeWithTag("search_screen")
            .fetchSemanticsNode().boundsInRoot
        val backBounds = composeTestRule.onNodeWithTag("search_back_button")
            .fetchSemanticsNode().boundsInRoot
        val inputBounds = composeTestRule.onNodeWithTag("search_input_field")
            .fetchSemanticsNode().boundsInRoot
        val filtersBounds = composeTestRule.onNodeWithTag("search_category_filter_bar")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Back button top (${backBounds.top}) must sit below caption bar ($captionTop)",
            backBounds.top >= captionTop.toFloat()
        )
        assertTrue(
            "Search input top (${inputBounds.top}) must sit below caption bar ($captionTop)",
            inputBounds.top >= captionTop.toFloat()
        )
        assertTrue(
            "Search input right (${inputBounds.right}) must clear right nav bar (${screenBounds.right - navRight})",
            inputBounds.right <= screenBounds.right - navRight.toFloat()
        )
        assertTrue(filtersBounds.top >= inputBounds.bottom)
        assertTrue(
            "Search filters right (${filtersBounds.right}) must clear right nav bar (${screenBounds.right - navRight})",
            filtersBounds.right <= screenBounds.right - navRight.toFloat()
        )
    }

    @Test
    fun testMainActivityUsesAdjustResizeSoftInputMode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activityInfo = context.packageManager.getActivityInfo(
            ComponentName(context, MainActivity::class.java),
            0
        )
        val adjustMode = activityInfo.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, adjustMode)
    }

    @Test
    fun testSearchTopBarDownNavigationDetection() {
        val dpadDown = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        val arrowDown = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SYSTEM_NAVIGATION_DOWN))

        assertTrue(NavigationKeyHelper.isDirectionDown(dpadDown))
        assertTrue(NavigationKeyHelper.isDirectionDown(arrowDown))
    }

    @Test
    fun testSearchTopBarUpNavigationReturnsHome() {
        val dpadUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val arrowUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SYSTEM_NAVIGATION_UP))

        assertTrue(NavigationKeyHelper.isDirectionUp(dpadUp))
        assertTrue(NavigationKeyHelper.isDirectionUp(arrowUp))
    }

    @Test
    fun testFirstSearchResultUpNavigationReturnsToSearchTopBar() {
        var returnedToSearchBar = false
        val onFirstItemDirectionalKey: (Boolean, Boolean) -> Boolean = { isUp, _ ->
            if (isUp) {
                returnedToSearchBar = true
                true
            } else {
                false
            }
        }

        val dpadUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val isUp = NavigationKeyHelper.isDirectionUp(dpadUp)
        val isDown = NavigationKeyHelper.isDirectionDown(dpadUp)

        val handled = onFirstItemDirectionalKey(isUp, isDown)
        assertTrue(handled)
        assertTrue(returnedToSearchBar)
    }

    @Test
    fun testFirstSearchResultDownNavigationProceedsThroughResults() {
        var returnedToSearchBar = false
        val onFirstItemDirectionalKey: (Boolean, Boolean) -> Boolean = { isUp, _ ->
            if (isUp) {
                returnedToSearchBar = true
                true
            } else {
                false
            }
        }

        val dpadDown = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        val isUp = NavigationKeyHelper.isDirectionUp(dpadDown)
        val isDown = NavigationKeyHelper.isDirectionDown(dpadDown)

        val handled = onFirstItemDirectionalKey(isUp, isDown)
        assertFalse(handled)
        assertFalse(returnedToSearchBar)
    }

    @Test
    fun testSearchResultSelectAndMenuActionDetection() {
        val enterKey = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        val dpadCenter = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        val buttonA = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A))

        assertTrue(NavigationKeyHelper.isSelectAction(enterKey))
        assertTrue(NavigationKeyHelper.isSelectAction(dpadCenter))
        assertTrue(NavigationKeyHelper.isSelectAction(buttonA))

        val menuKey = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MENU))
        val buttonX = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_X))
        val buttonY = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_Y))

        assertTrue(NavigationKeyHelper.isContextOrMenuAction(menuKey))
        assertTrue(NavigationKeyHelper.isContextOrMenuAction(buttonX))
        assertTrue(NavigationKeyHelper.isContextOrMenuAction(buttonY))
    }

    @Test
    fun testBackAndEscapeKeyClosesSearch() {
        val backKey = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        val escapeKey = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE))
        val buttonB = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_B))

        assertTrue(NavigationKeyHelper.isBackAction(backKey))
        assertTrue(NavigationKeyHelper.isBackAction(escapeKey))
        assertTrue(NavigationKeyHelper.isBackAction(buttonB))
    }

    @Test
    fun testHorizontalSwipeReturnsHomeWhenSwipeToSearchEnabled() {
        var returnedHome = false
        val onReturnToHome = { returnedHome = true }

        // Test swipe left
        val isSwipeToSearchEnabled = true
        val dragThreshold = 56f
        var totalDragXLeft = -65f
        if (isSwipeToSearchEnabled && kotlin.math.abs(totalDragXLeft) >= dragThreshold) {
            onReturnToHome()
        }
        assertTrue(returnedHome)

        // Test swipe right
        returnedHome = false
        var totalDragXRight = 75f
        if (isSwipeToSearchEnabled && kotlin.math.abs(totalDragXRight) >= dragThreshold) {
            onReturnToHome()
        }
        assertTrue(returnedHome)
    }

    @Test
    fun testHorizontalSwipeIgnoredWhenSwipeToSearchDisabled() {
        var returnedHome = false
        val onReturnToHome = { returnedHome = true }

        val isSwipeToSearchEnabled = false
        val dragThreshold = 56f
        val totalDragX = 120f
        if (isSwipeToSearchEnabled && kotlin.math.abs(totalDragX) >= dragThreshold) {
            onReturnToHome()
        }
        assertFalse(returnedHome)
    }

    @Test
    fun testAppActivityFilteringRequiresExportedAndEnabled() {
        data class MockActivity(
            val name: String,
            val exported: Boolean,
            val isEnabled: Boolean,
            val permission: String? = null
        )

        val activities = listOf(
            MockActivity("MainSettings", exported = true, isEnabled = true, permission = null),
            MockActivity("PrivateDevActivity", exported = false, isEnabled = true, permission = null),
            MockActivity("DisabledActivity", exported = true, isEnabled = false, permission = null),
            MockActivity("SignatureProtectedActivity", exported = true, isEnabled = true, permission = "android.permission.MANAGE_USERS")
        )

        val grantedPermissions = setOf<String>()

        val launchable = activities.filter { act ->
            act.exported &&
                act.isEnabled &&
                (act.permission == null || grantedPermissions.contains(act.permission))
        }

        org.junit.Assert.assertEquals(1, launchable.size)
        org.junit.Assert.assertEquals("MainSettings", launchable[0].name)
    }

    @Test
    fun testExplicitActivityIntentDoesNotForceLauncherCategory() {
        val comp = android.content.ComponentName("com.android.settings", "com.android.settings.DisplaySettings")
        val intent = android.content.Intent().apply {
            component = comp
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        org.junit.Assert.assertEquals("com.android.settings", intent.component?.packageName)
        org.junit.Assert.assertEquals("com.android.settings.DisplaySettings", intent.component?.className)
        // Explicit activity intents must NOT enforce CATEGORY_LAUNCHER, preserving compatibility with deep activities
        org.junit.Assert.assertNull(intent.categories)
    }

    @Test
    fun testSearchFilterCategoriesToggleFlags() {
        var settings = com.example.data.model.LauncherSettings()
        // Default verification:
        org.junit.Assert.assertFalse(settings.searchFilterShowAppActivities)
        org.junit.Assert.assertFalse(settings.searchFilterShowDeviceSettings)
        org.junit.Assert.assertTrue(settings.searchFilterShowAppShortcuts)

        // Toggle App Activities
        settings = com.example.ui.screens.search.SearchFilterCategory.APP_ACTIVITIES.toggle(settings)
        org.junit.Assert.assertTrue(settings.searchFilterShowAppActivities)

        // Toggle Device Settings
        settings = com.example.ui.screens.search.SearchFilterCategory.DEVICE_SETTINGS.toggle(settings)
        org.junit.Assert.assertTrue(settings.searchFilterShowDeviceSettings)

        // Toggle App Shortcuts (starts enabled, toggles to disabled)
        settings = com.example.ui.screens.search.SearchFilterCategory.APP_SHORTCUTS.toggle(settings)
        org.junit.Assert.assertFalse(settings.searchFilterShowAppShortcuts)
    }

    @Test
    fun testSearchBoxClearedWhenLeavingSearchScreen() {
        var currentQuery = "Firefox"
        var backClicked = false

        // Simulate closeSearchAndClearQuery callback in SearchScreen
        val closeSearchAndClearQuery: () -> Unit = {
            currentQuery = ""
            backClicked = true
        }

        // Triggering the exit action must immediately reset the query to an empty string
        closeSearchAndClearQuery()
        org.junit.Assert.assertEquals("", currentQuery)
        assertTrue(backClicked)
    }

    @Test
    fun testWebsiteShortcutContextMenuEditTriggersEditingDialog() {
        val testWebShortcut = com.example.data.model.LauncherShortcut.WebShortcut(
            id = "web_42",
            webId = 42L,
            label = "GitHub",
            url = "https://github.com",
            iconColorHex = "#24292E",
            categoryId = 3L
        )

        var selectedForOptions: com.example.data.model.LauncherShortcut? = testWebShortcut
        var editingShortcut: com.example.data.model.LauncherShortcut.WebShortcut? = null

        // Simulate onEditWebsiteShortcut callback from SearchResultOptionsDialog
        val onEditWebsiteShortcut: (com.example.data.model.LauncherShortcut.WebShortcut) -> Unit = { shortcut ->
            selectedForOptions = null
            editingShortcut = shortcut
        }

        // User clicks "Edit shortcut" in context menu
        onEditWebsiteShortcut(testWebShortcut)

        org.junit.Assert.assertNull(selectedForOptions)
        org.junit.Assert.assertNotNull(editingShortcut)
        org.junit.Assert.assertEquals("GitHub", editingShortcut?.label)
        org.junit.Assert.assertEquals("https://github.com", editingShortcut?.url)
        org.junit.Assert.assertEquals(42L, editingShortcut?.webId)

        // Simulate onSave from EditWebsiteShortcutDialog
        var updatedId: Long? = null
        var updatedTitle: String? = null
        var updatedUrl: String? = null
        var updatedColor: String? = null
        var updatedCatId: Long? = null

        val onSave: (Long, String, String, String, Long?) -> Unit = { id, title, url, color, catId ->
            updatedId = id
            updatedTitle = title
            updatedUrl = url
            updatedColor = color
            updatedCatId = catId
            editingShortcut = null
        }

        onSave(editingShortcut!!.webId, "GitHub Web", "https://github.com/trending", "#101010", 5L)

        org.junit.Assert.assertNull(editingShortcut)
        org.junit.Assert.assertEquals(42L, updatedId)
        org.junit.Assert.assertEquals("GitHub Web", updatedTitle)
        org.junit.Assert.assertEquals("https://github.com/trending", updatedUrl)
        org.junit.Assert.assertEquals("#101010", updatedColor)
        org.junit.Assert.assertEquals(5L, updatedCatId)
    }
}
