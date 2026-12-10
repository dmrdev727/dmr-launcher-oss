package com.example.ui.components.folder

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Positioning mode for the Open Folder popup window within the safe viewport.
 */
enum class FolderWindowLocation {
    ICON_CENTRED,
    LEFT,
    CENTRE,
    RIGHT;

    companion object {
        fun fromSetting(raw: String?): FolderWindowLocation {
            return when (raw?.trim()?.uppercase()) {
                "LEFT", "BOTTOM_LEFT" -> LEFT
                "CENTRE", "CENTER", "BOTTOM_CENTRE", "BOTTOM_CENTER" -> CENTRE
                "RIGHT", "BOTTOM_RIGHT" -> RIGHT
                else -> ICON_CENTRED
            }
        }
    }
}

/**
 * Computed sizing and icon scaling parameters for the open folder window.
 */
data class FolderWindowLayoutSpec(
    val effectiveColumns: Int,
    val cardWidthDp: Dp,
    val cardHorizontalPaddingDp: Dp,
    val gridHorizontalSpacingDp: Dp,
    val columnWidthDp: Dp,
    val effectiveIconBaseSizeDp: Dp,
    val maxGridHeightDp: Dp,
    val isShrunkToFitScreen: Boolean
)

/**
 * Computes the height in dp required to display [rowCount] whole rows of folder items cleanly
 * without slicing partially visible icons from the following row.
 */
fun calculateSingleFolderRowHeightDp(
    effectiveIconBaseSizeDp: Dp,
    iconScalePercent: Int,
    iconLabelFontSizeSp: Int,
    enableLabelTextWrapping: Boolean
): Dp {
    val iconScaleFactor = (iconScalePercent / 100f).coerceIn(0.5f, 1.5f)
    val scaledIconHeightDp = effectiveIconBaseSizeDp * iconScaleFactor
    val labelBoxHeightDp = if (enableLabelTextWrapping) {
        (iconLabelFontSizeSp * 2.8f).dp.coerceAtLeast(28.dp)
    } else {
        (iconLabelFontSizeSp * 1.5f).dp.coerceAtLeast(16.dp)
    }
    // AppIconView adds 4.dp top/bottom outer padding (8.dp) plus a 4.dp gap between icon and label
    return 8.dp + scaledIconHeightDp + 4.dp + labelBoxHeightDp
}

/**
 * Computes the open folder card width, per-column width, shrunk base icon size, and maximum
 * grid height so the window fits its contents cleanly while respecting safe viewport bounds
 * and any user-configured fixed visible row limit (1 to 7 rows).
 */
