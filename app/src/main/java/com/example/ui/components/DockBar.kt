package com.example.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.core.graphics.ColorUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.dock.DockSlotContentItem
import com.example.ui.theme.parseHexColor

/**
 * The DMR Launcher Dock bar placed parallel to the Android system navigation bar.
 * Supports multiple stacked rows (1 to 5) or hiding dock completely (0 rows).
 */
@Composable
fun DockBar(
    dockSlots: List<DockSlotContent>,
    settings: LauncherSettings? = null,
    notificationPackages: Set<String> = emptySet(),
    showAppNames: Boolean,
    opacity: Float = 0.85f,
    bottomPaddingDp: Int = 0,
    includeNavigationBarPadding: Boolean = true,
    bottomRowLeftFocusRequester: FocusRequester? = null,
    bottomRowRightFocusRequester: FocusRequester? = null,
    onRegisterBottomRowFocusHandler: (((leftSide: Boolean) -> Boolean) -> Unit)? = null,
    onNavigateDownFromBottomRow: ((colIndex: Int, totalCols: Int) -> Boolean)? = null,
    dockLabelColor: Color? = null,
    onFolderBoundsChanged: ((folderId: Long, boundsInScreen: Rect?) -> Unit)? = null,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onFolderClick: (DockSlotContent.Folder) -> Unit,
    onSlotLongClick: (slotIndex: Int, content: DockSlotContent) -> Unit,
    onEmptySlotClick: (slotIndex: Int) -> Unit,
    onOpenAppDrawer: () -> Unit = {},
    firstSlotFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    val dockRows = settings?.dockRowCount ?: 1
    if (dockRows == 0) return // 0 rows hides dock from Home screen

    val slotCountPerRow = settings?.dockSlotCount ?: 5
    val iconScale = settings?.iconScalePercent ?: 100
    val iconLabelFontSizeSp = settings?.iconLabelFontSizeSp ?: 11
    val enableLabelTextWrapping = settings?.enableLabelTextWrapping ?: true
    val globalSat = settings?.iconSaturationPercent ?: 100
    val globalHue = settings?.iconHueShiftDegrees ?: 0f
    val enableGlobalColorFilter = settings?.enableGlobalIconColorFilter ?: false
    val iconColorFilterRedPercent = settings?.iconColorFilterRedPercent ?: 100
    val iconColorFilterGreenPercent = settings?.iconColorFilterGreenPercent ?: 100
    val iconColorFilterBluePercent = settings?.iconColorFilterBluePercent ?: 100
    val isLaunchDeterrentEnabled = settings?.isLaunchDeterrentEnabled ?: true
    val deterrentSaturationPercent = settings?.deterrentSaturationPercent ?: 50

    val enableAdaptiveIcons = settings?.enableAdaptiveIcons ?: true
    val enableLegacyAdaptiveIcons = settings?.enableLegacyAdaptiveIcons ?: false
    val adaptiveIconShape = settings?.adaptiveIconShape ?: "System"
    val enableThemedAdaptiveIcons = settings?.enableThemedAdaptiveIcons ?: false
    val enableIconPressAnimation = settings?.enableIconPressAnimation ?: true
    val animationSpeedMultiplier = settings?.animationSpeedMultiplier ?: "Normal (1.0x)"
    val enableAnimations = settings?.enableAnimations ?: true
    val enableNotificationIndicators = settings?.enableNotificationIndicators ?: false
    val notificationIndicatorColor = parseHexColor(settings?.notificationIndicatorColorHex ?: "#FF0000", MaterialTheme.colorScheme.primary)
    val notificationIndicatorStyle = settings?.notificationIndicatorStyle ?: "Dot"
    val notificationDotSizePercent = settings?.notificationDotSizePercent ?: 100
    val enableNotificationDotPulseAnimation = settings?.enableNotificationDotPulseAnimation ?: true

    val totalNeeded = slotCountPerRow * dockRows
    val slotFocusRequesters = remember(totalNeeded) {
        List(totalNeeded) { FocusRequester() }
    }

    // Helper to get the canonical FocusRequester for any slot index ensuring 1:1 mapping with attached Composables
    fun getSlotFocusRequester(index: Int): FocusRequester? {
        if (index < 0 || index >= totalNeeded) return null
        return if (index == 0 && firstSlotFocusRequester != null) {
            firstSlotFocusRequester
        } else {
            slotFocusRequesters.getOrNull(index)
        }
    }

    val rowsList = remember(dockSlots, slotCountPerRow, dockRows) {
        val paddedSlots = if (dockSlots.size < totalNeeded) {
            dockSlots + List(totalNeeded - dockSlots.size) { DockSlotContent.Empty }
        } else {
            dockSlots.take(totalNeeded)
        }
        paddedSlots.chunked(slotCountPerRow)
    }

    val isSystemDark = isSystemInDarkTheme()
    val isEffectiveDark = when (settings?.themeMode?.uppercase()) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemDark
    }
    val effectiveUseSystemWp = settings?.effectiveUseSystemWallpaper(isEffectiveDark) ?: false
    val effectiveWpHex = settings?.effectiveWallpaperColorHex(isEffectiveDark) ?: ""
    val isHomeWallpaperLight = if (!effectiveUseSystemWp) {
        val colorInt = try {
            android.graphics.Color.parseColor(effectiveWpHex)
        } catch (_: Exception) {
            if (isEffectiveDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        ColorUtils.calculateLuminance(colorInt) > 0.5
    } else {
        !isEffectiveDark
    }

    val resolvedDockLabelColor = dockLabelColor ?: when (settings?.homeStatusBarMode?.uppercase()) {
        "LIGHT" -> Color.White
        "DARK" -> Color.Black
        else -> if (isHomeWallpaperLight) Color.Black else Color.White
    }

    val rowCount = rowsList.size

    // Provide callback so external navigation buttons under dock can return focus to the bottom row
    SideEffect {
        onRegisterBottomRowFocusHandler?.invoke { leftSide ->
            val targetIndex = if (leftSide) {
                (rowCount - 1) * slotCountPerRow
            } else {
                ((rowCount - 1) * slotCountPerRow + (slotCountPerRow - 1)).coerceAtMost(totalNeeded - 1)
            }
            val req = getSlotFocusRequester(targetIndex)
            try {
                req?.requestFocus()
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    Surface(
            color = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = modifier
                .testTag("dock_bar")
                .fillMaxWidth()
                .padding(bottom = bottomPaddingDp.dp)
                .then(if (includeNavigationBarPadding) Modifier.navigationBarsPadding() else Modifier)
        ) {
            Column(
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val showSwipeUpIndicator = settings?.showSwipeUpIndicator ?: true
                if (showSwipeUpIndicator) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.dock_swipe_up_open_drawer_cd),
                        tint = resolvedDockLabelColor.copy(alpha = 0.75f),
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .size(20.dp)
                    )
                }

            rowsList.forEachIndexed { rowIndex, rowSlots ->
                val isBottomRow = (rowIndex == rowCount - 1)
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    rowSlots.forEachIndexed { colIndex, slotContent ->
                        val slotIndex = (rowIndex * slotCountPerRow) + colIndex
                        val slotFocusRequester = getSlotFocusRequester(slotIndex)
                        val hasNotification = when (slotContent) {
                            is DockSlotContent.SingleShortcut -> enableNotificationIndicators && slotContent.shortcut is LauncherShortcut.App && notificationPackages.contains(slotContent.shortcut.packageName)
                            is DockSlotContent.Folder -> enableNotificationIndicators && slotContent.items.any { it is LauncherShortcut.App && notificationPackages.contains(it.packageName) }
                            is DockSlotContent.Empty -> false
                        }
                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier.weight(1f)
                        ) {
                            DockSlotContentItem(
                                slotIndex = slotIndex,
                                slotContent = slotContent,
                                settings = settings,
                                showAppNames = showAppNames,
                                iconScale = iconScale,
                                iconLabelFontSizeSp = iconLabelFontSizeSp,
                                enableLabelTextWrapping = enableLabelTextWrapping,
                                labelColor = resolvedDockLabelColor,
                                globalSat = globalSat,
                                globalHue = globalHue,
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
                                enableIconPressAnimation = enableIconPressAnimation,
                                animationSpeedMultiplier = animationSpeedMultiplier,
                                enableAnimations = enableAnimations,
                                hideEmptyDockIcon = settings?.hideEmptyDockIcon ?: false,
                                disableEmptyDockTap = settings?.disableEmptyDockTap ?: false,
                                hasNotification = hasNotification,
                                notificationIndicatorStyle = notificationIndicatorStyle,
                                notificationIndicatorColor = notificationIndicatorColor,
                                notificationDotSizePercent = notificationDotSizePercent,
                                enableNotificationDotPulseAnimation = enableNotificationDotPulseAnimation,
                                focusRequester = slotFocusRequester,
                                onDirectionalKey = { isUp, isDown, isLeft, isRight ->
                                    when {
                                        isDown && isBottomRow -> {
                                            val handled = onNavigateDownFromBottomRow?.invoke(colIndex, slotCountPerRow) ?: false
                                            if (!handled) {
                                                onOpenAppDrawer()
                                            }
                                            true
                                        }
                                        isDown && !isBottomRow -> {
                                            val target = slotIndex + slotCountPerRow
                                            if (target < totalNeeded) {
                                                try {
                                                    getSlotFocusRequester(target)?.requestFocus()
                                                } catch (_: Throwable) {}
                                            }
                                            true
                                        }
                                        isUp && rowIndex > 0 -> {
                                            val target = slotIndex - slotCountPerRow
                                            if (target >= 0) {
                                                try {
                                                    getSlotFocusRequester(target)?.requestFocus()
                                                } catch (_: Throwable) {}
                                            }
                                            true
                                        }
                                        isUp && rowIndex == 0 -> {
                                            // Top row of dock: consume key event so it does not reset dock focus
                                            true
                                        }
                                        isRight -> {
                                            if (colIndex < rowSlots.size - 1 && slotIndex + 1 < totalNeeded) {
                                                val target = slotIndex + 1
                                                try {
                                                    getSlotFocusRequester(target)?.requestFocus()
                                                } catch (_: Throwable) {}
                                            }
                                            // Right boundary reached or moved: consume key event to stay within dock
                                            true
                                        }
                                        isLeft -> {
                                            if (colIndex > 0 && slotIndex - 1 >= 0) {
                                                val target = slotIndex - 1
                                                try {
                                                    getSlotFocusRequester(target)?.requestFocus()
                                                } catch (_: Throwable) {}
                                            }
                                            // Left boundary reached or moved: consume key event to stay within dock
                                            true
                                        }
                                        else -> false
                                    }
                                },
                                onFolderBoundsChanged = onFolderBoundsChanged,
                                onShortcutClick = onShortcutClick,
                                onFolderClick = onFolderClick,
                                onSlotLongClick = onSlotLongClick,
                                onEmptySlotClick = onEmptySlotClick
                            )
                        }
                    }
                }
            }
        }
    }
}
