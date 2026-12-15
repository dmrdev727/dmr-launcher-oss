package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.TypedValue
import androidx.core.content.ContextCompat
import com.example.data.model.LauncherSettings
import org.json.JSONArray
import org.json.JSONObject

/**
 * Utility handling serialization and deserialization of [LauncherSettings] to [SharedPreferences].
 */
class LauncherSettingsSerializer(
    private val context: Context,
    private val prefs: SharedPreferences,
    private val widgetHostPrefs: SharedPreferences =
        context.getSharedPreferences(WIDGET_HOST_PREFS_NAME, Context.MODE_PRIVATE)
) {

    companion object {
        const val LAUNCHER_PREFS_NAME = "dmr_launcher_prefs"
        const val WIDGET_HOST_PREFS_NAME = "dmr_widget_host_prefs"
        private const val KEY_APP_WIDGET_ID = "appWidgetId"
        private const val KEY_APP_WIDGET_IDS_STR = "appWidgetIdsStr"
    }

    private fun parseWidgetIds(scalarId: Int, rawList: String?): List<Int> {
        return rawList
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it != -1 }
            ?.distinct()
            ?.takeIf { it.isNotEmpty() || rawList.isNotEmpty() }
            ?: if (scalarId != -1) listOf(scalarId) else emptyList()
    }

    fun getDefaultSystemAccentColorHex(): String {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val colorInt = ContextCompat.getColor(context, android.R.color.system_accent1_500)
                if (colorInt != 0) {
                    return String.format("#%06X", 0xFFFFFF and colorInt)
                }
            }
            val typedValue = TypedValue()
            if (context.theme.resolveAttribute(android.R.attr.colorAccent, typedValue, true) &&
                typedValue.type >= TypedValue.TYPE_FIRST_COLOR_INT &&
                typedValue.type <= TypedValue.TYPE_LAST_COLOR_INT
            ) {
                return String.format("#%06X", 0xFFFFFF and typedValue.data)
            }
            if (context.theme.resolveAttribute(android.R.attr.colorPrimary, typedValue, true) &&
                typedValue.type >= TypedValue.TYPE_FIRST_COLOR_INT &&
                typedValue.type <= TypedValue.TYPE_LAST_COLOR_INT
            ) {
                return String.format("#%06X", 0xFFFFFF and typedValue.data)
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        return "#6366F1"
    }

    fun loadSettings(): LauncherSettings {
        val defaultHidden = setOf(context.packageName)
        val storedHidden = if (prefs.contains("hiddenAppPackages")) {
            prefs.getStringSet("hiddenAppPackages", defaultHidden) ?: defaultHidden
        } else {
            defaultHidden
        }
        val storedHiddenWeb = prefs.getStringSet("hiddenWebShortcutIds", emptySet())
            ?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
        val storedHiddenAppShortcuts = prefs.getStringSet("hiddenAppShortcutKeys", emptySet()) ?: emptySet()
        val storedIgnoredNotifs = prefs.getStringSet("ignoredNotificationPackages", emptySet())?.toList() ?: emptyList()
        val storedCustomAppLabels = parseCustomAppLabelsJson(prefs.getString("customAppLabelsJson", null))
        val storedRecentColors = parseRecentColorsJson(prefs.getString("recentCustomColorsHexJson", null))

        val defaultAccentHex = getDefaultSystemAccentColorHex()

        val hasLegacyWidgetKeys = prefs.contains(KEY_APP_WIDGET_ID) || prefs.contains(KEY_APP_WIDGET_IDS_STR)
        val parsedWidgetIds = if (hasLegacyWidgetKeys) {
            val legacyAppWidgetId = prefs.getInt(KEY_APP_WIDGET_ID, -1)
            val storedWidgetIdsRaw = prefs.getString(KEY_APP_WIDGET_IDS_STR, null)
            val migrated = parseWidgetIds(legacyAppWidgetId, storedWidgetIdsRaw)
            widgetHostPrefs.edit().apply {
                putInt(KEY_APP_WIDGET_ID, migrated.firstOrNull() ?: -1)
                putString(KEY_APP_WIDGET_IDS_STR, migrated.joinToString(","))
                apply()
            }
            prefs.edit().apply {
                remove(KEY_APP_WIDGET_ID)
                remove(KEY_APP_WIDGET_IDS_STR)
                apply()
            }
            migrated
        } else {
            val hostAppWidgetId = widgetHostPrefs.getInt(KEY_APP_WIDGET_ID, -1)
            val hostWidgetIdsRaw = widgetHostPrefs.getString(KEY_APP_WIDGET_IDS_STR, null)
            parseWidgetIds(hostAppWidgetId, hostWidgetIdsRaw)
        }

        return LauncherSettings(
            isSubscribedPro = prefs.getBoolean("isSubscribedPro", false),
            hasCompletedTutorial = prefs.getBoolean("hasCompletedTutorial", false),
            appWidgetId = parsedWidgetIds.firstOrNull() ?: -1,
            appWidgetIds = parsedWidgetIds,
            widgetLayoutMode = prefs.getString("widgetLayoutMode", "SINGLE") ?: "SINGLE",
            disableLauncherSwipesOnWidgets = prefs.getBoolean("disableLauncherSwipesOnWidgets", false),
            hideCarouselPageIndicator = prefs.getBoolean("hideCarouselPageIndicator", false),
            widgetPosition = prefs.getString("widgetPosition", "TOP") ?: "TOP",
            widgetPadding = prefs.getString("widgetPadding", "LARGE") ?: "LARGE",
            widgetHeightDp = prefs.getInt("widgetHeightDp", 300),
            widgetSlotCount = prefs.getInt("widgetSlotCount", 2),
            topWidgetType = prefs.getString("topWidgetType", "NONE") ?: "NONE",
            bottomWidgetType = prefs.getString("bottomWidgetType", "NONE") ?: "NONE",
            orientationMode = prefs.getString("orientationMode", "AUTO_ROTATE") ?: "AUTO_ROTATE",
            orientationLock = prefs.getString("orientationLock", "SYSTEM") ?: "SYSTEM",
            showHomeAppNames = prefs.getBoolean("showHomeAppNames", false),
            showSwipeUpIndicator = prefs.getBoolean("showSwipeUpIndicator", true),
            homeDockButtonsMode = prefs.getString("homeDockButtonsMode", "DISABLED") ?: "DISABLED",
            hideEmptyDockIcon = prefs.getBoolean("hideEmptyDockIcon", false),
            disableEmptyDockTap = prefs.getBoolean("disableEmptyDockTap", false),
            dockSlotCount = prefs.getInt("dockSlotCount", 5),
            dockRowCount = prefs.getInt("dockRowCount", 1),
            folderColumns = prefs.getInt("folderColumns", 3).coerceIn(1, 10),
            folderWindowLocation = prefs.getString("folderWindowLocation", "ICON_CENTRED") ?: "ICON_CENTRED",
            folderWindowHeightMode = prefs.getString("folderWindowHeightMode", "ADAPTABLE") ?: "ADAPTABLE",
            folderWindowMaxRows = prefs.getInt("folderWindowMaxRows", 3).coerceIn(1, 7),
            showFolderTitleName = prefs.getBoolean("showFolderTitleName", true),
            showFolderAddButton = prefs.getBoolean("showFolderAddButton", true),
            showFolderReorderButton = prefs.getBoolean("showFolderReorderButton", true),
            showFolderCloseButton = prefs.getBoolean("showFolderCloseButton", true),
            appDrawerRows = prefs.getInt("appDrawerRows", 6),
            appDrawerColumns = prefs.getInt("appDrawerColumns", 4),
            portraitAppDrawerRows = prefs.getInt("portraitAppDrawerRows", 6),
            portraitAppDrawerColumns = prefs.getInt("portraitAppDrawerColumns", 4),
            landscapeAppDrawerRows = prefs.getInt("landscapeAppDrawerRows", 3),
            landscapeAppDrawerColumns = prefs.getInt("landscapeAppDrawerColumns", 7),
            showDrawerAppNames = prefs.getBoolean("showDrawerAppNames", true),
            enableVerticalAppDrawer = prefs.getBoolean("enableVerticalAppDrawer", false),
            appDrawerPageLayout = prefs.getString("appDrawerPageLayout", null) ?: if (prefs.getBoolean("enableVerticalAppDrawer", false)) "VERTICAL" else "HORIZONTAL",
            portraitListColumns = prefs.getInt("portraitListColumns", 4),
            landscapeListColumns = prefs.getInt("landscapeListColumns", 6),
            appDrawerSearchPosition = prefs.getString("appDrawerSearchPosition", "TOP") ?: "TOP",
            uncategorisedCategoryOrder = prefs.getInt("uncategorisedCategoryOrder", 0),
            uncategorisedCategoryName = prefs.getString("uncategorisedCategoryName", "Uncategorised") ?: "Uncategorised",
            isBurnInProtectionEnabled = prefs.getBoolean("isBurnInProtectionEnabled", false),
            isLaunchDeterrentEnabled = prefs.getBoolean("isLaunchDeterrentEnabled", true),
            deterrentSaturationPercent = prefs.getInt("deterrentSaturationPercent", 50),
            themeMode = prefs.getString("themeMode", "SYSTEM") ?: "SYSTEM",
            homeStatusBarMode = prefs.getString("homeStatusBarMode", "AUTO") ?: "AUTO",
            uiStyle = prefs.getString("uiStyle", "Square") ?: "Square",
            wallpaperColorHex = prefs.getString("wallpaperColorHex", "#18181B") ?: "#18181B",
            wallpaperColorLightHex = prefs.getString("wallpaperColorLightHex", "#F8FAFC") ?: "#F8FAFC",
            useSystemWallpaper = prefs.getBoolean("useSystemWallpaper", true),
            useSystemWallpaperLight = prefs.getBoolean("useSystemWallpaperLight", true),
            enableWallpaperGradientTint = prefs.getBoolean("enableWallpaperGradientTint", false),
            enableWallpaperGradientTintLight = prefs.getBoolean("enableWallpaperGradientTintLight", false),
            wallpaperGradientTintColorHex = prefs.getString("wallpaperGradientTintColorHex", defaultAccentHex) ?: defaultAccentHex,
            wallpaperGradientTintColorLightHex = prefs.getString("wallpaperGradientTintColorLightHex", "#4F46E5") ?: "#4F46E5",
            hiddenAppPackages = storedHidden,
            hiddenWebShortcutIds = storedHiddenWeb,
            hiddenAppShortcutKeys = storedHiddenAppShortcuts,
            customAppLabels = storedCustomAppLabels,
            themeColorHex = prefs.getString("themeColorHex", defaultAccentHex) ?: defaultAccentHex,
            themeColorLightHex = prefs.getString("themeColorLightHex", "#4F46E5") ?: "#4F46E5",
            recentCustomColorsHex = storedRecentColors,
            iconScalePercent = prefs.getInt("iconScalePercent", 125),
            iconLabelFontSizeSp = prefs.getInt("iconLabelFontSizeSp", 11),
            enableLabelTextWrapping = prefs.getBoolean("enableLabelTextWrapping", true),
            iconSaturationPercent = prefs.getInt("iconSaturationPercent", 100),
            iconHueShiftDegrees = prefs.getFloat("iconHueShiftDegrees", 0f),
            enableGlobalIconColorFilter = prefs.getBoolean("enableGlobalIconColorFilter", false),
            globalIconColorHex = prefs.getString("globalIconColorHex", defaultAccentHex) ?: defaultAccentHex,
            iconColorFilterRedPercent = prefs.getInt("iconColorFilterRedPercent", 100),
            iconColorFilterGreenPercent = prefs.getInt("iconColorFilterGreenPercent", 100),
            iconColorFilterBluePercent = prefs.getInt("iconColorFilterBluePercent", 100),
            launchAnimationType = prefs.getString("launchAnimationType", "Centre Fade") ?: "Centre Fade",
            animationSpeedMultiplier = prefs.getString("animationSpeedMultiplier", "Normal (1.0x)") ?: "Normal (1.0x)",
            folderAnimationType = prefs.getString("folderAnimationType", "Scale") ?: "Scale",
            appDrawerTransitionCurve = prefs.getString("appDrawerTransitionCurve", "Smooth Spring") ?: "Smooth Spring",
            enableIconPressAnimation = prefs.getBoolean("enableIconPressAnimation", true),
            enableAnimations = prefs.getBoolean("enableAnimations", true),
            navBarColorHex = prefs.getString("navBarColorHex", defaultAccentHex) ?: defaultAccentHex,
            navBarColorLightHex = prefs.getString("navBarColorLightHex", defaultAccentHex) ?: defaultAccentHex,
            statusBarColorHex = prefs.getString("statusBarColorHex", "#000000") ?: "#000000",
            statusBarOpacity = prefs.getFloat("statusBarOpacity", 0.5f),
            dockWidgetOpacity = prefs.getFloat("dockWidgetOpacity", 0.85f),
            dockBottomPaddingDp = prefs.getInt("dockBottomPaddingDp", 0),
            enableSwipeToSearch = prefs.getBoolean("enableSwipeToSearch", true),
            searchEnterKeyAction = prefs.getString("searchEnterKeyAction", "Both: Local Then Web")?.let { raw ->
                when (raw) {
                    "Both" -> "Both: Local Then Web"
                    "Local Only" -> "Launch Top Local Result"
                    "Web" -> "Launch Web Search"
                    "None" -> "Disabled"
                    else -> raw
                }
            } ?: "Both: Local Then Web",
            enableSearchHistory = prefs.getBoolean("enableSearchHistory", true),
            searchHistoryQuantity = prefs.getInt("searchHistoryQuantity", 3),
            showSearchFilterBar = prefs.getBoolean("showSearchFilterBar", true),
            searchFilterShowHistory = prefs.getBoolean("searchFilterShowHistory", true),
            searchFilterShowApps = prefs.getBoolean("searchFilterShowApps", true),
            searchFilterShowAppShortcuts = prefs.getBoolean("searchFilterShowAppShortcuts", true),
            searchFilterShowLauncherSettings = prefs.getBoolean("searchFilterShowLauncherSettings", true),
            searchFilterShowDeviceSettings = prefs.getBoolean("searchFilterShowDeviceSettings", false),
            searchFilterShowAppActivities = prefs.getBoolean("searchFilterShowAppActivities", false),
            searchFilterShowWebSearch = prefs.getBoolean("searchFilterShowWebSearch", true),
            enableAdaptiveIcons = prefs.getBoolean("enableAdaptiveIcons", true),
            enableLegacyAdaptiveIcons = prefs.getBoolean("enableLegacyAdaptiveIcons", false),
            adaptiveIconShape = prefs.getString("adaptiveIconShape", "Square") ?: "Square",
            enableThemedAdaptiveIcons = prefs.getBoolean("enableThemedAdaptiveIcons", false),
            enableNotificationIndicators = prefs.getBoolean("enableNotificationIndicators", false),
            notificationIndicatorStyle = prefs.getString("notificationIndicatorStyle", "Dot") ?: "Dot",
            notificationIndicatorColorHex = prefs.getString("notificationIndicatorColorHex", "#FF0000") ?: "#FF0000",
            enableDrawerNotificationIndicators = prefs.getBoolean("enableDrawerNotificationIndicators", false),
            notificationDotSizePercent = prefs.getInt("notificationDotSizePercent", 100),
            enableNotificationDotPulseAnimation = prefs.getBoolean("enableNotificationDotPulseAnimation", true),
            notificationFilterMessages = prefs.getBoolean("notificationFilterMessages", true),
            notificationFilterCalls = prefs.getBoolean("notificationFilterCalls", true),
            notificationFilterSystem = prefs.getBoolean("notificationFilterSystem", false),
            notificationFilterMedia = prefs.getBoolean("notificationFilterMedia", false),
            notificationFilterSilent = prefs.getBoolean("notificationFilterSilent", false),
            notificationFilterOngoing = prefs.getBoolean("notificationFilterOngoing", false),
            notificationFilterOther = prefs.getBoolean("notificationFilterOther", true),
            ignoredNotificationPackages = storedIgnoredNotifs,
            showAppDrawerNotificationContextMenu = prefs.getBoolean("showAppDrawerNotificationContextMenu", true)
        )
    }

    fun saveSettings(updated: LauncherSettings) {
        val resolvedIds = updated.resolvedAppWidgetIds
        widgetHostPrefs.edit().apply {
            putInt(KEY_APP_WIDGET_ID, resolvedIds.firstOrNull() ?: -1)
            putString(KEY_APP_WIDGET_IDS_STR, resolvedIds.joinToString(","))
            apply()
        }
        prefs.edit().apply {
            remove(KEY_APP_WIDGET_ID)
            remove(KEY_APP_WIDGET_IDS_STR)
            putBoolean("isSubscribedPro", updated.isSubscribedPro)
            putBoolean("hasCompletedTutorial", updated.hasCompletedTutorial)
            putString("widgetLayoutMode", updated.widgetLayoutMode)
            putBoolean("disableLauncherSwipesOnWidgets", updated.disableLauncherSwipesOnWidgets)
            putBoolean("hideCarouselPageIndicator", updated.hideCarouselPageIndicator)
            putString("widgetPosition", updated.widgetPosition)
            putString("widgetPadding", updated.widgetPadding)
            putInt("widgetHeightDp", updated.widgetHeightDp)
            putInt("widgetSlotCount", updated.widgetSlotCount)
            putString("topWidgetType", updated.topWidgetType)
            putString("bottomWidgetType", updated.bottomWidgetType)
            putString("orientationMode", updated.orientationMode)
            putString("orientationLock", updated.orientationLock)
            putBoolean("showHomeAppNames", updated.showHomeAppNames)
            putBoolean("showSwipeUpIndicator", updated.showSwipeUpIndicator)
            putBoolean("hideEmptyDockIcon", updated.hideEmptyDockIcon)
            putBoolean("disableEmptyDockTap", updated.disableEmptyDockTap)
            putInt("dockSlotCount", updated.dockSlotCount)
            putInt("dockRowCount", updated.dockRowCount)
            putInt("folderColumns", updated.folderColumns.coerceIn(1, 10))
            putString("folderWindowLocation", updated.folderWindowLocation)
            putString("folderWindowHeightMode", updated.folderWindowHeightMode)
            putInt("folderWindowMaxRows", updated.folderWindowMaxRows.coerceIn(1, 7))
            putBoolean("showFolderTitleName", updated.showFolderTitleName)
            putBoolean("showFolderAddButton", updated.showFolderAddButton)
            putBoolean("showFolderReorderButton", updated.showFolderReorderButton)
            putBoolean("showFolderCloseButton", updated.showFolderCloseButton)
            putInt("appDrawerRows", updated.appDrawerRows)
            putInt("appDrawerColumns", updated.appDrawerColumns)
            putInt("portraitAppDrawerRows", updated.portraitAppDrawerRows)
            putInt("portraitAppDrawerColumns", updated.portraitAppDrawerColumns)
            putInt("landscapeAppDrawerRows", updated.landscapeAppDrawerRows)
            putInt("landscapeAppDrawerColumns", updated.landscapeAppDrawerColumns)
            putBoolean("showDrawerAppNames", updated.showDrawerAppNames)
            putBoolean("enableVerticalAppDrawer", updated.enableVerticalAppDrawer)
            putString("appDrawerPageLayout", updated.appDrawerPageLayout)
            putInt("portraitListColumns", updated.portraitListColumns)
            putInt("landscapeListColumns", updated.landscapeListColumns)
            putString("appDrawerSearchPosition", updated.appDrawerSearchPosition)
            putInt("uncategorisedCategoryOrder", updated.uncategorisedCategoryOrder)
            putString("uncategorisedCategoryName", updated.uncategorisedCategoryName)
            putBoolean("isBurnInProtectionEnabled", updated.isBurnInProtectionEnabled)
            putBoolean("isLaunchDeterrentEnabled", updated.isLaunchDeterrentEnabled)
            putInt("deterrentSaturationPercent", updated.deterrentSaturationPercent)
            putString("themeMode", updated.themeMode)
            putString("uiStyle", updated.uiStyle)
            putString("wallpaperColorHex", updated.wallpaperColorHex)
            putString("wallpaperColorLightHex", updated.wallpaperColorLightHex)
            putBoolean("useSystemWallpaper", updated.useSystemWallpaper)
            putBoolean("useSystemWallpaperLight", updated.useSystemWallpaperLight)
            putBoolean("enableWallpaperGradientTint", updated.enableWallpaperGradientTint)
            putBoolean("enableWallpaperGradientTintLight", updated.enableWallpaperGradientTintLight)
            putString("wallpaperGradientTintColorHex", updated.wallpaperGradientTintColorHex)
            putString("wallpaperGradientTintColorLightHex", updated.wallpaperGradientTintColorLightHex)
            putStringSet("hiddenAppPackages", updated.hiddenAppPackages)
            putStringSet("hiddenWebShortcutIds", updated.hiddenWebShortcutIds.map { it.toString() }.toSet())
            putString("themeColorHex", updated.themeColorHex)
            putString("themeColorLightHex", updated.themeColorLightHex)
            putString("recentCustomColorsHexJson", JSONArray(updated.recentCustomColorsHex).toString())
            putInt("iconScalePercent", updated.iconScalePercent)
            putInt("iconLabelFontSizeSp", updated.iconLabelFontSizeSp)
            putBoolean("enableLabelTextWrapping", updated.enableLabelTextWrapping)
            putInt("iconSaturationPercent", updated.iconSaturationPercent)
            putFloat("iconHueShiftDegrees", updated.iconHueShiftDegrees)
            putBoolean("enableGlobalIconColorFilter", updated.enableGlobalIconColorFilter)
            putString("globalIconColorHex", updated.globalIconColorHex)
            putInt("iconColorFilterRedPercent", updated.iconColorFilterRedPercent)
            putInt("iconColorFilterGreenPercent", updated.iconColorFilterGreenPercent)
            putInt("iconColorFilterBluePercent", updated.iconColorFilterBluePercent)
            putString("launchAnimationType", updated.launchAnimationType)
            putString("animationSpeedMultiplier", updated.animationSpeedMultiplier)
            putString("folderAnimationType", updated.folderAnimationType)
            putString("appDrawerTransitionCurve", updated.appDrawerTransitionCurve)
            putBoolean("enableIconPressAnimation", updated.enableIconPressAnimation)
            putBoolean("enableAnimations", updated.enableAnimations)
            putString("navBarColorHex", updated.navBarColorHex)
            putString("navBarColorLightHex", updated.navBarColorLightHex)
            putString("statusBarColorHex", updated.statusBarColorHex)
            putString("homeStatusBarMode", updated.homeStatusBarMode)
            putFloat("statusBarOpacity", updated.statusBarOpacity)
            putString("homeDockButtonsMode", updated.homeDockButtonsMode)
            putFloat("dockWidgetOpacity", updated.dockWidgetOpacity)
            putInt("dockBottomPaddingDp", updated.dockBottomPaddingDp)
            putBoolean("enableSwipeToSearch", updated.enableSwipeToSearch)
            putString("searchEnterKeyAction", updated.searchEnterKeyAction)
            putBoolean("enableSearchHistory", updated.enableSearchHistory)
            putInt("searchHistoryQuantity", updated.searchHistoryQuantity)
            putBoolean("showSearchFilterBar", updated.showSearchFilterBar)
            putBoolean("searchFilterShowHistory", updated.searchFilterShowHistory)
            putBoolean("searchFilterShowApps", updated.searchFilterShowApps)
            putBoolean("searchFilterShowAppShortcuts", updated.searchFilterShowAppShortcuts)
            putBoolean("searchFilterShowLauncherSettings", updated.searchFilterShowLauncherSettings)
            putBoolean("searchFilterShowDeviceSettings", updated.searchFilterShowDeviceSettings)
            putBoolean("searchFilterShowAppActivities", updated.searchFilterShowAppActivities)
            putBoolean("searchFilterShowWebSearch", updated.searchFilterShowWebSearch)
            putBoolean("enableAdaptiveIcons", updated.enableAdaptiveIcons)
            putBoolean("enableLegacyAdaptiveIcons", updated.enableLegacyAdaptiveIcons)
            putString("adaptiveIconShape", updated.adaptiveIconShape)
            putBoolean("enableThemedAdaptiveIcons", updated.enableThemedAdaptiveIcons)
            putBoolean("enableNotificationIndicators", updated.enableNotificationIndicators)
            putString("notificationIndicatorStyle", updated.notificationIndicatorStyle)
            putString("notificationIndicatorColorHex", updated.notificationIndicatorColorHex)
            putBoolean("enableDrawerNotificationIndicators", updated.enableDrawerNotificationIndicators)
            putInt("notificationDotSizePercent", updated.notificationDotSizePercent)
            putBoolean("enableNotificationDotPulseAnimation", updated.enableNotificationDotPulseAnimation)
            putBoolean("notificationFilterMessages", updated.notificationFilterMessages)
            putBoolean("notificationFilterCalls", updated.notificationFilterCalls)
            putBoolean("notificationFilterSystem", updated.notificationFilterSystem)
            putBoolean("notificationFilterMedia", updated.notificationFilterMedia)
            putBoolean("notificationFilterSilent", updated.notificationFilterSilent)
            putBoolean("notificationFilterOngoing", updated.notificationFilterOngoing)
            putBoolean("notificationFilterOther", updated.notificationFilterOther)
            putStringSet("ignoredNotificationPackages", updated.ignoredNotificationPackages.toSet())
            putStringSet("hiddenAppShortcutKeys", updated.hiddenAppShortcutKeys)
            putString("customAppLabelsJson", serializeCustomAppLabelsJson(updated.customAppLabels))
            putBoolean("showAppDrawerNotificationContextMenu", updated.showAppDrawerNotificationContextMenu)
            apply()
        }
    }

    private fun parseCustomAppLabelsJson(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(rawJson)
            val result = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val label = obj.optString(pkg, "").trim()
                if (pkg.isNotBlank() && label.isNotBlank()) {
                    result[pkg] = label
                }
            }
            result
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun serializeCustomAppLabelsJson(labels: Map<String, String>): String {
        val obj = JSONObject()
        labels.forEach { (pkg, customLabel) ->
            val trimmed = customLabel.trim()
            if (pkg.isNotBlank() && trimmed.isNotBlank()) {
                obj.put(pkg, trimmed)
            }
        }
        return obj.toString()
    }

    private fun parseRecentColorsJson(rawJson: String?): List<String> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val raw = arr.optString(i, "").trim()
                if (raw.matches(Regex("^#[A-Fa-f0-9]{6}$"))) {
                    val normalized = raw.uppercase()
                    if (!result.contains(normalized)) {
                        result.add(normalized)
                    }
                }
            }
            result.take(8)
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
