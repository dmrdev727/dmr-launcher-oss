package com.example.ui.screens.search

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Custom pointer input modifier attached to the Search Screen results container.
 *
 * Listens for horizontal swipe gestures (swipe left or swipe right).
 * When "Swipe to Search" is enabled in Launcher Settings (`enableSwipeToSearch == true`),
 * performing a horizontal swipe gesture over the search results dismisses Search and returns
 * the user directly to the Home Screen.
 *
 * Vertical gestures are ignored, preserving smooth, uninterrupted vertical scrolling of the search results LazyColumn.
 *
 * All code functionality is verbosely described in comments.
 * All user-visible strings are in British English.
 */
fun Modifier.searchHorizontalSwipeToHome(
    enableSwipeToSearch: Boolean,
    onReturnToHome: () -> Unit
): Modifier = if (!enableSwipeToSearch) {
    this
} else {
    this.pointerInput(enableSwipeToSearch) {
        var totalDragX = 0f
        var hasTriggered = false
        val dragThresholdPx = 56.dp.toPx()
        val flickThresholdPx = 36.dp.toPx()

        detectHorizontalDragGestures(
            onDragStart = {
                totalDragX = 0f
                hasTriggered = false
            },
            onDragEnd = {
                if (!hasTriggered && abs(totalDragX) >= flickThresholdPx) {
                    hasTriggered = true
                    onReturnToHome()
                }
                totalDragX = 0f
            },
            onDragCancel = {
                totalDragX = 0f
                hasTriggered = false
            },
            onHorizontalDrag = { change, dragAmount ->
                totalDragX += dragAmount
                if (!hasTriggered && abs(totalDragX) >= dragThresholdPx) {
                    hasTriggered = true
                    change.consume()
                    onReturnToHome()
                }
            }
        )
    }
}
