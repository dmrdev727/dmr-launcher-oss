package com.example.ui.components.dock

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.components.getAdaptiveIconShape
import com.example.util.NavigationKeyHelper

/**
 * Renders an individual slot in the Dock Bar (SingleShortcut, Folder, or Empty).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DockSlotContentItem(
    slotIndex: Int,
    slotContent: DockSlotContent,
    settings: LauncherSettings? = null,
    showAppNames: Boolean,
    iconScale: Int,
    iconLabelFontSizeSp: Int = 11,
    enableLabelTextWrapping: Boolean = true,
    globalSat: Int,
    globalHue: Float,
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
    enableIconPressAnimation: Boolean = true,
    animationSpeedMultiplier: String = "Normal (1.0x)",
    enableAnimations: Boolean = true,
    hideEmptyDockIcon: Boolean = false,
    disableEmptyDockTap: Boolean = false,
    hasNotification: Boolean = false,
    notificationIndicatorStyle: String = "Dot",
    notificationIndicatorColor: Color = MaterialTheme.colorScheme.primary,
    notificationDotSizePercent: Int = 100,
    enableNotificationDotPulseAnimation: Boolean = true,
    focusRequester: FocusRequester? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean, isLeft: Boolean, isRight: Boolean) -> Boolean)? = null,
    labelColor: Color? = null,
    onFolderBoundsChanged: ((folderId: Long, boundsInScreen: Rect?) -> Unit)? = null,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onFolderClick: (DockSlotContent.Folder) -> Unit,
    onSlotLongClick: (slotIndex: Int, content: DockSlotContent) -> Unit,
    onEmptySlotClick: (slotIndex: Int) -> Unit
) {
    when (slotContent) {
        is DockSlotContent.SingleShortcut -> {
            AppIconView(
                shortcut = slotContent.shortcut,
                showLabel = showAppNames,
                enableLabelTextWrapping = enableLabelTextWrapping,
                iconSize = 48.dp,
                iconScalePercent = iconScale,
                iconLabelFontSizeSp = iconLabelFontSizeSp,
                labelColor = labelColor,
                globalSaturationPercent = globalSat,
                globalHueShiftDegrees = globalHue,
                isLaunchDeterrentEnabled = isLaunchDeterrentEnabled,
                deterrentSaturationPercent = deterrentSaturationPercent,
                enableGlobalColorFilter = enableGlobalColorFilter,
                iconColorFilterRedPercent = iconColorFilterRedPercent,
                iconColorFilterGreenPercent = iconColorFilterGreenPercent,
                iconColorFilterBluePercent = iconColorFilterBluePercent,
                enableAdaptiveIcons = enableAdaptiveIcons,
                enableLegacyAdaptiveIcons = enableLegacyAdaptiveIcons,
                adaptiveIconShape = adaptiveIconShape,
                enableThemedAdaptiveIcons = enableThemedAdaptiveIcons,
                enablePressAnimation = enableIconPressAnimation,
                animationSpeedMultiplier = animationSpeedMultiplier,
                enableAnimations = enableAnimations,
                hasNotification = hasNotification,
                notificationIndicatorStyle = notificationIndicatorStyle,
                notificationIndicatorColor = notificationIndicatorColor,
                notificationDotSizePercent = notificationDotSizePercent,
                enableNotificationDotPulseAnimation = enableNotificationDotPulseAnimation,
                focusRequester = focusRequester,
                onDirectionalKey = onDirectionalKey,
                onClick = { onShortcutClick(slotContent.shortcut) },
                onLongClick = { onSlotLongClick(slotIndex, slotContent) }
            )
        }

        is DockSlotContent.Folder -> {
            FolderDockIcon(
                folder = slotContent,
                showLabel = showAppNames,
                iconScalePercent = iconScale,
                iconLabelFontSizeSp = iconLabelFontSizeSp,
                labelColor = labelColor,
                globalSaturationPercent = globalSat,
                globalHueShiftDegrees = globalHue,
                enableGlobalColorFilter = enableGlobalColorFilter,
                iconColorFilterRedPercent = iconColorFilterRedPercent,
                iconColorFilterGreenPercent = iconColorFilterGreenPercent,
                iconColorFilterBluePercent = iconColorFilterBluePercent,
                isLaunchDeterrentEnabled = isLaunchDeterrentEnabled,
                deterrentSaturationPercent = deterrentSaturationPercent,
                enableAdaptiveIcons = enableAdaptiveIcons,
                enableLegacyAdaptiveIcons = enableLegacyAdaptiveIcons,
                adaptiveIconShape = adaptiveIconShape,
                enableThemedAdaptiveIcons = enableThemedAdaptiveIcons,
                enablePressAnimation = enableIconPressAnimation,
                animationSpeedMultiplier = animationSpeedMultiplier,
                enableAnimations = enableAnimations,
                hasNotification = hasNotification,
                notificationIndicatorStyle = notificationIndicatorStyle,
                notificationIndicatorColor = notificationIndicatorColor,
                notificationDotSizePercent = notificationDotSizePercent,
                enableNotificationDotPulseAnimation = enableNotificationDotPulseAnimation,
                focusRequester = focusRequester,
                onDirectionalKey = onDirectionalKey,
                onFolderBoundsChanged = onFolderBoundsChanged,
                onClick = { onFolderClick(slotContent) },
                onLongClick = { onSlotLongClick(slotIndex, slotContent) }
            )
        }

        is DockSlotContent.Empty -> {
            val isDark = isSystemInDarkTheme()
            val isEffectiveDark = remember(settings?.themeMode, isDark) {
                when (settings?.themeMode?.uppercase()) {
                    "DARK" -> true
                    "LIGHT" -> false
                    else -> isDark
                }
            }

            val emptySlotShape = remember(adaptiveIconShape) {
                getAdaptiveIconShape(adaptiveIconShape, true)
            }
            val scaledSlotSize = remember(iconScale) {
                48.dp * (iconScale / 100f).coerceIn(0.5f, 1.5f)
            }
            val scaledPlusIconSize = remember(iconScale) {
                22.dp * (iconScale / 100f).coerceIn(0.5f, 1.5f)
            }

            val emptyInteractionSource = remember { MutableInteractionSource() }
            val isFocused by emptyInteractionSource.collectIsFocusedAsState()
            val focusModifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
            val keyModifier = Modifier.onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectAction(event)) {
                    if (!disableEmptyDockTap) {
                        onEmptySlotClick(slotIndex)
                    }
                    true
                } else if (NavigationKeyHelper.isContextOrMenuAction(event)) {
                    onSlotLongClick(slotIndex, slotContent)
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
                    .testTag("dock_slot_$slotIndex")
                    .then(focusModifier)
                    .then(keyModifier)
                    .accessibleFocusBorder(shape = RoundedCornerShape(12.dp), isFocused = isFocused)
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        interactionSource = emptyInteractionSource,
                        indication = null,
                        onClick = {
                            if (!disableEmptyDockTap) {
                                onEmptySlotClick(slotIndex)
                            }
                        },
                        onLongClick = { onSlotLongClick(slotIndex, slotContent) }
                    )
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            ) {
                if (hideEmptyDockIcon) {
                    Box(modifier = Modifier.size(scaledSlotSize))
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(scaledSlotSize)
                            .clip(emptySlotShape)
                            .background(
                                if (isEffectiveDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isEffectiveDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.16f),
                                shape = emptySlotShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.dock_slot_add_shortcut_cd, slotIndex + 1),
                            tint = if (isEffectiveDark) Color.White.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.75f),
                            modifier = Modifier.size(scaledPlusIconSize)
                        )
                    }
                }

                if (showAppNames) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .height((iconLabelFontSizeSp * 2.5f).dp.coerceAtLeast(24.dp))
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}
