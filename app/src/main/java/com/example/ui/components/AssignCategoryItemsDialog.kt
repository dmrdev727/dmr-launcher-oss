package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.manager.CategoryManager
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.theme.LauncherUiShapes

/**
 * Full-featured checklist dialog to assign apps and website shortcuts to a specific category.
 * Used identically from both App Category Management screen ("Assign Items")
 * and App Drawer category tab long-press context menu ("Assign Items").
 */
@Composable
fun AssignCategoryItemsDialog(
    category: AppCategoryEntity,
    allShortcuts: List<LauncherShortcut>,
    categories: List<AppCategoryEntity>,
    settings: LauncherSettings = LauncherSettings(),
    onSetAppCategory: (targetKey: String, categoryId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val clearFocusAndDismiss = {
        try {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        onDismiss()
    }

    var searchQuery by remember { mutableStateOf("") }

    val allItems = remember(allShortcuts) {
        allShortcuts.distinctBy { it.id }.sortedBy { it.label.lowercase() }
    }

    val filteredItems = remember(allItems, searchQuery) {
        if (searchQuery.isBlank()) allItems
        else allItems.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
            (it is LauncherShortcut.WebShortcut && it.url.contains(searchQuery, ignoreCase = true))
        }
    }

    val categoryMap = remember(categories) {
        categories.associateBy { it.id }
    }

    val defaultUncategorisedLabel = stringResource(R.string.drawer_tab_uncategorised)
    val categoryDisplayName = CategoryManager.resolveDisplayName(
        category = category,
        settings = settings,
        defaultUncategorisedLabel = defaultUncategorisedLabel
    )

    AlertDialog(
        onDismissRequest = clearFocusAndDismiss,
        shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
        title = {
            Column {
                Text(
                    text = stringResource(R.string.category_assign_items_title, categoryDisplayName),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = stringResource(R.string.category_assign_items_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_apps_and_websites_placeholder)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = stringResource(R.string.action_search))
                    },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                if (filteredItems.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.category_no_items_found),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        itemsIndexed(filteredItems, key = { index, shortcut -> "assign_${index}_${shortcut.id}" }) { _, shortcut ->
                            val isChecked = shortcut.categoryId == category.id
                            val currentCategory = if (shortcut.categoryId != null && shortcut.categoryId != category.id) {
                                categoryMap[shortcut.categoryId]
                            } else null

                            val targetKey = when (shortcut) {
                                is LauncherShortcut.App -> shortcut.id
                                is LauncherShortcut.WebShortcut -> shortcut.id
                                is LauncherShortcut.Pinned -> shortcut.id
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(LauncherUiShapes.getItemShape(settings.uiStyle))
                                    .clickable {
                                        if (isChecked) {
                                            onSetAppCategory(targetKey, null)
                                        } else {
                                            onSetAppCategory(targetKey, category.id)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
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
                                    animationSpeedMultiplier = settings.animationSpeedMultiplier,
                                    onClick = {
                                        if (isChecked) {
                                            onSetAppCategory(targetKey, null)
                                        } else {
                                            onSetAppCategory(targetKey, category.id)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = shortcut.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (shortcut is LauncherShortcut.WebShortcut) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.shortcut_web_badge),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (shortcut is LauncherShortcut.WebShortcut) {
                                        Text(
                                            text = shortcut.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    if (currentCategory != null) {
                                        val localizedCurrentCategoryName = CategoryManager.resolveDisplayName(
                                            category = currentCategory,
                                            settings = settings,
                                            defaultUncategorisedLabel = defaultUncategorisedLabel
                                        )
                                        Text(
                                            text = stringResource(R.string.category_in_category_badge, localizedCurrentCategoryName),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            onSetAppCategory(targetKey, category.id)
                                        } else {
                                            onSetAppCategory(targetKey, null)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = clearFocusAndDismiss) {
                Text(stringResource(R.string.action_done))
            }
        }
    )
}
