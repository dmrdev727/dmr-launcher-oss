package com.example.ui.screens.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.components.getAdaptiveIconShape
import com.example.ui.viewmodel.AppActivitySearchItem
import com.example.util.DynamicAppShortcut
import com.example.util.NavigationKeyHelper

/**
 * Row item for a matched installed app or web shortcut.
 * Ensures the icon faithfully respects the user's chosen Icon Shape, saturation, and colour filters.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchMatchedShortcutRow(
    shortcut: LauncherShortcut,
    settings: LauncherSettings = LauncherSettings(),
    focusRequester: FocusRequester? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean) -> Boolean)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = LauncherUiShapes.getItemShape(settings.uiStyle)
    val focusMod = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(focusMod)
            .onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectAction(event)) {
                    onClick()
                    true
                } else if (NavigationKeyHelper.isContextOrMenuAction(event)) {
                    onLongClick()
                    true
                } else {
                    val isUp = NavigationKeyHelper.isDirectionUp(event)
                    val isDown = NavigationKeyHelper.isDirectionDown(event)
                    if (isUp || isDown) {
                        onDirectionalKey?.invoke(isUp, isDown) ?: false
                    } else {
                        false
                    }
                }
            }
            .accessibleFocusBorder(shape = shape, isFocused = isFocused, highlightBackground = true)
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconView(
            shortcut = shortcut,
            showLabel = false,
            iconSize = 36.dp,
            enableAdaptiveIcons = settings.enableAdaptiveIcons,
            enableLegacyAdaptiveIcons = settings.enableLegacyAdaptiveIcons,
            adaptiveIconShape = settings.adaptiveIconShape,
            enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
            globalSaturationPercent = settings.iconSaturationPercent,
            globalHueShiftDegrees = settings.iconHueShiftDegrees,
            enableGlobalColorFilter = settings.enableGlobalIconColorFilter,
            iconColorFilterRedPercent = settings.iconColorFilterRedPercent,
            iconColorFilterGreenPercent = settings.iconColorFilterGreenPercent,
            iconColorFilterBluePercent = settings.iconColorFilterBluePercent,
            enablePressAnimation = settings.enableIconPressAnimation,
            enableAnimations = settings.enableAnimations,
            animationSpeedMultiplier = settings.animationSpeedMultiplier
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shortcut.label,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (shortcut is LauncherShortcut.WebShortcut) {
                Text(
                    text = shortcut.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Row item for a matched deep app activity or sub-screen.
 * Follows the user's selected Icon Shape setting rather than hardcoding a circle.
 */
@Composable
fun SearchMatchedActivityRow(
    activity: AppActivitySearchItem,
    settings: LauncherSettings = LauncherSettings(),
    focusRequester: FocusRequester? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean) -> Boolean)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconShape = remember(settings.adaptiveIconShape, settings.enableAdaptiveIcons) {
        getAdaptiveIconShape(settings.adaptiveIconShape, settings.enableAdaptiveIcons)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = LauncherUiShapes.getItemShape(settings.uiStyle)
    val focusMod = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(focusMod)
            .onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectAction(event)) {
                    onClick()
                    true
                } else {
                    val isUp = NavigationKeyHelper.isDirectionUp(event)
                    val isDown = NavigationKeyHelper.isDirectionDown(event)
                    if (isUp || isDown) {
                        onDirectionalKey?.invoke(isUp, isDown) ?: false
                    } else {
                        false
                    }
                }
            }
            .accessibleFocusBorder(shape = shape, isFocused = isFocused, highlightBackground = true)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val context = LocalContext.current
        val actBitmap = remember(activity.packageName, activity.className) {
            getOrRenderActivityIcon(context, activity.packageName, activity.className)
        }
        if (actBitmap != null) {
            Image(
                bitmap = actBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(iconShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(iconShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.label,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val compId = LauncherShortcut.appComponentId(activity.packageName, activity.className)
            val displayAppName = (settings.customAppLabels[compId] ?: settings.customAppLabels[activity.packageName])
                ?.takeIf { it.isNotBlank() }
                ?: activity.appName
            Text(
                text = displayAppName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Row item for a matched dynamic or manifest App Shortcut (e.g., "Scan QR code", "Compose email", "New tab").
 * Renders the shortcut's icon bitmap, short label, parent application name, and shortcut indicator badge.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchMatchedAppShortcutRow(
    shortcut: DynamicAppShortcut,
    settings: LauncherSettings = LauncherSettings(),
    focusRequester: FocusRequester? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean) -> Boolean)? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val iconShape = remember(settings.adaptiveIconShape, settings.enableAdaptiveIcons) {
        getAdaptiveIconShape(settings.adaptiveIconShape, settings.enableAdaptiveIcons)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = LauncherUiShapes.getItemShape(settings.uiStyle)
    val focusMod = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier

    Row(
            modifier = modifier
                .fillMaxWidth()
                .then(focusMod)
                .onPreviewKeyEvent { event ->
                    if (NavigationKeyHelper.isSelectAction(event)) {
                        onClick()
                        true
                    } else if (NavigationKeyHelper.isContextOrMenuAction(event)) {
                        onLongClick?.invoke()
                        true
                    } else {
                        val isUp = NavigationKeyHelper.isDirectionUp(event)
                        val isDown = NavigationKeyHelper.isDirectionDown(event)
                        if (isUp || isDown) {
                            onDirectionalKey?.invoke(isUp, isDown) ?: false
                        } else {
                            false
                        }
                    }
                }
                .accessibleFocusBorder(shape = shape, isFocused = isFocused, highlightBackground = true)
                .clip(shape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconBitmap = shortcut.iconBitmap
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(iconShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(iconShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Launch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.shortLabel,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val displayAppName = settings.customAppLabels[shortcut.packageName]?.takeIf { it.isNotBlank() }
                    ?: shortcut.appName
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (displayAppName.isNotBlank()) displayAppName else stringResource(R.string.search_history_app_shortcut),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.search_matched_shortcut_tag),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
        }
}
