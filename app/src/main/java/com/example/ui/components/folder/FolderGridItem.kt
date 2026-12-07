package com.example.ui.components.folder

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView
import com.example.ui.theme.parseHexColor

/**
 * Single grid item cell representing a shortcut inside a folder dialog.
 * Supports D-pad navigation, focus requester linkage, and accessibility highlighting.
 */
@Composable
fun FolderGridItem(
    item: LauncherShortcut,
    settings: LauncherSettings?,
    hasNotification: Boolean,
    iconSize: Dp = 48.dp,
    focusRequester: FocusRequester? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean, isLeft: Boolean, isRight: Boolean) -> Boolean)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val iconScale = settings?.iconScalePercent ?: 100
    val iconLabelFontSizeSp = settings?.iconLabelFontSizeSp ?: 11
    val enableLabelTextWrapping = settings?.enableLabelTextWrapping ?: true
    val globalSat = settings?.iconSaturationPercent ?: 100
    val globalHue = settings?.iconHueShiftDegrees ?: 0f
    val isDeterrent = settings?.isLaunchDeterrentEnabled ?: true
    val deterrentSat = settings?.deterrentSaturationPercent ?: 50
    val enableColorFilter = settings?.enableGlobalIconColorFilter ?: false
    val filterRed = settings?.iconColorFilterRedPercent ?: 100
    val filterGreen = settings?.iconColorFilterGreenPercent ?: 100
    val filterBlue = settings?.iconColorFilterBluePercent ?: 100
    val enableAdaptiveIcons = settings?.enableAdaptiveIcons ?: true
    val enableLegacyAdaptiveIcons = settings?.enableLegacyAdaptiveIcons ?: false
    val adaptiveIconShape = settings?.adaptiveIconShape ?: "System"
    val enableThemedAdaptiveIcons = settings?.enableThemedAdaptiveIcons ?: false
    val notificationIndicatorColor = parseHexColor(
        settings?.notificationIndicatorColorHex ?: "#FF0000",
        MaterialTheme.colorScheme.primary
    )
    val notificationIndicatorStyle = settings?.notificationIndicatorStyle ?: "Dot"
    val notificationDotSizePercent = settings?.notificationDotSizePercent ?: 100
    val enableNotificationDotPulseAnimation = settings?.enableNotificationDotPulseAnimation ?: true
    val animationSpeedMultiplier = settings?.animationSpeedMultiplier ?: "Normal (1.0x)"
    val enableIconPressAnimation = settings?.enableIconPressAnimation ?: true
    val enableAnimations = settings?.enableAnimations ?: true

    AppIconView(
        shortcut = item,
        showLabel = true,
        enableLabelTextWrapping = enableLabelTextWrapping,
        iconSize = iconSize,
        iconScalePercent = iconScale,
        iconLabelFontSizeSp = iconLabelFontSizeSp,
        globalSaturationPercent = globalSat,
        globalHueShiftDegrees = globalHue,
        isLaunchDeterrentEnabled = isDeterrent,
        deterrentSaturationPercent = deterrentSat,
        enableGlobalColorFilter = enableColorFilter,
        iconColorFilterRedPercent = filterRed,
        iconColorFilterGreenPercent = filterGreen,
        iconColorFilterBluePercent = filterBlue,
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
        onClick = onClick,
        onLongClick = onLongClick
    )
}
