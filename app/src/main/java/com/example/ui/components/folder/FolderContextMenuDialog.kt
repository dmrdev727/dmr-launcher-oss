package com.example.ui.components.folder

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.model.LauncherShortcut
import com.example.util.AppShortcutHelper

/**
 * Context menu and confirmation dialogs for a shortcut item inside a folder.
 */
@Composable
fun FolderContextMenuDialog(
    shortcut: LauncherShortcut,
    context: Context,
    uiStyle: String = "Rounded",
    hiddenAppShortcutKeys: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onOpen: (LauncherShortcut) -> Unit,
    onRemoveRequest: (LauncherShortcut) -> Unit,
    onRenamePinnedShortcutRequest: ((LauncherShortcut.Pinned) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(dialogWindow) {
            if (dialogWindow != null) {
                dialogWindow.navigationBarColor = surfaceColor.toArgb()
            }
            onDispose {}
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = LauncherUiShapes.getDialogShape(uiStyle),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = shortcut.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("folder_context_menu_title")
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val launchTitle = when (shortcut) {
                        is LauncherShortcut.App -> stringResource(R.string.context_menu_open_app)
                        is LauncherShortcut.WebShortcut -> stringResource(R.string.context_menu_open_website)
                        is LauncherShortcut.Pinned -> stringResource(R.string.context_menu_open_shortcut)
                    }
                    FolderContextOption(
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        title = launchTitle,
                        modifier = Modifier.testTag("folder_menu_open_item"),
                        onClick = {
                            onOpen(shortcut)
                            onDismiss()
                        }
                    )

                    if (shortcut is LauncherShortcut.Pinned) {
                        if (onRenamePinnedShortcutRequest != null) {
                            FolderContextOption(
                                icon = Icons.Default.Edit,
                                title = stringResource(R.string.context_menu_rename_shortcut),
                                modifier = Modifier.testTag("folder_menu_rename_shortcut"),
                                onClick = {
                                    onDismiss()
                                    onRenamePinnedShortcutRequest(shortcut)
                                }
                            )
                        }
                        FolderContextOption(
                            icon = Icons.Default.Info,
                            title = stringResource(R.string.context_menu_app_info),
                            modifier = Modifier.testTag("folder_menu_app_info"),
                            onClick = {
                                openAppInfo(context, shortcut.packageName)
                                onDismiss()
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }

                    if (shortcut is LauncherShortcut.App) {
                        var refreshShortcutsTrigger by remember { mutableStateOf(0) }
                        val dynamicShortcuts by produceState<List<com.example.util.DynamicAppShortcut>>(initialValue = emptyList(), key1 = shortcut.packageName, key2 = hiddenAppShortcutKeys, key3 = refreshShortcutsTrigger) {
                            val all = AppShortcutHelper.getDynamicShortcutsForPackage(context, shortcut.packageName, 5)
                            value = all.filter { !hiddenAppShortcutKeys.contains("${it.packageName}_${it.shortcutId}") }
                        }

                        val hasHiddenShortcuts = remember(shortcut.packageName, hiddenAppShortcutKeys) {
                            val prefix = "${shortcut.packageName}_"
                            hiddenAppShortcutKeys.any { it == shortcut.packageName || it.startsWith(prefix) }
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
                                            onResetAppShortcuts(shortcut.packageName)
                                            refreshShortcutsTrigger++
                                            try {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.toast_shortcuts_reset, shortcut.label),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } catch (_: Exception) {}
                                        },
                                        modifier = Modifier
                                            .size(24.dp)
                                            .testTag("folder_shortcuts_reset_button")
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
                                        Spacer(modifier = Modifier.width(16.dp))
                                    }
                                    Text(
                                        text = ds.longLabel ?: ds.shortLabel,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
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

                        FolderContextOption(
                            icon = Icons.Default.Info,
                            title = stringResource(R.string.context_menu_app_info),
                            modifier = Modifier.testTag("folder_menu_app_info"),
                            onClick = {
                                openAppInfo(context, shortcut.packageName)
                                onDismiss()
                            }
                        )

                        FolderContextOption(
                            icon = Icons.Default.Delete,
                            title = stringResource(R.string.action_uninstall),
                            modifier = Modifier.testTag("folder_menu_uninstall"),
                            isError = true,
                            onClick = {
                                uninstallApp(context, shortcut.packageName)
                                onDismiss()
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }

                    FolderContextOption(
                        icon = Icons.Default.RemoveCircle,
                        title = stringResource(R.string.folder_remove_item),
                        modifier = Modifier.testTag("folder_menu_remove_from_folder"),
                        isError = true,
                        onClick = {
                            onRemoveRequest(shortcut)
                            onDismiss()
                        }
                    )
            }
        }
    }
}

@Composable
fun FolderItemRemovalConfirmationDialog(
    shortcut: LauncherShortcut,
    folderName: String,
    uiStyle: String = "Rounded",
    onConfirm: (LauncherShortcut) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.dialog_confirm_removal_title)) },
        text = { Text(stringResource(R.string.dialog_confirm_removal_folder_msg, shortcut.label, folderName)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(shortcut)
                    onDismiss()
                },
                modifier = Modifier.testTag("folder_removal_confirm_button")
            ) {
                Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("folder_removal_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun FolderContextOption(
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

private fun openAppInfo(context: Context, packageName: String) {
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

private fun uninstallApp(context: Context, packageName: String) {
    try {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
