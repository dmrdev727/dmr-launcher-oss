package com.example.ui.components.dock

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.example.ui.components.accessibleFocusBorder
import com.example.util.NavigationKeyHelper
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.example.ui.components.NotificationIconOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DockSlotContent
import com.example.ui.components.createLauncherColorFilter
import com.example.ui.components.getAdaptiveIconShape

/**
 * Custom folder icon rendered in the dock with a 2x2 miniature icon preview.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderDockIcon(
    folder: DockSlotContent.Folder,
    showLabel: Boolean,
    iconSize: Dp = 48.dp,
    iconScalePercent: Int = 100,
    iconLabelFontSizeSp: Int = 11,
    globalSaturationPercent: Int = 100,
    globalHueShiftDegrees: Float = 0f,
    enableGlobalColorFilter: Boolean = false,
    iconColorFilterRedPercent: Int = 100,
    iconColorFilterGreenPercent: Int = 100,
    iconColorFilterBluePercent: Int = 100,
    isLaunchDeterrentEnabled: Boolean = true,
    deterrentSaturationPercent: Int = 50,
    enableAdaptiveIcons: Boolean = true,
    enableLegacyAdaptiveIcons: Boolean = false,
    adaptiveIconShape: String = "System",
    enableThemedAdaptiveIcons: Boolean = false,
    enablePressAnimation: Boolean = true,
    animationSpeedMultiplier: String = "Normal (1.0x)",
    enableAnimations: Boolean = true,
    hasNotification: Boolean = false,
    notificationIndicatorStyle: String = "Dot",
    notificationIndicatorColor: Color = MaterialTheme.colorScheme.primary,
    notificationDotSizePercent: Int = 100,
    enableNotificationDotPulseAnimation: Boolean = true,
    focusRequester: FocusRequester? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean, isLeft: Boolean, isRight: Boolean) -> Boolean)? = null,
    labelColor: Color? = null,
    onFolderBoundsChanged: ((folderId: Long, boundsInScreen: Rect?) -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    DisposableEffect(folder.folderId, onFolderBoundsChanged) {
        onDispose {
            onFolderBoundsChanged?.invoke(folder.folderId, null)
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val shouldAnimatePress = enablePressAnimation && enableAnimations && !animationSpeedMultiplier.equals("Disabled (0x)", ignoreCase = true)

    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed && shouldAnimatePress) 0.88f else 1.0f,
        animationSpec = if (shouldAnimatePress) {
            val mult = com.example.util.AnimationHelper.getDurationMultiplier(animationSpeedMultiplier, enableAnimations)
            val stiffness = when {
                mult <= 0.5f -> 1000f
                mult >= 1.5f -> 250f
                else -> 500f
            }
            spring(stiffness = stiffness)
        } else {
            androidx.compose.animation.core.snap()
        },
        label = "folder_icon_press_scale"
    )

    val scaledSize = remember(iconSize, iconScalePercent) {
        iconSize * (iconScalePercent / 100f).coerceIn(0.5f, 1.5f)
    }

    val folderShape = remember(adaptiveIconShape) {
        getAdaptiveIconShape(adaptiveIconShape, true)
    }

    val effectiveSat = (globalSaturationPercent / 100f).coerceIn(0f, 1f)
    val colorFilter = remember(
        effectiveSat,
        globalHueShiftDegrees,
        enableGlobalColorFilter,
        iconColorFilterRedPercent,
        iconColorFilterGreenPercent,
        iconColorFilterBluePercent
    ) {
        createLauncherColorFilter(
            effectiveSaturation = effectiveSat,
            globalHueShiftDegrees = globalHueShiftDegrees,
            enableGlobalColorFilter = enableGlobalColorFilter,
            redPercent = iconColorFilterRedPercent,
            greenPercent = iconColorFilterGreenPercent,
            bluePercent = iconColorFilterBluePercent
        )
    }

    val focusModifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
    val keyModifier = Modifier.onPreviewKeyEvent { event ->
        if (NavigationKeyHelper.isSelectAction(event)) {
            onClick()
            true
        } else if (NavigationKeyHelper.isContextOrMenuAction(event)) {
            onLongClick()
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .testTag("dock_folder_${folder.folderId}")
            .then(focusModifier)
            .then(keyModifier)
            .accessibleFocusBorder(shape = RoundedCornerShape(12.dp), isFocused = isFocused)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(scaledSize)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        val topLeft = coords.localToScreen(Offset.Zero)
                        onFolderBoundsChanged?.invoke(
                            folder.folderId,
                            Rect(
                                offset = topLeft,
                                size = Size(
                                    coords.size.width.toFloat(),
                                    coords.size.height.toFloat()
                                )
                            )
                        )
                    }
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(scaledSize)
                    .clip(folderShape)
                    .then(
                        if (colorFilter != null) {
                            Modifier.drawWithContent {
                                drawIntoCanvas { canvas ->
                                    val paint = Paint().apply {
                                        this.colorFilter = colorFilter
                                    }
                                    canvas.saveLayer(size.toRect(), paint)
                                    drawContent()
                                    canvas.restore()
                                }
                            }
                        } else Modifier
                    )
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                        shape = folderShape
                    )
                    .padding(3.dp)
            ) {
                val firstFour = folder.items.take(4)
                if (firstFour.isEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = folder.name,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            MiniIconView(
                                shortcut = firstFour.getOrNull(0),
                                isLaunchDeterrentEnabled = isLaunchDeterrentEnabled,
                                deterrentSaturationPercent = deterrentSaturationPercent,
                                enableAdaptiveIcons = enableAdaptiveIcons,
                                enableLegacyAdaptiveIcons = enableLegacyAdaptiveIcons,
                                adaptiveIconShape = adaptiveIconShape,
                                enableThemedAdaptiveIcons = enableThemedAdaptiveIcons,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(1.5.dp)
                            )
                            MiniIconView(
                                shortcut = firstFour.getOrNull(1),
                                isLaunchDeterrentEnabled = isLaunchDeterrentEnabled,
                                deterrentSaturationPercent = deterrentSaturationPercent,
                                enableAdaptiveIcons = enableAdaptiveIcons,
                                enableLegacyAdaptiveIcons = enableLegacyAdaptiveIcons,
                                adaptiveIconShape = adaptiveIconShape,
                                enableThemedAdaptiveIcons = enableThemedAdaptiveIcons,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(1.5.dp)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            MiniIconView(
                                shortcut = firstFour.getOrNull(2),
                                isLaunchDeterrentEnabled = isLaunchDeterrentEnabled,
                                deterrentSaturationPercent = deterrentSaturationPercent,
                                enableAdaptiveIcons = enableAdaptiveIcons,
                                enableLegacyAdaptiveIcons = enableLegacyAdaptiveIcons,
                                adaptiveIconShape = adaptiveIconShape,
                                enableThemedAdaptiveIcons = enableThemedAdaptiveIcons,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(1.5.dp)
                            )
                            MiniIconView(
                                shortcut = firstFour.getOrNull(3),
                                isLaunchDeterrentEnabled = isLaunchDeterrentEnabled,
                                deterrentSaturationPercent = deterrentSaturationPercent,
                                enableAdaptiveIcons = enableAdaptiveIcons,
                                enableLegacyAdaptiveIcons = enableLegacyAdaptiveIcons,
                                adaptiveIconShape = adaptiveIconShape,
                                enableThemedAdaptiveIcons = enableThemedAdaptiveIcons,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(1.5.dp)
                            )
                        }
                    }
                }
            }

            if (hasNotification) {
                if (notificationIndicatorStyle.equals("Outline", ignoreCase = true)) {
                    NotificationIconOutline(
                        hasNotification = true,
                        shape = folderShape,
                        notificationIndicatorColor = notificationIndicatorColor,
                        notificationDotSizePercent = notificationDotSizePercent,
                        enableNotificationDotPulseAnimation = enableNotificationDotPulseAnimation,
                        enableAnimations = enableAnimations,
                        animationSpeedMultiplier = animationSpeedMultiplier,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    val shouldPulse = enableNotificationDotPulseAnimation && enableAnimations && !animationSpeedMultiplier.equals("Disabled (0x)", ignoreCase = true)
                    val dotPulseScale = if (shouldPulse) {
                        val infiniteTransition = rememberInfiniteTransition(label = "folder_dot_pulse")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 0.85f,
                            targetValue = 1.18f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "folder_dot_pulse_scale"
                        )
                        scale
                    } else {
                        1.0f
                    }

                    val baseDotSize = (scaledSize * 0.22f).coerceIn(8.dp, 16.dp)
                    val dotSize = baseDotSize * (notificationDotSizePercent / 100f).coerceIn(0.5f, 2.0f)

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .graphicsLayer {
                                scaleX = dotPulseScale
                                scaleY = dotPulseScale
                            }
                            .size(dotSize)
                            .background(notificationIndicatorColor, CircleShape)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .height((iconLabelFontSizeSp * 2.5f).dp.coerceAtLeast(24.dp))
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = iconLabelFontSizeSp.sp),
                    color = labelColor ?: MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = (iconLabelFontSizeSp + 2).sp
                )
            }
        }
    }
}
