package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.ui.theme.LauncherUiShapes

/**
 * Spoke: Folder Layout Settings.
 * Houses grid columns, Open Folder window positioning, fixed-row height capping,
 * and per-element title bar visibility toggles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsFolderLayoutContent(
    draftSettings: LauncherSettings,
    bottomBlankSpaceDp: Dp = 24.dp,
    onSettingsChange: (LauncherSettings) -> Unit
) {
    val containerShape = LauncherUiShapes.getContainerShape(draftSettings.uiStyle)
    val clampedColumns = draftSettings.folderColumns.coerceIn(1, 10)
    val clampedMaxRows = draftSettings.folderWindowMaxRows.coerceIn(1, 7)
    val isFixedRowsMode = draftSettings.folderWindowHeightMode.equals("FIXED_ROWS", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsSectionHeader(stringResource(R.string.folder_layout_grid_window_header))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = containerShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Folder Grid Columns (1 to 10)
                    SettingsSliderItem(
                        title = stringResource(R.string.dock_folder_columns_title),
                        value = clampedColumns.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(
                                draftSettings.copy(folderColumns = valFloat.toInt().coerceIn(1, 10))
                            )
                        },
                        valueRange = 1f..10f,
                        steps = 8,
                        stepIncrement = 1f,
                        displayValue = clampedColumns.toString(),
                        uiStyle = draftSettings.uiStyle,
                        modifier = Modifier.testTag("folder_columns_slider")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    // Open Folder Window Location
                    Text(
                        text = stringResource(R.string.folder_layout_window_location_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.folder_layout_window_location_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val locationOptions = listOf(
                        "ICON_CENTRED" to stringResource(R.string.folder_location_icon_centred),
                        "LEFT" to stringResource(R.string.folder_location_left),
                        "CENTRE" to stringResource(R.string.folder_location_centre),
                        "RIGHT" to stringResource(R.string.folder_location_right)
                    )
                    val activeLocation = draftSettings.folderWindowLocation.uppercase().let { raw ->
                        when (raw) {
                            "LEFT", "BOTTOM_LEFT" -> "LEFT"
                            "CENTRE", "CENTER", "BOTTOM_CENTRE", "BOTTOM_CENTER" -> "CENTRE"
                            "RIGHT", "BOTTOM_RIGHT" -> "RIGHT"
                            else -> "ICON_CENTRED"
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        locationOptions.forEach { (key, label) ->
                            val isSelected = activeLocation == key
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onSettingsChange(draftSettings.copy(folderWindowLocation = key))
                                },
                                label = { Text(label) },
                                modifier = Modifier
                                    .testTag("folder_location_${key.lowercase()}")
                                    .semantics { role = Role.RadioButton }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    // Open Folder Window Height Mode
                    Text(
                        text = stringResource(R.string.folder_layout_window_height_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.folder_layout_window_height_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val heightOptions = listOf(
                        "ADAPTABLE" to stringResource(R.string.folder_height_adaptable),
                        "FIXED_ROWS" to stringResource(R.string.folder_height_specific_rows)
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        heightOptions.forEach { (modeKey, label) ->
                            val isSelected = if (modeKey == "FIXED_ROWS") isFixedRowsMode else !isFixedRowsMode
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onSettingsChange(draftSettings.copy(folderWindowHeightMode = modeKey))
                                },
                                label = { Text(label) },
                                modifier = Modifier
                                    .testTag("folder_height_mode_${modeKey.lowercase()}")
                                    .semantics { role = Role.RadioButton }
                            )
                        }
                    }

                    AnimatedVisibility(visible = isFixedRowsMode) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            SettingsSliderItem(
                                title = stringResource(R.string.folder_layout_max_rows_title),
                                subtitle = stringResource(R.string.folder_layout_max_rows_subtitle),
                                value = clampedMaxRows.toFloat(),
                                onValueChange = { valFloat ->
                                    onSettingsChange(
                                        draftSettings.copy(folderWindowMaxRows = valFloat.toInt().coerceIn(1, 7))
                                    )
                                },
                                valueRange = 1f..7f,
                                steps = 5,
                                stepIncrement = 1f,
                                displayValue = pluralStringResource(
                                    R.plurals.folder_layout_rows_count_format,
                                    clampedMaxRows,
                                    clampedMaxRows
                                ),
                                uiStyle = draftSettings.uiStyle,
                                modifier = Modifier.testTag("folder_max_rows_slider")
                            )
                        }
                    }
                }
            }

            SettingsSectionHeader(stringResource(R.string.folder_layout_title_bar_header))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = containerShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.folder_layout_title_bar_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val titleBarToggleChips = listOf(
                        TitleBarToggleOption(
                            label = stringResource(R.string.folder_layout_chip_name),
                            isSelected = draftSettings.showFolderTitleName,
                            testTag = "folder_show_name_switch",
                            onToggle = { checked ->
                                onSettingsChange(draftSettings.copy(showFolderTitleName = checked))
                            }
                        ),
                        TitleBarToggleOption(
                            label = stringResource(R.string.folder_layout_chip_add),
                            isSelected = draftSettings.showFolderAddButton,
                            testTag = "folder_show_add_switch",
                            onToggle = { checked ->
                                onSettingsChange(draftSettings.copy(showFolderAddButton = checked))
                            }
                        ),
                        TitleBarToggleOption(
                            label = stringResource(R.string.folder_layout_chip_reorder),
                            isSelected = draftSettings.showFolderReorderButton,
                            testTag = "folder_show_reorder_switch",
                            onToggle = { checked ->
                                onSettingsChange(draftSettings.copy(showFolderReorderButton = checked))
                            }
                        ),
                        TitleBarToggleOption(
                            label = stringResource(R.string.folder_layout_chip_close),
                            isSelected = draftSettings.showFolderCloseButton,
                            testTag = "folder_show_close_switch",
                            onToggle = { checked ->
                                onSettingsChange(draftSettings.copy(showFolderCloseButton = checked))
                            }
                        )
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        titleBarToggleChips.forEach { option ->
                            FilterChip(
                                selected = option.isSelected,
                                onClick = { option.onToggle(!option.isSelected) },
                                label = { Text(option.label) },
                                leadingIcon = if (option.isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .testTag(option.testTag)
                                    .semantics { role = Role.Checkbox }
                            )
                        }
                    }
                }
            }
        }

        SettingsBottomSpacer(bottomBlankSpaceDp)
    }
}

private data class TitleBarToggleOption(
    val label: String,
    val isSelected: Boolean,
    val testTag: String,
    val onToggle: (Boolean) -> Unit
)
