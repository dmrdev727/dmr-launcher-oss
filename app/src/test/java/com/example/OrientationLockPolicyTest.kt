package com.example

import android.content.pm.ActivityInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.ui.navigation.LauncherScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.DMRLauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OrientationLockPolicyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun autoOrientationAllowsRotationOnlyOnCleanHomeScreen() {
        val result = resolveRequestedOrientation(
            orientationLock = "SYSTEM",
            currentScreen = LauncherScreen.HOME,
            hasActiveFolder = false,
            hasHomeOverlayOpen = false,
            isTutorialVisible = false
        )
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, result)
    }

    @Test
    fun autoOrientationLocksOnEveryNonHomeScreen() {
        LauncherScreen.entries
            .filter { it != LauncherScreen.HOME }
            .forEach { screen ->
                val result = resolveRequestedOrientation(
                    orientationLock = "SYSTEM",
                    currentScreen = screen,
                    hasActiveFolder = false,
                    hasHomeOverlayOpen = false,
                    isTutorialVisible = false
                )
                assertEquals(
                    "Expected LOCKED for $screen",
                    ActivityInfo.SCREEN_ORIENTATION_LOCKED,
                    result
                )
            }
    }

    @Test
    fun autoOrientationLocksOnHomeWhenFolderOverlayOrTutorialIsOpen() {
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_LOCKED,
            resolveRequestedOrientation(
                orientationLock = "SYSTEM",
                currentScreen = LauncherScreen.HOME,
                hasActiveFolder = true,
                hasHomeOverlayOpen = false,
                isTutorialVisible = false
            )
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_LOCKED,
            resolveRequestedOrientation(
                orientationLock = "SYSTEM",
                currentScreen = LauncherScreen.HOME,
                hasActiveFolder = false,
                hasHomeOverlayOpen = true,
                isTutorialVisible = false
            )
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_LOCKED,
            resolveRequestedOrientation(
                orientationLock = "SYSTEM",
                currentScreen = LauncherScreen.HOME,
                hasActiveFolder = false,
                hasHomeOverlayOpen = false,
                isTutorialVisible = true
            )
        )
    }

    @Test
    fun explicitPortraitAndLandscapeAlwaysOverrideRegardlessOfScreenOrOverlays() {
        LauncherScreen.entries.forEach { screen ->
            assertEquals(
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
                resolveRequestedOrientation(
                    orientationLock = "PORTRAIT",
                    currentScreen = screen,
                    hasActiveFolder = true,
                    hasHomeOverlayOpen = true,
                    isTutorialVisible = true
                )
            )
            assertEquals(
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                resolveRequestedOrientation(
                    orientationLock = "landscape",
                    currentScreen = screen,
                    hasActiveFolder = true,
                    hasHomeOverlayOpen = true,
                    isTutorialVisible = true
                )
            )
        }
    }

    @Test
    fun homeScreenReportsOverlayVisibilityForFolderAndDockSetupPrompt() {
        val events = mutableListOf<Boolean>()
        var activeFolder by mutableStateOf<DockSlotContent.Folder?>(null)
        var showDockSetupPrompt by mutableStateOf(false)

        composeTestRule.setContent {
            DMRLauncherTheme(
                themeMode = "DARK",
                wallpaperColorHex = "#000000",
                themeColorHex = "#2196F3",
                dockWidgetOpacity = 0.8f
            ) {
                HomeScreen(
                    settings = LauncherSettings(hasCompletedTutorial = true, orientationLock = "SYSTEM"),
                    burnInOffset = Offset.Zero,
                    dockSlots = List(4) { DockSlotContent.Empty },
                    installedApps = emptyList(),
                    categories = emptyList(),
                    activeFolder = activeFolder,
                    showDockSetupPrompt = showDockSetupPrompt,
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
                    onOpenSearch = {},
                    onOverlayVisibilityChanged = { visible -> events.add(visible) }
                )
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(false, events.lastOrNull())

        composeTestRule.runOnIdle {
            activeFolder = DockSlotContent.Folder(folderId = 1L, name = "Work", items = emptyList())
        }
        composeTestRule.waitForIdle()
        assertEquals(true, events.lastOrNull())

        composeTestRule.runOnIdle {
            activeFolder = null
        }
        composeTestRule.waitForIdle()
        assertEquals(false, events.lastOrNull())

        composeTestRule.runOnIdle {
            showDockSetupPrompt = true
        }
        composeTestRule.waitForIdle()
        assertEquals(true, events.lastOrNull())

        composeTestRule.runOnIdle {
            showDockSetupPrompt = false
        }
        composeTestRule.waitForIdle()
        assertEquals(false, events.lastOrNull())
    }
}
