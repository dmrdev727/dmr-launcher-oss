package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.util.NavigationKeyHelper

/**
 * Renders a crisp, high-contrast focus indicator border and subtle lift scale
 * when the element is focused via controller, keyboard, or accessibility inputs.
 * Zero visual impact or interference with touch inputs.
 */
fun Modifier.accessibleFocusBorder(
    shape: Shape,
    isFocused: Boolean,
    strokeWidth: Dp = 2.5.dp,
    focusColor: Color? = null,
    highlightBackground: Boolean = false
): Modifier = composed {
    if (!isFocused) return@composed this

    val color = focusColor ?: MaterialTheme.colorScheme.primary
    val animatedScale by animateFloatAsState(
        targetValue = 1.04f,
        animationSpec = spring(stiffness = 800f),
        label = "focus_scale"
    )

    this
        .scale(animatedScale)
        .then(
            if (highlightBackground) {
                Modifier
                    .clip(shape)
                    .background(color.copy(alpha = 0.15f))
            } else {
                Modifier
            }
        )
        .border(strokeWidth, color, shape)
}

/**
 * Standard keyboard / controller navigability modifier for interactive launcher elements.
 */
fun Modifier.controllerNavigable(
    shape: Shape,
    focusRequester: FocusRequester? = null,
    interactionSource: MutableInteractionSource? = null,
    strokeWidth: Dp = 2.5.dp,
    focusColor: Color? = null,
    highlightBackground: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean, isLeft: Boolean, isRight: Boolean) -> Boolean)? = null
): Modifier = composed {
    val finalInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by finalInteractionSource.collectIsFocusedAsState()

    var mod: Modifier = this

    if (focusRequester != null) {
        mod = mod.focusRequester(focusRequester)
    }

    mod
        .focusable(interactionSource = finalInteractionSource)
        .onPreviewKeyEvent { event ->
            if (NavigationKeyHelper.isSelectAction(event)) {
                onClick?.invoke()
                true
            } else if (NavigationKeyHelper.isContextOrMenuAction(event)) {
                onLongClick?.invoke()
                true
            } else {
                val isUp = NavigationKeyHelper.isDirectionUp(event)
                val isDown = NavigationKeyHelper.isDirectionDown(event)
                val isLeft = NavigationKeyHelper.isDirectionLeft(event)
                val isRight = NavigationKeyHelper.isDirectionRight(event)
                if (isUp || isDown || isLeft || isRight) {
                    onDirectionalKey?.invoke(isUp, isDown, isLeft, isRight) ?: false
                } else {
                    false
                }
            }
        }
        .accessibleFocusBorder(
            shape = shape,
            isFocused = isFocused,
            strokeWidth = strokeWidth,
            focusColor = focusColor,
            highlightBackground = highlightBackground
        )
}
