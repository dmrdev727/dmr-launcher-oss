package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.PinnedShortcutEntity
import com.example.data.repository.LauncherSettingsSerializer
import com.example.ui.components.ContextMenuOverlay
import com.example.ui.components.contextmenu.DynamicShortcutsSection
import com.example.ui.components.folder.FolderContextMenuDialog
import com.example.ui.screens.home.HomeScreenContextMenu
import com.example.ui.screens.search.SearchResultOptionsDialog
import com.example.util.DynamicAppShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests verifying Icon Shape defaults, Reshape Legacy Icons setting defaults,
 * pinned shortcut renaming models, and App Shortcut exclusion and filtering logic.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShortcutCustomisationAndFilteringTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testLauncherSettingsDefaults() {
        val settings = LauncherSettings()
        // 1. Icon Shape default must be "Square"
        assertEquals("Square", settings.adaptiveIconShape)
        // 2. UI Style default must be "Square"
        assertEquals("Square", settings.uiStyle)
        // 3. Reshape Legacy Icons must default to false (disabled)
        assertFalse(settings.enableLegacyAdaptiveIcons)
        // Hidden App Shortcuts must be empty by default
        assertTrue(settings.hiddenAppShortcutKeys.isEmpty())
    }

    @Test
    fun testLauncherSettingsSerializerDefaults() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_launcher_settings_defaults"
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val serializer = LauncherSettingsSerializer(context, prefs)
        val loaded = serializer.loadSettings()
        assertEquals("Square", loaded.adaptiveIconShape)
        assertEquals("Square", loaded.uiStyle)
        assertFalse(loaded.enableLegacyAdaptiveIcons)
        assertTrue(loaded.hiddenAppShortcutKeys.isEmpty())
        assertFalse("Burn-in protection must default to disabled for new installations", loaded.isBurnInProtectionEnabled)
        assertFalse("LauncherSettings model must default isBurnInProtectionEnabled to false", LauncherSettings().isBurnInProtectionEnabled)

        // Verifying toggling and saving burn-in protection to true persists
        serializer.saveSettings(loaded.copy(isBurnInProtectionEnabled = true))
        val reloaded = serializer.loadSettings()
        assertTrue(reloaded.isBurnInProtectionEnabled)
    }

    @Test
    fun testPinnedShortcutRenameModel() {
        val original = PinnedShortcutEntity(
            id = 101L,
            shortcutId = "fennec_wiki_page",
            packageName = "org.mozilla.fennec_fdroid",
            label = "Wikipedia",
            appName = "Fennec",
            iconPath = "/data/user/0/io.github.dmrdev727.dmrlauncher/files/icons/fennec_wiki.png"
        )

        assertEquals("Wikipedia", original.label)

        // Renaming pinned shortcut
        val renamed = original.copy(label = "Encyclopedia - Wiki")
        assertEquals(101L, renamed.id)
        assertEquals("fennec_wiki_page", renamed.shortcutId)
        assertEquals("org.mozilla.fennec_fdroid", renamed.packageName)
        assertEquals("Encyclopedia - Wiki", renamed.label)
    }

    @Test
    fun testHiddenAppShortcutsFiltering() {
        val shortcut1 = DynamicAppShortcut(
            id = "org.mozilla.fennec_fdroid_open_tab",
            packageName = "org.mozilla.fennec_fdroid",
            shortcutId = "open_tab",
            shortLabel = "New Tab",
            longLabel = "Open New Tab",
            appName = "Fennec",
            iconBitmap = null,
            intent = null
        )
        val shortcut2 = DynamicAppShortcut(
            id = "org.mozilla.fennec_fdroid_private_tab",
            packageName = "org.mozilla.fennec_fdroid",
            shortcutId = "private_tab",
            shortLabel = "Private Tab",
            longLabel = "Open Private Tab",
            appName = "Fennec",
            iconBitmap = null,
            intent = null
        )

        val allShortcuts = listOf(shortcut1, shortcut2)
        val hiddenKeys = setOf("org.mozilla.fennec_fdroid_open_tab")

        val visibleShortcuts = allShortcuts.filter { !hiddenKeys.contains("${it.packageName}_${it.shortcutId}") }
        assertEquals(1, visibleShortcuts.size)
        assertEquals("private_tab", visibleShortcuts[0].shortcutId)
    }

    @Test
    fun testResetAppShortcutsUnfiltering() {
        val pkg = "org.mozilla.fennec_fdroid"
        val hiddenKeys = setOf(
            "org.mozilla.fennec_fdroid_open_tab",
            "org.mozilla.fennec_fdroid_private_tab",
            "com.google.android.youtube_subscriptions"
        )
        val prefix = "${pkg}_"
        val resetKeys = hiddenKeys.filterNot { it == pkg || it.startsWith(prefix) }.toSet()

        // Fennec shortcuts should be unhidden; YouTube shortcut must remain untouched
        assertEquals(1, resetKeys.size)
        assertTrue(resetKeys.contains("com.google.android.youtube_subscriptions"))
        assertFalse(resetKeys.contains("org.mozilla.fennec_fdroid_open_tab"))
        assertFalse(resetKeys.contains("org.mozilla.fennec_fdroid_private_tab"))
    }

    @Test
    fun testHiddenAppShortcutsAlwaysShowResetButtonAcrossMenus() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val targetPkg = "com.example.hidden.app"
        val testApp = LauncherShortcut.App(
            id = targetPkg,
            label = "Test App",
            packageName = targetPkg,
            className = "$targetPkg.MainActivity"
        )
        val hiddenKeys = setOf("${targetPkg}_sc1")
        val resetCalls = mutableListOf<String>()

        composeTestRule.setContent {
            MaterialTheme {
                Column {
                    DynamicShortcutsSection(
                        context = context,
                        dynamicShortcuts = emptyList(),
                        hasHiddenShortcuts = true,
                        onDismiss = {},
                        onResetShortcuts = { resetCalls.add("section:$targetPkg") }
                    )
                    ContextMenuOverlay(
                        targetShortcut = testApp,
                        categories = emptyList(),
                        hiddenAppShortcutKeys = hiddenKeys,
                        onDismiss = {},
                        onOpenSettings = {},
                        onOpenWallpaper = {},
                        onResetAppShortcuts = { pkg -> resetCalls.add("overlay:$pkg") }
                    )
                    HomeScreenContextMenu(
                        settings = LauncherSettings(hiddenAppShortcutKeys = hiddenKeys),
                        selectedDockSlotIndex = 0,
                        selectedDockContent = DockSlotContent.SingleShortcut(testApp),
                        onDismiss = {},
                        onOpenFolder = {},
                        onRenameFolderRequest = {},
                        onAddAppsToFolderRequest = {},
                        onRearrangeFolderRequest = {},
                        onConfirmDockRemovalRequest = { _, _ -> },
                        onCreateFolderAtSlotRequest = {},
                        onAddShortcutToSlotRequest = {},
                        onShortcutClick = {},
                        onOpenSettings = {},
                        onOpenWallpaper = {},
                        onOpenWidgetConfiguration = {},
                        onResetAppShortcuts = { pkg -> resetCalls.add("dock:$pkg") }
                    )
                    FolderContextMenuDialog(
                        shortcut = testApp,
                        context = context,
                        hiddenAppShortcutKeys = hiddenKeys,
                        onDismiss = {},
                        onOpen = {},
                        onRemoveRequest = {},
                        onResetAppShortcuts = { pkg -> resetCalls.add("folder:$pkg") }
                    )
                    SearchResultOptionsDialog(
                        shortcut = testApp,
                        context = context,
                        settings = LauncherSettings(hiddenAppShortcutKeys = hiddenKeys),
                        onDismiss = {},
                        onHideApp = {},
                        onResetAppShortcuts = { pkg -> resetCalls.add("search:$pkg") }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Folder and Search reset buttons are always displayed when hidden shortcuts exist, even with 0 visible shortcuts
        composeTestRule.onNodeWithTag("folder_shortcuts_reset_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("search_shortcuts_reset_button").assertIsDisplayed().performClick()
        // DynamicShortcutsSection + ContextMenuOverlay + HomeScreenContextMenu all expose dynamic_shortcuts_reset_button
        val resetButtons = composeTestRule.onAllNodes(
            androidx.compose.ui.test.hasTestTag("dynamic_shortcuts_reset_button")
        )
        assertEquals(3, resetButtons.fetchSemanticsNodes().size)
        for (i in 0 until 3) {
            resetButtons[i].performClick()
        }
        composeTestRule.waitForIdle()

        assertTrue(resetCalls.contains("section:$targetPkg"))
        assertTrue(resetCalls.contains("overlay:$targetPkg"))
        assertTrue(resetCalls.contains("dock:$targetPkg"))
        assertTrue(resetCalls.contains("folder:$targetPkg"))
        assertTrue(resetCalls.contains("search:$targetPkg"))
    }
}

