package com.example.ui.screens.website

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.example.ui.components.accessibleFocusBorder
import com.example.util.NavigationKeyHelper
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.ui.components.HexColorInputField
import com.example.ui.theme.LauncherUiShapes
import com.example.ui.theme.normalizeSixDigitHexOrNull
import com.example.ui.theme.parseHexColor

val WEBSITE_COLOR_SWATCHES = listOf(
    "#6366F1", // Indigo
    "#10B981", // Emerald
    "#F59E0B", // Amber
    "#EF4444", // Crimson
    "#8B5CF6", // Purple
    "#EC4899", // Pink
    "#3B82F6", // Blue
    "#14B8A6", // Teal
    "#D0BCFF", // Lavender
    "#E2E8F0"  // Slate Light
)

val WEBSITE_COLOR_PRESET_PAIRS = listOf(
    "#6366F1" to "Indigo",
    "#10B981" to "Emerald",
    "#F59E0B" to "Amber",
    "#EF4444" to "Crimson",
    "#8B5CF6" to "Purple",
    "#EC4899" to "Pink",
    "#3B82F6" to "Blue",
    "#14B8A6" to "Teal",
    "#D0BCFF" to "Lavender",
    "#E2E8F0" to "Slate Light"
)

/**
 * Modular card composable rendering the "Create New Website Shortcut" creation form.
 * Encapsulates title, URL input, optional category dropdown, colour swatches, Hex field, and submission.
 */
@Composable
fun CreateWebsiteShortcutCard(
    settings: LauncherSettings,
    categories: List<AppCategoryEntity>,
    categoryNameMap: Map<Long, String>,
    onAddShortcut: (title: String, url: String, colorHex: String, categoryId: Long?) -> Unit,
    onClearFocus: () -> Unit,
    modifier: Modifier = Modifier,
    onRecordRecentColor: (String) -> Unit = {}
) {
    var titleText by remember { mutableStateOf("") }
    var urlText by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf("#6366F1") }
    var customColorHexInput by remember { mutableStateOf("#6366F1") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = LauncherUiShapes.getContainerShape(settings.uiStyle),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.website_shortcuts_create_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                label = { Text(stringResource(R.string.shortcut_title_label)) },
                placeholder = { Text(stringResource(R.string.website_shortcuts_title_placeholder)) },
                singleLine = true,
                shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                label = { Text(stringResource(R.string.website_shortcuts_url_label)) },
                placeholder = { Text(stringResource(R.string.website_shortcuts_url_placeholder)) },
                singleLine = true,
                shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Category Selector Dropdown
            val selectedCategoryName = categoryNameMap[selectedCategoryId]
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
                    label = { Text(stringResource(R.string.shortcut_category_optional)) },
                    trailingIcon = {
                        IconButton(onClick = { categoryDropdownExpanded = true }) {
                            Icon(
                                imageVector = if (categoryDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.website_shortcuts_select_category)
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
                            selectedCategoryId = null
                            categoryDropdownExpanded = false
                        }
                    )
                    categories.filter { it.id != -1L && it.name != "Uncategorised" }.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name) },
                            onClick = {
                                selectedCategoryId = cat.id
                                categoryDropdownExpanded = false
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
                    val swatchInteraction = remember { MutableInteractionSource() }
                    val isSwatchFocused by swatchInteraction.collectIsFocusedAsState()

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .accessibleFocusBorder(shape = CircleShape, isFocused = isSwatchFocused)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selectedColorHex == colorHex) 3.dp else 1.dp,
                                color = if (selectedColorHex == colorHex) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = CircleShape
                            )
                            .onPreviewKeyEvent { event ->
                                if (NavigationKeyHelper.isSelectAction(event)) {
                                    selectedColorHex = colorHex
                                    customColorHexInput = colorHex
                                    true
                                } else false
                            }
                            .clickable(interactionSource = swatchInteraction, indication = null) {
                                selectedColorHex = colorHex
                                customColorHexInput = colorHex
                            }
                    ) {
                        if (selectedColorHex.equals(colorHex, ignoreCase = true)) {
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
                        selectedColorHex = validHex
                    }
                },
                label = stringResource(R.string.website_shortcuts_custom_hex_label),
                entityName = stringResource(R.string.colour_creator_entity_website_shortcut_icon),
                presets = WEBSITE_COLOR_PRESET_PAIRS,
                recentColorsHex = settings.recentCustomColorsHex,
                uiStyle = settings.uiStyle,
                fallbackColor = parseHexColor(selectedColorHex, MaterialTheme.colorScheme.primary),
                shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                fieldTestTag = "website_create_hex_input",
                creatorButtonTestTag = "website_create_colour_creator_button",
                onColorCreated = { createdHex ->
                    customColorHexInput = createdHex
                    selectedColorHex = createdHex
                    onRecordRecentColor(createdHex)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            val buttonInteraction = remember { MutableInteractionSource() }
            val isButtonFocused by buttonInteraction.collectIsFocusedAsState()

            Button(
                onClick = {
                    if (titleText.isNotBlank() && urlText.isNotBlank()) {
                        onClearFocus()
                        onAddShortcut(titleText.trim(), urlText.trim(), selectedColorHex, selectedCategoryId)
                        titleText = ""
                        urlText = ""
                        selectedCategoryId = null
                    }
                },
                enabled = titleText.isNotBlank() && urlText.isNotBlank(),
                interactionSource = buttonInteraction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .accessibleFocusBorder(shape = RoundedCornerShape(12.dp), isFocused = isButtonFocused)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = stringResource(R.string.action_add))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.website_shortcuts_add_button))
            }
        }
    }
}
