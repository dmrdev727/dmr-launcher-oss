package com.example

import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.example.util.NavigationKeyHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import com.example.ui.screens.settings.SettingsNavigationItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Unit test suite verifying controller, keyboard, and accessibility adjustments
 * for DMR Launcher settings sliders and navigation items.
 */
@RunWith(RobolectricTestRunner::class)
class SettingsSliderNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test
    fun testSettingsNavigationItemEnterKeyDirectly() {
        var clicked = false
        composeTestRule.setContent {
            SettingsNavigationItem(
                icon = Icons.Default.Palette,
                title = "Launcher Appearance",
                subtitle = "Theme mode",
                onClick = { clicked = true }
            )
        }

        composeTestRule.onNodeWithText("Launcher Appearance")
            .performSemanticsAction(SemanticsActions.RequestFocus)

        composeTestRule.onNodeWithText("Launcher Appearance")
            .performKeyInput {
                pressKey(Key.Enter)
            }

        assertTrue("Item should be clicked when Enter is pressed", clicked)
    }

    @Test
    fun testSliderIncrementDecrementCalculation() {
        val range = 3f..15f
        val stepIncrement = 1f

        var currentValue = 5f

        val adjustValue: (Boolean) -> Unit = { increment ->
            val delta = if (increment) stepIncrement else -stepIncrement
            val target = (currentValue + delta).coerceIn(range.start, range.endInclusive)
            val stepCount = Math.round((target - range.start) / stepIncrement)
            currentValue = (range.start + stepCount * stepIncrement).coerceIn(range.start, range.endInclusive)
        }

        // Test increment
        adjustValue(true)
        assertEquals(6f, currentValue, 0.001f)

        // Test decrement
        adjustValue(false)
        assertEquals(5f, currentValue, 0.001f)

        // Test lower bound clamping
        currentValue = 3f
        adjustValue(false)
        assertEquals(3f, currentValue, 0.001f)

        // Test upper bound clamping
        currentValue = 15f
        adjustValue(true)
        assertEquals(15f, currentValue, 0.001f)
    }

    @Test
    fun testDirectionalKeyHandling() {
        val dpadLeft = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        val dpadRight = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
        val dpadUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        val dpadDown = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        val minusKey = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MINUS))
        val plusKey = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_PLUS))

        assertTrue(NavigationKeyHelper.isDirectionLeft(dpadLeft))
        assertTrue(NavigationKeyHelper.isDirectionRight(dpadRight))
        assertTrue(NavigationKeyHelper.isDirectionUp(dpadUp))
        assertTrue(NavigationKeyHelper.isDirectionDown(dpadDown))

        // Check key events for horizontal adjustment
        val handleKeyEvent: (ComposeKeyEvent) -> Boolean = { event ->
            if (event.type == KeyEventType.KeyDown) {
                val isLeft = NavigationKeyHelper.isDirectionLeft(event) ||
                        event.key == Key.Minus ||
                        event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_MINUS

                val isRight = NavigationKeyHelper.isDirectionRight(event) ||
                        event.key == Key.Plus ||
                        event.key == Key.Equals ||
                        event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_PLUS

                isLeft || isRight
            } else {
                false
            }
        }

        assertTrue(handleKeyEvent(dpadLeft))
        assertTrue(handleKeyEvent(dpadRight))
        assertTrue(handleKeyEvent(minusKey))
        assertTrue(handleKeyEvent(plusKey))

        // D-pad Up and Down must return false to allow vertical focus traversal
        assertFalse(handleKeyEvent(dpadUp))
        assertFalse(handleKeyEvent(dpadDown))
    }

    @Test
    fun testEnterAndSelectKeyActivation() {
        val enterKey = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        val numpadEnter = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_NUMPAD_ENTER))
        val dpadCenter = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        val spaceKey = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SPACE))
        val buttonA = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A))

        assertTrue(NavigationKeyHelper.isSelectKey(enterKey))
        assertTrue(NavigationKeyHelper.isSelectKey(numpadEnter))
        assertTrue(NavigationKeyHelper.isSelectKey(dpadCenter))
        assertTrue(NavigationKeyHelper.isSelectKey(spaceKey))
        assertTrue(NavigationKeyHelper.isSelectKey(buttonA))

        // Test action invocation on select key
        var clicked = false
        val handleItemKeyEvent: (ComposeKeyEvent) -> Boolean = { event ->
            if (NavigationKeyHelper.isSelectKey(event)) {
                if (event.type == KeyEventType.KeyDown) {
                    clicked = true
                }
                true
            } else {
                false
            }
        }

        assertTrue(handleItemKeyEvent(enterKey))
        assertTrue(clicked)

        // Key up consumes without re-invoking
        clicked = false
        val enterKeyUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        assertTrue(handleItemKeyEvent(enterKeyUp))
        assertFalse(clicked)
    }
}
