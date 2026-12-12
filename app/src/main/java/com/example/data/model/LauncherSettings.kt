package com.example.data.model

/**
 * Data class encapsulating all configurable options in DMR Launcher.
 * Stored persistently in SharedPreferences.
 */
data class LauncherSettings(
    // Legacy preference field retained solely for backward-compatible JSON backup/restore (no billing integration)
    val isSubscribedPro: Boolean = false,

    // Onboarding / Tutorial State
    val hasCompletedTutorial: Boolean = false,

    // Home Screen Settings & AppWidgetHost Configuration
    val appWidgetId: Int = -1, // Legacy single-widget fallback (-1 means no widget selected)
    val appWidgetIds: List<Int> = emptyList(), // Ordered list of bound AppWidget IDs across slots/pages
    val widgetLayoutMode: String = WidgetLayoutMode.SINGLE.key, // "SINGLE", "CAROUSEL", "STACKED", "SIDE_BY_SIDE", "GRID_2X2", "GRID_1_PLUS_2"
    val disableLauncherSwipesOnWidgets: Boolean = false, // Disable Search & App Drawer swipes starting on a widget
    val hideCarouselPageIndicator: Boolean = false, // Hide page indicator dots below the Carousel widget layout
    val widgetPosition: String = "TOP", // "TOP", "CENTER", "BOTTOM"
    val widgetPadding: String = "LARGE", // "SMALL", "MEDIUM", "LARGE"
    val widgetHeightDp: Int = 300, // Default height in DP for the widget container
    val widgetSlotCount: Int = 2, // Legacy field
    val topWidgetType: String = "NONE", // Legacy placeholder
    val bottomWidgetType: String = "NONE", // Legacy placeholder
    val orientationMode: String = "AUTO_ROTATE", // "AUTO_ROTATE", "FIXED_PORTRAIT"
    val orientationLock: String = "SYSTEM", // "SYSTEM" (Auto), "PORTRAIT", "LANDSCAPE"
    val showHomeAppNames: Boolean = false,

    // Dock Customisation
    val showSwipeUpIndicator: Boolean = true, // Show ^ indicator above dock to swipe up for App Drawer
    val homeDockButtonsMode: String = "DISABLED", // "DISABLED", "DRAWER_ONLY", "SEARCH_ONLY", "BOTH" quick action buttons under Dock
    val hideEmptyDockIcon: Boolean = false, // Toggle setting to hide the empty dock location icon (plus symbol)
    val disableEmptyDockTap: Boolean = false, // Toggle setting to disable tap action on empty dock slots
    val dockSlotCount: Int = 5, // 3 to 7 locations per row
    val dockRowCount: Int = 1, // 0 (hidden) to 10 rows stacked vertically

    // Folder Customisation
    val folderColumns: Int = 3, // 1 to 10 columns in folder dialog
    val folderWindowLocation: String = "ICON_CENTRED", // "ICON_CENTRED", "LEFT", "CENTRE", "RIGHT"
    val folderWindowHeightMode: String = "ADAPTABLE", // "ADAPTABLE", "FIXED_ROWS"
    val folderWindowMaxRows: Int = 3, // 1 to 7 icon rows when folderWindowHeightMode == "FIXED_ROWS"
    val showFolderTitleName: Boolean = true, // Show folder name in open folder window title bar
    val showFolderAddButton: Boolean = true, // Show Add to folder icon in open folder window title bar
    val showFolderReorderButton: Boolean = true, // Show Re-order folder icon in open folder window title bar
    val showFolderCloseButton: Boolean = true, // Show Close button in open folder window title bar

    // App Drawer Customisation
    val appDrawerRows: Int = 6, // Legacy fallback
    val appDrawerColumns: Int = 4, // Legacy fallback
    val portraitAppDrawerRows: Int = 6, // 3 to 15
    val portraitAppDrawerColumns: Int = 4, // 3 to 15
    val landscapeAppDrawerRows: Int = 7, // 3 to 15
    val landscapeAppDrawerColumns: Int = 3, // 3 to 15
    val showDrawerAppNames: Boolean = true,
    val enableVerticalAppDrawer: Boolean = false, // Toggle horizontal / vertical app drawer layout
    val appDrawerPageLayout: String = "HORIZONTAL", // "HORIZONTAL", "VERTICAL", "LIST"
    val portraitListColumns: Int = 4, // 1 to 15
    val landscapeListColumns: Int = 6, // 1 to 15
    val appDrawerSearchPosition: String = "TOP", // "TOP" (Search button at top) or "BOTTOM" (Search Bar at bottom)
    val uncategorisedCategoryOrder: Int = 0, // Sort position of Uncategorised tab relative to user categories
    val uncategorisedCategoryName: String = "Uncategorised", // Customised user label for the default Uncategorised tab

    // Display & Safety Features
    val isBurnInProtectionEnabled: Boolean = false, // Shifts dock & widgets by 1px
    val isLaunchDeterrentEnabled: Boolean = true, // Deterrent saturation on repeated launches
    val deterrentSaturationPercent: Int = 50, // Saturation level when deterrent triggered (0-100%)

    // Visual Theme & Wallpaper Preferences
    val themeMode: String = "SYSTEM", // "SYSTEM" (Match System), "DARK" (Dark Theme), "LIGHT" (Light Theme)
    val homeStatusBarMode: String = "AUTO", // "AUTO" (Match Theme/Wallpaper), "LIGHT" (Light / White Icons), "DARK" (Dark / Black Icons)
    val uiStyle: String = "Rounded", // "Rounded", "Slightly Rounded", "Square", "Hexagonal", "Petal" corner rounding style
    val wallpaperColorHex: String = "#000000", // Dark mode solid background colour
    val wallpaperColorLightHex: String = "#FFFFFF", // Light mode solid background colour
    val useSystemWallpaper: Boolean = true,   // Dark mode use systemwide Android wallpaper
    val useSystemWallpaperLight: Boolean = true, // Light mode use systemwide Android wallpaper
    val enableWallpaperGradientTint: Boolean = false, // Dark mode top gradient tint
    val enableWallpaperGradientTintLight: Boolean = false, // Light mode top gradient tint
    val wallpaperGradientTintColorHex: String = "#6366F1", // Dark mode top gradient tint colour
    val wallpaperGradientTintColorLightHex: String = "#4F46E5", // Light mode top gradient tint colour
    val hiddenAppPackages: Set<String> = emptySet(), // Package names of hidden applications
    val hiddenWebShortcutIds: Set<Long> = emptySet(), // Web shortcut IDs hidden from App Drawer
    val hiddenAppShortcutKeys: Set<String> = emptySet(), // Unique composite keys ("packageName_shortcutId") hidden from App Shortcuts menus
    val customAppLabels: Map<String, String> = emptyMap(), // Custom user-edited names keyed by packageName
    val themeColorHex: String = "#6366F1",     // Dark mode Theme/Accent colour
    val themeColorLightHex: String = "#4F46E5", // Light mode Theme/Accent colour
    val recentCustomColorsHex: List<String> = emptyList(), // Most recently created custom colours (#RRGGBB)
    val iconScalePercent: Int = 100, // 80 to 120%
    val iconLabelFontSizeSp: Int = 11, // 8 to 20 sp
    val enableLabelTextWrapping: Boolean = true, // Multi-line text wrapping toggle for icon labels
    val iconSaturationPercent: Int = 100, // 0 to 100% global saturation
    val iconHueShiftDegrees: Float = 0f, // Deprecated

    // Global App Icon Color Filter
    val enableGlobalIconColorFilter: Boolean = false,
    val globalIconColorHex: String = "#6366F1",
    val iconColorFilterRedPercent: Int = 100, // 0 to 100% Red channel
    val iconColorFilterGreenPercent: Int = 100, // 0 to 100% Green channel
    val iconColorFilterBluePercent: Int = 100, // 0 to 100% Blue channel

    // Animation Customisation & Master Animation Toggle
    val launchAnimationType: String = "Centre Fade", // "Standard", "Centre Fade", "Zoom", "Slide", "Fade", "None"
    val animationSpeedMultiplier: String = "Normal (1.0x)", // "Disabled (0x)", "Fast (0.5x)", "Normal (1.0x)", "Slow (1.5x)"
    val folderAnimationType: String = "Scale", // "Scale", "Fade", "Instant"
    val appDrawerTransitionCurve: String = "Smooth Spring", // "Smooth Spring", "Linear Slide", "Instant"
    val enableIconPressAnimation: Boolean = true, // Tactile scale down on icon touch
    val enableAnimations: Boolean = true, // Master toggle to enable/disable every animation in the app

    // Navigation Bar and Status Bar Settings
    val navBarColorHex: String = "#6366F1",
    val navBarColorLightHex: String = "#4F46E5",
    val statusBarColorHex: String = "#000000",
    val statusBarOpacity: Float = 0.5f,

    // Transparency and Dock Padding Customisation
    val dockWidgetOpacity: Float = 0.85f, // 0.0f (fully transparent) to 1.0f (fully opaque)
    val dockBottomPaddingDp: Int = 0, // 0, 16, 32, 48, 64 dp

    // Adaptive Icon Customisation
    val enableAdaptiveIcons: Boolean = true,
    val enableLegacyAdaptiveIcons: Boolean = false,
    val adaptiveIconShape: String = "System", // "System", "Squircle", "Circle", "Rounded Square", "Hexagon", "Flower", "Teardrop", "Square"
    val enableThemedAdaptiveIcons: Boolean = false, // Themed / Monochromatic Adaptive Icons

    // Gesture & Search Shortcuts
    val enableSwipeToSearch: Boolean = true, // Swipe left or right on Home Screen to search
    val searchEnterKeyAction: String = "Both: Local Then Web", // "Disabled", "Launch Top Local Result", "Launch Web Search", "Both: Local Then Web"
    val enableSearchHistory: Boolean = true, // Enable Search History section at top of Search Screen
    val searchHistoryQuantity: Int = 3, // Number of items remembered in Search History (3 to 25)

    // Search Result Section Category Filters (remembered between Search screen uses)
    val showSearchFilterBar: Boolean = true, // Show the category filter chips bar on the Search screen
    val searchFilterShowHistory: Boolean = true,
    val searchFilterShowApps: Boolean = true, // Applications & Website Shortcuts
    val searchFilterShowAppShortcuts: Boolean = true, // Dynamic & manifest app shortcuts (enabled by default)
    val searchFilterShowLauncherSettings: Boolean = true, // DMR Launcher internal settings
    val searchFilterShowDeviceSettings: Boolean = false, // System device settings (hidden by default)
    val searchFilterShowAppActivities: Boolean = false, // Deep app activities (hidden by default)
    val searchFilterShowWebSearch: Boolean = true, // Dedicated Web Search section

    // Notification Indicators Customisation
    val enableNotificationIndicators: Boolean = false, // Disabled by default
    val notificationIndicatorStyle: String = "Dot", // "Dot" (corner badge) or "Outline" (icon border)
    val notificationIndicatorColorHex: String = "#FF0000", // Default to Red
    val enableDrawerNotificationIndicators: Boolean = false, // Toggle indicators in App Drawer
    val notificationDotSizePercent: Int = 100, // 50% to 200% dot size or outline thickness
    val enableNotificationDotPulseAnimation: Boolean = true, // Breathing scale up/down animation
    val notificationFilterMessages: Boolean = true, // Toggle message notifications
    val notificationFilterCalls: Boolean = true, // Toggle call notifications
    val notificationFilterSystem: Boolean = false, // Toggle system notifications
    val notificationFilterMedia: Boolean = false, // Toggle playing media notifications
    val notificationFilterSilent: Boolean = false, // Toggle silent notifications
    val notificationFilterOngoing: Boolean = false, // Toggle ongoing/persistent notifications
    val notificationFilterOther: Boolean = true, // Toggle other notifications
    val ignoredNotificationPackages: List<String> = emptyList(), // Ignored apps for notification dots
    val showAppDrawerNotificationContextMenu: Boolean = true // Context menu option to toggle notification dot for app
) {
    fun effectiveWallpaperColorHex(isDark: Boolean): String =
        if (isDark) wallpaperColorHex else wallpaperColorLightHex

    fun effectiveThemeColorHex(isDark: Boolean): String =
        if (isDark) themeColorHex else themeColorLightHex

    fun effectiveUseSystemWallpaper(isDark: Boolean): Boolean =
        if (isDark) useSystemWallpaper else useSystemWallpaperLight

    fun effectiveEnableWallpaperGradientTint(isDark: Boolean): Boolean =
        if (isDark) enableWallpaperGradientTint else enableWallpaperGradientTintLight

    fun effectiveWallpaperGradientTintColorHex(isDark: Boolean): String =
        if (isDark) wallpaperGradientTintColorHex else wallpaperGradientTintColorLightHex

    fun effectiveNavBarColorHex(isDark: Boolean): String =
        if (isDark) navBarColorHex else navBarColorLightHex

    /**
     * Resolves the ordered list of bound widget IDs, migrating legacy single-widget setups seamlessly.
     */
    val resolvedAppWidgetIds: List<Int>
        get() = when {
            appWidgetIds.isNotEmpty() -> appWidgetIds.filter { it != -1 }.distinct()
            appWidgetId != -1 -> listOf(appWidgetId)
            else -> emptyList()
        }

    val hasAnyWidget: Boolean
        get() = resolvedAppWidgetIds.isNotEmpty()

    val resolvedWidgetLayoutMode: WidgetLayoutMode
        get() = WidgetLayoutMode.fromKey(widgetLayoutMode)

    /**
     * Launcher swipe gestures starting inside widget bounds are always suppressed when Carousel
     * layout is active, or whenever the user enables the widget swipe-isolation option.
     */
    val effectiveDisableLauncherSwipesOnWidgets: Boolean
        get() = disableLauncherSwipesOnWidgets || resolvedWidgetLayoutMode.forcesSwipeIsolation

    fun withAppWidgetIds(ids: List<Int>): LauncherSettings {
        val cleaned = ids.filter { it != -1 }.distinct()
        return copy(
            appWidgetIds = cleaned,
            appWidgetId = cleaned.firstOrNull() ?: -1
        )
    }

    fun withAddedAppWidgetId(newId: Int): LauncherSettings {
        if (newId == -1) return this
        return withAppWidgetIds(resolvedAppWidgetIds + newId)
    }

    fun withReplacedAppWidgetId(slotIndex: Int, newId: Int): Pair<LauncherSettings, Int?> {
        if (newId == -1) return this to null
        val current = resolvedAppWidgetIds.toMutableList()
        val replacedId = if (slotIndex in current.indices) {
            val existing = current[slotIndex]
            current[slotIndex] = newId
            existing.takeIf { it != newId }
        } else {
            current.add(newId)
            null
        }
        return withAppWidgetIds(current) to replacedId
    }

    fun withRemovedAppWidgetAt(slotIndex: Int): Pair<LauncherSettings, Int?> {
        val current = resolvedAppWidgetIds.toMutableList()
        if (slotIndex !in current.indices) return this to null
        val removed = current.removeAt(slotIndex)
        return withAppWidgetIds(current) to removed
    }

    fun withMovedAppWidget(fromIndex: Int, toIndex: Int): LauncherSettings {
        val current = resolvedAppWidgetIds.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
            return this
        }
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        return withAppWidgetIds(current)
    }

    /**
     * Updates or clears the user-defined custom label for an installed app package.
     * Passing a null, blank, or original-matching name removes the custom override so
     * the system application label is used directly.
     */
    fun withCustomAppLabel(
        packageName: String,
        customLabel: String?,
        originalLabel: String? = null
    ): LauncherSettings {
        val trimmed = customLabel?.trim().orEmpty()
        val updated = customAppLabels.toMutableMap()
        if (trimmed.isEmpty() || (originalLabel != null && trimmed == originalLabel.trim())) {
            updated.remove(packageName)
        } else {
            updated[packageName] = trimmed
        }
        return copy(customAppLabels = updated)
    }

    /**
     * Prepends a newly created 6-digit uppercase hex colour to [recentCustomColorsHex],
     * removing case-insensitive duplicates and capping history at [maxCount] entries.
     */
    fun withAddedRecentCustomColor(hex: String, maxCount: Int = 8): LauncherSettings {
        val cleaned = hex.trim().let { if (it.startsWith("#")) it.substring(1) else it }
        if (!cleaned.matches(Regex("^[A-Fa-f0-9]{6}$"))) return this
        val normalized = "#${cleaned.uppercase()}"
        val updated = (listOf(normalized) + recentCustomColorsHex.filterNot {
            it.equals(normalized, ignoreCase = true)
        }).take(maxCount)
        return copy(recentCustomColorsHex = updated)
    }
}
