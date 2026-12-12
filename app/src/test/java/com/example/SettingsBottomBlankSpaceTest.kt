package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.LauncherSettings
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSubScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
class SettingsBottomBlankSpaceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun allSettingsScreensHaveBottomBlankSpaceMatchingConfirmationDialogueHeight() {
        val allScreens = listOf(
            SettingsSubScreen.HUB,
            SettingsSubScreen.LAUNCHER_APPEARANCE,
            SettingsSubScreen.ICON_APPEARANCE,
            SettingsSubScreen.NOTIFICATION_INDICATORS,
            SettingsSubScreen.DOCK_LAYOUT,
            SettingsSubScreen.FOLDER_LAYOUT,
            SettingsSubScreen.WIDGET_CONFIGURATION,
            SettingsSubScreen.APP_DRAWER_LAYOUT,
            SettingsSubScreen.SEARCH,
            SettingsSubScreen.DISPLAY_BEHAVIOUR
        )

        var currentScreen by mutableStateOf(SettingsSubScreen.SEARCH)
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    settings = LauncherSettings(),
                    initialSubScreen = currentScreen,
                    onUpdateSettings = {},
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        // Measure the blank space height on each screen before modifying settings
        val spacerHeightsByScreen = mutableMapOf<SettingsSubScreen, Float>()
        allScreens.forEach { subScreen ->
            currentScreen = subScreen
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("settings_bottom_spacer", useUnmergedTree = true).assertExists()
            val spacerHeightPx = composeTestRule.onNodeWithTag("settings_bottom_spacer", useUnmergedTree = true)
                .fetchSemanticsNode().size.height.toFloat()
            spacerHeightsByScreen[subScreen] = spacerHeightPx
        }

        // Now trigger a setting change on SEARCH so the Settings Modified Confirmation dialogue renders
        currentScreen = SettingsSubScreen.SEARCH
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Search History")[0].performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_apply_button").assertIsDisplayed()

        val bannerHeightPx = composeTestRule.onNodeWithTag("settings_bottom_bar")
            .fetchSemanticsNode().boundsInRoot.height
        assertTrue("Confirmation dialogue must have positive height", bannerHeightPx > 50f)

        allScreens.forEach { subScreen ->
            val spacerHeightPx = spacerHeightsByScreen.getValue(subScreen)
            assertTrue(
                "Bottom blank space on $subScreen ($spacerHeightPx px) must match confirmation dialogue ($bannerHeightPx px)",
                abs(spacerHeightPx - bannerHeightPx) <= 1f
            )
        }
    }

    @Test
    fun scrollingToBottomAndModifyingSettingRevealsDialogueSmoothlyWithoutShiftingBottomControl() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    settings = LauncherSettings(),
                    initialSubScreen = SettingsSubScreen.DOCK_LAYOUT,
                    onUpdateSettings = {},
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val spacerHeightBefore = composeTestRule.onNodeWithTag("settings_bottom_spacer", useUnmergedTree = true)
            .fetchSemanticsNode().size.height.toFloat()

        // Scroll all the way to the bottom blank space of Dock Layout Settings
        composeTestRule.onNodeWithTag("settings_bottom_spacer", useUnmergedTree = true)
            .performScrollTo()
        composeTestRule.waitForIdle()

        val bottomSliderBoundsBefore = composeTestRule.onNodeWithText("Dock Lower Padding")
            .fetchSemanticsNode().boundsInRoot

        // Modify the bottom-most setting (Dock Lower Padding slider increase button)
        composeTestRule.onNodeWithContentDescription("Increase Dock Lower Padding")
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_apply_button").assertIsDisplayed()

        val bottomSliderBoundsAfter = composeTestRule.onNodeWithText("Dock Lower Padding")
            .fetchSemanticsNode().boundsInRoot
        val bannerBounds = composeTestRule.onNodeWithTag("settings_bottom_bar")
            .fetchSemanticsNode().boundsInRoot

        assertEquals(
            "Bottom blank space height ($spacerHeightBefore px) must equal confirmation dialogue height (${bannerBounds.height} px)",
            spacerHeightBefore,
            bannerBounds.height,
            1f
        )
        assertEquals(
            "Bottom control vertical position must stay stationary (before=$bottomSliderBoundsBefore, after=$bottomSliderBoundsAfter, banner=$bannerBounds)",
            bottomSliderBoundsBefore.top,
            bottomSliderBoundsAfter.top,
            1f
        )
        assertTrue(
            "Bottom control (bottom=${bottomSliderBoundsAfter.bottom}) must remain completely above confirmation dialogue (top=${bannerBounds.top})",
            bottomSliderBoundsAfter.bottom <= bannerBounds.top + 1f
        )
    }

    @Test
    @Config(qualifiers = "w800dp-h400dp-land")
    fun landscapeBottomBlankSpaceMatchesConfirmationDialogueHeight() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    settings = LauncherSettings(),
                    initialSubScreen = SettingsSubScreen.DISPLAY_BEHAVIOUR,
                    onUpdateSettings = {},
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val spacerHeightBefore = composeTestRule.onNodeWithTag("settings_bottom_spacer", useUnmergedTree = true)
            .fetchSemanticsNode().size.height.toFloat()

        composeTestRule.onNodeWithTag("settings_bottom_spacer", useUnmergedTree = true)
            .performScrollTo()
        composeTestRule.waitForIdle()

        val iconPressBoundsBefore = composeTestRule.onNodeWithText("Icon Press Animation")
            .fetchSemanticsNode().boundsInRoot

        composeTestRule.onNodeWithText("Icon Press Animation")
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_apply_button").assertIsDisplayed()

        val bannerBounds = composeTestRule.onNodeWithTag("settings_bottom_bar")
            .fetchSemanticsNode().boundsInRoot
        val iconPressBoundsAfter = composeTestRule.onNodeWithText("Icon Press Animation")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Landscape bottom blank space ($spacerHeightBefore px) must match confirmation dialogue (${bannerBounds.height} px)",
            abs(spacerHeightBefore - bannerBounds.height) <= 1f
        )
        assertEquals(
            "Landscape bottom control must stay stationary (before=$iconPressBoundsBefore, after=$iconPressBoundsAfter, banner=$bannerBounds)",
            iconPressBoundsBefore.top,
            iconPressBoundsAfter.top,
            1f
        )
        assertTrue(
            "Landscape bottom control must remain above confirmation dialogue",
            iconPressBoundsAfter.bottom <= bannerBounds.top + 1f
        )
    }
}
