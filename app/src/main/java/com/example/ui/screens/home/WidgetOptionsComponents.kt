package com.example.ui.screens.home

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.WidgetLayoutMode
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.theme.LauncherUiShapes
import com.example.util.NavigationKeyHelper

/**
 * Shared modular components for the dedicated Widget Configuration settings screen:
 * - Visual 6-mode Widget Layout Picker with wireframe previews
 * - Swipe Gesture Isolation toggle card (automatically locked ON for Carousel)
 * - Managed Widgets ordered list with slot badges, configure, move up/down, and remove
 */

@Composable
fun widgetLayoutDisplayName(mode: WidgetLayoutMode): String = when (mode) {
    WidgetLayoutMode.SINGLE -> stringResource(R.string.widget_layout_single)
    WidgetLayoutMode.CAROUSEL -> stringResource(R.string.widget_layout_carousel)
    WidgetLayoutMode.STACKED -> stringResource(R.string.widget_layout_stacked)
    WidgetLayoutMode.SIDE_BY_SIDE -> stringResource(R.string.widget_layout_side_by_side)
    WidgetLayoutMode.GRID_2X2 -> stringResource(R.string.widget_layout_grid_2x2)
    WidgetLayoutMode.GRID_1_PLUS_2 -> stringResource(R.string.widget_layout_grid_1_plus_2)
}

@Composable
fun widgetLayoutDescription(mode: WidgetLayoutMode): String = when (mode) {
    WidgetLayoutMode.SINGLE -> stringResource(R.string.widget_layout_desc_single)
    WidgetLayoutMode.CAROUSEL -> stringResource(R.string.widget_layout_desc_carousel)
    WidgetLayoutMode.STACKED -> stringResource(R.string.widget_layout_desc_stacked)
    WidgetLayoutMode.SIDE_BY_SIDE -> stringResource(R.string.widget_layout_desc_side_by_side)
    WidgetLayoutMode.GRID_2X2 -> stringResource(R.string.widget_layout_desc_grid_2x2)
    WidgetLayoutMode.GRID_1_PLUS_2 -> stringResource(R.string.widget_layout_desc_grid_1_plus_2)
}

fun widgetSlotBadgeLabel(context: Context, mode: WidgetLayoutMode, index: Int): String {
    if (index >= mode.maxVisibleSlots) {
        return context.getString(R.string.widget_slot_hidden_in_layout)
    }
    return when (mode) {
        WidgetLayoutMode.SINGLE -> context.getString(R.string.widget_slot_numbered, index + 1)
        WidgetLayoutMode.CAROUSEL -> context.getString(R.string.widget_slot_carousel_page, index + 1)
        WidgetLayoutMode.STACKED -> context.getString(R.string.widget_slot_numbered, index + 1)
        WidgetLayoutMode.SIDE_BY_SIDE -> if (index == 0) {
            context.getString(R.string.widget_slot_left)
        } else {
            context.getString(R.string.widget_slot_right)
        }
        WidgetLayoutMode.GRID_2X2 -> when (index) {
            0 -> context.getString(R.string.widget_slot_top_left)
            1 -> context.getString(R.string.widget_slot_top_right)
            2 -> context.getString(R.string.widget_slot_bottom_left)
            else -> context.getString(R.string.widget_slot_bottom_right)
        }
        WidgetLayoutMode.GRID_1_PLUS_2 -> when (index) {
            0 -> context.getString(R.string.widget_slot_primary_top)
            1 -> context.getString(R.string.widget_slot_bottom_left)
            else -> context.getString(R.string.widget_slot_bottom_right)
        }
    }
}

