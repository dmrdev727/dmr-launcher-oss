package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategoryEntity
import com.example.data.model.DeviceSettingSearchItem
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.SearchHistoryItem
import com.example.ui.screens.drawer.EditWebsiteShortcutDialog
import com.example.ui.screens.search.SearchCategoryFilterBar
import com.example.ui.screens.search.SearchFilteredResults
import com.example.ui.screens.search.SearchResultOptionsDialog
import com.example.ui.screens.search.SearchResultsList
import com.example.ui.screens.search.SearchTopBar
import com.example.ui.screens.search.filterSearchResults
import com.example.ui.screens.search.getLocalizedLauncherSettingsCatalog
import com.example.ui.screens.search.searchHorizontalSwipeToHome
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.AppActivitySearchItem
import com.example.util.AppLaunchHelper
import com.example.util.AppShortcutHelper
import com.example.util.DynamicAppShortcut
import com.example.util.WebSearchHelper

/**
 * High-performance search screen searching installed apps, website shortcuts,
 * launcher settings, device settings, and system app activities.
 */
@Composable
fun SearchScreen(
    searchQuery: String,
    allShortcuts: List<LauncherShortcut>,
    allAppShortcuts: List<DynamicAppShortcut> = emptyList(),
    deviceSettings: List<DeviceSettingSearchItem>,
    allAppActivities: List<AppActivitySearchItem>,
    searchHistory: List<SearchHistoryItem>,
    hiddenAppPackages: Set<String>,
    wallpaperColorHex: String,
    settings: LauncherSettings,
    categories: List<AppCategoryEntity> = emptyList(),
    onQueryChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onRecordSearchHistory: (SearchHistoryItem) -> Unit,
    onAddToDock: (LauncherShortcut) -> Unit,
    onHideApp: (String) -> Unit,
    onUnhideApp: ((String) -> Unit)? = null,
    onUpdateWebsiteShortcut: ((id: Long, title: String, url: String, colorHex: String, categoryId: Long?) -> Unit)? = null,
    onDeleteWebsiteShortcut: ((id: Long) -> Unit)? = null,
    onRemoveSearchHistory: (SearchHistoryItem) -> Unit,
    onOpenLauncherSetting: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: (((LauncherSettings) -> LauncherSettings) -> Unit)? = null,
    onRenamePinnedShortcut: ((pinnedId: Long, newName: String) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var selectedShortcutForOptions by remember { mutableStateOf<LauncherShortcut?>(null) }
    var editingWebShortcut by remember { mutableStateOf<LauncherShortcut.WebShortcut?>(null) }

    // Always clear the search query whenever the user leaves the Search screen
    DisposableEffect(Unit) {
        onDispose {
            try {
                keyboardController?.hide()
            } catch (_: Exception) {}
            onQueryChange("")
        }
    }

    // Ensure keyboard opens first before populating search result list
    var isReadyToPopulate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
            keyboardController?.show()
        } catch (_: Exception) {}
        // Let soft keyboard window initiate first before rendering search result list
        kotlinx.coroutines.delay(40L)
        isReadyToPopulate = true
    }

    val localizedLauncherCatalog = remember(context) {
        getLocalizedLauncherSettingsCatalog(context)
    }

    // Token indexing and filtering pipeline (populates after keyboard is initiated)
    val filteredResults = remember(
        isReadyToPopulate,
        searchQuery,
        allShortcuts,
        allAppShortcuts,
        deviceSettings,
        allAppActivities,
        searchHistory,
        settings,
        localizedLauncherCatalog
    ) {
        if (!isReadyToPopulate) {
            SearchFilteredResults()
        } else {
            filterSearchResults(
                searchQuery = searchQuery,
                allShortcuts = allShortcuts,
                allAppShortcuts = allAppShortcuts,
                deviceSettings = deviceSettings,
                allAppActivities = allAppActivities,
                searchHistory = searchHistory,
                enableSearchHistory = settings.enableSearchHistory,
                settings = settings,
                launcherSettingsCatalog = localizedLauncherCatalog
            )
        }
    }

    val isSystemDark = isSystemInDarkTheme()
    val isEffectiveDark = remember(settings.themeMode, isSystemDark) {
        when (settings.themeMode.uppercase()) {
            "DARK" -> true
            "LIGHT" -> false
            else -> isSystemDark
        }
    }

    // Resolve the active wallpaper / background colour configured in Wallpaper & Colour settings
    val effectiveWpHex = remember(wallpaperColorHex, settings, isEffectiveDark) {
        if (wallpaperColorHex.isNotBlank()) wallpaperColorHex else settings.effectiveWallpaperColorHex(isEffectiveDark)
    }
    val searchResultsBackgroundColor = remember(effectiveWpHex, isEffectiveDark) {
        val fallback = if (isEffectiveDark) Color(0xFF18181B) else Color(0xFFF1F5F9)
        parseHexColor(effectiveWpHex, fallback)
    }

    // Unified helper to immediately dismiss the software keyboard, clear the search text box,
    // and navigate back to the home screen whenever the user launches any search result.
    val closeSearchAndClearQuery: () -> Unit = {
        try {
            keyboardController?.hide()
        } catch (_: Exception) {}
        onQueryChange("")
        onBackClick()
    }

    val firstItemFocusRequester = remember { FocusRequester() }

    BackHandler {
        closeSearchAndClearQuery()
    }

    val onFirstItemDirectionalKey: (Boolean, Boolean) -> Boolean = { isUp, _ ->
        if (isUp) {
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Throwable) {}
            true
        } else {
            false
        }
    }

    val view = LocalView.current
    val navBarColor = MaterialTheme.colorScheme.background.toArgb()
    DisposableEffect(view, isEffectiveDark, navBarColor) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            window.navigationBarColor = navBarColor
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isEffectiveDark
                isAppearanceLightNavigationBars = !isEffectiveDark
            }
        }
        onDispose { }
    }

    // Outer Surface draws background edge-to-edge behind system bars while safeDrawing insets
    // keep the back button, search input box, filter chips, and results card clear of
    // landscape navigation bars, status/caption bars, display cutouts, and the keyboard.
    Surface(
        modifier = Modifier
            .testTag("search_screen")
            .fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_top_bar_container")
            ) {
                SearchTopBar(
                    searchQuery = searchQuery,
                    focusRequester = focusRequester,
                    onQueryChange = onQueryChange,
                    onBackClick = closeSearchAndClearQuery,
                    onSearchSubmit = {
                    val query = searchQuery.trim()
                    if (query.isNotBlank()) {
                        val action = settings.searchEnterKeyAction.trim()
                        if (action.equals("Disabled", ignoreCase = true)) {
                            return@SearchTopBar
                        }

                        val launchWeb: () -> Unit = {
                            onRecordSearchHistory(SearchHistoryItem.SearchQueryItem(query = query))
                            WebSearchHelper.launchBrowserOrWebSearch(context, query)
                            closeSearchAndClearQuery()
                        }

                        val launchTopLocal: () -> Boolean = {
                            when {
                                filteredResults.matchedShortcuts.isNotEmpty() -> {
                                    val shortcut = filteredResults.matchedShortcuts.first()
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
                                    }
                                    closeSearchAndClearQuery()
                                    onShortcutClick(shortcut)
                                    true
                                }
                                filteredResults.matchedAppShortcuts.isNotEmpty() -> {
                                    val appShortcut = filteredResults.matchedAppShortcuts.first()
                                    onRecordSearchHistory(
                                        SearchHistoryItem.AppShortcutItem(
                                            packageName = appShortcut.packageName,
                                            shortcutId = appShortcut.shortcutId,
                                            label = appShortcut.shortLabel,
                                            appName = appShortcut.appName
                                        )
                                    )
                                    closeSearchAndClearQuery()
                                    AppShortcutHelper.launchDynamicShortcut(context, appShortcut)
                                    true
                                }
                                filteredResults.matchedLauncherSettings.isNotEmpty() -> {
                                    val lSet = filteredResults.matchedLauncherSettings.first()
                                    onRecordSearchHistory(
                                        SearchHistoryItem.SettingItem(
                                            title = lSet.title,
                                            description = lSet.description,
                                            actionIntent = lSet.destinationKey
                                        )
                                    )
                                    closeSearchAndClearQuery()
                                    onOpenLauncherSetting(lSet.destinationKey)
                                    true
                                }
                                filteredResults.matchedDeviceSettings.isNotEmpty() -> {
                                    val dSet = filteredResults.matchedDeviceSettings.first()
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
                                    closeSearchAndClearQuery()
                                    true
                                }
                                filteredResults.matchedActivities.isNotEmpty() -> {
                                    val act = filteredResults.matchedActivities.first()
                                    onRecordSearchHistory(
                                        SearchHistoryItem.ActivityItem(
                                            label = act.label,
                                            packageName = act.packageName,
                                            className = act.className,
                                            appName = act.appName
                                        )
                                    )
                                    AppLaunchHelper.launchApp(context, act.packageName, act.className, appName = act.appName)
                                    closeSearchAndClearQuery()
                                    true
                                }
                                else -> false
                            }
                        }

                        when {
                            action.equals("Launch Top Local Result", ignoreCase = true) -> {
                                launchTopLocal()
                            }
                            action.equals("Launch Web Search", ignoreCase = true) -> {
                                launchWeb()
                            }
                            else -> {
                                // "Both: Local Then Web" (default)
                                val launchedLocal = launchTopLocal()
                                if (!launchedLocal) {
                                    launchWeb()
                                }
                            }
                        }
                    }
                },
                uiStyle = settings.uiStyle,
                onNavigateDown = {
                    try {
                        keyboardController?.hide()
                        firstItemFocusRequester.requestFocus()
                    } catch (_: Throwable) {}
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (onUpdateSettings != null) {
                SearchCategoryFilterBar(
                    settings = settings,
                    onToggleFilter = onUpdateSettings
                )
            }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Main content card hosting the search results with the background colour
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = searchResultsBackgroundColor,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = LauncherUiShapes.getContainerShape(settings.uiStyle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .searchHorizontalSwipeToHome(
                            enableSwipeToSearch = settings.enableSwipeToSearch,
                            onReturnToHome = closeSearchAndClearQuery
                        )
                ) {
                    SearchResultsList(
                        filteredResults = filteredResults,
                        searchQuery = searchQuery,
                        allShortcuts = allShortcuts,
                        allAppActivities = allAppActivities,
                        settings = settings,
                        firstItemFocusRequester = firstItemFocusRequester,
                        onFirstItemDirectionalKey = onFirstItemDirectionalKey,
                        onShortcutClick = onShortcutClick,
                        onRecordSearchHistory = onRecordSearchHistory,
                        onRemoveSearchHistory = onRemoveSearchHistory,
                        onOpenLauncherSetting = onOpenLauncherSetting,
                        onSelectShortcutForOptions = { shortcut -> selectedShortcutForOptions = shortcut },
                        onCloseSearchAndClearQuery = closeSearchAndClearQuery,
                        modifier = Modifier
                            .fillMaxSize()
                            .searchHorizontalSwipeToHome(
                                enableSwipeToSearch = settings.enableSwipeToSearch,
                                onReturnToHome = closeSearchAndClearQuery
                            )
                    )
                }
            }
        }
    }

    // Long press options dialog
    selectedShortcutForOptions?.let { shortcut ->
        val isHidden = remember(shortcut, hiddenAppPackages) {
            shortcut is LauncherShortcut.App &&
                (hiddenAppPackages.contains(shortcut.id) || hiddenAppPackages.contains(shortcut.packageName))
        }
        SearchResultOptionsDialog(
            shortcut = shortcut,
            context = context,
            settings = settings,
            onDismiss = { selectedShortcutForOptions = null },
            onHideApp = onHideApp,
            onUnhideApp = onUnhideApp,
            isHidden = isHidden,
            onLaunchShortcut = { shortcutInfo ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                    onRecordSearchHistory(
                        buildAppShortcutHistoryItem(
                            shortcutInfo = shortcutInfo,
                            appName = shortcut.label
                        )
                    )
                }
                closeSearchAndClearQuery()
            },
            onEditWebsiteShortcut = { webShortcut ->
                selectedShortcutForOptions = null
                editingWebShortcut = webShortcut
            },
            onDeleteWebsiteShortcut = { webId ->
                selectedShortcutForOptions = null
                onDeleteWebsiteShortcut?.invoke(webId)
            },
            onRenamePinnedShortcut = onRenamePinnedShortcut,
            onHideAppShortcut = onHideAppShortcut,
            onResetAppShortcuts = onResetAppShortcuts
        )
    }

    // Modal Edit Website Shortcut Dialog triggered from Search context menu
    editingWebShortcut?.let { webShortcut ->
        EditWebsiteShortcutDialog(
            webShortcut = webShortcut,
            categories = categories,
            uiStyle = settings.uiStyle,
            onDismiss = {
                try {
                    keyboardController?.hide()
                } catch (_: Exception) {}
                editingWebShortcut = null
            },
            onSave = { title, url, colorHex, categoryId ->
                try {
                    keyboardController?.hide()
                } catch (_: Exception) {}
                onUpdateWebsiteShortcut?.invoke(webShortcut.webId, title, url, colorHex, categoryId)
                editingWebShortcut = null
            }
        )
    }
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.N_MR1)
private fun buildAppShortcutHistoryItem(
    shortcutInfo: android.content.pm.ShortcutInfo,
    appName: String
): SearchHistoryItem.AppShortcutItem {
    val shortcutLabel = (shortcutInfo.shortLabel ?: shortcutInfo.longLabel ?: shortcutInfo.id).toString()
    return SearchHistoryItem.AppShortcutItem(
        packageName = shortcutInfo.`package`,
        shortcutId = shortcutInfo.id,
        label = shortcutLabel,
        appName = appName
    )
}
