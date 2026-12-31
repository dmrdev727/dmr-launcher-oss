package com.example.ui.screens

import android.annotation.SuppressLint
import android.appwidget.AppWidgetHost
import androidx.core.graphics.ColorUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import com.example.ui.components.accessibleFocusBorder
import com.example.util.NavigationKeyHelper
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AppCategoryEntity
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.DockBar
import com.example.ui.screens.home.HomeDialogsHost
import com.example.ui.screens.home.HomeWidgetLayer
import com.example.ui.screens.home.WallpaperBackground
import com.example.ui.screens.home.homeEmptySpaceLongPress
import com.example.ui.screens.home.homeScreenGestureDetector
import com.example.ui.screens.home.rememberHomeWidgetController
import com.example.ui.theme.parseHexColor

/**
 * DMR Launcher Home Screen:
 * - High-level coordinator holding layout scaffolding, gesture detectors, wallpaper, widgets, and dock.
 * - Swipe Down anywhere on screen -> Open Notification Shade
 * - Swipe Up anywhere on screen -> Open App Drawer
 * - Long press anywhere on home screen -> Open Wallpaper / Launcher settings
 * - Long press Dock icons/folders -> Context menu with folder management, app info, shortcuts, removal
 * - Navigation-bar anchored Dock Bar
 */
