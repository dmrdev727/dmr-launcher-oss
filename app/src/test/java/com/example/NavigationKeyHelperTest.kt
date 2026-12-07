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
class NavigationKeyHelperTest {

    @Test
    fun testDirectionalKeys() {
        val upEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
        assertTrue(NavigationKeyHelper.isDirectionUp(upEvent))
        assertFalse(NavigationKeyHelper.isDirectionDown(upEvent))

        val downEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
        assertTrue(NavigationKeyHelper.isDirectionDown(downEvent))

        val leftEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        assertTrue(NavigationKeyHelper.isDirectionLeft(leftEvent))

        val rightEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
        assertTrue(NavigationKeyHelper.isDirectionRight(rightEvent))
    }

    @Test
    fun testSelectKeys() {
        val enterEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        assertTrue(NavigationKeyHelper.isSelectAction(enterEvent))

        val dpadCenterEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        assertTrue(NavigationKeyHelper.isSelectAction(dpadCenterEvent))

        val buttonAEvent = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A))
        assertTrue(NavigationKeyHelper.isSelectAction(buttonAEvent))
    }

    @Test
    fun testKeyUpDoesNotTriggerAction() {
        val upActionUp = ComposeKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP))
        assertFalse(NavigationKeyHelper.isDirectionUp(upActionUp))
    }
}
