package com.example.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AddAppsToFolderDialog
import com.example.ui.components.FolderDialog
import com.example.ui.components.RearrangeFolderDialog
import com.example.ui.components.dialogs.DockSetupConfirmationDialog

/**
 * Host component encapsulating all modal dialog overlays on the Home Screen.
 */
@Composable
fun HomeDialogsHost(
    settings: LauncherSettings,
    installedApps: List<LauncherShortcut.App>,
    allShortcuts: List<LauncherShortcut>,
    notificationPackages: Set<String>,
    activeFolder: DockSlotContent.Folder?,
    activeFolderAnchorBounds: Rect? = null,
    showHomeScreenContextMenu: Boolean,
    selectedDockSlotIndex: Int?,
    selectedDockContent: DockSlotContent?,
    confirmRemovalSlotIndex: Int?,
    confirmRemovalItemName: String?,
    showFolderRenameTarget: DockSlotContent.Folder?,
    showPinnedShortcutRenameTarget: LauncherShortcut.Pinned? = null,
    showFolderCreationSlot: Int?,
    folderCreationInitialShortcut: LauncherShortcut? = null,
    activeFolderForAdding: DockSlotContent.Folder?,
    showFullListPickerIndex: Int?,
    rearrangeTargetFolder: DockSlotContent.Folder?,
    onDismissContextMenu: () -> Unit,
    onOpenFolder: (DockSlotContent.Folder) -> Unit,
    onCloseFolder: () -> Unit,
    onRenameFolderRequest: (DockSlotContent.Folder) -> Unit,
    onAddAppsToFolderRequest: (DockSlotContent.Folder) -> Unit,
    onRearrangeFolderRequest: (DockSlotContent.Folder) -> Unit,
    onConfirmDockRemovalRequest: (Int, String?) -> Unit,
    onCreateFolderAtSlotRequest: (Int) -> Unit,
    onAddShortcutToSlotRequest: (Int) -> Unit,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgetConfiguration: () -> Unit = {},
    onOpenWallpaper: () -> Unit,
    onDismissConfirmRemoval: () -> Unit,
    onConfirmRemoveDockSlot: (Int) -> Unit,
    onDismissFolderRename: () -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onRenamePinnedShortcutRequest: ((LauncherShortcut.Pinned) -> Unit)? = null,
    onDismissPinnedShortcutRename: (() -> Unit)? = null,
    onRenamePinnedShortcut: ((Long, String) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null,
    onDismissFolderCreation: () -> Unit,
    onCreateFolderInDock: (Int, String, LauncherShortcut?) -> Unit,
    onDismissAddAppsToFolder: () -> Unit,
    onAddShortcutsToFolder: (Long, List<LauncherShortcut>) -> Unit,
    onDismissFullListPicker: () -> Unit,
    onAddToDockSlot: (Int, LauncherShortcut) -> Unit,
    onRemoveFolderItem: (Long, LauncherShortcut) -> Unit,
    onReorderFolderItems: (Long, List<LauncherShortcut>) -> Unit,
    onDismissRearrangeFolder: () -> Unit,
    showDockSetupPrompt: Boolean = false,
    onConfirmPopulateDock: () -> Unit = {},
    onDismissDockSetup: () -> Unit = {}
) {
    // --- 1. CONTEXT MENU DIALOG ---
    if (showHomeScreenContextMenu) {
        HomeScreenContextMenu(
            settings = settings,
            selectedDockSlotIndex = selectedDockSlotIndex,
            selectedDockContent = selectedDockContent,
            onDismiss = onDismissContextMenu,
            onOpenFolder = onOpenFolder,
            onRenameFolderRequest = onRenameFolderRequest,
            onAddAppsToFolderRequest = onAddAppsToFolderRequest,
            onRearrangeFolderRequest = onRearrangeFolderRequest,
            onConfirmDockRemovalRequest = onConfirmDockRemovalRequest,
            onCreateFolderAtSlotRequest = onCreateFolderAtSlotRequest,
            onAddShortcutToSlotRequest = onAddShortcutToSlotRequest,
            onShortcutClick = onShortcutClick,
            onOpenSettings = onOpenSettings,
            onOpenWallpaper = onOpenWallpaper,
            onOpenWidgetConfiguration = onOpenWidgetConfiguration,
            onRenamePinnedShortcutRequest = onRenamePinnedShortcutRequest,
            onHideAppShortcut = onHideAppShortcut,
            onResetAppShortcuts = onResetAppShortcuts
        )
    }

    // --- 2. DOCK REMOVAL CONFIRMATION DIALOG ---
    confirmRemovalSlotIndex?.let { slotIdx ->
        DockRemovalConfirmDialog(
            itemName = confirmRemovalItemName,
            slotIndex = slotIdx,
            uiStyle = settings.uiStyle,
            onDismiss = onDismissConfirmRemoval,
            onConfirm = onConfirmRemoveDockSlot
        )
    }

    // --- 3. FOLDER RENAME DIALOG ---
    showFolderRenameTarget?.let { folder ->
        FolderRenameDialog(
            folder = folder,
            uiStyle = settings.uiStyle,
            onDismiss = onDismissFolderRename,
            onRename = onRenameFolder
        )
    }

    // --- 3B. PINNED SHORTCUT RENAME DIALOG ---
    showPinnedShortcutRenameTarget?.let { shortcut ->
        com.example.ui.components.dialogs.RenamePinnedShortcutDialog(
            initialName = shortcut.label,
            uiStyle = settings.uiStyle,
            onDismiss = { onDismissPinnedShortcutRename?.invoke() },
            onSave = { newName ->
                onRenamePinnedShortcut?.invoke(shortcut.pinnedId, newName)
                onDismissPinnedShortcutRename?.invoke()
            }
        )
    }

    // --- 4. FOLDER CREATION DIALOG ---
    showFolderCreationSlot?.let { slotIdx ->
        val initialShortcut = folderCreationInitialShortcut
            ?: (selectedDockContent as? DockSlotContent.SingleShortcut)?.shortcut
        FolderCreationDialog(
            slotIndex = slotIdx,
            initialShortcut = initialShortcut,
            uiStyle = settings.uiStyle,
            onDismiss = onDismissFolderCreation,
            onCreateFolder = onCreateFolderInDock
        )
    }

    // --- 5. ADD APPS TO EXISTING FOLDER DIALOG ---
    activeFolderForAdding?.let { folder ->
        AddAppsToFolderDialog(
            folder = folder,
            allShortcuts = allShortcuts,
            installedApps = installedApps,
            settings = settings,
            onDismiss = onDismissAddAppsToFolder,
            onAddShortcuts = onAddShortcutsToFolder
        )
    }

    // --- 6. FULL LIST SHORTCUT PICKER FOR EMPTY DOCK SLOT ---
    showFullListPickerIndex?.let { slotIndex ->
        DockShortcutPickerDialog(
            slotIndex = slotIndex,
            settings = settings,
            allShortcuts = allShortcuts,
            installedApps = installedApps,
            onDismiss = onDismissFullListPicker,
            onShortcutSelected = onAddToDockSlot
        )
    }

    // --- 7. OPENED FOLDER DIALOG ---
    if (activeFolder != null) {
        FolderDialog(
            folder = activeFolder,
            settings = settings,
            notificationPackages = notificationPackages,
            anchorBoundsInScreen = activeFolderAnchorBounds,
            onDismiss = onCloseFolder,
            onShortcutClick = onShortcutClick,
            onRemoveItem = { item ->
                onRemoveFolderItem(activeFolder.folderId, item)
            },
            onReorderItems = { folderId, newOrder ->
                onReorderFolderItems(folderId, newOrder)
            },
            onAddMoreApps = { folder ->
                onAddAppsToFolderRequest(folder)
            },
            onRenamePinnedShortcut = onRenamePinnedShortcut,
            onHideAppShortcut = onHideAppShortcut,
            onResetAppShortcuts = onResetAppShortcuts
        )
    }

    // --- 8. REARRANGE / EDIT FOLDER DIALOG ---
    rearrangeTargetFolder?.let { folder ->
        RearrangeFolderDialog(
            folder = folder,
            settings = settings,
            onDismiss = onDismissRearrangeFolder,
            onSaveLayout = { newOrder ->
                onReorderFolderItems(folder.folderId, newOrder)
                onDismissRearrangeFolder()
            }
        )
    }

    // --- 9. DOCK SETUP FIRST-LAUNCH CONFIRMATION DIALOG ---
    if (showDockSetupPrompt) {
        DockSetupConfirmationDialog(
            uiStyle = settings.uiStyle,
            onConfirmPopulate = onConfirmPopulateDock,
            onKeepEmpty = onDismissDockSetup
        )
    }
}
