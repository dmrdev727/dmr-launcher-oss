package com.example.ui.screens.drawer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.data.model.LauncherSettings
import com.example.ui.components.AssignCategoryItemsDialog
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherShortcut

/**
 * Dialog to edit website shortcut label, url, and category assignment.
 */
@Composable
fun EditWebsiteShortcutDialog(
    webShortcut: LauncherShortcut.WebShortcut,
    categories: List<AppCategoryEntity>,
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onSave: (title: String, url: String, colorHex: String, categoryId: Long?) -> Unit
) {
    var titleInput by remember(webShortcut) { mutableStateOf(webShortcut.label) }
    var urlInput by remember(webShortcut) { mutableStateOf(webShortcut.url) }
    var selectedCategoryOption by remember(webShortcut) { mutableStateOf<Long?>(webShortcut.categoryId) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    val pillShape = LauncherUiShapes.getPillShape(uiStyle)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.dialog_edit_website_shortcut)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(stringResource(R.string.shortcut_title_label)) },
                        singleLine = true,
                        shape = pillShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text(stringResource(R.string.shortcut_url_label)) },
                        singleLine = true,
                        shape = pillShape,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Category Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = categories.find { it.id == selectedCategoryOption }?.name ?: stringResource(R.string.drawer_tab_uncategorised),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.shortcut_category_label)) },
                            shape = pillShape,
                            trailingIcon = {
                                IconButton(onClick = { categoryDropdownExpanded = true }) {
                                    Icon(
                                        imageVector = if (categoryDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.shortcut_category_select_cd)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { categoryDropdownExpanded = true }
                        )
                        DropdownMenu(
                            expanded = categoryDropdownExpanded,
                            onDismissRequest = { categoryDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.drawer_tab_uncategorised)) },
                                onClick = {
                                    selectedCategoryOption = null
                                    categoryDropdownExpanded = false
                                }
                            )
                            categories.filter { it.id != -1L && it.name != "Uncategorised" }.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        selectedCategoryOption = cat.id
                                        categoryDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (titleInput.isNotBlank() && urlInput.isNotBlank()) {
                            onSave(titleInput.trim(), urlInput.trim(), webShortcut.iconColorHex, selectedCategoryOption)
                        }
                    }
                ) {
                    Text(stringResource(R.string.action_save))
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
 * Context menu dialog for category tabs (Move Left, Move Right, Rename, Assign Apps, Delete).
 */
@Composable
fun CategoryTabMenuDialog(
    category: AppCategoryEntity,
    categories: List<AppCategoryEntity>,
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onStartRename: () -> Unit,
    onStartAssignApps: () -> Unit,
    onDeleteCategory: () -> Unit
) {
    val catIndex = categories.indexOfFirst { it.id == category.id }
    val isUncategorised = category.id == -1L || category.name == "Uncategorised"

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Option: Move Left
                if (catIndex > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMoveLeft() }
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.drawer_category_move_left),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.drawer_category_move_left),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    if (catIndex < categories.size - 1 || !isUncategorised) {
                        HorizontalDivider()
                    }
                }

                // Option: Move Right
                if (catIndex >= 0 && catIndex < categories.size - 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMoveRight() }
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.drawer_category_move_right),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.drawer_category_move_right),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    HorizontalDivider()
                }

                    // Option 1: Rename Category Name
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartRename() }
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.drawer_category_rename_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.drawer_category_rename_title),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    if (!isUncategorised) {
                        HorizontalDivider()

                        // Option 2: Assign Items
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStartAssignApps() }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = stringResource(R.string.drawer_category_assign_items),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = stringResource(R.string.drawer_category_assign_items),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        HorizontalDivider()

                        // Option 3: Delete Category
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDeleteCategory() }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.drawer_category_delete_category),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = stringResource(R.string.drawer_category_delete_category),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Long-press blank space context menu in App Drawer.
 */
@Composable
fun DrawerBlankSpaceMenuDialog(
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = {
            Text(
                text = stringResource(R.string.app_drawer_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(LauncherUiShapes.getItemShape(uiStyle))
                        .clickable {
                            onDismiss()
                            onOpenSettings()
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Dialog to rename a category.
 */
@Composable
fun RenameCategoryDialog(
    category: AppCategoryEntity,
    initialName: String,
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onSave: (newName: String) -> Unit
) {
    var renameInputText by remember(category) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.drawer_category_rename_title)) },
        text = {
            OutlinedTextField(
                value = renameInputText,
                onValueChange = { renameInputText = it },
                label = { Text(stringResource(R.string.drawer_category_name_label)) },
                singleLine = true,
                shape = LauncherUiShapes.getPillShape(uiStyle),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = renameInputText.trim()
                    if (trimmed.isNotBlank()) {
                        onSave(trimmed)
                    }
                }
            ) {
                Text(stringResource(R.string.action_save))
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
 * Dialog to batch assign apps and website shortcuts to a specific category.
 * Delegates to the unified AssignCategoryItemsDialog so that both the
 * App Drawer context menu and App Category Management screen offer the exact same experience.
 */
@Composable
fun AssignAppsDialog(
    category: AppCategoryEntity,
    allShortcuts: List<LauncherShortcut>,
    categories: List<AppCategoryEntity>,
    settings: LauncherSettings = LauncherSettings(),
    onSetAppCategory: (targetKey: String, categoryId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    AssignCategoryItemsDialog(
        category = category,
        allShortcuts = allShortcuts,
        categories = categories,
        settings = settings,
        onSetAppCategory = onSetAppCategory,
        onDismiss = onDismiss
    )
}

@Composable
fun AssignAppsDialog(
    category: AppCategoryEntity,
    allShortcuts: List<LauncherShortcut>,
    categories: List<AppCategoryEntity>,
    uiStyle: String,
    onSetAppCategory: (targetKey: String, categoryId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    AssignCategoryItemsDialog(
        category = category,
        allShortcuts = allShortcuts,
        categories = categories,
        settings = LauncherSettings(uiStyle = uiStyle),
        onSetAppCategory = onSetAppCategory,
        onDismiss = onDismiss
    )
}
