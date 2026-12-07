package com.example.ui.screens.search

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.SearchHistoryItem
import com.example.ui.viewmodel.AppActivitySearchItem
import com.example.util.AppLaunchHelper
import com.example.util.AppShortcutHelper
import com.example.util.WebSearchHelper

/**
 * Renders the vertically scrollable list of categorized search results in DMR Launcher:
 * 1. Search History (Recent Searches when query is blank, Matching History when query is entered)
 * 2. Installed Applications & Website Shortcuts
 * 3. Dynamic & Manifest App Shortcuts
 * 4. DMR Launcher Internal Settings
 * 5. System Device Settings
 * 6. Deep App Activities
 * 7. Direct Web Search Query Action
 *
 * Designed with strict D-pad / controller traversal support and collision-free unique keys
 * for optimal Jetpack Compose LazyColumn performance.
 */
@Composable
fun SearchResultsList(
    filteredResults: SearchFilteredResults,
    searchQuery: String,
    allShortcuts: List<LauncherShortcut>,
    allAppActivities: List<AppActivitySearchItem>,
    settings: LauncherSettings,
    firstItemFocusRequester: FocusRequester,
    onFirstItemDirectionalKey: (isUp: Boolean, isDown: Boolean) -> Boolean,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onRecordSearchHistory: (SearchHistoryItem) -> Unit,
    onRemoveSearchHistory: (SearchHistoryItem) -> Unit,
    onOpenLauncherSetting: (String) -> Unit,
    onSelectShortcutForOptions: (LauncherShortcut) -> Unit,
    onCloseSearchAndClearQuery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val query = searchQuery.trim()

    val hasHistory = settings.enableSearchHistory && filteredResults.matchedHistory.isNotEmpty()
    val hasShortcuts = filteredResults.matchedShortcuts.isNotEmpty()
    val hasAppShortcuts = filteredResults.matchedAppShortcuts.isNotEmpty()
    val hasLauncherSettings = filteredResults.matchedLauncherSettings.isNotEmpty()
    val hasDeviceSettings = filteredResults.matchedDeviceSettings.isNotEmpty()
    val hasActivities = filteredResults.matchedActivities.isNotEmpty()
    val hasWebAction = settings.searchFilterShowWebSearch && query.isNotBlank()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // --- 1. SEARCH HISTORY SECTION ---
        if (settings.enableSearchHistory && filteredResults.matchedHistory.isNotEmpty()) {
            item(key = "search_history_header") {
                Text(
                    text = stringResource(R.string.search_recent_searches),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                )
            }

            itemsIndexed(filteredResults.matchedHistory, key = { index, it -> "hist_${index}_${getSearchHistoryItemKey(it)}" }) { index, historyItem ->
                val isFirst = hasHistory && index == 0
                SearchHistoryRowItem(
                    item = historyItem,
                    allShortcuts = allShortcuts,
                    allAppActivities = allAppActivities,
                    settings = settings,
                    focusRequester = if (isFirst) firstItemFocusRequester else null,
                    onDirectionalKey = if (isFirst) onFirstItemDirectionalKey else null,
                    onClick = {
                        onRecordSearchHistory(historyItem)
                        when (historyItem) {
                            is SearchHistoryItem.AppItem -> {
                                val app = allShortcuts.find {
                                    it is LauncherShortcut.App &&
                                        it.packageName == historyItem.packageName &&
                                        (historyItem.className.isBlank() || it.className == historyItem.className)
                                } ?: allShortcuts.find {
                                    it is LauncherShortcut.App && it.packageName == historyItem.packageName
                                }
                                onCloseSearchAndClearQuery()
                                if (app != null) {
                                    onShortcutClick(app)
                                } else {
                                    AppLaunchHelper.launchApp(
                                        context,
                                        historyItem.packageName,
                                        activityName = historyItem.className.ifBlank { null },
                                        appName = historyItem.label
                                    )
                                }
                            }
                            is SearchHistoryItem.WebItem -> {
                                val web = allShortcuts.find { it is LauncherShortcut.WebShortcut && (it.webId == historyItem.webId || it.url == historyItem.url) }
                                onCloseSearchAndClearQuery()
                                if (web != null) {
                                    onShortcutClick(web)
                                } else {
                                    WebSearchHelper.launchBrowserOrWebSearch(context, historyItem.url)
                                }
                            }
                            is SearchHistoryItem.SearchQueryItem -> {
                                WebSearchHelper.launchBrowserOrWebSearch(context, historyItem.query)
                                onCloseSearchAndClearQuery()
                            }
                            is SearchHistoryItem.SettingItem -> {
                                if (historyItem.actionIntent.startsWith("android.settings")) {
                                    try {
                                        context.startActivity(Intent(historyItem.actionIntent).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                                    } catch (_: Exception) {}
                                    onCloseSearchAndClearQuery()
                                } else {
                                    onCloseSearchAndClearQuery()
                                    onOpenLauncherSetting(historyItem.actionIntent)
                                }
                            }
                            is SearchHistoryItem.ActivityItem -> {
                                AppLaunchHelper.launchApp(context, historyItem.packageName, historyItem.className, appName = historyItem.appName)
                                onCloseSearchAndClearQuery()
                            }
                            is SearchHistoryItem.AppShortcutItem -> {
                                var launched = false
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N_MR1) {
                                    try {
                                        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps
                                        if (launcherApps?.hasShortcutHostPermission() == true) {
                                            launcherApps.startShortcut(historyItem.packageName, historyItem.shortcutId, null, null, android.os.Process.myUserHandle())
                                            launched = true
                                        }
                                    } catch (_: Throwable) {}
                                }
                                if (!launched) {
                                    AppLaunchHelper.launchApp(context, historyItem.packageName, appName = historyItem.label)
                                }
                                onCloseSearchAndClearQuery()
                            }
                        }
                    },
                    onLongClick = {
                        val shortcut = when (historyItem) {
                            is SearchHistoryItem.AppItem -> allShortcuts.find {
                                it is LauncherShortcut.App &&
                                    it.packageName == historyItem.packageName &&
                                    (historyItem.className.isBlank() || it.className == historyItem.className)
                            } ?: allShortcuts.find {
                                it is LauncherShortcut.App && it.packageName == historyItem.packageName
                            }
                            is SearchHistoryItem.WebItem -> allShortcuts.find { it is LauncherShortcut.WebShortcut && (it.webId == historyItem.webId || it.url == historyItem.url) }
                            is SearchHistoryItem.AppShortcutItem -> allShortcuts.find { it is LauncherShortcut.App && it.packageName == historyItem.packageName }
                            else -> null
                        }
                        if (shortcut != null) onSelectShortcutForOptions(shortcut)
                    },
                    onRemove = { onRemoveSearchHistory(historyItem) }
                )
            }
        }

        // --- 2. MATCHED APPLICATIONS & WEBSITE SHORTCUTS ---
        if (filteredResults.matchedShortcuts.isNotEmpty()) {
            item(key = "matched_apps_header") {
                Text(
                    text = stringResource(R.string.search_matched_apps),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                )
            }

            itemsIndexed(filteredResults.matchedShortcuts, key = { index, it -> "sc_${index}_${it.id}" }) { index, shortcut ->
                val isFirst = !hasHistory && hasShortcuts && index == 0
                SearchMatchedShortcutRow(
                    shortcut = shortcut,
                    settings = settings,
                    focusRequester = if (isFirst) firstItemFocusRequester else null,
                    onDirectionalKey = if (isFirst) onFirstItemDirectionalKey else null,
                    onClick = {
                        if (shortcut is LauncherShortcut.App) {
                            onRecordSearchHistory(
                                SearchHistoryItem.AppItem(
                                    label = shortcut.label,
                                    packageName = shortcut.packageName,
                                    className = shortcut.className
                                )
                            )
                        } else if (shortcut is LauncherShortcut.WebShortcut) {
                            onRecordSearchHistory(SearchHistoryItem.WebItem(title = shortcut.label, webId = shortcut.webId, url = shortcut.url))
                        } else if (shortcut is LauncherShortcut.Pinned) {
                            onRecordSearchHistory(SearchHistoryItem.AppShortcutItem(packageName = shortcut.packageName, shortcutId = shortcut.shortcutId, label = shortcut.label, appName = shortcut.appName))
                        }
                        onCloseSearchAndClearQuery()
                        onShortcutClick(shortcut)
                    },
                    onLongClick = { onSelectShortcutForOptions(shortcut) }
                )
            }
        }

        // --- 3. MATCHED DYNAMIC & MANIFEST APP SHORTCUTS ---
        if (filteredResults.matchedAppShortcuts.isNotEmpty()) {
            item(key = "matched_app_shortcuts_header") {
                Text(
                    text = stringResource(R.string.search_matched_shortcuts),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                )
            }

            itemsIndexed(filteredResults.matchedAppShortcuts, key = { index, it -> "app_sc_${index}_${it.packageName}_${it.shortcutId}" }) { index, appShortcut ->
                val isFirst = !hasHistory && !hasShortcuts && hasAppShortcuts && index == 0
                SearchMatchedAppShortcutRow(
                    shortcut = appShortcut,
                    settings = settings,
                    focusRequester = if (isFirst) firstItemFocusRequester else null,
                    onDirectionalKey = if (isFirst) onFirstItemDirectionalKey else null,
                    onClick = {
                        onRecordSearchHistory(
                            SearchHistoryItem.AppShortcutItem(
                                packageName = appShortcut.packageName,
                                shortcutId = appShortcut.shortcutId,
                                label = appShortcut.shortLabel,
                                appName = appShortcut.appName
                            )
                        )
                        onCloseSearchAndClearQuery()
                        AppShortcutHelper.launchDynamicShortcut(context, appShortcut)
                    },
                    onLongClick = {
                        val parentApp = allShortcuts.find { it is LauncherShortcut.App && it.packageName == appShortcut.packageName }
                        if (parentApp != null) {
                            onSelectShortcutForOptions(parentApp)
                        }
                    }
                )
            }
        }

        // --- 4. MATCHED DMR LAUNCHER INTERNAL SETTINGS ---
        if (filteredResults.matchedLauncherSettings.isNotEmpty()) {
            item(key = "matched_launcher_settings_header") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                )
            }

            itemsIndexed(filteredResults.matchedLauncherSettings, key = { index, it -> "lset_${index}_${it.destinationKey}" }) { index, lSet ->
                val isFirst = !hasHistory && !hasShortcuts && !hasAppShortcuts && hasLauncherSettings && index == 0
                SearchMatchedLauncherSettingRow(
                    item = lSet,
                    settings = settings,
                    focusRequester = if (isFirst) firstItemFocusRequester else null,
                    onDirectionalKey = if (isFirst) onFirstItemDirectionalKey else null,
                    onClick = {
                        onRecordSearchHistory(
                            SearchHistoryItem.SettingItem(
                                title = lSet.title,
                                description = lSet.description,
                                actionIntent = lSet.destinationKey
                            )
                        )
                        onCloseSearchAndClearQuery()
                        onOpenLauncherSetting(lSet.destinationKey)
                    }
                )
            }
        }

        // --- 5. MATCHED SYSTEM DEVICE SETTINGS ---
        if (filteredResults.matchedDeviceSettings.isNotEmpty()) {
            item(key = "matched_dev_settings_header") {
                Text(
                    text = stringResource(R.string.search_filter_device_settings),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                )
            }

            itemsIndexed(filteredResults.matchedDeviceSettings, key = { index, it -> "devset_${index}_${it.actionIntent}" }) { index, dSet ->
                val isFirst = !hasHistory && !hasShortcuts && !hasAppShortcuts && !hasLauncherSettings && hasDeviceSettings && index == 0
                SearchMatchedDeviceSettingRow(
                    item = dSet,
                    settings = settings,
                    focusRequester = if (isFirst) firstItemFocusRequester else null,
                    onDirectionalKey = if (isFirst) onFirstItemDirectionalKey else null,
                    onClick = {
                        onRecordSearchHistory(
                            SearchHistoryItem.SettingItem(
                                title = dSet.title,
                                description = dSet.description,
                                actionIntent = dSet.actionIntent
                            )
                        )
                        try {
                            context.startActivity(Intent(dSet.actionIntent).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                        } catch (_: Exception) {}
                        onCloseSearchAndClearQuery()
                    }
                )
            }
        }

        // --- 6. MATCHED DEEP APP ACTIVITIES ---
        if (filteredResults.matchedActivities.isNotEmpty()) {
            item(key = "matched_activities_header") {
                Text(
                    text = stringResource(R.string.search_matched_activities),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                )
            }

            itemsIndexed(filteredResults.matchedActivities, key = { index, it -> "act_${index}_${it.packageName}_${it.className}" }) { index, act ->
                val isFirst = !hasHistory && !hasShortcuts && !hasAppShortcuts && !hasLauncherSettings && !hasDeviceSettings && hasActivities && index == 0
                SearchMatchedActivityRow(
                    activity = act,
                    settings = settings,
                    focusRequester = if (isFirst) firstItemFocusRequester else null,
                    onDirectionalKey = if (isFirst) onFirstItemDirectionalKey else null,
                    onClick = {
                        onRecordSearchHistory(
                            SearchHistoryItem.ActivityItem(
                                label = act.label,
                                packageName = act.packageName,
                                className = act.className,
                                appName = act.appName
                            )
                        )
                        AppLaunchHelper.launchApp(context, act.packageName, act.className, appName = act.appName)
                        onCloseSearchAndClearQuery()
                    }
                )
            }
        }

        // --- 7. DEDICATED WEB SEARCH SECTION ---
        if (settings.searchFilterShowWebSearch && query.isNotBlank()) {
            item(key = "web_search_section_header") {
                Text(
                    text = stringResource(R.string.search_filter_web_search),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                )
            }

            val isFirst = !hasHistory && !hasShortcuts && !hasAppShortcuts && !hasLauncherSettings && !hasDeviceSettings && !hasActivities && hasWebAction
            item(key = "web_search_direct_action") {
                SearchDirectWebActionItem(
                    query = query,
                    settings = settings,
                    focusRequester = if (isFirst) firstItemFocusRequester else null,
                    onDirectionalKey = if (isFirst) onFirstItemDirectionalKey else null,
                    onClick = {
                        onRecordSearchHistory(SearchHistoryItem.SearchQueryItem(query = query))
                        WebSearchHelper.launchBrowserOrWebSearch(context, query)
                        onCloseSearchAndClearQuery()
                    }
                )
            }
        }
    }
}
