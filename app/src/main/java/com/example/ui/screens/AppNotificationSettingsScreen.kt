package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.core.view.WindowCompat
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView
import com.example.ui.theme.isColorLight
import com.example.ui.theme.parseHexColor

private enum class NotificationFilterTab {
    ALL,
    ACTIVE,
    IGNORED
}

/**
 * Settings screen allowing users to granularly toggle notification indicator dots
 * for each individual installed application in DMR Launcher.
 */
@Composable
fun AppNotificationSettingsScreen(
    settings: LauncherSettings,
    allApps: List<LauncherShortcut.App>,
    onToggleIgnoreApp: (packageName: String, ignore: Boolean) -> Unit,
    onSetAllIgnored: (ignoreAll: Boolean) -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler {
        onBackClick()
    }

    val isLightBg = isColorLight(MaterialTheme.colorScheme.background)
    val view = LocalView.current
    DisposableEffect(view, isLightBg) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = isLightBg
                isAppearanceLightNavigationBars = isLightBg
            }
        }
        onDispose { }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(NotificationFilterTab.ALL) }

    val sortedApps = remember(allApps) {
        allApps.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    val totalCount = sortedApps.size
    val ignoredCount = sortedApps.count { settings.ignoredNotificationPackages.contains(it.packageName) }
    val activeCount = totalCount - ignoredCount

    val filteredApps = remember(sortedApps, searchQuery, selectedTab, settings.ignoredNotificationPackages) {
        sortedApps.filter { app ->
            val isIgnored = settings.ignoredNotificationPackages.contains(app.packageName)
            val matchesTab = when (selectedTab) {
                NotificationFilterTab.ALL -> true
                NotificationFilterTab.ACTIVE -> !isIgnored
                NotificationFilterTab.IGNORED -> isIgnored
            }
            val matchesSearch = if (searchQuery.isBlank()) true
            else app.label.contains(searchQuery, ignoreCase = true) || app.packageName.contains(searchQuery, ignoreCase = true)

            matchesTab && matchesSearch
        }
    }

    val indicatorColor = parseHexColor(settings.notificationIndicatorColorHex, MaterialTheme.colorScheme.primary)
    Column(
        modifier = Modifier
            .testTag("app_notification_settings_screen")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        // Top Navigation Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_subscreen_notification_indicators_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.app_notif_summary_format, activeCount, ignoredCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Overview & Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = LauncherUiShapes.getContainerShape(settings.uiStyle),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_notif_overview_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.app_notif_overview_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onSetAllIgnored(false) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.app_notif_action_enable_all), fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = { onSetAllIgnored(true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.app_notif_action_ignore_all), fontSize = 13.sp)
                    }
                }
            }
        }

        // Search Input Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.app_notif_search_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.action_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.action_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = LauncherUiShapes.getPillShape(settings.uiStyle),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("app_notification_search_input")
        )

        // Filter Tabs (All, Active, Ignored)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            FilterChip(
                selected = selectedTab == NotificationFilterTab.ALL,
                onClick = { selectedTab = NotificationFilterTab.ALL },
                label = { Text(pluralStringResource(R.plurals.app_notif_tab_all_format, totalCount, totalCount)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
            FilterChip(
                selected = selectedTab == NotificationFilterTab.ACTIVE,
                onClick = { selectedTab = NotificationFilterTab.ACTIVE },
                label = { Text(pluralStringResource(R.plurals.app_notif_tab_active_format, activeCount, activeCount)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
            FilterChip(
                selected = selectedTab == NotificationFilterTab.IGNORED,
                onClick = { selectedTab = NotificationFilterTab.IGNORED },
                label = { Text(pluralStringResource(R.plurals.app_notif_tab_ignored_format, ignoredCount, ignoredCount)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }

        // App List
        if (filteredApps.isEmpty()) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (searchQuery.isNotBlank()) stringResource(R.string.app_notif_no_matches_format, searchQuery)
                    else stringResource(R.string.app_notif_empty_category),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = filteredApps,
                    key = { index, app -> "notif_app_${index}_${app.packageName}" }
                ) { _, app ->
                    val isIgnored = settings.ignoredNotificationPackages.contains(app.packageName)
                    val isIndicatorActive = !isIgnored

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = LauncherUiShapes.getItemShape(settings.uiStyle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onToggleIgnoreApp(app.packageName, isIndicatorActive)
                            }
                            .testTag("app_notification_item_${app.packageName}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            AppIconView(
                                shortcut = app,
                                showLabel = false,
                                iconSize = 44.dp,
                                iconScalePercent = settings.iconScalePercent,
                                iconLabelFontSizeSp = settings.iconLabelFontSizeSp,
                                globalSaturationPercent = settings.iconSaturationPercent,
                                globalHueShiftDegrees = settings.iconHueShiftDegrees,
                                isLaunchDeterrentEnabled = false,
                                enableGlobalColorFilter = settings.enableGlobalIconColorFilter,
                                iconColorFilterRedPercent = settings.iconColorFilterRedPercent,
                                iconColorFilterGreenPercent = settings.iconColorFilterGreenPercent,
                                iconColorFilterBluePercent = settings.iconColorFilterBluePercent,
                                enableAdaptiveIcons = settings.enableAdaptiveIcons,
                                enableLegacyAdaptiveIcons = settings.enableLegacyAdaptiveIcons,
                                adaptiveIconShape = settings.adaptiveIconShape,
                                enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
                                enablePressAnimation = false,
                                hasNotification = isIndicatorActive,
                                notificationIndicatorStyle = settings.notificationIndicatorStyle,
                                notificationIndicatorColor = indicatorColor,
                                notificationDotSizePercent = settings.notificationDotSizePercent,
                                enableNotificationDotPulseAnimation = false,
                                onClick = { onToggleIgnoreApp(app.packageName, isIndicatorActive) }
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (isIndicatorActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (isIndicatorActive) stringResource(R.string.app_notif_badge_active) else stringResource(R.string.app_notif_badge_ignored),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = if (isIndicatorActive) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Switch(
                                checked = isIndicatorActive,
                                onCheckedChange = { checked ->
                                    onToggleIgnoreApp(app.packageName, !checked)
                                },
                                modifier = Modifier.testTag("switch_${app.packageName}")
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
