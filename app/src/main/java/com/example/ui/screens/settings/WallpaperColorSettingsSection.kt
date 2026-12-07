package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.ui.components.HexColorInputField
import com.example.ui.theme.LauncherUiShapes
import com.example.ui.theme.THEME_ACCENT_COLOR_PRESETS
import com.example.ui.theme.THEME_ACCENT_LIGHT_PRESETS
import com.example.ui.theme.WALLPAPER_COLOR_PRESETS
import com.example.ui.theme.WALLPAPER_LIGHT_COLOR_PRESETS
import com.example.ui.theme.getDeviceAccentColorHex
import com.example.ui.theme.parseHexColor

/**
 * Spoke: Launcher Appearance Settings
 * Configures overall appearance, theme mode (Dark / Light / System), UI style (corner rounding),
 * wallpaper background colours, and accent colours.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsLauncherAppearanceContent(
    draftSettings: LauncherSettings,
    bottomBlankSpaceDp: Dp = 24.dp,
    onSettingsChange: (LauncherSettings) -> Unit
) {
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val isEffectiveDark = remember(draftSettings.themeMode, isSystemDark) {
        when (draftSettings.themeMode.uppercase()) {
            "DARK" -> true
            "LIGHT" -> false
            else -> isSystemDark
        }
    }

    // Active mode settings
    val currentWallpaperHex = draftSettings.effectiveWallpaperColorHex(isEffectiveDark)
    val currentThemeHex = draftSettings.effectiveThemeColorHex(isEffectiveDark)
    val currentUseSystemWp = draftSettings.effectiveUseSystemWallpaper(isEffectiveDark)
    val currentGradientTint = draftSettings.effectiveEnableWallpaperGradientTint(isEffectiveDark)
    val currentGradientTintHex = draftSettings.effectiveWallpaperGradientTintColorHex(isEffectiveDark)

    var customWallpaperHexInput by remember(currentWallpaperHex, isEffectiveDark) {
        mutableStateOf(currentWallpaperHex)
    }
    var customThemeHexInput by remember(currentThemeHex, isEffectiveDark) {
        mutableStateOf(currentThemeHex)
    }
    var customGradientTintHexInput by remember(currentGradientTintHex, isEffectiveDark) {
        mutableStateOf(currentGradientTintHex)
    }

    val currentContainerShape = LauncherUiShapes.getContainerShape(draftSettings.uiStyle)
    val currentItemShape = LauncherUiShapes.getItemShape(draftSettings.uiStyle)

    Column(
        modifier = Modifier
            .testTag("settings_launcher_appearance_content")
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // --- 1. THEME MODE CARD ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = currentContainerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Brightness4,
                        contentDescription = stringResource(R.string.settings_appearance_theme_mode_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_appearance_theme_mode_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_appearance_theme_mode_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val themeModes = listOf(
                    Triple("SYSTEM", stringResource(R.string.theme_mode_system), Icons.Default.BrightnessAuto),
                    Triple("DARK", stringResource(R.string.theme_mode_dark), Icons.Default.DarkMode),
                    Triple("LIGHT", stringResource(R.string.theme_mode_light), Icons.Default.LightMode)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    themeModes.forEach { (modeKey, modeTitle, icon) ->
                        val isSelected = draftSettings.themeMode.equals(modeKey, ignoreCase = true)
                        Surface(
                            shape = currentItemShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onSettingsChange(draftSettings.copy(themeMode = modeKey))
                                }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = modeTitle,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = modeTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Home Screen Notification Bar Style
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Brightness4,
                        contentDescription = stringResource(R.string.settings_appearance_notification_bar_style_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_appearance_notification_bar_style_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_appearance_notification_bar_style_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val statusBarModes = listOf(
                    Triple("AUTO", stringResource(R.string.status_bar_mode_auto), Icons.Default.BrightnessAuto),
                    Triple("LIGHT", stringResource(R.string.status_bar_mode_light_icons), Icons.Default.LightMode),
                    Triple("DARK", stringResource(R.string.status_bar_mode_dark_icons), Icons.Default.DarkMode)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    statusBarModes.forEach { (modeKey, modeTitle, icon) ->
                        val isSelected = draftSettings.homeStatusBarMode.equals(modeKey, ignoreCase = true)
                        Surface(
                            shape = currentItemShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onSettingsChange(draftSettings.copy(homeStatusBarMode = modeKey))
                                }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = modeTitle,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = modeTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- 2. UI STYLE & CORNER ROUNDING CARD ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = currentContainerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CropSquare,
                        contentDescription = stringResource(R.string.settings_appearance_ui_style_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_appearance_ui_style_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_appearance_ui_style_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val uiStyles = listOf(
                    LauncherUiShapes.STYLE_ROUNDED to stringResource(R.string.ui_style_rounded),
                    LauncherUiShapes.STYLE_SLIGHTLY_ROUNDED to stringResource(R.string.ui_style_slightly_rounded),
                    LauncherUiShapes.STYLE_SQUARE to stringResource(R.string.ui_style_square),
                    LauncherUiShapes.STYLE_HEXAGONAL to stringResource(R.string.ui_style_hexagonal),
                    LauncherUiShapes.STYLE_PETAL to stringResource(R.string.ui_style_petal)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiStyles.chunked(2).forEach { rowStyles ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowStyles.forEach { (styleKey, styleTitle) ->
                                val isSelected = draftSettings.uiStyle.equals(styleKey, ignoreCase = true)
                                val previewShape = LauncherUiShapes.getContainerShape(styleKey)
                                Surface(
                                    shape = previewShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            onSettingsChange(draftSettings.copy(uiStyle = styleKey))
                                        }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp, 28.dp)
                                                .clip(previewShape)
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                )
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = styleTitle,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            if (rowStyles.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(LauncherUiShapes.getDescriptionResIdForStyle(draftSettings.uiStyle)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // --- 3. WALLPAPER & BACKGROUND COLOUR CARD ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = currentContainerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Enable System Wallpaper Toggle
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_appearance_enable_system_wallpaper_title),
                    subtitle = if (isEffectiveDark) {
                        stringResource(R.string.settings_appearance_enable_system_wallpaper_subtitle_dark)
                    } else {
                        stringResource(R.string.settings_appearance_enable_system_wallpaper_subtitle_light)
                    },
                    checked = currentUseSystemWp,
                    onCheckedChange = { value ->
                        val updated = if (isEffectiveDark) {
                            draftSettings.copy(useSystemWallpaper = value)
                        } else {
                            draftSettings.copy(useSystemWallpaperLight = value)
                        }
                        onSettingsChange(updated)
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // Theme / Background Colour Selection
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = stringResource(R.string.settings_appearance_background_colour_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isEffectiveDark) {
                                stringResource(R.string.settings_appearance_background_colour_dark_title)
                            } else {
                                stringResource(R.string.settings_appearance_background_colour_light_title)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_appearance_background_colour_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Presets - ONLY show presets corresponding to current mode!
                val wallpaperPresets = if (isEffectiveDark) {
                    WALLPAPER_COLOR_PRESETS
                } else {
                    WALLPAPER_LIGHT_COLOR_PRESETS
                }

                Text(
                    text = if (isEffectiveDark) {
                        stringResource(R.string.settings_appearance_dark_presets)
                    } else {
                        stringResource(R.string.settings_appearance_light_presets)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    wallpaperPresets.forEach { (hex, _) ->
                        val color = parseHexColor(hex, if (isEffectiveDark) Color.Black else Color.White)
                        val isSelected = currentWallpaperHex.equals(hex, ignoreCase = true)

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable {
                                    customWallpaperHexInput = hex
                                    val updated = if (isEffectiveDark) {
                                        draftSettings.copy(wallpaperColorHex = hex)
                                    } else {
                                        draftSettings.copy(wallpaperColorLightHex = hex)
                                    }
                                    onSettingsChange(updated)
                                }
                        ) {}
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HexColorInputField(
                    value = customWallpaperHexInput,
                    onValueChange = { input ->
                        customWallpaperHexInput = input
                        if (input.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) {
                            val updated = if (isEffectiveDark) {
                                draftSettings.copy(wallpaperColorHex = input)
                            } else {
                                draftSettings.copy(wallpaperColorLightHex = input)
                            }
                            onSettingsChange(updated)
                        }
                    },
                    label = if (isEffectiveDark) {
                        stringResource(R.string.settings_appearance_custom_dark_bg_hex)
                    } else {
                        stringResource(R.string.settings_appearance_custom_light_bg_hex)
                    },
                    entityName = if (isEffectiveDark) {
                        stringResource(R.string.colour_creator_entity_dark_background)
                    } else {
                        stringResource(R.string.colour_creator_entity_light_background)
                    },
                    presets = wallpaperPresets,
                    recentColorsHex = draftSettings.recentCustomColorsHex,
                    uiStyle = draftSettings.uiStyle,
                    fallbackColor = if (isEffectiveDark) Color.Black else Color.White,
                    fieldTestTag = "appearance_background_hex_input",
                    creatorButtonTestTag = "appearance_background_colour_creator_button",
                    onColorCreated = { createdHex ->
                        customWallpaperHexInput = createdHex
                        val updated = (if (isEffectiveDark) {
                            draftSettings.copy(wallpaperColorHex = createdHex)
                        } else {
                            draftSettings.copy(wallpaperColorLightHex = createdHex)
                        }).withAddedRecentCustomColor(createdHex)
                        onSettingsChange(updated)
                    }
                )
            }
        }

        // --- 4. ACCENT COLOUR CARD ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = currentContainerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = stringResource(R.string.settings_appearance_accent_colour_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isEffectiveDark) {
                                stringResource(R.string.settings_appearance_accent_colour_dark_title)
                            } else {
                                stringResource(R.string.settings_appearance_accent_colour_light_title)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_appearance_accent_colour_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val deviceAccentHex = remember(context) { getDeviceAccentColorHex(context) }
                val firstPresetHex = deviceAccentHex ?: (if (isEffectiveDark) "#6366F1" else "#4F46E5")
                val firstPresetName = if (deviceAccentHex != null) "Device Accent" else "Indigo"

                val themePresets = if (isEffectiveDark) {
                    listOf(
                        firstPresetHex to firstPresetName,
                        "#6366F1" to "Indigo",
                        "#06B6D4" to "Cyan",
                        "#10B981" to "Emerald",
                        "#F59E0B" to "Amber",
                        "#F43F5E" to "Rose",
                        "#8B5CF6" to "Purple",
                        "#FFFFFF" to "Pure White"
                    ).distinctBy { it.first.uppercase() }
                } else {
                    listOf(
                        firstPresetHex to firstPresetName,
                        "#4F46E5" to "Indigo",
                        "#0284C7" to "Sky Blue",
                        "#059669" to "Emerald",
                        "#D97706" to "Amber",
                        "#E11D48" to "Rose",
                        "#7C3AED" to "Violet",
                        "#18181B" to "Charcoal Black"
                    ).distinctBy { it.first.uppercase() }
                }

                Text(
                    text = if (isEffectiveDark) {
                        stringResource(R.string.settings_appearance_dark_accent_presets)
                    } else {
                        stringResource(R.string.settings_appearance_light_accent_presets)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    themePresets.forEach { (hex, _) ->
                        val color = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                        val isSelected = currentThemeHex.equals(hex, ignoreCase = true)

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable {
                                    customThemeHexInput = hex
                                    val updated = if (isEffectiveDark) {
                                        draftSettings.copy(themeColorHex = hex, navBarColorHex = hex)
                                    } else {
                                        draftSettings.copy(themeColorLightHex = hex, navBarColorLightHex = hex)
                                    }
                                    onSettingsChange(updated)
                                }
                        ) {}
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HexColorInputField(
                    value = customThemeHexInput,
                    onValueChange = { input ->
                        customThemeHexInput = input
                        if (input.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) {
                            val updated = if (isEffectiveDark) {
                                draftSettings.copy(themeColorHex = input, navBarColorHex = input)
                            } else {
                                draftSettings.copy(themeColorLightHex = input, navBarColorLightHex = input)
                            }
                            onSettingsChange(updated)
                        }
                    },
                    label = if (isEffectiveDark) {
                        stringResource(R.string.settings_appearance_custom_dark_accent_hex)
                    } else {
                        stringResource(R.string.settings_appearance_custom_light_accent_hex)
                    },
                    entityName = if (isEffectiveDark) {
                        stringResource(R.string.colour_creator_entity_dark_accent)
                    } else {
                        stringResource(R.string.colour_creator_entity_light_accent)
                    },
                    presets = themePresets,
                    recentColorsHex = draftSettings.recentCustomColorsHex,
                    uiStyle = draftSettings.uiStyle,
                    fallbackColor = MaterialTheme.colorScheme.primary,
                    fieldTestTag = "appearance_accent_hex_input",
                    creatorButtonTestTag = "appearance_accent_colour_creator_button",
                    onColorCreated = { createdHex ->
                        customThemeHexInput = createdHex
                        val updated = (if (isEffectiveDark) {
                            draftSettings.copy(themeColorHex = createdHex, navBarColorHex = createdHex)
                        } else {
                            draftSettings.copy(themeColorLightHex = createdHex, navBarColorLightHex = createdHex)
                        }).withAddedRecentCustomColor(createdHex)
                        onSettingsChange(updated)
                    }
                )
            }
        }

        // --- 5. TOP GRADIENT TINT CARD ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = currentContainerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_appearance_top_gradient_tint_title),
                    subtitle = stringResource(R.string.settings_appearance_top_gradient_tint_subtitle),
                    checked = currentGradientTint,
                    onCheckedChange = { value ->
                        val updated = if (isEffectiveDark) {
                            draftSettings.copy(enableWallpaperGradientTint = value)
                        } else {
                            draftSettings.copy(enableWallpaperGradientTintLight = value)
                        }
                        onSettingsChange(updated)
                    }
                )

                if (currentGradientTint) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = stringResource(R.string.settings_appearance_gradient_tint_colour_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_appearance_gradient_tint_colour_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_appearance_gradient_tint_colour_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val gradientColorPresets = if (isEffectiveDark) {
                        listOf(
                            currentThemeHex to "Theme Colour",
                            "#000000" to "Deep Black",
                            "#121212" to "Dark Slate",
                            "#18181B" to "Charcoal",
                            "#0F172A" to "Midnight",
                            "#6366F1" to "Indigo",
                            "#06B6D4" to "Cyan",
                            "#10B981" to "Emerald",
                            "#F59E0B" to "Amber",
                            "#F43F5E" to "Rose",
                            "#FFFFFF" to "Pure White"
                        ).distinctBy { it.first.uppercase() }
                    } else {
                        listOf(
                            currentThemeHex to "Theme Colour",
                            "#FFFFFF" to "Pure White",
                            "#F8FAFC" to "Cloud White",
                            "#F1F5F9" to "Light Slate",
                            "#4F46E5" to "Indigo",
                            "#0284C7" to "Sky Blue",
                            "#059669" to "Emerald",
                            "#D97706" to "Amber",
                            "#E11D48" to "Rose",
                            "#18181B" to "Charcoal Black"
                        ).distinctBy { it.first.uppercase() }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        gradientColorPresets.forEach { (hex, _) ->
                            val color = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                            val isSelected = currentGradientTintHex.equals(hex, ignoreCase = true)

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable {
                                    customGradientTintHexInput = hex
                                    val updated = if (isEffectiveDark) {
                                        draftSettings.copy(wallpaperGradientTintColorHex = hex)
                                    } else {
                                        draftSettings.copy(wallpaperGradientTintColorLightHex = hex)
                                    }
                                    onSettingsChange(updated)
                                }
                            ) {}
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    HexColorInputField(
                        value = customGradientTintHexInput,
                        onValueChange = { input ->
                            customGradientTintHexInput = input
                            if (input.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) {
                                val updated = if (isEffectiveDark) {
                                    draftSettings.copy(wallpaperGradientTintColorHex = input)
                                } else {
                                    draftSettings.copy(wallpaperGradientTintColorLightHex = input)
                                }
                                onSettingsChange(updated)
                            }
                        },
                        label = stringResource(R.string.settings_appearance_custom_gradient_tint_hex),
                        entityName = stringResource(R.string.colour_creator_entity_gradient_tint),
                        presets = gradientColorPresets,
                        recentColorsHex = draftSettings.recentCustomColorsHex,
                        uiStyle = draftSettings.uiStyle,
                        fallbackColor = MaterialTheme.colorScheme.primary,
                        fieldTestTag = "appearance_gradient_hex_input",
                        creatorButtonTestTag = "appearance_gradient_colour_creator_button",
                        onColorCreated = { createdHex ->
                            customGradientTintHexInput = createdHex
                            val updated = (if (isEffectiveDark) {
                                draftSettings.copy(wallpaperGradientTintColorHex = createdHex)
                            } else {
                                draftSettings.copy(wallpaperGradientTintColorLightHex = createdHex)
                            }).withAddedRecentCustomColor(createdHex)
                            onSettingsChange(updated)
                        }
                    )
                }
            }
        }

        }

        SettingsBottomSpacer(bottomBlankSpaceDp)
    }
}

/**
 * Backwards compatibility alias for SettingsLauncherAppearanceContent.
 */
@Composable
fun SettingsWallpaperColorContent(
    draftSettings: LauncherSettings,
    bottomBlankSpaceDp: Dp = 24.dp,
    onSettingsChange: (LauncherSettings) -> Unit
) {
    SettingsLauncherAppearanceContent(
        draftSettings = draftSettings,
        bottomBlankSpaceDp = bottomBlankSpaceDp,
        onSettingsChange = onSettingsChange
    )
}
