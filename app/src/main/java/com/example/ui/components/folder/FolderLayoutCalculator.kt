package com.example.ui.components.folder

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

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
 * Computes the open folder card width, per-column width, and shrunk base icon size
 * so the window fits its contents cleanly while respecting safe viewport bounds.
 */
fun calculateFolderWindowLayout(
    itemCount: Int,
    configuredFolderColumns: Int,
    iconScalePercent: Int,
    iconLabelFontSizeSp: Int,
    availableWidthDp: Dp,
    availableHeightDp: Dp,
    actionButtonCount: Int,
    safetyMarginDp: Dp = 16.dp
): FolderWindowLayoutSpec {
    val clampedConfigCols = configuredFolderColumns.coerceIn(1, 10)
    val effectiveColumns = if (itemCount > 0) minOf(itemCount, clampedConfigCols) else 1

    val safeMaxWidthDp = (availableWidthDp - safetyMarginDp * 2).coerceAtLeast(120.dp)
    val safeMaxHeightDp = (availableHeightDp - safetyMarginDp * 2).coerceAtLeast(160.dp)
    // Reserve vertical space for top/bottom card padding + header row + spacer
    val maxGridHeightDp = (safeMaxHeightDp - 112.dp).coerceAtLeast(80.dp)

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

    val clampedButtonCount = actionButtonCount.coerceIn(1, 3)
    val headerMinWidthDp = (48.dp * clampedButtonCount) + 56.dp + (idealCardHorizontalPaddingDp * 2)
    val minCardWidthDp = 288.dp

    val desiredCardWidthDp = maxOf(
        idealGridWidthDp + (idealCardHorizontalPaddingDp * 2),
        headerMinWidthDp,
        minCardWidthDp
    )

    return if (desiredCardWidthDp <= safeMaxWidthDp) {
        val innerWidthDp = (desiredCardWidthDp - idealCardHorizontalPaddingDp * 2).coerceAtLeast(48.dp)
        val totalSpacingDp = idealGridHorizontalSpacingDp * (effectiveColumns - 1).coerceAtLeast(0)
        val resolvedColWidthDp = ((innerWidthDp - totalSpacingDp) / effectiveColumns).coerceAtLeast(16.dp)
        FolderWindowLayoutSpec(
            effectiveColumns = effectiveColumns,
            cardWidthDp = desiredCardWidthDp,
            cardHorizontalPaddingDp = idealCardHorizontalPaddingDp,
            gridHorizontalSpacingDp = idealGridHorizontalSpacingDp,
            columnWidthDp = resolvedColWidthDp,
            effectiveIconBaseSizeDp = 48.dp,
            maxGridHeightDp = maxGridHeightDp,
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
            maxGridHeightDp = maxGridHeightDp,
            isShrunkToFitScreen = true
        )
    }
}

/**
 * Computes the clamped top-left offset inside the safe container (including outer safety margins)
 * so the folder window centres on [anchorCenterLocal] whenever available.
 */
fun calculateClampedFolderOffset(
    containerWidthPx: Int,
    containerHeightPx: Int,
    cardWidthPx: Int,
    cardHeightPx: Int,
    safetyMarginPx: Int,
    anchorCenterLocal: Offset?
): IntOffset {
    val minX = safetyMarginPx.coerceAtMost(((containerWidthPx - cardWidthPx) / 2).coerceAtLeast(0))
    val maxX = (containerWidthPx - safetyMarginPx - cardWidthPx).coerceAtLeast(minX)
    val minY = safetyMarginPx.coerceAtMost(((containerHeightPx - cardHeightPx) / 2).coerceAtLeast(0))
    val maxY = (containerHeightPx - safetyMarginPx - cardHeightPx).coerceAtLeast(minY)

    val desiredX = if (anchorCenterLocal != null) {
        (anchorCenterLocal.x - cardWidthPx / 2f).roundToInt()
    } else {
        (containerWidthPx - cardWidthPx) / 2
    }
    val desiredY = if (anchorCenterLocal != null) {
        (anchorCenterLocal.y - cardHeightPx / 2f).roundToInt()
    } else {
        (containerHeightPx - cardHeightPx) / 2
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
