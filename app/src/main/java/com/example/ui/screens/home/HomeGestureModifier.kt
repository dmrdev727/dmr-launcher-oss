package com.example.ui.screens.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/**
 * Custom pointer input modifier handling Home Screen swipe gestures:
 * - Swipe Up: App Drawer
 * - Swipe Down: Notification Shade / Quick Settings
 * - Swipe Left/Right: Search (if enabled)
 *
 * When [disableSwipesInWidgetBounds] is enabled (explicitly by the user or automatically
 * enforced by Carousel widget layout), gestures originating inside [widgetBounds] bypass
 * launcher swipe detection completely so widgets and the carousel receive them cleanly.
 */
fun Modifier.homeScreenGestureDetector(
    enableSwipeToSearch: Boolean,
    isWidgetLongPressActive: Boolean,
    isContextMenuActive: Boolean,
    disableSwipesInWidgetBounds: Boolean = false,
    widgetBounds: Rect? = null,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onOpenSearch: () -> Unit
): Modifier = this.pointerInput(
    enableSwipeToSearch,
    isWidgetLongPressActive,
    isContextMenuActive,
    disableSwipesInWidgetBounds,
    widgetBounds
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (isWidgetLongPressActive || isContextMenuActive) {
            return@awaitEachGesture
        }
        if (disableSwipesInWidgetBounds && widgetBounds != null && widgetBounds.contains(down.position)) {
            return@awaitEachGesture
        }

        var totalDragX = 0f
        var totalDragY = 0f
        var isInvalidated = false

        val afterSlop = awaitTouchSlopOrCancellation(down.id) { change, over ->
            if (isWidgetLongPressActive || isContextMenuActive) {
                isInvalidated = true
            } else {
                change.consume()
                totalDragX += over.x
                totalDragY += over.y
            }
        }
        if (afterSlop == null || isInvalidated) {
            return@awaitEachGesture
        }

        val completed = drag(afterSlop.id) { change ->
            if (isWidgetLongPressActive || isContextMenuActive) {
                isInvalidated = true
            } else {
                val delta = change.positionChange()
                totalDragX += delta.x
                totalDragY += delta.y
                change.consume()
            }
        }

        if (completed && !isInvalidated && !isWidgetLongPressActive && !isContextMenuActive) {
            val absX = abs(totalDragX)
            val absY = abs(totalDragY)
            if (absY > absX) {
                if (totalDragY < -80f) {
                    onSwipeUp()
                } else if (totalDragY > 80f) {
                    onSwipeDown()
                }
            } else if (enableSwipeToSearch && absX > 80f) {
                onOpenSearch()
            }
        }
    }
}

/**
 * Handles long-press on empty Home Screen wallpaper space to open Home Screen Options without
 * interfering with touches inside [widgetBounds] (whose long-press and swipe cancellation are
 * owned exclusively by [InterceptingWidgetLayout]) or inside [dockBounds] (whose long-press is
 * owned exclusively by [DockBar] slots and folders).
 *
 * Cancels immediately if the finger moves beyond touch slop (preventing slow swipes from
 * firing long press even when swipe interception is disabled in widget bounds or background).
 */
fun Modifier.homeEmptySpaceLongPress(
    widgetBounds: Rect?,
    dockBounds: Rect? = null,
    isContextMenuActive: Boolean,
    onLongPress: () -> Unit
): Modifier = composed {
    val currentWidgetBounds = rememberUpdatedState(widgetBounds)
    val currentDockBounds = rememberUpdatedState(dockBounds)
    val currentIsContextMenuActive = rememberUpdatedState(isContextMenuActive)
    val currentOnLongPress = rememberUpdatedState(onLongPress)

    this
        .semantics {
            onLongClick {
                if (!currentIsContextMenuActive.value) {
                    currentOnLongPress.value()
                }
                true
            }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (currentIsContextMenuActive.value) {
                    return@awaitEachGesture
                }
                // Touches inside widget bounds are handled exclusively by InterceptingWidgetLayout
                if (currentWidgetBounds.value?.contains(down.position) == true) {
                    return@awaitEachGesture
                }
                // Touches inside dock bounds are handled exclusively by DockBar slots and folders
                if (currentDockBounds.value?.let { !it.isEmpty && it.contains(down.position) } == true) {
                    return@awaitEachGesture
                }

                val cancelSlop = viewConfiguration.touchSlop
                var cancelled = false
                val completedBeforeTimeout = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null ||
                            !change.pressed ||
                            change.isConsumed ||
                            event.changes.count { it.pressed } > 1 ||
                            currentIsContextMenuActive.value
                        ) {
                            cancelled = true
                            break
                        }
                        if ((change.position - down.position).getDistance() > cancelSlop) {
                            cancelled = true
                            break
                        }
                    }
                }

                // withTimeoutOrNull returns null only when the full long-press timeout elapsed
                // without finger movement, release, or consumption.
                if (completedBeforeTimeout == null && !cancelled && !currentIsContextMenuActive.value) {
                    currentOnLongPress.value()
                }
            }
        }
}
