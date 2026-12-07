package com.example.ui.screens.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.SearchHistoryItem
import com.example.ui.components.AppIconView
import com.example.ui.components.accessibleFocusBorder
import com.example.util.NavigationKeyHelper
import com.example.ui.components.getAdaptiveIconShape
import com.example.ui.viewmodel.AppActivitySearchItem
import com.example.util.WebSearchHelper
import androidx.compose.foundation.ExperimentalFoundationApi

/**
 * Returns a unique key for Compose LazyColumn items from a SearchHistoryItem.
 */
fun getSearchHistoryItemKey(item: SearchHistoryItem): String = when (item) {
    is SearchHistoryItem.AppItem -> "hist_app_${item.packageName}_${item.className}"
    is SearchHistoryItem.WebItem -> "hist_web_${item.url}_${item.webId}"
    is SearchHistoryItem.SearchQueryItem -> "hist_query_${item.query}"
    is SearchHistoryItem.SettingItem -> "hist_setting_${item.actionIntent}_${item.title}"
    is SearchHistoryItem.ActivityItem -> "hist_activity_${item.packageName}_${item.className}"
    is SearchHistoryItem.AppShortcutItem -> "hist_shortcut_${item.packageName}_${item.shortcutId}"
}

/**
 * Renders a single row in the Search History section of SearchScreen.
 * Accurately adapts all app and action icons to the selected Icon Shape setting.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchHistoryRowItem(
    item: SearchHistoryItem,
    allShortcuts: List<LauncherShortcut>,
    allAppActivities: List<AppActivitySearchItem>,
    settings: LauncherSettings = LauncherSettings(),
    focusRequester: FocusRequester? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean) -> Boolean)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemove: () -> Unit,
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
        when (item) {
            is SearchHistoryItem.AppItem -> {
                val app = allShortcuts.find {
                    it is LauncherShortcut.App &&
                        it.packageName == item.packageName &&
                        (item.className.isBlank() || it.className == item.className)
                } ?: allShortcuts.find { it is LauncherShortcut.App && it.packageName == item.packageName }
                if (app != null) {
                    AppIconView(
                        shortcut = app,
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
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(iconShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            is SearchHistoryItem.WebItem -> {
                val web = allShortcuts.find { it is LauncherShortcut.WebShortcut && (it.webId == item.webId || it.url == item.url) }
                if (web != null) {
                    AppIconView(
                        shortcut = web,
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
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(iconShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            is SearchHistoryItem.SearchQueryItem -> {
                val isUrl = WebSearchHelper.isDirectUrl(item.query)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(iconShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isUrl) Icons.Default.OpenInBrowser else Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            is SearchHistoryItem.SettingItem -> {
                val catItem = DMR_LAUNCHER_SETTINGS_CATALOG.find { it.destinationKey == item.actionIntent || it.title == item.title }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(iconShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        catItem?.iconVector ?: Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            is SearchHistoryItem.ActivityItem -> {
                val context = LocalContext.current
                val bmp = remember(item.packageName, item.className) {
                    getOrRenderActivityIcon(context, item.packageName, item.className)
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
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
                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            is SearchHistoryItem.AppShortcutItem -> {
                val directPinned = allShortcuts.find { it is LauncherShortcut.Pinned && it.packageName == item.packageName && it.shortcutId == item.shortcutId }
                val parentApp = directPinned ?: allShortcuts.find { it is LauncherShortcut.App && it.packageName == item.packageName }
                if (parentApp != null) {
                    AppIconView(
                        shortcut = parentApp,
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
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(iconShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val catalogMatch = if (item is SearchHistoryItem.SettingItem) {
                DMR_LAUNCHER_SETTINGS_CATALOG.find { it.destinationKey == item.actionIntent || it.title == item.title }
            } else {
                null
            }
            val liveAppLabelForPkg: (String, String, String) -> String = { pkg, cls, fallback ->
                val liveApp = allShortcuts.find {
                    it is LauncherShortcut.App &&
                        it.packageName == pkg &&
                        (cls.isBlank() || it.className == cls)
                } ?: allShortcuts.find { it is LauncherShortcut.App && it.packageName == pkg }
                val compId = LauncherShortcut.appComponentId(pkg, cls)
                (settings.customAppLabels[compId] ?: settings.customAppLabels[pkg])
                    ?.takeIf { it.isNotBlank() }
                    ?: liveApp?.label
                    ?: fallback
            }
            val title = when (item) {
                is SearchHistoryItem.AppItem -> liveAppLabelForPkg(item.packageName, item.className, item.label)
                is SearchHistoryItem.WebItem -> item.title
                is SearchHistoryItem.SearchQueryItem -> item.query
                is SearchHistoryItem.SettingItem -> catalogMatch?.titleResId?.let { stringResource(it) } ?: item.title
                is SearchHistoryItem.ActivityItem -> item.label
                is SearchHistoryItem.AppShortcutItem -> item.label
            }
            val subtitle = when (item) {
                is SearchHistoryItem.AppItem -> stringResource(R.string.dock_item_type_app)
                is SearchHistoryItem.WebItem -> item.url
                is SearchHistoryItem.SearchQueryItem -> if (WebSearchHelper.isDirectUrl(item.query)) {
                    stringResource(R.string.search_history_direct_url)
                } else {
                    stringResource(R.string.search_history_web_search)
                }
                is SearchHistoryItem.SettingItem -> catalogMatch?.descriptionResId?.let { stringResource(it) } ?: item.description
                is SearchHistoryItem.ActivityItem -> liveAppLabelForPkg(item.packageName, item.className, item.appName)
                is SearchHistoryItem.AppShortcutItem -> {
                    val resolvedAppName = liveAppLabelForPkg(item.packageName, "", item.appName)
                    if (resolvedAppName.isNotBlank()) resolvedAppName else stringResource(R.string.search_history_app_shortcut)
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val removeInteraction = remember { MutableInteractionSource() }
        val isRemoveFocused by removeInteraction.collectIsFocusedAsState()
        IconButton(
            onClick = onRemove,
            interactionSource = removeInteraction,
            modifier = Modifier
                .size(32.dp)
                .onPreviewKeyEvent { event ->
                    if (NavigationKeyHelper.isSelectAction(event)) {
                        onRemove()
                        true
                    } else false
                }
                .accessibleFocusBorder(shape = CircleShape, isFocused = isRemoveFocused)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = stringResource(R.string.search_history_remove_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
