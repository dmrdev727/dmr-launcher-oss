package com.example.ui.navigation

import android.app.Activity
import android.appwidget.AppWidgetHost
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppCategoryEntity
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.WebsiteShortcutEntity
import com.example.ui.components.launchSystemWallpaperPicker
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.AppNotificationSettingsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.HiddenAppsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PinnedShortcutsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSubScreen
import com.example.ui.screens.WebsiteShortcutsScreen
import com.example.ui.viewmodel.LauncherViewModel
import com.example.util.AnimationHelper

/**
 * Main Navigation Graph orchestrator for DMR Launcher.
 * Handles animated screen transitions and binds screens to ViewModel actions.
 */
@Composable
fun LauncherNavGraph(
    currentScreen: LauncherScreen,
    settingsInitialSubScreen: SettingsSubScreen,
    isLaunchingApp: Boolean,
    settings: LauncherSettings,
    burnInOffset: androidx.compose.ui.geometry.Offset,
    dockSlots: List<DockSlotContent>,
    installedApps: List<LauncherShortcut.App>,
    appDrawerShortcuts: List<LauncherShortcut>,
    categories: List<AppCategoryEntity>,
    websiteShortcuts: List<WebsiteShortcutEntity>,
    pinnedShortcuts: List<PinnedShortcutEntity> = emptyList(),
    searchQuery: String,
    activeFolder: DockSlotContent.Folder?,
    notificationPackages: Set<String>,
    dismissOverlaysTrigger: Long,
    effectiveWpHex: String,
    activity: Activity,
    viewModel: LauncherViewModel,
    onNavigate: (LauncherScreen) -> Unit,
    onNavigateToSettingsSubScreen: (SettingsSubScreen) -> Unit,
    onAppLaunching: (Boolean) -> Unit,
    onShowTutorial: () -> Unit,
    onHomeOverlayVisibilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sharedAppWidgetHost = remember(activity) {
        AppWidgetHost(activity.applicationContext, 2048)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(sharedAppWidgetHost, lifecycleOwner) {
        try {
            sharedAppWidgetHost.startListening()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    try {
                        sharedAppWidgetHost.startListening()
                    } catch (_: Exception) {}
                }
                Lifecycle.Event.ON_STOP -> {
                    try {
                        sharedAppWidgetHost.stopListening()
                    } catch (_: Exception) {}
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                sharedAppWidgetHost.stopListening()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
            val isGlobalAnimDisabled = !settings.enableAnimations ||
                    settings.animationSpeedMultiplier.equals("Disabled (0x)", ignoreCase = true)

            val isDrawerInstant = isGlobalAnimDisabled ||
                    settings.appDrawerTransitionCurve.equals("Instant", ignoreCase = true) ||
                    settings.appDrawerTransitionCurve.equals("None", ignoreCase = true)

            if (isLaunchingApp && targetState == LauncherScreen.HOME) {
                EnterTransition.None togetherWith ExitTransition.None
            } else if (targetState == LauncherScreen.APP_DRAWER) {
                if (isDrawerInstant) {
                    (EnterTransition.None togetherWith ExitTransition.None).apply {
                        // Guarantee the App Drawer is immediately drawn on top of the Home Screen
                        targetContentZIndex = 1f
                    }
                } else {
                    val animSpec = AnimationHelper.getDrawerTransitionSpec<androidx.compose.ui.unit.IntOffset>(
                        curveSetting = settings.appDrawerTransitionCurve,
                        speedSetting = settings.animationSpeedMultiplier,
                        enableAnimations = settings.enableAnimations
                    )
                    val fadeSpec = AnimationHelper.getTweenSpec<Float>(
                        baseDurationMs = 250,
                        speedSetting = settings.animationSpeedMultiplier,
                        enableAnimations = settings.enableAnimations
                    )
                    (slideInVertically(
                        animationSpec = animSpec,
                        initialOffsetY = { fullHeight -> fullHeight }
                    ) togetherWith fadeOut(animationSpec = fadeSpec)).apply {
                        // Crucial fix: elevate App Drawer z-index above Home Screen to prevent visual ghosting
                        targetContentZIndex = 1f
                    }
                }
            } else if (initialState == LauncherScreen.APP_DRAWER && targetState == LauncherScreen.HOME) {
                if (isDrawerInstant) {
                    (EnterTransition.None togetherWith ExitTransition.None).apply {
                        targetContentZIndex = 0f
                    }
                } else {
                    val animSpec = AnimationHelper.getDrawerTransitionSpec<androidx.compose.ui.unit.IntOffset>(
                        curveSetting = settings.appDrawerTransitionCurve,
                        speedSetting = settings.animationSpeedMultiplier,
                        enableAnimations = settings.enableAnimations
                    )
                    val fadeSpec = AnimationHelper.getTweenSpec<Float>(
                        baseDurationMs = 250,
                        speedSetting = settings.animationSpeedMultiplier,
                        enableAnimations = settings.enableAnimations
                    )
                    (fadeIn(animationSpec = fadeSpec) togetherWith slideOutVertically(
                        animationSpec = animSpec,
                        targetOffsetY = { fullHeight -> fullHeight }
                    )).apply {
                        // When transitioning back to Home, targetContentZIndex = 0f ensures the Drawer
                        // (exiting at zIndex 1f) smoothly slides down above the Home Screen.
                        targetContentZIndex = 0f
                    }
                }
            } else if (targetState == LauncherScreen.HOME || initialState == LauncherScreen.HOME) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                if (isGlobalAnimDisabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val fadeSpec = AnimationHelper.getTweenSpec<Float>(
                        baseDurationMs = 250,
                        speedSetting = settings.animationSpeedMultiplier,
                        enableAnimations = settings.enableAnimations
                    )
                    fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                }
            }
        },
        label = "screen_transition",
        modifier = modifier.fillMaxSize()
    ) { target ->
        when (target) {
            LauncherScreen.HOME -> {
                val showDockSetupPrompt by viewModel.showDockSetupPrompt.collectAsStateWithLifecycle()
                HomeScreen(
                    settings = settings,
                    burnInOffset = burnInOffset,
                    dockSlots = dockSlots,
                    installedApps = installedApps,
                    allShortcuts = appDrawerShortcuts,
                    categories = categories,
                    activeFolder = activeFolder,
                    notificationPackages = notificationPackages,
                    dismissOverlaysTrigger = dismissOverlaysTrigger,
                    onSwipeUp = { onNavigate(LauncherScreen.APP_DRAWER) },
                    onSwipeDown = { viewModel.expandNotificationShade(activity) },
                    onShortcutClick = { shortcut ->
                        viewModel.launchShortcut(activity, shortcut)
                    },
                    onOpenFolder = { folder -> viewModel.openFolder(folder) },
                    onCloseFolder = { viewModel.closeFolder() },
                    onRemoveFolderItem = { folderId, shortcut ->
                        viewModel.removeFolderItem(folderId, shortcut)
                    },
                    onRemoveDockSlot = { slotIndex ->
                        viewModel.removeDockSlot(slotIndex)
                    },
                    onAddToDockSlot = { slotIndex, shortcut ->
                        viewModel.addItemToDock(slotIndex, shortcut)
                    },
                    appWidgetHost = sharedAppWidgetHost,
                    onOpenSettings = {
                        onNavigateToSettingsSubScreen(SettingsSubScreen.HUB)
                        onNavigate(LauncherScreen.SETTINGS)
                    },
                    onOpenWidgetConfiguration = {
                        onNavigateToSettingsSubScreen(SettingsSubScreen.WIDGET_CONFIGURATION)
                        onNavigate(LauncherScreen.SETTINGS)
                    },
                    onOpenWallpaper = { launchSystemWallpaperPicker(activity) },
                    onOpenSearch = { onNavigate(LauncherScreen.SEARCH) },
                    onUpdateSettings = { transform ->
                        viewModel.updateSettings(transform)
                    },
                    onCreateFolderInDock = { slotIndex, folderName, initialShortcut ->
                        viewModel.createFolderInDockSlot(slotIndex, folderName, initialShortcut)
                    },
                    onAddShortcutToFolder = { folderId, shortcut ->
                        viewModel.addShortcutToFolder(folderId, shortcut)
                    },
                    onAddShortcutsToFolder = { folderId, shortcuts ->
                        viewModel.addShortcutsToFolder(folderId, shortcuts)
                    },
                    onRenameFolder = { folderId, newName ->
                        viewModel.renameFolder(folderId, newName)
                    },
                    onReorderFolderItems = { folderId, newOrder ->
                        viewModel.reorderFolderItems(folderId, newOrder)
                    },
                    onRenamePinnedShortcut = { pinnedId, newName ->
                        viewModel.updatePinnedShortcutLabel(pinnedId, newName)
                    },
                    onHideAppShortcut = { packageName, shortcutId ->
                        viewModel.hideAppShortcut(packageName, shortcutId)
                    },
                    onResetAppShortcuts = { packageName ->
                        viewModel.resetAppShortcutsForPackage(packageName)
                    },
                    showDockSetupPrompt = showDockSetupPrompt,
                    onConfirmPopulateDock = { viewModel.confirmPopulateDock() },
                    onDismissDockSetup = { viewModel.dismissDockSetup() },
                    onOverlayVisibilityChanged = onHomeOverlayVisibilityChanged
                )
            }

            LauncherScreen.APP_DRAWER -> {
                Box(modifier = Modifier.fillMaxSize().zIndex(1f)) {
                    AppDrawerScreen(
                        settings = settings,
                        allShortcuts = appDrawerShortcuts,
                        categories = categories,
                        notificationPackages = notificationPackages,
                        onSwipeDown = { onNavigate(LauncherScreen.HOME) },
                        onShortcutClick = { shortcut ->
                            onAppLaunching(true)
                            viewModel.launchShortcut(activity, shortcut)
                            onNavigate(LauncherScreen.HOME)
                        },
                        onOpenSearch = { onNavigate(LauncherScreen.SEARCH) },
                        onOpenSettings = {
                            onNavigateToSettingsSubScreen(SettingsSubScreen.HUB)
                            onNavigate(LauncherScreen.SETTINGS)
                        },
                        onOpenWallpaper = { launchSystemWallpaperPicker(activity) },
                        onSetCategory = { pkg, catId ->
                            viewModel.setAppCategory(pkg, catId)
                        },
                        onAddCategory = { name, pkg ->
                            viewModel.addCategory(name, pkg)
                        },
                        onRenameCategory = { catId, newName ->
                            viewModel.renameCategory(catId, newName)
                        },
                        onMoveCategory = { catId, moveLeft ->
                            viewModel.moveCategory(catId, moveLeft)
                        },
                        onDeleteCategory = { catId ->
                            viewModel.deleteCategory(catId)
                        },
                        onUpgradeSub = { onNavigate(LauncherScreen.SETTINGS) },
                        onStartDragToDock = {
                            onNavigate(LauncherScreen.HOME)
                        },
                        onHideApp = { pkg ->
                            viewModel.hideApp(pkg)
                        },
                        onHideWebShortcut = { webId ->
                            viewModel.hideWebShortcut(webId)
                        },
                        onHidePinnedShortcut = { pinnedId ->
                            viewModel.setPinnedShortcutHidden(pinnedId, true)
                        },
                        onUpdateWebsiteShortcut = { id, title, url, color ->
                            viewModel.updateWebsiteShortcut(id, title, url, color)
                        },
                        onDeleteWebsiteShortcut = { id ->
                            viewModel.deleteWebsiteShortcut(id)
                        },
                        onDeletePinnedShortcut = { pinnedId ->
                            viewModel.deletePinnedShortcut(pinnedId)
                        },
                        onToggleIgnoreNotificationPackage = { pkg ->
                            viewModel.toggleIgnoreNotificationPackage(pkg)
                        },
                        onRenamePinnedShortcut = { pinnedId, newName ->
                            viewModel.updatePinnedShortcutLabel(pinnedId, newName)
                        },
                        onHideAppShortcut = { packageName, shortcutId ->
                            viewModel.hideAppShortcut(packageName, shortcutId)
                        },
                        onResetAppShortcuts = { packageName ->
                            viewModel.resetAppShortcutsForPackage(packageName)
                        },
                        onRenameApp = { packageName, newName ->
                            viewModel.renameApp(packageName, newName)
                        },
                        onResetAppName = { packageName ->
                            viewModel.resetAppName(packageName)
                        }
                    )
                }
            }

            LauncherScreen.SEARCH -> {
                LaunchedEffect(Unit) {
                    viewModel.ensureActivitiesLoaded()
                    viewModel.ensureAppShortcutsLoaded()
                }
                DisposableEffect(Unit) {
                    onDispose {
                        viewModel.onExitSearch()
                    }
                }
                val allActivities by viewModel.allAppActivities.collectAsStateWithLifecycle()
                val allAppShortcuts by viewModel.allAppShortcuts.collectAsStateWithLifecycle()
                val searchHistoryList by viewModel.searchHistory.collectAsStateWithLifecycle()
                SearchScreen(
                    searchQuery = searchQuery,
                    allShortcuts = appDrawerShortcuts,
                    allAppShortcuts = allAppShortcuts,
                    deviceSettings = viewModel.deviceSettingsItems,
                    allAppActivities = allActivities,
                    searchHistory = searchHistoryList,
                    hiddenAppPackages = settings.hiddenAppPackages,
                    wallpaperColorHex = effectiveWpHex,
                    settings = settings,
                    categories = categories,
                    onQueryChange = { q -> viewModel.updateSearchQuery(q) },
                    onBackClick = {
                        viewModel.updateSearchQuery("")
                        onNavigate(LauncherScreen.HOME)
                    },
                    onShortcutClick = { shortcut ->
                        onAppLaunching(true)
                        viewModel.launchShortcut(activity, shortcut)
                        viewModel.updateSearchQuery("")
                        onNavigate(LauncherScreen.HOME)
                    },
                    onRecordSearchHistory = { item ->
                        viewModel.recordSearchHistory(item)
                    },
                    onAddToDock = { shortcut ->
                        viewModel.addShortcutToDock(shortcut)
                    },
                    onHideApp = { pkg ->
                        viewModel.hideApp(pkg)
                    },
                    onUnhideApp = { pkg ->
                        viewModel.unhideApp(pkg)
                    },
                    onUpdateWebsiteShortcut = { id, title, url, color, categoryId ->
                        viewModel.updateWebsiteShortcut(id, title, url, color, categoryId, updateCategory = true)
                    },
                    onDeleteWebsiteShortcut = { id ->
                        viewModel.deleteWebsiteShortcut(id)
                    },
                    onRemoveSearchHistory = { item ->
                        viewModel.removeSearchHistoryItem(item)
                    },
                    onRenamePinnedShortcut = { pinnedId, newName ->
                        viewModel.updatePinnedShortcutLabel(pinnedId, newName)
                    },
                    onHideAppShortcut = { packageName, shortcutId ->
                        viewModel.hideAppShortcut(packageName, shortcutId)
                    },
                    onResetAppShortcuts = { packageName ->
                        viewModel.resetAppShortcutsForPackage(packageName)
                    },
                    onOpenLauncherSetting = { destinationKey ->
                        viewModel.updateSearchQuery("")
                        when (destinationKey) {
                            "APP_NOTIFICATION_INDICATORS" -> onNavigate(LauncherScreen.APP_NOTIFICATIONS)
                            "CATEGORIES" -> onNavigate(LauncherScreen.CATEGORIES)
                            "WEBSITE_SHORTCUTS" -> onNavigate(LauncherScreen.WEBSITE_SHORTCUTS)
                            "PINNED_SHORTCUTS" -> onNavigate(LauncherScreen.PINNED_SHORTCUTS)
                            "HIDDEN_APPS" -> onNavigate(LauncherScreen.HIDDEN_APPS)
                            "TUTORIAL" -> onShowTutorial()
                            "NOTIFICATION_INDICATORS" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.NOTIFICATION_INDICATORS)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            "LAUNCHER_APPEARANCE",
                            "WALLPAPER_COLOUR" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.LAUNCHER_APPEARANCE)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            "ICON_APPEARANCE" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.ICON_APPEARANCE)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            "DOCK_LAYOUT" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.DOCK_LAYOUT)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            "FOLDER_LAYOUT" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.FOLDER_LAYOUT)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            "WIDGET_CONFIGURATION" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.WIDGET_CONFIGURATION)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            "APP_DRAWER_LAYOUT" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.APP_DRAWER_LAYOUT)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            "SEARCH" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.SEARCH)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            "DISPLAY_BEHAVIOUR" -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.DISPLAY_BEHAVIOUR)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                            else -> {
                                onNavigateToSettingsSubScreen(SettingsSubScreen.HUB)
                                onNavigate(LauncherScreen.SETTINGS)
                            }
                        }
                    },
                    onOpenSettings = {
                        onNavigateToSettingsSubScreen(SettingsSubScreen.HUB)
                        onNavigate(LauncherScreen.SETTINGS)
                    },
                    onUpdateSettings = { transform ->
                        viewModel.updateSettings(transform)
                    }
                )
            }

            LauncherScreen.SETTINGS -> {
                SettingsScreen(
                    settings = settings,
                    initialSubScreen = settingsInitialSubScreen,
                    appWidgetHost = sharedAppWidgetHost,
                    pinnedShortcutCount = pinnedShortcuts.size,
                    onUpdateSettings = { transform ->
                        viewModel.updateSettings(transform)
                    },
                    onExportBackup = { callback ->
                        viewModel.exportBackupJson(callback)
                    },
                    onImportBackup = { json, callback ->
                        viewModel.importBackupJson(json, callback)
                    },
                    onImportBackupWithResult = { json, callback ->
                        viewModel.importBackupJsonWithResult(json, callback)
                    },
                    onBackClick = { onNavigate(LauncherScreen.HOME) },
                    onOpenCategoryManager = { onNavigate(LauncherScreen.CATEGORIES) },
                    onOpenWebsiteShortcutManager = { onNavigate(LauncherScreen.WEBSITE_SHORTCUTS) },
                    onOpenPinnedShortcutsManager = { onNavigate(LauncherScreen.PINNED_SHORTCUTS) },
                    onOpenHiddenAppsManager = { onNavigate(LauncherScreen.HIDDEN_APPS) },
                    onOpenAppNotificationSettings = { onNavigate(LauncherScreen.APP_NOTIFICATIONS) },
                    onOpenTutorial = { onShowTutorial() }
                )
            }

            LauncherScreen.APP_NOTIFICATIONS -> {
                AppNotificationSettingsScreen(
                    settings = settings,
                    allApps = installedApps,
                    onToggleIgnoreApp = { pkg, ignore ->
                        viewModel.toggleIgnoreNotificationPackage(pkg, ignore)
                    },
                    onSetAllIgnored = { ignoreAll ->
                        viewModel.setAllNotificationPackagesIgnored(ignoreAll)
                    },
                    onBackClick = {
                        onNavigateToSettingsSubScreen(SettingsSubScreen.NOTIFICATION_INDICATORS)
                        onNavigate(LauncherScreen.SETTINGS)
                    }
                )
            }

            LauncherScreen.HIDDEN_APPS -> {
                HiddenAppsScreen(
                    settings = settings,
                    allApps = installedApps,
                    websiteShortcuts = websiteShortcuts,
                    pinnedShortcuts = pinnedShortcuts,
                    onToggleHide = { pkg, hide ->
                        if (hide) viewModel.hideApp(pkg) else viewModel.unhideApp(pkg)
                    },
                    onToggleHideWebShortcut = { webId, hide ->
                        if (hide) viewModel.hideWebShortcut(webId) else viewModel.unhideWebShortcut(webId)
                    },
                    onToggleHidePinnedShortcut = { id, hide ->
                        viewModel.setPinnedShortcutHidden(id, hide)
                    },
                    onResetAllAppShortcuts = {
                        viewModel.resetAllAppShortcuts()
                    },
                    onBackClick = { onNavigate(LauncherScreen.SETTINGS) }
                )
            }

            LauncherScreen.WEBSITE_SHORTCUTS -> {
                WebsiteShortcutsScreen(
                    shortcuts = websiteShortcuts,
                    categories = categories,
                    allShortcuts = appDrawerShortcuts,
                    settings = settings,
                    onAddShortcut = { title, url, color, catId ->
                        viewModel.addWebsiteShortcut(title, url, color, catId)
                    },
                    onUpdateShortcut = { id, title, url, color, catId ->
                        viewModel.updateWebsiteShortcut(id, title, url, color, catId, updateCategory = true)
                    },
                    onDeleteShortcut = { id ->
                        viewModel.deleteWebsiteShortcut(id)
                    },
                    onRecordRecentColor = { hex ->
                        viewModel.updateSettings { it.withAddedRecentCustomColor(hex) }
                    },
                    onBackClick = { onNavigate(LauncherScreen.SETTINGS) }
                )
            }

            LauncherScreen.CATEGORIES -> {
                CategoriesScreen(
                    categories = categories,
                    allShortcuts = appDrawerShortcuts,
                    settings = settings,
                    onAddCategory = { name ->
                        viewModel.addCategory(name)
                    },
                    onDeleteCategory = { id ->
                        viewModel.deleteCategory(id)
                    },
                    onRenameCategory = { id, newName ->
                        viewModel.renameCategory(id, newName)
                    },
                    onMoveCategory = { id, moveUp ->
                        viewModel.moveCategory(id, moveUp)
                    },
                    onSetAppCategory = { pkg, catId ->
                        viewModel.setAppCategory(pkg, catId)
                    },
                    onBackClick = { onNavigate(LauncherScreen.SETTINGS) }
                )
            }

            LauncherScreen.PINNED_SHORTCUTS -> {
                PinnedShortcutsScreen(
                    pinnedShortcuts = pinnedShortcuts,
                    settings = settings,
                    onToggleHide = { id, hide ->
                        viewModel.setPinnedShortcutHidden(id, hide)
                    },
                    onRenameShortcut = { id, newLabel ->
                        viewModel.updatePinnedShortcutLabel(id, newLabel)
                    },
                    onDeleteShortcut = { id ->
                        viewModel.deletePinnedShortcut(id)
                    },
                    onBackClick = { onNavigate(LauncherScreen.SETTINGS) }
                )
            }
        }
    }
}
