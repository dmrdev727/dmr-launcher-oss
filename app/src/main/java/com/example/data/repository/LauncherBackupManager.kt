package com.example.data.repository

import com.example.data.database.DmrDao
import com.example.data.model.AppCategoryEntity
import com.example.data.model.CategoryMappingEntity
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.SearchHistoryItem
import com.example.data.model.WebsiteShortcutEntity
import com.example.data.model.searchHistoryListFromJson
import com.example.data.model.searchHistoryListToJson
import com.example.util.PinnedShortcutHelper
import com.example.util.PinnedShortcutReconcileResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Summary returned after importing a backup JSON file.
 */
data class BackupRestoreResult(
    val totalPinnedShortcuts: Int = 0,
    val availablePinnedShortcuts: Int = 0,
    val missingPinnedShortcuts: Int = 0,
    val missingShortcutLabels: List<String> = emptyList()
)

/**
 * Handles exporting and importing full launcher configuration and user data backups in JSON format.
 *
 * Schema v3 exports every configurable field in [LauncherSettings] (including light-mode appearance
 * colours and tutorial completion state), every column of persisted Room entities (including category
 * display ordering and website shortcut timestamps), visibility sets, custom app labels, and search history.
 *
 * Import remains 100% backward compatible with v1 (flat root settings), v2, and partial backups:
 * all JSON sections are parsed and validated in memory before any atomic settings update or
 * transactional database write is committed.
 */
