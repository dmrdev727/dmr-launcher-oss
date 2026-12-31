package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.MediaStore
import android.util.Log
import com.example.data.cache.DockIconCache
import com.example.data.database.DmrDao
import com.example.data.model.AppCategoryEntity
import com.example.data.model.AppLaunchEventEntity
import com.example.data.model.CategoryMappingEntity
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.SearchHistoryItem
import com.example.data.model.WebsiteShortcutEntity
import com.example.data.model.searchHistoryListFromJson
import com.example.data.model.searchHistoryListToJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Repository orchestrating Launcher data sources:
 * - Room database for persistent items & categories
 * - PackageManager for querying installed user apps
 * - SharedPreferences for customizable settings
 * - Application launch timestamp tracking for the 50% icon saturation visual deterrent rule
 */
class LauncherRepository(
    private val context: Context,
    private val dao: DmrDao
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(LauncherSettingsSerializer.LAUNCHER_PREFS_NAME, Context.MODE_PRIVATE)
    private val widgetHostPrefs: SharedPreferences =
        context.getSharedPreferences(LauncherSettingsSerializer.WIDGET_HOST_PREFS_NAME, Context.MODE_PRIVATE)

    private val serializer = LauncherSettingsSerializer(context, prefs, widgetHostPrefs)
    private val backupManager = LauncherBackupManager(dao)
    private val dockIconCache = DockIconCache(context)

    private val _settingsFlow = MutableStateFlow(serializer.loadSettings())
    val settingsFlow: Flow<LauncherSettings> = _settingsFlow.asStateFlow()

    // Database reactive flows
    val categoriesFlow: Flow<List<AppCategoryEntity>> = dao.getAllCategories()
    val categoryMappingsFlow: Flow<List<CategoryMappingEntity>> = dao.getAllCategoryMappings()
    val websiteShortcutsFlow: Flow<List<WebsiteShortcutEntity>> = dao.getAllWebsiteShortcuts()
    val dockSlotsFlow: Flow<List<DockSlotEntity>> = dao.getAllDockSlots()
    val foldersFlow: Flow<List<FolderEntity>> = dao.getAllFolders()
    val folderItemsFlow: Flow<List<FolderItemEntity>> = dao.getAllFolderItems()
    val pinnedShortcutsFlow: Flow<List<PinnedShortcutEntity>> = dao.getAllPinnedShortcuts()

    /**
     * Load settings from SharedPreferences into data model.
     */
    fun loadSettings(): LauncherSettings = serializer.loadSettings()

    /**
     * Update and save LauncherSettings.
     */
    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        val current = _settingsFlow.value
        val updated = transform(current)
        _settingsFlow.value = updated

        withContext(Dispatchers.IO) {
            serializer.saveSettings(updated)
        }
    }

    /**
     * Search History persistence methods.
     */
    fun getSearchHistory(): List<SearchHistoryItem> {
        val json = prefs.getString("search_history_items", "[]") ?: "[]"
        return searchHistoryListFromJson(json)
    }

    suspend fun saveSearchHistory(items: List<SearchHistoryItem>) = withContext(Dispatchers.IO) {
        val json = searchHistoryListToJson(items)
        prefs.edit().putString("search_history_items", json).apply()
    }

    /**
     * Fetch all installed user apps using PackageManager with multiple robust fallback mechanisms.
     * Prevents android.os.BadParcelableException crashes caused by corrupted third-party app metadata
     * or OEM-modified Intent unmarshalling in Binder IPC.
     */
    suspend fun getInstalledApps(): List<LauncherShortcut.App> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val appsMap = mutableMapOf<String, LauncherShortcut.App>()

        try {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }

            // Strategy 1: Standard queryIntentActivities with API-specific flags and exception isolation
            try {
                val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(mainIntent, 0)
                }

                for (resolveInfo in resolveInfos) {
                    try {
                        val actInfo = resolveInfo.activityInfo ?: continue
                        val pkgName = actInfo.packageName ?: continue
                        val className = actInfo.name ?: ""

                        val label = try {
                            resolveInfo.loadLabel(pm).toString().takeIf { it.isNotBlank() }
                        } catch (_: Throwable) {
                            null
                        } ?: try {
                            actInfo.loadLabel(pm).toString().takeIf { it.isNotBlank() }
                        } catch (_: Throwable) {
                            null
                        } ?: pkgName

                        val componentId = LauncherShortcut.appComponentId(pkgName, className)
                        appsMap[componentId] = LauncherShortcut.App(
                            id = componentId,
                            label = label,
                            packageName = pkgName,
                            className = className,
                            icon = null
                        )
                    } catch (_: Throwable) {
                        // Isolate failure to problematic individual app item
                    }
                }
            } catch (e: Throwable) {
                Log.w("LauncherRepository", "queryIntentActivities failed with ${e.javaClass.simpleName}: ${e.message}")
            }

            // Strategy 2: If queryIntentActivities threw BadParcelableException or returned empty,
            // use LauncherApps service (the dedicated Android 5.0+ service for launcher apps)
            if (appsMap.isEmpty()) {
                try {
                    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                    if (launcherApps != null) {
                        val userHandle = Process.myUserHandle()
                        val activityList = launcherApps.getActivityList(null, userHandle)
                        for (activity in activityList) {
                            try {
                                val pkgName = activity.applicationInfo?.packageName ?: continue
                                val className = activity.componentName?.className ?: ""
                                val label = try {
                                    activity.label?.toString()?.takeIf { it.isNotBlank() }
                                } catch (_: Throwable) {
                                    null
                                } ?: pkgName

                                val componentId = LauncherShortcut.appComponentId(pkgName, className)
                                appsMap[componentId] = LauncherShortcut.App(
                                    id = componentId,
                                    label = label,
                                    packageName = pkgName,
                                    className = className,
                                    icon = null
                                )
                            } catch (_: Throwable) {
                                // Isolate failure
                            }
                        }
                    }
                } catch (e: Throwable) {
                    Log.w("LauncherRepository", "LauncherApps fallback failed: ${e.message}")
                }
            }

            // Strategy 3: Fallback via getInstalledApplications + getLaunchIntentForPackage
            if (appsMap.isEmpty()) {
                try {
                    val appInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getInstalledApplications(0)
                    }
                    for (appInfo in appInfos) {
                        try {
                            val pkgName = appInfo.packageName ?: continue
                            val launchIntent = pm.getLaunchIntentForPackage(pkgName) ?: continue
                            val className = launchIntent.component?.className ?: ""
                            val label = try {
                                appInfo.loadLabel(pm).toString().takeIf { it.isNotBlank() }
                            } catch (_: Throwable) {
                                null
                            } ?: pkgName

                            val componentId = LauncherShortcut.appComponentId(pkgName, className)
                            appsMap[componentId] = LauncherShortcut.App(
                                id = componentId,
                                label = label,
                                packageName = pkgName,
                                className = className,
                                icon = null
                            )
                        } catch (_: Throwable) {
                            // Isolate failure
                        }
                    }
                } catch (e: Throwable) {
                    Log.w("LauncherRepository", "getInstalledApplications fallback failed: ${e.message}")
                }
            }

            // Strategy 4: Fallback via getInstalledPackages + getLaunchIntentForPackage
            if (appsMap.isEmpty()) {
                try {
                    val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getInstalledPackages(0)
                    }
                    for (pkg in packages) {
                        try {
                            val pkgName = pkg.packageName ?: continue
                            val launchIntent = pm.getLaunchIntentForPackage(pkgName) ?: continue
                            val className = launchIntent.component?.className ?: ""
                            val label = try {
                                pkg.applicationInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                            } catch (_: Throwable) {
                                null
                            } ?: pkgName

                            val componentId = LauncherShortcut.appComponentId(pkgName, className)
                            appsMap[componentId] = LauncherShortcut.App(
                                id = componentId,
                                label = label,
                                packageName = pkgName,
                                className = className,
                                icon = null
                            )
                        } catch (_: Throwable) {
                            // Isolate failure
                        }
                    }
                } catch (e: Throwable) {
                    Log.w("LauncherRepository", "getInstalledPackages fallback failed: ${e.message}")
                }
            }

            // Strategy 5: Disk cache fallback if all live package manager queries failed
            if (appsMap.isEmpty()) {
                try {
                    val cachedApps = dockIconCache.getCachedDockApps()
                    for (cached in cachedApps) {
                        val componentId = cached.id.ifBlank {
                            LauncherShortcut.appComponentId(cached.packageName, cached.className)
                        }
                        appsMap[componentId] = cached.copy(id = componentId)
                    }
                } catch (e: Throwable) {
                    Log.w("LauncherRepository", "Cached dock apps fallback failed: ${e.message}")
                }
            }
        } catch (fatal: Throwable) {
            Log.e("LauncherRepository", "Fatal exception in getInstalledApps: ${fatal.javaClass.simpleName} - ${fatal.message}", fatal)
        }

        // Guarantee DMR Launcher itself is always present with its adaptive icon and label in search results and apps list
        try {
            if (appsMap.values.none { it.packageName == context.packageName }) {
                val appLabel = try {
                    context.applicationInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                } catch (_: Throwable) {
                    null
                } ?: context.getString(com.example.R.string.app_name)

                val selfClassName = com.example.LauncherTrampolineActivity::class.java.name
                val selfComponentId = LauncherShortcut.appComponentId(context.packageName, selfClassName)
                appsMap[selfComponentId] = LauncherShortcut.App(
                    id = selfComponentId,
                    label = appLabel,
                    packageName = context.packageName,
                    className = selfClassName,
                    icon = null
                )
            }
        } catch (_: Throwable) {
            // Absolute failsafe fallback entry
            if (appsMap.values.none { it.packageName == context.packageName }) {
                val selfClassName = com.example.LauncherTrampolineActivity::class.java.name
                val selfComponentId = LauncherShortcut.appComponentId(context.packageName, selfClassName)
                appsMap[selfComponentId] = LauncherShortcut.App(
                    id = selfComponentId,
                    label = "DMR Launcher",
                    packageName = context.packageName,
                    className = selfClassName,
                    icon = null
                )
            }
        }

        try {
            appsMap.values.sortedBy { it.label.lowercase() }
        } catch (_: Throwable) {
            appsMap.values.toList()
        }
    }

    /**
     * Collects all target app package names currently assigned to Dock slots or inside Dock folders.
     */
    suspend fun getDockAppPackageNames(): Set<String> = withContext(Dispatchers.IO) {
        val dockSlots = dao.getAllDockSlotsList()
        val dockFolderIds = dockSlots.filter { it.itemType == "FOLDER" }.mapNotNull { it.targetId.toLongOrNull() }.toSet()
        val folderItems = dao.getAllFolderItemsList().filter { it.folderId in dockFolderIds }

        val directApps = dockSlots.filter { it.itemType == "APP" }.map { it.targetId }
        val folderApps = folderItems.filter { it.itemType == "APP" }.map { it.targetId }

        (directApps + folderApps).filter { it.isNotBlank() }.toSet()
    }

    /**
     * Quickly loads cached dock app shortcuts, falling back to targeted PM loading for any missing apps.
     */
    suspend fun getFastDockApps(dockPackages: Set<String>): List<LauncherShortcut.App> =
        dockIconCache.getFastDockApps(dockPackages)

    /**
     * Saves dock app shortcuts to disk cache.
     */
    suspend fun saveDockAppsCache(apps: List<LauncherShortcut.App>) =
        dockIconCache.saveDockAppsCache(apps)

    /**
     * Fast-loads cached app drawer shortcuts from disk cache.
     */
    suspend fun getCachedAppDrawerApps(): List<LauncherShortcut.App> =
        dockIconCache.getCachedAppDrawerApps()

    /**
     * Saves app drawer shortcuts to disk cache.
     */
    suspend fun saveAppDrawerAppsCache(apps: List<LauncherShortcut.App>) =
        dockIconCache.saveAppDrawerAppsCache(apps)

    /**
     * Clears cached dock and app drawer icons.
     */
    suspend fun clearDockIconCache() =
        dockIconCache.clearCache()

    /**
     * Records a launch event for an app or website shortcut.
     * Evaluates repeated launches to determine if icon saturation should be reduced.
     */
    suspend fun recordAndCheckLaunch(targetKey: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.recordLaunchEvent(AppLaunchEventEntity(targetKey = targetKey, launchTimestamp = now))

        // Purge launch events older than 24 hours to keep database minimal
        dao.purgeOldLaunchEvents(now - (24 * 60 * 60 * 1000L))
    }

    /**
     * Checks if a target key should have reduced (50%) icon saturation according to rule.
     */
    suspend fun isItemDesaturated(targetKey: String): Boolean = withContext(Dispatchers.IO) {
        if (!_settingsFlow.value.isLaunchDeterrentEnabled) return@withContext false

        val now = System.currentTimeMillis()
        val minTimestamp = now - (24 * 60 * 60 * 1000L) // look back up to 24 hours
        val timestamps = dao.getLaunchTimestamps(targetKey, minTimestamp)

        if (timestamps.size < 2) return@withContext false

        val TEN_MIN_MS = 10 * 60 * 1000L
        val SIXTY_MIN_MS = 60 * 60 * 1000L

        var expiration = 0L

        for (i in timestamps.indices) {
            val t = timestamps[i]
            if (t < expiration) {
                // App was already desaturated when this launch occurred. Reset 60-min timer!
                expiration = t + SIXTY_MIN_MS
            } else {
                var triggered = false
                for (j in i - 1 downTo 0) {
                    val prevT = timestamps[j]
                    if (t - prevT in 0..TEN_MIN_MS) {
                        triggered = true
                        break
                    } else if (t - prevT > TEN_MIN_MS) {
                        break
                    }
                }
                if (triggered) {
                    expiration = t + SIXTY_MIN_MS
                }
            }
        }

        return@withContext now < expiration
    }

    // --- CATEGORY OPERATIONS ---
    suspend fun addCategory(name: String): Long = withContext(Dispatchers.IO) {
        val existing = dao.getAllCategoriesList()
        val maxOrder = existing.maxOfOrNull { it.displayOrder } ?: 0
        dao.insertCategory(AppCategoryEntity(name = name, displayOrder = maxOrder + 1))
    }

    suspend fun addCategoryWithOrder(name: String, order: Int): Long = withContext(Dispatchers.IO) {
        dao.insertCategory(AppCategoryEntity(name = name, displayOrder = order))
    }

    suspend fun renameCategory(id: Long, newName: String) = withContext(Dispatchers.IO) {
        val existing = dao.getAllCategoriesList().find { it.id == id }
        val order = existing?.displayOrder ?: 0
        dao.insertCategory(AppCategoryEntity(id = id, name = newName, displayOrder = order))
    }

    suspend fun reorderCategories(orderedCategories: List<AppCategoryEntity>) = withContext(Dispatchers.IO) {
        orderedCategories.forEachIndexed { index, category ->
            dao.updateCategoryOrder(category.id, index)
        }
    }

    suspend fun deleteCategory(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteCategory(id)
        dao.deleteMappingsForCategory(id)
    }

    suspend fun setCategoryMapping(targetKey: String, categoryId: Long?) = withContext(Dispatchers.IO) {
        if (categoryId == null || categoryId == -1L) {
            dao.removeCategoryMapping(targetKey)
            if (targetKey.startsWith("web_")) {
                dao.removeCategoryMapping(targetKey.removePrefix("web_"))
            } else {
                dao.removeCategoryMapping("web_$targetKey")
            }
        } else {
            val key = if (targetKey.toLongOrNull() != null) "web_$targetKey" else targetKey
            dao.setCategoryMapping(CategoryMappingEntity(packageName = key, categoryId = categoryId))
        }
    }

    suspend fun setAppCategory(packageName: String, categoryId: Long?) = setCategoryMapping(packageName, categoryId)

    suspend fun setWebShortcutCategory(webId: Long, categoryId: Long?) = setCategoryMapping("web_$webId", categoryId)

    // --- WEBSITE SHORTCUT OPERATIONS ---
    suspend fun addWebsiteShortcut(title: String, url: String, colorHex: String, categoryId: Long? = null) = withContext(Dispatchers.IO) {
        val formattedUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) {
            "https://$url"
        } else url

        val newId = dao.insertWebsiteShortcut(
            WebsiteShortcutEntity(title = title, url = formattedUrl, iconColorHex = colorHex)
        )
        if (categoryId != null && categoryId != -1L) {
            setCategoryMapping("web_$newId", categoryId)
        }
        newId
    }

    suspend fun updateWebsiteShortcut(
        id: Long,
        title: String,
        url: String,
        colorHex: String,
        categoryId: Long? = null,
        updateCategory: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val formattedUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) {
            "https://$url"
        } else url

        dao.insertWebsiteShortcut(
            WebsiteShortcutEntity(id = id, title = title, url = formattedUrl, iconColorHex = colorHex)
        )
        if (updateCategory) {
            setCategoryMapping("web_$id", categoryId)
        }
    }

    suspend fun deleteWebsiteShortcut(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteWebsiteShortcut(id)
        dao.removeCategoryMapping("web_$id")
        dao.removeCategoryMapping(id.toString())
    }

    // --- PINNED SHORTCUT OPERATIONS ---
    suspend fun insertPinnedShortcut(shortcut: PinnedShortcutEntity): Long = withContext(Dispatchers.IO) {
        dao.insertPinnedShortcut(shortcut)
    }

    suspend fun deletePinnedShortcut(id: Long) = withContext(Dispatchers.IO) {
        val existing = dao.getPinnedShortcutById(id)
        if (existing != null) {
            com.example.util.PinnedShortcutHelper.deleteShortcutIconFromDisk(existing.iconPath)
        }
        dao.deletePinnedShortcut(id)
    }

    suspend fun setPinnedShortcutHidden(id: Long, isHidden: Boolean) = withContext(Dispatchers.IO) {
        dao.setPinnedShortcutHidden(id, isHidden)
    }

    suspend fun setPinnedShortcutCategory(id: Long, categoryId: Long?) = withContext(Dispatchers.IO) {
        dao.setPinnedShortcutCategory(id, categoryId)
    }

    suspend fun setPinnedShortcutFolder(id: Long, folderId: Long?) = withContext(Dispatchers.IO) {
        dao.setPinnedShortcutFolder(id, folderId)
    }

    suspend fun updatePinnedShortcutLabel(id: Long, label: String) = withContext(Dispatchers.IO) {
        dao.updatePinnedShortcutLabel(id, label)
    }

    suspend fun getAllPinnedShortcutsList(): List<PinnedShortcutEntity> = withContext(Dispatchers.IO) {
        dao.getAllPinnedShortcutsList()
    }

    suspend fun getPinnedShortcutById(id: Long): PinnedShortcutEntity? = withContext(Dispatchers.IO) {
        dao.getPinnedShortcutById(id)
    }

    suspend fun deletePinnedShortcutsForPackage(packageName: String) = withContext(Dispatchers.IO) {
        val allPinned = dao.getAllPinnedShortcutsList()
        allPinned.filter { it.packageName == packageName }.forEach { shortcut ->
            com.example.util.PinnedShortcutHelper.deleteShortcutIconFromDisk(shortcut.iconPath)
        }
        dao.deletePinnedShortcutsForPackage(packageName)
    }

    // --- DOCK & FOLDER OPERATIONS ---
    suspend fun setDockSlot(slotIndex: Int, type: String, targetId: String) = withContext(Dispatchers.IO) {
        dao.insertDockSlot(DockSlotEntity(slotIndex = slotIndex, itemType = type, targetId = targetId))
    }

    suspend fun clearDockSlot(slotIndex: Int) = withContext(Dispatchers.IO) {
        dao.clearDockSlot(slotIndex)
    }

    /**
     * Automatically seeds initial default dock slots if the dock_slots table is completely empty on fresh launches.
     * Auto-detects standard system utilities: Dialer / Phone, Messages / SMS, Web Browser, and Camera.
     * Respects user intent: once seeded (or if user intentionally removed dock items), a preference flag ensures
     * slots are never repeatedly re-seeded unexpectedly.
     */
    /**
     * Checks if the user should be prompted on first launch to pre-populate dock default apps.
     * Returns true only on fresh installs where dock slots have not been configured yet.
     */
    suspend fun shouldPromptDockPrePopulation(): Boolean = withContext(Dispatchers.IO) {
        val hasPrompted = prefs.getBoolean("has_prompted_initial_dock", false)
        if (hasPrompted) return@withContext false
        val existingSlots = dao.getAllDockSlotsList()
        if (existingSlots.isNotEmpty()) {
            prefs.edit().putBoolean("has_prompted_initial_dock", true).apply()
            return@withContext false
        }
        true
    }

    suspend fun markDockPromptCompleted() = withContext(Dispatchers.IO) {
        prefs.edit()
            .putBoolean("has_prompted_initial_dock", true)
            .putBoolean("has_seeded_initial_dock", true)
            .apply()
    }

    suspend fun seedDefaultDockSlotsIfEmpty(slotCount: Int = 5) = withContext(Dispatchers.IO) {
        val hasSeeded = prefs.getBoolean("has_seeded_initial_dock", false)
        val existingSlots = dao.getAllDockSlotsList()

        if (existingSlots.isNotEmpty()) {
            if (!hasSeeded) {
                prefs.edit().putBoolean("has_seeded_initial_dock", true).apply()
            }
            prefs.edit().putBoolean("has_prompted_initial_dock", true).apply()
            return@withContext
        }

        if (hasSeeded) {
            // User intentionally cleared all dock slots previously
            return@withContext
        }

        val packageManager = context.packageManager
        val seedPackages = mutableListOf<String>()

        // 1. Phone / Dialer
        try {
            val dialerIntent = Intent(Intent.ACTION_DIAL)
            packageManager.resolveActivity(dialerIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName?.let {
                if (it != context.packageName && it !in seedPackages) seedPackages.add(it)
            }
        } catch (_: Throwable) {}

        // 2. Messaging / SMS
        try {
            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
            packageManager.resolveActivity(smsIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName?.let {
                if (it != context.packageName && it !in seedPackages) seedPackages.add(it)
            }
        } catch (_: Throwable) {}

        // 3. Web Browser
        try {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org"))
            packageManager.resolveActivity(browserIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName?.let {
                if (it != context.packageName && it !in seedPackages) seedPackages.add(it)
            }
        } catch (_: Throwable) {}

        // 4. Camera
        try {
            val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            packageManager.resolveActivity(cameraIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName?.let {
                if (it != context.packageName && it !in seedPackages) seedPackages.add(it)
            }
        } catch (_: Throwable) {}

        // If fewer than slotCount apps detected, fill from available launchable applications
        if (seedPackages.size < slotCount) {
            try {
                val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
                val allApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentActivities(mainIntent, 0)
                }
                for (resolveInfo in allApps) {
                    if (seedPackages.size >= slotCount) break
                    val pkg = resolveInfo.activityInfo?.packageName ?: continue
                    if (pkg != context.packageName && pkg !in seedPackages) {
                        seedPackages.add(pkg)
                    }
                }
            } catch (_: Throwable) {}
        }

        // Insert into dock_slots table
        seedPackages.take(slotCount).forEachIndexed { index, pkg ->
            dao.insertDockSlot(DockSlotEntity(slotIndex = index, itemType = "APP", targetId = pkg))
        }

        prefs.edit()
            .putBoolean("has_seeded_initial_dock", true)
            .putBoolean("has_prompted_initial_dock", true)
            .apply()
    }

    suspend fun createFolderWithItems(
        folderName: String,
        dockSlotIndex: Int,
        item1Type: String,
        item1Target: String,
        item2Type: String,
        item2Target: String
    ) = withContext(Dispatchers.IO) {
        val folderId = dao.insertFolder(FolderEntity(name = folderName))
        var displayOrder = 0
        if (item1Type.isNotBlank() && item1Target.isNotBlank()) {
            dao.insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    itemType = item1Type,
                    targetId = item1Target,
                    displayOrder = displayOrder++
                )
            )
        }
        if (item2Type.isNotBlank() && item2Target.isNotBlank()) {
            dao.insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    itemType = item2Type,
                    targetId = item2Target,
                    displayOrder = displayOrder
                )
            )
        }

        // Assign newly created folder to dock slot
        dao.insertDockSlot(DockSlotEntity(slotIndex = dockSlotIndex, itemType = "FOLDER", targetId = folderId.toString()))
    }

    suspend fun renameFolder(folderId: Long, newName: String) = withContext(Dispatchers.IO) {
        dao.updateFolderName(folderId, newName)
    }

    suspend fun reorderFolderItems(folderId: Long, newOrder: List<LauncherShortcut>) = withContext(Dispatchers.IO) {
        dao.deleteAllItemsInFolder(folderId)
        newOrder.forEachIndexed { index, shortcut ->
            val itemType = when (shortcut) {
                is LauncherShortcut.App -> "APP"
                is LauncherShortcut.WebShortcut -> "WEBSITE"
                is LauncherShortcut.Pinned -> "PINNED_SHORTCUT"
            }
            val targetId = when (shortcut) {
                is LauncherShortcut.App -> shortcut.id
                is LauncherShortcut.WebShortcut -> shortcut.webId.toString()
                is LauncherShortcut.Pinned -> shortcut.pinnedId.toString()
            }
            dao.insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    itemType = itemType,
                    targetId = targetId,
                    displayOrder = index
                )
            )
        }
    }

    suspend fun addItemToFolder(folderId: Long, itemType: String, targetId: String) = withContext(Dispatchers.IO) {
        dao.insertFolderItem(
            FolderItemEntity(
                folderId = folderId,
                itemType = itemType,
                targetId = targetId,
                displayOrder = 100
            )
        )
    }

    suspend fun removeFolderItemByShortcut(folderId: Long, shortcut: LauncherShortcut) = withContext(Dispatchers.IO) {
        val targetId = when (shortcut) {
            is LauncherShortcut.App -> {
                val folderItems = dao.getAllFolderItemsList().filter { it.folderId == folderId }
                when {
                    folderItems.any { it.targetId == shortcut.id } -> shortcut.id
                    folderItems.any { it.targetId == shortcut.packageName } -> shortcut.packageName
                    else -> shortcut.id
                }
            }
            is LauncherShortcut.WebShortcut -> shortcut.webId.toString()
            is LauncherShortcut.Pinned -> shortcut.pinnedId.toString()
        }
        dao.deleteFolderItemByTarget(folderId, targetId)
        if (shortcut is LauncherShortcut.Pinned) {
            dao.setPinnedShortcutFolder(shortcut.pinnedId, null)
        }
    }

    suspend fun checkFolderAutoCollapse(folderId: Long, remainingItems: List<FolderItemEntity>, currentDockSlots: List<DockSlotEntity>) = withContext(Dispatchers.IO) {
        if (remainingItems.size == 1) {
            val singleItem = remainingItems.first()
            val dockSlotWithFolder = currentDockSlots.find { it.itemType == "FOLDER" && it.targetId == folderId.toString() }

            if (dockSlotWithFolder != null) {
                dao.insertDockSlot(
                    DockSlotEntity(
                        slotIndex = dockSlotWithFolder.slotIndex,
                        itemType = singleItem.itemType,
                        targetId = singleItem.targetId
                    )
                )
            }
            dao.deleteAllItemsInFolder(folderId)
            dao.deleteFolder(folderId)
        }
    }

    // --- BACKUP & RESTORE ---
    suspend fun exportFullBackupJson(): String =
        backupManager.exportFullBackupJson(_settingsFlow.value, getSearchHistory())

    suspend fun importFullBackupJson(jsonString: String): BackupRestoreResult =
        backupManager.importFullBackupJson(
            jsonString = jsonString,
            updateSettings = ::updateSettings,
            saveSearchHistory = ::saveSearchHistory,
            restorePinnedIcon = { packageName, shortcutId, iconBase64 ->
                com.example.util.PinnedShortcutHelper.saveShortcutIconFromBase64(
                    context = context,
                    packageName = packageName,
                    shortcutId = shortcutId,
                    iconBase64 = iconBase64
                )
            },
            reconcilePinnedShortcuts = { shortcuts ->
                com.example.util.PinnedShortcutHelper.reconcileAndRepinShortcuts(
                    context = context,
                    shortcuts = shortcuts
                )
            }
        )
}
