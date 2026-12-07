package com.example.ui.screens.drawer

import androidx.compose.runtime.Composable
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.ContextMenuOverlay

/**
 * Host component for all overlays and dialogs in the AppDrawer screen.
 */
@Composable
fun AppDrawerOverlays(
    settings: LauncherSettings,
    categories: List<AppCategoryEntity>,
    allShortcuts: List<LauncherShortcut>,
    selectedShortcutForContext: LauncherShortcut?,
    editingWebShortcut: LauncherShortcut.WebShortcut?,
    categoryMenuTarget: AppCategoryEntity?,
    categoryToRename: AppCategoryEntity?,
    categoryToAssignApps: AppCategoryEntity?,
    showBlankSpaceContextMenu: Boolean,
    onDismissShortcutContext: () -> Unit,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onSetCategory: (packageName: String, categoryId: Long?) -> Unit,
    onAddCategory: ((name: String, assignPackageName: String?) -> Unit)?,
    onHideApp: ((packageName: String) -> Unit)?,
    onHideWebShortcut: ((webId: Long) -> Unit)?,
    onHidePinnedShortcut: ((pinnedId: Long) -> Unit)? = null,
    onStartEditWebShortcut: (LauncherShortcut.WebShortcut) -> Unit,
    onDeleteWebsiteShortcut: ((id: Long) -> Unit)?,
    onDeletePinnedShortcut: ((id: Long) -> Unit)? = null,
    onToggleIgnoreNotificationPackage: ((packageName: String) -> Unit)?,
    onDismissEditWebShortcut: () -> Unit,
    onSaveEditWebShortcut: (id: Long, title: String, url: String, colorHex: String, categoryId: Long?) -> Unit,
    onDismissCategoryMenu: () -> Unit,
    onMoveCategory: ((categoryId: Long, moveLeft: Boolean) -> Unit)?,
    onStartRenameCategory: (AppCategoryEntity) -> Unit,
    onStartAssignAppsCategory: (AppCategoryEntity) -> Unit,
    onDeleteCategory: ((categoryId: Long) -> Unit)?,
    onDismissBlankSpaceMenu: () -> Unit,
    onDismissRenameCategory: () -> Unit,
    onSaveRenameCategory: (categoryId: Long, newName: String) -> Unit,
    onDismissAssignApps: () -> Unit,
    onRenamePinnedShortcut: ((pinnedId: Long, newName: String) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null,
    onRenameApp: ((packageName: String, newName: String) -> Unit)? = null,
    onResetAppName: ((packageName: String) -> Unit)? = null
) {
    // Context menu overlay for long-pressed item
    selectedShortcutForContext?.let { shortcut ->
        val isIgnored = (shortcut as? LauncherShortcut.App)?.let {
            settings.ignoredNotificationPackages.contains(it.packageName)
        } ?: false

        ContextMenuOverlay(
            targetShortcut = shortcut,
            categories = categories,
            isDockItem = false,
            showNotificationToggle = settings.enableNotificationIndicators && settings.showAppDrawerNotificationContextMenu,
            isNotificationIgnored = isIgnored,
            uiStyle = settings.uiStyle,
            onDismiss = onDismissShortcutContext,
            onOpenSettings = onOpenSettings,
            onOpenWallpaper = onOpenWallpaper,
            onLaunchShortcut = onShortcutClick,
            onSetCategory = { catId ->
                when (shortcut) {
                    is LauncherShortcut.App -> onSetCategory(shortcut.id, catId)
                    is LauncherShortcut.WebShortcut -> onSetCategory(shortcut.id, catId)
                    is LauncherShortcut.Pinned -> onSetCategory(shortcut.id, catId)
                }
            },
            onAddCategory = { catName ->
                val targetKey = when (shortcut) {
                    is LauncherShortcut.App -> shortcut.id
                    is LauncherShortcut.WebShortcut -> shortcut.id
                    is LauncherShortcut.Pinned -> shortcut.id
                }
                onAddCategory?.invoke(catName, targetKey)
            },
            onHideApp = { pkg ->
                onHideApp?.invoke(pkg)
            },
            onHideWebShortcut = { webId ->
                onHideWebShortcut?.invoke(webId)
            },
            onHidePinnedShortcut = { pinnedId ->
                onHidePinnedShortcut?.invoke(pinnedId)
            },
            onRenamePinnedShortcut = { sc, newName ->
                onRenamePinnedShortcut?.invoke(sc.pinnedId, newName)
            },
            onHideAppShortcut = onHideAppShortcut,
            onResetAppShortcuts = onResetAppShortcuts,
            hiddenAppShortcutKeys = settings.hiddenAppShortcutKeys,
            onEditWebsiteShortcut = onStartEditWebShortcut,
            onDeleteWebsiteShortcut = { webId ->
                onDeleteWebsiteShortcut?.invoke(webId)
            },
            onDeletePinnedShortcut = { pinnedId ->
                onDeletePinnedShortcut?.invoke(pinnedId)
            },
            onToggleNotificationIgnored = { pkg ->
                onToggleIgnoreNotificationPackage?.invoke(pkg)
            },
            onRenameApp = onRenameApp,
            onResetAppName = onResetAppName
        )
    }

    // Edit Website Shortcut Dialog
    editingWebShortcut?.let { webShortcut ->
        EditWebsiteShortcutDialog(
            webShortcut = webShortcut,
            categories = categories,
            uiStyle = settings.uiStyle,
            onDismiss = onDismissEditWebShortcut,
            onSave = { title, url, colorHex, categoryId ->
                onSaveEditWebShortcut(webShortcut.webId, title, url, colorHex, categoryId)
            }
        )
    }

    // Category Tab Context Menu Dialog
    categoryMenuTarget?.let { cat ->
        CategoryTabMenuDialog(
            category = cat,
            categories = categories,
            uiStyle = settings.uiStyle,
            onDismiss = onDismissCategoryMenu,
            onMoveLeft = {
                onMoveCategory?.invoke(cat.id, true)
                onDismissCategoryMenu()
            },
            onMoveRight = {
                onMoveCategory?.invoke(cat.id, false)
                onDismissCategoryMenu()
            },
            onStartRename = {
                onStartRenameCategory(cat)
                onDismissCategoryMenu()
            },
            onStartAssignApps = {
                onStartAssignAppsCategory(cat)
                onDismissCategoryMenu()
            },
            onDeleteCategory = {
                onDeleteCategory?.invoke(cat.id)
                onDismissCategoryMenu()
            }
        )
    }

    // Blank Space Context Menu Dialog
    if (showBlankSpaceContextMenu) {
        DrawerBlankSpaceMenuDialog(
            uiStyle = settings.uiStyle,
            onDismiss = onDismissBlankSpaceMenu,
            onOpenSettings = onOpenSettings
        )
    }

    // Rename Category Dialog
    categoryToRename?.let { cat ->
        RenameCategoryDialog(
            category = cat,
            initialName = cat.name,
            uiStyle = settings.uiStyle,
            onDismiss = onDismissRenameCategory,
            onSave = { newName ->
                onSaveRenameCategory(cat.id, newName)
            }
        )
    }

    // Assign Apps Dialog
    categoryToAssignApps?.let { cat ->
        AssignAppsDialog(
            category = cat,
            allShortcuts = allShortcuts,
            categories = categories,
            settings = settings,
            onSetAppCategory = onSetCategory,
            onDismiss = onDismissAssignApps
        )
    }
}
