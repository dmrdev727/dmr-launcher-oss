package com.example.ui.screens.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Pager content container rendering list, vertical grid, or horizontal grid pages with indicators.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerPagerContent(
    drawerPages: List<DrawerPage>,
    pagerState: PagerState,
    settings: LauncherSettings,
    isLandscape: Boolean,
    effectiveRows: Int,
    effectiveCols: Int,
    notificationPackages: Set<String>,
    enableNotificationIndicators: Boolean,
    notificationIndicatorColor: Color,
    nestedScrollConnection: NestedScrollConnection,
    coroutineScope: CoroutineScope,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onLongClickShortcut: (LauncherShortcut) -> Unit,
    onBlankSpaceLongClick: () -> Unit,
    onSwipeDown: () -> Unit,
    onRequestFocusHeader: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val handleNextPage = {
        coroutineScope.launch {
            if (pagerState.currentPage < drawerPages.size - 1) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            }
        }
        Unit
    }
    val handlePrevPage = {
        coroutineScope.launch {
            if (pagerState.currentPage > 0) {
                pagerState.animateScrollToPage(pagerState.currentPage - 1)
            }
        }
        Unit
    }

    Box(modifier = modifier) {
        if (settings.appDrawerPageLayout == "LIST") {
            val listCols = if (isLandscape) settings.landscapeListColumns else settings.portraitListColumns
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { pageIndex -> drawerPages.getOrNull(pageIndex)?.let { "${it.categoryName}_${it.pageIndexInCategory}_$pageIndex" } ?: "page_$pageIndex" },
                userScrollEnabled = drawerPages.size > 1,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val pageData = drawerPages.getOrNull(pageIndex)
                if (pageData != null) {
                    ListAppDrawerCategoryView(
                        items = pageData.items,
                        columns = listCols,
                        settings = settings,
                        notificationPackages = notificationPackages,
                        onShortcutClick = onShortcutClick,
                        onLongClickShortcut = onLongClickShortcut,
                        onBlankSpaceLongClick = onBlankSpaceLongClick,
                        onSwipeDown = onSwipeDown,
                        onRequestFocusHeader = onRequestFocusHeader,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (drawerPages.size > 1) {
                AppDrawerPageIndicatorHorizontal(
                    pageCount = drawerPages.size,
                    currentPage = pagerState.currentPage,
                    onPageSelected = { targetPage ->
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(targetPage)
                        }
                    },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        } else if (settings.enableVerticalAppDrawer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScrollConnection)
            ) {
                CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        key = { pageIndex -> drawerPages.getOrNull(pageIndex)?.let { "${it.categoryName}_${it.pageIndexInCategory}_$pageIndex" } ?: "page_$pageIndex" },
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val pageData = drawerPages.getOrNull(pageIndex)
                        if (pageData != null) {
                            AppDrawerGridPage(
                                pageData = pageData,
                                rows = effectiveRows,
                                cols = effectiveCols,
                                settings = settings,
                                notificationPackages = notificationPackages,
                                enableNotificationIndicators = enableNotificationIndicators,
                                notificationIndicatorColor = notificationIndicatorColor,
                                isCurrentPage = (pagerState.currentPage == pageIndex),
                                onShortcutClick = onShortcutClick,
                                onLongClickShortcut = onLongClickShortcut,
                                onBlankSpaceLongClick = onBlankSpaceLongClick,
                                onRequestNextPage = handleNextPage,
                                onRequestPrevPage = handlePrevPage,
                                onRequestFocusHeader = onRequestFocusHeader
                            )
                        }
                    }
                }

                if (drawerPages.size > 1) {
                    AppDrawerPageIndicatorVertical(
                        pageCount = drawerPages.size,
                        currentPage = pagerState.currentPage,
                        onPageSelected = { targetPage ->
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(targetPage)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    key = { pageIndex -> drawerPages.getOrNull(pageIndex)?.let { "${it.categoryName}_${it.pageIndexInCategory}_$pageIndex" } ?: "page_$pageIndex" },
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    val pageData = drawerPages.getOrNull(pageIndex)
                    if (pageData != null) {
                        AppDrawerGridPage(
                            pageData = pageData,
                            rows = effectiveRows,
                            cols = effectiveCols,
                            settings = settings,
                            notificationPackages = notificationPackages,
                            enableNotificationIndicators = enableNotificationIndicators,
                            notificationIndicatorColor = notificationIndicatorColor,
                            isCurrentPage = (pagerState.currentPage == pageIndex),
                            onShortcutClick = onShortcutClick,
                            onLongClickShortcut = onLongClickShortcut,
                            onBlankSpaceLongClick = onBlankSpaceLongClick,
                            onRequestNextPage = handleNextPage,
                            onRequestPrevPage = handlePrevPage,
                            onRequestFocusHeader = onRequestFocusHeader
                        )
                    }
                }

                if (drawerPages.size > 1) {
                    AppDrawerPageIndicatorHorizontal(
                        pageCount = drawerPages.size,
                        currentPage = pagerState.currentPage,
                        onPageSelected = { targetPage ->
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(targetPage)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp)
                    )
                }
            }
        }
    }
}
