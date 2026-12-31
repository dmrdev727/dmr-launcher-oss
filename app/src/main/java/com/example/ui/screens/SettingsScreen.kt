package com.example.ui.screens

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.ui.components.accessibleFocusBorder
import com.example.util.NavigationKeyHelper
import com.example.data.model.LauncherSettings
import com.example.ui.theme.parseHexColor
import com.example.ui.screens.settings.SettingsSpokeHost
import com.example.ui.theme.LauncherUiShapes
import com.example.ui.theme.isColorLight
import kotlin.math.roundToInt

enum class SettingsSubScreen {
    HUB,
    LAUNCHER_APPEARANCE,
    @Deprecated("Renamed to LAUNCHER_APPEARANCE", ReplaceWith("LAUNCHER_APPEARANCE"))
    WALLPAPER_COLOUR,
    ICON_APPEARANCE,
    NOTIFICATION_INDICATORS,
    DOCK_LAYOUT,
    FOLDER_LAYOUT,
    WIDGET_CONFIGURATION,
    APP_DRAWER_LAYOUT,
    SEARCH,
    DISPLAY_BEHAVIOUR
}

private fun deleteUnusedWidgetIds(appWidgetHost: AppWidgetHost?, ids: List<Int>) {
    if (appWidgetHost == null || ids.isEmpty()) return
    ids.forEach { widgetId ->
        try {
            appWidgetHost.deleteAppWidgetId(widgetId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    initialSubScreen: SettingsSubScreen = SettingsSubScreen.HUB,
    appWidgetHost: AppWidgetHost? = null,
    pinnedShortcutCount: Int = 0,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onExportBackup: ((String) -> Unit) -> Unit = {},
    onImportBackup: (String, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onImportBackupWithResult: ((String, (com.example.data.repository.BackupRestoreResult?) -> Unit) -> Unit)? = null,
    onBackClick: () -> Unit,
    onOpenCategoryManager: () -> Unit,
    onOpenWebsiteShortcutManager: () -> Unit,
    onOpenHiddenAppsManager: () -> Unit,
    onOpenPinnedShortcutsManager: () -> Unit = {},
    onOpenAppNotificationSettings: () -> Unit = {},
    onOpenTutorial: () -> Unit = {}
) {
    var currentSubScreen by remember(initialSubScreen) { mutableStateOf(initialSubScreen) }
    val hubScrollState = rememberScrollState()
    var draftSettings by remember(settings) { mutableStateOf(settings) }
    val hasChanges = draftSettings != settings
    var showExitConfirmationDialog by remember { mutableStateOf(false) }
    var showBackupWarningDialog by remember { mutableStateOf(false) }
    var showNotificationAccessWarningInDialog by remember { mutableStateOf(false) }
    var missingRestoredShortcutLabels by remember { mutableStateOf<List<String>?>(null) }

    val context = LocalContext.current
    val resources = LocalResources.current

    // Handle back button for sub-screens vs main hub
    BackHandler {
        if (currentSubScreen != SettingsSubScreen.HUB) {
            currentSubScreen = SettingsSubScreen.HUB
        } else {
            if (hasChanges) {
                showExitConfirmationDialog = true
            } else {
                onBackClick()
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup { json ->
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(json.toByteArray())
                        }
                        try {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.toast_backup_saved_success),
                                Toast.LENGTH_SHORT
                            ).show()
                        } catch (_: Throwable) {}
                    } catch (e: Exception) {
                        try {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.toast_backup_failed, e.localizedMessage ?: ""),
                                Toast.LENGTH_SHORT
                            ).show()
                        } catch (_: Throwable) {}
                    }
                }
            }
        }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    if (onImportBackupWithResult != null) {
                        onImportBackupWithResult(content) { result ->
                            if (result == null) {
                                try {
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.toast_backup_restore_failed_file),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } catch (_: Throwable) {}
                            } else if (result.missingPinnedShortcuts > 0) {
                                missingRestoredShortcutLabels = result.missingShortcutLabels
                            } else {
                                try {
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.toast_backup_restored_success),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } catch (_: Throwable) {}
                            }
                        }
                    } else {
                        onImportBackup(content) { success ->
                            try {
                                val msgRes = if (success) {
                                    R.string.toast_backup_restored_success
                                } else {
                                    R.string.toast_backup_restore_failed_file
                                }
                                Toast.makeText(context, resources.getString(msgRes), Toast.LENGTH_SHORT).show()
                            } catch (_: Throwable) {}
                        }
                    }
                }
            } catch (e: Exception) {
                try {
                    Toast.makeText(
                        context,
                        resources.getString(R.string.toast_backup_restore_failed, e.localizedMessage ?: ""),
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (_: Throwable) {}
            }
        }
    }

    val isSystemDark = isSystemInDarkTheme()
    val isPreviewEffectiveDark = remember(draftSettings.themeMode, isSystemDark) {
        when (draftSettings.themeMode.uppercase()) {
            "DARK" -> true
            "LIGHT" -> false
            else -> isSystemDark
        }
    }
    val isWidgetConfigurationScreen = currentSubScreen == SettingsSubScreen.WIDGET_CONFIGURATION
    val showWallpaperBehindLivePreview =
        isWidgetConfigurationScreen && draftSettings.effectiveUseSystemWallpaper(isPreviewEffectiveDark)

    val isLightBg = isColorLight(MaterialTheme.colorScheme.background)
    val view = LocalView.current
    DisposableEffect(view, isLightBg, showWallpaperBehindLivePreview) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            if (showWallpaperBehindLivePreview) {
                // Expose the live Android system wallpaper strictly behind the Live Preview cutout
                window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = isLightBg
                isAppearanceLightNavigationBars = isLightBg
            }
        }
        onDispose { }
    }

    val screenBackground = MaterialTheme.colorScheme.background
    val safeSystemInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    Column(
        modifier = Modifier
            .testTag("settings_screen")
            .fillMaxSize()
            .background(if (isWidgetConfigurationScreen) Color.Transparent else screenBackground)
    ) {
        // Exit confirmation dialog when leaving with unapplied changes
        if (showExitConfirmationDialog) {
            AlertDialog(
                onDismissRequest = { showExitConfirmationDialog = false },
                title = { Text(stringResource(R.string.settings_unsaved_changes_title)) },
                text = { Text(stringResource(R.string.settings_unsaved_changes_message)) },
                confirmButton = {
                    Button(
                        onClick = {
                            val removedIds = settings.resolvedAppWidgetIds - draftSettings.resolvedAppWidgetIds.toSet()
                            deleteUnusedWidgetIds(appWidgetHost, removedIds)
                            onUpdateSettings { draftSettings }
                            showExitConfirmationDialog = false
                            onBackClick()
                        }
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                showExitConfirmationDialog = false
                            }
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        TextButton(
                            onClick = {
                                val abandonedNewIds = draftSettings.resolvedAppWidgetIds - settings.resolvedAppWidgetIds.toSet()
                                deleteUnusedWidgetIds(appWidgetHost, abandonedNewIds)
                                draftSettings = settings
                                showExitConfirmationDialog = false
                                onBackClick()
                            }
                        ) {
                            Text(stringResource(R.string.action_discard))
                        }
                    }
                }
            )
        }

        if (showBackupWarningDialog) {
            com.example.ui.screens.settings.BackupSummaryWarningDialog(
                pinnedShortcutCount = pinnedShortcutCount,
                widgetCount = settings.resolvedAppWidgetIds.size,
                showNotificationAccessWarning = showNotificationAccessWarningInDialog,
                uiStyle = draftSettings.uiStyle,
                onCancel = { showBackupWarningDialog = false },
                onContinueBackup = {
                    showBackupWarningDialog = false
                    exportLauncher.launch("dmr_launcher_backup.json")
                }
            )
        }

        missingRestoredShortcutLabels?.let { labels ->
            com.example.ui.screens.settings.RestoreMissingShortcutsDialog(
                missingLabels = labels,
                uiStyle = draftSettings.uiStyle,
                onDismiss = { missingRestoredShortcutLabels = null },
                onOpenPinnedShortcuts = {
                    missingRestoredShortcutLabels = null
                    onOpenPinnedShortcutsManager()
                }
            )
        }

        // Top Navigation Bar
        val screenTitle = when (currentSubScreen) {
            SettingsSubScreen.HUB -> stringResource(R.string.settings_title)
            SettingsSubScreen.LAUNCHER_APPEARANCE,
            SettingsSubScreen.WALLPAPER_COLOUR -> stringResource(R.string.settings_subscreen_launcher_appearance_title)
            SettingsSubScreen.ICON_APPEARANCE -> stringResource(R.string.settings_subscreen_icon_appearance_title)
            SettingsSubScreen.NOTIFICATION_INDICATORS -> stringResource(R.string.settings_subscreen_notification_indicators_title)
            SettingsSubScreen.DOCK_LAYOUT -> stringResource(R.string.settings_subscreen_dock_layout_title)
            SettingsSubScreen.FOLDER_LAYOUT -> stringResource(R.string.settings_subscreen_folder_layout_title)
            SettingsSubScreen.WIDGET_CONFIGURATION -> stringResource(R.string.settings_subscreen_widget_configuration_title)
            SettingsSubScreen.APP_DRAWER_LAYOUT -> stringResource(R.string.settings_subscreen_app_drawer_layout_title)
            SettingsSubScreen.SEARCH -> stringResource(R.string.settings_subscreen_search_title)
            SettingsSubScreen.DISPLAY_BEHAVIOUR -> stringResource(R.string.settings_subscreen_display_behaviour_title)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .testTag("settings_top_bar")
                .fillMaxWidth()
                .background(screenBackground)
                .windowInsetsPadding(
                    safeSystemInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val focusManager = LocalFocusManager.current
            val backInteraction = remember { MutableInteractionSource() }
            val isBackFocused by backInteraction.collectIsFocusedAsState()

            IconButton(
                onClick = {
                    if (currentSubScreen != SettingsSubScreen.HUB) {
                        currentSubScreen = SettingsSubScreen.HUB
                    } else {
                        if (hasChanges) {
                            showExitConfirmationDialog = true
                        } else {
                            onBackClick()
                        }
                    }
                },
                interactionSource = backInteraction,
                modifier = Modifier
                    .accessibleFocusBorder(shape = CircleShape, isFocused = isBackFocused)
                    .onPreviewKeyEvent { event ->
                        if (NavigationKeyHelper.isDirectionDown(event)) {
                            focusManager.moveFocus(FocusDirection.Down)
                            true
                        } else {
                            false
                        }
                    }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = screenTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Main Content Area (Hub or Spokes) + synchronised Settings Modified Confirmation dialogue.
        // Measuring the confirmation banner height first allows every Settings screen to reserve an
        // identically sized blank space at the bottom; as the banner reveals, the bottom blank
        // space contracts by the exact same pixel height so scroll position stays rock-steady
        // without the banner ever covering interactive controls.
        SubcomposeLayout(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(safeSystemInsets.only(WindowInsetsSides.Horizontal))
                .clipToBounds()
        ) { constraints ->
            val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
            val bannerMeasurePlaceables = subcompose("settings_banner_measure") {
                SettingsModifiedConfirmationBanner(
                    draftSettings = draftSettings,
                    onDiscard = {},
                    onApply = {},
                    isMeasurementOnly = true
                )
            }.map { it.measure(looseConstraints) }

            val bannerHeightPx = bannerMeasurePlaceables.maxOfOrNull { it.height } ?: 0

            val contentPlaceables = subcompose("settings_spoke_and_banner") {
                val bannerRevealDurationMs = remember(
                    draftSettings.enableAnimations,
                    draftSettings.animationSpeedMultiplier
                ) {
                    if (!draftSettings.enableAnimations) {
                        0
                    } else {
                        when {
                            draftSettings.animationSpeedMultiplier.contains("0x", ignoreCase = true) -> 0
                            draftSettings.animationSpeedMultiplier.contains("0.5x", ignoreCase = true) -> 140
                            draftSettings.animationSpeedMultiplier.contains("1.5x", ignoreCase = true) -> 360
                            else -> 240
                        }
                    }
                }
                val bannerRevealProgress by animateFloatAsState(
                    targetValue = if (hasChanges) 1f else 0f,
                    animationSpec = if (bannerRevealDurationMs == 0) snap() else tween(durationMillis = bannerRevealDurationMs),
                    label = "settings_banner_reveal_progress"
                )
                val revealedHeightPx = (bannerHeightPx * bannerRevealProgress)
                    .roundToInt()
                    .coerceIn(0, bannerHeightPx)
                val revealedHeightDp = revealedHeightPx.toDp()
                val remainingBlankSpaceDp = (bannerHeightPx - revealedHeightPx).coerceAtLeast(0).toDp()

                Column(modifier = Modifier.fillMaxSize()) {
                    SettingsSpokeHost(
                        currentSubScreen = currentSubScreen,
                        draftSettings = draftSettings,
                        hubScrollState = hubScrollState,
                        bottomBlankSpaceDp = remainingBlankSpaceDp,
                        appWidgetHost = appWidgetHost,
                        onSettingsChange = { draftSettings = it },
                        onNavigateSubScreen = { subScreen -> currentSubScreen = subScreen },
                        onOpenCategoryManager = onOpenCategoryManager,
                        onOpenWebsiteShortcutManager = onOpenWebsiteShortcutManager,
                        onOpenHiddenAppsManager = onOpenHiddenAppsManager,
                        onOpenPinnedShortcutsManager = onOpenPinnedShortcutsManager,
                        onOpenAppNotificationSettings = onOpenAppNotificationSettings,
                        onOpenTutorial = onOpenTutorial,
                        onExportBackup = {
                            val hasNotifAccess = settings.enableNotificationIndicators &&
                                com.example.service.NotificationIndicatorService.isNotificationAccessGranted(context)
                            if (com.example.ui.screens.settings.shouldShowBackupWarning(
                                    pinnedShortcutCount = pinnedShortcutCount,
                                    widgetCount = settings.resolvedAppWidgetIds.size,
                                    showNotificationAccessWarning = hasNotifAccess
                                )
                            ) {
                                showNotificationAccessWarningInDialog = hasNotifAccess
                                showBackupWarningDialog = true
                            } else {
                                exportLauncher.launch("dmr_launcher_backup.json")
                            }
                        },
                        onImportBackup = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier
                            .testTag("settings_spoke_host")
                            .weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .testTag("settings_bottom_bar")
                            .fillMaxWidth()
                            .height(revealedHeightDp)
                            .background(screenBackground)
                            .clipToBounds()
                    ) {
                        if (revealedHeightPx > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(unbounded = true, align = Alignment.Top)
                                    .graphicsLayer { alpha = bannerRevealProgress.coerceIn(0f, 1f) }
                            ) {
                                SettingsModifiedConfirmationBanner(
                                    draftSettings = draftSettings,
                                    onDiscard = {
                                        val abandonedNewIds = draftSettings.resolvedAppWidgetIds - settings.resolvedAppWidgetIds.toSet()
                                        deleteUnusedWidgetIds(appWidgetHost, abandonedNewIds)
                                        draftSettings = settings
                                    },
                                    onApply = {
                                        val removedIds = settings.resolvedAppWidgetIds - draftSettings.resolvedAppWidgetIds.toSet()
                                        deleteUnusedWidgetIds(appWidgetHost, removedIds)
                                        onUpdateSettings { draftSettings }
                                        try {
                                            Toast.makeText(
                                                context,
                                                resources.getString(R.string.toast_settings_applied_success),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } catch (_: Throwable) {}
                                    }
                                )
                            }
                        }
                    }
                }
            }.map { it.measure(constraints) }

            val layoutWidth = contentPlaceables.maxOfOrNull { it.width } ?: constraints.maxWidth
            val layoutHeight = contentPlaceables.maxOfOrNull { it.height } ?: constraints.maxHeight
            layout(layoutWidth, layoutHeight) {
                contentPlaceables.forEach { it.placeRelative(0, 0) }
            }
        }

        // Opaque bottom navigation-bar inset container
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(screenBackground)
                .windowInsetsPadding(
                    safeSystemInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
        )
    }
}

@Composable
private fun SettingsModifiedConfirmationBanner(
    draftSettings: LauncherSettings,
    onDiscard: () -> Unit,
    onApply: () -> Unit,
    isMeasurementOnly: Boolean = false
) {
    val isSystemDark = isSystemInDarkTheme()
    val isEffectiveDark = remember(draftSettings.themeMode, isSystemDark) {
        when (draftSettings.themeMode.uppercase()) {
            "DARK" -> true
            "LIGHT" -> false
            else -> isSystemDark
        }
    }
    val effectiveGradientTint = draftSettings.effectiveEnableWallpaperGradientTint(isEffectiveDark)
    val effectiveGradientHex = draftSettings.effectiveWallpaperGradientTintColorHex(isEffectiveDark)
    val effectiveThemeHex = draftSettings.effectiveThemeColorHex(isEffectiveDark)
    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val tintColor = remember(effectiveGradientHex, effectiveThemeHex, effectiveGradientTint, fallbackPrimary) {
        val hexToUse = if (effectiveGradientTint && effectiveGradientHex.isNotBlank()) {
            effectiveGradientHex
        } else if (effectiveThemeHex.isNotBlank()) {
            effectiveThemeHex
        } else {
            ""
        }
        if (hexToUse.isNotBlank()) parseHexColor(hexToUse, fallbackPrimary) else fallbackPrimary
    }

    val containerModifier = if (isMeasurementOnly) {
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}
    } else {
        Modifier.fillMaxWidth()
    }

    Box(modifier = containerModifier) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isEffectiveDark) Color(0xFF1E1E24) else Color(0xFFF1F5F9)
            ),
            shape = LauncherUiShapes.getContainerShape(draftSettings.uiStyle),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        tintColor.copy(alpha = if (isEffectiveDark) 0.95f else 0.85f),
                        tintColor.copy(alpha = if (isEffectiveDark) 0.35f else 0.25f)
                    )
                )
            ),
            modifier = Modifier
                .then(
                    if (isMeasurementOnly) Modifier else Modifier.testTag("settings_modified_banner_card")
                )
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = stringResource(R.string.settings_unsaved_changes_title),
                        tint = tintColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_modified_banner_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isEffectiveDark) Color.White else Color.Black
                        )
                        Text(
                            text = stringResource(R.string.settings_modified_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isEffectiveDark) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.8f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDiscard,
                        modifier = if (isMeasurementOnly) Modifier else Modifier.testTag("settings_discard_button")
                    ) {
                        Text(stringResource(R.string.action_discard))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onApply,
                        modifier = if (isMeasurementOnly) Modifier else Modifier.testTag("settings_apply_button")
                    ) {
                        Text(stringResource(R.string.action_apply_changes))
                    }
                }
            }
        }
    }
}