@Composable
fun WidgetLayoutPickerSection(
    selectedMode: WidgetLayoutMode,
    uiStyle: String,
    onSelectMode: (WidgetLayoutMode) -> Unit
) {
    Text(
        text = stringResource(R.string.widget_layout_section_label),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(6.dp))

    val rows = remember { WidgetLayoutMode.entries.chunked(3) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowModes ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowModes.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val label = widgetLayoutDisplayName(mode)
                    val containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                    val borderStroke = if (isSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }

                    val itemShape = LauncherUiShapes.getItemShape(uiStyle)
                    val modeInteraction = remember { MutableInteractionSource() }
                    val isModeFocused by modeInteraction.collectIsFocusedAsState()

                    Surface(
                        shape = itemShape,
                        color = containerColor,
                        border = borderStroke,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .accessibleFocusBorder(
                                shape = itemShape,
                                isFocused = isModeFocused,
                                highlightBackground = true
                            )
                            .onPreviewKeyEvent { event ->
                                if (NavigationKeyHelper.isSelectKey(event)) {
                                    if (event.type == KeyEventType.KeyDown) {
                                        onSelectMode(mode)
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                            }
                            .clickable(
                                interactionSource = modeInteraction,
                                indication = null,
                                onClick = { onSelectMode(mode) }
                            )
                            .testTag("widget_layout_option_${mode.key}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            WidgetLayoutWireframe(
                                mode = mode,
                                tintColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = widgetLayoutDescription(selectedMode),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun WidgetLayoutWireframe(
    mode: WidgetLayoutMode,
    tintColor: Color
) {
    val blockColor = tintColor.copy(alpha = 0.85f)
    val mutedBlock = tintColor.copy(alpha = 0.45f)
    val blockShape = RoundedCornerShape(3.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(42.dp)
            .height(28.dp)
    ) {
        when (mode) {
            WidgetLayoutMode.SINGLE -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(blockShape)
                        .background(blockColor)
                )
            }
            WidgetLayoutMode.CAROUSEL -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(blockShape)
                                .background(mutedBlock)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(18.dp)
                                .clip(blockShape)
                                .background(blockColor)
                        )
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(blockShape)
                                .background(mutedBlock)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .size(width = 8.dp, height = 3.dp)
                                .clip(CircleShape)
                                .background(blockColor)
                        )
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(mutedBlock)
                        )
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(mutedBlock)
                        )
                    }
                }
            }
            WidgetLayoutMode.STACKED -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(blockShape)
                            .background(blockColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(blockShape)
                            .background(blockColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(blockShape)
                            .background(mutedBlock)
                    )
                }
            }
            WidgetLayoutMode.SIDE_BY_SIDE -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(blockShape)
                            .background(blockColor)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(blockShape)
                            .background(blockColor)
                    )
                }
            }
            WidgetLayoutMode.GRID_2X2 -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(11.dp)
                                .clip(blockShape)
                                .background(blockColor)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(11.dp)
                                .clip(blockShape)
                                .background(blockColor)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(11.dp)
                                .clip(blockShape)
                                .background(blockColor)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(11.dp)
                                .clip(blockShape)
                                .background(blockColor)
                        )
                    }
                }
            }
            WidgetLayoutMode.GRID_1_PLUS_2 -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(13.dp)
                            .clip(blockShape)
                            .background(blockColor)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(blockShape)
                                .background(blockColor)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(blockShape)
                                .background(blockColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WidgetSwipeIsolationCard(
    checked: Boolean,
    lockedByCarousel: Boolean,
    uiStyle: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val cardShape = LauncherUiShapes.getItemShape(uiStyle)
    val cardInteraction = remember { MutableInteractionSource() }
    val isCardFocused by cardInteraction.collectIsFocusedAsState()

    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .accessibleFocusBorder(
                shape = cardShape,
                isFocused = isCardFocused,
                highlightBackground = true
            )
            .onPreviewKeyEvent { event ->
                if (!lockedByCarousel && NavigationKeyHelper.isSelectKey(event)) {
                    if (event.type == KeyEventType.KeyDown) {
                        onCheckedChange(!checked)
                    }
                    true
                } else {
                    false
                }
            }
            .clickable(
                enabled = !lockedByCarousel,
                interactionSource = cardInteraction,
                indication = null
            ) {
                onCheckedChange(!checked)
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.widget_disable_swipes_title),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (lockedByCarousel) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.widget_disable_swipes_locked_carousel),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (lockedByCarousel) {
                        stringResource(R.string.widget_disable_swipes_locked_carousel)
                    } else {
                        stringResource(R.string.widget_disable_swipes_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = checked,
                enabled = !lockedByCarousel,
                onCheckedChange = { newVal ->
                    if (!lockedByCarousel) {
                        onCheckedChange(newVal)
                    }
                },
                modifier = Modifier.testTag("widget_disable_swipes_switch")
            )
        }
    }
}

