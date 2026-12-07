package com.example.ui.screens.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.util.AppShortcutHelper

@Composable
fun HomeScreenContextMenu(
    settings: LauncherSettings,
    selectedDockSlotIndex: Int?,
    selectedDockContent: DockSlotContent?,
    onDismiss: () -> Unit,
    onOpenFolder: (DockSlotContent.Folder) -> Unit,
    onRenameFolderRequest: (DockSlotContent.Folder) -> Unit,
    onAddAppsToFolderRequest: (DockSlotContent.Folder) -> Unit,
    onRearrangeFolderRequest: (DockSlotContent.Folder) -> Unit,
    onConfirmDockRemovalRequest: (slotIndex: Int, itemName: String) -> Unit,
    onCreateFolderAtSlotRequest: (slotIndex: Int) -> Unit,
    onAddShortcutToSlotRequest: (slotIndex: Int) -> Unit,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenWidgetConfiguration: () -> Unit = {},
    onRenamePinnedShortcutRequest: ((LauncherShortcut.Pinned) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
                shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (selectedDockSlotIndex != null) stringResource(R.string.context_menu_dock_options) else stringResource(R.string.context_menu_home_options),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("dock_context_menu_title")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val currentSlot = selectedDockContent
                    val slotIdx = selectedDockSlotIndex

                    if (slotIdx != null && currentSlot != null) {
                        when (currentSlot) {
                            is DockSlotContent.Folder -> {
                                ContextOptionItem(
                                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                                    title = stringResource(R.string.context_menu_open_folder),
                                    modifier = Modifier.testTag("dock_menu_open_folder"),
                                    onClick = {
                                        onDismiss()
                                        onOpenFolder(currentSlot)
                                    }
                                )
                                ContextOptionItem(
                                    icon = Icons.Default.Edit,
                                    title = stringResource(R.string.context_menu_rename_folder),
                                    modifier = Modifier.testTag("dock_menu_rename_folder"),
                                    onClick = {
                                        onDismiss()
                                        onRenameFolderRequest(currentSlot)
                                    }
                                )
                                ContextOptionItem(
                                    icon = Icons.Default.Add,
                                    title = stringResource(R.string.context_menu_add_to_folder_format, currentSlot.name),
                                    modifier = Modifier.testTag("dock_menu_add_to_folder"),
                                    onClick = {
                                        onDismiss()
                                        onAddAppsToFolderRequest(currentSlot)
                                    }
                                )
                                ContextOptionItem(
                                    icon = Icons.Default.SwapVert,
                                    title = stringResource(R.string.context_menu_rearrange_folder),
                                    modifier = Modifier.testTag("dock_menu_rearrange_folder"),
                                    onClick = {
                                        onDismiss()
                                        onRearrangeFolderRequest(currentSlot)
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                ContextOptionItem(
                                    icon = Icons.Default.RemoveCircleOutline,
                                    title = stringResource(R.string.context_menu_remove_folder_from_dock),
                                    modifier = Modifier.testTag("dock_menu_remove_folder_from_dock"),
                                    isError = true,
                                    onClick = {
                                        onDismiss()
                                        onConfirmDockRemovalRequest(slotIdx, currentSlot.name)
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                ContextOptionItem(
                                    icon = Icons.Default.Settings,
                                    title = stringResource(R.string.context_menu_launcher_settings),
                                    modifier = Modifier.testTag("dock_menu_launcher_settings"),
                                    onClick = {
                                        onDismiss()
                                        onOpenSettings()
                                    }
                                )
                            }
                            is DockSlotContent.SingleShortcut -> {
                                val launchTitle = when (currentSlot.shortcut) {
                                    is LauncherShortcut.App -> stringResource(R.string.context_menu_open_app)
                                    is LauncherShortcut.Pinned -> stringResource(R.string.context_menu_open_shortcut)
                                    else -> stringResource(R.string.context_menu_open_website)
                                }
                                ContextOptionItem(
                                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                                    title = launchTitle,
                                    modifier = Modifier.testTag("dock_menu_open_item"),
                                    onClick = {
                                        onDismiss()
                                        onShortcutClick(currentSlot.shortcut)
                                    }
                                )

                                if (currentSlot.shortcut is LauncherShortcut.Pinned && onRenamePinnedShortcutRequest != null) {
                                    ContextOptionItem(
                                        icon = Icons.Default.Edit,
                                        title = stringResource(R.string.context_menu_rename_shortcut),
                                        modifier = Modifier.testTag("dock_menu_rename_pinned"),
                                        onClick = {
                                            onDismiss()
                                            onRenamePinnedShortcutRequest(currentSlot.shortcut as LauncherShortcut.Pinned)
                                        }
                                    )
                                }

                                if (currentSlot.shortcut is LauncherShortcut.App) {
                                    val pkg = (currentSlot.shortcut as LauncherShortcut.App).packageName
                                    var refreshShortcutsTrigger by remember { mutableStateOf(0) }
                                    val dynamicShortcuts by produceState<List<com.example.util.DynamicAppShortcut>>(initialValue = emptyList(), key1 = pkg, key2 = settings.hiddenAppShortcutKeys, key3 = refreshShortcutsTrigger) {
                                        val all = AppShortcutHelper.getDynamicShortcutsForPackage(context, pkg, 5)
                                        value = all.filter { !settings.hiddenAppShortcutKeys.contains("${it.packageName}_${it.shortcutId}") }
                                    }

                                    val hasHiddenShortcuts = remember(pkg, settings.hiddenAppShortcutKeys) {
                                        val prefix = "${pkg}_"
                                        settings.hiddenAppShortcutKeys.any { it == pkg || it.startsWith(prefix) }
                                    }

                                    if (dynamicShortcuts.isNotEmpty() || hasHiddenShortcuts) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.context_menu_shortcuts_header),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (onResetAppShortcuts != null) {
                                                IconButton(
                                                    onClick = {
                                                        onResetAppShortcuts(pkg)
                                                        refreshShortcutsTrigger++
                                                        try {
                                                            val appLabel = (currentSlot.shortcut as? LauncherShortcut.App)?.label ?: pkg
                                                            Toast.makeText(
                                                                context,
                                                                resources.getString(R.string.toast_shortcuts_reset, appLabel),
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        } catch (_: Exception) {}
                                                    },
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .testTag("dynamic_shortcuts_reset_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.RestartAlt,
                                                        contentDescription = stringResource(R.string.context_menu_reset_shortcuts),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        for (ds in dynamicShortcuts) {
                                            val bitmap = ds.iconBitmap
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        AppShortcutHelper.launchDynamicShortcut(context, ds)
                                                        onDismiss()
                                                    }
                                                    .padding(vertical = 8.dp, horizontal = 8.dp)
                                            ) {
                                                if (bitmap != null) {
                                                    Image(
                                                        bitmap = bitmap.asImageBitmap(),
                                                        contentDescription = ds.shortLabel,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                }
                                                Text(
                                                    text = ds.longLabel ?: ds.shortLabel,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (onHideAppShortcut != null) {
                                                    IconButton(
                                                        onClick = {
                                                            onHideAppShortcut(ds.packageName, ds.shortcutId)
                                                        },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.VisibilityOff,
                                                            contentDescription = stringResource(R.string.context_menu_hide_shortcut_cd),
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    }

                                    ContextOptionItem(
                                        icon = Icons.Default.Info,
                                        title = stringResource(R.string.context_menu_app_info),
                                        modifier = Modifier.testTag("dock_menu_app_info"),
                                        onClick = {
                                            onDismiss()
                                            openAppInfo(context, pkg)
                                        }
                                    )

                                }
                                ContextOptionItem(
                                    icon = Icons.Default.CreateNewFolder,
                                    title = stringResource(R.string.context_menu_create_folder_dock),
                                    modifier = Modifier.testTag("dock_menu_create_folder"),
                                    onClick = {
                                        onDismiss()
                                        onCreateFolderAtSlotRequest(slotIdx)
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                ContextOptionItem(
                                    icon = Icons.Default.RemoveCircleOutline,
                                    title = stringResource(R.string.action_remove_from_dock),
                                    modifier = Modifier.testTag("dock_menu_remove_from_dock"),
                                    isError = true,
                                    onClick = {
                                        onDismiss()
                                        onConfirmDockRemovalRequest(slotIdx, currentSlot.shortcut.label)
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                ContextOptionItem(
                                    icon = Icons.Default.Settings,
                                    title = stringResource(R.string.context_menu_launcher_settings),
                                    modifier = Modifier.testTag("dock_menu_launcher_settings"),
                                    onClick = {
                                        onDismiss()
                                        onOpenSettings()
                                    }
                                )
                            }
                            is DockSlotContent.Empty -> {
                                ContextOptionItem(
                                    icon = Icons.Default.CreateNewFolder,
                                    title = stringResource(R.string.context_menu_create_folder_dock),
                                    modifier = Modifier.testTag("dock_menu_create_folder"),
                                    onClick = {
                                        onDismiss()
                                        onCreateFolderAtSlotRequest(slotIdx)
                                    }
                                )
                                ContextOptionItem(
                                    icon = Icons.Default.Add,
                                    title = stringResource(R.string.context_menu_add_shortcut_dock),
                                    modifier = Modifier.testTag("dock_menu_add_shortcut"),
                                    onClick = {
                                        onDismiss()
                                        onAddShortcutToSlotRequest(slotIdx)
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                ContextOptionItem(
                                    icon = Icons.Default.Settings,
                                    title = stringResource(R.string.context_menu_launcher_settings),
                                    modifier = Modifier.testTag("dock_menu_launcher_settings"),
                                    onClick = {
                                        onDismiss()
                                        onOpenSettings()
                                    }
                                )
                            }
                        }
                    } else {
                        // Long Pressing empty space on Home Screen
                        ContextOptionItem(
                            icon = Icons.Default.Widgets,
                            title = stringResource(R.string.context_menu_widget_configuration),
                            modifier = Modifier.testTag("dock_menu_widget"),
                            onClick = {
                                onDismiss()
                                onOpenWidgetConfiguration()
                            }
                        )
                        ContextOptionItem(
                            icon = Icons.Default.Palette,
                            title = stringResource(R.string.context_menu_wallpaper_settings),
                            modifier = Modifier.testTag("dock_menu_wallpaper"),
                            onClick = {
                                onDismiss()
                                onOpenWallpaper()
                            }
                        )
                        ContextOptionItem(
                            icon = Icons.Default.Settings,
                            title = stringResource(R.string.context_menu_launcher_settings),
                            modifier = Modifier.testTag("dock_menu_launcher_settings"),
                            onClick = {
                                onDismiss()
                                onOpenSettings()
                            }
                        )
                    }
                }
        }
    }
}

@Composable
fun ContextOptionItem(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

fun openAppInfo(context: Context, packageName: String) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
