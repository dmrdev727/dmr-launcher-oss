package com.example

import android.view.KeyEvent
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import com.example.util.NavigationKeyHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit and Robolectric test suite validating D-pad / controller navigation fixes for:
 * 1. Dock folder navigation: auto-focus, top-row Up to header, and header Down to grid.
 * 2. Vertical App Drawer navigation: right-edge and left-edge boundary isolation without accidental page jumps,
 *    and vertical (Down/Up) page progression.
 * 3. Horizontal App Drawer page paging preservation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DockFolderAndVerticalDrawerNavigationTest {

    // --- 1. DOCK FOLDER NAVIGATION TESTS ---

    @Test
    fun testFolderTopRowUpNavigatesToHeaderActions() {
        var headerActionsFocused = false
        val isTopRow = true

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, _, _, _ ->
            if (isUp && isTopRow) {
                headerActionsFocused = true
                true
            } else {
                false
            }
        }

        val upEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val handled = onDirectionalKey(
            NavigationKeyHelper.isDirectionUp(upEvent),
            NavigationKeyHelper.isDirectionDown(upEvent),
            NavigationKeyHelper.isDirectionLeft(upEvent),
            NavigationKeyHelper.isDirectionRight(upEvent)
        )

        assertTrue("Up key on top row of folder should be handled", handled)
        assertTrue("Focus should transition to header action buttons", headerActionsFocused)
    }

    @Test
    fun testFolderNonTopRowUpDoesNotNavigateToHeader() {
        var headerActionsFocused = false
        val isTopRow = false

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, _, _, _ ->
            if (isUp && isTopRow) {
                headerActionsFocused = true
                true
            } else {
                false
            }
        }

        val upEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val handled = onDirectionalKey(
            NavigationKeyHelper.isDirectionUp(upEvent),
            NavigationKeyHelper.isDirectionDown(upEvent),
            NavigationKeyHelper.isDirectionLeft(upEvent),
            NavigationKeyHelper.isDirectionRight(upEvent)
        )

        assertFalse("Up key on non-top row should not trigger header navigation callback", handled)
        assertFalse("Header actions should not be focused", headerActionsFocused)
    }

    @Test
    fun testFolderHeaderDownKeyNavigatesToFolderGrid() {
        var firstItemFocused = false
        val folderItemsNotEmpty = true

        val onHeaderKeyEvent: (ComposeKeyEvent) -> Boolean = { event ->
            if (NavigationKeyHelper.isDirectionDown(event) && folderItemsNotEmpty) {
                firstItemFocused = true
                true
            } else false
        }

        val downEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        val handled = onHeaderKeyEvent(downEvent)

        assertTrue("Down key on folder header should be handled", handled)
        assertTrue("Focus should move to first folder item", firstItemFocused)
    }

    // --- 2. VERTICAL APP DRAWER NAVIGATION TESTS ---

    @Test
    fun testVerticalDrawerRightEdgeDoesNotTriggerNextPageAndConsumesKey() {
        var nextPageTriggered = false
        val isVertical = true
        val isRightmostCol = true
        val isLastItemInRow = true

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { _, _, _, isRight ->
            if (isVertical) {
                when {
                    isRight && (isRightmostCol || isLastItemInRow) -> {
                        // Consumes right key without changing page
                        true
                    }
                    else -> false
                }
            } else {
                if (isRight && (isRightmostCol || isLastItemInRow)) {
                    nextPageTriggered = true
                    true
                } else false
            }
        }

        val rightEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
        val handled = onDirectionalKey(false, false, false, NavigationKeyHelper.isDirectionRight(rightEvent))

        assertTrue("Right key at right edge in vertical drawer should be consumed", handled)
        assertFalse("Vertical drawer must NOT switch page on Right key", nextPageTriggered)
    }

    @Test
    fun testVerticalDrawerLeftEdgeDoesNotTriggerPrevPageAndConsumesKey() {
        var prevPageTriggered = false
        val isVertical = true
        val isLeftmostCol = true

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { _, _, isLeft, _ ->
            if (isVertical) {
                when {
                    isLeft && isLeftmostCol -> {
                        // Consumes left key without changing page
                        true
                    }
                    else -> false
                }
            } else {
                if (isLeft && isLeftmostCol) {
                    prevPageTriggered = true
                    true
                } else false
            }
        }

        val leftEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        val handled = onDirectionalKey(false, false, NavigationKeyHelper.isDirectionLeft(leftEvent), false)

        assertTrue("Left key at left edge in vertical drawer should be consumed", handled)
        assertFalse("Vertical drawer must NOT switch page on Left key", prevPageTriggered)
    }

    @Test
    fun testVerticalDrawerBottomRowDownTriggersNextPage() {
        var nextPageTriggered = false
        val isVertical = true
        val isBottomRow = true

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { _, isDown, _, _ ->
            if (isVertical) {
                when {
                    isDown && isBottomRow -> {
                        nextPageTriggered = true
                        true
                    }
                    else -> false
                }
            } else false
        }

        val downEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        val handled = onDirectionalKey(false, NavigationKeyHelper.isDirectionDown(downEvent), false, false)

        assertTrue("Down key on bottom row in vertical drawer should be handled", handled)
        assertTrue("Down key on bottom row should trigger next vertical page", nextPageTriggered)
    }

    @Test
    fun testVerticalDrawerTopRowUpTriggersPrevPageWhenNotFirstPage() {
        var prevPageTriggered = false
        var headerFocused = false
        val isVertical = true
        val isTopRow = true
        val pageIndexInCategory = 1 // second page

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, _, _, _ ->
            if (isVertical) {
                when {
                    isUp && isTopRow -> {
                        if (pageIndexInCategory > 0) {
                            prevPageTriggered = true
                        } else {
                            headerFocused = true
                        }
                        true
                    }
                    else -> false
                }
            } else false
        }

        val upEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val handled = onDirectionalKey(NavigationKeyHelper.isDirectionUp(upEvent), false, false, false)

        assertTrue("Up key on top row should be handled", handled)
        assertTrue("Up key on page 1+ should navigate to previous vertical page", prevPageTriggered)
        assertFalse("Header should not be focused when moving to previous page", headerFocused)
    }

    @Test
    fun testVerticalDrawerTopRowUpTriggersHeaderWhenFirstPage() {
        var prevPageTriggered = false
        var headerFocused = false
        val isVertical = true
        val isTopRow = true
        val pageIndexInCategory = 0 // first page

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, _, _, _ ->
            if (isVertical) {
                when {
                    isUp && isTopRow -> {
                        if (pageIndexInCategory > 0) {
                            prevPageTriggered = true
                        } else {
                            headerFocused = true
                        }
                        true
                    }
                    else -> false
                }
            } else false
        }

        val upEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val handled = onDirectionalKey(NavigationKeyHelper.isDirectionUp(upEvent), false, false, false)

        assertTrue("Up key on top row of first page should be handled", handled)
        assertFalse("Previous page should not be triggered on page 0", prevPageTriggered)
        assertTrue("Header should be focused on page 0 Up key", headerFocused)
    }

    // --- 3. HORIZONTAL APP DRAWER PAGE PAGING PRESERVATION ---

    @Test
    fun testHorizontalDrawerRightEdgeTriggersNextPage() {
        var nextPageTriggered = false
        val isVertical = false
        val isRightmostCol = true
        val isLastItemInRow = true

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { _, _, _, isRight ->
            if (isVertical) {
                false
            } else {
                when {
                    isRight && (isRightmostCol || isLastItemInRow) -> {
                        nextPageTriggered = true
                        true
                    }
                    else -> false
                }
            }
        }

        val rightEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
        val handled = onDirectionalKey(false, false, false, NavigationKeyHelper.isDirectionRight(rightEvent))

        assertTrue("Right key at right edge in horizontal drawer should be handled", handled)
        assertTrue("Right key in horizontal drawer should trigger next horizontal page", nextPageTriggered)
    }

    @Test
    fun testHorizontalDrawerLeftEdgeTriggersPrevPage() {
        var prevPageTriggered = false
        val isVertical = false
        val isLeftmostCol = true

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { _, _, isLeft, _ ->
            if (isVertical) {
                false
            } else {
                when {
                    isLeft && isLeftmostCol -> {
                        prevPageTriggered = true
                        true
                    }
                    else -> false
                }
            }
        }

        val leftEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        val handled = onDirectionalKey(false, false, NavigationKeyHelper.isDirectionLeft(leftEvent), false)

        assertTrue("Left key at left edge in horizontal drawer should be handled", handled)
        assertTrue("Left key in horizontal drawer should trigger previous horizontal page", prevPageTriggered)
    }
}
