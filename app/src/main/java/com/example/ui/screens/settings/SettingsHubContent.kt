package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.ui.screens.SettingsSubScreen
import com.example.ui.theme.LauncherUiShapes

/**
 * Hub Screen: Main overview linking to each Spoke with descriptions,
 * while keeping the Advanced section at the bottom of the Hub.
 */
@Composable
fun SettingsHubContent(
    draftSettings: LauncherSettings,
    hubScrollState: ScrollState,
    bottomBlankSpaceDp: Dp = 24.dp,
    onOpenCategoryManager: () -> Unit,
    onOpenWebsiteShortcutManager: () -> Unit,
    onOpenHiddenAppsManager: () -> Unit,
    onOpenPinnedShortcutsManager: () -> Unit = {},
    onNavigateSubScreen: (SettingsSubScreen) -> Unit,
    onOpenTutorial: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val containerShape = LauncherUiShapes.getContainerShape(draftSettings.uiStyle)
    val isDefaultLauncher = remember(context) {
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
            val resolveInfo = context.packageManager.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            resolveInfo?.activityInfo?.packageName == context.packageName
        } catch (_: Throwable) {
            false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(hubScrollState)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // --- DEFAULT LAUNCHER ACTION ---
        if (!isDefaultLauncher) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = containerShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = stringResource(R.string.settings_default_home_banner_title),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_default_home_banner_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.settings_default_home_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_HOME_SETTINGS)
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                try {
                                    val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                                    context.startActivity(intent)
                                } catch (ex: Exception) {
                                    try {
                                        Toast.makeText(
                                            context,
                                            resources.getString(R.string.toast_cannot_open_home_settings),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } catch (_: Throwable) {}
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(stringResource(R.string.settings_action_set_default))
                    }
                }
            }
        }

        // --- 1. APP & SHORTCUT MANAGEMENT ---
        SettingsSectionHeader(stringResource(R.string.settings_section_shortcuts))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = containerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingsNavigationItem(
                    icon = Icons.Default.Category,
                    title = stringResource(R.string.settings_item_categories_title),
                    subtitle = stringResource(R.string.settings_item_categories_subtitle),
                    onClick = onOpenCategoryManager
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.VisibilityOff,
                    title = stringResource(R.string.settings_item_hidden_apps_title),
                    subtitle = stringResource(R.string.settings_item_hidden_apps_subtitle),
                    onClick = onOpenHiddenAppsManager
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.Language,
                    title = stringResource(R.string.settings_item_website_shortcuts_title),
                    subtitle = stringResource(R.string.settings_item_website_shortcuts_subtitle),
                    onClick = onOpenWebsiteShortcutManager
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.Star,
                    title = stringResource(R.string.settings_item_pinned_shortcuts_title),
                    subtitle = stringResource(R.string.settings_item_pinned_shortcuts_subtitle),
                    onClick = onOpenPinnedShortcutsManager
                )
            }
        }

        // --- 2. CUSTOMISATION & THEME SPOKES ---
        SettingsSectionHeader(stringResource(R.string.settings_section_appearance))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = containerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingsNavigationItem(
                    icon = Icons.Default.Palette,
                    title = stringResource(R.string.settings_subscreen_launcher_appearance_title),
                    subtitle = stringResource(R.string.settings_subscreen_launcher_appearance_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.LAUNCHER_APPEARANCE) }
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.Animation,
                    title = stringResource(R.string.settings_subscreen_display_behaviour_title),
                    subtitle = stringResource(R.string.settings_subscreen_display_behaviour_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.DISPLAY_BEHAVIOUR) }
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.PhoneAndroid,
                    title = stringResource(R.string.settings_subscreen_icon_appearance_title),
                    subtitle = stringResource(R.string.settings_subscreen_icon_appearance_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.ICON_APPEARANCE) }
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.Notifications,
                    title = stringResource(R.string.settings_subscreen_notification_indicators_title),
                    subtitle = stringResource(R.string.settings_subscreen_notification_indicators_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.NOTIFICATION_INDICATORS) }
                )
            }
        }

        // --- 3. LAYOUT & GESTURES SPOKES ---
        SettingsSectionHeader(stringResource(R.string.settings_section_layout_gestures))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = containerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingsNavigationItem(
                    icon = Icons.Default.Home,
                    title = stringResource(R.string.settings_subscreen_dock_layout_title),
                    subtitle = stringResource(R.string.settings_subscreen_dock_layout_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.DOCK_LAYOUT) }
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.Folder,
                    title = stringResource(R.string.settings_subscreen_folder_layout_title),
                    subtitle = stringResource(R.string.settings_subscreen_folder_layout_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.FOLDER_LAYOUT) },
                    modifier = Modifier.testTag("settings_hub_folder_layout")
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.Widgets,
                    title = stringResource(R.string.settings_subscreen_widget_configuration_title),
                    subtitle = stringResource(R.string.settings_subscreen_widget_configuration_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.WIDGET_CONFIGURATION) },
                    modifier = Modifier.testTag("settings_hub_widget_configuration")
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.Apps,
                    title = stringResource(R.string.settings_subscreen_app_drawer_layout_title),
                    subtitle = stringResource(R.string.settings_subscreen_app_drawer_layout_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.APP_DRAWER_LAYOUT) }
                )
                HorizontalDivider()
                SettingsNavigationItem(
                    icon = Icons.Default.Search,
                    title = stringResource(R.string.settings_subscreen_search_title),
                    subtitle = stringResource(R.string.settings_subscreen_search_subtitle),
                    onClick = { onNavigateSubScreen(SettingsSubScreen.SEARCH) }
                )
            }
        }

        // --- 4. ADVANCED SECTION (Maintained at bottom of Hub Screen) ---
        SettingsSectionHeader(stringResource(R.string.settings_section_advanced))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = containerShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_app_build_number),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_build_code_format, com.example.BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenTutorial,
                    modifier = Modifier.fillMaxWidth().testTag("open_tutorial_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_action_revisit_tutorial))
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        // Open the DMR Launcher GitHub repository so users can star or contribute
                        val githubRepoUrl = "https://github.com/dmrdev727/dmr-launcher-oss"
                        try {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(githubRepoUrl)
                            )
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            try {
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.toast_cannot_open_github),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } catch (_: Throwable) {}
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("star_github_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_action_star_github))
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.settings_backup_restore_title),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_backup_restore_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.settings_action_backup))
                    }
                    Button(
                        onClick = onImportBackup,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.settings_action_restore))
                    }
                }
            }
        }

        }

        SettingsBottomSpacer(bottomBlankSpaceDp)
    }
}
