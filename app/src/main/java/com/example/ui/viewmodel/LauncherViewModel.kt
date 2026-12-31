package com.example.ui.viewmodel

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.manager.AppScanManager
import com.example.data.manager.CategoryManager
import com.example.data.manager.DockManager
import com.example.data.model.AppCategoryEntity
import com.example.data.model.CategoryMappingEntity
import com.example.data.model.DeviceSettingSearchItem
import com.example.data.model.DockSlotContent
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.SearchHistoryItem
import com.example.data.model.WebsiteShortcutEntity
import com.example.data.model.isSameSearchHistoryItem
import com.example.data.repository.LauncherRepository
import com.example.service.NotificationIndicatorService
import com.example.ui.components.AdaptiveIconCheckCache
import com.example.ui.components.IconBitmapCache
import com.example.ui.screens.search.SearchScreenBitmapCache
import com.example.util.AppShortcutHelper
import com.example.util.DynamicAppShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Main ViewModel for DMR Launcher managing home screen, app drawer, search, and settings.
 * Modularised by delegating app scanning, dock handling, categories, and launching to domain managers.
 */
class LauncherViewModel(
    private val app: Application,
    private val repository: LauncherRepository,
    private val appScanManager: AppScanManager = AppScanManager(app, repository),
    private val dockManager: DockManager = DockManager(repository),
    private val categoryManager: CategoryManager = CategoryManager(repository),
    private val launchController: ShortcutLaunchController = ShortcutLaunchController(repository)
) : AndroidViewModel(app) {

    // Settings StateFlow
    val settings: StateFlow<LauncherSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = repository.loadSettings()
    )

    // Raw installed apps scanned from system / dock cache with original labels
    private val _rawInstalledApps = MutableStateFlow<List<LauncherShortcut.App>>(emptyList())

    // Installed apps with user-customised names applied reactively and sorted alphabetically
    val installedApps: StateFlow<List<LauncherShortcut.App>> = combine(
        _rawInstalledApps,
        settings
    ) { rawApps, set ->
        applyCustomAppLabels(rawApps, set.customAppLabels)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // All device app activities for Search
    private val _allAppActivities = MutableStateFlow<List<AppActivitySearchItem>>(emptyList())
    val allAppActivities: StateFlow<List<AppActivitySearchItem>> = _allAppActivities.asStateFlow()

    // All device app shortcuts (dynamic and manifest shortcuts) for Search
    private val _allAppShortcuts = MutableStateFlow<List<DynamicAppShortcut>>(emptyList())
    val allAppShortcuts: StateFlow<List<DynamicAppShortcut>> = _allAppShortcuts.asStateFlow()
    private var hasLoadedAppShortcuts = false

    // Search History StateFlow
    private val _searchHistory = MutableStateFlow<List<SearchHistoryItem>>(repository.getSearchHistory())
    val searchHistory: StateFlow<List<SearchHistoryItem>> = _searchHistory.asStateFlow()

    // Notification Packages with Outstanding Notifications
    private val _notificationPackages = MutableStateFlow<Set<String>>(emptySet())
    val notificationPackages: StateFlow<Set<String>> = _notificationPackages.asStateFlow()

    fun refreshNotifications() {
        if (!settings.value.enableNotificationIndicators) {
            if (_notificationPackages.value.isNotEmpty()) {
                _notificationPackages.value = emptySet()
            }
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val packages = NotificationIndicatorService.getActiveNotificationPackages(app)
                _notificationPackages.value = packages
            } catch (_: Throwable) {}
        }
    }

    fun recordSearchHistory(item: SearchHistoryItem) {
        if (!settings.value.enableSearchHistory) return
        viewModelScope.launch {
            val maxQuantity = settings.value.searchHistoryQuantity.coerceIn(3, 25)
            val current = _searchHistory.value.toMutableList()
            current.removeAll { existing -> isSameSearchHistoryItem(existing, item) }
            current.add(0, item)
            val updated = current.take(maxQuantity)
            _searchHistory.value = updated
            repository.saveSearchHistory(updated)
        }
    }

    fun removeSearchHistoryItem(item: SearchHistoryItem) {
        viewModelScope.launch {
            val current = _searchHistory.value.toMutableList()
            current.removeAll { existing -> isSameSearchHistoryItem(existing, item) }
            _searchHistory.value = current
            repository.saveSearchHistory(current)
        }
    }

    // Categories and Mappings
    val categories: StateFlow<List<AppCategoryEntity>> = combine(
        repository.categoriesFlow,
        settings
    ) { dbCats, set ->
        val uncategorisedEntity = AppCategoryEntity(
            id = CategoryManager.UNCATEGORISED_CATEGORY_ID,
            name = set.uncategorisedCategoryName.ifBlank { CategoryManager.UNCATEGORISED_CATEGORY_NAME },
            displayOrder = set.uncategorisedCategoryOrder
        )
        val combined = mutableListOf<AppCategoryEntity>()
        combined.addAll(dbCats)
        combined.add(uncategorisedEntity)
        combined.sortedWith(
            compareBy<AppCategoryEntity> { it.displayOrder }
                .thenBy { if (it.id == CategoryManager.UNCATEGORISED_CATEGORY_ID) -1L else it.id }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = listOf(AppCategoryEntity(id = CategoryManager.UNCATEGORISED_CATEGORY_ID, name = repository.loadSettings().uncategorisedCategoryName.ifBlank { CategoryManager.UNCATEGORISED_CATEGORY_NAME }, displayOrder = 0))
    )

    val categoryMappings: StateFlow<List<CategoryMappingEntity>> = repository.categoryMappingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Website Shortcuts
    val websiteShortcuts: StateFlow<List<WebsiteShortcutEntity>> = repository.websiteShortcutsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Pinned Shortcuts ("Add to Home")
    val pinnedShortcuts: StateFlow<List<PinnedShortcutEntity>> = repository.pinnedShortcutsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Raw Dock Entities & Folders
    private val dockSlotsRaw = repository.dockSlotsFlow
    private val foldersRaw = repository.foldersFlow
    private val folderItemsRaw = repository.folderItemsFlow

    // Burn-In Protection Circular Shift Offset
    private val _burnInStep = MutableStateFlow(0)
    val burnInOffset: StateFlow<Offset> = combine(_burnInStep, settings) { step, set ->
        if (set.isBurnInProtectionEnabled) {
            when (step % 4) {
                0 -> Offset(0f, 0f)
                1 -> Offset(3f, 0f)
                2 -> Offset(3f, 3f)
                3 -> Offset(0f, 3f)
                else -> Offset(0f, 0f)
            }
        } else {
            Offset(0f, 0f)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Offset(0f, 0f)
    )

    // Search query state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Active Folder Overlay State
    private val _activeFolder = MutableStateFlow<DockSlotContent.Folder?>(null)

    // Trigger to dismiss all overlay menus on Home screen
    private val _dismissOverlaysTrigger = MutableStateFlow(0L)
    val dismissOverlaysTrigger: StateFlow<Long> = _dismissOverlaysTrigger.asStateFlow()

    fun dismissAllOverlays() {
        _dismissOverlaysTrigger.value = System.currentTimeMillis()
        _activeFolder.value = null
    }

    // First-launch Dock pre-population confirmation state
    private val _showDockSetupPrompt = MutableStateFlow(false)
    val showDockSetupPrompt: StateFlow<Boolean> = _showDockSetupPrompt.asStateFlow()

    // Set of desaturated shortcut target keys
    private val _desaturatedKeys = MutableStateFlow<Set<String>>(emptySet())

    // Resolved Dock Slots
    @Suppress("UNCHECKED_CAST")
    val resolvedDockSlots: StateFlow<List<DockSlotContent>> = combine(
        dockSlotsRaw,
        installedApps,
        websiteShortcuts,
        pinnedShortcuts,
        foldersRaw,
        folderItemsRaw,
        settings,
        _desaturatedKeys
    ) { flowArray ->
        dockManager.resolveDockSlots(
            slots = flowArray[0] as List<DockSlotEntity>,
            apps = flowArray[1] as List<LauncherShortcut.App>,
            webShortcuts = flowArray[2] as List<WebsiteShortcutEntity>,
            folders = flowArray[4] as List<FolderEntity>,
            folderItems = flowArray[5] as List<FolderItemEntity>,
            settings = flowArray[6] as LauncherSettings,
            desatKeys = flowArray[7] as Set<String>,
            pinnedShortcuts = flowArray[3] as List<PinnedShortcutEntity>
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Active Folder State
    val activeFolder: StateFlow<DockSlotContent.Folder?> = combine(_activeFolder, resolvedDockSlots) { active, slots ->
        if (active == null) null
        else slots.filterIsInstance<DockSlotContent.Folder>().find { it.folderId == active.folderId } ?: active
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // App Drawer Items
    @Suppress("UNCHECKED_CAST")
    val appDrawerShortcuts: StateFlow<List<LauncherShortcut>> = combine(
        installedApps,
        websiteShortcuts,
        pinnedShortcuts,
        categoryMappings,
        _desaturatedKeys
    ) { flowArray ->
        val apps = flowArray[0] as List<LauncherShortcut.App>
        val webs = flowArray[1] as List<WebsiteShortcutEntity>
        val pinned = flowArray[2] as List<PinnedShortcutEntity>
        val mappings = flowArray[3] as List<CategoryMappingEntity>
        val desatKeys = flowArray[4] as Set<String>

        val mappingMap = mappings.associateBy { it.packageName }

        val mappedApps = apps.map { app ->
            val catId = mappingMap[app.id]?.categoryId ?: mappingMap[app.packageName]?.categoryId
            app.copy(
                categoryId = catId,
                isDesaturated = desatKeys.contains(app.id) || desatKeys.contains(app.packageName)
            )
        }

        val webShortcuts = webs.map { web ->
            val key = "web_${web.id}"
            val catId = mappingMap[key]?.categoryId ?: mappingMap[web.id.toString()]?.categoryId
            LauncherShortcut.WebShortcut(
                id = key,
                label = web.title,
                webId = web.id,
                url = web.url,
                iconColorHex = web.iconColorHex,
                isDesaturated = desatKeys.contains(key),
                categoryId = catId
            )
        }

        val pinnedItems = pinned.map { p ->
            val key = "pinned_${p.id}"
            val catId = p.categoryId ?: mappingMap[key]?.categoryId ?: mappingMap[p.id.toString()]?.categoryId
            LauncherShortcut.Pinned(
                id = key,
                label = p.label,
                pinnedId = p.id,
                shortcutId = p.shortcutId,
                packageName = p.packageName,
                appName = p.appName,
                iconPath = p.iconPath,
                folderId = p.folderId,
                isHidden = p.isHidden,
                isDesaturated = desatKeys.contains(key),
                categoryId = catId
            )
        }

        (mappedApps + webShortcuts + pinnedItems).sortedBy { it.label.lowercase() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Built-in device settings for search
    val deviceSettingsItems = listOf(
        DeviceSettingSearchItem(
            title = "Wi-Fi & Networks",
            description = "Configure wireless connections",
            actionIntent = Settings.ACTION_WIFI_SETTINGS,
            titleResId = R.string.dev_setting_wifi_title,
            descriptionResId = R.string.dev_setting_wifi_desc,
            keywords = listOf("wifi", "wi-fi")
        ),
        DeviceSettingSearchItem("Bluetooth", "Manage paired devices", Settings.ACTION_BLUETOOTH_SETTINGS, R.string.dev_setting_bluetooth_title, R.string.dev_setting_bluetooth_desc),
        DeviceSettingSearchItem("Display & Brightness", "Wallpaper, dark theme, screen timeout", Settings.ACTION_DISPLAY_SETTINGS, R.string.dev_setting_display_title, R.string.dev_setting_display_desc),
        DeviceSettingSearchItem("Battery & Power", "Battery usage and saver mode", Settings.ACTION_BATTERY_SAVER_SETTINGS, R.string.dev_setting_battery_title, R.string.dev_setting_battery_desc),
        DeviceSettingSearchItem("Sound & Vibration", "Volume levels and ringtones", Settings.ACTION_SOUND_SETTINGS, R.string.dev_setting_sound_title, R.string.dev_setting_sound_desc),
        DeviceSettingSearchItem("Storage", "Internal memory and space usage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, R.string.dev_setting_storage_title, R.string.dev_setting_storage_desc),
        DeviceSettingSearchItem("Apps & Permissions", "Manage installed applications", Settings.ACTION_APPLICATION_SETTINGS, R.string.dev_setting_apps_title, R.string.dev_setting_apps_desc),
        DeviceSettingSearchItem("System Info & Updates", "About device and Android OS", Settings.ACTION_DEVICE_INFO_SETTINGS, R.string.dev_setting_system_title, R.string.dev_setting_system_desc)
    )

    private var hasLoadedActivities = false
    private var isBurnInPaused = false

    init {
        // Step 1: Load pre-cached dock and drawer apps from disk immediately for fast first frame rendering
        loadInitialAppCaches()
        refreshDesaturation()
        startBurnInTimer()

        // Step 1b: On fresh installs where dock is empty, prompt user before pre-populating default apps
        // Only trigger on startup if the tutorial has already been completed; otherwise defer until after tutorial.
        viewModelScope.launch {
            if (settings.value.hasCompletedTutorial && repository.shouldPromptDockPrePopulation()) {
                _showDockSetupPrompt.value = true
            }
        }

        // Step 2: Cache-first reconciliation: defer full package rescan slightly so Home screen renders
        // the initial frame immediately without competing CPU cycles or frame dropping.
        viewModelScope.launch {
            delay(1200L)
            refreshInstalledApps()
        }

        // Note: Deep activities and dynamic app shortcuts are loaded strictly on-demand
        // when the user actually navigates into the Search screen, conserving tens of megabytes of RAM.

        NotificationIndicatorService.onNotificationsChangedListener = { packages ->
            if (settings.value.enableNotificationIndicators) {
                _notificationPackages.value = packages
            }
        }
        NotificationIndicatorService.updateSettings(settings.value)
        refreshNotifications()

        viewModelScope.launch {
            settings.collect { set ->
                NotificationIndicatorService.updateSettings(set)
                if (!set.enableNotificationIndicators) {
                    _notificationPackages.value = emptySet()
                } else {
                    refreshNotifications()
                }
            }
        }
    }

    private fun loadInitialAppCaches() {
        viewModelScope.launch {
            if (_rawInstalledApps.value.isEmpty()) {
                val cached = appScanManager.loadInitialCachedApps(_desaturatedKeys.value)
                if (cached.isNotEmpty()) {
                    _rawInstalledApps.value = cached
                }
            }
        }
    }

    /**
     * Lazily loads deep device activities on demand when Search is opened and App Activities filter is enabled.
     * Prevents loading into memory if App Activities section is filtered out by the user.
     */
    fun ensureActivitiesLoaded() {
        if (!settings.value.searchFilterShowAppActivities) {
            _allAppActivities.value = emptyList()
            hasLoadedActivities = false
            return
        }
        if (hasLoadedActivities && _allAppActivities.value.isNotEmpty()) return
        hasLoadedActivities = true
        viewModelScope.launch(Dispatchers.IO) {
            _allAppActivities.value = appScanManager.loadAllActivities()
        }
    }

    /**
     * Lazily loads all app shortcuts (dynamic and manifest) on demand when Search is opened and App Shortcuts filter is enabled.
     * Prevents loading into memory if App Shortcuts section is filtered out by the user.
     */
    fun ensureAppShortcutsLoaded() {
        if (!settings.value.searchFilterShowAppShortcuts) {
            _allAppShortcuts.value = emptyList()
            hasLoadedAppShortcuts = false
            return
        }
        if (hasLoadedAppShortcuts && _allAppShortcuts.value.isNotEmpty()) return
        hasLoadedAppShortcuts = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val shortcuts = AppShortcutHelper.getAllDynamicShortcuts(app)
                _allAppShortcuts.value = shortcuts
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Forces re-indexing of all app shortcuts when applications are installed, removed, or updated.
     */
    fun refreshAppShortcuts() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val shortcuts = AppShortcutHelper.getAllDynamicShortcuts(app)
                _allAppShortcuts.value = shortcuts
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Controls whether the OLED burn-in offset timer should tick.
     * Pausing the timer when the launcher activity is backgrounded saves CPU wakeups and avoids GC churn.
     */
    fun setBurnInPaused(paused: Boolean) {
        isBurnInPaused = paused
    }

    private fun startBurnInTimer() {
        viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                if (!isBurnInPaused) {
                    if (settings.value.isBurnInProtectionEnabled) {
                        _burnInStep.value = (_burnInStep.value + 1) % 4
                    }
                    // Automatically restore icon saturation when the 60-minute deterrent timer expires
                    if (_desaturatedKeys.value.isNotEmpty()) {
                        refreshDesaturation()
                    }
                }
            }
        }
    }

    /**
     * Unloads transient search data (deep device activities, dynamic shortcuts, search bitmap cache)
     * and clears the search query when the user exits the Search screen, reclaiming significant RAM
     * while on the Home screen and ensuring a clean search state.
     */
    fun onExitSearch() {
        _searchQuery.value = ""
        _allAppActivities.value = emptyList()
        _allAppShortcuts.value = emptyList()
        hasLoadedActivities = false
        hasLoadedAppShortcuts = false
        SearchScreenBitmapCache.clear()
    }

    private fun collectDockPackageNames(): Set<String> {
        return resolvedDockSlots.value.flatMap { slot ->
            when (slot) {
                is DockSlotContent.SingleShortcut -> listOfNotNull((slot.shortcut as? LauncherShortcut.App)?.packageName)
                is DockSlotContent.Folder -> slot.items.filterIsInstance<LauncherShortcut.App>().map { it.packageName }
                else -> emptyList()
            }
        }.toSet()
    }

    /**
     * Handles system memory trimming signals from the Android OS.
     * - When UI is hidden (TRIM_MEMORY_UI_HIDDEN) or under moderate background trim, releases search
     *   datasets, shortcut caches, and all non-dock app drawer bitmaps while retaining dock icons.
     * - Under severe/critical memory pressure (TRIM_MEMORY_RUNNING_CRITICAL / TRIM_MEMORY_COMPLETE),
     *   evicts all in-memory icon bitmaps to minimise anonymous RSS and bitmap footprint.
     */
    fun onTrimMemory(level: Int) {
        if (level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE
        ) {
            onExitSearch()
            AdaptiveIconCheckCache.clear()
            com.example.util.AppShortcutHelper.clearCache()
            com.example.util.PinnedShortcutHelper.clearIconCache()
            IconBitmapCache.clear()
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        ) {
            onExitSearch()
            AdaptiveIconCheckCache.clear()
            com.example.util.AppShortcutHelper.clearCache()
            com.example.util.PinnedShortcutHelper.clearIconCache()
            IconBitmapCache.evictExceptDock(collectDockPackageNames())
        }
    }

    fun refreshDesaturation() {
        viewModelScope.launch {
            val apps = _rawInstalledApps.value.ifEmpty { repository.getInstalledApps() }
            val webs = websiteShortcuts.value
            val pinned = pinnedShortcuts.value
            val desatSet = mutableSetOf<String>()

            for (app in apps) {
                if (repository.isItemDesaturated(app.packageName)) {
                    desatSet.add(app.packageName)
                }
            }
            for (web in webs) {
                val key = "web_${web.id}"
                if (repository.isItemDesaturated(key)) {
                    desatSet.add(key)
                }
            }
            for (p in pinned) {
                val key = "pinned_${p.id}"
                if (repository.isItemDesaturated(key)) {
                    desatSet.add(key)
                }
            }
            _desaturatedKeys.value = desatSet
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            refreshDesaturation()
            val apps = appScanManager.scanInstalledApps(_desaturatedKeys.value)
            _rawInstalledApps.value = apps
            if (hasLoadedActivities) {
                _allAppActivities.value = appScanManager.loadAllActivities()
            }
            if (hasLoadedAppShortcuts) {
                refreshAppShortcuts()
            }
        }
    }

    fun launchShortcut(context: Context, shortcut: LauncherShortcut) {
        viewModelScope.launch {
            launchController.launchShortcut(context, shortcut, settings.value)
            // Immediately recalculate visual deterrent saturation in memory so icons update in real-time
            refreshDesaturation()
        }
    }

    fun expandNotificationShade(context: Context) {
        launchController.expandNotificationShade(context)
    }

    // --- SEARCH ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- FOLDER & DOCK MANAGEMENT ---
    fun openFolder(folder: DockSlotContent.Folder) {
        _activeFolder.value = folder
    }

    fun closeFolder() {
        _activeFolder.value = null
    }

    fun createFolderInDockSlot(slotIndex: Int, folderName: String, initialShortcut: LauncherShortcut?) {
        viewModelScope.launch {
            dockManager.createFolderInDockSlot(slotIndex, folderName, initialShortcut)
        }
    }

    fun removeFolderItem(folderId: Long, shortcut: LauncherShortcut) {
        viewModelScope.launch {
            dockManager.removeFolderItem(folderId, shortcut)
        }
    }

    fun renameFolder(folderId: Long, newName: String) {
        viewModelScope.launch {
            dockManager.renameFolder(folderId, newName)
        }
    }

    fun reorderFolderItems(folderId: Long, newOrder: List<LauncherShortcut>) {
        viewModelScope.launch {
            dockManager.reorderFolderItems(folderId, newOrder)
        }
    }

    fun addShortcutToFolder(folderId: Long, shortcut: LauncherShortcut) {
        viewModelScope.launch {
            dockManager.addShortcutToFolder(folderId, shortcut)
        }
    }

    fun addShortcutsToFolder(folderId: Long, shortcuts: List<LauncherShortcut>) {
        viewModelScope.launch {
            for (shortcut in shortcuts) {
                dockManager.addShortcutToFolder(folderId, shortcut)
            }
        }
    }

    fun addItemToDock(slotIndex: Int, shortcut: LauncherShortcut) {
        viewModelScope.launch {
            dockManager.addItemToDock(slotIndex, shortcut, resolvedDockSlots.value)
        }
    }

    fun addShortcutToDock(shortcut: LauncherShortcut) {
        viewModelScope.launch {
            val slots = resolvedDockSlots.value
            val emptyIndex = slots.indexOfFirst { it is DockSlotContent.Empty }
            val targetIndex = if (emptyIndex >= 0) emptyIndex else 0
            addItemToDock(targetIndex, shortcut)
        }
    }

    fun removeDockSlot(slotIndex: Int) {
        viewModelScope.launch {
            dockManager.removeDockSlot(slotIndex)
        }
    }

    /**
     * User confirmed pre-populating standard default utilities in the Dock on first launch.
     */
    fun confirmPopulateDock() {
        _showDockSetupPrompt.value = false
        viewModelScope.launch {
            repository.seedDefaultDockSlotsIfEmpty(settings.value.dockSlotCount)
            repository.markDockPromptCompleted()
        }
    }

    /**
     * User chose to keep the Dock empty on first launch.
     */
    fun dismissDockSetup() {
        _showDockSetupPrompt.value = false
        viewModelScope.launch {
            repository.markDockPromptCompleted()
        }
    }

    /**
     * Checks and triggers the Dock pre-population dialogue after the tutorial has been skipped or completed.
     */
    fun checkDockSetupPromptAfterTutorial() {
        viewModelScope.launch {
            if (repository.shouldPromptDockPrePopulation()) {
                _showDockSetupPrompt.value = true
            }
        }
    }

    // --- PINNED SHORTCUTS MUTATIONS ---
    fun deletePinnedShortcut(id: Long) {
        viewModelScope.launch {
            repository.deletePinnedShortcut(id)
        }
    }

    fun setPinnedShortcutHidden(id: Long, isHidden: Boolean) {
        viewModelScope.launch {
            repository.setPinnedShortcutHidden(id, isHidden)
        }
    }

    fun setPinnedShortcutCategory(id: Long, categoryId: Long?) {
        viewModelScope.launch {
            repository.setPinnedShortcutCategory(id, categoryId)
        }
    }

    fun setPinnedShortcutFolder(id: Long, folderId: Long?) {
        viewModelScope.launch {
            repository.setPinnedShortcutFolder(id, folderId)
        }
    }

    fun updatePinnedShortcutLabel(id: Long, newLabel: String) {
        viewModelScope.launch {
            repository.updatePinnedShortcutLabel(id, newLabel)
        }
    }

    /**
     * Hides an individual dynamic or manifest app shortcut from context menus and search.
     */
    fun hideAppShortcut(packageName: String, shortcutId: String) {
        val compositeKey = "${packageName}_${shortcutId}"
        updateSettings { current ->
            current.copy(hiddenAppShortcutKeys = current.hiddenAppShortcutKeys + compositeKey)
        }
    }

    /**
     * Unhides a previously hidden dynamic or manifest app shortcut.
     */
    fun unhideAppShortcut(packageName: String, shortcutId: String) {
        val compositeKey = "${packageName}_${shortcutId}"
        updateSettings { current ->
            current.copy(hiddenAppShortcutKeys = current.hiddenAppShortcutKeys - compositeKey)
        }
    }

    /**
     * Resets all hidden app shortcuts for a specific package (unhides all of them)
     * and evicts cached shortcuts for that package so fresh shortcuts are queried.
     */
    fun resetAppShortcutsForPackage(packageName: String) {
        AppShortcutHelper.clearCacheForPackage(packageName)
        val prefix = "${packageName}_"
        updateSettings { current ->
            current.copy(
                hiddenAppShortcutKeys = current.hiddenAppShortcutKeys.filterNot {
                    it == packageName || it.startsWith(prefix)
                }.toSet()
            )
        }
    }

    /**
     * Resets all hidden app shortcuts across all packages (unhides all of them)
     * and clears the shortcut cache.
     */
    fun resetAllAppShortcuts() {
        AppShortcutHelper.clearCache()
        updateSettings { current ->
            current.copy(hiddenAppShortcutKeys = emptySet())
        }
    }

    /**
     * Deletes all pinned shortcuts belonging to an uninstalled package and evicts their icons.
     */
    fun deletePinnedShortcutsForPackage(packageName: String) {
        viewModelScope.launch {
            repository.deletePinnedShortcutsForPackage(packageName)
        }
    }

    // --- SETTINGS MUTATIONS ---
    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            val oldSettings = settings.value
            repository.updateSettings(transform)
            val newSettings = settings.value
            val iconAppearanceChanged = oldSettings.adaptiveIconShape != newSettings.adaptiveIconShape ||
                    oldSettings.enableAdaptiveIcons != newSettings.enableAdaptiveIcons ||
                    oldSettings.enableLegacyAdaptiveIcons != newSettings.enableLegacyAdaptiveIcons ||
                    oldSettings.enableThemedAdaptiveIcons != newSettings.enableThemedAdaptiveIcons ||
                    oldSettings.iconSaturationPercent != newSettings.iconSaturationPercent ||
                    oldSettings.iconHueShiftDegrees != newSettings.iconHueShiftDegrees ||
                    oldSettings.enableGlobalIconColorFilter != newSettings.enableGlobalIconColorFilter ||
                    oldSettings.themeColorHex != newSettings.themeColorHex

            if (iconAppearanceChanged) {
                IconBitmapCache.clear()
                AdaptiveIconCheckCache.clear()
                SearchScreenBitmapCache.clear()
                repository.clearDockIconCache()
                refreshInstalledApps()
            } else {
                refreshInstalledApps()
            }

            // Dynamically load or purge search datasets from heap memory when category filters are toggled
            if (!oldSettings.searchFilterShowAppActivities && newSettings.searchFilterShowAppActivities) {
                ensureActivitiesLoaded()
            } else if (oldSettings.searchFilterShowAppActivities && !newSettings.searchFilterShowAppActivities) {
                _allAppActivities.value = emptyList()
                hasLoadedActivities = false
            }

            if (!oldSettings.searchFilterShowAppShortcuts && newSettings.searchFilterShowAppShortcuts) {
                ensureAppShortcutsLoaded()
            } else if (oldSettings.searchFilterShowAppShortcuts && !newSettings.searchFilterShowAppShortcuts) {
                _allAppShortcuts.value = emptyList()
                hasLoadedAppShortcuts = false
                SearchScreenBitmapCache.clear()
            }
        }
    }

    fun refreshAllIcons() {
        viewModelScope.launch {
            repository.clearDockIconCache()
            refreshInstalledApps()
        }
    }

    fun updateThemeMode(mode: String) {
        updateSettings { it.copy(themeMode = mode) }
    }

    // --- CATEGORY MUTATIONS ---
    fun addCategory(name: String, assignTargetKey: String? = null) {
        viewModelScope.launch {
            val currentMaxOrder = categories.value.maxOfOrNull { it.displayOrder } ?: 0
            categoryManager.addCategory(name, currentMaxOrder, assignTargetKey)
        }
    }

    fun renameCategory(id: Long, newName: String) {
        viewModelScope.launch {
            categoryManager.renameCategory(id, newName)
        }
    }

    fun reorderCategories(orderedCategories: List<AppCategoryEntity>) {
        viewModelScope.launch {
            var uncategorisedOrder = settings.value.uncategorisedCategoryOrder
            val dbListToUpdate = mutableListOf<AppCategoryEntity>()
            orderedCategories.forEachIndexed { newIndex, cat ->
                if (cat.id == CategoryManager.UNCATEGORISED_CATEGORY_ID) {
                    uncategorisedOrder = newIndex
                } else {
                    dbListToUpdate.add(cat.copy(displayOrder = newIndex))
                }
            }
            updateSettings { it.copy(uncategorisedCategoryOrder = uncategorisedOrder) }
            repository.reorderCategories(dbListToUpdate)
        }
    }

    fun moveCategory(categoryId: Long, moveUpOrLeft: Boolean) {
        viewModelScope.launch {
            val currentList = categories.value
            val index = currentList.indexOfFirst { it.id == categoryId }
            if (index == -1) return@launch
            val targetIndex = if (moveUpOrLeft) index - 1 else index + 1
            if (targetIndex in currentList.indices) {
                val newList = currentList.toMutableList()
                val item = newList.removeAt(index)
                newList.add(targetIndex, item)
                
                var uncategorisedOrder = settings.value.uncategorisedCategoryOrder
                val dbListToUpdate = mutableListOf<AppCategoryEntity>()
                newList.forEachIndexed { newIndex, cat ->
                    if (cat.id == CategoryManager.UNCATEGORISED_CATEGORY_ID) {
                        uncategorisedOrder = newIndex
                    } else {
                        dbListToUpdate.add(cat.copy(displayOrder = newIndex))
                    }
                }
                updateSettings { it.copy(uncategorisedCategoryOrder = uncategorisedOrder) }
                repository.reorderCategories(dbListToUpdate)
            }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch {
            categoryManager.deleteCategory(id)
        }
    }

    fun setAppCategory(packageNameOrTargetKey: String, categoryId: Long?) {
        viewModelScope.launch {
            if (packageNameOrTargetKey.startsWith("pinned_")) {
                val pId = packageNameOrTargetKey.removePrefix("pinned_").toLongOrNull()
                if (pId != null) {
                    repository.setPinnedShortcutCategory(pId, categoryId)
                }
            } else if (packageNameOrTargetKey.startsWith("web_")) {
                val wId = packageNameOrTargetKey.removePrefix("web_").toLongOrNull()
                if (wId != null) {
                    categoryManager.setWebShortcutCategory(wId, categoryId)
                } else {
                    categoryManager.setAppCategory(packageNameOrTargetKey, categoryId)
                }
            } else {
                if (packageNameOrTargetKey.contains('/')) {
                    val pkg = packageNameOrTargetKey.substringBefore('/')
                    val currentMappings = categoryMappings.value
                    val legacyMapping = currentMappings.find { it.packageName == pkg }
                    if (legacyMapping != null) {
                        val mappedKeys = currentMappings.map { it.packageName }.toSet()
                        _rawInstalledApps.value
                            .filter { it.packageName == pkg && it.id != packageNameOrTargetKey && it.id !in mappedKeys }
                            .forEach { sibling ->
                                categoryManager.setAppCategory(sibling.id, legacyMapping.categoryId)
                            }
                        categoryManager.setAppCategory(pkg, null)
                    }
                }
                categoryManager.setAppCategory(packageNameOrTargetKey, categoryId)
            }
        }
    }

    fun setWebShortcutCategory(webId: Long, categoryId: Long?) {
        viewModelScope.launch {
            categoryManager.setWebShortcutCategory(webId, categoryId)
        }
    }

    fun setShortcutCategory(shortcut: LauncherShortcut, categoryId: Long?) {
        viewModelScope.launch {
            when (shortcut) {
                is LauncherShortcut.App -> setAppCategory(shortcut.id, categoryId)
                is LauncherShortcut.WebShortcut -> categoryManager.setWebShortcutCategory(shortcut.webId, categoryId)
                is LauncherShortcut.Pinned -> repository.setPinnedShortcutCategory(shortcut.pinnedId, categoryId)
            }
        }
    }

    // --- WEBSITE SHORTCUT MUTATIONS ---
    fun addWebsiteShortcut(title: String, url: String, colorHex: String, categoryId: Long? = null) {
        viewModelScope.launch {
            repository.addWebsiteShortcut(title, url, colorHex, categoryId)
        }
    }

    fun updateWebsiteShortcut(id: Long, title: String, url: String, colorHex: String, categoryId: Long? = null, updateCategory: Boolean = false) {
        viewModelScope.launch {
            repository.updateWebsiteShortcut(id, title, url, colorHex, categoryId, updateCategory)
        }
    }

    fun deleteWebsiteShortcut(id: Long) {
        viewModelScope.launch {
            repository.deleteWebsiteShortcut(id)
            updateSettings { current ->
                current.copy(hiddenWebShortcutIds = current.hiddenWebShortcutIds - id)
            }
        }
    }

    // --- HIDE / UNHIDE MUTATIONS ---
    fun hideApp(packageNameOrKey: String) {
        updateSettings { current ->
            current.copy(hiddenAppPackages = current.hiddenAppPackages + packageNameOrKey)
        }
    }

    fun unhideApp(packageNameOrKey: String) {
        val pkg = packageNameOrKey.substringBefore('/')
        val siblings = if (packageNameOrKey.contains('/')) {
            _rawInstalledApps.value
                .filter { it.packageName == pkg && it.id != packageNameOrKey }
                .map { it.id }
        } else {
            emptyList()
        }
        updateSettings { current ->
            val updated = current.hiddenAppPackages.toMutableSet()
            updated.remove(packageNameOrKey)
            if (packageNameOrKey.contains('/')) {
                if (updated.remove(pkg)) {
                    updated.addAll(siblings)
                }
            } else {
                updated.removeAll { it.startsWith("$pkg/") }
            }
            current.copy(hiddenAppPackages = updated)
        }
    }

    fun hideWebShortcut(webId: Long) {
        updateSettings { current ->
            current.copy(hiddenWebShortcutIds = current.hiddenWebShortcutIds + webId)
        }
    }

    fun unhideWebShortcut(webId: Long) {
        updateSettings { current ->
            current.copy(hiddenWebShortcutIds = current.hiddenWebShortcutIds - webId)
        }
    }

    fun toggleIgnoreNotificationPackage(packageName: String) {
        updateSettings { current ->
            val list = current.ignoredNotificationPackages
            val updated = if (list.contains(packageName)) {
                list - packageName
            } else {
                list + packageName
            }
            current.copy(ignoredNotificationPackages = updated)
        }
    }

    fun toggleIgnoreNotificationPackage(packageName: String, ignore: Boolean) {
        updateSettings { current ->
            val list = current.ignoredNotificationPackages
            val updated = if (ignore) {
                if (list.contains(packageName)) list else list + packageName
            } else {
                list - packageName
            }
            current.copy(ignoredNotificationPackages = updated)
        }
    }

    fun setAllNotificationPackagesIgnored(ignoreAll: Boolean) {
        updateSettings { current ->
            val updated = if (ignoreAll) {
                installedApps.value.map { it.packageName }
            } else {
                emptyList()
            }
            current.copy(ignoredNotificationPackages = updated)
        }
    }

    // --- BACKUP & RESTORE ---
    fun exportBackupJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportFullBackupJson()
            onResult(json)
        }
    }

    fun importBackupJson(jsonString: String, onResult: (Boolean) -> Unit) {
        importBackupJsonWithResult(jsonString) { result ->
            onResult(result != null)
        }
    }

    fun importBackupJsonWithResult(
        jsonString: String,
        onResult: (com.example.data.repository.BackupRestoreResult?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val result = repository.importFullBackupJson(jsonString)
                _searchHistory.value = repository.getSearchHistory()
                refreshInstalledApps()
                onResult(result)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(null)
            }
        }
    }

    // --- APP RENAMING MUTATIONS ---
    fun renameApp(packageNameOrKey: String, newName: String) {
        val originalLabel = _rawInstalledApps.value
            .find { it.id == packageNameOrKey || it.packageName == packageNameOrKey }
            ?.originalLabel
        updateSettings { current ->
            val migrated = if (packageNameOrKey.contains('/')) {
                val pkg = packageNameOrKey.substringBefore('/')
                val legacyLabel = current.customAppLabels[pkg]
                if (legacyLabel != null) {
                    val updated = current.customAppLabels.toMutableMap()
                    updated.remove(pkg)
                    _rawInstalledApps.value
                        .filter { it.packageName == pkg && it.id != packageNameOrKey && !updated.containsKey(it.id) }
                        .forEach { sibling ->
                            updated[sibling.id] = legacyLabel
                        }
                    current.copy(customAppLabels = updated)
                } else current
            } else current

            migrated.withCustomAppLabel(
                packageName = packageNameOrKey,
                customLabel = newName,
                originalLabel = originalLabel
            )
        }
    }

    fun resetAppName(packageNameOrKey: String) {
        updateSettings { current ->
            val migrated = if (packageNameOrKey.contains('/')) {
                val pkg = packageNameOrKey.substringBefore('/')
                val legacyLabel = current.customAppLabels[pkg]
                if (legacyLabel != null) {
                    val updated = current.customAppLabels.toMutableMap()
                    updated.remove(pkg)
                    _rawInstalledApps.value
                        .filter { it.packageName == pkg && it.id != packageNameOrKey && !updated.containsKey(it.id) }
                        .forEach { sibling ->
                            updated[sibling.id] = legacyLabel
                        }
                    current.copy(customAppLabels = updated)
                } else current
            } else {
                val updated = current.customAppLabels.toMutableMap()
                updated.keys.removeAll { it.startsWith("$packageNameOrKey/") }
                current.copy(customAppLabels = updated)
            }

            migrated.withCustomAppLabel(
                packageName = packageNameOrKey,
                customLabel = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        NotificationIndicatorService.onNotificationsChangedListener = null
    }
}

/**
 * Applies user-customised application names to raw system app entries while preserving
 * each entry's [LauncherShortcut.App.originalLabel] for reset and dual-name search indexing.
 */
fun applyCustomAppLabels(
    apps: List<LauncherShortcut.App>,
    customAppLabels: Map<String, String>
): List<LauncherShortcut.App> {
    if (apps.isEmpty()) return emptyList()
    return apps.map { app ->
        val rawOriginal = app.originalLabel.ifBlank { app.label }
        val custom = (customAppLabels[app.id] ?: customAppLabels[app.packageName])
            ?.trim()?.takeIf { it.isNotBlank() }
        val effectiveLabel = custom ?: rawOriginal
        app.copy(
            label = effectiveLabel,
            originalLabel = rawOriginal
        )
    }.sortedBy { it.label.lowercase() }
}
