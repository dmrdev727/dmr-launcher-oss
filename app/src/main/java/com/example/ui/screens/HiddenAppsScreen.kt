package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.WebsiteShortcutEntity
import com.example.ui.components.AppIconView
import com.example.util.PinnedShortcutHelper

/**
 * Screen allowing users to manage and toggle hidden applications, pinned shortcuts, and website shortcuts in DMR Launcher.
 */
@Composable
fun HiddenAppsScreen(
    settings: LauncherSettings,
    allApps: List<LauncherShortcut.App>,
    websiteShortcuts: List<WebsiteShortcutEntity> = emptyList(),
    pinnedShortcuts: List<PinnedShortcutEntity> = emptyList(),
    onToggleHide: (packageName: String, hide: Boolean) -> Unit,
    onToggleHideWebShortcut: (webId: Long, hide: Boolean) -> Unit = { _, _ -> },
    onToggleHidePinnedShortcut: (id: Long, hide: Boolean) -> Unit = { _, _ -> },
    onResetAllAppShortcuts: (() -> Unit)? = null,
    onBackClick: () -> Unit
) {
    BackHandler {
        onBackClick()
    }

    val sortedApps = remember(allApps) {
        allApps.distinctBy { it.id }.sortedBy { it.label.lowercase() }
    }

    val sortedWebShortcuts = remember(websiteShortcuts) {
        websiteShortcuts.distinctBy { it.id }.sortedBy { it.title.lowercase() }
    }

    val sortedPinnedShortcuts = remember(pinnedShortcuts) {
        pinnedShortcuts.distinctBy { it.id }.sortedBy { it.label.lowercase() }
    }

    val totalHiddenCount = settings.hiddenAppPackages.size +
            settings.hiddenWebShortcutIds.size +
            pinnedShortcuts.count { it.isHidden }

    Column(
        modifier = Modifier
            .testTag("hidden_apps_screen")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.hidden_apps_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.hidden_apps_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (sortedApps.isEmpty() && sortedWebShortcuts.isEmpty()) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                Text(
                    text = stringResource(R.string.hidden_apps_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (settings.hiddenAppShortcutKeys.isNotEmpty() && onResetAllAppShortcuts != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            shape = LauncherUiShapes.getItemShape(settings.uiStyle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_hidden_app_shortcuts")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.context_menu_shortcuts_header),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = pluralStringResource(R.plurals.hidden_shortcuts_count, settings.hiddenAppShortcutKeys.size, settings.hiddenAppShortcutKeys.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = onResetAllAppShortcuts,
                                    modifier = Modifier.testTag("reset_all_hidden_shortcuts_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.context_menu_reset_shortcuts))
                                }
                            }
                        }
                    }
                }

                if (sortedApps.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.hidden_apps_section_applications),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                        )
                    }

                    itemsIndexed(sortedApps, key = { index, it -> "app_${index}_${it.id}" }) { _, app ->
                        val isHidden = settings.hiddenAppPackages.contains(app.id) ||
                            settings.hiddenAppPackages.contains(app.packageName)

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = LauncherUiShapes.getItemShape(settings.uiStyle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onToggleHide(app.id, !isHidden)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                AppIconView(
                                    shortcut = app,
                                    showLabel = false,
                                    iconSize = 40.dp,
                                    enableAdaptiveIcons = settings.enableAdaptiveIcons,
                                    adaptiveIconShape = settings.adaptiveIconShape,
                                    enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
                                    onClick = { onToggleHide(app.id, !isHidden) }
                                )

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(if (isHidden) R.string.hidden_status_hidden else R.string.hidden_status_visible),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isHidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Icon(
                                    imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = stringResource(if (isHidden) R.string.hidden_icon_desc_hidden else R.string.hidden_icon_desc_visible),
                                    tint = if (isHidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Switch(
                                    checked = isHidden,
                                    onCheckedChange = { checked ->
                                        onToggleHide(app.id, checked)
                                    }
                                )
                            }
                        }
                    }
                }

                if (sortedWebShortcuts.isNotEmpty()) {
                    item {
                        if (sortedApps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        Text(
                            text = stringResource(R.string.hidden_apps_section_websites),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                        )
                    }

                    itemsIndexed(sortedWebShortcuts, key = { index, it -> "web_${index}_${it.id}" }) { _, web ->
                        val isHidden = settings.hiddenWebShortcutIds.contains(web.id)
                        val webShortcutItem = remember(web) {
                            LauncherShortcut.WebShortcut(
                                id = "web_${web.id}",
                                label = web.title,
                                webId = web.id,
                                url = web.url,
                                iconColorHex = web.iconColorHex
                            )
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = LauncherUiShapes.getItemShape(settings.uiStyle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onToggleHideWebShortcut(web.id, !isHidden)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                AppIconView(
                                    shortcut = webShortcutItem,
                                    showLabel = false,
                                    iconSize = 40.dp,
                                    enableAdaptiveIcons = settings.enableAdaptiveIcons,
                                    adaptiveIconShape = settings.adaptiveIconShape,
                                    enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
                                    onClick = { onToggleHideWebShortcut(web.id, !isHidden) }
                                )

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = web.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(if (isHidden) R.string.hidden_status_hidden else R.string.hidden_status_visible),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isHidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Icon(
                                    imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = stringResource(if (isHidden) R.string.hidden_icon_desc_hidden else R.string.hidden_icon_desc_visible),
                                    tint = if (isHidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Switch(
                                    checked = isHidden,
                                    onCheckedChange = { checked ->
                                        onToggleHideWebShortcut(web.id, checked)
                                    }
                                )
                            }
                        }
                    }
                }

                if (sortedPinnedShortcuts.isNotEmpty()) {
                    item {
                        if (sortedApps.isNotEmpty() || sortedWebShortcuts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        Text(
                            text = stringResource(R.string.hidden_apps_section_pinned),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                        )
                    }

                    itemsIndexed(sortedPinnedShortcuts, key = { index, it -> "pinned_${index}_${it.id}" }) { _, shortcut ->
                        val isHidden = shortcut.isHidden
                        val pinnedItem = remember(shortcut) {
                            LauncherShortcut.Pinned(
                                id = "pinned_${shortcut.id}",
                                label = shortcut.label,
                                pinnedId = shortcut.id,
                                shortcutId = shortcut.shortcutId,
                                packageName = shortcut.packageName,
                                appName = shortcut.appName,
                                iconPath = shortcut.iconPath,
                                folderId = shortcut.folderId,
                                isHidden = shortcut.isHidden
                            )
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = LauncherUiShapes.getItemShape(settings.uiStyle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onToggleHidePinnedShortcut(shortcut.id, !isHidden)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                AppIconView(
                                    shortcut = pinnedItem,
                                    showLabel = false,
                                    iconSize = 40.dp,
                                    enableAdaptiveIcons = settings.enableAdaptiveIcons,
                                    adaptiveIconShape = settings.adaptiveIconShape,
                                    enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
                                    onClick = { onToggleHidePinnedShortcut(shortcut.id, !isHidden) }
                                )

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shortcut.label,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(if (isHidden) R.string.hidden_status_hidden else R.string.hidden_status_visible),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isHidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Icon(
                                    imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = stringResource(if (isHidden) R.string.hidden_icon_desc_hidden else R.string.hidden_icon_desc_visible),
                                    tint = if (isHidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Switch(
                                    checked = isHidden,
                                    onCheckedChange = { checked ->
                                        onToggleHidePinnedShortcut(shortcut.id, checked)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