fun calculateFolderWindowLayout(
    itemCount: Int,
    configuredFolderColumns: Int,
    iconScalePercent: Int,
    iconLabelFontSizeSp: Int,
    availableWidthDp: Dp,
    availableHeightDp: Dp,
    actionButtonCount: Int,
    safetyMarginDp: Dp = 16.dp,
    enableLabelTextWrapping: Boolean = true,
    hasVisibleTitleBar: Boolean = true,
    folderWindowHeightMode: String = "ADAPTABLE",
    folderWindowMaxRows: Int = 3
): FolderWindowLayoutSpec {
    val clampedConfigCols = configuredFolderColumns.coerceIn(1, 10)
    val effectiveColumns = if (itemCount > 0) minOf(itemCount, clampedConfigCols) else 1

    val safeMaxWidthDp = (availableWidthDp - safetyMarginDp * 2).coerceAtLeast(120.dp)
    val safeMaxHeightDp = (availableHeightDp - safetyMarginDp * 2).coerceAtLeast(160.dp)
    // Reserve vertical space for top/bottom card padding plus optional title bar + spacer
    val headerReservedVerticalDp = if (hasVisibleTitleBar) 112.dp else 44.dp
    val screenMaxGridHeightDp = (safeMaxHeightDp - headerReservedVerticalDp).coerceAtLeast(80.dp)

    val iconScaleFactor = (iconScalePercent / 100f).coerceIn(0.5f, 1.5f)
    val baseScaledIconDp = 48.dp * iconScaleFactor
    val idealCellWidthDp = maxOf(
        baseScaledIconDp + 24.dp,
        (iconLabelFontSizeSp * 5.2f).dp,
        72.dp
    ).coerceAtMost(112.dp)

    val idealCardHorizontalPaddingDp = 16.dp
    val idealGridHorizontalSpacingDp = 12.dp

    val idealGridWidthDp = (idealCellWidthDp * effectiveColumns) +
        (idealGridHorizontalSpacingDp * (effectiveColumns - 1).coerceAtLeast(0))

    val headerMinWidthDp = when {
        !hasVisibleTitleBar -> 0.dp
        actionButtonCount <= 0 -> 56.dp + (idealCardHorizontalPaddingDp * 2)
        else -> {
            val clampedButtonCount = actionButtonCount.coerceIn(1, 3)
            (48.dp * clampedButtonCount) + 56.dp + (idealCardHorizontalPaddingDp * 2)
        }
    }
    val minCardWidthDp = 288.dp

    val desiredCardWidthDp = maxOf(
        idealGridWidthDp + (idealCardHorizontalPaddingDp * 2),
        headerMinWidthDp,
        minCardWidthDp
    )

    val isFixedRowsMode = folderWindowHeightMode.equals("FIXED_ROWS", ignoreCase = true)
    val clampedMaxRows = folderWindowMaxRows.coerceIn(1, 7)

    fun resolveMaxGridHeightDp(effectiveBaseIconDp: Dp): Dp {
        if (!isFixedRowsMode || itemCount <= 0) {
            return screenMaxGridHeightDp
        }
        val singleRowHeightDp = calculateSingleFolderRowHeightDp(
            effectiveIconBaseSizeDp = effectiveBaseIconDp,
            iconScalePercent = iconScalePercent,
            iconLabelFontSizeSp = iconLabelFontSizeSp,
            enableLabelTextWrapping = enableLabelTextWrapping
        )
        val gridVerticalSpacingDp = 16.dp * (clampedMaxRows - 1).coerceAtLeast(0)
        // Small 2.dp tolerance avoids subpixel clipping of the bottom row label while keeping the next row separated by 16.dp
        val fixedRowsHeightDp = (singleRowHeightDp * clampedMaxRows) + gridVerticalSpacingDp + 2.dp
        return minOf(fixedRowsHeightDp, screenMaxGridHeightDp)
    }

    return if (desiredCardWidthDp <= safeMaxWidthDp) {
        val innerWidthDp = (desiredCardWidthDp - idealCardHorizontalPaddingDp * 2).coerceAtLeast(48.dp)
        val totalSpacingDp = idealGridHorizontalSpacingDp * (effectiveColumns - 1).coerceAtLeast(0)
        val resolvedColWidthDp = ((innerWidthDp - totalSpacingDp) / effectiveColumns).coerceAtLeast(16.dp)
        val effectiveBaseIconDp = 48.dp
        FolderWindowLayoutSpec(
            effectiveColumns = effectiveColumns,
            cardWidthDp = desiredCardWidthDp,
            cardHorizontalPaddingDp = idealCardHorizontalPaddingDp,
            gridHorizontalSpacingDp = idealGridHorizontalSpacingDp,
            columnWidthDp = resolvedColWidthDp,
            effectiveIconBaseSizeDp = effectiveBaseIconDp,
            maxGridHeightDp = resolveMaxGridHeightDp(effectiveBaseIconDp),
            isShrunkToFitScreen = false
        )
    } else {
        val shrunkCardPaddingDp = if (effectiveColumns >= 6) 12.dp else idealCardHorizontalPaddingDp
        val shrunkSpacingDp = when {
            effectiveColumns >= 8 -> 4.dp
            effectiveColumns >= 5 -> 8.dp
            else -> idealGridHorizontalSpacingDp
        }
        val innerWidthDp = (safeMaxWidthDp - shrunkCardPaddingDp * 2).coerceAtLeast(48.dp)
        val totalSpacingDp = shrunkSpacingDp * (effectiveColumns - 1).coerceAtLeast(0)
        val equalColumnWidthDp = ((innerWidthDp - totalSpacingDp) / effectiveColumns).coerceAtLeast(16.dp)
        // AppIconView adds 4.dp total horizontal padding (2.dp per side) around the icon
        val maxRenderedIconDp = (equalColumnWidthDp - 4.dp).coerceAtLeast(12.dp)
        val effectiveBaseIconDp = minOf(48.dp, maxRenderedIconDp / iconScaleFactor)

        FolderWindowLayoutSpec(
            effectiveColumns = effectiveColumns,
            cardWidthDp = safeMaxWidthDp,
            cardHorizontalPaddingDp = shrunkCardPaddingDp,
            gridHorizontalSpacingDp = shrunkSpacingDp,
            columnWidthDp = equalColumnWidthDp,
            effectiveIconBaseSizeDp = effectiveBaseIconDp,
            maxGridHeightDp = resolveMaxGridHeightDp(effectiveBaseIconDp),
            isShrunkToFitScreen = true
        )
    }
}

