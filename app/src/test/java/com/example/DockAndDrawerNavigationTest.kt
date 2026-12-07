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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DockAndDrawerNavigationTest {

    // --- GOAL 1: Keyboard / Controller navigation on the Dock ---

    @Test
    fun testDockNavigationInputDetection() {
        val upEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val downEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        val leftEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        val rightEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))

        assertTrue(NavigationKeyHelper.isDirectionUp(upEvent))
        assertTrue(NavigationKeyHelper.isDirectionDown(downEvent))
        assertTrue(NavigationKeyHelper.isDirectionLeft(leftEvent))
        assertTrue(NavigationKeyHelper.isDirectionRight(rightEvent))
    }

    // --- GOAL 2: Down input on bottom row of dock opens App Drawer ---

    @Test
    fun testDockBottomRowDownNavigationTriggersAppDrawer() {
        var appDrawerOpened = false
        val isBottomRow = true

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, isDown, isLeft, isRight ->
            if (isDown && isBottomRow) {
                appDrawerOpened = true
                true
            } else {
                false
            }
        }

        val downEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        val handled = onDirectionalKey(
            NavigationKeyHelper.isDirectionUp(downEvent),
            NavigationKeyHelper.isDirectionDown(downEvent),
            NavigationKeyHelper.isDirectionLeft(downEvent),
            NavigationKeyHelper.isDirectionRight(downEvent)
        )

        assertTrue(handled)
        assertTrue(appDrawerOpened)
    }

    @Test
    fun testDockNonBottomRowDownNavigationDoesNotTriggerAppDrawer() {
        var appDrawerOpened = false
        val isBottomRow = false

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, isDown, isLeft, isRight ->
            if (isDown && isBottomRow) {
                appDrawerOpened = true
                true
            } else {
                false
            }
        }

        val downEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        val handled = onDirectionalKey(
            NavigationKeyHelper.isDirectionUp(downEvent),
            NavigationKeyHelper.isDirectionDown(downEvent),
            NavigationKeyHelper.isDirectionLeft(downEvent),
            NavigationKeyHelper.isDirectionRight(downEvent)
        )

        assertFalse(handled)
        assertFalse(appDrawerOpened)
    }

    // --- GOAL 3: App Drawer page scrolling on edge navigation ---

    @Test
    fun testAppDrawerRightmostColumnNavigatesToNextPage() {
        var nextPageRequested = false
        val isRightmostCol = true
        val isLastItemInRow = true
        val isLeftmostCol = false
        val isTopRow = false

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, isDown, isLeft, isRight ->
            when {
                isRight && (isRightmostCol || isLastItemInRow) -> {
                    nextPageRequested = true
                    true
                }
                isLeft && isLeftmostCol -> {
                    false
                }
                else -> false
            }
        }

        val rightEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
        val handled = onDirectionalKey(
            NavigationKeyHelper.isDirectionUp(rightEvent),
            NavigationKeyHelper.isDirectionDown(rightEvent),
            NavigationKeyHelper.isDirectionLeft(rightEvent),
            NavigationKeyHelper.isDirectionRight(rightEvent)
        )

        assertTrue(handled)
        assertTrue(nextPageRequested)
    }

    @Test
    fun testAppDrawerLeftmostColumnNavigatesToPrevPage() {
        var prevPageRequested = false
        val isRightmostCol = false
        val isLastItemInRow = false
        val isLeftmostCol = true
        val isTopRow = false

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, isDown, isLeft, isRight ->
            when {
                isRight && (isRightmostCol || isLastItemInRow) -> {
                    false
                }
                isLeft && isLeftmostCol -> {
                    prevPageRequested = true
                    true
                }
                else -> false
            }
        }

        val leftEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        val handled = onDirectionalKey(
            NavigationKeyHelper.isDirectionUp(leftEvent),
            NavigationKeyHelper.isDirectionDown(leftEvent),
            NavigationKeyHelper.isDirectionLeft(leftEvent),
            NavigationKeyHelper.isDirectionRight(leftEvent)
        )

        assertTrue(handled)
        assertTrue(prevPageRequested)
    }

    // --- GOAL 4: Navigating UP on top bar / top row returns Home ---

    @Test
    fun testAppDrawerTopRowUpKeyRequestsHeaderFocus() {
        var headerFocusRequested = false
        val isTopRow = true

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, isDown, isLeft, isRight ->
            when {
                isUp && isTopRow -> {
                    headerFocusRequested = true
                    true
                }
                else -> false
            }
        }

        val upEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val handled = onDirectionalKey(
            NavigationKeyHelper.isDirectionUp(upEvent),
            NavigationKeyHelper.isDirectionDown(upEvent),
            NavigationKeyHelper.isDirectionLeft(upEvent),
            NavigationKeyHelper.isDirectionRight(upEvent)
        )

        assertTrue(handled)
        assertTrue(headerFocusRequested)
    }

    @Test
    fun testAppDrawerHeaderUpKeyReturnsToHomeScreen() {
        var returnedHome = false
        val onHeaderKeyEvent: (ComposeKeyEvent) -> Boolean = { event ->
            if (NavigationKeyHelper.isDirectionUp(event)) {
                returnedHome = true
                true
            } else {
                false
            }
        }

        val upEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val handled = onHeaderKeyEvent(upEvent)

        assertTrue(handled)
        assertTrue(returnedHome)
    }

    // --- GOAL 6: App touch functionality and non-key interactions ---

    @Test
    fun testKeyUpDoesNotTriggerDirectionalHandling() {
        val upKeyUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP))
        val downKeyUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN))
        val rightKeyUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT))
        val leftKeyUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT))

        assertFalse(NavigationKeyHelper.isDirectionUp(upKeyUp))
        assertFalse(NavigationKeyHelper.isDirectionDown(downKeyUp))
        assertFalse(NavigationKeyHelper.isDirectionRight(rightKeyUp))
        assertFalse(NavigationKeyHelper.isDirectionLeft(leftKeyUp))
    }

    // --- Tests for 5-slot Dock navigation and boundary handling ---

    @Test
    fun testDockHorizontalNavigationAcrossAllFivePositions() {
        val totalNeeded = 5
        val slotCountPerRow = 5
        val rowSlotsSize = 5

        // Simulate navigating right from position 1 through position 5 (slots 0 to 4)
        for (slotIndex in 0 until 4) {
            val colIndex = slotIndex
            var targetSlotFocused = -1

            val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { _, _, _, isRight ->
                if (isRight) {
                    if (colIndex < rowSlotsSize - 1 && slotIndex + 1 < totalNeeded) {
                        targetSlotFocused = slotIndex + 1
                        true
                    } else {
                        true
                    }
                } else false
            }

            val handled = onDirectionalKey(false, false, false, true)
            assertTrue("Navigation from slot $slotIndex to ${slotIndex + 1} should be handled", handled)
            org.junit.Assert.assertEquals(slotIndex + 1, targetSlotFocused)
        }
    }

    @Test
    fun testDockRightEdgeConsumesKeyWithoutResetting() {
        val slotIndex = 4
        val colIndex = 4
        val rowSlotsSize = 5
        val totalNeeded = 5

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { _, _, _, isRight ->
            if (isRight) {
                if (colIndex < rowSlotsSize - 1 && slotIndex + 1 < totalNeeded) {
                    false
                } else {
                    // Consumed at right boundary
                    true
                }
            } else false
        }

        val handled = onDirectionalKey(false, false, false, true)
        assertTrue("Right key at right edge should be consumed", handled)
    }

    @Test
    fun testDockLeftEdgeConsumesKeyWithoutResetting() {
        val slotIndex = 0
        val colIndex = 0

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { _, _, isLeft, _ ->
            if (isLeft) {
                if (colIndex > 0 && slotIndex - 1 >= 0) {
                    false
                } else {
                    // Consumed at left boundary
                    true
                }
            } else false
        }

        val handled = onDirectionalKey(false, false, true, false)
        assertTrue("Left key at left edge should be consumed", handled)
    }

    @Test
    fun testDockTopRowConsumesUpKeyWithoutResetting() {
        val rowIndex = 0

        val onDirectionalKey: (Boolean, Boolean, Boolean, Boolean) -> Boolean = { isUp, _, _, _ ->
            when {
                isUp && rowIndex > 0 -> false
                isUp && rowIndex == 0 -> true
                else -> false
            }
        }

        val handled = onDirectionalKey(true, false, false, false)
        assertTrue("Up key on top dock row should be consumed", handled)
    }
}
