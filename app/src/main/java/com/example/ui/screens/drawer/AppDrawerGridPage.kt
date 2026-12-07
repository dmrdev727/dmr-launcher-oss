package com.example.ui.screens.drawer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView
import kotlinx.coroutines.delay

/**
 * Renders a fixed Rows x Columns grid of app icons for a single page in the App Drawer.
 * Supports D-pad navigation respecting both horizontal and vertical pager orientations.
 */
@Composable
fun AppDrawerGridPage(
    pageData: DrawerPage,
    rows: Int,
    cols: Int,
    settings: LauncherSettings,
    notificationPackages: Set<String>,
    enableNotificationIndicators: Boolean,
    notificationIndicatorColor: Color,
    isCurrentPage: Boolean = false,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onLongClickShortcut: (LauncherShortcut) -> Unit,
    onBlankSpaceLongClick: () -> Unit,
    onRequestNextPage: () -> Unit = {},
    onRequestPrevPage: () -> Unit = {},
    onRequestFocusHeader: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val firstItemFocusRequester = remember { FocusRequester() }

    // When the user navigates into or scrolls to this page, automatically link focus to the first app icon
    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage && pageData.items.isNotEmpty()) {
            delay(50)
            try {
                firstItemFocusRequester.requestFocus()
            } catch (e: Exception) {
                // Non-critical if user is interacting via touch
            }
        }
    }

    if (pageData.items.isEmpty()) {
            val displayCategoryName = when (pageData.categoryName) {
                "All Apps" -> stringResource(R.string.drawer_tab_all_apps)
                "Uncategorised" -> stringResource(R.string.drawer_tab_uncategorised)
                else -> pageData.categoryName
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = { onBlankSpaceLongClick() }
                        )
                    }
            ) {
                Text(
                    text = stringResource(R.string.drawer_empty_category_format, displayCategoryName),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = { onBlankSpaceLongClick() }
                    )
                },
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (c in 0 until cols) {
                        val itemIndex = r * cols + c
                        val shortcut = pageData.items.getOrNull(itemIndex)
                        val isTopRow = (r == 0)
                        val isBottomRow = (r == rows - 1) || (pageData.items.getOrNull(itemIndex + cols) == null)
                        val isRightmostCol = (c == cols - 1)
                        val isLeftmostCol = (c == 0)
                        val isLastItemInRow = (c == cols - 1) || (pageData.items.getOrNull(itemIndex + 1) == null)
                        val isVertical = settings.enableVerticalAppDrawer

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .pointerInput(shortcut) {
                                    detectTapGestures(
                                        onLongPress = {
                                            if (shortcut == null) {
                                                onBlankSpaceLongClick()
                                            }
                                        }
                                    )
                                }
                        ) {
                            if (shortcut != null) {
                                val hasNotification = enableNotificationIndicators && shortcut is LauncherShortcut.App && notificationPackages.contains(shortcut.packageName)
                                AppIconView(
                                    shortcut = shortcut,
                                    showLabel = settings.showDrawerAppNames,
                                    enableLabelTextWrapping = settings.enableLabelTextWrapping,
                                    iconSize = 44.dp,
                                    iconScalePercent = settings.iconScalePercent,
                                    iconLabelFontSizeSp = settings.iconLabelFontSizeSp,
                                    globalSaturationPercent = settings.iconSaturationPercent,
                                    globalHueShiftDegrees = settings.iconHueShiftDegrees,
                                    isLaunchDeterrentEnabled = settings.isLaunchDeterrentEnabled,
                                    deterrentSaturationPercent = settings.deterrentSaturationPercent,
                                    enableGlobalColorFilter = settings.enableGlobalIconColorFilter,
                                    iconColorFilterRedPercent = settings.iconColorFilterRedPercent,
                                    iconColorFilterGreenPercent = settings.iconColorFilterGreenPercent,
                                    iconColorFilterBluePercent = settings.iconColorFilterBluePercent,
                                    enableAdaptiveIcons = settings.enableAdaptiveIcons,
                                    enableLegacyAdaptiveIcons = settings.enableLegacyAdaptiveIcons,
                                    adaptiveIconShape = settings.adaptiveIconShape,
                                    enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
                                    enablePressAnimation = settings.enableIconPressAnimation,
                                    animationSpeedMultiplier = settings.animationSpeedMultiplier,
                                    enableAnimations = settings.enableAnimations,
                                    hasNotification = hasNotification,
                                    notificationIndicatorStyle = settings.notificationIndicatorStyle,
                                    notificationIndicatorColor = notificationIndicatorColor,
                                    notificationDotSizePercent = settings.notificationDotSizePercent,
                                    enableNotificationDotPulseAnimation = settings.enableNotificationDotPulseAnimation,
                                    focusRequester = if (itemIndex == 0) firstItemFocusRequester else null,
                                    onDirectionalKey = { isUp, isDown, isLeft, isRight ->
                                        if (isVertical) {
                                            when {
                                                isDown && isBottomRow -> {
                                                    onRequestNextPage()
                                                    true
                                                }
                                                isUp && isTopRow -> {
                                                    if (pageData.pageIndexInCategory > 0) {
                                                        onRequestPrevPage()
                                                    } else {
                                                        onRequestFocusHeader()
                                                    }
                                                    true
                                                }
                                                isRight && (isRightmostCol || isLastItemInRow) -> {
                                                    // In vertical layout, consume right key at right boundary to keep focus safely on the app icon
                                                    true
                                                }
                                                isLeft && isLeftmostCol -> {
                                                    // In vertical layout, consume left key at left boundary to keep focus safely on the app icon
                                                    true
                                                }
                                                else -> false
                                            }
                                        } else {
                                            when {
                                                isRight && (isRightmostCol || isLastItemInRow) -> {
                                                    onRequestNextPage()
                                                    true
                                                }
                                                isLeft && isLeftmostCol -> {
                                                    onRequestPrevPage()
                                                    true
                                                }
                                                isUp && isTopRow -> {
                                                    onRequestFocusHeader()
                                                    true
                                                }
                                                else -> false
                                            }
                                        }
                                    },
                                    onClick = { onShortcutClick(shortcut) },
                                    onLongClick = { onLongClickShortcut(shortcut) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
