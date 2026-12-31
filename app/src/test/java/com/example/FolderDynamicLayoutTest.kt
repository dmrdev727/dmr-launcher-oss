package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.FolderDialog
import com.example.ui.components.folder.calculateClampedFolderOffset
import com.example.ui.components.folder.calculateFolderScaleTransformOrigin
import com.example.ui.components.folder.calculateFolderWindowLayout
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSubScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
class FolderDynamicLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleFolder(itemCount: Int): DockSlotContent.Folder {
        val items = (1..itemCount).map { idx ->
            LauncherShortcut.WebShortcut(
                id = "web_$idx",
                label = "App $idx",
                webId = idx.toLong(),
                url = "https://example.com/$idx",
                iconColorHex = "#336699"
            )
        }
        return DockSlotContent.Folder(
            folderId = 42L,
            name = "Tools",
            items = items
        )
    }

    @Test
    fun testCalculateFolderWindowLayoutSplitsColumnsAndShrinksIconsOnOverflow() {
        val compactSpec = calculateFolderWindowLayout(
            itemCount = 2,
            configuredFolderColumns = 3,
            iconScalePercent = 100,
            iconLabelFontSizeSp = 11,
            availableWidthDp = 400.dp,
            availableHeightDp = 800.dp,
            actionButtonCount = 3
        )
        assertFalse(compactSpec.isShrunkToFitScreen)
        assertEquals(2, compactSpec.effectiveColumns)
        assertEquals(288f, compactSpec.cardWidthDp.value, 0.01f)
        assertEquals(48f, compactSpec.effectiveIconBaseSizeDp.value, 0.01f)

        val overflowSpec = calculateFolderWindowLayout(
            itemCount = 10,
            configuredFolderColumns = 10,
            iconScalePercent = 100,
            iconLabelFontSizeSp = 11,
            availableWidthDp = 360.dp,
            availableHeightDp = 800.dp,
            actionButtonCount = 3
        )
        assertTrue(overflowSpec.isShrunkToFitScreen)
        assertEquals(10, overflowSpec.effectiveColumns)
        // Must cap at 360 - 2 * 16 = 328.dp
        assertEquals(328f, overflowSpec.cardWidthDp.value, 0.01f)
        // Icons must shrink below 48.dp to fit 10 equal columns inside 328.dp
        assertTrue(overflowSpec.effectiveIconBaseSizeDp < 48.dp)
        val totalExpectedWidth = (overflowSpec.cardHorizontalPaddingDp.value * 2f) +
            (overflowSpec.columnWidthDp.value * 10f) +
            (overflowSpec.gridHorizontalSpacingDp.value * 9f)
        assertEquals(328f, totalExpectedWidth, 0.5f)
    }

    @Test
    fun testClampedOffsetAndScaleTransformOriginCentreOnDockAnchor() {
        val centreOffset = calculateClampedFolderOffset(
            containerWidthPx = 800,
            containerHeightPx = 1200,
            cardWidthPx = 240,
            cardHeightPx = 220,
            safetyMarginPx = 16,
            anchorCenterLocal = Offset(400f, 1100f)
        )
        // Horizontally centred on x=400 -> left = 280; vertically clamped at 1200 - 16 - 220 = 964
        assertEquals(280, centreOffset.x)
        assertEquals(964, centreOffset.y)

        val leftEdgeOffset = calculateClampedFolderOffset(
            containerWidthPx = 800,
            containerHeightPx = 1200,
            cardWidthPx = 240,
            cardHeightPx = 220,
            safetyMarginPx = 16,
            anchorCenterLocal = Offset(20f, 1100f)
        )
        assertEquals(16, leftEdgeOffset.x)

        val pivot = calculateFolderScaleTransformOrigin(
            cardTopLeftPx = Offset(leftEdgeOffset.x.toFloat(), leftEdgeOffset.y.toFloat()),
            cardWidthPx = 240f,
            cardHeightPx = 220f,
            anchorCenterLocal = Offset(20f, 1100f)
        )
        assertEquals((20f - 16f) / 240f, pivot.pivotFractionX, 0.01f)
        assertEquals((1100f - 964f) / 220f, pivot.pivotFractionY, 0.01f)
    }

    @Test
    fun testPortraitNarrowFolderSizesToContentInsteadOfFullWidth() {
        var screenWidthPx = 0f
        composeTestRule.setContent {
            screenWidthPx = with(LocalDensity.current) { 400.dp.toPx() }
            MaterialTheme {
                FolderDialog(
                    folder = sampleFolder(2),
                    settings = LauncherSettings(folderColumns = 3, enableAnimations = false),
                    onDismiss = {},
                    onShortcutClick = {},
                    onRemoveItem = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val dialogBounds = composeTestRule.onNodeWithTag("folder_dialog")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Portrait 2-item folder width (${dialogBounds.width}) should be substantially smaller than full width ($screenWidthPx)",
            dialogBounds.width < screenWidthPx * 0.75f
        )
    }

    @Test
    @Config(qualifiers = "w800dp-h400dp-land")
    fun testLandscapeNarrowAndWideFoldersResizeDynamicallyWithoutExceedingScreen() {
        var screenWidthPx = 0f
        var oldFixedLandscapePx = 0f
        var minWidthPx = 0f
        var safetyPx = 0f

        composeTestRule.setContent {
            val density = LocalDensity.current
            screenWidthPx = with(density) { 800.dp.toPx() }
            oldFixedLandscapePx = with(density) { 380.dp.toPx() }
            minWidthPx = with(density) { 288.dp.toPx() }
            safetyPx = with(density) { 16.dp.toPx() }
            MaterialTheme {
                FolderDialog(
                    folder = sampleFolder(2),
                    settings = LauncherSettings(folderColumns = 6, enableAnimations = false),
                    onDismiss = {},
                    onShortcutClick = {},
                    onRemoveItem = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val narrowBounds = composeTestRule.onNodeWithTag("folder_dialog")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Landscape 2-item folder (${narrowBounds.width}) should meet minimum 288dp ($minWidthPx)",
            narrowBounds.width >= minWidthPx - 1f
        )
        assertTrue(
            "Landscape 2-item folder (${narrowBounds.width}) should shrink below old fixed 380dp ($oldFixedLandscapePx)",
            narrowBounds.width < oldFixedLandscapePx * 0.85f
        )
        assertTrue(narrowBounds.left >= safetyPx - 1f)
        assertTrue(narrowBounds.right <= screenWidthPx - safetyPx + 1f)
    }

    @Test
    @Config(qualifiers = "w800dp-h400dp-land")
    fun testLandscapeSixColumnFolderExpandsPastOldFixedCapAndRespectsSafetyMargin() {
        var screenWidthPx = 0f
        var oldFixedLandscapePx = 0f
        var safetyPx = 0f

        composeTestRule.setContent {
            val density = LocalDensity.current
            screenWidthPx = with(density) { 800.dp.toPx() }
            oldFixedLandscapePx = with(density) { 380.dp.toPx() }
            safetyPx = with(density) { 16.dp.toPx() }
            MaterialTheme {
                FolderDialog(
                    folder = sampleFolder(6),
                    settings = LauncherSettings(folderColumns = 6, enableAnimations = false),
                    onDismiss = {},
                    onShortcutClick = {},
                    onRemoveItem = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val wideBounds = composeTestRule.onNodeWithTag("folder_dialog")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Landscape 6-column folder (${wideBounds.width}) should expand wider than old 380dp cap ($oldFixedLandscapePx)",
            wideBounds.width > oldFixedLandscapePx
        )
        assertTrue(wideBounds.left >= safetyPx - 1f)
        assertTrue(wideBounds.right <= screenWidthPx - safetyPx + 1f)
    }

    @Test
    fun testHighFolderColumnsSplitsWidthEquallyAndKeepsAllIconsInsideCard() {
        var screenWidthPx = 0f
        var safetyPx = 0f
        composeTestRule.setContent {
            val density = LocalDensity.current
            screenWidthPx = with(density) { 400.dp.toPx() }
            safetyPx = with(density) { 16.dp.toPx() }
            MaterialTheme {
                FolderDialog(
                    folder = sampleFolder(10),
                    settings = LauncherSettings(folderColumns = 10, enableAnimations = false),
                    onDismiss = {},
                    onShortcutClick = {},
                    onRemoveItem = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val dialogBounds = composeTestRule.onNodeWithTag("folder_dialog")
            .fetchSemanticsNode().boundsInWindow
        assertTrue("Dialog left (${dialogBounds.left}) must respect safety margin ($safetyPx)", dialogBounds.left >= safetyPx - 1f)
        assertTrue(
            "Dialog right (${dialogBounds.right}) must not exceed screen minus safety margin (${screenWidthPx - safetyPx})",
            dialogBounds.right <= screenWidthPx - safetyPx + 1f
        )

        val itemWidths = (1..10).map { idx ->
            val itemBounds = composeTestRule.onNodeWithTag("app_icon_web_$idx")
                .fetchSemanticsNode().boundsInWindow
            assertTrue("Item $idx left must stay inside folder card", itemBounds.left >= dialogBounds.left - 1f)
            assertTrue("Item $idx right must stay inside folder card", itemBounds.right <= dialogBounds.right + 1f)
            itemBounds.width
        }
        val maxW = itemWidths.max()
        val minW = itemWidths.min()
        assertTrue("All 10 columns should split width equally (min=$minW, max=$maxW)", maxW - minW <= 2f)
    }

    @Test
    fun testOpenFolderCentresOnDockAnchorAndClampsAtEdges() {
        var screenWidthPx = 0f
        var screenHeightPx = 0f
        var safetyPx = 0f
        var anchorRect: Rect? = null

        composeTestRule.setContent {
            val density = LocalDensity.current
            screenWidthPx = with(density) { 400.dp.toPx() }
            screenHeightPx = with(density) { 800.dp.toPx() }
            safetyPx = with(density) { 16.dp.toPx() }
            anchorRect = Rect(
                offset = Offset(with(density) { 340.dp.toPx() }, with(density) { 740.dp.toPx() }),
                size = Size(with(density) { 48.dp.toPx() }, with(density) { 48.dp.toPx() })
            )
            MaterialTheme {
                FolderDialog(
                    folder = sampleFolder(2),
                    settings = LauncherSettings(folderColumns = 3, enableAnimations = false),
                    anchorBoundsInScreen = anchorRect,
                    onDismiss = {},
                    onShortcutClick = {},
                    onRemoveItem = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val rightEdgeBounds = composeTestRule.onNodeWithTag("folder_dialog")
            .fetchSemanticsNode().boundsInWindow
        // Rightmost dock icon pushes window right, clamped to right safety margin
        assertTrue(
            "Right-anchored folder right (${rightEdgeBounds.right}) should sit near right safety margin (${screenWidthPx - safetyPx})",
            abs(rightEdgeBounds.right - (screenWidthPx - safetyPx)) <= 2f
        )
        assertTrue(
            "Bottom-anchored folder bottom (${rightEdgeBounds.bottom}) should clamp within bottom safety margin (${screenHeightPx - safetyPx})",
            rightEdgeBounds.bottom <= screenHeightPx - safetyPx + 1f
        )
    }

    @Test
    fun testCreatingDockFolderLaunchesAddToFolderMenu() {
        val candidateShortcut = LauncherShortcut.WebShortcut(
            id = "web_100",
            label = "Example Site",
            webId = 100L,
            url = "https://example.com",
            iconColorHex = "#336699"
        )
        composeTestRule.setContent {
            var dockSlots by remember {
                mutableStateOf<List<DockSlotContent>>(List(5) { DockSlotContent.Empty })
            }
            MaterialTheme {
                HomeScreen(
                    settings = LauncherSettings(
                        dockSlotCount = 5,
                        dockRowCount = 1,
                        enableAnimations = false
                    ),
                    burnInOffset = Offset.Zero,
                    dockSlots = dockSlots,
                    installedApps = emptyList(),
                    allShortcuts = listOf(candidateShortcut),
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
                    onOpenSearch = {},
                    onCreateFolderInDock = { slotIndex, folderName, initialShortcut ->
                        val items = if (initialShortcut != null) listOf(initialShortcut) else emptyList()
                        dockSlots = dockSlots.toMutableList().apply {
                            this[slotIndex] = DockSlotContent.Folder(
                                folderId = 99L,
                                name = folderName,
                                items = items
                            )
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dock_slot_0").performTouchInput { longClick() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dock_menu_create_folder").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Folder").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add to Folder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Example Site").assertIsDisplayed()
    }

    @Test
    fun testCreatingDockFolderOnPopulatedSlotIncludesExistingApp() {
        val existingApp = LauncherShortcut.App(
            id = "com.example.existing/.MainActivity",
            label = "Existing App",
            packageName = "com.example.existing",
            className = ".MainActivity"
        )
        var capturedSlotIndex: Int? = null
        var capturedInitialShortcut: LauncherShortcut? = null
        var createdFolder: DockSlotContent.Folder? = null

        composeTestRule.setContent {
            var dockSlots by remember {
                mutableStateOf<List<DockSlotContent>>(
                    listOf(DockSlotContent.SingleShortcut(existingApp)) + List(4) { DockSlotContent.Empty }
                )
            }
            MaterialTheme {
                HomeScreen(
                    settings = LauncherSettings(
                        dockSlotCount = 5,
                        dockRowCount = 1,
                        enableAnimations = false
                    ),
                    burnInOffset = Offset.Zero,
                    dockSlots = dockSlots,
                    installedApps = listOf(existingApp),
                    allShortcuts = listOf(existingApp),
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
                    onOpenSearch = {},
                    onCreateFolderInDock = { slotIndex, folderName, initialShortcut ->
                        capturedSlotIndex = slotIndex
                        capturedInitialShortcut = initialShortcut
                        val items = if (initialShortcut != null) listOf(initialShortcut) else emptyList()
                        val folder = DockSlotContent.Folder(
                            folderId = 101L,
                            name = folderName,
                            items = items
                        )
                        createdFolder = folder
                        dockSlots = dockSlots.toMutableList().apply {
                            this[slotIndex] = folder
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("app_icon_${existingApp.id}").performTouchInput { longClick() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dock_menu_create_folder").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Folder").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, capturedSlotIndex)
        assertEquals(existingApp, capturedInitialShortcut)
        assertEquals(listOf(existingApp), createdFolder?.items)
    }

    @Test
    fun testFolderLocationModesCalculateBottomAnchoredLeftCentreRightOffsets() {
        val leftOffset = calculateClampedFolderOffset(
            containerWidthPx = 1000,
            containerHeightPx = 1400,
            cardWidthPx = 300,
            cardHeightPx = 260,
            safetyMarginPx = 16,
            anchorCenterLocal = Offset(900f, 1300f),
            locationSetting = "LEFT"
        )
        assertEquals(16, leftOffset.x)
        assertEquals(1400 - 16 - 260, leftOffset.y)

        val centreOffset = calculateClampedFolderOffset(
            containerWidthPx = 1000,
            containerHeightPx = 1400,
            cardWidthPx = 300,
            cardHeightPx = 260,
            safetyMarginPx = 16,
            anchorCenterLocal = Offset(50f, 1300f),
            locationSetting = "CENTRE"
        )
        assertEquals((1000 - 300) / 2, centreOffset.x)
        assertEquals(1400 - 16 - 260, centreOffset.y)

        val rightOffset = calculateClampedFolderOffset(
            containerWidthPx = 1000,
            containerHeightPx = 1400,
            cardWidthPx = 300,
            cardHeightPx = 260,
            safetyMarginPx = 16,
            anchorCenterLocal = Offset(50f, 1300f),
            locationSetting = "RIGHT"
        )
        assertEquals(1000 - 16 - 300, rightOffset.x)
        assertEquals(1400 - 16 - 260, rightOffset.y)
    }

    @Test
    @Config(qualifiers = "w800dp-h400dp-land")
    fun testOpenFolderDialogBottomLeftAndBottomRightAlignWithinScreenPadding() {
        var screenWidthPx = 0f
        var screenHeightPx = 0f
        var safetyPx = 0f
        var selectedLocation by mutableStateOf("LEFT")

        composeTestRule.setContent {
            val density = LocalDensity.current
            screenWidthPx = with(density) { 800.dp.toPx() }
            screenHeightPx = with(density) { 400.dp.toPx() }
            safetyPx = with(density) { 16.dp.toPx() }
            MaterialTheme {
                FolderDialog(
                    folder = sampleFolder(2),
                    settings = LauncherSettings(
                        folderColumns = 3,
                        folderWindowLocation = selectedLocation,
                        enableAnimations = false
                    ),
                    anchorBoundsInScreen = Rect(Offset(400f, 360f), Size(48f, 48f)),
                    onDismiss = {},
                    onShortcutClick = {},
                    onRemoveItem = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val leftBounds = composeTestRule.onNodeWithTag("folder_dialog").fetchSemanticsNode().boundsInWindow
        assertTrue("Left-anchored folder left (${leftBounds.left}) must sit near left safety margin ($safetyPx)", abs(leftBounds.left - safetyPx) <= 2f)
        assertTrue("Left-anchored folder bottom (${leftBounds.bottom}) must sit near bottom safety margin (${screenHeightPx - safetyPx})", abs(leftBounds.bottom - (screenHeightPx - safetyPx)) <= 2f)

        selectedLocation = "RIGHT"
        composeTestRule.waitForIdle()

        val rightBounds = composeTestRule.onNodeWithTag("folder_dialog").fetchSemanticsNode().boundsInWindow
        assertTrue("Right-anchored folder right (${rightBounds.right}) must sit near right safety margin (${screenWidthPx - safetyPx})", abs(rightBounds.right - (screenWidthPx - safetyPx)) <= 2f)
        assertTrue("Right-anchored folder bottom (${rightBounds.bottom}) must sit near bottom safety margin (${screenHeightPx - safetyPx})", abs(rightBounds.bottom - (screenHeightPx - safetyPx)) <= 2f)
    }

    @Test
    fun testFixedRowHeightCapsWindowAndScrollsWhileSmallerFoldersShrink() {
        var heightMode by mutableStateOf("FIXED_ROWS")
        var maxRows by mutableStateOf(2)
        var folder by mutableStateOf(sampleFolder(9))

        composeTestRule.setContent {
            MaterialTheme {
                FolderDialog(
                    folder = folder,
                    settings = LauncherSettings(
                        folderColumns = 3,
                        folderWindowHeightMode = heightMode,
                        folderWindowMaxRows = maxRows,
                        enableAnimations = false
                    ),
                    onDismiss = {},
                    onShortcutClick = {},
                    onRemoveItem = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val twoRowDialogHeight = composeTestRule.onNodeWithTag("folder_dialog").fetchSemanticsNode().boundsInWindow.height
        // Last item (row 3) is initially offscreen; scrolling grid brings it into view
        composeTestRule.onNodeWithTag("folder_dialog_grid").performScrollToIndex(8)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_icon_web_9").assertIsDisplayed()

        // Switching to adaptable mode with 9 items (3 rows) makes the card taller than 2-row cap
        heightMode = "ADAPTABLE"
        composeTestRule.waitForIdle()
        val adaptableThreeRowHeight = composeTestRule.onNodeWithTag("folder_dialog").fetchSemanticsNode().boundsInWindow.height
        assertTrue(
            "Fixed 2-row height ($twoRowDialogHeight) must be smaller than adaptable 3-row height ($adaptableThreeRowHeight)",
            twoRowDialogHeight < adaptableThreeRowHeight - 20f
        )

        // With FIXED_ROWS=5 and only 2 items (1 row), the dialog must shrink to fit contents (<= 2-row height)
        heightMode = "FIXED_ROWS"
        maxRows = 5
        folder = sampleFolder(2)
        composeTestRule.waitForIdle()
        val shrunkOneRowHeight = composeTestRule.onNodeWithTag("folder_dialog").fetchSemanticsNode().boundsInWindow.height
        assertTrue(
            "1-row folder with maxRows=5 ($shrunkOneRowHeight) should shrink below 2-row height ($twoRowDialogHeight)",
            shrunkOneRowHeight < twoRowDialogHeight - 10f
        )
    }

    @Test
    fun testTitleBarElementTogglesAndEmptyFolderFallback() {
        var showName by mutableStateOf(false)
        var showAdd by mutableStateOf(false)
        var showReorder by mutableStateOf(false)
        var showClose by mutableStateOf(false)
        var folder by mutableStateOf(sampleFolder(4))

        composeTestRule.setContent {
            MaterialTheme {
                FolderDialog(
                    folder = folder,
                    settings = LauncherSettings(
                        folderColumns = 3,
                        showFolderTitleName = showName,
                        showFolderAddButton = showAdd,
                        showFolderReorderButton = showReorder,
                        showFolderCloseButton = showClose,
                        enableAnimations = false
                    ),
                    onDismiss = {},
                    onShortcutClick = {},
                    onRemoveItem = {},
                    onReorderItems = { _, _ -> },
                    onAddMoreApps = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // When all 4 title bar items are hidden on a populated folder, the title bar is completely removed
        composeTestRule.onNodeWithTag("folder_dialog_title_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("app_icon_web_1").assertIsDisplayed()

        // When only Close button is enabled, title bar shows only Close
        showClose = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("folder_dialog_title_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_dialog_title").assertDoesNotExist()
        composeTestRule.onNodeWithTag("folder_add_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("folder_rearrange_button").assertDoesNotExist()

        // When folder is empty and all 4 toggles are hidden, title and all 3 buttons stay visible
        showClose = false
        folder = sampleFolder(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("folder_dialog_title_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_dialog_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_add_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_rearrange_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_close_button").assertIsDisplayed()
    }

    @Test
    fun testFolderLayoutSettingsSpokeMovesColumnsAndControlsNewOptions() {
        var appliedSettings by mutableStateOf(LauncherSettings())
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    settings = appliedSettings,
                    initialSubScreen = SettingsSubScreen.HUB,
                    onUpdateSettings = { transform ->
                        appliedSettings = transform(appliedSettings)
                    },
                    onBackClick = {},
                    onOpenCategoryManager = {},
                    onOpenWebsiteShortcutManager = {},
                    onOpenHiddenAppsManager = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Dock Layout must no longer contain Folder Columns
        composeTestRule.onNodeWithText("Dock Layout").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("folder_columns_slider").assertDoesNotExist()

        // Navigate back to Hub and open Folder Layout spoke
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_hub_folder_layout").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Folder Columns slider lives here and works
        composeTestRule.onNodeWithTag("folder_columns_slider").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Increase Folder Columns").performClick()

        // Choose Right location and Specific Icon Rows (showing the 1-7 rows slider)
        composeTestRule.onNodeWithTag("folder_location_right").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("folder_height_mode_fixed_rows").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("folder_max_rows_slider").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Increase Maximum Visible Icon Rows")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        // Hide Folder Name and Close Button
        composeTestRule.onNodeWithTag("folder_show_name_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("folder_show_close_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Apply settings changes
        composeTestRule.onNodeWithTag("settings_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(4, appliedSettings.folderColumns)
        assertEquals("RIGHT", appliedSettings.folderWindowLocation)
        assertEquals("FIXED_ROWS", appliedSettings.folderWindowHeightMode)
        assertEquals(4, appliedSettings.folderWindowMaxRows)
        assertFalse(appliedSettings.showFolderTitleName)
        assertTrue(appliedSettings.showFolderAddButton)
        assertTrue(appliedSettings.showFolderReorderButton)
        assertFalse(appliedSettings.showFolderCloseButton)
    }
}
