package com.example.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView

/**
 * Dialog prompting confirmation before removing a designated item or folder from the Dock.
 */
@Composable
fun DockRemovalConfirmDialog(
    itemName: String?,
    slotIndex: Int,
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onConfirm: (slotIndex: Int) -> Unit
) {
    val displayName = itemName ?: stringResource(R.string.dock_item_generic_label)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.dialog_confirm_removal_title)) },
        text = { Text(stringResource(R.string.dialog_confirm_removal_dock_msg, displayName)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(slotIndex)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Modal dialogue to rename an existing folder in the dock.
 */
@Composable
fun FolderRenameDialog(
    folder: DockSlotContent.Folder,
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onRename: (folderId: Long, newName: String) -> Unit
) {
    var renameInput by remember(folder.folderId) { mutableStateOf(folder.name) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = LauncherUiShapes.getDialogShape(uiStyle),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.dock_dialog_rename_folder_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text(stringResource(R.string.dock_dialog_folder_name_label)) },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(uiStyle),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (renameInput.isNotBlank()) {
                                onRename(folder.folderId, renameInput.trim())
                            }
                            onDismiss()
                        }
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

/**
 * Modal dialogue to create a new folder at a designated dock location.
 */
@Composable
fun FolderCreationDialog(
    slotIndex: Int,
    initialShortcut: LauncherShortcut?,
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onCreateFolder: (slotIndex: Int, folderName: String, initialShortcut: LauncherShortcut?) -> Unit
) {
    var folderNameInput by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val defaultFolderName = stringResource(R.string.dock_default_folder_name)
        Surface(
            shape = LauncherUiShapes.getDialogShape(uiStyle),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.dock_dialog_create_folder_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = folderNameInput,
                    onValueChange = { folderNameInput = it },
                    label = { Text(stringResource(R.string.dock_dialog_create_folder_hint)) },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(uiStyle),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        onCreateFolder(slotIndex, folderNameInput.ifBlank { defaultFolderName }, initialShortcut)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.dock_dialog_create_folder_action))
                }
            }
        }
    }
}

/**
 * Picker dialogue allowing users to assign an application or website shortcut to an empty dock slot.
 */
@Composable
fun DockShortcutPickerDialog(
    slotIndex: Int,
    settings: LauncherSettings,
    allShortcuts: List<LauncherShortcut>,
    installedApps: List<LauncherShortcut.App>,
    onDismiss: () -> Unit,
    onShortcutSelected: (slotIndex: Int, shortcut: LauncherShortcut) -> Unit
) {
    val shortcutList = remember(allShortcuts, installedApps) {
        val list = if (allShortcuts.isNotEmpty()) allShortcuts else installedApps
        list.distinctBy { it.id }.sortedBy { it.label.lowercase() }
    }
    var searchQuery by remember { mutableStateOf("") }
    val filteredShortcuts = remember(searchQuery, shortcutList) {
        if (searchQuery.isBlank()) shortcutList
        else shortcutList.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.dock_add_to_slot_format, slotIndex + 1),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.dock_add_shortcut_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.dock_search_shortcuts_placeholder)) },
                    shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(
                        items = filteredShortcuts,
                        key = { it.id }
                    ) { shortcut ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(LauncherUiShapes.getItemShape(settings.uiStyle))
                                .clickable {
                                    onShortcutSelected(slotIndex, shortcut)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            AppIconView(
                                shortcut = shortcut,
                                showLabel = false,
                                iconSize = 36.dp,
                                enableAdaptiveIcons = settings.enableAdaptiveIcons,
                                enableLegacyAdaptiveIcons = settings.enableLegacyAdaptiveIcons,
                                adaptiveIconShape = settings.adaptiveIconShape,
                                enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
                                onClick = {
                                    onShortcutSelected(slotIndex, shortcut)
                                    onDismiss()
                                }
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = shortcut.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
        }
    }
}
}


