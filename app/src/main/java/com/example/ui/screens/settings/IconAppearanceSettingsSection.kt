package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView

/**
 * Spoke: Icon & Label Appearance Settings
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsIconAppearanceContent(
    draftSettings: LauncherSettings,
    bottomBlankSpaceDp: Dp = 24.dp,
    onSettingsChange: (LauncherSettings) -> Unit
) {
    val context = LocalContext.current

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
                // Adaptive Icons Options
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_icon_adaptive_icons_title),
                    subtitle = stringResource(R.string.settings_icon_adaptive_icons_subtitle),
                    checked = draftSettings.enableAdaptiveIcons,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(enableAdaptiveIcons = value))
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.settings_icon_shape_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_icon_shape_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                val shapeOptions = listOf(
                    "Squircle" to stringResource(R.string.icon_shape_squircle),
                    "Circle" to stringResource(R.string.icon_shape_circle),
                    "Rounded Square" to stringResource(R.string.icon_shape_rounded_square),
                    "Hexagon" to stringResource(R.string.icon_shape_hexagon),
                    "Flower" to stringResource(R.string.icon_shape_flower),
                    "Teardrop" to stringResource(R.string.icon_shape_teardrop),
                    "Square" to stringResource(R.string.icon_shape_square),
                    "System" to stringResource(R.string.icon_shape_system)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    shapeOptions.forEach { (shapeKey, shapeLabel) ->
                        val isSelected = draftSettings.adaptiveIconShape.equals(shapeKey, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSettingsChange(draftSettings.copy(adaptiveIconShape = shapeKey))
                            },
                            label = { Text(shapeLabel) }
                        )
                    }
                }

                if (draftSettings.enableAdaptiveIcons) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_icon_reshape_legacy_title),
                        subtitle = stringResource(R.string.settings_icon_reshape_legacy_subtitle),
                        checked = draftSettings.enableLegacyAdaptiveIcons,
                        onCheckedChange = { value ->
                            onSettingsChange(draftSettings.copy(enableLegacyAdaptiveIcons = value))
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_icon_themed_icons_title),
                        subtitle = stringResource(R.string.settings_icon_themed_icons_subtitle),
                        checked = draftSettings.enableThemedAdaptiveIcons,
                        onCheckedChange = { value ->
                            onSettingsChange(draftSettings.copy(enableThemedAdaptiveIcons = value))
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                SettingsSliderItem(
                    title = stringResource(R.string.settings_icon_size_title),
                    value = draftSettings.iconScalePercent.toFloat(),
                    onValueChange = { valFloat ->
                        onSettingsChange(draftSettings.copy(iconScalePercent = valFloat.toInt()))
                    },
                    valueRange = 70f..150f,
                    steps = 15,
                    stepIncrement = 5f,
                    displayValue = "${draftSettings.iconScalePercent}%",
                    uiStyle = draftSettings.uiStyle
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingsSliderItem(
                    title = stringResource(R.string.settings_icon_label_font_size_title),
                    value = draftSettings.iconLabelFontSizeSp.toFloat(),
                    onValueChange = { valFloat ->
                        onSettingsChange(draftSettings.copy(iconLabelFontSizeSp = valFloat.toInt()))
                    },
                    valueRange = 8f..20f,
                    steps = 11,
                    stepIncrement = 1f,
                    displayValue = "${draftSettings.iconLabelFontSizeSp} sp",
                    uiStyle = draftSettings.uiStyle
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Dock Icon Labels Toggle
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_icon_dock_labels_title),
                    subtitle = stringResource(R.string.settings_icon_dock_labels_subtitle),
                    checked = draftSettings.showHomeAppNames,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(showHomeAppNames = value))
                    }
                )

                // App Drawer Icon Labels Toggle
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_icon_drawer_labels_title),
                    subtitle = stringResource(R.string.settings_icon_drawer_labels_subtitle),
                    checked = draftSettings.showDrawerAppNames,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(showDrawerAppNames = value))
                    }
                )

                // Icon Label Text Wrapping Toggle
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_icon_label_wrapping_title),
                    subtitle = stringResource(R.string.settings_icon_label_wrapping_subtitle),
                    checked = draftSettings.enableLabelTextWrapping,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(enableLabelTextWrapping = value))
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                SettingsSliderItem(
                    title = stringResource(R.string.settings_icon_saturation_title),
                    subtitle = stringResource(R.string.settings_icon_saturation_subtitle),
                    value = draftSettings.iconSaturationPercent.toFloat(),
                    onValueChange = { valFloat ->
                        onSettingsChange(draftSettings.copy(iconSaturationPercent = valFloat.toInt()))
                    },
                    valueRange = 0f..100f,
                    steps = 19,
                    stepIncrement = 5f,
                    displayValue = "${draftSettings.iconSaturationPercent}%",
                    uiStyle = draftSettings.uiStyle
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Icon Colour Theme Toggle & RGB Sliders
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_icon_colour_theme_title),
                    subtitle = stringResource(R.string.settings_icon_colour_theme_subtitle),
                    checked = draftSettings.enableGlobalIconColorFilter,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(enableGlobalIconColorFilter = value))
                    }
                )

                if (draftSettings.enableGlobalIconColorFilter) {
                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSliderItem(
                        title = stringResource(R.string.settings_icon_red_channel_title),
                        value = draftSettings.iconColorFilterRedPercent.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(iconColorFilterRedPercent = valFloat.toInt()))
                        },
                        valueRange = 0f..100f,
                        steps = 19,
                        stepIncrement = 5f,
                        displayValue = "${draftSettings.iconColorFilterRedPercent}%",
                        uiStyle = draftSettings.uiStyle
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSliderItem(
                        title = stringResource(R.string.settings_icon_green_channel_title),
                        value = draftSettings.iconColorFilterGreenPercent.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(iconColorFilterGreenPercent = valFloat.toInt()))
                        },
                        valueRange = 0f..100f,
                        steps = 19,
                        stepIncrement = 5f,
                        displayValue = "${draftSettings.iconColorFilterGreenPercent}%",
                        uiStyle = draftSettings.uiStyle
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSliderItem(
                        title = stringResource(R.string.settings_icon_blue_channel_title),
                        value = draftSettings.iconColorFilterBluePercent.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(iconColorFilterBluePercent = valFloat.toInt()))
                        },
                        valueRange = 0f..100f,
                        steps = 19,
                        stepIncrement = 5f,
                        displayValue = "${draftSettings.iconColorFilterBluePercent}%",
                        uiStyle = draftSettings.uiStyle
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                SettingsSliderItem(
                    title = stringResource(R.string.settings_icon_hue_shift_title),
                    subtitle = stringResource(R.string.settings_icon_hue_shift_subtitle),
                    value = draftSettings.iconHueShiftDegrees,
                    onValueChange = { valFloat ->
                        onSettingsChange(draftSettings.copy(iconHueShiftDegrees = valFloat))
                    },
                    valueRange = 0f..360f,
                    steps = 71,
                    stepIncrement = 5f,
                    displayValue = "${draftSettings.iconHueShiftDegrees.toInt()}°",
                    uiStyle = draftSettings.uiStyle
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Live Icon Preview
                val appName = stringResource(R.string.app_name)
                val dmrShortcut = remember(context, appName) {
                    val dmrIcon = try {
                        androidx.core.content.res.ResourcesCompat.getDrawable(
                            context.resources,
                            com.example.R.mipmap.ic_launcher,
                            context.theme
                        ) ?: context.packageManager.getApplicationIcon(context.packageName)
                    } catch (e: Exception) {
                        try {
                            context.packageManager.getApplicationIcon(context.packageName)
                        } catch (_: Exception) {
                            null
                        }
                    }
                    LauncherShortcut.App(
                        id = context.packageName,
                        label = appName,
                        packageName = context.packageName,
                        className = "",
                        icon = dmrIcon,
                        isDesaturated = false,
                        categoryId = null
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.settings_icon_preview_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        AppIconView(
                            shortcut = dmrShortcut,
                            showLabel = true,
                            enableLabelTextWrapping = draftSettings.enableLabelTextWrapping,
                            iconSize = 52.dp,
                            iconScalePercent = draftSettings.iconScalePercent,
                            iconLabelFontSizeSp = draftSettings.iconLabelFontSizeSp,
                            globalSaturationPercent = draftSettings.iconSaturationPercent,
                            globalHueShiftDegrees = draftSettings.iconHueShiftDegrees,
                            enableGlobalColorFilter = draftSettings.enableGlobalIconColorFilter,
                            iconColorFilterRedPercent = draftSettings.iconColorFilterRedPercent,
                            iconColorFilterGreenPercent = draftSettings.iconColorFilterGreenPercent,
                            iconColorFilterBluePercent = draftSettings.iconColorFilterBluePercent,
                            enableAdaptiveIcons = draftSettings.enableAdaptiveIcons,
                            enableLegacyAdaptiveIcons = draftSettings.enableLegacyAdaptiveIcons,
                            adaptiveIconShape = draftSettings.adaptiveIconShape,
                            enableThemedAdaptiveIcons = draftSettings.enableThemedAdaptiveIcons,
                            onClick = {}
                        )
                    }
                }
            }
        }

        }

        SettingsBottomSpacer(bottomBlankSpaceDp)
    }
}
