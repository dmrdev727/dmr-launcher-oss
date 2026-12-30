package com.example

import android.app.Activity
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.receiver.PackageChangeReceiverHelper
import com.example.ui.components.TutorialSplashScreen
import com.example.ui.navigation.LauncherNavGraph
import com.example.ui.navigation.LauncherScreen
import com.example.ui.screens.SettingsSubScreen
import com.example.ui.theme.DMRLauncherTheme
import com.example.ui.viewmodel.LauncherViewModel
import com.example.ui.viewmodel.LauncherViewModelFactory
import java.util.Locale

internal fun resolveRequestedOrientation(
    orientationLock: String,
    currentScreen: LauncherScreen,
    hasActiveFolder: Boolean,
    hasHomeOverlayOpen: Boolean,
    isTutorialVisible: Boolean
): Int = when (orientationLock.uppercase(Locale.ROOT)) {
    "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    "LANDSCAPE" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    else -> {
        val isCleanHomeScreen = currentScreen == LauncherScreen.HOME &&
            !hasActiveFolder &&
            !hasHomeOverlayOpen &&
            !isTutorialVisible
        if (isCleanHomeScreen) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LOCKED
        }
    }
}

/**
 * DMR Launcher Main Activity:
 * Coordinates window insets, system transparency, orientation locking,
 * lifecycle observer dispatch, and delegates screen UI to LauncherNavGraph.
 */
class MainActivity : ComponentActivity() {