/**
 * Accessible toggle card allowing the user to hide the dot page indicator row beneath the
 * Carousel widget layout, supporting touch, screen readers, and keyboard/controller navigation.
 */
@Composable
fun WidgetCarouselIndicatorCard(
    checked: Boolean,
    uiStyle: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val cardShape = LauncherUiShapes.getItemShape(uiStyle)
    val cardInteraction = remember { MutableInteractionSource() }
    val isCardFocused by cardInteraction.collectIsFocusedAsState()

    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .accessibleFocusBorder(
                shape = cardShape,
                isFocused = isCardFocused,
                highlightBackground = true
            )
            .onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectKey(event)) {
                    if (event.type == KeyEventType.KeyDown) {
                        onCheckedChange(!checked)
                    }
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = cardInteraction,
                indication = null
            ) {
                onCheckedChange(!checked)
            }
            .testTag("widget_hide_carousel_indicator_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.widget_hide_carousel_indicator_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.widget_hide_carousel_indicator_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("widget_hide_carousel_indicator_switch")
            )
        }
    }
}

@Composable
fun ManagedWidgetsSection(
    widgetIds: List<Int>,
    layoutMode: WidgetLayoutMode,
    uiStyle: String,
    appWidgetManager: AppWidgetManager,
    onAddWidget: () -> Unit,
    onConfigureSlot: (widgetId: Int, info: AppWidgetProviderInfo) -> Unit,
    onMoveSlot: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveSlot: (Int) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    Column(modifier = Modifier.testTag("widget_manage_section")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.widget_manage_section_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FilledTonalButton(
                onClick = onAddWidget,
                enabled = widgetIds.size < layoutMode.maxManagedWidgets,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("widget_add_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.widget_add_another),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (widgetIds.isEmpty()) {
            Card(
                shape = LauncherUiShapes.getItemShape(uiStyle),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.widget_none_added_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                widgetIds.forEachIndexed { index, widgetId ->
                    val info = remember(widgetId) {
                        try {
                            appWidgetManager.getAppWidgetInfo(widgetId)
                        } catch (_: Exception) {
                            null
                        }
                    }
                    val widgetLabel = remember(info, context, resources) {
                        try {
                            info?.loadLabel(context.packageManager)
                        } catch (_: Exception) {
                            null
                        } ?: resources.getString(R.string.widget_default_label)
                    }
                    val appLabel = remember(info, context) {
                        info?.provider?.packageName?.let { pkg ->
                            try {
                                val pm = context.packageManager
                                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                            } catch (_: Exception) {
                                pkg
                            }
                        }
                    }
                    val slotBadge = widgetSlotBadgeLabel(context, layoutMode, index)
                    val isVisibleInLayout = index < layoutMode.maxVisibleSlots
                    val subtitleText = remember(slotBadge, appLabel, widgetLabel) {
                        if (!appLabel.isNullOrBlank() && appLabel != widgetLabel) {
                            "$slotBadge • $appLabel"
                        } else {
                            slotBadge
                        }
                    }

                    Card(
                        shape = LauncherUiShapes.getItemShape(uiStyle),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                alpha = if (isVisibleInLayout) 0.55f else 0.3f
                            )
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_managed_item_$index")
                    ) {
                        // Single compact row: Title + Subtitle on left; Configure, Up, Down, Delete on right
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp)
                            ) {
                                Text(
                                    text = widgetLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isVisibleInLayout) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (info?.configure != null) {
                                    IconButton(
                                        onClick = { onConfigureSlot(widgetId, info) },
                                        modifier = Modifier.testTag("widget_configure_slot_$index")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = stringResource(R.string.widget_configure),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                if (widgetIds.size > 1) {
                                    IconButton(
                                        onClick = { onMoveSlot(index, index - 1) },
                                        enabled = index > 0,
                                        modifier = Modifier.testTag("widget_move_up_$index")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = stringResource(R.string.widget_move_up_cd),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveSlot(index, index + 1) },
                                        enabled = index < widgetIds.lastIndex,
                                        modifier = Modifier.testTag("widget_move_down_$index")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = stringResource(R.string.widget_move_down_cd),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onRemoveSlot(index) },
                                    modifier = Modifier.testTag("widget_remove_slot_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.widget_remove),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
