package com.example.ui.screens.search

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.components.getAdaptiveIconShape
import com.example.util.AppShortcutHelper
import com.example.util.NavigationKeyHelper

/**
 * Dialog displaying app shortcuts, hide app, app info, and uninstall actions for search items.
 * Ensures the icon shape and styling adhere to the user's LauncherSettings.
 */
@Composable
fun SearchResultOptionsDialog(
    shortcut: LauncherShortcut,
    context: Context,
    settings: LauncherSettings = LauncherSettings(),
    onDismiss: () -> Unit,
    onHideApp: (String) -> Unit,
    onUnhideApp: ((String) -> Unit)? = null,
    isHidden: Boolean = false,
    onLaunchShortcut: ((ShortcutInfo) -> Unit)? = null,
    onEditWebsiteShortcut: ((LauncherShortcut.WebShortcut) -> Unit)? = null,
    onDeleteWebsiteShortcut: ((Long) -> Unit)? = null,
    onRenamePinnedShortcut: ((pinnedId: Long, newName: String) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null
) {
    val iconShape = remember(settings.adaptiveIconShape, settings.enableAdaptiveIcons) {
        getAdaptiveIconShape(settings.adaptiveIconShape, settings.enableAdaptiveIcons)
    }

    var showRenameDialog by remember { mutableStateOf(false) }
    var refreshShortcutsTrigger by remember { mutableStateOf(0) }

    // Dynamic Shortcuts query on Android 7.1+ (strictly excluding pure pinned shortcuts and respect hidden list)
    val dynamicShortcuts = remember(shortcut, settings.hiddenAppShortcutKeys, refreshShortcutsTrigger) {
        if (shortcut is LauncherShortcut.App && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            try {
                val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                if (launcherApps?.hasShortcutHostPermission() == true) {
                    val query = LauncherApps.ShortcutQuery().apply {
                        setPackage(shortcut.packageName)
                        setQueryFlags(
                            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                        )
                    }
                    (launcherApps.getShortcuts(query, Process.myUserHandle()) ?: emptyList())
                        .filter { !it.isPinned && !settings.hiddenAppShortcutKeys.contains("${it.`package`}_${it.id}") }
                } else emptyList()
            } catch (_: Throwable) {
                emptyList()
            }
        } else emptyList()
    }
    val hasHiddenShortcuts = remember(shortcut, settings.hiddenAppShortcutKeys) {
        if (shortcut is LauncherShortcut.App) {
            val prefix = "${shortcut.packageName}_"
            settings.hiddenAppShortcutKeys.any { it == shortcut.packageName || it.startsWith(prefix) }
        } else false
    }

    val optionShape = LauncherUiShapes.getItemShape(settings.uiStyle)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isDark = isSystemInDarkTheme()
    val isEffectiveDark = when (settings.themeMode.uppercase()) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isDark
    }

    Dialog(onDismissRequest = onDismiss) {
        val view = LocalView.current
        var dialogWindow: android.view.Window? = null
        var p: android.view.ViewParent? = view.parent
        while (p != null) {
            if (p is DialogWindowProvider) {
                dialogWindow = p.window
                break
            }
            p = p.parent
        }
        val activityWindow = (view.context as? Activity)?.window
        val dialogNavColor = surfaceColor.toArgb()

        DisposableEffect(dialogWindow, activityWindow, dialogNavColor, isEffectiveDark) {
            dialogWindow?.let { win ->
                win.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
                win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                win.navigationBarColor = dialogNavColor
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    win.isNavigationBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(win, win.decorView).apply {
                    isAppearanceLightNavigationBars = !isEffectiveDark
                }
            }
            val previousActivityNavColor = activityWindow?.navigationBarColor
            activityWindow?.let { actWin ->
                actWin.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
                actWin.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                actWin.navigationBarColor = dialogNavColor
                WindowCompat.getInsetsController(actWin, actWin.decorView).apply {
                    isAppearanceLightNavigationBars = !isEffectiveDark
                }
            }
            onDispose {
                if (activityWindow != null && previousActivityNavColor != null) {
                    activityWindow.navigationBarColor = previousActivityNavColor
                }
            }
        }

        Surface(
            shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header (Icon + Title)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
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
                            style = MaterialTheme.typography.titleMedium,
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

                Spacer(modifier = Modifier.height(12.dp))

                // Shortcuts section (always visible while shortcuts exist or any shortcut is hidden)
                if (dynamicShortcuts.isNotEmpty() || hasHiddenShortcuts) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.context_menu_shortcuts_header),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (onResetAppShortcuts != null && shortcut is LauncherShortcut.App) {
                            androidx.compose.material3.IconButton(
                                onClick = {
                                    onResetAppShortcuts(shortcut.packageName)
                                    refreshShortcutsTrigger++
                                    try {
                                        android.widget.Toast.makeText(
                                            context,
                                            context.getString(R.string.toast_shortcuts_reset, shortcut.label),
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } catch (_: Throwable) {}
                                },
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("search_shortcuts_reset_button")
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
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && dynamicShortcuts.isNotEmpty()) {
                        DynamicShortcutOptionsList(
                            dynamicShortcuts = dynamicShortcuts,
                            context = context,
                            optionShape = optionShape,
                            iconShape = iconShape,
                            onDismiss = onDismiss,
                            onLaunchShortcut = onLaunchShortcut,
                            onHideAppShortcut = onHideAppShortcut
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }

                if (shortcut is LauncherShortcut.App) {
                    // App Info
                    DialogOptionItem(
                        shape = optionShape,
                        modifier = Modifier.testTag("dialog_option_app_info"),
                        onClick = {
                            onDismiss()
                            try {
                                val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${shortcut.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(stringResource(R.string.action_app_info), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                    }

                    // Hide / Unhide App
                    DialogOptionItem(
                        shape = optionShape,
                        modifier = Modifier.testTag(if (isHidden) "dialog_option_unhide_app" else "dialog_option_hide_app"),
                        onClick = {
                            if (isHidden) {
                                onUnhideApp?.invoke(shortcut.id)
                            } else {
                                onHideApp(shortcut.id)
                            }
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = if (isHidden) stringResource(R.string.action_unhide_app) else stringResource(R.string.action_hide_app),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    // Uninstall App
                    DialogOptionItem(
                        shape = optionShape,
                        modifier = Modifier.testTag("dialog_option_uninstall"),
                        onClick = {
                            onDismiss()
                            try {
                                val uninstallIntent = Intent(Intent.ACTION_UNINSTALL_PACKAGE).apply {
                                    data = Uri.parse("package:${shortcut.packageName}")
                                    putExtra(Intent.EXTRA_RETURN_RESULT, true)
                                }
                                context.startActivity(uninstallIntent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(stringResource(R.string.action_uninstall), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.error)
                    }
                } else if (shortcut is LauncherShortcut.WebShortcut) {
                    // Edit Website Shortcut
                    DialogOptionItem(
                        shape = optionShape,
                        onClick = {
                            onDismiss()
                            onEditWebsiteShortcut?.invoke(shortcut)
                        }
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(stringResource(R.string.action_edit_shortcut), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                    }

                    // Delete Website Shortcut
                    if (onDeleteWebsiteShortcut != null) {
                        DialogOptionItem(
                            shape = optionShape,
                            onClick = {
                                onDismiss()
                                onDeleteWebsiteShortcut(shortcut.webId)
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(stringResource(R.string.action_delete), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.error)
                        }
                    }
                } else if (shortcut is LauncherShortcut.Pinned) {
                    // Rename Shortcut
                    if (onRenamePinnedShortcut != null) {
                        DialogOptionItem(
                            shape = optionShape,
                            onClick = {
                                showRenameDialog = true
                            }
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(stringResource(R.string.action_rename), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }

                    // App Info for host application
                    DialogOptionItem(
                        shape = optionShape,
                        onClick = {
                            onDismiss()
                            try {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${shortcut.packageName}")
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(stringResource(R.string.action_app_info), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Close Button aligned to end
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End
                ) {
                    val closeInteraction = remember { MutableInteractionSource() }
                    val isCloseFocused by closeInteraction.collectIsFocusedAsState()
                    TextButton(
                        onClick = onDismiss,
                        interactionSource = closeInteraction,
                        modifier = Modifier
                            .onPreviewKeyEvent { event ->
                                if (NavigationKeyHelper.isSelectAction(event)) {
                                    onDismiss()
                                    true
                                } else false
                            }
                            .accessibleFocusBorder(shape = optionShape, isFocused = isCloseFocused)
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }

    if (showRenameDialog && shortcut is LauncherShortcut.Pinned) {
        com.example.ui.components.dialogs.RenamePinnedShortcutDialog(
            initialName = shortcut.label,
            uiStyle = settings.uiStyle,
            onDismiss = {
                showRenameDialog = false
                onDismiss()
            },
            onSave = { newName ->
                onRenamePinnedShortcut?.invoke(shortcut.pinnedId, newName)
                showRenameDialog = false
                onDismiss()
            }
        )
    }
}

/**
 * Accessible option row in the search item options dialog with controller and keyboard focus support.
 */
@Composable
private fun DialogOptionItem(
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectAction(event)) {
                    onClick()
                    true
                } else false
            }
            .accessibleFocusBorder(shape = shape, isFocused = isFocused, highlightBackground = true)
            .clip(shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.N_MR1)
@Composable
private fun DynamicShortcutOptionsList(
    dynamicShortcuts: List<ShortcutInfo>,
    context: Context,
    optionShape: androidx.compose.ui.graphics.Shape,
    iconShape: androidx.compose.ui.graphics.Shape,
    onDismiss: () -> Unit,
    onLaunchShortcut: ((ShortcutInfo) -> Unit)?,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)?
) {
    LazyColumn(modifier = Modifier.fillMaxWidth().height((dynamicShortcuts.size * 48).coerceAtMost(160).dp)) {
        itemsIndexed(dynamicShortcuts, key = { index, it -> "dyn_sc_${index}_${it.id}" }) { _, item ->
            val shortcutIcon = getOrRenderDynamicShortcutIcon(context, item)
            DialogOptionItem(
                shape = optionShape,
                onClick = {
                    onDismiss()
                    onLaunchShortcut?.invoke(item)
                    try {
                        AppShortcutHelper.launchShortcutInfo(context, item)
                    } catch (e: Throwable) {
                        e.printStackTrace()
                    }
                }
            ) {
                if (shortcutIcon != null) {
                    Image(
                        bitmap = shortcutIcon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).clip(iconShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = item.shortLabel?.toString() ?: item.id,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onHideAppShortcut != null) {
                    androidx.compose.material3.IconButton(
                        onClick = {
                            onHideAppShortcut(item.`package`, item.id)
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
    }
}
