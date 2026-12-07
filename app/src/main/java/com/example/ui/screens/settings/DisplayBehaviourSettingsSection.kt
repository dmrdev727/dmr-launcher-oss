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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings

/**
 * Spoke: Display & Behaviour Settings
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDisplayBehaviourContent(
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
                // Screen Orientation
                Text(
                    text = stringResource(R.string.display_orientation_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.display_orientation_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "SYSTEM" to stringResource(R.string.orientation_auto),
                        "PORTRAIT" to stringResource(R.string.orientation_portrait),
                        "LANDSCAPE" to stringResource(R.string.orientation_landscape)
                    ).forEach { (mode, label) ->
                        val isSelected = draftSettings.orientationLock.equals(mode, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSettingsChange(draftSettings.copy(orientationLock = mode))
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                SettingsSwitchItem(
                    title = stringResource(R.string.display_burn_in_title),
                    subtitle = stringResource(R.string.display_burn_in_desc),
                    checked = draftSettings.isBurnInProtectionEnabled,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(isBurnInProtectionEnabled = value))
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SettingsSwitchItem(
                    title = stringResource(R.string.display_deterrent_title),
                    subtitle = stringResource(R.string.display_deterrent_desc),
                    checked = draftSettings.isLaunchDeterrentEnabled,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(isLaunchDeterrentEnabled = value))
                    }
                )

                if (draftSettings.isLaunchDeterrentEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSliderItem(
                        title = stringResource(R.string.display_deterrent_saturation_title),
                        value = draftSettings.deterrentSaturationPercent.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(deterrentSaturationPercent = valFloat.toInt()))
                        },
                        valueRange = 0f..100f,
                        steps = 19,
                        stepIncrement = 5f,
                        displayValue = "${draftSettings.deterrentSaturationPercent}%",
                        uiStyle = draftSettings.uiStyle
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // --- ANIMATIONS & TRANSITIONS ---
                Text(
                    text = stringResource(R.string.display_animations_header),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))

                SettingsSwitchItem(
                    title = stringResource(R.string.display_enable_animations_title),
                    subtitle = stringResource(R.string.display_enable_animations_desc),
                    checked = draftSettings.enableAnimations,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(enableAnimations = value))
                    }
                )

                if (draftSettings.enableAnimations) {
                    Spacer(modifier = Modifier.height(8.dp))

                    // 1. Animation Speed
                    Text(
                        text = stringResource(R.string.display_animation_speed_title),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.display_animation_speed_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                    listOf(
                        "Disabled (0x)" to stringResource(R.string.display_speed_disabled),
                        "Fast (0.5x)" to stringResource(R.string.display_speed_fast),
                        "Normal (1.0x)" to stringResource(R.string.display_speed_normal),
                        "Slow (1.5x)" to stringResource(R.string.display_speed_slow)
                    ).forEach { (speed, label) ->
                        val isSelected = draftSettings.animationSpeedMultiplier.equals(speed, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSettingsChange(draftSettings.copy(animationSpeedMultiplier = speed))
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. App Launch Animation
                Text(
                    text = stringResource(R.string.display_launch_animation_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.display_launch_animation_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "Standard" to stringResource(R.string.display_anim_standard),
                        "Centre Fade" to stringResource(R.string.display_anim_centre_fade),
                        "Zoom" to stringResource(R.string.display_anim_zoom),
                        "Slide" to stringResource(R.string.display_anim_slide),
                        "Fade" to stringResource(R.string.display_anim_fade),
                        "None" to stringResource(R.string.display_anim_none)
                    ).forEach { (anim, label) ->
                        val isSelected = draftSettings.launchAnimationType.equals(anim, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSettingsChange(draftSettings.copy(launchAnimationType = anim))
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3. Folder Open / Close Animation
                Text(
                    text = stringResource(R.string.display_folder_animation_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.display_folder_animation_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "Scale" to stringResource(R.string.display_anim_scale),
                        "Fade" to stringResource(R.string.display_anim_fade),
                        "Instant" to stringResource(R.string.display_anim_instant)
                    ).forEach { (fAnim, label) ->
                        val isSelected = draftSettings.folderAnimationType.equals(fAnim, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSettingsChange(draftSettings.copy(folderAnimationType = fAnim))
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4. App Drawer Animation
                Text(
                    text = stringResource(R.string.display_drawer_animation_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.display_drawer_animation_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "Smooth Spring" to stringResource(R.string.display_curve_smooth_spring),
                        "Linear Slide" to stringResource(R.string.display_curve_linear_slide),
                        "Instant" to stringResource(R.string.display_anim_instant)
                    ).forEach { (curve, label) ->
                        val isSelected = draftSettings.appDrawerTransitionCurve.equals(curve, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSettingsChange(draftSettings.copy(appDrawerTransitionCurve = curve))
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 5. Icon Press Animation
                SettingsSwitchItem(
                    title = stringResource(R.string.display_icon_press_animation_title),
                    subtitle = stringResource(R.string.display_icon_press_animation_desc),
                    checked = draftSettings.enableIconPressAnimation,
                    onCheckedChange = { value ->
                        onSettingsChange(draftSettings.copy(enableIconPressAnimation = value))
                    }
                )
                }
            }
        }

        }

        SettingsBottomSpacer(bottomBlankSpaceDp)
    }
}
