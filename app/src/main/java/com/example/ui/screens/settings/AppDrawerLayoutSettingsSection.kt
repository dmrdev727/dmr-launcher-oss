package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.FilterChip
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
import com.example.R
import com.example.data.model.LauncherSettings

/**
 * Spoke: App Drawer Layout Settings
 */
@Composable
fun SettingsAppDrawerLayoutContent(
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
                // App Drawer Search Layout Selector
                Text(
                    text = stringResource(R.string.drawer_search_layout_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = draftSettings.appDrawerSearchPosition == "BOTTOM",
                        onClick = {
                            onSettingsChange(draftSettings.copy(appDrawerSearchPosition = "BOTTOM"))
                        },
                        label = { Text(stringResource(R.string.drawer_search_bar_bottom)) },
                        modifier = Modifier.testTag("app_drawer_search_layout_bottom")
                    )
                    FilterChip(
                        selected = draftSettings.appDrawerSearchPosition == "TOP",
                        onClick = {
                            onSettingsChange(draftSettings.copy(appDrawerSearchPosition = "TOP"))
                        },
                        label = { Text(stringResource(R.string.drawer_search_button_top)) },
                        modifier = Modifier.testTag("app_drawer_search_layout_top")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // App Drawer Page Layout
                Text(
                    text = stringResource(R.string.drawer_page_layout_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = draftSettings.appDrawerPageLayout == "HORIZONTAL",
                        onClick = {
                            onSettingsChange(draftSettings.copy(appDrawerPageLayout = "HORIZONTAL", enableVerticalAppDrawer = false))
                        },
                        label = { Text(stringResource(R.string.drawer_layout_horizontal_short)) }
                    )
                    FilterChip(
                        selected = draftSettings.appDrawerPageLayout == "VERTICAL",
                        onClick = {
                            onSettingsChange(draftSettings.copy(appDrawerPageLayout = "VERTICAL", enableVerticalAppDrawer = true))
                        },
                        label = { Text(stringResource(R.string.drawer_layout_vertical_short)) }
                    )
                    FilterChip(
                        selected = draftSettings.appDrawerPageLayout == "LIST",
                        onClick = {
                            onSettingsChange(draftSettings.copy(appDrawerPageLayout = "LIST", enableVerticalAppDrawer = true))
                        },
                        label = { Text(stringResource(R.string.drawer_layout_list_short)) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (draftSettings.appDrawerPageLayout == "LIST") {
                    SettingsSliderItem(
                        title = stringResource(R.string.drawer_portrait_list_columns),
                        value = draftSettings.portraitListColumns.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(portraitListColumns = valFloat.toInt()))
                        },
                        valueRange = 1f..15f,
                        steps = 14,
                        stepIncrement = 1f,
                        displayValue = draftSettings.portraitListColumns.toString(),
                        uiStyle = draftSettings.uiStyle
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSliderItem(
                        title = stringResource(R.string.drawer_landscape_list_columns),
                        value = draftSettings.landscapeListColumns.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(landscapeListColumns = valFloat.toInt()))
                        },
                        valueRange = 1f..15f,
                        steps = 14,
                        stepIncrement = 1f,
                        displayValue = draftSettings.landscapeListColumns.toString(),
                        uiStyle = draftSettings.uiStyle
                    )
                } else {
                    SettingsSliderItem(
                        title = stringResource(R.string.drawer_portrait_rows),
                        value = draftSettings.portraitAppDrawerRows.toFloat(),
                        onValueChange = { valFloat ->
                            val v = valFloat.toInt()
                            onSettingsChange(draftSettings.copy(portraitAppDrawerRows = v, appDrawerRows = v))
                        },
                        valueRange = 1f..15f,
                        steps = 14,
                        stepIncrement = 1f,
                        displayValue = draftSettings.portraitAppDrawerRows.toString(),
                        uiStyle = draftSettings.uiStyle
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSliderItem(
                        title = stringResource(R.string.drawer_portrait_columns),
                        value = draftSettings.portraitAppDrawerColumns.toFloat(),
                        onValueChange = { valFloat ->
                            val v = valFloat.toInt()
                            onSettingsChange(draftSettings.copy(portraitAppDrawerColumns = v, appDrawerColumns = v))
                        },
                        valueRange = 1f..15f,
                        steps = 14,
                        stepIncrement = 1f,
                        displayValue = draftSettings.portraitAppDrawerColumns.toString(),
                        uiStyle = draftSettings.uiStyle
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSliderItem(
                        title = stringResource(R.string.drawer_landscape_rows),
                        value = draftSettings.landscapeAppDrawerRows.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(landscapeAppDrawerRows = valFloat.toInt()))
                        },
                        valueRange = 1f..15f,
                        steps = 14,
                        stepIncrement = 1f,
                        displayValue = draftSettings.landscapeAppDrawerRows.toString(),
                        uiStyle = draftSettings.uiStyle
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSliderItem(
                        title = stringResource(R.string.drawer_landscape_columns),
                        value = draftSettings.landscapeAppDrawerColumns.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(landscapeAppDrawerColumns = valFloat.toInt()))
                        },
                        valueRange = 1f..15f,
                        steps = 14,
                        stepIncrement = 1f,
                        displayValue = draftSettings.landscapeAppDrawerColumns.toString(),
                        uiStyle = draftSettings.uiStyle
                    )
                }
            }
        }

        }

        SettingsBottomSpacer(bottomBlankSpaceDp)
    }
}
