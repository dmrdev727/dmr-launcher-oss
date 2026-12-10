package com.example.ui.screens.settings

import android.appwidget.AppWidgetHost
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.LauncherSettings
import com.example.ui.screens.SettingsSubScreen

/**
 * SettingsSpokeHost hosts and routes the individual settings spoke contents in DMR Launcher.
 *
 * Modularising spoke routing into this dedicated host keeps [SettingsScreen] compact and focused
 * on top-level state management, backstack handling, and floating confirmation banners, whilst
 * dramatically reducing AI context token consumption during subsequent maintenance.
 *
 * All user-visible strings are authored in British English.
 */
@Composable
fun SettingsSpokeHost(
    currentSubScreen: SettingsSubScreen,
    draftSettings: LauncherSettings,
    hubScrollState: ScrollState,
    bottomBlankSpaceDp: Dp = 24.dp,
    appWidgetHost: AppWidgetHost? = null,
    onSettingsChange: (LauncherSettings) -> Unit,
    onNavigateSubScreen: (SettingsSubScreen) -> Unit,
    onOpenCategoryManager: () -> Unit,
    onOpenWebsiteShortcutManager: () -> Unit,
    onOpenHiddenAppsManager: () -> Unit,
    onOpenPinnedShortcutsManager: () -> Unit = {},
    onOpenAppNotificationSettings: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
    ) {
        when (currentSubScreen) {
            SettingsSubScreen.HUB -> {
                SettingsHubContent(
                    draftSettings = draftSettings,
                    hubScrollState = hubScrollState,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onOpenCategoryManager = onOpenCategoryManager,
                    onOpenWebsiteShortcutManager = onOpenWebsiteShortcutManager,
                    onOpenHiddenAppsManager = onOpenHiddenAppsManager,
                    onOpenPinnedShortcutsManager = onOpenPinnedShortcutsManager,
                    onNavigateSubScreen = onNavigateSubScreen,
                    onOpenTutorial = onOpenTutorial,
                    onExportBackup = onExportBackup,
                    onImportBackup = onImportBackup
                )
            }
            SettingsSubScreen.LAUNCHER_APPEARANCE,
            SettingsSubScreen.WALLPAPER_COLOUR -> {
                SettingsLauncherAppearanceContent(
                    draftSettings = draftSettings,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange
                )
            }
            SettingsSubScreen.ICON_APPEARANCE -> {
                SettingsIconAppearanceContent(
                    draftSettings = draftSettings,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange
                )
            }
            SettingsSubScreen.NOTIFICATION_INDICATORS -> {
                SettingsNotificationIndicatorsContent(
                    draftSettings = draftSettings,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange,
                    onOpenAppNotificationSettings = onOpenAppNotificationSettings
                )
            }
            SettingsSubScreen.DOCK_LAYOUT -> {
                SettingsDockLayoutContent(
                    draftSettings = draftSettings,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange
                )
            }
            SettingsSubScreen.FOLDER_LAYOUT -> {
                SettingsFolderLayoutContent(
                    draftSettings = draftSettings,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange
                )
            }
            SettingsSubScreen.WIDGET_CONFIGURATION -> {
                SettingsWidgetConfigurationContent(
                    draftSettings = draftSettings,
                    externalAppWidgetHost = appWidgetHost,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange
                )
            }
            SettingsSubScreen.APP_DRAWER_LAYOUT -> {
                SettingsAppDrawerLayoutContent(
                    draftSettings = draftSettings,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange
                )
            }
            SettingsSubScreen.SEARCH -> {
                SettingsSearchContent(
                    draftSettings = draftSettings,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange
                )
            }
            SettingsSubScreen.DISPLAY_BEHAVIOUR -> {
                SettingsDisplayBehaviourContent(
                    draftSettings = draftSettings,
                    bottomBlankSpaceDp = bottomBlankSpaceDp,
                    onSettingsChange = onSettingsChange
                )
            }
        }
    }
}
