package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherShortcut
import com.example.ui.theme.LauncherUiShapes
import com.example.ui.components.contextmenu.CategoryDropdownMenu
import com.example.ui.components.contextmenu.ContextMenuItem
import com.example.ui.components.contextmenu.CreateCategoryFromContextDialog
import com.example.ui.components.contextmenu.DynamicShortcutsSection
import com.example.ui.components.contextmenu.HideAppConfirmationDialog
import com.example.ui.components.contextmenu.HidePinnedShortcutConfirmationDialog
import com.example.ui.components.contextmenu.HideWebShortcutConfirmationDialog
import com.example.ui.components.contextmenu.openAppSystemInfo
import com.example.ui.components.contextmenu.uninstallApp
import com.example.util.AppShortcutHelper

// Re-export launchSystemWallpaperPicker for backwards compatibility
fun launchSystemWallpaperPicker(context: android.content.Context) =
    com.example.ui.components.contextmenu.launchSystemWallpaperPicker(context)

/**
 * Context menu overlay triggered on long pressing:
 * - App Drawer icons
 * - Dock & Folder icons
 * - Blank areas on the Home Screen
 */
@Composable
fun ContextMenuOverlay(
    targetShortcut: LauncherShortcut?,
    categories: List<AppCategoryEntity>,
    isDockItem: Boolean = false,
    showNotificationToggle: Boolean = false,
    isNotificationIgnored: Boolean = false,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onLaunchShortcut: ((LauncherShortcut) -> Unit)? = null,
    onRemoveFromDock: (() -> Unit)? = null,
    onSetCategory: ((categoryId: Long?) -> Unit)? = null,
    onAddCategory: ((name: String) -> Unit)? = null,
    onStartDragToDock: ((LauncherShortcut) -> Unit)? = null,
    onHideApp: ((packageName: String) -> Unit)? = null,
    onHideWebShortcut: ((webId: Long) -> Unit)? = null,
    onEditWebsiteShortcut: ((shortcut: LauncherShortcut.WebShortcut) -> Unit)? = null,
    onDeleteWebsiteShortcut: ((webId: Long) -> Unit)? = null,
    onHidePinnedShortcut: ((pinnedId: Long) -> Unit)? = null,
    onDeletePinnedShortcut: ((pinnedId: Long) -> Unit)? = null,
    onRenamePinnedShortcut: ((shortcut: LauncherShortcut.Pinned, newLabel: String) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null,
    hiddenAppShortcutKeys: Set<String> = emptySet(),
    onToggleNotificationIgnored: ((packageName: String) -> Unit)? = null,
    onRenameApp: ((packageName: String, newName: String) -> Unit)? = null,
    onResetAppName: ((packageName: String) -> Unit)? = null,
    uiStyle: String = "Rounded"
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val clearFocusAndHideKeyboard = {
        try {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    var refreshShortcutsTrigger by remember { mutableStateOf(0) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var packageToHidePendingConfirm by remember { mutableStateOf<String?>(null) }
    var webShortcutToHidePendingConfirm by remember { mutableStateOf<LauncherShortcut.WebShortcut?>(null) }
    var pinnedShortcutToHidePendingConfirm by remember { mutableStateOf<LauncherShortcut.Pinned?>(null) }
    var pinnedShortcutToRename by remember { mutableStateOf<LauncherShortcut.Pinned?>(null) }
    var appToRename by remember { mutableStateOf<LauncherShortcut.App?>(null) }

    val dynamicShortcuts by produceState<List<com.example.util.DynamicAppShortcut>>(
        initialValue = emptyList(),
        key1 = targetShortcut,
        key2 = hiddenAppShortcutKeys,
        key3 = refreshShortcutsTrigger
    ) {
        value = if (targetShortcut is LauncherShortcut.App) {
            val all = AppShortcutHelper.getDynamicShortcutsForPackage(context, targetShortcut.packageName, 5)
            all.filter { !hiddenAppShortcutKeys.contains("${it.packageName}_${it.shortcutId}") }
        } else emptyList()
    }

    if (packageToHidePendingConfirm != null) {
        val appName = (targetShortcut as? LauncherShortcut.App)?.label ?: "this app"
        HideAppConfirmationDialog(
            appName = appName,
            uiStyle = uiStyle,
            onConfirm = {
                val pkg = packageToHidePendingConfirm
                packageToHidePendingConfirm = null
                if (pkg != null) {
                    onHideApp?.invoke(pkg)
                }
                onDismiss()
            },
            onDismiss = { packageToHidePendingConfirm = null }
        )
    }

    if (webShortcutToHidePendingConfirm != null) {
        val shortcutLabel = webShortcutToHidePendingConfirm?.label ?: "this shortcut"
        HideWebShortcutConfirmationDialog(
            shortcutLabel = shortcutLabel,
            uiStyle = uiStyle,
            onConfirm = {
                val target = webShortcutToHidePendingConfirm
                webShortcutToHidePendingConfirm = null
                if (target != null) {
                    onHideWebShortcut?.invoke(target.webId)
                }
                onDismiss()
            },
            onDismiss = { webShortcutToHidePendingConfirm = null }
        )
    }

    if (pinnedShortcutToHidePendingConfirm != null) {
        val shortcutLabel = pinnedShortcutToHidePendingConfirm?.label ?: "this shortcut"
        HidePinnedShortcutConfirmationDialog(
            shortcutLabel = shortcutLabel,
            uiStyle = uiStyle,
            onConfirm = {
                val target = pinnedShortcutToHidePendingConfirm
                pinnedShortcutToHidePendingConfirm = null
                if (target != null) {
                    onHidePinnedShortcut?.invoke(target.pinnedId)
                }
                onDismiss()
            },
            onDismiss = { pinnedShortcutToHidePendingConfirm = null }
        )
    }

    if (showCreateCategoryDialog) {
        CreateCategoryFromContextDialog(
            uiStyle = uiStyle,
            onDismiss = {
                clearFocusAndHideKeyboard()
                showCreateCategoryDialog = false
            },
            onCategoryCreated = { name ->
                clearFocusAndHideKeyboard()
                onAddCategory?.invoke(name)
                showCreateCategoryDialog = false
                onDismiss()
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = LauncherUiShapes.getDialogShape(uiStyle),
                tonalElevation = 10.dp,
                modifier = Modifier
                    .testTag("context_menu_overlay")
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    if (targetShortcut != null) {
                        // Header label
                        Text(
                            text = targetShortcut.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        if (onLaunchShortcut != null) {
                            val launchTitle = when (targetShortcut) {
                                is LauncherShortcut.App -> stringResource(R.string.context_menu_open_app)
                                is LauncherShortcut.Pinned -> stringResource(R.string.context_menu_open_shortcut)
                                else -> stringResource(R.string.context_menu_open_website)
                            }
                            ContextMenuItem(
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                title = launchTitle,
                                onClick = {
                                    onLaunchShortcut(targetShortcut)
                                    onDismiss()
                                }
                            )
                        }

                        // Dynamic Shortcuts Section (always visible while shortcuts exist or any shortcut is hidden)
                        val hasHiddenShortcuts = remember(targetShortcut, hiddenAppShortcutKeys) {
                            if (targetShortcut is LauncherShortcut.App) {
                                val prefix = "${targetShortcut.packageName}_"
                                hiddenAppShortcutKeys.any {
                                    it == targetShortcut.packageName || it.startsWith(prefix)
                                }
                            } else false
                        }
                        DynamicShortcutsSection(
                            context = context,
                            dynamicShortcuts = dynamicShortcuts,
                            hasHiddenShortcuts = hasHiddenShortcuts,
                            onDismiss = onDismiss,
                            onHideShortcut = onHideAppShortcut,
                            onResetShortcuts = if (onResetAppShortcuts != null && targetShortcut is LauncherShortcut.App) {
                                {
                                    onResetAppShortcuts(targetShortcut.packageName)
                                    refreshShortcutsTrigger++
                                    try {
                                        Toast.makeText(
                                            context,
                                            resources.getString(R.string.toast_shortcuts_reset, targetShortcut.label),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } catch (_: Exception) {}
                                }
                            } else null
                        )

                        if (targetShortcut is LauncherShortcut.App) {
                            // Option 1: Rename App
                            if (onRenameApp != null) {
                                ContextMenuItem(
                                    icon = Icons.Default.Edit,
                                    title = stringResource(R.string.context_menu_rename_app),
                                    modifier = Modifier.testTag("context_menu_rename_app"),
                                    onClick = {
                                        appToRename = targetShortcut
                                    }
                                )
                            }

                            // Option 2: App Info
                            ContextMenuItem(
                                icon = Icons.Default.Info,
                                title = stringResource(R.string.context_menu_app_info),
                                onClick = {
                                    openAppSystemInfo(context, targetShortcut.packageName)
                                    onDismiss()
                                }
                            )

                            // Option 2: Category Assignment Dropdown
                            if (onSetCategory != null) {
                                CategoryDropdownMenu(
                                    currentCategoryId = targetShortcut.categoryId,
                                    categories = categories,
                                    onSetCategory = { catId -> onSetCategory(catId) },
                                    onStartCreateCategory = { showCreateCategoryDialog = true },
                                    onDismissMenu = onDismiss
                                )
                            }

                            // Option 3: Toggle Notification Indicators
                            if (showNotificationToggle && onToggleNotificationIgnored != null) {
                                ContextMenuItem(
                                    icon = if (isNotificationIgnored) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                    title = if (isNotificationIgnored) stringResource(R.string.context_menu_enable_notif_indicators) else stringResource(R.string.context_menu_disable_notif_indicators),
                                    onClick = {
                                        onToggleNotificationIgnored(targetShortcut.packageName)
                                        onDismiss()
                                    }
                                )
                            }

                            // Option 4: Hide App
                            if (onHideApp != null) {
                                ContextMenuItem(
                                    icon = Icons.Default.VisibilityOff,
                                    title = stringResource(R.string.context_menu_hide_app),
                                    onClick = {
                                        packageToHidePendingConfirm = targetShortcut.id
                                    }
                                )
                            }

                            // Option 5: Uninstall App
                            ContextMenuItem(
                                icon = Icons.Default.Delete,
                                title = stringResource(R.string.context_menu_uninstall_app),
                                textColor = MaterialTheme.colorScheme.error,
                                onClick = {
                                    uninstallApp(context, targetShortcut.packageName)
                                    onDismiss()
                                }
                            )
                        } else if (targetShortcut is LauncherShortcut.WebShortcut) {
                            // Option 1: Category Assignment Dropdown
                            if (onSetCategory != null) {
                                CategoryDropdownMenu(
                                    currentCategoryId = targetShortcut.categoryId,
                                    categories = categories,
                                    onSetCategory = { catId -> onSetCategory(catId) },
                                    onStartCreateCategory = { showCreateCategoryDialog = true },
                                    onDismissMenu = onDismiss
                                )
                            }

                            // Option 2: Edit Website Shortcut
                            if (onEditWebsiteShortcut != null) {
                                ContextMenuItem(
                                    icon = Icons.Default.Edit,
                                    title = stringResource(R.string.context_menu_edit_website_shortcut),
                                    onClick = {
                                        onEditWebsiteShortcut(targetShortcut)
                                        onDismiss()
                                    }
                                )
                            }

                            // Option 3: Hide Website Shortcut
                            if (onHideWebShortcut != null) {
                                ContextMenuItem(
                                    icon = Icons.Default.VisibilityOff,
                                    title = stringResource(R.string.context_menu_hide_shortcut),
                                    onClick = {
                                        webShortcutToHidePendingConfirm = targetShortcut
                                    }
                                )
                            }

                            // Option 4: Remove Website Shortcut
                            if (onDeleteWebsiteShortcut != null) {
                                ContextMenuItem(
                                    icon = Icons.Default.Delete,
                                    title = stringResource(R.string.context_menu_remove_website_shortcut),
                                    textColor = MaterialTheme.colorScheme.error,
                                    onClick = {
                                        onDeleteWebsiteShortcut(targetShortcut.webId)
                                        onDismiss()
                                    }
                                )
                            }
                        } else if (targetShortcut is LauncherShortcut.Pinned) {
                            // Option 1: Rename Shortcut
                            if (onRenamePinnedShortcut != null) {
                                ContextMenuItem(
                                    icon = Icons.Default.Edit,
                                    title = stringResource(R.string.context_menu_rename_shortcut),
                                    onClick = {
                                        pinnedShortcutToRename = targetShortcut
                                    }
                                )
                            }

                            // Option 2: Category Assignment Dropdown
                            if (onSetCategory != null) {
                                CategoryDropdownMenu(
                                    currentCategoryId = targetShortcut.categoryId,
                                    categories = categories,
                                    onSetCategory = { catId -> onSetCategory(catId) },
                                    onStartCreateCategory = { showCreateCategoryDialog = true },
                                    onDismissMenu = onDismiss
                                )
                            }

                            // Option 3: App Info (Host Application)
                            ContextMenuItem(
                                icon = Icons.Default.Info,
                                title = stringResource(R.string.context_menu_app_info),
                                onClick = {
                                    openAppSystemInfo(context, targetShortcut.packageName)
                                    onDismiss()
                                }
                            )

                            // Option 3: Hide Pinned Shortcut
                            if (onHidePinnedShortcut != null) {
                                ContextMenuItem(
                                    icon = Icons.Default.VisibilityOff,
                                    title = stringResource(R.string.context_menu_hide_shortcut),
                                    onClick = {
                                        pinnedShortcutToHidePendingConfirm = targetShortcut
                                    }
                                )
                            }

                            // Option 4: Remove / Unpin Shortcut
                            if (onDeletePinnedShortcut != null) {
                                ContextMenuItem(
                                    icon = Icons.Default.Delete,
                                    title = stringResource(R.string.context_menu_remove_pinned_shortcut),
                                    textColor = MaterialTheme.colorScheme.error,
                                    onClick = {
                                        onDeletePinnedShortcut(targetShortcut.pinnedId)
                                        onDismiss()
                                    }
                                )
                            }
                        }

                        // Option: Remove from Dock/Folder
                        if (isDockItem && onRemoveFromDock != null) {
                            ContextMenuItem(
                                icon = Icons.Default.RemoveCircle,
                                title = stringResource(R.string.action_remove_from_dock),
                                onClick = {
                                    onRemoveFromDock()
                                    onDismiss()
                                }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }

                    // Global Launcher Actions
                    ContextMenuItem(
                        icon = Icons.Default.Settings,
                        title = stringResource(R.string.context_menu_launcher_settings),
                        onClick = {
                            onOpenSettings()
                            onDismiss()
                        }
                    )
                }
        }
    }

    pinnedShortcutToRename?.let { sc ->
        com.example.ui.components.dialogs.RenamePinnedShortcutDialog(
            initialName = sc.label,
            uiStyle = uiStyle,
            onDismiss = {
                pinnedShortcutToRename = null
                onDismiss()
            },
            onSave = { newLabel ->
                onRenamePinnedShortcut?.invoke(sc, newLabel)
                pinnedShortcutToRename = null
                onDismiss()
            }
        )
    }

    appToRename?.let { app ->
        com.example.ui.components.dialogs.RenameAppDialog(
            initialName = app.label,
            originalName = app.originalLabel,
            uiStyle = uiStyle,
            onDismiss = {
                clearFocusAndHideKeyboard()
                appToRename = null
                onDismiss()
            },
            onSave = { newName ->
                clearFocusAndHideKeyboard()
                onRenameApp?.invoke(app.id, newName)
                appToRename = null
                onDismiss()
            },
            onReset = {
                clearFocusAndHideKeyboard()
                onResetAppName?.invoke(app.id)
                appToRename = null
                onDismiss()
            }
        )
    }
}
