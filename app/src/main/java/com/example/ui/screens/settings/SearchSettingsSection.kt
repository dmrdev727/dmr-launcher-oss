package com.example.ui.screens.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.ui.screens.search.SearchFilterCategory

/**
 * Spoke: Search Settings
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSearchContent(
    draftSettings: LauncherSettings,
    bottomBlankSpaceDp: Dp = 24.dp,
    onSettingsChange: (LauncherSettings) -> Unit
) {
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
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = LauncherUiShapes.getContainerShape(draftSettings.uiStyle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                SettingsSwitchItem(
                    title = stringResource(R.string.search_history_title),
                    subtitle = stringResource(R.string.search_history_subtitle),
                    checked = draftSettings.enableSearchHistory,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(enableSearchHistory = value))
                    }
                )
                if (draftSettings.enableSearchHistory) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSliderItem(
                        title = stringResource(R.string.search_history_quantity_title),
                        subtitle = stringResource(R.string.search_history_quantity_subtitle),
                        value = draftSettings.searchHistoryQuantity.coerceIn(3, 25).toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(searchHistoryQuantity = valFloat.toInt().coerceIn(3, 25)))
                        },
                        valueRange = 3f..25f,
                        steps = 21,
                        stepIncrement = 1f,
                        displayValue = draftSettings.searchHistoryQuantity.coerceIn(3, 25).toString(),
                        uiStyle = draftSettings.uiStyle
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SettingsSwitchItem(
                    title = stringResource(R.string.search_swipe_to_search_title),
                    subtitle = stringResource(R.string.search_swipe_to_search_subtitle),
                    checked = draftSettings.enableSwipeToSearch,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(enableSwipeToSearch = value))
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = stringResource(R.string.search_enter_action_title),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.search_enter_action_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                val searchEnterOptions = listOf(
                    "Disabled" to stringResource(R.string.search_enter_action_disabled),
                    "Launch Top Local Result" to stringResource(R.string.search_enter_action_top_local),
                    "Launch Web Search" to stringResource(R.string.search_enter_action_web),
                    "Both: Local Then Web" to stringResource(R.string.search_enter_action_both)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    searchEnterOptions.forEach { (opt, label) ->
                        val isSelected = draftSettings.searchEnterKeyAction.equals(opt, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSettingsChange(draftSettings.copy(searchEnterKeyAction = opt))
                            },
                            label = { Text(label) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                SettingsSwitchItem(
                    title = stringResource(R.string.search_hide_filters_title),
                    subtitle = stringResource(R.string.search_hide_filters_subtitle),
                    checked = !draftSettings.showSearchFilterBar,
                    onCheckedChange = { hideFilters ->
                        onSettingsChange(draftSettings.copy(showSearchFilterBar = !hideFilters))
                    },
                    uiStyle = draftSettings.uiStyle,
                    modifier = Modifier.testTag("search_hide_filters_switch")
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = stringResource(R.string.search_result_filters_title),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.search_result_filters_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                val visibleFilterCategories = SearchFilterCategory.entries.filter { category ->
                    draftSettings.enableSearchHistory || category != SearchFilterCategory.SEARCH_HISTORY
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_result_filters_row")
                ) {
                    visibleFilterCategories.forEach { category ->
                        val isSelected = category.isEnabled(draftSettings)
                        val localizedLabel = stringResource(category.labelResId)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSettingsChange(category.toggle(draftSettings)) },
                            label = { Text(localizedLabel) },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = stringResource(R.string.search_filter_enabled_cd, localizedLabel),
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
                                .testTag("settings_${category.testTag}")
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
