package com.example.ui.screens.website

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.WebsiteShortcutEntity
import com.example.ui.components.HexColorInputField
import com.example.ui.theme.LauncherUiShapes
import com.example.ui.theme.normalizeSixDigitHexOrNull
import com.example.ui.theme.parseHexColor

/**
 * Modular dialog composable for editing an existing website shortcut's title, URL,
 * category assignment, and icon colour swatch.
 */
@Composable
fun EditWebsiteShortcutDialog(
    shortcut: WebsiteShortcutEntity,
    initialCategoryId: Long?,
    settings: LauncherSettings,
    categories: List<AppCategoryEntity>,
    categoryNameMap: Map<Long, String>,
    onConfirm: (id: Long, title: String, url: String, colorHex: String, categoryId: Long?) -> Unit,
    onDismiss: () -> Unit,
    onRecordRecentColor: (String) -> Unit = {}
) {
    var editTitleText by remember { mutableStateOf(shortcut.title) }
    var editUrlText by remember { mutableStateOf(shortcut.url) }
    var editColorHex by remember { mutableStateOf(shortcut.iconColorHex) }
    var customColorHexInput by remember { mutableStateOf(shortcut.iconColorHex) }
    var editCategoryId by remember { mutableStateOf(initialCategoryId) }
    var editCategoryDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
        title = { Text(stringResource(R.string.dialog_edit_website_shortcut)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = editTitleText,
                    onValueChange = { editTitleText = it },
                    label = { Text(stringResource(R.string.shortcut_title_label)) },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = editUrlText,
                    onValueChange = { editUrlText = it },
                    label = { Text(stringResource(R.string.website_shortcuts_edit_url_label)) },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Category Selector in Edit Dialog
                val selectedCategoryName = categoryNameMap[editCategoryId]
                val displaySelectedCategory = if (selectedCategoryName == null || selectedCategoryName == "Uncategorised") {
                    stringResource(R.string.drawer_tab_uncategorised)
                } else {
                    selectedCategoryName
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = displaySelectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.shortcut_category_label)) },
                        trailingIcon = {
                            IconButton(onClick = { editCategoryDropdownExpanded = true }) {
                                Icon(
                                    imageVector = if (editCategoryDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.website_shortcuts_select_category)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editCategoryDropdownExpanded = true }
                    )
                    DropdownMenu(
                        expanded = editCategoryDropdownExpanded,
                        onDismissRequest = { editCategoryDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.drawer_tab_uncategorised)) },
                            onClick = {
                                editCategoryId = null
                                editCategoryDropdownExpanded = false
                            }
                        )
                        categories.filter { it.id != -1L && it.name != "Uncategorised" }.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    editCategoryId = cat.id
                                    editCategoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.website_shortcuts_icon_colour),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(WEBSITE_COLOR_SWATCHES, key = { it }) { colorHex ->
                        val color = parseHexColor(colorHex, Color.Gray)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (editColorHex.equals(colorHex, ignoreCase = true)) 3.dp else 1.dp,
                                    color = if (editColorHex.equals(colorHex, ignoreCase = true)) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    editColorHex = colorHex
                                    customColorHexInput = colorHex
                                }
                        ) {
                            if (editColorHex.equals(colorHex, ignoreCase = true)) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.website_shortcuts_colour_selected),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HexColorInputField(
                    value = customColorHexInput,
                    onValueChange = { input ->
                        customColorHexInput = input
                        normalizeSixDigitHexOrNull(input)?.let { validHex ->
                            editColorHex = validHex
                        }
                    },
                    label = stringResource(R.string.website_shortcuts_custom_hex_label),
                    entityName = stringResource(R.string.colour_creator_entity_website_shortcut_icon),
                    presets = WEBSITE_COLOR_PRESET_PAIRS,
                    recentColorsHex = settings.recentCustomColorsHex,
                    uiStyle = settings.uiStyle,
                    fallbackColor = parseHexColor(editColorHex, MaterialTheme.colorScheme.primary),
                    shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                    fieldTestTag = "website_edit_hex_input",
                    creatorButtonTestTag = "website_edit_colour_creator_button",
                    onColorCreated = { createdHex ->
                        customColorHexInput = createdHex
                        editColorHex = createdHex
                        onRecordRecentColor(createdHex)
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (editTitleText.isNotBlank() && editUrlText.isNotBlank()) {
                        onConfirm(shortcut.id, editTitleText.trim(), editUrlText.trim(), editColorHex, editCategoryId)
                    }
                },
                enabled = editTitleText.isNotBlank() && editUrlText.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save_changes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