@OptIn(ExperimentalFoundationApi::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun HomeScreen(
    settings: LauncherSettings,
    burnInOffset: Offset,
    dockSlots: List<DockSlotContent>,
    installedApps: List<LauncherShortcut.App>,
    allShortcuts: List<LauncherShortcut> = emptyList(),
    categories: List<AppCategoryEntity>,
    activeFolder: DockSlotContent.Folder?,
    notificationPackages: Set<String> = emptySet(),
    dismissOverlaysTrigger: Long = 0L,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onOpenFolder: (DockSlotContent.Folder) -> Unit,
    onCloseFolder: () -> Unit,
    onRemoveFolderItem: (folderId: Long, shortcut: LauncherShortcut) -> Unit,
    onRemoveDockSlot: (slotIndex: Int) -> Unit,
    onAddToDockSlot: (slotIndex: Int, shortcut: LauncherShortcut) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgetConfiguration: () -> Unit = {},
    onOpenWallpaper: () -> Unit,
    onOpenSearch: () -> Unit,
    appWidgetHost: AppWidgetHost? = null,
    onUpdateSettings: (((LauncherSettings) -> LauncherSettings) -> Unit)? = null,
    onCreateFolderInDock: ((slotIndex: Int, folderName: String, initialShortcut: LauncherShortcut?) -> Unit)? = null,
    onAddShortcutToFolder: ((folderId: Long, shortcut: LauncherShortcut) -> Unit)? = null,
    onAddShortcutsToFolder: ((folderId: Long, shortcuts: List<LauncherShortcut>) -> Unit)? = null,
    onRenameFolder: ((folderId: Long, newName: String) -> Unit)? = null,
    onReorderFolderItems: ((folderId: Long, newOrder: List<LauncherShortcut>) -> Unit)? = null,
    onRenamePinnedShortcut: ((pinnedId: Long, newName: String) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null,
    showDockSetupPrompt: Boolean = false,
    onConfirmPopulateDock: () -> Unit = {},
    onDismissDockSetup: () -> Unit = {},
    onOverlayVisibilityChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val firstSlotFocusRequester = remember { FocusRequester() }
    val drawerBtnFocusRequester = remember { FocusRequester() }
    val searchBtnFocusRequester = remember { FocusRequester() }
    var bottomRowFocusHandler by remember { mutableStateOf<((leftSide: Boolean) -> Boolean)?>(null) }

    val clearFocusAndHideKeyboard = {
        try {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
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
    val effectiveUseSystemWp = settings.effectiveUseSystemWallpaper(isEffectiveDark)
    val effectiveWpHex = settings.effectiveWallpaperColorHex(isEffectiveDark)
    val effectiveThemeHex = settings.effectiveThemeColorHex(isEffectiveDark)
    val effectiveGradientTint = settings.effectiveEnableWallpaperGradientTint(isEffectiveDark)
    val effectiveGradientTintHex = settings.effectiveWallpaperGradientTintColorHex(isEffectiveDark)

    // Wallpaper background color
    val themeBg = MaterialTheme.colorScheme.background
    val backgroundColor = remember(effectiveWpHex, effectiveUseSystemWp, themeBg) {
        if (effectiveUseSystemWp) {
            Color.Transparent
        } else {
            parseHexColor(effectiveWpHex, themeBg)
        }
    }

    val isHomeWallpaperLight = remember(effectiveWpHex, effectiveUseSystemWp, isEffectiveDark) {
        if (!effectiveUseSystemWp) {
            val colorInt = try {
                android.graphics.Color.parseColor(effectiveWpHex)
            } catch (_: Exception) {
                if (isEffectiveDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
            ColorUtils.calculateLuminance(colorInt) > 0.5
        } else {
            !isEffectiveDark
        }
    }

    val dockLabelColor = remember(settings.homeStatusBarMode, isHomeWallpaperLight) {
        when (settings.homeStatusBarMode.uppercase()) {
            "LIGHT" -> Color.White
            "DARK" -> Color.Black
            else -> if (isHomeWallpaperLight) Color.Black else Color.White
        }
    }

    val dockAlignment = Alignment.BottomCenter

    // Overlay and Dialog States
    var showHomeScreenContextMenu by remember { mutableStateOf(false) }
    var selectedDockSlotIndex by remember { mutableStateOf<Int?>(null) }
    var selectedDockContent by remember { mutableStateOf<DockSlotContent?>(null) }

    var homeBoxCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var widgetLayerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var dockAreaCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var widgetBoundsInHome by remember { mutableStateOf<Rect?>(null) }
    var dockBoundsInHome by remember { mutableStateOf<Rect?>(null) }
    val folderAnchorBoundsById = remember { mutableStateMapOf<Long, Rect>() }

    fun refreshWidgetBounds() {
        val h = homeBoxCoords
        val w = widgetLayerCoords
        widgetBoundsInHome = if (h != null && w != null && h.isAttached && w.isAttached) {
            try {
                h.localBoundingBoxOf(w, clipBounds = false)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    fun refreshDockBounds() {
        val h = homeBoxCoords
        val d = dockAreaCoords
        dockBoundsInHome = if (h != null && d != null && h.isAttached && d.isAttached) {
            try {
                h.localBoundingBoxOf(d, clipBounds = false).takeIf { !it.isEmpty }
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    var showFolderCreationSlot by remember { mutableStateOf<Int?>(null) }
    var showFolderCreationInitialShortcut by remember { mutableStateOf<LauncherShortcut?>(null) }
    var showFolderRenameTarget by remember { mutableStateOf<DockSlotContent.Folder?>(null) }
    var showPinnedShortcutRenameTarget by remember { mutableStateOf<LauncherShortcut.Pinned?>(null) }
    var rearrangeTargetFolder by remember { mutableStateOf<DockSlotContent.Folder?>(null) }
    var confirmRemovalSlotIndex by remember { mutableStateOf<Int?>(null) }
    var confirmRemovalItemName by remember { mutableStateOf<String?>(null) }
    var activeFolderForAdding by remember { mutableStateOf<DockSlotContent.Folder?>(null) }
    var pendingCreatedFolderSlot by remember { mutableStateOf<Int?>(null) }
    var showFullListPickerIndex by remember { mutableStateOf<Int?>(null) }

    var isWidgetLongPressActive by remember { mutableStateOf(false) }
    val currentShowHomeScreenContextMenu by rememberUpdatedState(showHomeScreenContextMenu)
    val currentIsWidgetLongPressActive by rememberUpdatedState(isWidgetLongPressActive)

    var widgetRefreshEpoch by remember { mutableStateOf(0) }
    var hasCompletedInitialHomeResume by remember { mutableStateOf(false) }

    val widgetController = rememberHomeWidgetController(
        settings = settings,
        onUpdateSettings = onUpdateSettings,
        onWidgetConfigured = {
            widgetRefreshEpoch++
            try {
                appWidgetHost?.startListening()
            } catch (_: Exception) {}
        },
        externalAppWidgetHost = appWidgetHost
    )
    val resolvedAppWidgetHost = widgetController.appWidgetHost

    fun dismissAllOverlays() {
        clearFocusAndHideKeyboard()
        isWidgetLongPressActive = false
        showHomeScreenContextMenu = false
        selectedDockSlotIndex = null
        selectedDockContent = null
        activeFolderForAdding = null
        pendingCreatedFolderSlot = null
        showFolderCreationSlot = null
        showFolderCreationInitialShortcut = null
        showFolderRenameTarget = null
        showPinnedShortcutRenameTarget = null
        rearrangeTargetFolder = null
        confirmRemovalSlotIndex = null
        confirmRemovalItemName = null
        showFullListPickerIndex = null
    }

    LaunchedEffect(pendingCreatedFolderSlot, dockSlots) {
        val targetSlot = pendingCreatedFolderSlot ?: return@LaunchedEffect
        val createdFolder = dockSlots.getOrNull(targetSlot) as? DockSlotContent.Folder
        if (createdFolder != null) {
            activeFolderForAdding = createdFolder
            pendingCreatedFolderSlot = null
        }
    }

    LaunchedEffect(dismissOverlaysTrigger) {
        if (dismissOverlaysTrigger > 0L) {
            dismissAllOverlays()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasCompletedInitialHomeResume) {
                    widgetRefreshEpoch++
                    try {
                        resolvedAppWidgetHost.startListening()
                    } catch (_: Exception) {}
                } else {
                    hasCompletedInitialHomeResume = true
                }
            }
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_RESUME) {
                isWidgetLongPressActive = false
                if (event != Lifecycle.Event.ON_RESUME) {
                    hasCompletedInitialHomeResume = true
                    dismissAllOverlays()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val hasAnyOverlayOpen = showHomeScreenContextMenu ||
        selectedDockSlotIndex != null ||
        selectedDockContent != null ||
        activeFolderForAdding != null ||
        showFolderCreationSlot != null ||
        showFolderRenameTarget != null ||
        showPinnedShortcutRenameTarget != null ||
        rearrangeTargetFolder != null ||
        confirmRemovalSlotIndex != null ||
        showFullListPickerIndex != null

    val currentOnOverlayVisibilityChanged by rememberUpdatedState(onOverlayVisibilityChanged)
    val isAnyHomeOverlayVisible = hasAnyOverlayOpen || showDockSetupPrompt || activeFolder != null
    LaunchedEffect(isAnyHomeOverlayVisible) {
        currentOnOverlayVisibilityChanged(isAnyHomeOverlayVisible)
    }
    DisposableEffect(Unit) {
        onDispose {
            currentOnOverlayVisibilityChanged(false)
        }
    }

    // Intercept Back press to close open overlay menus or Dock Folder
    BackHandler(enabled = hasAnyOverlayOpen || activeFolder != null) {
        if (hasAnyOverlayOpen) {
            dismissAllOverlays()
        } else if (activeFolder != null) {
            onCloseFolder()
        }
    }

    Box(
        modifier = Modifier
            .testTag("home_screen")
            .fillMaxSize()
            .background(backgroundColor)
            .onGloballyPositioned { coords ->
                homeBoxCoords = coords
                refreshWidgetBounds()
                refreshDockBounds()
            }
            .homeScreenGestureDetector(
                enableSwipeToSearch = settings.enableSwipeToSearch,
                isWidgetLongPressActive = currentIsWidgetLongPressActive,
                isContextMenuActive = currentShowHomeScreenContextMenu,
                disableSwipesInWidgetBounds = settings.effectiveDisableLauncherSwipesOnWidgets,
                widgetBounds = widgetBoundsInHome,
                onSwipeUp = onSwipeUp,
                onSwipeDown = onSwipeDown,
                onOpenSearch = onOpenSearch
            )
            .homeEmptySpaceLongPress(
                widgetBounds = widgetBoundsInHome,
                dockBounds = dockBoundsInHome,
                isContextMenuActive = currentShowHomeScreenContextMenu,
                onLongPress = {
                    if (!showHomeScreenContextMenu && selectedDockSlotIndex == null) {
                        selectedDockSlotIndex = null
                        selectedDockContent = null
                        showHomeScreenContextMenu = true
                    }
                }
            )
            .onKeyEvent { event ->
                if (NavigationKeyHelper.isDirectionUp(event) ||
                    NavigationKeyHelper.isDirectionDown(event) ||
                    NavigationKeyHelper.isDirectionLeft(event) ||
                    NavigationKeyHelper.isDirectionRight(event)
                ) {
                    try {
                        firstSlotFocusRequester.requestFocus()
                        true
                    } catch (_: Throwable) {
                        false
                    }
                } else {
                    false
                }
            }
    ) {
        // --- 1. WALLPAPER BACKGROUND ---
        WallpaperBackground(
            effectiveUseSystemWp = effectiveUseSystemWp,
            effectiveGradientTint = effectiveGradientTint,
            effectiveGradientTintHex = effectiveGradientTintHex,
            effectiveThemeHex = effectiveThemeHex
        )

        // --- 2. SYSTEM WIDGET DISPLAY ---
        HomeWidgetLayer(
            settings = settings,
            appWidgetHost = resolvedAppWidgetHost,
            burnInOffset = burnInOffset,
            refreshTrigger = widgetRefreshEpoch,
            onWidgetCoordinatesChanged = { coords ->
                widgetLayerCoords = coords
                refreshWidgetBounds()
            },
            onLongClickWidget = {
                selectedDockSlotIndex = null
                selectedDockContent = null
                showHomeScreenContextMenu = true
                isWidgetLongPressActive = true
            },
            onLongPressReleased = {
                isWidgetLongPressActive = false
            },
            onSwipeUp = onSwipeUp,
            onSwipeDown = onSwipeDown,
            onCancelLongPress = {
                showHomeScreenContextMenu = false
                isWidgetLongPressActive = false
            }
        )

        // --- 3. DOCK BAR & QUICK NAVIGATION BUTTONS ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .graphicsLayer {
                    translationX = burnInOffset.x
                    translationY = burnInOffset.y
                },
            contentAlignment = dockAlignment
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.onGloballyPositioned { coords ->
                    dockAreaCoords = coords
                    refreshDockBounds()
                }
            ) {
                val areDockButtonsEnabled = settings.homeDockButtonsMode.uppercase() != "DISABLED"
                val showDrawerBtn = areDockButtonsEnabled && (settings.homeDockButtonsMode.equals("DRAWER_ONLY", ignoreCase = true) ||
                        settings.homeDockButtonsMode.equals("BOTH", ignoreCase = true))
                val showSearchBtn = areDockButtonsEnabled && (settings.homeDockButtonsMode.equals("SEARCH_ONLY", ignoreCase = true) ||
                        settings.homeDockButtonsMode.equals("BOTH", ignoreCase = true))

                DockBar(
                    dockSlots = dockSlots,
                    settings = settings,
                    notificationPackages = notificationPackages,
                    showAppNames = settings.showHomeAppNames,
                    dockLabelColor = dockLabelColor,
                    opacity = settings.dockWidgetOpacity,
                    bottomPaddingDp = if (areDockButtonsEnabled) 0 else settings.dockBottomPaddingDp,
                    includeNavigationBarPadding = !areDockButtonsEnabled,
                    onRegisterBottomRowFocusHandler = { handler ->
                        bottomRowFocusHandler = handler
                    },
                    onNavigateDownFromBottomRow = { colIndex, totalCols ->
                        if (areDockButtonsEnabled) {
                            when {
                                showDrawerBtn && showSearchBtn -> {
                                    // Highlight the closest navigation button: left half targets Drawer, right half targets Search
                                    if (colIndex < totalCols / 2.0f) {
                                        try { drawerBtnFocusRequester.requestFocus(); true } catch (_: Throwable) { false }
                                    } else {
                                        try { searchBtnFocusRequester.requestFocus(); true } catch (_: Throwable) { false }
                                    }
                                }
                                showDrawerBtn -> {
                                    try { drawerBtnFocusRequester.requestFocus(); true } catch (_: Throwable) { false }
                                }
                                showSearchBtn -> {
                                    try { searchBtnFocusRequester.requestFocus(); true } catch (_: Throwable) { false }
                                }
                                else -> false
                            }
                        } else false
                    },
                    onFolderBoundsChanged = { folderId, bounds ->
                        if (bounds != null) {
                            folderAnchorBoundsById[folderId] = bounds
                        } else {
                            folderAnchorBoundsById.remove(folderId)
                        }
                    },
                    onShortcutClick = onShortcutClick,
                    onFolderClick = onOpenFolder,
                    onSlotLongClick = { index, content ->
                        selectedDockSlotIndex = index
                        selectedDockContent = content
                        showHomeScreenContextMenu = true
                    },
                    onEmptySlotClick = { index ->
                        showFullListPickerIndex = index
                    },
                    onOpenAppDrawer = onSwipeUp,
                    firstSlotFocusRequester = firstSlotFocusRequester
                )

                // Optional Navigation Buttons Under Dock (App Drawer and/or Search)
                if (areDockButtonsEnabled) {
                    val drawerInteractionSource = remember { MutableInteractionSource() }
                    val searchInteractionSource = remember { MutableInteractionSource() }
                    val isDrawerFocused by drawerInteractionSource.collectIsFocusedAsState()
                    val isSearchFocused by searchInteractionSource.collectIsFocusedAsState()

                    val drawerKeyModifier = Modifier.onPreviewKeyEvent { event ->
                        when {
                            NavigationKeyHelper.isDirectionDown(event) -> {
                                // Navigating down from navigation buttons opens the App Drawer
                                onSwipeUp()
                                true
                            }
                            NavigationKeyHelper.isDirectionUp(event) -> {
                                // Navigating up returns to the bottom row of the dock (left side)
                                val handled = bottomRowFocusHandler?.invoke(true) ?: false
                                if (!handled) {
                                    try { firstSlotFocusRequester.requestFocus(); true } catch (_: Throwable) { false }
                                } else {
                                    true
                                }
                            }
                            NavigationKeyHelper.isDirectionRight(event) && showSearchBtn -> {
                                // Navigate horizontally between buttons
                                try { searchBtnFocusRequester.requestFocus(); true } catch (_: Throwable) { false }
                            }
                            NavigationKeyHelper.isDirectionLeft(event) -> {
                                true // boundary lock
                            }
                            NavigationKeyHelper.isSelectAction(event) -> {
                                onSwipeUp()
                                true
                            }
                            else -> false
                        }
                    }

                    val searchKeyModifier = Modifier.onPreviewKeyEvent { event ->
                        when {
                            NavigationKeyHelper.isDirectionDown(event) -> {
                                // Navigating down from navigation buttons opens the App Drawer
                                onSwipeUp()
                                true
                            }
                            NavigationKeyHelper.isDirectionUp(event) -> {
                                // Navigating up returns to the bottom row of the dock (right side)
                                val handled = bottomRowFocusHandler?.invoke(false) ?: false
                                if (!handled) {
                                    try { firstSlotFocusRequester.requestFocus(); true } catch (_: Throwable) { false }
                                } else {
                                    true
                                }
                            }
                            NavigationKeyHelper.isDirectionLeft(event) && showDrawerBtn -> {
                                // Navigate horizontally between buttons
                                try { drawerBtnFocusRequester.requestFocus(); true } catch (_: Throwable) { false }
                            }
                            NavigationKeyHelper.isDirectionRight(event) -> {
                                true // boundary lock
                            }
                            NavigationKeyHelper.isSelectAction(event) -> {
                                onOpenSearch()
                                true
                            }
                            else -> false
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = (settings.dockBottomPaddingDp.coerceAtLeast(6)).dp)
                    ) {
                        val pillShape = LauncherUiShapes.getPillShape(settings.uiStyle)
                        if (showDrawerBtn) {
                            Surface(
                                shape = pillShape,
                                color = if (isDrawerFocused) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                tonalElevation = if (isDrawerFocused) 6.dp else 3.dp,
                                modifier = Modifier
                                    .focusRequester(drawerBtnFocusRequester)
                                    .then(drawerKeyModifier)
                                    .accessibleFocusBorder(shape = pillShape, isFocused = isDrawerFocused)
                                    .clip(pillShape)
                                    .clickable(
                                        interactionSource = drawerInteractionSource,
                                        indication = null
                                    ) { onSwipeUp() }
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_drawer_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Apps,
                                        contentDescription = stringResource(R.string.home_dock_button_drawer),
                                        tint = if (isDrawerFocused) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.home_dock_button_drawer),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isDrawerFocused) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (showSearchBtn) {
                            Surface(
                                shape = pillShape,
                                color = if (isSearchFocused) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                tonalElevation = if (isSearchFocused) 6.dp else 3.dp,
                                modifier = Modifier
                                    .focusRequester(searchBtnFocusRequester)
                                    .then(searchKeyModifier)
                                    .accessibleFocusBorder(shape = pillShape, isFocused = isSearchFocused)
                                    .clip(pillShape)
                                    .clickable(
                                        interactionSource = searchInteractionSource,
                                        indication = null
                                    ) { onOpenSearch() }
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_search_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = stringResource(R.string.home_dock_button_search),
                                        tint = if (isSearchFocused) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.home_dock_button_search),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSearchFocused) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 4. MODAL DIALOGS HOST ---
        HomeDialogsHost(
            settings = settings,
            installedApps = installedApps,
            allShortcuts = allShortcuts,
            notificationPackages = notificationPackages,
            activeFolder = activeFolder,
            activeFolderAnchorBounds = activeFolder?.let { folderAnchorBoundsById[it.folderId] },
            showHomeScreenContextMenu = showHomeScreenContextMenu,
            selectedDockSlotIndex = selectedDockSlotIndex,
            selectedDockContent = selectedDockContent,
            confirmRemovalSlotIndex = confirmRemovalSlotIndex,
            confirmRemovalItemName = confirmRemovalItemName,
            showFolderRenameTarget = showFolderRenameTarget,
            showPinnedShortcutRenameTarget = showPinnedShortcutRenameTarget,
            showFolderCreationSlot = showFolderCreationSlot,
            folderCreationInitialShortcut = showFolderCreationInitialShortcut,
            activeFolderForAdding = activeFolderForAdding,
            showFullListPickerIndex = showFullListPickerIndex,
            rearrangeTargetFolder = rearrangeTargetFolder,
            onDismissContextMenu = {
                showHomeScreenContextMenu = false
                selectedDockSlotIndex = null
                selectedDockContent = null
            },
            onOpenFolder = onOpenFolder,
            onCloseFolder = onCloseFolder,
            onRenameFolderRequest = { folder -> showFolderRenameTarget = folder },
            onRenamePinnedShortcutRequest = { sc -> showPinnedShortcutRenameTarget = sc },
            onAddAppsToFolderRequest = { folder -> activeFolderForAdding = folder },
            onRearrangeFolderRequest = { folder -> rearrangeTargetFolder = folder },
            onConfirmDockRemovalRequest = { slotIdx, itemName ->
                confirmRemovalSlotIndex = slotIdx
                confirmRemovalItemName = itemName
            },
            onCreateFolderAtSlotRequest = { slotIdx ->
                showFolderCreationInitialShortcut =
                    (selectedDockContent as? DockSlotContent.SingleShortcut)?.shortcut
                        ?: (dockSlots.getOrNull(slotIdx) as? DockSlotContent.SingleShortcut)?.shortcut
                showFolderCreationSlot = slotIdx
            },
            onAddShortcutToSlotRequest = { slotIdx -> showFullListPickerIndex = slotIdx },
            onShortcutClick = onShortcutClick,
            onOpenSettings = onOpenSettings,
            onOpenWidgetConfiguration = onOpenWidgetConfiguration,
            onOpenWallpaper = onOpenWallpaper,
            onDismissConfirmRemoval = {
                confirmRemovalSlotIndex = null
                confirmRemovalItemName = null
            },
            onConfirmRemoveDockSlot = { idx -> onRemoveDockSlot(idx) },
            onDismissFolderRename = {
                clearFocusAndHideKeyboard()
                showFolderRenameTarget = null
            },
            onRenameFolder = { folderId, newName ->
                clearFocusAndHideKeyboard()
                onRenameFolder?.invoke(folderId, newName)
            },
            onDismissPinnedShortcutRename = {
                clearFocusAndHideKeyboard()
                showPinnedShortcutRenameTarget = null
            },
            onRenamePinnedShortcut = { pinnedId, newName ->
                clearFocusAndHideKeyboard()
                onRenamePinnedShortcut?.invoke(pinnedId, newName)
            },
            onHideAppShortcut = onHideAppShortcut,
            onResetAppShortcuts = onResetAppShortcuts,
            onDismissFolderCreation = {
                clearFocusAndHideKeyboard()
                showFolderCreationSlot = null
                showFolderCreationInitialShortcut = null
            },
            onCreateFolderInDock = { idx, name, sc ->
                clearFocusAndHideKeyboard()
                pendingCreatedFolderSlot = idx
                onCreateFolderInDock?.invoke(idx, name, sc)
            },
            onDismissAddAppsToFolder = { activeFolderForAdding = null },
            onAddShortcutsToFolder = { folderId, shortcuts ->
                if (onAddShortcutsToFolder != null) {
                    onAddShortcutsToFolder(folderId, shortcuts)
                } else {
                    shortcuts.forEach { onAddShortcutToFolder?.invoke(folderId, it) }
                }
            },
            onDismissFullListPicker = {
                clearFocusAndHideKeyboard()
                showFullListPickerIndex = null
            },
            onAddToDockSlot = { idx, shortcut ->
                clearFocusAndHideKeyboard()
                onAddToDockSlot(idx, shortcut)
            },
            onRemoveFolderItem = onRemoveFolderItem,
            onReorderFolderItems = { folderId, newOrder ->
                onReorderFolderItems?.invoke(folderId, newOrder)
            },
            onDismissRearrangeFolder = { rearrangeTargetFolder = null },
            showDockSetupPrompt = showDockSetupPrompt,
            onConfirmPopulateDock = onConfirmPopulateDock,
            onDismissDockSetup = onDismissDockSetup
        )
    }
}
