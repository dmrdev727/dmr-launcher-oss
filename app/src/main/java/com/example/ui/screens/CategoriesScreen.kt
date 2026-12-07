package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.components.AssignCategoryItemsDialog
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.manager.CategoryManager
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView

/**
 * DMR Launcher App Category Management Menu:
 * Create, edit, and delete category pages for organizing the App Drawer.
 */
@Composable
fun CategoriesScreen(
    categories: List<AppCategoryEntity>,
    allShortcuts: List<LauncherShortcut> = emptyList(),
    settings: LauncherSettings = LauncherSettings(),
    onAddCategory: (name: String) -> Unit,
    onDeleteCategory: (id: Long) -> Unit,
    onRenameCategory: ((id: Long, newName: String) -> Unit)? = null,
    onMoveCategory: ((id: Long, moveUp: Boolean) -> Unit)? = null,
    onSetAppCategory: (packageName: String, categoryId: Long?) -> Unit = { _, _ -> },
    onBackClick: () -> Unit
) {
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    val clearFocusAndHideKeyboard = {
        try {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    androidx.activity.compose.BackHandler {
        clearFocusAndHideKeyboard()
        onBackClick()
    }

    var categoryNameInput by remember { mutableStateOf("") }
    var activeCategoryForAssigning by remember { mutableStateOf<AppCategoryEntity?>(null) }
    var renamingCategory by remember { mutableStateOf<AppCategoryEntity?>(null) }

    Column(
        modifier = Modifier
            .testTag("categories_screen")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        // Header Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            IconButton(onClick = {
                clearFocusAndHideKeyboard()
                onBackClick()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.category_management_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = LauncherUiShapes.getContainerShape(settings.uiStyle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.category_create_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = categoryNameInput,
                        onValueChange = { categoryNameInput = it },
                        label = { Text(stringResource(R.string.category_name_label)) },
                        placeholder = { Text(stringResource(R.string.category_name_placeholder)) },
                        singleLine = true,
                        shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (categoryNameInput.isNotBlank()) {
                                clearFocusAndHideKeyboard()
                                onAddCategory(categoryNameInput.trim())
                                categoryNameInput = ""
                            }
                        },
                        enabled = categoryNameInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = stringResource(R.string.action_add))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.category_add_button))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = pluralStringResource(R.plurals.category_current_header, categories.size, categories.size),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp)
            )

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(R.string.category_all_uncategorised),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val distinctCategories = remember(categories) { categories.distinctBy { it.id } }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    itemsIndexed(distinctCategories, key = { index, cat -> "cat_${index}_${cat.id}" }) { index, category ->
                        val isUncategorised = category.id == CategoryManager.UNCATEGORISED_CATEGORY_ID
                        val defaultUncategorisedLabel = stringResource(R.string.drawer_tab_uncategorised)
                        val displayName = CategoryManager.resolveDisplayName(
                            category = category,
                            settings = settings,
                            defaultUncategorisedLabel = defaultUncategorisedLabel
                        )
                        val assignedCount = remember(allShortcuts, category.id, isUncategorised) {
                            if (isUncategorised) {
                                allShortcuts.count { it.categoryId == null || it.categoryId == -1L }
                            } else {
                                allShortcuts.count { it.categoryId == category.id }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Reorder buttons (Move Up / Move Down)
                                    IconButton(
                                        onClick = { onMoveCategory?.invoke(category.id, true) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.category_move_up),
                                            tint = if (index > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveCategory?.invoke(category.id, false) },
                                        enabled = index < distinctCategories.size - 1,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.category_move_down),
                                            tint = if (index < distinctCategories.size - 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "$assignedCount",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { renamingCategory = category },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("rename_category_${if (isUncategorised) "uncategorised" else category.id}_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = stringResource(R.string.category_rename_title),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_rename), style = MaterialTheme.typography.labelMedium)
                                    }

                                    if (!isUncategorised) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        OutlinedButton(
                                            onClick = { activeCategoryForAssigning = category },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(stringResource(R.string.action_assign), style = MaterialTheme.typography.labelMedium)
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(onClick = { onDeleteCategory(category.id) }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = stringResource(R.string.category_delete_action),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Rename Category Dialog
    renamingCategory?.let { category ->
        val defaultUncategorisedLabel = stringResource(R.string.drawer_tab_uncategorised)
        val initialRenameText = CategoryManager.resolveDisplayName(
            category = category,
            settings = settings,
            defaultUncategorisedLabel = defaultUncategorisedLabel
        )
        var renameInputText by remember(category, initialRenameText) { mutableStateOf(initialRenameText) }
        AlertDialog(
            onDismissRequest = { renamingCategory = null },
            shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
            title = {
                Text(
                    text = stringResource(R.string.category_rename_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                OutlinedTextField(
                    value = renameInputText,
                    onValueChange = { renameInputText = it },
                    label = { Text(stringResource(R.string.category_name_label)) },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_category_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameInputText.trim()
                        if (trimmed.isNotBlank()) {
                            onRenameCategory?.invoke(category.id, trimmed)
                        }
                        renamingCategory = null
                    },
                    modifier = Modifier.testTag("save_category_rename_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingCategory = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Checklist Dialog for Assigning Apps to a Category
    activeCategoryForAssigning?.let { category ->
        AssignAppsDialog(
            category = category,
            allShortcuts = allShortcuts,
            categories = categories,
            settings = settings,
            onSetAppCategory = onSetAppCategory,
            onDismiss = { activeCategoryForAssigning = null }
        )
    }
}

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