/**
 * Computes the clamped top-left offset inside the safe container (including outer safety margins).
 * Supports icon-centred placement as well as bottom-anchored Left, Centre, and Right positions.
 */
fun calculateClampedFolderOffset(
    containerWidthPx: Int,
    containerHeightPx: Int,
    cardWidthPx: Int,
    cardHeightPx: Int,
    safetyMarginPx: Int,
    anchorCenterLocal: Offset?,
    locationSetting: String = "ICON_CENTRED"
): IntOffset {
    val minX = safetyMarginPx.coerceAtMost(((containerWidthPx - cardWidthPx) / 2).coerceAtLeast(0))
    val maxX = (containerWidthPx - safetyMarginPx - cardWidthPx).coerceAtLeast(minX)
    val minY = safetyMarginPx.coerceAtMost(((containerHeightPx - cardHeightPx) / 2).coerceAtLeast(0))
    val maxY = (containerHeightPx - safetyMarginPx - cardHeightPx).coerceAtLeast(minY)

    val location = FolderWindowLocation.fromSetting(locationSetting)
    val desiredX = when (location) {
        FolderWindowLocation.LEFT -> minX
        FolderWindowLocation.CENTRE -> (containerWidthPx - cardWidthPx) / 2
        FolderWindowLocation.RIGHT -> maxX
        FolderWindowLocation.ICON_CENTRED -> if (anchorCenterLocal != null) {
            (anchorCenterLocal.x - cardWidthPx / 2f).roundToInt()
        } else {
            (containerWidthPx - cardWidthPx) / 2
        }
    }
    val desiredY = when (location) {
        FolderWindowLocation.LEFT,
        FolderWindowLocation.CENTRE,
        FolderWindowLocation.RIGHT -> maxY
        FolderWindowLocation.ICON_CENTRED -> if (anchorCenterLocal != null) {
            (anchorCenterLocal.y - cardHeightPx / 2f).roundToInt()
        } else {
            (containerHeightPx - cardHeightPx) / 2
        }
    }

    return IntOffset(
        x = desiredX.coerceIn(minX, maxX),
        y = desiredY.coerceIn(minY, maxY)
    )
}

/**
 * Computes the scale TransformOrigin pointing at [anchorCenterLocal] relative to the placed card.
 */
fun calculateFolderScaleTransformOrigin(
    cardTopLeftPx: Offset,
    cardWidthPx: Float,
    cardHeightPx: Float,
    anchorCenterLocal: Offset?
): TransformOrigin {
    if (anchorCenterLocal == null || cardWidthPx <= 0f || cardHeightPx <= 0f) {
        return TransformOrigin.Center
    }
    val pivotX = ((anchorCenterLocal.x - cardTopLeftPx.x) / cardWidthPx).coerceIn(0f, 1f)
    val pivotY = ((anchorCenterLocal.y - cardTopLeftPx.y) / cardHeightPx).coerceIn(0f, 1f)
    return TransformOrigin(pivotX, pivotY)
}
