package com.example.ui.screens.search

import com.example.data.model.DeviceSettingSearchItem
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.SearchHistoryItem
import com.example.data.model.matchesSearchTokens
import com.example.ui.viewmodel.AppActivitySearchItem
import com.example.util.DynamicAppShortcut

/**
 * Encapsulates the filtered search results across all searchable domains in DMR Launcher:
 * Search History, Installed Applications, Website Shortcuts, Dynamic/Manifest App Shortcuts,
 * Launcher Settings, System Device Settings, and Deep App Activities.
 *
 * This container is designed for instantaneous, allocation-minimised rendering within Jetpack Compose LazyLists.
 */
data class SearchFilteredResults(
    val matchedHistory: List<SearchHistoryItem> = emptyList(),
    val matchedShortcuts: List<LauncherShortcut> = emptyList(),
    val matchedAppShortcuts: List<DynamicAppShortcut> = emptyList(),
    val matchedLauncherSettings: List<LauncherSettingSearchItem> = emptyList(),
    val matchedDeviceSettings: List<DeviceSettingSearchItem> = emptyList(),
    val matchedActivities: List<AppActivitySearchItem> = emptyList()
)

/**
 * High-performance search filtering pipeline.
 *
 * Tokenises the user's search query, indexes items across multiple domains, and produces
 * a structured [SearchFilteredResults] instance optimised for immediate display.
 *
 * All operations run cleanly with minimal allocations to conserve device memory and processing power.
 *
 * @param searchQuery The active raw search query from the user.
 * @param allShortcuts All installed application and website shortcuts.
 * @param allAppShortcuts All discovered dynamic and manifest app shortcuts.
 * @param deviceSettings Built-in system device settings items.
 * @param allAppActivities Deep launchable activities across installed packages.
 * @param searchHistory Stored historical search records.
 * @param enableSearchHistory Whether search history display and matching is enabled in settings.
 * @param settings The full active launcher settings containing persistent category filter flags.
 * @return Filtered, ranked, and deduplicated search results.
 */
