package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut

/**
 * Checklist dialog allowing users to select and add multiple applications
 * or website shortcuts to a Dock Folder simultaneously.
 */
@Composable
fun AddAppsToFolderDialog(
    folder: DockSlotContent.Folder,
    allShortcuts: List<LauncherShortcut>,
    installedApps: List<LauncherShortcut.App>,
    settings: LauncherSettings? = null,
    onDismiss: () -> Unit,
    onAddShortcuts: (folderId: Long, shortcuts: List<LauncherShortcut>) -> Unit
) {
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    val clearFocusAndDismiss = {
        try {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        onDismiss()
    }

    val effectiveUiStyle = settings?.uiStyle ?: "Rounded"

    var searchQuery by remember { mutableStateOf("") }
    var selectedShortcuts by remember { mutableStateOf<Set<LauncherShortcut>>(emptySet()) }

    val fullCandidates = remember(allShortcuts, installedApps) {
        val list = if (allShortcuts.isNotEmpty()) allShortcuts else installedApps
        list.distinctBy { it.id }.sortedBy { it.label.lowercase() }
    }

    val existingItemIds = remember(folder) {
        folder.items.map { it.id }.toSet()
    }

    val filteredCandidates = remember(searchQuery, fullCandidates) {
        if (searchQuery.isBlank()) {
            fullCandidates
        } else {
            fullCandidates.filter { it.label.contains(searchQuery, ignoreCase = true) }
        }
    }

    val availableToAdd = remember(filteredCandidates, existingItemIds) {
        filteredCandidates.filter { it.id !in existingItemIds }
    }

    Dialog(
        onDismissRequest = clearFocusAndDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = LauncherUiShapes.getDialogShape(effectiveUiStyle),
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.add_to_folder_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = pluralStringResource(R.plurals.add_to_folder_subtitle, selectedShortcuts.size, folder.name, selectedShortcuts.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = clearFocusAndDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.add_to_folder_search_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.action_clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(effectiveUiStyle),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Quick selection controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.add_to_folder_items_count, filteredCandidates.size, filteredCandidates.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row {
                        if (availableToAdd.isNotEmpty()) {
                            val allFilteredSelected = availableToAdd.all { it in selectedShortcuts }
                            TextButton(
                                onClick = {
                                    selectedShortcuts = if (allFilteredSelected) {
                                        selectedShortcuts - availableToAdd.toSet()
                                    } else {
                                        selectedShortcuts + availableToAdd.toSet()
                                    }
                                }
                            ) {
                                Text(
                                    stringResource(
                                        if (allFilteredSelected) R.string.action_deselect_all else R.string.action_select_all
                                    )
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // Items list
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (filteredCandidates.isEmpty()) {
                        item {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.add_to_folder_no_matches),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = filteredCandidates,
                            key = { it.id }
                        ) { shortcut ->
                            val isAlreadyInFolder = shortcut.id in existingItemIds
                            val isChecked = shortcut in selectedShortcuts || isAlreadyInFolder

                            Surface(
                                color = if (isChecked && !isAlreadyInFolder) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                                },
                                shape = LauncherUiShapes.getItemShape(effectiveUiStyle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isAlreadyInFolder) {
                                        selectedShortcuts = if (shortcut in selectedShortcuts) {
                                            selectedShortcuts - shortcut
                                        } else {
                                            selectedShortcuts + shortcut
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        enabled = !isAlreadyInFolder,
                                        onCheckedChange = { checked ->
                                            selectedShortcuts = if (checked) {
                                                selectedShortcuts + shortcut
                                            } else {
                                                selectedShortcuts - shortcut
                                            }
                                        }
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    AppIconView(
                                        shortcut = shortcut,
                                        showLabel = false,
                                        iconSize = 36.dp,
                                        enableAdaptiveIcons = settings?.enableAdaptiveIcons ?: true,
                                        adaptiveIconShape = settings?.adaptiveIconShape ?: "System",
                                        enableThemedAdaptiveIcons = settings?.enableThemedAdaptiveIcons ?: false,
                                        onClick = {
                                            if (!isAlreadyInFolder) {
                                                selectedShortcuts = if (shortcut in selectedShortcuts) {
                                                    selectedShortcuts - shortcut
                                                } else {
                                                    selectedShortcuts + shortcut
                                                }
                                            }
                                        }
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = shortcut.label,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = if (isChecked && !isAlreadyInFolder) FontWeight.SemiBold else FontWeight.Normal
                                            ),
                                            color = if (isAlreadyInFolder) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (isAlreadyInFolder) {
                                            Text(
                                                text = stringResource(R.string.add_to_folder_already_in_folder),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                        } else if (shortcut is LauncherShortcut.WebShortcut) {
                                            Text(
                                                text = stringResource(R.string.add_to_folder_website_shortcut_format, shortcut.url),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = clearFocusAndDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }

                    Button(
                        enabled = selectedShortcuts.isNotEmpty(),
                        onClick = {
                            try {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                            onAddShortcuts(folder.folderId, selectedShortcuts.toList())
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (selectedShortcuts.isEmpty()) {
                                stringResource(R.string.action_add)
                            } else {
                                pluralStringResource(R.plurals.add_to_folder_add_count, selectedShortcuts.size, selectedShortcuts.size)
                            }
                        )
                    }
                }
            }
        }
    }
}
