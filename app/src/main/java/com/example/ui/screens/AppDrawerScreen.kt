package com.example.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.example.ui.components.accessibleFocusBorder
import com.example.util.NavigationKeyHelper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.ContextMenuOverlay
import com.example.ui.components.prewarmAppIconBitmaps
import com.example.ui.screens.drawer.AppDrawerGridPage
import com.example.ui.screens.drawer.AppDrawerHeaderBar
import com.example.ui.screens.drawer.AppDrawerOverlays
import com.example.ui.screens.drawer.AppDrawerPageIndicatorHorizontal
import com.example.ui.screens.drawer.AppDrawerPageIndicatorVertical
import com.example.ui.screens.drawer.AppDrawerPagerContent
import com.example.ui.screens.drawer.AssignAppsDialog
import com.example.ui.screens.drawer.CategoryTabMenuDialog
import com.example.ui.screens.drawer.DrawerBlankSpaceMenuDialog
import com.example.ui.screens.drawer.DrawerPage
import com.example.ui.screens.drawer.EditWebsiteShortcutDialog
import com.example.ui.screens.drawer.ListAppDrawerCategoryView
import com.example.ui.screens.drawer.RenameCategoryDialog
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * DMR Launcher App Drawer Screen:
 * - Fixed grid layout filling the screen without vertical scrolling (or alphabetical list layout)
 * - Swipable Horizontal / Vertical Pages in alphabetical order
 * - Uncategorised apps start on first page(s), followed by separate pages for each category
 * - Grid size follows App Drawer Rows & Columns from LauncherSettings
 * - Swiping down anywhere returns to Home Screen
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    settings: LauncherSettings,
    allShortcuts: List<LauncherShortcut>,
    categories: List<AppCategoryEntity>,
    notificationPackages: Set<String> = emptySet(),
    onSwipeDown: () -> Unit,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onSetCategory: (packageName: String, categoryId: Long?) -> Unit,
    onAddCategory: ((name: String, assignPackageName: String?) -> Unit)? = null,
    onRenameCategory: ((categoryId: Long, newName: String) -> Unit)? = null,
    onMoveCategory: ((categoryId: Long, moveLeft: Boolean) -> Unit)? = null,
    onDeleteCategory: ((categoryId: Long) -> Unit)? = null,
    onUpgradeSub: () -> Unit = {},
    onStartDragToDock: ((LauncherShortcut) -> Unit)? = null,
    onHideApp: ((packageName: String) -> Unit)? = null,
    onHideWebShortcut: ((webId: Long) -> Unit)? = null,
    onHidePinnedShortcut: ((pinnedId: Long) -> Unit)? = null,
    onUpdateWebsiteShortcut: ((id: Long, title: String, url: String, colorHex: String) -> Unit)? = null,
    onDeleteWebsiteShortcut: ((id: Long) -> Unit)? = null,
    onDeletePinnedShortcut: ((id: Long) -> Unit)? = null,
    onRenamePinnedShortcut: ((pinnedId: Long, newName: String) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null,
    onToggleIgnoreNotificationPackage: ((packageName: String) -> Unit)? = null,
    onRenameApp: ((packageName: String, newName: String) -> Unit)? = null,
    onResetAppName: ((packageName: String) -> Unit)? = null
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val clearFocusAndHideKeyboard = {
        try {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    BackHandler {
        clearFocusAndHideKeyboard()
        onSwipeDown()
    }

    val coroutineScope = rememberCoroutineScope()
    val topBarFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            topBarFocusRequester.requestFocus()
        } catch (_: Throwable) {}
    }

    var editingWebShortcut by remember { mutableStateOf<LauncherShortcut.WebShortcut?>(null) }
    var categoryMenuTarget by remember { mutableStateOf<AppCategoryEntity?>(null) }
    var categoryToRename by remember { mutableStateOf<AppCategoryEntity?>(null) }
    var categoryToAssignApps by remember { mutableStateOf<AppCategoryEntity?>(null) }
    var showBlankSpaceContextMenu by remember { mutableStateOf(false) }

    // Filter out hidden apps and hidden website shortcuts
    val visibleShortcuts = remember(allShortcuts, settings.hiddenAppPackages, settings.hiddenWebShortcutIds) {
        allShortcuts.filter { shortcut ->
            when (shortcut) {
                is LauncherShortcut.App -> !settings.hiddenAppPackages.contains(shortcut.id) &&
                    !settings.hiddenAppPackages.contains(shortcut.packageName)
                is LauncherShortcut.WebShortcut -> !settings.hiddenWebShortcutIds.contains(shortcut.webId)
                is LauncherShortcut.Pinned -> !shortcut.isHidden
            }
        }
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val effectiveRows = if (isLandscape) settings.landscapeAppDrawerRows else settings.portraitAppDrawerRows
    val effectiveCols = if (isLandscape) settings.landscapeAppDrawerColumns else settings.portraitAppDrawerColumns

    val isListLayout = settings.appDrawerPageLayout == "LIST"
    val enableNotificationIndicators = settings.enableNotificationIndicators && settings.enableDrawerNotificationIndicators
    val notificationIndicatorColor = parseHexColor(settings.notificationIndicatorColorHex, MaterialTheme.colorScheme.primary)

    // 1. Calculate all Horizontal/Vertical Pages based on categories and layout style
    val drawerPages = remember(visibleShortcuts, categories, effectiveRows, effectiveCols, isListLayout) {
        val pages = mutableListOf<DrawerPage>()
        val groupedByCategory = HashMap<Long, MutableList<LauncherShortcut>>()
        val uncategorisedItems = mutableListOf<LauncherShortcut>()
        for (shortcut in visibleShortcuts) {
            val cid = shortcut.categoryId
            if (cid == null || cid == -1L) {
                uncategorisedItems.add(shortcut)
            } else {
                groupedByCategory.getOrPut(cid) { mutableListOf() }.add(shortcut)
            }
        }
        val labelComparator = Comparator<LauncherShortcut> { a, b ->
            a.label.compareTo(b.label, ignoreCase = true)
        }
        val sortedUncategorised by lazy(LazyThreadSafetyMode.NONE) {
            uncategorisedItems.sortedWith(labelComparator)
        }

        if (isListLayout) {
            // In List layout, each category is a single continuous page sorted alphabetically
            categories.forEach { category ->
                val isUncategorised = category.id == -1L || category.name == "Uncategorised"
                val catItems = if (isUncategorised) {
                    sortedUncategorised
                } else {
                    groupedByCategory[category.id]?.sortedWith(labelComparator).orEmpty()
                }

                if (catItems.isNotEmpty() || isUncategorised) {
                    pages.add(
                        DrawerPage(
                            categoryName = category.name,
                            pageIndexInCategory = 1,
                            totalPagesInCategory = 1,
                            items = catItems
                        )
                    )
                }
            }
        } else {
            val pageSize = (effectiveRows * effectiveCols).coerceAtLeast(1)

            categories.forEach { category ->
                val isUncategorised = category.id == -1L || category.name == "Uncategorised"
                val catItems = if (isUncategorised) {
                    sortedUncategorised
                } else {
                    groupedByCategory[category.id]?.sortedWith(labelComparator).orEmpty()
                }

                if (isUncategorised) {
                    val chunks = if (catItems.isEmpty()) listOf(emptyList()) else catItems.chunked(pageSize)
                    chunks.forEachIndexed { idx, chunk ->
                        pages.add(
                            DrawerPage(
                                categoryName = category.name,
                                pageIndexInCategory = idx + 1,
                                totalPagesInCategory = chunks.size,
                                items = chunk
                            )
                        )
                    }
                } else if (catItems.isNotEmpty()) {
                    val chunks = catItems.chunked(pageSize)
                    chunks.forEachIndexed { idx, chunk ->
                        pages.add(
                            DrawerPage(
                                categoryName = category.name,
                                pageIndexInCategory = idx + 1,
                                totalPagesInCategory = chunks.size,
                                items = chunk
                            )
                        )
                    }
                }
            }
        }

        if (pages.isEmpty()) {
            pages.add(DrawerPage("Uncategorised", 1, 1, emptyList()))
        }
        pages
    }

    val pagerState = rememberPagerState(initialPage = 0) { drawerPages.size }

    val context = LocalContext.current
    val density = LocalDensity.current
    val prewarmTargetPixelSize = remember(settings.iconScalePercent, density) {
        val scaledDp = 44.dp * (settings.iconScalePercent / 100f).coerceIn(0.5f, 1.5f)
        with(density) { scaledDp.roundToPx() }.coerceIn(64, 256)
    }
    val themePrimary = MaterialTheme.colorScheme.primary
    val themeContainer = MaterialTheme.colorScheme.primaryContainer
    LaunchedEffect(
        pagerState.currentPage,
        drawerPages,
        isListLayout,
        settings.enableAdaptiveIcons,
        settings.enableLegacyAdaptiveIcons,
        settings.enableThemedAdaptiveIcons,
        themePrimary,
        themeContainer,
        prewarmTargetPixelSize
    ) {
        if (isListLayout || drawerPages.size <= 1) return@LaunchedEffect
        delay(350L)
        val adjacentIndices = listOf(pagerState.currentPage + 1, pagerState.currentPage - 1)
            .filter { it in drawerPages.indices }
        for (idx in adjacentIndices) {
            val pageItems = drawerPages[idx].items
            if (pageItems.isNotEmpty()) {
                prewarmAppIconBitmaps(
                    shortcuts = pageItems,
                    enableAdaptiveIcons = settings.enableAdaptiveIcons,
                    enableLegacyAdaptiveIcons = settings.enableLegacyAdaptiveIcons,
                    enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
                    themePrimary = themePrimary,
                    themeContainer = themeContainer,
                    targetSize = prewarmTargetPixelSize,
                    context = context
                )
            }
        }
    }

    // Distinct category titles for top tabs
    val categoryTabList = remember(drawerPages) {
        drawerPages.map { it.categoryName }.distinct()
    }

    // Long press context menu state
    var selectedShortcutForContext by remember { mutableStateOf<LauncherShortcut?>(null) }

    // Nested scroll connection to capture vertical swipe down on page 0 in vertical mode
    val nestedScrollConnection = remember(settings.enableVerticalAppDrawer, pagerState.currentPage) {
        object : NestedScrollConnection {
            private var accumulatedY = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    accumulatedY = 0f
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (settings.enableVerticalAppDrawer && pagerState.currentPage == 0 && available.y > 0f) {
                    accumulatedY += available.y
                    if (accumulatedY > 80f) {
                        onSwipeDown()
                        accumulatedY = 0f
                        return available
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (settings.enableVerticalAppDrawer && pagerState.currentPage == 0 && (available.y > 100f || accumulatedY > 40f)) {
                    onSwipeDown()
                    accumulatedY = 0f
                }
                accumulatedY = 0f
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = Modifier
            .testTag("app_drawer_screen")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(settings.appDrawerPageLayout, settings.enableVerticalAppDrawer, pagerState.currentPage, drawerPages, categoryTabList) {
                if (settings.appDrawerPageLayout == "LIST") return@pointerInput
                var totalX = 0f
                var totalY = 0f
                detectDragGestures(
                    onDragStart = {
                        totalX = 0f
                        totalY = 0f
                    },
                    onDragEnd = {
                        if (settings.appDrawerPageLayout == "VERTICAL" || (settings.appDrawerPageLayout != "HORIZONTAL" && settings.enableVerticalAppDrawer)) {
                            val isVerticalSwipeDown = totalY > 50f && kotlin.math.abs(totalY) > kotlin.math.abs(totalX) * 1.2f
                            val isHorizontalSwipe = kotlin.math.abs(totalX) > 60f && kotlin.math.abs(totalX) > kotlin.math.abs(totalY) * 1.2f

                            if (isVerticalSwipeDown && pagerState.currentPage == 0) {
                                // On the first page, vertical swipe down navigates to Home Screen
                                onSwipeDown()
                            } else if (isHorizontalSwipe) {
                                val currentCat = drawerPages.getOrNull(pagerState.currentPage)?.categoryName ?: "Uncategorised"
                                val currentCatIdx = categoryTabList.indexOf(currentCat)
                                if (totalX < -60f && currentCatIdx >= 0 && currentCatIdx < categoryTabList.size - 1) {
                                    // Horizontal swipe left -> Next category
                                    val nextCat = categoryTabList[currentCatIdx + 1]
                                    val targetPage = drawerPages.indexOfFirst { it.categoryName == nextCat }
                                    if (targetPage >= 0) {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(targetPage)
                                        }
                                    }
                                } else if (totalX > 60f && currentCatIdx > 0) {
                                    // Horizontal swipe right -> Previous category
                                    val prevCat = categoryTabList[currentCatIdx - 1]
                                    val targetPage = drawerPages.indexOfFirst { it.categoryName == prevCat }
                                    if (targetPage >= 0) {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(targetPage)
                                        }
                                    }
                                }
                            }
                        } else {
                            if (totalY > 40f && totalY > kotlin.math.abs(totalX) * 0.4f) {
                                // Swipe down anywhere on App Drawer returns to Home Screen
                                onSwipeDown()
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        totalX += dragAmount.x
                        totalY += dragAmount.y
                        if (!settings.enableVerticalAppDrawer) {
                            if (totalY > 30f && totalY > kotlin.math.abs(totalX) * 0.4f) {
                                change.consume()
                            }
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // --- 1. CATEGORY TABS ROW & OPTIONAL TOP SEARCH BUTTON ---
            val currentCategory = drawerPages.getOrNull(pagerState.currentPage)?.categoryName ?: "Uncategorised"
            val selectedTabIndex = categoryTabList.indexOf(currentCategory).coerceAtLeast(0)

            AppDrawerHeaderBar(
                categoryTabList = categoryTabList,
                selectedTabIndex = selectedTabIndex,
                categories = categories,
                searchPosition = settings.appDrawerSearchPosition,
                uiStyle = settings.uiStyle,
                onCategoryClick = { catName ->
                    val targetPageIndex = drawerPages.indexOfFirst { it.categoryName == catName }
                    if (targetPageIndex >= 0) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(targetPageIndex)
                        }
                    }
                },
                onCategoryLongClick = { categoryEntity ->
                    categoryMenuTarget = categoryEntity
                },
                onOpenSearch = onOpenSearch,
                onOpenSettings = onOpenSettings,
                onReturnHome = onSwipeDown,
                headerFocusRequester = topBarFocusRequester
            )

            // --- 2. MAIN CONTENT (SECTION CARD) ---
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = LauncherUiShapes.getContainerShape(settings.uiStyle),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AppDrawerPagerContent(
                    drawerPages = drawerPages,
                    pagerState = pagerState,
                    settings = settings,
                    isLandscape = isLandscape,
                    effectiveRows = effectiveRows,
                    effectiveCols = effectiveCols,
                    notificationPackages = notificationPackages,
                    enableNotificationIndicators = enableNotificationIndicators,
                    notificationIndicatorColor = notificationIndicatorColor,
                    nestedScrollConnection = nestedScrollConnection,
                    coroutineScope = coroutineScope,
                    onShortcutClick = onShortcutClick,
                    onLongClickShortcut = { shortcut: LauncherShortcut -> selectedShortcutForContext = shortcut },
                    onBlankSpaceLongClick = { showBlankSpaceContextMenu = true },
                    onSwipeDown = onSwipeDown,
                    onRequestFocusHeader = {
                        try {
                            topBarFocusRequester.requestFocus()
                        } catch (_: Throwable) {}
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // --- 3. BOTTOM SEARCH BAR (If configured) ---
            if (settings.appDrawerSearchPosition != "TOP") {
                val bottomSearchInteraction = remember { MutableInteractionSource() }
                val isBottomSearchFocused by bottomSearchInteraction.collectIsFocusedAsState()
                val pillShape = LauncherUiShapes.getPillShape(settings.uiStyle)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = pillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (NavigationKeyHelper.isSelectAction(event)) {
                                onOpenSearch()
                                true
                            } else {
                                false
                            }
                        }
                        .accessibleFocusBorder(shape = pillShape, isFocused = isBottomSearchFocused)
                        .clickable(interactionSource = bottomSearchInteraction, indication = null, onClick = onOpenSearch)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.drawer_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // Host for all App Drawer Overlays and Modals
        AppDrawerOverlays(
            settings = settings,
            categories = categories,
            allShortcuts = allShortcuts,
            selectedShortcutForContext = selectedShortcutForContext,
            editingWebShortcut = editingWebShortcut,
            categoryMenuTarget = categoryMenuTarget,
            categoryToRename = categoryToRename,
            categoryToAssignApps = categoryToAssignApps,
            showBlankSpaceContextMenu = showBlankSpaceContextMenu,
            onDismissShortcutContext = { selectedShortcutForContext = null },
            onShortcutClick = onShortcutClick,
            onOpenSettings = onOpenSettings,
            onOpenWallpaper = onOpenWallpaper,
            onSetCategory = onSetCategory,
            onAddCategory = onAddCategory,
            onHideApp = onHideApp,
            onHideWebShortcut = onHideWebShortcut,
            onHidePinnedShortcut = onHidePinnedShortcut,
            onStartEditWebShortcut = { webShortcut: LauncherShortcut.WebShortcut -> editingWebShortcut = webShortcut },
            onDeleteWebsiteShortcut = onDeleteWebsiteShortcut,
            onDeletePinnedShortcut = onDeletePinnedShortcut,
            onToggleIgnoreNotificationPackage = onToggleIgnoreNotificationPackage,
            onDismissEditWebShortcut = {
                clearFocusAndHideKeyboard()
                editingWebShortcut = null
            },
            onSaveEditWebShortcut = { id: Long, title: String, url: String, colorHex: String, catId: Long? ->
                clearFocusAndHideKeyboard()
                onUpdateWebsiteShortcut?.invoke(id, title, url, colorHex)
                onSetCategory("web_$id", catId)
                editingWebShortcut = null
            },
            onDismissCategoryMenu = { categoryMenuTarget = null },
            onMoveCategory = onMoveCategory,
            onStartRenameCategory = { cat: AppCategoryEntity -> categoryToRename = cat },
            onStartAssignAppsCategory = { cat: AppCategoryEntity -> categoryToAssignApps = cat },
            onDeleteCategory = onDeleteCategory,
            onDismissBlankSpaceMenu = { showBlankSpaceContextMenu = false },
            onDismissRenameCategory = {
                clearFocusAndHideKeyboard()
                categoryToRename = null
            },
            onSaveRenameCategory = { catId: Long, newName: String ->
                clearFocusAndHideKeyboard()
                onRenameCategory?.invoke(catId, newName)
                categoryToRename = null
            },
            onDismissAssignApps = { categoryToAssignApps = null },
            onRenamePinnedShortcut = onRenamePinnedShortcut,
            onHideAppShortcut = onHideAppShortcut,
            onResetAppShortcuts = onResetAppShortcuts,
            onRenameApp = onRenameApp,
            onResetAppName = onResetAppName
        )
    }
}