    private val onNewIntentListeners = mutableListOf<() -> Unit>()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        enforceRecentsExclusion()
        if (viewModel.settings.value.launchAnimationType == "NONE") {
            overridePendingTransition(0, 0)
        }
        viewModel.dismissAllOverlays()
        viewModel.closeFolder()
        onNewIntentListeners.forEach { it() }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        viewModel.dismissAllOverlays()
        viewModel.closeFolder()
        viewModel.onExitSearch()
    }

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModelFactory(application)
    }

    override fun onResume() {
        super.onResume()
        enforceRecentsExclusion()
        // Fast resumption: Only scan installed apps if the in-memory list has not yet been populated.
        // PackageChangeReceiverHelper already handles live install, remove, and update events automatically.
        if (viewModel.installedApps.value.isEmpty()) {
            viewModel.refreshInstalledApps()
        } else {
            // Re-evaluate icon deterrent saturation when returning to the launcher from any application
            viewModel.refreshDesaturation()
        }
    }

    override fun onPause() {
        super.onPause()
        enforceRecentsExclusion()
    }

    override fun onStop() {
        super.onStop()
        enforceRecentsExclusion()
        viewModel.onExitSearch()
        if (!isChangingConfigurations) {
            viewModel.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            enforceRecentsExclusion()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        viewModel.onTrimMemory(level)
    }

    /**
     * Programmatically ensures that any task hosting MainActivity is marked with
     * [ActivityManager.AppTask.setExcludeFromRecents] (true). This prevents OEM gesture navigation
     * engines (e.g. Quickstep on Samsung One UI, Xiaomi HyperOS, Google Pixel) from generating or
     * leaking a recents preview thumbnail card in the Overview / Recents carousel.
     */
    private fun enforceRecentsExclusion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                am?.appTasks?.forEach { task ->
                    try {
                        task.setExcludeFromRecents(true)
                    } catch (_: Throwable) {}
                }
            } catch (_: Throwable) {}
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enforceRecentsExclusion()
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val burnInOffset by viewModel.burnInOffset.collectAsStateWithLifecycle()
            val dockSlots by viewModel.resolvedDockSlots.collectAsStateWithLifecycle()
            val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
            val categories by viewModel.categories.collectAsStateWithLifecycle()
            val websiteShortcuts by viewModel.websiteShortcuts.collectAsStateWithLifecycle()
            val pinnedShortcuts by viewModel.pinnedShortcuts.collectAsStateWithLifecycle()
            val appDrawerShortcuts by viewModel.appDrawerShortcuts.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val activeFolder by viewModel.activeFolder.collectAsStateWithLifecycle()
            val notificationPackages by viewModel.notificationPackages.collectAsStateWithLifecycle()
            val dismissOverlaysTrigger by viewModel.dismissOverlaysTrigger.collectAsStateWithLifecycle()

            var currentScreen by remember { mutableStateOf(LauncherScreen.HOME) }
            var settingsInitialSubScreen by remember { mutableStateOf(SettingsSubScreen.HUB) }
            var isLaunchingApp by remember { mutableStateOf(false) }
            var showTutorialOverride by remember { mutableStateOf(false) }
            var isHomeOverlayOpen by remember { mutableStateOf(false) }
            val isTutorialVisible = !settings.hasCompletedTutorial || showTutorialOverride

            // Allow Auto rotation only on a clean Home screen; temporarily lock current orientation otherwise
            val desiredOrientation = resolveRequestedOrientation(
                orientationLock = settings.orientationLock,
                currentScreen = currentScreen,
                hasActiveFolder = activeFolder != null,
                hasHomeOverlayOpen = isHomeOverlayOpen,
                isTutorialVisible = isTutorialVisible
            )
            LaunchedEffect(desiredOrientation) {
                if (requestedOrientation != desiredOrientation) {
                    requestedOrientation = desiredOrientation
                }
            }

            LaunchedEffect(currentScreen) {
                if (currentScreen == LauncherScreen.HOME) {
                    isLaunchingApp = false
                    viewModel.refreshNotifications()
                } else {
                    isHomeOverlayOpen = false
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        isLaunchingApp = false
                        viewModel.setBurnInPaused(false)
                        viewModel.refreshNotifications()
                    } else if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE || event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                        viewModel.setBurnInPaused(true)
                        viewModel.dismissAllOverlays()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            // Package add/remove broadcast listener to refresh installed apps automatically
            DisposableEffect(Unit) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        if (intent?.action == Intent.ACTION_PACKAGE_REMOVED) {
                            val pkg = intent.data?.schemeSpecificPart
                            val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
                            if (pkg != null && !isReplacing) {
                                viewModel.deletePinnedShortcutsForPackage(pkg)
                            }
                        }
                        viewModel.refreshInstalledApps()
                    }
                }
                val filter = PackageChangeReceiverHelper.createPackageChangeIntentFilter()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.registerReceiver(this@MainActivity, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    registerReceiver(receiver, filter)
                }
                onDispose {
                    try { unregisterReceiver(receiver) } catch (_: Exception) {}
                }
            }

            DisposableEffect(Unit) {
                val listener = {
                    isLaunchingApp = false
                    viewModel.dismissAllOverlays()
                    if (activeFolder != null) {
                        viewModel.closeFolder()
                    } else if (currentScreen != LauncherScreen.HOME) {
                        currentScreen = LauncherScreen.HOME
                    }
                }
                onNewIntentListeners.add(listener)
                onDispose { onNewIntentListeners.remove(listener) }
            }

            // Apply System Wallpaper and Navigation Bar transparency dynamically
            val view = LocalView.current
            val isSystemDark = isSystemInDarkTheme()
            val isEffectiveDark = when (settings.themeMode.uppercase()) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemDark
            }
            val isLightThemeActive = !isEffectiveDark
            val effectiveWpHex = settings.effectiveWallpaperColorHex(isEffectiveDark)
            val effectiveThemeHex = settings.effectiveThemeColorHex(isEffectiveDark)
            val effectiveUseSystemWp = settings.effectiveUseSystemWallpaper(isEffectiveDark)

            val isHomeWallpaperLight = if (!effectiveUseSystemWp) {
                val colorInt = try {
                    android.graphics.Color.parseColor(effectiveWpHex)
                } catch (_: Exception) {
                    if (isEffectiveDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                }
                ColorUtils.calculateLuminance(colorInt) > 0.5
            } else {
                isLightThemeActive
            }

            SideEffect {
                val window = (view.context as? Activity)?.window
                if (window != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                        window.isStatusBarContrastEnforced = false
                    }
                    val insetsController = WindowCompat.getInsetsController(window, view)
                    if (currentScreen == LauncherScreen.WEBSITE_SHORTCUTS ||
                        currentScreen == LauncherScreen.PINNED_SHORTCUTS ||
                        currentScreen == LauncherScreen.CATEGORIES ||
                        currentScreen == LauncherScreen.HIDDEN_APPS ||
                        currentScreen == LauncherScreen.APP_NOTIFICATIONS ||
                        currentScreen == LauncherScreen.SEARCH ||
                        currentScreen == LauncherScreen.APP_DRAWER) {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
                        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                        insetsController.isAppearanceLightStatusBars = isLightThemeActive
                        insetsController.isAppearanceLightNavigationBars = isLightThemeActive
                        if (currentScreen == LauncherScreen.SEARCH) {
                            window.navigationBarColor = if (isLightThemeActive) {
                                android.graphics.Color.parseColor("#F8F9FA")
                            } else {
                                android.graphics.Color.parseColor("#121212")
                            }
                        }
                    } else if (currentScreen == LauncherScreen.HOME) {
                        if (effectiveUseSystemWp) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                        }
                        window.clearFlags(
                            WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION or
                                WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                        )
                        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                        window.statusBarColor = android.graphics.Color.TRANSPARENT
                        window.navigationBarColor = android.graphics.Color.TRANSPARENT
                        val homeLightStatusBars = when (settings.homeStatusBarMode.uppercase()) {
                            "LIGHT" -> false // Light / White icons
                            "DARK" -> true  // Dark / Black icons
                            else -> isHomeWallpaperLight // AUTO (Match Wallpaper / Theme)
                        }
                        insetsController.isAppearanceLightStatusBars = homeLightStatusBars
                        insetsController.isAppearanceLightNavigationBars = isHomeWallpaperLight
                    }
                }
            }

            // System Back press handling for Launcher navigation
            BackHandler(enabled = true) {
                if (activeFolder != null) {
                    viewModel.closeFolder()
                } else if (currentScreen != LauncherScreen.HOME) {
                    if (currentScreen == LauncherScreen.SEARCH) {
                        viewModel.updateSearchQuery("")
                        viewModel.onExitSearch()
                    }
                    currentScreen = when (currentScreen) {
                        LauncherScreen.APP_NOTIFICATIONS -> {
                            settingsInitialSubScreen = SettingsSubScreen.NOTIFICATION_INDICATORS
                            LauncherScreen.SETTINGS
                        }
                        LauncherScreen.WEBSITE_SHORTCUTS, LauncherScreen.CATEGORIES, LauncherScreen.HIDDEN_APPS, LauncherScreen.PINNED_SHORTCUTS -> {
                            settingsInitialSubScreen = SettingsSubScreen.HUB
                            LauncherScreen.SETTINGS
                        }
                        else -> LauncherScreen.HOME
                    }
                }
            }

            DMRLauncherTheme(
                themeMode = settings.themeMode,
                wallpaperColorHex = effectiveWpHex,
                themeColorHex = effectiveThemeHex,
                dockWidgetOpacity = settings.dockWidgetOpacity
            ) {
                    LauncherNavGraph(
                        currentScreen = currentScreen,
                        settingsInitialSubScreen = settingsInitialSubScreen,
                        isLaunchingApp = isLaunchingApp,
                        settings = settings,
                        burnInOffset = burnInOffset,
                        dockSlots = dockSlots,
                        installedApps = installedApps,
                        appDrawerShortcuts = appDrawerShortcuts,
                        categories = categories,
                        websiteShortcuts = websiteShortcuts,
                        pinnedShortcuts = pinnedShortcuts,
                        searchQuery = searchQuery,
                        activeFolder = activeFolder,
                        notificationPackages = notificationPackages,
                        dismissOverlaysTrigger = dismissOverlaysTrigger,
                        effectiveWpHex = effectiveWpHex,
                        activity = this@MainActivity,
                        viewModel = viewModel,
                        onNavigate = { nextScreen -> currentScreen = nextScreen },
                        onNavigateToSettingsSubScreen = { subScreen -> settingsInitialSubScreen = subScreen },
                        onAppLaunching = { launching -> isLaunchingApp = launching },
                        onShowTutorial = { showTutorialOverride = true },
                        onHomeOverlayVisibilityChanged = { isOpen -> isHomeOverlayOpen = isOpen }
                    )

                    if (isTutorialVisible) {
                        TutorialSplashScreen(
                            onDismiss = {
                                val wasFirstRun = !settings.hasCompletedTutorial
                                if (!settings.hasCompletedTutorial) {
                                    viewModel.updateSettings { current -> current.copy(hasCompletedTutorial = true) }
                                }
                                showTutorialOverride = false
                                if (wasFirstRun) {
                                    viewModel.checkDockSetupPromptAfterTutorial()
                                }
                            }
                        )
                    }
            }
        }
    }
}
