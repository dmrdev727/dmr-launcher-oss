package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.example.util.NavigationKeyHelper
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LauncherShortcut
import com.example.util.AnimationHelper

private data class AsyncIconState(
    val bitmap: Bitmap? = null,
    val isLoading: Boolean = false
)

/**
 * Reusable App Icon component handling:
 * - Bitmap rendering for installed Android apps
 * - Coloured badge/initial rendering for Website Shortcuts
 * - Global icon scale, saturation (0-100%), and global colour tint filter
 * - Configurable saturation for Application Repeated Launch Visual Deterrent
 * - Press & long-press bounce/scale animation
 * - Two-row text label wrapping for long app names
 * - Touch interactions: Click and Long Click context menu trigger
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconView(
    shortcut: LauncherShortcut,
    showLabel: Boolean = true,
    enableLabelTextWrapping: Boolean = true,
    iconSize: Dp = 52.dp,
    iconScalePercent: Int = 100,
    iconLabelFontSizeSp: Int = 11,
    globalSaturationPercent: Int = 100,
    globalHueShiftDegrees: Float = 0f,
    isLaunchDeterrentEnabled: Boolean = true,
    deterrentSaturationPercent: Int = 50,
    enableGlobalColorFilter: Boolean = false,
    iconColorFilterRedPercent: Int = 100,
    iconColorFilterGreenPercent: Int = 100,
    iconColorFilterBluePercent: Int = 100,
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
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val shouldAnimatePress = enablePressAnimation && enableAnimations && !animationSpeedMultiplier.equals("Disabled (0x)", ignoreCase = true)

    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed && shouldAnimatePress) 0.88f else 1.0f,
        animationSpec = if (shouldAnimatePress) {
            val mult = AnimationHelper.getDurationMultiplier(animationSpeedMultiplier, enableAnimations)
            val stiffness = when {
                mult <= 0.5f -> 1000f
                mult >= 1.5f -> 250f
                else -> 500f
            }
            spring(stiffness = stiffness)
        } else {
            androidx.compose.animation.core.snap()
        },
        label = "icon_press_scale"
    )

    val scaledIconSize = remember(iconSize, iconScalePercent) {
        iconSize * (iconScalePercent / 100f).coerceIn(0.5f, 1.5f)
    }

    val effectiveSaturation = remember(shortcut.isDesaturated, globalSaturationPercent, isLaunchDeterrentEnabled, deterrentSaturationPercent) {
        if (shortcut.isDesaturated && isLaunchDeterrentEnabled) {
            deterrentSaturationPercent / 100f
        } else {
            globalSaturationPercent / 100f
        }.coerceIn(0f, 1f)
    }

    val colorFilter = remember(
        effectiveSaturation,
        globalHueShiftDegrees,
        enableGlobalColorFilter,
        iconColorFilterRedPercent,
        iconColorFilterGreenPercent,
        iconColorFilterBluePercent
    ) {
        createLauncherColorFilter(
            effectiveSaturation = effectiveSaturation,
            globalHueShiftDegrees = globalHueShiftDegrees,
            enableGlobalColorFilter = enableGlobalColorFilter,
            redPercent = iconColorFilterRedPercent,
            greenPercent = iconColorFilterGreenPercent,
            bluePercent = iconColorFilterBluePercent
        )
    }

    val context = LocalContext.current

    val effectiveShape = remember(adaptiveIconShape, enableAdaptiveIcons) {
        getAdaptiveIconShape(adaptiveIconShape, enableAdaptiveIcons)
    }

    val webShortcutShape = effectiveShape

    val themePrimary = MaterialTheme.colorScheme.primary
    val themeContainer = MaterialTheme.colorScheme.primaryContainer

    val clickableModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick
        )
    } else {
        Modifier
    }

    val focusModifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
    val keyModifier = Modifier.onPreviewKeyEvent { event ->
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .testTag("app_icon_${shortcut.id}")
            .then(focusModifier)
            .then(keyModifier)
            .accessibleFocusBorder(shape = RoundedCornerShape(12.dp), isFocused = isFocused)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .clip(RoundedCornerShape(12.dp))
            .then(clickableModifier)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(scaledIconSize)
        ) {
            when (shortcut) {
                is LauncherShortcut.App -> {
                    val density = LocalDensity.current
                    // Compute exact physical target pixel dimension for icon rendering to eliminate wasteful bitmap memory allocation
                    val targetPixelSize = remember(scaledIconSize, density) {
                        with(density) { scaledIconSize.roundToPx() }.coerceIn(64, 256)
                    }
                    val cacheKey = remember(
                        shortcut.packageName,
                        shortcut.className,
                        enableAdaptiveIcons,
                        enableLegacyAdaptiveIcons,
                        enableThemedAdaptiveIcons,
                        themePrimary,
                        themeContainer,
                        targetPixelSize
                    ) {
                        buildAppIconCacheKey(
                            shortcut = shortcut,
                            enableAdaptiveIcons = enableAdaptiveIcons,
                            enableLegacyAdaptiveIcons = enableLegacyAdaptiveIcons,
                            enableThemedAdaptiveIcons = enableThemedAdaptiveIcons,
                            themePrimary = themePrimary,
                            themeContainer = themeContainer,
                            targetSize = targetPixelSize
                        )
                    }
                    val cachedBitmap = remember(cacheKey) {
                        IconBitmapCache.get(cacheKey)
                    }
                    val iconState by produceState(
                        initialValue = AsyncIconState(
                            bitmap = cachedBitmap,
                            isLoading = cachedBitmap == null
                        ),
                        key1 = cacheKey,
                        key2 = shortcut.icon,
                        key3 = context
                    ) {
                        val hit = IconBitmapCache.get(cacheKey)
                        if (hit != null) {
                            value = AsyncIconState(bitmap = hit, isLoading = false)
                        } else {
                            if (!value.isLoading || value.bitmap != null) {
                                value = AsyncIconState(bitmap = null, isLoading = true)
                            }
                            val loaded = try {
                                getOrRenderAppIconBitmapAsync(
                                    shortcut = shortcut,
                                    enableAdaptiveIcons = enableAdaptiveIcons,
                                    enableLegacyAdaptiveIcons = enableLegacyAdaptiveIcons,
                                    enableThemedAdaptiveIcons = enableThemedAdaptiveIcons,
                                    themePrimary = themePrimary,
                                    themeContainer = themeContainer,
                                    targetSize = targetPixelSize,
                                    context = context
                                )
                            } catch (_: Throwable) {
                                null
                            }
                            value = AsyncIconState(bitmap = loaded, isLoading = false)
                        }
                    }

                    val loadedBitmap = iconState.bitmap
                    if (loadedBitmap != null) {
                        val imageBitmap = remember(loadedBitmap) { loadedBitmap.asImageBitmap() }
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = shortcut.label,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .size(scaledIconSize)
                                .clip(effectiveShape)
                        )
                    } else if (iconState.isLoading) {
                        Box(
                            modifier = Modifier
                                .size(scaledIconSize)
                                .clip(effectiveShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        )
                    } else {
                        DefaultLetterIcon(
                            label = shortcut.label,
                            iconSize = scaledIconSize,
                            bgColor = MaterialTheme.colorScheme.primary,
                            colorFilter = colorFilter,
                            shape = effectiveShape
                        )
                    }
                }

                is LauncherShortcut.WebShortcut -> {
                    val themeAccentColor = MaterialTheme.colorScheme.primary
                    val parsedColor = remember(shortcut.iconColorHex, enableThemedAdaptiveIcons, themeAccentColor) {
                        if (enableThemedAdaptiveIcons) {
                            themeAccentColor
                        } else {
                            try {
                                Color(AndroidColor.parseColor(shortcut.iconColorHex))
                            } catch (_: Exception) {
                                Color(0xFF6200EE)
                            }
                        }
                    }

                    DefaultLetterIcon(
                        label = shortcut.label,
                        iconSize = scaledIconSize,
                        bgColor = parsedColor,
                        colorFilter = colorFilter,
                        shape = webShortcutShape
                    )
                }

                is LauncherShortcut.Pinned -> {
                    val bitmap = remember(shortcut.iconPath, shortcut.iconBitmap) {
                        shortcut.iconBitmap ?: com.example.util.PinnedShortcutHelper.getOrLoadShortcutIconBitmap(shortcut.iconPath)
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = shortcut.label,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .size(scaledIconSize)
                                .clip(effectiveShape)
                        )
                    } else {
                        DefaultLetterIcon(
                            label = shortcut.label,
                            iconSize = scaledIconSize,
                            bgColor = MaterialTheme.colorScheme.secondary,
                            colorFilter = colorFilter,
                            shape = effectiveShape
                        )
                    }
                }
            }

            if (hasNotification) {
                if (notificationIndicatorStyle.equals("Outline", ignoreCase = true)) {
                    NotificationIconOutline(
                        hasNotification = true,
                        shape = effectiveShape,
                        notificationIndicatorColor = notificationIndicatorColor,
                        notificationDotSizePercent = notificationDotSizePercent,
                        enableNotificationDotPulseAnimation = enableNotificationDotPulseAnimation,
                        enableAnimations = enableAnimations,
                        animationSpeedMultiplier = animationSpeedMultiplier,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    NotificationDotBadge(
                        hasNotification = true,
                        scaledIconSize = scaledIconSize,
                        notificationIndicatorColor = notificationIndicatorColor,
                        notificationDotSizePercent = notificationDotSizePercent,
                        enableNotificationDotPulseAnimation = enableNotificationDotPulseAnimation,
                        enableAnimations = enableAnimations,
                        animationSpeedMultiplier = animationSpeedMultiplier,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            val labelBoxHeight = if (enableLabelTextWrapping) {
                (iconLabelFontSizeSp * 2.8f).dp.coerceAtLeast(28.dp)
            } else {
                (iconLabelFontSizeSp * 1.5f).dp.coerceAtLeast(16.dp)
            }
            Box(
                modifier = Modifier
                    .height(labelBoxHeight)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = shortcut.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = iconLabelFontSizeSp.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    ),
                    color = labelColor ?: MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = if (enableLabelTextWrapping) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = (iconLabelFontSizeSp * 1.18f).sp
                )
            }
        }
    }
}
