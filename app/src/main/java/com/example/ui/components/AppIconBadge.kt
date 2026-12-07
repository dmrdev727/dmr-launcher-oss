package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AnimationHelper

/**
 * Renders a circular pulsing notification dot badge on top of app icons.
 */
@Composable
fun NotificationDotBadge(
    hasNotification: Boolean,
    scaledIconSize: Dp,
    notificationIndicatorColor: Color,
    notificationDotSizePercent: Int,
    enableNotificationDotPulseAnimation: Boolean,
    enableAnimations: Boolean,
    animationSpeedMultiplier: String,
    modifier: Modifier = Modifier
) {
    if (!hasNotification) return

    val shouldPulse = enableNotificationDotPulseAnimation && enableAnimations && !animationSpeedMultiplier.equals("Disabled (0x)", ignoreCase = true)
    val dotPulseScale = if (shouldPulse) {
        val mult = AnimationHelper.getDurationMultiplier(animationSpeedMultiplier, enableAnimations)
        val pulseDuration = (1100 * mult).toInt().coerceAtLeast(300)
        val infiniteTransition = rememberInfiniteTransition(label = "dot_pulse")
        val scale by infiniteTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = pulseDuration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_pulse_scale"
        )
        scale
    } else {
        1.0f
    }

    val baseDotSize = (scaledIconSize * 0.22f).coerceIn(8.dp, 16.dp)
    val dotSize = baseDotSize * (notificationDotSizePercent / 100f).coerceIn(0.5f, 2.0f)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = dotPulseScale
                scaleY = dotPulseScale
            }
            .size(dotSize)
            .background(notificationIndicatorColor, CircleShape)
            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
    )
}

/**
 * Renders a conforming border outline indicator directly around the perimeter of the icon matching its shape.
 * The thickness is scaled according to notificationDotSizePercent, and breathes in alpha and stroke width
 * when the pulse animation is active.
 */
@Composable
fun NotificationIconOutline(
    hasNotification: Boolean,
    shape: Shape,
    notificationIndicatorColor: Color,
    notificationDotSizePercent: Int,
    enableNotificationDotPulseAnimation: Boolean,
    enableAnimations: Boolean,
    animationSpeedMultiplier: String,
    modifier: Modifier = Modifier
) {
    if (!hasNotification) return

    val shouldPulse = enableNotificationDotPulseAnimation && enableAnimations && !animationSpeedMultiplier.equals("Disabled (0x)", ignoreCase = true)
    val (pulseAlpha, pulseScaleFactor) = if (shouldPulse) {
        val mult = AnimationHelper.getDurationMultiplier(animationSpeedMultiplier, enableAnimations)
        val pulseDuration = (1200 * mult).toInt().coerceAtLeast(300)
        val infiniteTransition = rememberInfiniteTransition(label = "outline_pulse")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = pulseDuration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "outline_pulse_alpha"
        )
        val factor by infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = pulseDuration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "outline_pulse_factor"
        )
        Pair(alpha, factor)
    } else {
        Pair(1.0f, 1.0f)
    }

    val baseThickness = 2.75.dp
    val outlineThickness = (baseThickness * (notificationDotSizePercent / 100f).coerceIn(0.5f, 2.0f)) * pulseScaleFactor
    val currentColor = notificationIndicatorColor.copy(alpha = pulseAlpha)

    Box(
        modifier = modifier
            .border(outlineThickness, currentColor, shape)
    )
}

/**
 * Fallback letter icon for web shortcuts or apps without a native bitmap.
 */
@Composable
fun DefaultLetterIcon(
    label: String,
    iconSize: Dp,
    bgColor: Color,
    colorFilter: ColorFilter?,
    shape: Shape = CircleShape
) {
    val firstChar = label.firstOrNull()?.uppercase() ?: "W"

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(iconSize)
            .aspectRatio(1f)
            .clip(shape)
            .then(
                if (colorFilter != null) {
                    Modifier.drawWithContent {
                        drawIntoCanvas { canvas ->
                            val paint = Paint().apply {
                                this.colorFilter = colorFilter
                            }
                            canvas.saveLayer(Rect(Offset.Zero, size), paint)
                            drawContent()
                            canvas.restore()
                        }
                    }
                } else Modifier
            )
            .background(bgColor)
    ) {
        val fontSize = (iconSize.value * 0.42f).coerceAtLeast(8f).sp
        Text(
            text = firstChar,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = fontSize,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White
        )
    }
}
