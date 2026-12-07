package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.service.NotificationIndicatorService
import com.example.ui.components.AppIconView
import com.example.ui.components.HexColorInputField
import com.example.ui.theme.parseHexColor

/**
 * Spoke: Notification Indicators Settings
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsNotificationIndicatorsContent(
    draftSettings: LauncherSettings,
    bottomBlankSpaceDp: Dp = 24.dp,
    onSettingsChange: (LauncherSettings) -> Unit,
    onOpenAppNotificationSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val cardShape = LauncherUiShapes.getContainerShape(draftSettings.uiStyle)
    var customHexInput by remember(draftSettings.notificationIndicatorColorHex) {
        mutableStateOf(draftSettings.notificationIndicatorColorHex)
    }

    // Check notification listener access dynamically
    var isAccessGranted by remember {
        mutableStateOf(
            NotificationIndicatorService.isNotificationAccessGranted(context) ||
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessGranted = NotificationIndicatorService.isNotificationAccessGranted(context) ||
                    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        // Check dynamically on attachment
        isAccessGranted = NotificationIndicatorService.isNotificationAccessGranted(context) ||
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // --- 1. NOTIFICATION ACCESS PERMISSION SHORTCUT (ALWAYS VISIBLE AT TOP) ---
        SettingsSectionHeader(stringResource(R.string.settings_notif_section_system_permission))
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isAccessGranted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
            ),
            shape = cardShape,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    NotificationIndicatorService.openNotificationAccessSettings(context)
                }
                .testTag("system_notification_access_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (isAccessGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isAccessGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAccessGranted) stringResource(R.string.settings_notif_access_granted_title) else stringResource(R.string.settings_notif_access_required_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isAccessGranted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = if (isAccessGranted)
                                stringResource(R.string.settings_notif_access_granted_subtitle)
                            else
                                stringResource(R.string.settings_notif_access_required_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isAccessGranted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (!isAccessGranted) {
                    Button(
                        onClick = {
                            NotificationIndicatorService.openNotificationAccessSettings(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("enable_notification_access_button")
                    ) {
                        Text(stringResource(R.string.settings_notif_access_enable_button))
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            NotificationIndicatorService.openNotificationAccessSettings(context)
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("manage_notification_access_button")
                    ) {
                        Text(stringResource(R.string.settings_notif_access_manage_button))
                    }
                }
            }
        }

        // --- 2. MAIN TOGGLE & APP DRAWER TOGGLE ---
        SettingsSectionHeader(stringResource(R.string.settings_notif_section_indicators))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = cardShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_notif_enable_title),
                    subtitle = stringResource(R.string.settings_notif_enable_subtitle),
                    checked = draftSettings.enableNotificationIndicators,
                    onCheckedChange = { isChecked ->
                        onSettingsChange(draftSettings.copy(enableNotificationIndicators = isChecked))
                    }
                )

                if (draftSettings.enableNotificationIndicators) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_drawer_title),
                        subtitle = stringResource(R.string.settings_notif_drawer_subtitle),
                        checked = draftSettings.enableDrawerNotificationIndicators,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(enableDrawerNotificationIndicators = isChecked))
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_context_menu_title),
                        subtitle = stringResource(R.string.settings_notif_context_menu_subtitle),
                        checked = draftSettings.showAppDrawerNotificationContextMenu,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(showAppDrawerNotificationContextMenu = isChecked))
                        }
                    )
                }
            }
        }

        if (draftSettings.enableNotificationIndicators) {
            // --- 3. PER-APP NOTIFICATION INDICATORS SHORTCUT ---
            SettingsSectionHeader(stringResource(R.string.settings_notif_section_per_app))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = cardShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAppNotificationSettings)
                    .testTag("manage_app_notifications_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(R.string.settings_notif_manage_per_app_title),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_notif_manage_per_app_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val ignoredCount = draftSettings.ignoredNotificationPackages.size
                        Text(
                            text = if (ignoredCount == 0) stringResource(R.string.settings_notif_per_app_all_active)
                            else pluralStringResource(R.plurals.settings_notif_per_app_ignored_count, ignoredCount, ignoredCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            // --- 4. INDICATOR STYLE SELECTION ---
            val isOutline = draftSettings.notificationIndicatorStyle.equals("Outline", ignoreCase = true)
            SettingsSectionHeader(stringResource(R.string.settings_notif_section_style))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = cardShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_notif_style_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_notif_style_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Option 1: Dot Badge
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (!isOutline) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onSettingsChange(draftSettings.copy(notificationIndicatorStyle = "Dot"))
                                }
                                .border(
                                    width = if (!isOutline) 2.dp else 1.dp,
                                    color = if (!isOutline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .testTag("indicator_style_dot")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_notif_style_dot_title),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (!isOutline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.settings_notif_style_dot_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Option 2: Outline
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isOutline) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onSettingsChange(draftSettings.copy(notificationIndicatorStyle = "Outline"))
                                }
                                .border(
                                    width = if (isOutline) 2.dp else 1.dp,
                                    color = if (isOutline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .testTag("indicator_style_outline")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_notif_style_outline_title),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isOutline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.settings_notif_style_outline_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // --- 5. SIZE & ANIMATION CUSTOMISATION ---
            val sizeHeader = if (isOutline) stringResource(R.string.settings_notif_section_outline_size_anim) else stringResource(R.string.settings_notif_section_dot_size_anim)
            SettingsSectionHeader(sizeHeader)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = cardShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingsSliderItem(
                        title = if (isOutline) stringResource(R.string.settings_notif_outline_thickness_title) else stringResource(R.string.settings_notif_dot_size_title),
                        subtitle = if (isOutline) stringResource(R.string.settings_notif_outline_thickness_subtitle)
                                   else stringResource(R.string.settings_notif_dot_size_subtitle),
                        value = draftSettings.notificationDotSizePercent.toFloat(),
                        onValueChange = { valFloat ->
                            onSettingsChange(draftSettings.copy(notificationDotSizePercent = valFloat.toInt()))
                        },
                        valueRange = 50f..200f,
                        steps = 29,
                        stepIncrement = 5f,
                        displayValue = "${draftSettings.notificationDotSizePercent}%",
                        uiStyle = draftSettings.uiStyle
                    )

                    // Goal 2: Hide Breathing Pulse Animation when Display & Behaviour Enable Animations is disabled
                    if (draftSettings.enableAnimations) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Spacer(modifier = Modifier.height(6.dp))

                        SettingsSwitchItem(
                            title = stringResource(R.string.settings_notif_pulse_title),
                            subtitle = if (isOutline) stringResource(R.string.settings_notif_pulse_outline_subtitle)
                                       else stringResource(R.string.settings_notif_pulse_dot_subtitle),
                            checked = draftSettings.enableNotificationDotPulseAnimation,
                            onCheckedChange = { isChecked ->
                                onSettingsChange(draftSettings.copy(enableNotificationDotPulseAnimation = isChecked))
                            }
                        )
                    }
                }
            }

            // --- 6. COLOUR SELECTION ---
            SettingsSectionHeader(stringResource(R.string.settings_notif_section_colour))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = cardShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ColorLens,
                            contentDescription = stringResource(R.string.settings_notif_colour_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_notif_colour_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_notif_colour_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val currentThemeAccentHex = draftSettings.themeColorHex
                    val colorPresets = listOf(
                        "#FF0000" to stringResource(R.string.colour_red),
                        currentThemeAccentHex to stringResource(R.string.colour_accent),
                        "#6366F1" to stringResource(R.string.colour_indigo),
                        "#06B6D4" to stringResource(R.string.colour_cyan),
                        "#10B981" to stringResource(R.string.colour_emerald),
                        "#F59E0B" to stringResource(R.string.colour_amber),
                        "#F43F5E" to stringResource(R.string.colour_rose),
                        "#FFFFFF" to stringResource(R.string.colour_white)
                    ).distinctBy { it.first.uppercase() }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        colorPresets.forEach { (hex, label) ->
                            val color = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                            val isSelected = draftSettings.notificationIndicatorColorHex.equals(hex, ignoreCase = true)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    customHexInput = hex
                                    onSettingsChange(draftSettings.copy(notificationIndicatorColorHex = hex))
                                }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                ) {}
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    HexColorInputField(
                        value = customHexInput,
                        onValueChange = { input ->
                            customHexInput = input
                            if (input.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) {
                                onSettingsChange(draftSettings.copy(notificationIndicatorColorHex = input))
                            }
                        },
                        label = stringResource(R.string.settings_notif_hex_colour_label),
                        entityName = stringResource(R.string.colour_creator_entity_notification_indicator),
                        presets = colorPresets,
                        recentColorsHex = draftSettings.recentCustomColorsHex,
                        uiStyle = draftSettings.uiStyle,
                        fallbackColor = MaterialTheme.colorScheme.primary,
                        fieldTestTag = "notif_indicator_hex_input",
                        creatorButtonTestTag = "notif_indicator_colour_creator_button",
                        onColorCreated = { createdHex ->
                            customHexInput = createdHex
                            onSettingsChange(
                                draftSettings.copy(notificationIndicatorColorHex = createdHex)
                                    .withAddedRecentCustomColor(createdHex)
                            )
                        }
                    )
                }
            }

            // --- 6. LIVE PREVIEW ---
            SettingsSectionHeader(stringResource(R.string.settings_notif_section_preview))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = cardShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                val previewAppLabel = stringResource(R.string.settings_notif_preview_app_label)
                val previewShortcut = remember(context, previewAppLabel) {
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
                        label = previewAppLabel,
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
                        .padding(20.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val previewIndicatorColor = parseHexColor(
                            draftSettings.notificationIndicatorColorHex,
                            MaterialTheme.colorScheme.primary
                        )
                        AppIconView(
                            shortcut = previewShortcut,
                            showLabel = true,
                            enableLabelTextWrapping = draftSettings.enableLabelTextWrapping,
                            iconSize = 52.dp,
                            iconScalePercent = draftSettings.iconScalePercent,
                            iconLabelFontSizeSp = draftSettings.iconLabelFontSizeSp,
                            globalSaturationPercent = draftSettings.iconSaturationPercent,
                            globalHueShiftDegrees = draftSettings.iconHueShiftDegrees,
                            isLaunchDeterrentEnabled = draftSettings.isLaunchDeterrentEnabled,
                            deterrentSaturationPercent = draftSettings.deterrentSaturationPercent,
                            enableGlobalColorFilter = draftSettings.enableGlobalIconColorFilter,
                            iconColorFilterRedPercent = draftSettings.iconColorFilterRedPercent,
                            iconColorFilterGreenPercent = draftSettings.iconColorFilterGreenPercent,
                            iconColorFilterBluePercent = draftSettings.iconColorFilterBluePercent,
                            enableAdaptiveIcons = draftSettings.enableAdaptiveIcons,
                            enableLegacyAdaptiveIcons = draftSettings.enableLegacyAdaptiveIcons,
                            adaptiveIconShape = draftSettings.adaptiveIconShape,
                            enableThemedAdaptiveIcons = draftSettings.enableThemedAdaptiveIcons,
                            enablePressAnimation = draftSettings.enableIconPressAnimation,
                            animationSpeedMultiplier = draftSettings.animationSpeedMultiplier,
                            enableAnimations = draftSettings.enableAnimations,
                            hasNotification = true,
                            notificationIndicatorStyle = draftSettings.notificationIndicatorStyle,
                            notificationIndicatorColor = previewIndicatorColor,
                            notificationDotSizePercent = draftSettings.notificationDotSizePercent,
                            enableNotificationDotPulseAnimation = draftSettings.enableNotificationDotPulseAnimation,
                            onClick = {}
                        )
                    }
                }
            }

            // --- 7. NOTIFICATION TYPE FILTERS ---
            SettingsSectionHeader(stringResource(R.string.settings_notif_section_filters))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = cardShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_filter_messages_title),
                        subtitle = stringResource(R.string.settings_notif_filter_messages_subtitle),
                        checked = draftSettings.notificationFilterMessages,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(notificationFilterMessages = isChecked))
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_filter_calls_title),
                        subtitle = stringResource(R.string.settings_notif_filter_calls_subtitle),
                        checked = draftSettings.notificationFilterCalls,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(notificationFilterCalls = isChecked))
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_filter_media_title),
                        subtitle = stringResource(R.string.settings_notif_filter_media_subtitle),
                        checked = draftSettings.notificationFilterMedia,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(notificationFilterMedia = isChecked))
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_filter_system_title),
                        subtitle = stringResource(R.string.settings_notif_filter_system_subtitle),
                        checked = draftSettings.notificationFilterSystem,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(notificationFilterSystem = isChecked))
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_filter_silent_title),
                        subtitle = stringResource(R.string.settings_notif_filter_silent_subtitle),
                        checked = draftSettings.notificationFilterSilent,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(notificationFilterSilent = isChecked))
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_filter_ongoing_title),
                        subtitle = stringResource(R.string.settings_notif_filter_ongoing_subtitle),
                        checked = draftSettings.notificationFilterOngoing,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(notificationFilterOngoing = isChecked))
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_notif_filter_other_title),
                        subtitle = stringResource(R.string.settings_notif_filter_other_subtitle),
                        checked = draftSettings.notificationFilterOther,
                        onCheckedChange = { isChecked ->
                            onSettingsChange(draftSettings.copy(notificationFilterOther = isChecked))
                        }
                    )
                }
            }
        }

        }

        SettingsBottomSpacer(bottomBlankSpaceDp)
    }
}
