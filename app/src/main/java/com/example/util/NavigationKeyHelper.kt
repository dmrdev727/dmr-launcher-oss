package com.example.util

import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/**
 * Helper utility for controller, keyboard, and accessibility navigation keys.
 */
object NavigationKeyHelper {

    fun isDirectionUp(event: ComposeKeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val nativeCode = event.nativeKeyEvent.keyCode
        return event.key == Key.DirectionUp ||
                nativeCode == KeyEvent.KEYCODE_DPAD_UP ||
                nativeCode == KeyEvent.KEYCODE_SYSTEM_NAVIGATION_UP
    }

    fun isDirectionDown(event: ComposeKeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val nativeCode = event.nativeKeyEvent.keyCode
        return event.key == Key.DirectionDown ||
                nativeCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                nativeCode == KeyEvent.KEYCODE_SYSTEM_NAVIGATION_DOWN
    }

    fun isDirectionLeft(event: ComposeKeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val nativeCode = event.nativeKeyEvent.keyCode
        return event.key == Key.DirectionLeft ||
                nativeCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                nativeCode == KeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT
    }

    fun isDirectionRight(event: ComposeKeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val nativeCode = event.nativeKeyEvent.keyCode
        return event.key == Key.DirectionRight ||
                nativeCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                nativeCode == KeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT
    }

    fun isSelectKey(event: ComposeKeyEvent): Boolean {
        val nativeCode = try { event.nativeKeyEvent.keyCode } catch (_: Throwable) { 0 }
        return event.key == Key.Enter ||
                event.key == Key.NumPadEnter ||
                event.key == Key.DirectionCenter ||
                event.key == Key.Spacebar ||
                nativeCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                nativeCode == KeyEvent.KEYCODE_ENTER ||
                nativeCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                nativeCode == KeyEvent.KEYCODE_SPACE ||
                nativeCode == KeyEvent.KEYCODE_BUTTON_A
    }

    fun isSelectAction(event: ComposeKeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        return isSelectKey(event)
    }

    fun isBackAction(event: ComposeKeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val nativeCode = event.nativeKeyEvent.keyCode
        return event.key == Key.Back ||
                event.key == Key.Escape ||
                nativeCode == KeyEvent.KEYCODE_BACK ||
                nativeCode == KeyEvent.KEYCODE_ESCAPE ||
                nativeCode == KeyEvent.KEYCODE_BUTTON_B
    }

    fun isContextOrMenuAction(event: ComposeKeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val nativeCode = event.nativeKeyEvent.keyCode
        return event.key == Key.Menu ||
                nativeCode == KeyEvent.KEYCODE_MENU ||
                nativeCode == KeyEvent.KEYCODE_BUTTON_X ||
                nativeCode == KeyEvent.KEYCODE_BUTTON_Y
    }
}
