package com.example.ui.screens.search

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings

/**
 * Filter categories available for customising search results in DMR Launcher.
 *
 * Each category controls the visibility of an entire result domain both when the search box is
 * empty and when the user types a query.
 */
enum class SearchFilterCategory(
    val label: String,
    @StringRes val labelResId: Int,
    val isEnabled: (LauncherSettings) -> Boolean,
    val toggle: (LauncherSettings) -> LauncherSettings,
    val testTag: String
) {
    SEARCH_HISTORY(
        label = "Search History",
        labelResId = R.string.search_filter_history,
        isEnabled = { it.searchFilterShowHistory },
        toggle = { it.copy(searchFilterShowHistory = !it.searchFilterShowHistory) },
        testTag = "filter_chip_search_history"
    ),
    APPS(
        label = "Apps",
        labelResId = R.string.search_filter_apps,
        isEnabled = { it.searchFilterShowApps },
        toggle = { it.copy(searchFilterShowApps = !it.searchFilterShowApps) },
        testTag = "filter_chip_apps"
    ),
    APP_SHORTCUTS(
        label = "App Shortcuts",
        labelResId = R.string.search_filter_app_shortcuts,
        isEnabled = { it.searchFilterShowAppShortcuts },
        toggle = { it.copy(searchFilterShowAppShortcuts = !it.searchFilterShowAppShortcuts) },
        testTag = "filter_chip_app_shortcuts"
    ),
    LAUNCHER_SETTINGS(
        label = "Launcher Settings",
        labelResId = R.string.search_filter_launcher_settings,
        isEnabled = { it.searchFilterShowLauncherSettings },
        toggle = { it.copy(searchFilterShowLauncherSettings = !it.searchFilterShowLauncherSettings) },
        testTag = "filter_chip_launcher_settings"
    ),
    DEVICE_SETTINGS(
        label = "Device Settings",
        labelResId = R.string.search_filter_device_settings,
        isEnabled = { it.searchFilterShowDeviceSettings },
        toggle = { it.copy(searchFilterShowDeviceSettings = !it.searchFilterShowDeviceSettings) },
        testTag = "filter_chip_device_settings"
    ),
    APP_ACTIVITIES(
        label = "App Activities",
        labelResId = R.string.search_filter_app_activities,
        isEnabled = { it.searchFilterShowAppActivities },
        toggle = { it.copy(searchFilterShowAppActivities = !it.searchFilterShowAppActivities) },
        testTag = "filter_chip_app_activities"
    ),
    WEB_SEARCH(
        label = "Web Search",
        labelResId = R.string.search_filter_web_search,
        isEnabled = { it.searchFilterShowWebSearch },
        toggle = { it.copy(searchFilterShowWebSearch = !it.searchFilterShowWebSearch) },
        testTag = "filter_chip_web_search"
    )
}

/**
 * Horizontal filter bar positioned below the search input field.
 *
 * Remains visible at all times (like the search bar) allowing the user to instantaneously toggle
 * visibility of individual sections. Selections persist across search sessions in LauncherSettings.
 *
 * Toggling categories triggers proactive memory management in the ViewModel (unloading deep activities
 * and dynamic shortcuts from heap memory when disabled).
 */
@Composable
fun SearchCategoryFilterBar(
    settings: LauncherSettings,
    onToggleFilter: ((LauncherSettings) -> LauncherSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .testTag("search_category_filter_bar"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchFilterCategory.entries.forEach { category ->
                val active = category.isEnabled(settings)
                val localizedLabel = stringResource(category.labelResId)
                FilterChip(
                    selected = active,
                    onClick = { onToggleFilter(category.toggle) },
                    label = {
                        Text(
                            text = localizedLabel,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = if (active) {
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
                    modifier = Modifier.testTag(category.testTag)
                )
            }
        }
}
