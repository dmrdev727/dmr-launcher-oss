package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.core.graphics.ColorUtils
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.DmrDatabase
import com.example.data.model.LauncherSettings
import com.example.data.model.WebsiteShortcutEntity
import com.example.data.repository.LauncherBackupManager
import com.example.data.repository.LauncherSettingsSerializer
import com.example.ui.components.DmrColorCreatorDialog
import com.example.ui.screens.settings.SettingsLauncherAppearanceContent
import com.example.ui.screens.settings.SettingsNotificationIndicatorsContent
import com.example.ui.screens.website.CreateWebsiteShortcutCard
import com.example.ui.screens.website.EditWebsiteShortcutDialog
import com.example.ui.theme.adjustRgbLightness
import com.example.ui.theme.normalizeSixDigitHexOrNull
import com.example.ui.theme.parseRgbFromHex
import com.example.ui.theme.rgbToHex
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ColorCreatorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testHexAndRgbConversionHelpers() {
        assertEquals("#1A2B3C", normalizeSixDigitHexOrNull("#1a2b3c"))
        assertEquals("#ABCDEF", normalizeSixDigitHexOrNull("  abcdef "))
        assertNull(normalizeSixDigitHexOrNull("#12345"))
        assertNull(normalizeSixDigitHexOrNull("#FF112233"))
        assertNull(normalizeSixDigitHexOrNull("not-hex"))

        assertEquals("#00FF80", rgbToHex(-10, 300, 128))
        assertEquals(Triple(16, 185, 129), parseRgbFromHex("#10B981"))
        assertEquals(Triple(255, 0, 0), parseRgbFromHex("invalid", Color.Red))
    }

    @Test
    fun testAdjustRgbLightnessPreservesHueAndRespectsBoundaries() {
        // Pure saturated orange-ish hue near high red channel
        val r = 250
        val g = 100
        val b = 20
        val initialHsl = FloatArray(3)
        ColorUtils.RGBToHSL(r, g, b, initialHsl)

        val (brightR, brightG, brightB) = adjustRgbLightness(r, g, b, brighten = true)
        val brightHsl = FloatArray(3)
        ColorUtils.RGBToHSL(brightR, brightG, brightB, brightHsl)
        assertTrue("Brightened colour should increase lightness", brightHsl[2] > initialHsl[2])
        assertTrue("Hue should remain closely preserved when brightening", abs(brightHsl[0] - initialHsl[0]) < 3f)

        val (darkR, darkG, darkB) = adjustRgbLightness(r, g, b, brighten = false)
        val darkHsl = FloatArray(3)
        ColorUtils.RGBToHSL(darkR, darkG, darkB, darkHsl)
        assertTrue("Darkened colour should decrease lightness", darkHsl[2] < initialHsl[2])
        assertTrue("Hue should remain closely preserved when darkening", abs(darkHsl[0] - initialHsl[0]) < 3f)

        // Greyscale endpoints and bounds
        assertEquals(Triple(255, 255, 255), adjustRgbLightness(255, 255, 255, brighten = true))
        assertEquals(Triple(0, 0, 0), adjustRgbLightness(0, 0, 0, brighten = false))
        val fromBlack = adjustRgbLightness(0, 0, 0, brighten = true)
        assertTrue(fromBlack.first > 0 && fromBlack.first == fromBlack.second && fromBlack.second == fromBlack.third)
    }

    @Test
    fun testRecentCustomColorsDeduplicationOrderingAndCap() {
        var settings = LauncherSettings()
        val inputs = listOf(
            "#111111", "#222222", "#333333", "#444444", "#555555",
            "#666666", "#777777", "#888888", "#999999", "222222", "bad"
        )
        inputs.forEach { hex ->
            settings = settings.withAddedRecentCustomColor(hex)
        }

        assertEquals(8, settings.recentCustomColorsHex.size)
        assertEquals(
            listOf("#222222", "#999999", "#888888", "#777777", "#666666", "#555555", "#444444", "#333333"),
            settings.recentCustomColorsHex
        )
    }

    @Test
    fun testRecentCustomColorsPersistenceInSerializerAndBackupCompat() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_colour_creator_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        try {
            val serializer = LauncherSettingsSerializer(context, prefs)
            val saved = LauncherSettings(
                recentCustomColorsHex = listOf("#123456", "#ABCDEF", "#00AA55")
            )
            serializer.saveSettings(saved)
            val loaded = serializer.loadSettings()
            assertEquals(listOf("#123456", "#ABCDEF", "#00AA55"), loaded.recentCustomColorsHex)
        } finally {
            prefs.edit().clear().commit()
        }

        // Legacy backup missing recentCustomColorsHex keeps empty fallback cleanly
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val backupManager = LauncherBackupManager(db.dmrDao())
            val legacyJson = """
                {
                  "backupSchemaVersion": 3,
                  "settings": {
                    "themeMode": "DARK"
                  }
                }
            """.trimIndent()
            var restored = LauncherSettings(recentCustomColorsHex = listOf("#FF0000"))
            backupManager.importFullBackupJson(
                jsonString = legacyJson,
                updateSettings = { transform -> restored = transform(restored) },
                saveSearchHistory = {}
            )
            assertEquals(listOf("#FF0000"), restored.recentCustomColorsHex)
        } finally {
            db.close()
        }
    }

    @Test
    fun testDmrColorCreatorDialogRgbBrightnessPresetsRecentAndHexSync() {
        var appliedHex: String? = null
        var dismissed = false

        composeTestRule.setContent {
            MaterialTheme {
                DmrColorCreatorDialog(
                    entityName = "Dark Background",
                    initialColorHex = "#102030", // RGB(16, 32, 48)
                    presets = listOf("#000000" to "Deep Black", "#F43F5E" to "Rose"),
                    recentColorsHex = listOf("#22AA44"),
                    onDismiss = { dismissed = true },
                    onApply = { appliedHex = it }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_title").assertTextContains("DMR Colour Creator")
        composeTestRule.onNodeWithTag("colour_creator_subtitle").assertTextContains("Dark Background")
        composeTestRule.onNodeWithTag("colour_creator_live_readout").assertDoesNotExist()
        composeTestRule.onNodeWithTag("colour_creator_hex_input").assertTextContains("#102030")
        composeTestRule.onNodeWithTag("colour_creator_red_input").assertTextContains("16")

        // + and - buttons on Red channel
        composeTestRule.onNodeWithTag("colour_creator_red_increase").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_hex_input").assertTextContains("#112030")

        composeTestRule.onNodeWithTag("colour_creator_red_decrease").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_hex_input").assertTextContains("#102030")

        // Exact 0-255 numeric entry on Green channel
        composeTestRule.onNodeWithTag("colour_creator_green_input").performScrollTo().performTextReplacement("200")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().assertTextContains("#10C830")

        // Brightness + button shifts colour brighter
        composeTestRule.onNodeWithTag("colour_creator_brightness_increase").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val hexAfterBrighten = composeTestRule.onNodeWithTag("colour_creator_hex_input").fetchSemanticsNode()
        val editableHex = hexAfterBrighten.config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text
        assertTrue(editableHex != "#10C830")

        // Preset swatch updates RGB and Hex
        composeTestRule.onNodeWithTag("colour_creator_preset_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().assertTextContains("#F43F5E")

        // Recent colour swatch updates RGB and Hex
        composeTestRule.onNodeWithTag("colour_creator_recent_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().assertTextContains("#22AA44")

        // HEX input two-way sync
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performTextInput("#336699")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_red_input").performScrollTo().assertTextContains("51")
        composeTestRule.onNodeWithTag("colour_creator_green_input").performScrollTo().assertTextContains("102")
        composeTestRule.onNodeWithTag("colour_creator_blue_input").performScrollTo().assertTextContains("153")

        // Apply emits normalised hex
        composeTestRule.onNodeWithTag("colour_creator_apply_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("#336699", appliedHex)
        assertEquals(false, dismissed)
    }

    @Test
    fun testLauncherAppearanceHexBoxesOpenColourCreatorAndRecordRecentColours() {
        var latestSettings = LauncherSettings(
            themeMode = "DARK",
            enableWallpaperGradientTint = true
        )

        composeTestRule.setContent {
            MaterialTheme {
                var draft by remember { mutableStateOf(latestSettings) }
                SettingsLauncherAppearanceContent(
                    draftSettings = draft,
                    onSettingsChange = { updated ->
                        draft = updated
                        latestSettings = updated
                    }
                )
            }
        }

        composeTestRule.waitForIdle()

        // Background Colour -> open Colour Creator -> set Hex -> Apply
        composeTestRule.onNodeWithTag("appearance_background_colour_creator_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_title").assertTextContains("DMR Colour Creator")
        composeTestRule.onNodeWithTag("colour_creator_subtitle").assertTextContains("Dark Background")
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().performTextReplacement("#0B132B")
        composeTestRule.onNodeWithTag("colour_creator_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("#0B132B", latestSettings.wallpaperColorHex)
        assertEquals(listOf("#0B132B"), latestSettings.recentCustomColorsHex)

        // Accent Colour -> open Colour Creator -> set Hex -> Apply (updates theme + navBar + recent)
        composeTestRule.onNodeWithTag("appearance_accent_colour_creator_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_title").assertTextContains("DMR Colour Creator")
        composeTestRule.onNodeWithTag("colour_creator_subtitle").assertTextContains("Dark Accent")
        // Verify recently created #0B132B is already offered in Row 6
        composeTestRule.onNodeWithTag("colour_creator_recent_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().performTextReplacement("#2EC4B6")
        composeTestRule.onNodeWithTag("colour_creator_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("#2EC4B6", latestSettings.themeColorHex)
        assertEquals("#2EC4B6", latestSettings.navBarColorHex)
        assertEquals(listOf("#2EC4B6", "#0B132B"), latestSettings.recentCustomColorsHex)

        // Top Gradient Tint -> open Colour Creator -> set Hex -> Apply
        composeTestRule.onNodeWithTag("appearance_gradient_colour_creator_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_title").assertTextContains("DMR Colour Creator")
        composeTestRule.onNodeWithTag("colour_creator_subtitle").assertTextContains("Top Gradient Tint")
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().performTextReplacement("#FF9F1C")
        composeTestRule.onNodeWithTag("colour_creator_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("#FF9F1C", latestSettings.wallpaperGradientTintColorHex)
        assertEquals(listOf("#FF9F1C", "#2EC4B6", "#0B132B"), latestSettings.recentCustomColorsHex)
    }

    @Test
    fun testNotificationIndicatorHexBoxOpensColourCreator() {
        var latestSettings = LauncherSettings(enableNotificationIndicators = true)

        composeTestRule.setContent {
            MaterialTheme {
                var draft by remember { mutableStateOf(latestSettings) }
                SettingsNotificationIndicatorsContent(
                    draftSettings = draft,
                    onSettingsChange = { updated ->
                        draft = updated
                        latestSettings = updated
                    }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notif_indicator_colour_creator_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_title").assertTextContains("DMR Colour Creator")
        composeTestRule.onNodeWithTag("colour_creator_subtitle").assertTextContains("Notification Indicator")
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().performTextReplacement("#8AC926")
        composeTestRule.onNodeWithTag("colour_creator_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("#8AC926", latestSettings.notificationIndicatorColorHex)
        assertEquals(listOf("#8AC926"), latestSettings.recentCustomColorsHex)
    }

    @Test
    fun testWebsiteShortcutsCreateOpensColourCreator() {
        var recordedRecent: String? = null
        var createdColorHex: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    )
                ) {
                    CreateWebsiteShortcutCard(
                        settings = LauncherSettings(recentCustomColorsHex = listOf("#ABCDEF")),
                        categories = emptyList(),
                        categoryNameMap = emptyMap(),
                        onAddShortcut = { _, _, colorHex, _ -> createdColorHex = colorHex },
                        onClearFocus = {},
                        onRecordRecentColor = { recordedRecent = it }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("website_create_colour_creator_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_title").assertTextContains("DMR Colour Creator")
        composeTestRule.onNodeWithTag("colour_creator_subtitle").assertTextContains("Website Shortcut Icon")
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().performTextReplacement("#4A5568")
        composeTestRule.onNodeWithTag("colour_creator_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("#4A5568", recordedRecent)
        composeTestRule.onNodeWithText("Shortcut Title").performScrollTo().performTextInput("Docs")
        composeTestRule.onNodeWithText("Website URL").performScrollTo().performTextInput("https://docs.example.org")
        composeTestRule.onNodeWithText("Add Website Shortcut").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("#4A5568", createdColorHex)
    }

    @Test
    fun testWebsiteShortcutsEditOpensColourCreator() {
        var updatedColorHex: String? = null
        var editRecent: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                EditWebsiteShortcutDialog(
                    shortcut = WebsiteShortcutEntity(
                        id = 1L,
                        title = "Portal",
                        url = "https://portal.example.org",
                        iconColorHex = "#6366F1"
                    ),
                    initialCategoryId = null,
                    settings = LauncherSettings(),
                    categories = emptyList(),
                    categoryNameMap = emptyMap(),
                    onConfirm = { _, _, _, colorHex, _ -> updatedColorHex = colorHex },
                    onDismiss = {},
                    onRecordRecentColor = { editRecent = it }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("website_edit_colour_creator_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colour_creator_title").assertTextContains("DMR Colour Creator")
        composeTestRule.onNodeWithTag("colour_creator_subtitle").assertTextContains("Website Shortcut Icon")
        composeTestRule.onNodeWithTag("colour_creator_hex_input").performScrollTo().performTextReplacement("#E11D48")
        composeTestRule.onNodeWithTag("colour_creator_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("#E11D48", editRecent)
        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()
        assertEquals("#E11D48", updatedColorHex)
    }
}
