package com.example.ui.components.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView

/**
 * Standard item card displayed in the rearrange grid showing the app icon and left/right arrows.
 */
@Composable
fun FolderReorderItemCard(
    shortcut: LauncherShortcut,
    index: Int,
    totalItems: Int,
    settings: LauncherSettings?,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit
) {
    val iconScale = settings?.iconScalePercent ?: 100
    val iconLabelFontSizeSp = settings?.iconLabelFontSizeSp ?: 11
    val globalSat = settings?.iconSaturationPercent ?: 100
    val globalHue = settings?.iconHueShiftDegrees ?: 0f
    val isDeterrent = settings?.isLaunchDeterrentEnabled ?: true
    val deterrentSat = settings?.deterrentSaturationPercent ?: 50
    val enableColorFilter = settings?.enableGlobalIconColorFilter ?: false
    val filterRed = settings?.iconColorFilterRedPercent ?: 100
    val filterGreen = settings?.iconColorFilterGreenPercent ?: 100
    val filterBlue = settings?.iconColorFilterBluePercent ?: 100
    val enableAdaptiveIcons = settings?.enableAdaptiveIcons ?: true
    val adaptiveIconShape = settings?.adaptiveIconShape ?: "System"
    val enableThemedAdaptiveIcons = settings?.enableThemedAdaptiveIcons ?: false

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .testTag("folder_reorder_card_$index")
            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Icon preview (no label)
            AppIconView(
                shortcut = shortcut,
                showLabel = false,
                iconSize = 44.dp,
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
                adaptiveIconShape = adaptiveIconShape,
                enableThemedAdaptiveIcons = enableThemedAdaptiveIcons
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Accessible quick step controls (move left/right)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMoveEarlier,
                    enabled = index > 0,
                    modifier = Modifier
                        .size(24.dp)
                        .testTag("folder_reorder_move_earlier_$index")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.rearrange_folder_move_earlier_cd),
                        tint = if (index > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onMoveLater,
                    enabled = index < totalItems - 1,
                    modifier = Modifier
                        .size(24.dp)
                        .testTag("folder_reorder_move_later_$index")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.rearrange_folder_move_later_cd),
                        tint = if (index < totalItems - 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Placeholder box indicating the drop location gap while dragging.
 */
@Composable
fun FolderReorderDropPlaceholder(
    cardHeight: Float
) {
    val density = LocalDensity.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(
                if (cardHeight > 0f) with(density) { cardHeight.toDp() }
                else 84.dp
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(4.dp)
    ) {
        Text(
            text = stringResource(R.string.rearrange_folder_drop_here),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * Floating drag overlay tracking the pointer position.
 */
@Composable
fun FolderFloatingDragOverlay(
    item: LauncherShortcut,
    dragCardSize: Size,
    dragOffset: Offset,
    settings: LauncherSettings?
) {
    val density = LocalDensity.current
    val iconScale = settings?.iconScalePercent ?: 100
    val iconLabelFontSizeSp = settings?.iconLabelFontSizeSp ?: 11
    val globalSat = settings?.iconSaturationPercent ?: 100
    val globalHue = settings?.iconHueShiftDegrees ?: 0f
    val isDeterrent = settings?.isLaunchDeterrentEnabled ?: true
    val deterrentSat = settings?.deterrentSaturationPercent ?: 50
    val enableColorFilter = settings?.enableGlobalIconColorFilter ?: false
    val filterRed = settings?.iconColorFilterRedPercent ?: 100
    val filterGreen = settings?.iconColorFilterGreenPercent ?: 100
    val filterBlue = settings?.iconColorFilterBluePercent ?: 100
    val enableAdaptiveIcons = settings?.enableAdaptiveIcons ?: true
    val adaptiveIconShape = settings?.adaptiveIconShape ?: "System"
    val enableThemedAdaptiveIcons = settings?.enableThemedAdaptiveIcons ?: false

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .zIndex(999f)
            .size(
                width = with(density) { dragCardSize.width.toDp() },
                height = with(density) { dragCardSize.height.toDp() }
            )
            .graphicsLayer {
                translationX = dragOffset.x
                translationY = dragOffset.y
            }
            .shadow(elevation = 16.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        AppIconView(
            shortcut = item,
            showLabel = false,
            iconSize = 44.dp,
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
            adaptiveIconShape = adaptiveIconShape,
            enableThemedAdaptiveIcons = enableThemedAdaptiveIcons
        )
    }
}
