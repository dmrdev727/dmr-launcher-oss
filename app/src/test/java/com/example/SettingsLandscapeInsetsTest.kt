package com.example

import android.view.View
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.data.model.LauncherSettings
import com.example.ui.screens.AppNotificationSettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSubScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h400dp-land")
class SettingsLandscapeInsetsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSettingsScreenRespectsRightVerticalNavigationBarInLandscape() {
        var hostView: View? = null
        var navBarWidthPx = 0
        var statusBarHeightPx = 0

        composeTestRule.setContent {
            val view = LocalView.current
            val density = LocalDensity.current
            hostView = view
            navBarWidthPx = with(density) { 48.dp.toPx() }.roundToInt()
            statusBarHeightPx = with(density) { 24.dp.toPx() }.roundToInt()

            MaterialTheme {
                SettingsScreen(
                    settings = LauncherSettings(),
                    initialSubScreen = SettingsSubScreen.LAUNCHER_APPEARANCE,
                    onUpdateSettings = {},
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val view = requireNotNull(hostView)
        composeTestRule.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(
                    WindowInsetsCompat.Type.statusBars(),
                    Insets.of(0, statusBarHeightPx, 0, 0)
                )
                .setInsets(
                    WindowInsetsCompat.Type.navigationBars(),
                    Insets.of(0, 0, navBarWidthPx, 0)
                )
                .build()
            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }
        composeTestRule.waitForIdle()

        val screenWidth = composeTestRule.onNodeWithTag("settings_screen")
            .fetchSemanticsNode().boundsInRoot.right
        val appearanceContentBounds = composeTestRule.onNodeWithTag("settings_launcher_appearance_content")
            .fetchSemanticsNode().boundsInRoot
        val titleBounds = composeTestRule.onNodeWithText("Launcher Appearance")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Settings content right (${appearanceContentBounds.right}) must not overlap right nav bar (max ${screenWidth - navBarWidthPx})",
            appearanceContentBounds.right <= screenWidth - navBarWidthPx + 1f
        )
        assertTrue(
            "Top bar title top (${titleBounds.top}) must be below status bar ($statusBarHeightPx)",
            titleBounds.top >= statusBarHeightPx - 1f
        )
    }

    @Test
    fun testSettingsScreenRespectsLeftVerticalNavigationBarInLandscape() {
        var hostView: View? = null
        var navBarWidthPx = 0

        composeTestRule.setContent {
            val view = LocalView.current
            val density = LocalDensity.current
            hostView = view
            navBarWidthPx = with(density) { 48.dp.toPx() }.roundToInt()

            MaterialTheme {
                SettingsScreen(
                    settings = LauncherSettings(),
                    initialSubScreen = SettingsSubScreen.LAUNCHER_APPEARANCE,
                    onUpdateSettings = {},
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val view = requireNotNull(hostView)
        composeTestRule.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(
                    WindowInsetsCompat.Type.navigationBars(),
                    Insets.of(navBarWidthPx, 0, 0, 0)
                )
                .build()
            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }
        composeTestRule.waitForIdle()

        val appearanceContentBounds = composeTestRule.onNodeWithTag("settings_launcher_appearance_content")
            .fetchSemanticsNode().boundsInRoot
        val backButtonBounds = composeTestRule.onNodeWithContentDescription("Back")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Settings content left (${appearanceContentBounds.left}) must be offset past left nav bar ($navBarWidthPx)",
            appearanceContentBounds.left >= navBarWidthPx - 1f
        )
        assertTrue(
            "Top bar back button left (${backButtonBounds.left}) must be offset past left nav bar ($navBarWidthPx)",
            backButtonBounds.left >= navBarWidthPx - 1f
        )
    }

    @Test
    fun testAppNotificationSettingsScreenRespectsLandscapeNavigationBar() {
        var hostView: View? = null
        var navBarWidthPx = 0

        composeTestRule.setContent {
            val view = LocalView.current
            val density = LocalDensity.current
            hostView = view
            navBarWidthPx = with(density) { 48.dp.toPx() }.roundToInt()

            MaterialTheme {
                AppNotificationSettingsScreen(
                    settings = LauncherSettings(),
                    allApps = emptyList(),
                    onToggleIgnoreApp = { _, _ -> },
                    onSetAllIgnored = {},
                    onBackClick = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val view = requireNotNull(hostView)
        composeTestRule.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(
                    WindowInsetsCompat.Type.navigationBars(),
                    Insets.of(0, 0, navBarWidthPx, 0)
                )
                .build()
            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }
        composeTestRule.waitForIdle()

        val screenBounds = composeTestRule.onNodeWithTag("app_notification_settings_screen")
            .fetchSemanticsNode().boundsInRoot
        val titleBounds = composeTestRule.onNodeWithText("Notification Dot Display")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "App notification overview title right (${titleBounds.right}) must not overlap right nav bar (max ${screenBounds.right - navBarWidthPx})",
            titleBounds.right <= screenBounds.right - navBarWidthPx + 1f
        )
    }
}