class LauncherBackupManager(
    private val dao: DmrDao
) {

    /**
     * Serialises all launcher settings, visibility/label overrides, Room collections, and search
     * history into an indented JSON string suitable for storage via the Android Storage Access Framework.
     */
    suspend fun exportFullBackupJson(
        currentSettings: LauncherSettings,
        searchHistory: List<SearchHistoryItem>
    ): String = withContext(Dispatchers.IO) {
        val json = JSONObject().apply {
            put("backupSchemaVersion", CURRENT_BACKUP_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("settings", JSONObject().apply {
                put("isSubscribedPro", currentSettings.isSubscribedPro)
                put("hasCompletedTutorial", currentSettings.hasCompletedTutorial)
                val resolvedIds = currentSettings.resolvedAppWidgetIds
                put("appWidgetId", resolvedIds.firstOrNull() ?: -1)
                put("appWidgetIds", JSONArray(resolvedIds))
                put("widgetLayoutMode", currentSettings.widgetLayoutMode)
                put("disableLauncherSwipesOnWidgets", currentSettings.disableLauncherSwipesOnWidgets)
                put("hideCarouselPageIndicator", currentSettings.hideCarouselPageIndicator)
                put("widgetPosition", currentSettings.widgetPosition)
                put("widgetPadding", currentSettings.widgetPadding)
                put("widgetHeightDp", currentSettings.widgetHeightDp)
                put("widgetSlotCount", currentSettings.widgetSlotCount)
                put("topWidgetType", currentSettings.topWidgetType)
                put("bottomWidgetType", currentSettings.bottomWidgetType)
                put("orientationMode", currentSettings.orientationMode)
                put("orientationLock", currentSettings.orientationLock)
                put("showHomeAppNames", currentSettings.showHomeAppNames)
                put("showSwipeUpIndicator", currentSettings.showSwipeUpIndicator)
                put("homeDockButtonsMode", currentSettings.homeDockButtonsMode)
                put("hideEmptyDockIcon", currentSettings.hideEmptyDockIcon)
                put("disableEmptyDockTap", currentSettings.disableEmptyDockTap)
                put("dockSlotCount", currentSettings.dockSlotCount)
                put("dockRowCount", currentSettings.dockRowCount)
                put("folderColumns", currentSettings.folderColumns.coerceIn(1, 10))
                put("folderWindowLocation", currentSettings.folderWindowLocation)
                put("folderWindowHeightMode", currentSettings.folderWindowHeightMode)
                put("folderWindowMaxRows", currentSettings.folderWindowMaxRows.coerceIn(1, 7))
                put("showFolderTitleName", currentSettings.showFolderTitleName)
                put("showFolderAddButton", currentSettings.showFolderAddButton)
                put("showFolderReorderButton", currentSettings.showFolderReorderButton)
                put("showFolderCloseButton", currentSettings.showFolderCloseButton)
                put("appDrawerRows", currentSettings.appDrawerRows)
                put("appDrawerColumns", currentSettings.appDrawerColumns)
                put("portraitAppDrawerRows", currentSettings.portraitAppDrawerRows)
                put("portraitAppDrawerColumns", currentSettings.portraitAppDrawerColumns)
                put("landscapeAppDrawerRows", currentSettings.landscapeAppDrawerRows)
                put("landscapeAppDrawerColumns", currentSettings.landscapeAppDrawerColumns)
                put("showDrawerAppNames", currentSettings.showDrawerAppNames)
                put("enableVerticalAppDrawer", currentSettings.enableVerticalAppDrawer)
                put("appDrawerPageLayout", currentSettings.appDrawerPageLayout)
                put("portraitListColumns", currentSettings.portraitListColumns)
                put("landscapeListColumns", currentSettings.landscapeListColumns)
                put("appDrawerSearchPosition", currentSettings.appDrawerSearchPosition)
                put("uncategorisedCategoryOrder", currentSettings.uncategorisedCategoryOrder)
                put("uncategorisedCategoryName", currentSettings.uncategorisedCategoryName)
                put("isBurnInProtectionEnabled", currentSettings.isBurnInProtectionEnabled)
                put("isLaunchDeterrentEnabled", currentSettings.isLaunchDeterrentEnabled)
                put("deterrentSaturationPercent", currentSettings.deterrentSaturationPercent)
                put("themeMode", currentSettings.themeMode)
                put("homeStatusBarMode", currentSettings.homeStatusBarMode)
                put("uiStyle", currentSettings.uiStyle)
                put("wallpaperColorHex", currentSettings.wallpaperColorHex)
                put("wallpaperColorLightHex", currentSettings.wallpaperColorLightHex)
                put("useSystemWallpaper", currentSettings.useSystemWallpaper)
                put("useSystemWallpaperLight", currentSettings.useSystemWallpaperLight)
                put("enableWallpaperGradientTint", currentSettings.enableWallpaperGradientTint)
                put("enableWallpaperGradientTintLight", currentSettings.enableWallpaperGradientTintLight)
                put("wallpaperGradientTintColorHex", currentSettings.wallpaperGradientTintColorHex)
                put("wallpaperGradientTintColorLightHex", currentSettings.wallpaperGradientTintColorLightHex)
                put("themeColorHex", currentSettings.themeColorHex)
                put("themeColorLightHex", currentSettings.themeColorLightHex)
                put("recentCustomColorsHex", JSONArray(currentSettings.recentCustomColorsHex))
                put("iconScalePercent", currentSettings.iconScalePercent)
                put("iconLabelFontSizeSp", currentSettings.iconLabelFontSizeSp)
                put("enableLabelTextWrapping", currentSettings.enableLabelTextWrapping)
                put("iconSaturationPercent", currentSettings.iconSaturationPercent)
                put("iconHueShiftDegrees", currentSettings.iconHueShiftDegrees.toDouble())
                put("enableGlobalIconColorFilter", currentSettings.enableGlobalIconColorFilter)
                put("globalIconColorHex", currentSettings.globalIconColorHex)
                put("iconColorFilterRedPercent", currentSettings.iconColorFilterRedPercent)
                put("iconColorFilterGreenPercent", currentSettings.iconColorFilterGreenPercent)
                put("iconColorFilterBluePercent", currentSettings.iconColorFilterBluePercent)
                put("launchAnimationType", currentSettings.launchAnimationType)
                put("animationSpeedMultiplier", currentSettings.animationSpeedMultiplier)
                put("folderAnimationType", currentSettings.folderAnimationType)
                put("appDrawerTransitionCurve", currentSettings.appDrawerTransitionCurve)
                put("enableIconPressAnimation", currentSettings.enableIconPressAnimation)
                put("enableAnimations", currentSettings.enableAnimations)
                put("navBarColorHex", currentSettings.navBarColorHex)
                put("navBarColorLightHex", currentSettings.navBarColorLightHex)
                put("statusBarColorHex", currentSettings.statusBarColorHex)
                put("statusBarOpacity", currentSettings.statusBarOpacity.toDouble())
                put("dockWidgetOpacity", currentSettings.dockWidgetOpacity.toDouble())
                put("dockBottomPaddingDp", currentSettings.dockBottomPaddingDp)
                put("enableSwipeToSearch", currentSettings.enableSwipeToSearch)
                put("searchEnterKeyAction", currentSettings.searchEnterKeyAction)
                put("enableSearchHistory", currentSettings.enableSearchHistory)
                put("searchHistoryQuantity", currentSettings.searchHistoryQuantity)
                put("showSearchFilterBar", currentSettings.showSearchFilterBar)
                put("searchFilterShowHistory", currentSettings.searchFilterShowHistory)
                put("searchFilterShowApps", currentSettings.searchFilterShowApps)
                put("searchFilterShowAppShortcuts", currentSettings.searchFilterShowAppShortcuts)
                put("searchFilterShowLauncherSettings", currentSettings.searchFilterShowLauncherSettings)
                put("searchFilterShowDeviceSettings", currentSettings.searchFilterShowDeviceSettings)
                put("searchFilterShowAppActivities", currentSettings.searchFilterShowAppActivities)
                put("searchFilterShowWebSearch", currentSettings.searchFilterShowWebSearch)
                put("enableAdaptiveIcons", currentSettings.enableAdaptiveIcons)
                put("enableLegacyAdaptiveIcons", currentSettings.enableLegacyAdaptiveIcons)
                put("adaptiveIconShape", currentSettings.adaptiveIconShape)
                put("enableThemedAdaptiveIcons", currentSettings.enableThemedAdaptiveIcons)
                put("enableNotificationIndicators", currentSettings.enableNotificationIndicators)
                put("notificationIndicatorStyle", currentSettings.notificationIndicatorStyle)
                put("notificationIndicatorColorHex", currentSettings.notificationIndicatorColorHex)
                put("enableDrawerNotificationIndicators", currentSettings.enableDrawerNotificationIndicators)
                put("notificationDotSizePercent", currentSettings.notificationDotSizePercent)
                put("enableNotificationDotPulseAnimation", currentSettings.enableNotificationDotPulseAnimation)
                put("notificationFilterMessages", currentSettings.notificationFilterMessages)
                put("notificationFilterCalls", currentSettings.notificationFilterCalls)
                put("notificationFilterSystem", currentSettings.notificationFilterSystem)
                put("notificationFilterMedia", currentSettings.notificationFilterMedia)
                put("notificationFilterSilent", currentSettings.notificationFilterSilent)
                put("notificationFilterOngoing", currentSettings.notificationFilterOngoing)
                put("notificationFilterOther", currentSettings.notificationFilterOther)
                put("ignoredNotificationPackages", JSONArray(currentSettings.ignoredNotificationPackages))
                put("showAppDrawerNotificationContextMenu", currentSettings.showAppDrawerNotificationContextMenu)
            })

            put("hiddenAppPackages", JSONArray(currentSettings.hiddenAppPackages.toList()))
            put("hiddenWebShortcutIds", JSONArray(currentSettings.hiddenWebShortcutIds.map { it.toString() }))
            put("hiddenAppShortcutKeys", JSONArray(currentSettings.hiddenAppShortcutKeys.toList()))
            put("customAppLabels", JSONObject().apply {
                currentSettings.customAppLabels.forEach { (key, label) ->
                    if (key.isNotBlank() && label.isNotBlank()) {
                        put(key, label)
                    }
                }
            })

            val slots = dao.getAllDockSlotsList()
            val slotsArr = JSONArray()
            slots.forEach { slot ->
                slotsArr.put(JSONObject().apply {
                    put("slotIndex", slot.slotIndex)
                    put("itemType", slot.itemType)
                    put("targetId", slot.targetId)
                })
            }
            put("dockSlots", slotsArr)

            val folders = dao.getAllFoldersList()
            val foldersArr = JSONArray()
            folders.forEach { f ->
                foldersArr.put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                })
            }
            put("folders", foldersArr)

            val folderItems = dao.getAllFolderItemsList()
            val folderItemsArr = JSONArray()
            folderItems.forEach { fi ->
                folderItemsArr.put(JSONObject().apply {
                    put("id", fi.id)
                    put("folderId", fi.folderId)
                    put("itemType", fi.itemType)
                    put("targetId", fi.targetId)
                    put("displayOrder", fi.displayOrder)
                })
            }
            put("folderItems", folderItemsArr)

            val webShortcuts = dao.getAllWebsiteShortcutsList()
            val websArr = JSONArray()
            webShortcuts.forEach { ws ->
                websArr.put(JSONObject().apply {
                    put("id", ws.id)
                    put("title", ws.title)
                    put("url", ws.url)
                    put("iconColorHex", ws.iconColorHex)
                    put("createdTimestamp", ws.createdTimestamp)
                })
            }
            put("websiteShortcuts", websArr)

            val pinnedShortcuts = dao.getAllPinnedShortcutsList()
            val pinnedArr = JSONArray()
            pinnedShortcuts.forEach { ps ->
                pinnedArr.put(JSONObject().apply {
                    put("id", ps.id)
                    put("shortcutId", ps.shortcutId)
                    put("packageName", ps.packageName)
                    put("label", ps.label)
                    put("appName", ps.appName)
                    if (ps.iconPath != null) put("iconPath", ps.iconPath)
                    PinnedShortcutHelper.encodeIconFileToBase64(ps.iconPath)?.let { base64 ->
                        put("iconBase64", base64)
                    }
                    if (ps.categoryId != null) put("categoryId", ps.categoryId)
                    if (ps.folderId != null) put("folderId", ps.folderId)
                    put("isHidden", ps.isHidden)
                    put("createdTimestamp", ps.createdTimestamp)
                })
            }
            put("pinnedShortcuts", pinnedArr)

            val cats = dao.getAllCategoriesList()
            val catsArr = JSONArray()
            cats.forEach { c ->
                catsArr.put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("displayOrder", c.displayOrder)
                })
            }
            put("categories", catsArr)

            val mappings = dao.getAllCategoryMappingsList()
            val mapsArr = JSONArray()
            mappings.forEach { m ->
                mapsArr.put(JSONObject().apply {
                    put("packageName", m.packageName)
                    put("categoryId", m.categoryId)
                })
            }
            put("categoryMappings", mapsArr)

            val searchHistoryJsonStr = searchHistoryListToJson(searchHistory)
            put("searchHistory", JSONArray(searchHistoryJsonStr))
        }
        json.toString(2)
    }

    /**
     * Parses, validates, and restores a JSON backup created by current or earlier versions of DMR Launcher.
     *
     * Compatibility guarantees:
     * - Supports root-level legacy settings JSON as well as nested `"settings"` objects (v1/v2/v3).
     * - Falls back cleanly to existing settings when optional/newer keys are absent in older backups.
     * - Parses all database collections and search history in memory first so a malformed file cannot
     *   leave partially wiped launcher state; database tables are replaced inside a single Room transaction
     *   and settings are committed in a single update pass.
     */
    suspend fun importFullBackupJson(
        jsonString: String,
        updateSettings: suspend ((LauncherSettings) -> LauncherSettings) -> Unit,
        saveSearchHistory: suspend (List<SearchHistoryItem>) -> Unit,
        restorePinnedIcon: (suspend (packageName: String, shortcutId: String, iconBase64: String) -> String?)? = null,
        reconcilePinnedShortcuts: (suspend (List<PinnedShortcutEntity>) -> PinnedShortcutReconcileResult)? = null
    ): BackupRestoreResult = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonString)

        // Restore Settings (supports both nested "settings" object and root-level legacy json)
        val setObj = if (root.has("settings") && !root.isNull("settings")) {
            root.getJSONObject("settings")
        } else {
            root
        }

        // Pre-parse top-level (or settings-nested) visibility sets and custom app labels
        val parsedHiddenApps: Set<String>? = parseStringSet(root, setObj, "hiddenAppPackages")
        val parsedHiddenWebIds: Set<Long>? = parseLongSet(root, setObj, "hiddenWebShortcutIds")
        val parsedHiddenAppShortcutKeys: Set<String>? = parseStringSet(root, setObj, "hiddenAppShortcutKeys")
        val parsedCustomAppLabels: Map<String, String>? = parseCustomAppLabels(root, setObj)

        // Pre-parse all Room database collections before mutating persistent state
        val parsedDockSlots: List<DockSlotEntity>? = if (root.has("dockSlots") && !root.isNull("dockSlots")) {
            val arr = root.getJSONArray("dockSlots")
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                DockSlotEntity(
                    slotIndex = obj.getInt("slotIndex"),
                    itemType = obj.getString("itemType"),
                    targetId = obj.getString("targetId")
                )
            }
        } else null

        val parsedFolders: List<FolderEntity>? = if (root.has("folders") && !root.isNull("folders")) {
            val arr = root.getJSONArray("folders")
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                FolderEntity(
                    id = obj.getLong("id"),
                    name = obj.getString("name")
                )
            }
        } else null

        val parsedFolderItems: List<FolderItemEntity>? = if (root.has("folderItems") && !root.isNull("folderItems")) {
            val arr = root.getJSONArray("folderItems")
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                FolderItemEntity(
                    id = obj.optLong("id", 0L),
                    folderId = obj.getLong("folderId"),
                    itemType = obj.getString("itemType"),
                    targetId = obj.getString("targetId"),
                    displayOrder = obj.optInt("displayOrder", 0)
                )
            }
        } else null

        val parsedWebsiteShortcuts: List<WebsiteShortcutEntity>? =
            if (root.has("websiteShortcuts") && !root.isNull("websiteShortcuts")) {
                val arr = root.getJSONArray("websiteShortcuts")
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    WebsiteShortcutEntity(
                        id = obj.optLong("id", 0L),
                        title = obj.getString("title"),
                        url = obj.getString("url"),
                        iconColorHex = obj.optString("iconColorHex", "#D0BCFF"),
                        createdTimestamp = obj.optLong("createdTimestamp", System.currentTimeMillis())
                    )
                }
            } else null

        val parsedPinnedShortcuts: List<PinnedShortcutEntity>? =
            if (root.has("pinnedShortcuts") && !root.isNull("pinnedShortcuts")) {
                val arr = root.getJSONArray("pinnedShortcuts")
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    val pkg = obj.getString("packageName")
                    val scId = obj.getString("shortcutId")
                    val originalIconPath = if (obj.has("iconPath") && !obj.isNull("iconPath")) {
                        obj.getString("iconPath")
                    } else null
                    val iconBase64 = if (obj.has("iconBase64") && !obj.isNull("iconBase64")) {
                        obj.optString("iconBase64", "").takeIf { it.isNotBlank() }
                    } else null
                    val restoredIconPath = if (iconBase64 != null && restorePinnedIcon != null) {
                        restorePinnedIcon(pkg, scId, iconBase64) ?: originalIconPath
                    } else {
                        originalIconPath
                    }
                    PinnedShortcutEntity(
                        id = obj.optLong("id", 0L),
                        shortcutId = scId,
                        packageName = pkg,
                        label = obj.getString("label"),
                        appName = obj.optString("appName", pkg),
                        iconPath = restoredIconPath,
                        categoryId = if (obj.has("categoryId") && !obj.isNull("categoryId")) obj.getLong("categoryId") else null,
                        folderId = if (obj.has("folderId") && !obj.isNull("folderId")) obj.getLong("folderId") else null,
                        isHidden = obj.optBoolean("isHidden", false),
                        createdTimestamp = obj.optLong("createdTimestamp", System.currentTimeMillis())
                    )
                }
            } else null

        val parsedCategories: List<AppCategoryEntity>? =
            if (root.has("categories") && !root.isNull("categories")) {
                val arr = root.getJSONArray("categories")
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    AppCategoryEntity(
                        id = obj.optLong("id", 0L),
                        name = obj.getString("name"),
                        displayOrder = obj.optInt("displayOrder", 0)
                    )
                }
            } else null

        val parsedCategoryMappings: List<CategoryMappingEntity>? =
            if (root.has("categoryMappings") && !root.isNull("categoryMappings")) {
                val arr = root.getJSONArray("categoryMappings")
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    CategoryMappingEntity(
                        packageName = obj.getString("packageName"),
                        categoryId = obj.optLong("categoryId", 0L)
                    )
                }
            } else null

        val parsedSearchHistory: List<SearchHistoryItem>? =
            if (root.has("searchHistory") && !root.isNull("searchHistory")) {
                val arr = root.getJSONArray("searchHistory")
                searchHistoryListFromJson(arr.toString())
            } else null

        // Commit all settings, visibility sets, and custom app labels in one single update
        updateSettings { old ->
            val restoredIds = when {
                setObj.has("appWidgetIds") && !setObj.isNull("appWidgetIds") -> {
                    val arr = setObj.getJSONArray("appWidgetIds")
                    (0 until arr.length()).mapNotNull { idx ->
                        arr.optInt(idx, -1).takeIf { it != -1 }
                    }.distinct()
                }
                setObj.has("appWidgetId") -> {
                    val scalarId = setObj.optInt("appWidgetId", -1)
                    if (scalarId != -1) listOf(scalarId) else emptyList()
                }
                else -> old.resolvedAppWidgetIds
            }

            val restoredIgnoredNotifs = if (setObj.has("ignoredNotificationPackages") && !setObj.isNull("ignoredNotificationPackages")) {
                val arr = setObj.getJSONArray("ignoredNotificationPackages")
                (0 until arr.length()).mapNotNull { idx ->
                    if (!arr.isNull(idx)) arr.optString(idx, "").takeIf { it.isNotBlank() } else null
                }
            } else {
                old.ignoredNotificationPackages
            }

            val restoredRecentColors = if (setObj.has("recentCustomColorsHex") && !setObj.isNull("recentCustomColorsHex")) {
                val arr = setObj.getJSONArray("recentCustomColorsHex")
                (0 until arr.length()).mapNotNull { idx ->
                    val raw = if (!arr.isNull(idx)) arr.optString(idx, "").trim() else ""
                    if (raw.matches(Regex("^#[A-Fa-f0-9]{6}$"))) raw.uppercase() else null
                }.distinct().take(8)
            } else {
                old.recentCustomColorsHex
            }

            old.copy(
                isSubscribedPro = setObj.optBoolean("isSubscribedPro", old.isSubscribedPro),
                hasCompletedTutorial = setObj.optBoolean("hasCompletedTutorial", old.hasCompletedTutorial),
                appWidgetId = restoredIds.firstOrNull() ?: -1,
                appWidgetIds = restoredIds,
                widgetLayoutMode = setObj.optString("widgetLayoutMode", old.widgetLayoutMode),
                disableLauncherSwipesOnWidgets = setObj.optBoolean(
                    "disableLauncherSwipesOnWidgets",
                    old.disableLauncherSwipesOnWidgets
                ),
                hideCarouselPageIndicator = setObj.optBoolean(
                    "hideCarouselPageIndicator",
                    old.hideCarouselPageIndicator
                ),
                widgetPosition = setObj.optString("widgetPosition", old.widgetPosition),
                widgetPadding = setObj.optString("widgetPadding", old.widgetPadding),
                widgetHeightDp = setObj.optInt("widgetHeightDp", old.widgetHeightDp),
                widgetSlotCount = setObj.optInt("widgetSlotCount", old.widgetSlotCount),
                topWidgetType = setObj.optString("topWidgetType", old.topWidgetType),
                bottomWidgetType = setObj.optString("bottomWidgetType", old.bottomWidgetType),
                orientationMode = setObj.optString("orientationMode", old.orientationMode),
                orientationLock = setObj.optString("orientationLock", old.orientationLock),
                showHomeAppNames = setObj.optBoolean("showHomeAppNames", old.showHomeAppNames),
                showSwipeUpIndicator = setObj.optBoolean("showSwipeUpIndicator", old.showSwipeUpIndicator),
                homeDockButtonsMode = setObj.optString("homeDockButtonsMode", old.homeDockButtonsMode),
                hideEmptyDockIcon = setObj.optBoolean("hideEmptyDockIcon", old.hideEmptyDockIcon),
                disableEmptyDockTap = setObj.optBoolean("disableEmptyDockTap", old.disableEmptyDockTap),
                dockSlotCount = setObj.optInt("dockSlotCount", old.dockSlotCount),
                dockRowCount = setObj.optInt("dockRowCount", old.dockRowCount),
                folderColumns = setObj.optInt("folderColumns", old.folderColumns).coerceIn(1, 10),
                folderWindowLocation = setObj.optString("folderWindowLocation", old.folderWindowLocation),
                folderWindowHeightMode = setObj.optString("folderWindowHeightMode", old.folderWindowHeightMode),
                folderWindowMaxRows = setObj.optInt("folderWindowMaxRows", old.folderWindowMaxRows).coerceIn(1, 7),
                showFolderTitleName = setObj.optBoolean("showFolderTitleName", old.showFolderTitleName),
                showFolderAddButton = setObj.optBoolean("showFolderAddButton", old.showFolderAddButton),
                showFolderReorderButton = setObj.optBoolean("showFolderReorderButton", old.showFolderReorderButton),
                showFolderCloseButton = setObj.optBoolean("showFolderCloseButton", old.showFolderCloseButton),
                appDrawerRows = setObj.optInt("appDrawerRows", old.appDrawerRows),
                appDrawerColumns = setObj.optInt("appDrawerColumns", old.appDrawerColumns),
                portraitAppDrawerRows = setObj.optInt("portraitAppDrawerRows", old.portraitAppDrawerRows),
                portraitAppDrawerColumns = setObj.optInt("portraitAppDrawerColumns", old.portraitAppDrawerColumns),
                landscapeAppDrawerRows = setObj.optInt("landscapeAppDrawerRows", old.landscapeAppDrawerRows),
                landscapeAppDrawerColumns = setObj.optInt("landscapeAppDrawerColumns", old.landscapeAppDrawerColumns),
                showDrawerAppNames = setObj.optBoolean("showDrawerAppNames", old.showDrawerAppNames),
                enableVerticalAppDrawer = setObj.optBoolean("enableVerticalAppDrawer", old.enableVerticalAppDrawer),
                appDrawerPageLayout = setObj.optString("appDrawerPageLayout", old.appDrawerPageLayout),
                portraitListColumns = setObj.optInt("portraitListColumns", old.portraitListColumns),
                landscapeListColumns = setObj.optInt("landscapeListColumns", old.landscapeListColumns),
                appDrawerSearchPosition = setObj.optString("appDrawerSearchPosition", old.appDrawerSearchPosition),
                uncategorisedCategoryOrder = setObj.optInt("uncategorisedCategoryOrder", old.uncategorisedCategoryOrder),
                uncategorisedCategoryName = setObj.optString("uncategorisedCategoryName", old.uncategorisedCategoryName),
                isBurnInProtectionEnabled = setObj.optBoolean("isBurnInProtectionEnabled", old.isBurnInProtectionEnabled),
                isLaunchDeterrentEnabled = setObj.optBoolean("isLaunchDeterrentEnabled", old.isLaunchDeterrentEnabled),
                deterrentSaturationPercent = setObj.optInt("deterrentSaturationPercent", old.deterrentSaturationPercent),
                themeMode = setObj.optString("themeMode", old.themeMode),
                homeStatusBarMode = setObj.optString("homeStatusBarMode", old.homeStatusBarMode),
                uiStyle = setObj.optString("uiStyle", old.uiStyle),
                wallpaperColorHex = setObj.optString("wallpaperColorHex", old.wallpaperColorHex),
                wallpaperColorLightHex = setObj.optString("wallpaperColorLightHex", old.wallpaperColorLightHex),
                useSystemWallpaper = setObj.optBoolean("useSystemWallpaper", old.useSystemWallpaper),
                useSystemWallpaperLight = setObj.optBoolean("useSystemWallpaperLight", old.useSystemWallpaperLight),
                enableWallpaperGradientTint = setObj.optBoolean("enableWallpaperGradientTint", old.enableWallpaperGradientTint),
                enableWallpaperGradientTintLight = setObj.optBoolean(
                    "enableWallpaperGradientTintLight",
                    old.enableWallpaperGradientTintLight
                ),
                wallpaperGradientTintColorHex = setObj.optString("wallpaperGradientTintColorHex", old.wallpaperGradientTintColorHex),
                wallpaperGradientTintColorLightHex = setObj.optString(
                    "wallpaperGradientTintColorLightHex",
                    old.wallpaperGradientTintColorLightHex
                ),
                hiddenAppPackages = parsedHiddenApps ?: old.hiddenAppPackages,
                hiddenWebShortcutIds = parsedHiddenWebIds ?: old.hiddenWebShortcutIds,
                hiddenAppShortcutKeys = parsedHiddenAppShortcutKeys ?: old.hiddenAppShortcutKeys,
                customAppLabels = parsedCustomAppLabels ?: old.customAppLabels,
                themeColorHex = setObj.optString("themeColorHex", old.themeColorHex),
                themeColorLightHex = setObj.optString("themeColorLightHex", old.themeColorLightHex),
                recentCustomColorsHex = restoredRecentColors,
                iconScalePercent = setObj.optInt("iconScalePercent", old.iconScalePercent),
                iconLabelFontSizeSp = setObj.optInt("iconLabelFontSizeSp", old.iconLabelFontSizeSp),
                enableLabelTextWrapping = setObj.optBoolean("enableLabelTextWrapping", old.enableLabelTextWrapping),
                iconSaturationPercent = setObj.optInt("iconSaturationPercent", old.iconSaturationPercent),
                iconHueShiftDegrees = setObj.optDouble("iconHueShiftDegrees", old.iconHueShiftDegrees.toDouble()).toFloat(),
                enableGlobalIconColorFilter = setObj.optBoolean("enableGlobalIconColorFilter", old.enableGlobalIconColorFilter),
                globalIconColorHex = setObj.optString("globalIconColorHex", old.globalIconColorHex),
                iconColorFilterRedPercent = setObj.optInt("iconColorFilterRedPercent", old.iconColorFilterRedPercent),
                iconColorFilterGreenPercent = setObj.optInt("iconColorFilterGreenPercent", old.iconColorFilterGreenPercent),
                iconColorFilterBluePercent = setObj.optInt("iconColorFilterBluePercent", old.iconColorFilterBluePercent),
                launchAnimationType = setObj.optString("launchAnimationType", old.launchAnimationType),
                animationSpeedMultiplier = setObj.optString("animationSpeedMultiplier", old.animationSpeedMultiplier),
                folderAnimationType = setObj.optString("folderAnimationType", old.folderAnimationType),
                appDrawerTransitionCurve = setObj.optString("appDrawerTransitionCurve", old.appDrawerTransitionCurve),
                enableIconPressAnimation = setObj.optBoolean("enableIconPressAnimation", old.enableIconPressAnimation),
                enableAnimations = setObj.optBoolean("enableAnimations", old.enableAnimations),
                navBarColorHex = setObj.optString("navBarColorHex", old.navBarColorHex),
                navBarColorLightHex = setObj.optString("navBarColorLightHex", old.navBarColorLightHex),
                statusBarColorHex = setObj.optString("statusBarColorHex", old.statusBarColorHex),
                statusBarOpacity = setObj.optDouble("statusBarOpacity", old.statusBarOpacity.toDouble()).toFloat(),
                dockWidgetOpacity = setObj.optDouble("dockWidgetOpacity", old.dockWidgetOpacity.toDouble()).toFloat(),
                dockBottomPaddingDp = setObj.optInt("dockBottomPaddingDp", old.dockBottomPaddingDp),
                enableSwipeToSearch = setObj.optBoolean("enableSwipeToSearch", old.enableSwipeToSearch),
                searchEnterKeyAction = setObj.optString("searchEnterKeyAction", old.searchEnterKeyAction),
                enableSearchHistory = setObj.optBoolean("enableSearchHistory", old.enableSearchHistory),
                searchHistoryQuantity = setObj.optInt("searchHistoryQuantity", old.searchHistoryQuantity),
                showSearchFilterBar = setObj.optBoolean("showSearchFilterBar", old.showSearchFilterBar),
                searchFilterShowHistory = setObj.optBoolean("searchFilterShowHistory", old.searchFilterShowHistory),
                searchFilterShowApps = setObj.optBoolean("searchFilterShowApps", old.searchFilterShowApps),
                searchFilterShowAppShortcuts = setObj.optBoolean("searchFilterShowAppShortcuts", old.searchFilterShowAppShortcuts),
                searchFilterShowLauncherSettings = setObj.optBoolean(
                    "searchFilterShowLauncherSettings",
                    old.searchFilterShowLauncherSettings
                ),
                searchFilterShowDeviceSettings = setObj.optBoolean(
                    "searchFilterShowDeviceSettings",
                    old.searchFilterShowDeviceSettings
                ),
                searchFilterShowAppActivities = setObj.optBoolean(
                    "searchFilterShowAppActivities",
                    old.searchFilterShowAppActivities
                ),
                searchFilterShowWebSearch = setObj.optBoolean("searchFilterShowWebSearch", old.searchFilterShowWebSearch),
                enableAdaptiveIcons = setObj.optBoolean("enableAdaptiveIcons", old.enableAdaptiveIcons),
                enableLegacyAdaptiveIcons = setObj.optBoolean("enableLegacyAdaptiveIcons", old.enableLegacyAdaptiveIcons),
                adaptiveIconShape = setObj.optString("adaptiveIconShape", old.adaptiveIconShape),
                enableThemedAdaptiveIcons = setObj.optBoolean("enableThemedAdaptiveIcons", old.enableThemedAdaptiveIcons),
                enableNotificationIndicators = setObj.optBoolean("enableNotificationIndicators", old.enableNotificationIndicators),
                notificationIndicatorStyle = setObj.optString("notificationIndicatorStyle", old.notificationIndicatorStyle),
                notificationIndicatorColorHex = setObj.optString("notificationIndicatorColorHex", old.notificationIndicatorColorHex),
                enableDrawerNotificationIndicators = setObj.optBoolean(
                    "enableDrawerNotificationIndicators",
                    old.enableDrawerNotificationIndicators
                ),
                notificationDotSizePercent = setObj.optInt("notificationDotSizePercent", old.notificationDotSizePercent),
                enableNotificationDotPulseAnimation = setObj.optBoolean(
                    "enableNotificationDotPulseAnimation",
                    old.enableNotificationDotPulseAnimation
                ),
                notificationFilterMessages = setObj.optBoolean("notificationFilterMessages", old.notificationFilterMessages),
                notificationFilterCalls = setObj.optBoolean("notificationFilterCalls", old.notificationFilterCalls),
                notificationFilterSystem = setObj.optBoolean("notificationFilterSystem", old.notificationFilterSystem),
                notificationFilterMedia = setObj.optBoolean("notificationFilterMedia", old.notificationFilterMedia),
                notificationFilterSilent = setObj.optBoolean("notificationFilterSilent", old.notificationFilterSilent),
                notificationFilterOngoing = setObj.optBoolean("notificationFilterOngoing", old.notificationFilterOngoing),
                notificationFilterOther = setObj.optBoolean("notificationFilterOther", old.notificationFilterOther),
                ignoredNotificationPackages = restoredIgnoredNotifs,
                showAppDrawerNotificationContextMenu = setObj.optBoolean(
                    "showAppDrawerNotificationContextMenu",
                    old.showAppDrawerNotificationContextMenu
                )
            )
        }

        // Apply all Room table replacements atomically in a single SQLite transaction
        dao.applyBackupData(
            dockSlots = parsedDockSlots,
            folders = parsedFolders,
            folderItems = parsedFolderItems,
            websiteShortcuts = parsedWebsiteShortcuts,
            pinnedShortcuts = parsedPinnedShortcuts,
            categories = parsedCategories,
            categoryMappings = parsedCategoryMappings
        )

        // Restore Search History
        if (parsedSearchHistory != null) {
            saveSearchHistory(parsedSearchHistory)
        }

        // Attempt to re-pin restored shortcuts that Android still knows about and report any missing ones
        if (parsedPinnedShortcuts != null && parsedPinnedShortcuts.isNotEmpty() && reconcilePinnedShortcuts != null) {
            val reconcile = reconcilePinnedShortcuts(parsedPinnedShortcuts)
            val missingEntries = parsedPinnedShortcuts.filter { (it.packageName to it.shortcutId) in reconcile.missingKeys }
            BackupRestoreResult(
                totalPinnedShortcuts = parsedPinnedShortcuts.size,
                availablePinnedShortcuts = reconcile.availableKeys.size,
                missingPinnedShortcuts = missingEntries.size,
                missingShortcutLabels = missingEntries.map { it.label }.distinct()
            )
        } else {
            BackupRestoreResult(totalPinnedShortcuts = parsedPinnedShortcuts?.size ?: 0)
        }
    }

    private fun parseStringSet(root: JSONObject, settingsObj: JSONObject, key: String): Set<String>? {
        val arr = when {
            root.has(key) && !root.isNull(key) -> root.optJSONArray(key)
            settingsObj.has(key) && !settingsObj.isNull(key) -> settingsObj.optJSONArray(key)
            else -> null
        } ?: return null
        val result = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            if (!arr.isNull(i)) {
                val value = arr.optString(i, "")
                if (value.isNotEmpty()) result.add(value)
            }
        }
        return result
    }

    private fun parseLongSet(root: JSONObject, settingsObj: JSONObject, key: String): Set<Long>? {
        val arr = when {
            root.has(key) && !root.isNull(key) -> root.optJSONArray(key)
            settingsObj.has(key) && !settingsObj.isNull(key) -> settingsObj.optJSONArray(key)
            else -> null
        } ?: return null
        val result = mutableSetOf<Long>()
        for (i in 0 until arr.length()) {
            if (!arr.isNull(i)) {
                arr.opt(i)?.toString()?.toLongOrNull()?.let { result.add(it) }
            }
        }
        return result
    }

    private fun parseCustomAppLabels(root: JSONObject, settingsObj: JSONObject): Map<String, String>? {
        val labelsObj = when {
            root.has("customAppLabels") && !root.isNull("customAppLabels") -> root.optJSONObject("customAppLabels")
            settingsObj.has("customAppLabels") && !settingsObj.isNull("customAppLabels") -> settingsObj.optJSONObject("customAppLabels")
            else -> null
        } ?: return null
        val restoredLabels = mutableMapOf<String, String>()
        val keys = labelsObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val label = labelsObj.optString(key, "").trim()
            if (key.isNotBlank() && label.isNotBlank()) {
                restoredLabels[key] = label
            }
        }
        return restoredLabels
    }

    companion object {
        const val CURRENT_BACKUP_SCHEMA_VERSION = 3
    }
}
