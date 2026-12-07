package com.example.ui.screens.drawer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Horizontal dots page indicator for horizontal App Drawer pages.
 * Uses pointerInput for touch taps to completely prevent controller / D-pad focus interception.
 */
@Composable
fun AppDrawerPageIndicatorHorizontal(
    pageCount: Int,
    currentPage: Int,
    onPageSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        for (i in 0 until pageCount) {
            val isSelected = i == currentPage
            val color by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                animationSpec = tween(durationMillis = 300),
                label = "horizontal_dot_color"
            )
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.3f else 1.0f,
                animationSpec = tween(durationMillis = 300),
                label = "horizontal_dot_scale"
            )

            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale)
                    .clip(CircleShape)
                    .background(color)
                    .pointerInput(i) {
                        detectTapGestures(
                            onTap = { onPageSelected(i) }
                        )
                    }
            )
        }
    }
}

/**
 * Vertical dots page indicator for vertical App Drawer pages.
 * Uses pointerInput for touch taps to completely prevent controller / D-pad focus interception.
 */
@Composable
fun AppDrawerPageIndicatorVertical(
    pageCount: Int,
    currentPage: Int,
    onPageSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        for (i in 0 until pageCount) {
            val isSelected = i == currentPage
            val color by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                animationSpec = tween(durationMillis = 300),
                label = "vertical_dot_color"
            )
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.3f else 1.0f,
                animationSpec = tween(durationMillis = 300),
                label = "vertical_dot_scale"
            )

            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale)
                    .clip(CircleShape)
                    .background(color)
                    .pointerInput(i) {
                        detectTapGestures(
                            onTap = { onPageSelected(i) }
                        )
                    }
            )
        }
    }
}