fun filterSearchResults(
    searchQuery: String,
    allShortcuts: List<LauncherShortcut>,
    allAppShortcuts: List<DynamicAppShortcut>,
    deviceSettings: List<DeviceSettingSearchItem>,
    allAppActivities: List<AppActivitySearchItem>,
    searchHistory: List<SearchHistoryItem>,
    enableSearchHistory: Boolean = true,
    settings: LauncherSettings = LauncherSettings(enableSearchHistory = enableSearchHistory),
    launcherSettingsCatalog: List<LauncherSettingSearchItem> = DMR_LAUNCHER_SETTINGS_CATALOG
): SearchFilteredResults {
    val query = searchQuery.trim().lowercase()

    val appShortcuts = allShortcuts.filterIsInstance<LauncherShortcut.App>()
    val appById = appShortcuts.associateBy { it.id }
    val appByPackage = appShortcuts.associateBy { it.packageName }

    fun findLiveApp(packageName: String, className: String = ""): LauncherShortcut.App? {
        if (className.isNotBlank()) {
            val compId = LauncherShortcut.appComponentId(packageName, className)
            appById[compId]?.let { return it }
        }
        return appByPackage[packageName]
    }

    fun customLabelFor(packageName: String, className: String = ""): String? {
        val compId = if (className.isNotBlank()) LauncherShortcut.appComponentId(packageName, className) else null
        return (compId?.let { settings.customAppLabels[it] } ?: settings.customAppLabels[packageName])
            ?.trim()?.takeIf { it.isNotBlank() }
    }

    fun effectiveAppName(packageName: String, fallbackName: String, className: String = ""): String {
        val custom = customLabelFor(packageName, className)
        return custom ?: findLiveApp(packageName, className)?.label ?: fallbackName
    }

    // 1. Blank Query: Provide default initial lists for instantaneous discovery upon opening search
    if (query.isBlank()) {
        val shortcuts = if (settings.searchFilterShowApps) allShortcuts.sortedBy { it.label.lowercase() } else emptyList()

        val appShortcuts = if (settings.searchFilterShowAppShortcuts) {
            allAppShortcuts
                .distinctBy { "${it.packageName}_${it.shortcutId}" }
                .sortedWith(
                    compareBy<DynamicAppShortcut> { effectiveAppName(it.packageName, it.appName).lowercase() }
                        .thenBy { it.shortLabel.lowercase() }
                )
        } else {
            emptyList()
        }

        val launcherSettings = if (settings.searchFilterShowLauncherSettings) launcherSettingsCatalog else emptyList()
        val devSettings = if (settings.searchFilterShowDeviceSettings) deviceSettings else emptyList()

        return SearchFilteredResults(
            matchedHistory = if (enableSearchHistory && settings.searchFilterShowHistory) searchHistory else emptyList(),
            matchedShortcuts = shortcuts,
            matchedAppShortcuts = appShortcuts,
            matchedLauncherSettings = launcherSettings,
            matchedDeviceSettings = devSettings,
            matchedActivities = emptyList() // Deep activities omitted when blank to preserve performance
        )
    }

    // 2. Tokenised Query Parsing: Break into normalised whitespace-delimited tokens
    val queryTokens = query.split(Regex("\\s+")).filter { it.isNotBlank() }

    // Domain 0: Search History Items (matches edited names and original names)
    val matchedHistory = if (enableSearchHistory && settings.searchFilterShowHistory) {
        searchHistory.filter { item ->
            if (matchesSearchTokens(item, queryTokens)) {
                true
            } else {
                when (item) {
                    is SearchHistoryItem.AppItem -> {
                        val liveApp = findLiveApp(item.packageName, item.className)
                        val customName = customLabelFor(item.packageName, item.className).orEmpty()
                        val pkgLower = item.packageName.lowercase()
                        val storedLower = item.label.lowercase()
                        val editedLower = (liveApp?.label ?: customName).lowercase()
                        val origLower = (liveApp?.originalLabel ?: "").lowercase()
                        queryTokens.all { token ->
                            editedLower.contains(token) || origLower.contains(token) ||
                                storedLower.contains(token) || pkgLower.contains(token)
                        }
                    }
                    is SearchHistoryItem.ActivityItem -> {
                        val liveApp = findLiveApp(item.packageName, item.className)
                        val customName = customLabelFor(item.packageName, item.className).orEmpty()
                        val editedAppLower = (liveApp?.label ?: customName).lowercase()
                        val origAppLower = (liveApp?.originalLabel ?: item.appName).lowercase()
                        val labelLower = item.label.lowercase()
                        val clsLower = item.className.lowercase()
                        val pkgLower = item.packageName.lowercase()
                        queryTokens.all { token ->
                            labelLower.contains(token) || editedAppLower.contains(token) ||
                                origAppLower.contains(token) || clsLower.contains(token) || pkgLower.contains(token)
                        }
                    }
                    is SearchHistoryItem.AppShortcutItem -> {
                        val liveApp = appByPackage[item.packageName]
                        val customName = settings.customAppLabels[item.packageName]?.trim().orEmpty()
                        val editedAppLower = (liveApp?.label ?: customName).lowercase()
                        val origAppLower = (liveApp?.originalLabel ?: item.appName).lowercase()
                        val labelLower = item.label.lowercase()
                        val idLower = item.shortcutId.lowercase()
                        val pkgLower = item.packageName.lowercase()
                        queryTokens.all { token ->
                            labelLower.contains(token) || editedAppLower.contains(token) ||
                                origAppLower.contains(token) || idLower.contains(token) || pkgLower.contains(token)
                        }
                    }
                    else -> false
                }
            }
        }.sortedWith(
            compareByDescending<SearchHistoryItem> { item ->
                val primaryText = when (item) {
                    is SearchHistoryItem.AppItem -> effectiveAppName(item.packageName, item.label, item.className)
                    is SearchHistoryItem.WebItem -> item.title
                    is SearchHistoryItem.SearchQueryItem -> item.query
                    is SearchHistoryItem.ActivityItem -> item.label
                    is SearchHistoryItem.SettingItem -> item.title
                    is SearchHistoryItem.AppShortcutItem -> item.label
                }
                val origText = if (item is SearchHistoryItem.AppItem) findLiveApp(item.packageName, item.className)?.originalLabel ?: item.label else primaryText
                primaryText.equals(query, ignoreCase = true) || origText.equals(query, ignoreCase = true)
            }.thenByDescending { item ->
                val primaryText = when (item) {
                    is SearchHistoryItem.AppItem -> effectiveAppName(item.packageName, item.label, item.className)
                    is SearchHistoryItem.WebItem -> item.title
                    is SearchHistoryItem.SearchQueryItem -> item.query
                    is SearchHistoryItem.ActivityItem -> item.label
                    is SearchHistoryItem.SettingItem -> item.title
                    is SearchHistoryItem.AppShortcutItem -> item.label
                }
                val origText = if (item is SearchHistoryItem.AppItem) findLiveApp(item.packageName, item.className)?.originalLabel ?: item.label else primaryText
                primaryText.startsWith(query, ignoreCase = true) || origText.startsWith(query, ignoreCase = true)
            }.thenByDescending { it.timestamp }
        )
    } else {
        emptyList()
    }

    // Domain 1: Applications and Website Shortcuts (including hidden apps, which remain searchable)
    // Matches both edited display label and unmodified system originalLabel.
    val matchedShortcuts = if (settings.searchFilterShowApps) {
        allShortcuts.filter { sc ->
            val labelLower = sc.label.lowercase()
            val originalLower = if (sc is LauncherShortcut.App) sc.originalLabel.lowercase() else ""
            val appLower = if (sc is LauncherShortcut.Pinned) sc.appName.lowercase() else ""
            val pkgLower = when (sc) {
                is LauncherShortcut.App -> sc.packageName.lowercase()
                is LauncherShortcut.Pinned -> sc.packageName.lowercase()
                else -> ""
            }
            val urlLower = if (sc is LauncherShortcut.WebShortcut) sc.url.lowercase() else ""
            queryTokens.all { token ->
                labelLower.contains(token) ||
                    originalLower.contains(token) ||
                    pkgLower.contains(token) ||
                    urlLower.contains(token) ||
                    appLower.contains(token)
            }
        }.sortedWith(
            compareByDescending<LauncherShortcut> { sc ->
                sc.label.equals(query, ignoreCase = true) ||
                    (sc is LauncherShortcut.App && sc.originalLabel.equals(query, ignoreCase = true))
            }.thenByDescending { sc ->
                sc.label.startsWith(query, ignoreCase = true) ||
                    (sc is LauncherShortcut.App && sc.originalLabel.startsWith(query, ignoreCase = true))
            }.thenBy { it.label.lowercase() }
        )
    } else {
        emptyList()
    }

    // Domain 1b: Dynamic & Manifest App Shortcuts (e.g. "New Tab", "Compose", "Scan QR")
    val matchedAppShortcuts = if (settings.searchFilterShowAppShortcuts) {
        allAppShortcuts.filter { sc ->
            val labelLower = sc.shortLabel.lowercase()
            val longLower = sc.longLabel?.lowercase() ?: ""
            val origAppLower = sc.appName.lowercase()
            val editedAppLower = effectiveAppName(sc.packageName, sc.appName).lowercase()
            val pkgLower = sc.packageName.lowercase()
            queryTokens.all { token ->
                labelLower.contains(token) ||
                    longLower.contains(token) ||
                    origAppLower.contains(token) ||
                    editedAppLower.contains(token) ||
                    pkgLower.contains(token)
            }
        }.distinctBy { "${it.packageName}_${it.shortcutId}" }.sortedWith(
            compareByDescending<DynamicAppShortcut> { it.shortLabel.equals(query, ignoreCase = true) }
                .thenByDescending { it.shortLabel.startsWith(query, ignoreCase = true) }
                .thenByDescending { sc ->
                    effectiveAppName(sc.packageName, sc.appName).startsWith(query, ignoreCase = true) ||
                        sc.appName.startsWith(query, ignoreCase = true)
                }
                .thenBy { it.shortLabel.lowercase() }
        )
    } else {
        emptyList()
    }

    // Domain 2: DMR Launcher Internal Settings
    val matchedLauncherSettings = if (settings.searchFilterShowLauncherSettings) {
        launcherSettingsCatalog.filter { item ->
            val titleLower = item.title.lowercase()
            val descLower = item.description.lowercase()
            val kw = item.keywords
            queryTokens.all { token ->
                titleLower.contains(token) || descLower.contains(token) || kw.any { it.contains(token) }
            }
        }
    } else {
        emptyList()
    }

    // Domain 3: System Device Settings
    val matchedDeviceSettings = if (settings.searchFilterShowDeviceSettings) {
        deviceSettings.filter { item ->
            val titleLower = item.title.lowercase()
            val descLower = item.description.lowercase()
            queryTokens.all { token ->
                titleLower.contains(token) ||
                    descLower.contains(token) ||
                    item.keywords.any { it.lowercase().contains(token) }
            }
        }
    } else {
        emptyList()
    }

    // Domain 4: Deep App Activities (capped to top 30 to avoid CPU/memory pressure)
    val matchedActivities = if (settings.searchFilterShowAppActivities) {
        val matchedAppIds = matchedShortcuts.filterIsInstance<LauncherShortcut.App>().map { it.id }.toSet()
        val matchedPkgs = matchedShortcuts.filterIsInstance<LauncherShortcut.App>().map { it.packageName }.toSet()
        allAppActivities.filter { act ->
            val compId = LauncherShortcut.appComponentId(act.packageName, act.className)
            if (compId in matchedAppIds) {
                return@filter false
            }
            val editedAppName = effectiveAppName(act.packageName, act.appName, act.className)
            if (act.packageName in matchedPkgs &&
                (act.label.equals(act.appName, ignoreCase = true) || act.label.equals(editedAppName, ignoreCase = true))
            ) {
                return@filter false
            }
            val labelLower = act.label.lowercase()
            val origAppLower = act.appName.lowercase()
            val editedAppLower = editedAppName.lowercase()
            val classLower = act.className.lowercase()
            queryTokens.all { token ->
                labelLower.contains(token) ||
                    origAppLower.contains(token) ||
                    editedAppLower.contains(token) ||
                    classLower.contains(token)
            }
        }.take(30)
    } else {
        emptyList()
    }

    return SearchFilteredResults(
        matchedHistory = matchedHistory,
        matchedShortcuts = matchedShortcuts,
        matchedAppShortcuts = matchedAppShortcuts,
        matchedLauncherSettings = matchedLauncherSettings,
        matchedDeviceSettings = matchedDeviceSettings,
        matchedActivities = matchedActivities
    )
}
