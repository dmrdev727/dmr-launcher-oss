package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import com.example.R
import com.example.data.model.LauncherSettings

/**
 * Spoke: Dock Layout Settings
 */
@Composable
fun SettingsDockLayoutContent(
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
                // Show Swipe Up Indicator Toggle
                SettingsSwitchItem(
                    title = stringResource(R.string.dock_swipe_indicator_title),
                    subtitle = stringResource(R.string.dock_swipe_indicator_subtitle),
                    checked = draftSettings.showSwipeUpIndicator,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(showSwipeUpIndicator = value))
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Navigation Buttons Under Dock
                Text(
                    text = stringResource(R.string.dock_nav_buttons_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dock_nav_buttons_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                val navModes = listOf(
                    "DISABLED" to stringResource(R.string.nav_mode_disabled),
                    "DRAWER_ONLY" to stringResource(R.string.nav_mode_drawer_only),
                    "SEARCH_ONLY" to stringResource(R.string.nav_mode_search_only),
                    "BOTH" to stringResource(R.string.nav_mode_both)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    navModes.forEach { (modeKey, modeTitle) ->
                        val isSelected = draftSettings.homeDockButtonsMode.equals(modeKey, ignoreCase = true)
                        Surface(
                            shape = LauncherUiShapes.getItemShape(draftSettings.uiStyle),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onSettingsChange(draftSettings.copy(homeDockButtonsMode = modeKey))
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)
                            ) {
                                Text(
                                    text = modeTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Hide Empty Dock Location Icon Toggle
                SettingsSwitchItem(
                    title = stringResource(R.string.dock_hide_empty_icon_title),
                    subtitle = stringResource(R.string.dock_hide_empty_icon_subtitle),
                    checked = draftSettings.hideEmptyDockIcon,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(hideEmptyDockIcon = value))
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Disable Empty Dock Location Tap Toggle
                SettingsSwitchItem(
                    title = stringResource(R.string.dock_disable_empty_tap_title),
                    subtitle = stringResource(R.string.dock_disable_empty_tap_subtitle),
                    checked = draftSettings.disableEmptyDockTap,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(disableEmptyDockTap = value))
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                SettingsSliderItem(
                    title = stringResource(R.string.dock_rows_title),
                    value = draftSettings.dockRowCount.toFloat(),
                    onValueChange = { valFloat ->
                        onSettingsChange(draftSettings.copy(dockRowCount = valFloat.toInt()))
                    },
                    valueRange = 0f..10f,
                    steps = 9,
                    stepIncrement = 1f,
                    displayValue = draftSettings.dockRowCount.toString(),
                    uiStyle = draftSettings.uiStyle
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingsSliderItem(
                    title = stringResource(R.string.dock_columns_per_row_title),
                    value = draftSettings.dockSlotCount.toFloat(),
                    onValueChange = { valFloat ->
                        onSettingsChange(draftSettings.copy(dockSlotCount = valFloat.toInt()))
                    },
                    valueRange = 3f..7f,
                    steps = 3,
                    stepIncrement = 1f,
                    displayValue = draftSettings.dockSlotCount.toString(),
                    uiStyle = draftSettings.uiStyle
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingsSliderItem(
                    title = stringResource(R.string.dock_lower_padding_title),
                    value = draftSettings.dockBottomPaddingDp.toFloat(),
                    onValueChange = { valFloat ->
                        onSettingsChange(draftSettings.copy(dockBottomPaddingDp = valFloat.toInt()))
                    },
                    valueRange = 0f..64f,
                    steps = 15,
                    stepIncrement = 4f,
                    displayValue = stringResource(R.string.dock_padding_dp_format, draftSettings.dockBottomPaddingDp),
                    uiStyle = draftSettings.uiStyle
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingsSliderItem(
                    title = stringResource(R.string.dock_folder_columns_title),
                    value = draftSettings.folderColumns.toFloat(),
                    onValueChange = { valFloat ->
                        onSettingsChange(draftSettings.copy(folderColumns = valFloat.toInt()))
                    },
                    valueRange = 1f..10f,
                    steps = 8,
                    stepIncrement = 1f,
                    displayValue = draftSettings.folderColumns.toString(),
                    uiStyle = draftSettings.uiStyle,
                    modifier = Modifier.testTag("folder_columns_slider")
                )
            }
        }

        }

        SettingsBottomSpacer(bottomBlankSpaceDp)
    }
}
