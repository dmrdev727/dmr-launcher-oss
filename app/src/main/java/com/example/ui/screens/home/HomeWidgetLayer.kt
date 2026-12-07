package com.example.ui.screens.home

import android.appwidget.AppWidgetHost
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.WidgetLayoutMode
import kotlinx.coroutines.launch

/**
 * Renders the Home Screen AppWidget layer according to [LauncherSettings.resolvedWidgetLayoutMode]:
 * - Single Widget
 * - Full-width Swipeable Carousel with compact dot page indicator below
 * - Stacked Vertical (up to 4 widgets)
 * - Side-by-Side (2 columns)
 * - 2x2 Grid (up to 4 widgets)
 * - 1+2 Grid (1 large primary widget above 2 smaller widgets side-by-side below)
 *
 * Offloads OLED burn-in pixel shift translation to the GPU RenderThread and reports
 * live widget container layout coordinates so launcher swipe isolation stays scoped to widgets.
 */
@Composable
fun HomeWidgetLayer(
    settings: LauncherSettings,
    appWidgetHost: AppWidgetHost,
    burnInOffset: Offset,
    refreshTrigger: Int = 0,
    onWidgetCoordinatesChanged: (LayoutCoordinates?) -> Unit = {},
    onLongClickWidget: () -> Unit,
    onLongPressReleased: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onCancelLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allWidgetIds = settings.resolvedAppWidgetIds
    if (allWidgetIds.isEmpty()) {
        DisposableEffect(Unit) {
            onWidgetCoordinatesChanged(null)
            onDispose { onWidgetCoordinatesChanged(null) }
        }
        return
    }

    DisposableEffect(Unit) {
        onDispose { onWidgetCoordinatesChanged(null) }
    }

    val layoutMode = settings.resolvedWidgetLayoutMode
    val allowSwipeInterception = !settings.effectiveDisableLauncherSwipesOnWidgets

    val scale = (settings.iconScalePercent / 100f).coerceIn(0.5f, 1.5f)
    val iconHeightDp = 48f * scale
    val itemPaddingVerticalDp = 8f
    val labelHeightDp = if (settings.showHomeAppNames) {
        4f + maxOf(24f, settings.iconLabelFontSizeSp * 2.5f)
    } else 0f
    val rowPaddingDp = 8f
    val singleRowTotalHeightDp = iconHeightDp + itemPaddingVerticalDp + labelHeightDp + rowPaddingDp

    val totalRowsHeightDp = settings.dockRowCount * singleRowTotalHeightDp
    val swipeIndicatorHeightDp = if (settings.showSwipeUpIndicator) 22f else 0f
    val columnPaddingDp = 8f
    val totalDockHeightDp = settings.dockBottomPaddingDp + columnPaddingDp + swipeIndicatorHeightDp + totalRowsHeightDp
    val bottomPaddingDp = totalDockHeightDp + 16f

    val (widgetAlignment, outerWidgetPadding) = remember(
        settings.widgetPosition,
        bottomPaddingDp
    ) {
        when (settings.widgetPosition) {
            "CENTER" -> Alignment.Center to PaddingValues(top = 16.dp, bottom = bottomPaddingDp.dp)
            "BOTTOM" -> Alignment.BottomCenter to PaddingValues(top = 16.dp, bottom = bottomPaddingDp.dp)
            else -> Alignment.TopCenter to PaddingValues(top = 16.dp, bottom = bottomPaddingDp.dp)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(outerWidgetPadding)
            // Hardware-accelerated GPU translation for OLED burn-in pixel shifting
            .graphicsLayer {
                translationX = burnInOffset.x
                translationY = burnInOffset.y
            },
        contentAlignment = widgetAlignment
    ) {
        HomeWidgetContentLayout(
            widgetIds = allWidgetIds,
            layoutMode = layoutMode,
            appWidgetHost = appWidgetHost,
            widgetHeightDp = settings.widgetHeightDp,
            availableHeightDp = maxHeight.coerceAtLeast(80.dp),
            widgetPadding = settings.widgetPadding,
            uiStyle = settings.uiStyle,
            enableAnimations = settings.enableAnimations,
            allowSwipeInterception = allowSwipeInterception,
            hideCarouselPageIndicator = settings.hideCarouselPageIndicator,
            refreshTrigger = refreshTrigger,
            onWidgetCoordinatesChanged = onWidgetCoordinatesChanged,
            onLongClickWidget = onLongClickWidget,
            onLongPressReleased = onLongPressReleased,
            onSwipeUp = onSwipeUp,
            onSwipeDown = onSwipeDown,
            onCancelLongPress = onCancelLongPress
        )
    }
}

/**
 * Reusable widget layout renderer shared by [HomeWidgetLayer] and the live preview in
 * Widget Configuration settings.
 */
@Composable
fun HomeWidgetContentLayout(
    widgetIds: List<Int>,
    layoutMode: WidgetLayoutMode,
    appWidgetHost: AppWidgetHost,
    widgetHeightDp: Int,
    availableHeightDp: Dp,
    widgetPadding: String,
    uiStyle: String,
    enableAnimations: Boolean,
    allowSwipeInterception: Boolean,
    modifier: Modifier = Modifier,
    hideCarouselPageIndicator: Boolean = false,
    refreshTrigger: Int = 0,
    minSlotHeightDp: Dp = 60.dp,
    minGridHeightDp: Dp = 180.dp,
    minOnePlusTwoHeightDp: Dp = 200.dp,
    onWidgetCoordinatesChanged: (LayoutCoordinates?) -> Unit = {},
    onLongClickWidget: () -> Unit = {},
    onLongPressReleased: () -> Unit = {},
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onCancelLongPress: () -> Unit = {}
) {
    if (widgetIds.isEmpty()) return

    val gridGap = 6.dp
    val containerBoundsModifier = modifier
        .fillMaxWidth()
        .onGloballyPositioned { coords ->
            onWidgetCoordinatesChanged(coords)
        }

    when (layoutMode) {
        WidgetLayoutMode.SINGLE -> {
            val primaryId = widgetIds.first()
            Box(modifier = containerBoundsModifier) {
                WidgetHostDisplay(
                    appWidgetHost = appWidgetHost,
                    appWidgetId = primaryId,
                    widgetHeightDp = widgetHeightDp,
                    maxWidgetHeightDp = availableHeightDp,
                    widgetPadding = widgetPadding,
                    uiStyle = uiStyle,
                    allowLauncherSwipeInterception = allowSwipeInterception,
                    refreshTrigger = refreshTrigger,
                    onLongClickWidget = onLongClickWidget,
                    onLongPressReleased = onLongPressReleased,
                    onSwipeUp = onSwipeUp,
                    onSwipeDown = onSwipeDown,
                    onCancelLongPress = onCancelLongPress
                )
            }
        }

        WidgetLayoutMode.CAROUSEL -> {
            val carouselIds = widgetIds.take(layoutMode.maxVisibleSlots)
            // Reclaim vertical space reserved for the dot row when the page indicator is hidden
            val indicatorSpaceDp = if (hideCarouselPageIndicator) 0.dp else 22.dp
            val maxPagerHeightDp = (availableHeightDp - indicatorSpaceDp).coerceAtLeast(minSlotHeightDp)
            val pagerState = rememberPagerState(
                initialPage = 0,
                pageCount = { carouselIds.size }
            )
            val coroutineScope = rememberCoroutineScope()
            val pageRefreshEpochs = remember(carouselIds) { mutableStateMapOf<Int, Int>() }
            var lastSettledPage by remember(carouselIds) { mutableStateOf<Int?>(null) }

            // Refresh each Carousel widget whenever the user swipes (or switches) to its page
            LaunchedEffect(pagerState, carouselIds) {
                snapshotFlow { pagerState.settledPage }
                    .collect { settled ->
                        val previous = lastSettledPage
                        if (previous == null) {
                            lastSettledPage = settled
                        } else if (settled != previous && settled in carouselIds.indices) {
                            lastSettledPage = settled
                            pageRefreshEpochs[settled] = (pageRefreshEpochs[settled] ?: 0) + 1
                        }
                    }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = containerBoundsModifier.testTag("widget_carousel_container")
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    key = { index -> carouselIds[index] },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widget_carousel_pager")
                ) { pageIndex ->
                    val widgetId = carouselIds[pageIndex]
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_carousel_page_$pageIndex")
                    ) {
                        WidgetHostDisplay(
                            appWidgetHost = appWidgetHost,
                            appWidgetId = widgetId,
                            widgetHeightDp = widgetHeightDp,
                            maxWidgetHeightDp = maxPagerHeightDp,
                            widgetPadding = widgetPadding,
                            uiStyle = uiStyle,
                            allowLauncherSwipeInterception = false,
                            refreshTrigger = refreshTrigger + (pageRefreshEpochs[pageIndex] ?: 0),
                            onLongClickWidget = onLongClickWidget,
                            onLongPressReleased = onLongPressReleased,
                            onSwipeUp = onSwipeUp,
                            onSwipeDown = onSwipeDown,
                            onCancelLongPress = onCancelLongPress
                        )
                    }
                }

                if (!hideCarouselPageIndicator) {
                    Spacer(modifier = Modifier.height(6.dp))

                    val pageCd = stringResource(
                        R.string.widget_carousel_page_cd,
                        pagerState.currentPage + 1,
                        carouselIds.size
                    )
                    CarouselDotIndicatorRow(
                        pageCount = carouselIds.size,
                        currentPage = pagerState.currentPage,
                        contentDescription = pageCd,
                        onSelectPage = { targetIndex ->
                            coroutineScope.launch {
                                if (enableAnimations) {
                                    pagerState.animateScrollToPage(targetIndex)
                                } else {
                                    pagerState.scrollToPage(targetIndex)
                                }
                            }
                        }
                    )
                }
            }
        }

        WidgetLayoutMode.STACKED -> {
            val stackedIds = widgetIds.take(layoutMode.maxVisibleSlots)
            val scrollState = rememberScrollState()
            Column(
                verticalArrangement = Arrangement.spacedBy(gridGap),
                modifier = containerBoundsModifier
                    .heightIn(max = availableHeightDp)
                    .verticalScroll(scrollState)
                    .testTag("widget_stacked_layout")
            ) {
                stackedIds.forEach { widgetId ->
                    WidgetHostDisplay(
                        appWidgetHost = appWidgetHost,
                        appWidgetId = widgetId,
                        widgetHeightDp = widgetHeightDp,
                        maxWidgetHeightDp = availableHeightDp,
                        widgetPadding = widgetPadding,
                        uiStyle = uiStyle,
                        allowLauncherSwipeInterception = allowSwipeInterception,
                        refreshTrigger = refreshTrigger,
                        onLongClickWidget = onLongClickWidget,
                        onLongPressReleased = onLongPressReleased,
                        onSwipeUp = onSwipeUp,
                        onSwipeDown = onSwipeDown,
                        onCancelLongPress = onCancelLongPress
                    )
                }
            }
        }

        WidgetLayoutMode.SIDE_BY_SIDE -> {
            val sideIds = widgetIds.take(layoutMode.maxVisibleSlots)
            val slotHeight = if (availableHeightDp != Dp.Unspecified && availableHeightDp > 0.dp) {
                minOf(widgetHeightDp.dp, availableHeightDp)
            } else {
                widgetHeightDp.dp.coerceAtLeast(40.dp)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(gridGap),
                modifier = containerBoundsModifier.testTag("widget_side_by_side_layout")
            ) {
                Box(modifier = Modifier.weight(1f).height(slotHeight)) {
                    val firstId = sideIds.getOrNull(0)
                    if (firstId != null) {
                        WidgetHostDisplay(
                            appWidgetHost = appWidgetHost,
                            appWidgetId = firstId,
                            widgetHeightDp = slotHeight.value.toInt(),
                            maxWidgetHeightDp = slotHeight,
                            widgetPadding = widgetPadding,
                            uiStyle = uiStyle,
                            allowLauncherSwipeInterception = allowSwipeInterception,
                            refreshTrigger = refreshTrigger,
                            onLongClickWidget = onLongClickWidget,
                            onLongPressReleased = onLongPressReleased,
                            onSwipeUp = onSwipeUp,
                            onSwipeDown = onSwipeDown,
                            onCancelLongPress = onCancelLongPress
                        )
                    } else {
                        EmptyWidgetSlot(
                            onLongClick = onLongClickWidget,
                            modifier = Modifier.fillMaxSize(),
                            testTag = "empty_widget_slot_0"
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).height(slotHeight)) {
                    val secondId = sideIds.getOrNull(1)
                    if (secondId != null) {
                        WidgetHostDisplay(
                            appWidgetHost = appWidgetHost,
                            appWidgetId = secondId,
                            widgetHeightDp = slotHeight.value.toInt(),
                            maxWidgetHeightDp = slotHeight,
                            widgetPadding = widgetPadding,
                            uiStyle = uiStyle,
                            allowLauncherSwipeInterception = allowSwipeInterception,
                            refreshTrigger = refreshTrigger,
                            onLongClickWidget = onLongClickWidget,
                            onLongPressReleased = onLongPressReleased,
                            onSwipeUp = onSwipeUp,
                            onSwipeDown = onSwipeDown,
                            onCancelLongPress = onCancelLongPress
                        )
                    } else {
                        EmptyWidgetSlot(
                            onLongClick = onLongClickWidget,
                            modifier = Modifier.fillMaxSize(),
                            testTag = "empty_widget_slot_1"
                        )
                    }
                }
            }
        }

        WidgetLayoutMode.GRID_2X2 -> {
            val gridIds = widgetIds.take(layoutMode.maxVisibleSlots)
            val effectiveTotalHeight = widgetHeightDp.dp
                .coerceAtLeast(minGridHeightDp)
                .coerceAtMost(availableHeightDp)
            val rowHeightDp = ((effectiveTotalHeight - gridGap) / 2f).coerceAtLeast(minSlotHeightDp)
            val rowHeightInt = rowHeightDp.value.toInt()

            Column(
                verticalArrangement = Arrangement.spacedBy(gridGap),
                modifier = containerBoundsModifier.testTag("widget_grid_2x2_layout")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f).height(rowHeightDp)) {
                        val id0 = gridIds.getOrNull(0)
                        if (id0 != null) {
                            WidgetHostDisplay(
                                appWidgetHost = appWidgetHost,
                                appWidgetId = id0,
                                widgetHeightDp = rowHeightInt,
                                maxWidgetHeightDp = rowHeightDp,
                                widgetPadding = widgetPadding,
                                uiStyle = uiStyle,
                                allowLauncherSwipeInterception = allowSwipeInterception,
                                refreshTrigger = refreshTrigger,
                                onLongClickWidget = onLongClickWidget,
                                onLongPressReleased = onLongPressReleased,
                                onSwipeUp = onSwipeUp,
                                onSwipeDown = onSwipeDown,
                                onCancelLongPress = onCancelLongPress
                            )
                        } else {
                            EmptyWidgetSlot(
                                onLongClick = onLongClickWidget,
                                modifier = Modifier.fillMaxSize(),
                                testTag = "empty_widget_slot_0"
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f).height(rowHeightDp)) {
                        val id1 = gridIds.getOrNull(1)
                        if (id1 != null) {
                            WidgetHostDisplay(
                                appWidgetHost = appWidgetHost,
                                appWidgetId = id1,
                                widgetHeightDp = rowHeightInt,
                                maxWidgetHeightDp = rowHeightDp,
                                widgetPadding = widgetPadding,
                                uiStyle = uiStyle,
                                allowLauncherSwipeInterception = allowSwipeInterception,
                                refreshTrigger = refreshTrigger,
                                onLongClickWidget = onLongClickWidget,
                                onLongPressReleased = onLongPressReleased,
                                onSwipeUp = onSwipeUp,
                                onSwipeDown = onSwipeDown,
                                onCancelLongPress = onCancelLongPress
                            )
                        } else {
                            EmptyWidgetSlot(
                                onLongClick = onLongClickWidget,
                                modifier = Modifier.fillMaxSize(),
                                testTag = "empty_widget_slot_1"
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f).height(rowHeightDp)) {
                        val id2 = gridIds.getOrNull(2)
                        if (id2 != null) {
                            WidgetHostDisplay(
                                appWidgetHost = appWidgetHost,
                                appWidgetId = id2,
                                widgetHeightDp = rowHeightInt,
                                maxWidgetHeightDp = rowHeightDp,
                                widgetPadding = widgetPadding,
                                uiStyle = uiStyle,
                                allowLauncherSwipeInterception = allowSwipeInterception,
                                refreshTrigger = refreshTrigger,
                                onLongClickWidget = onLongClickWidget,
                                onLongPressReleased = onLongPressReleased,
                                onSwipeUp = onSwipeUp,
                                onSwipeDown = onSwipeDown,
                                onCancelLongPress = onCancelLongPress
                            )
                        } else {
                            EmptyWidgetSlot(
                                onLongClick = onLongClickWidget,
                                modifier = Modifier.fillMaxSize(),
                                testTag = "empty_widget_slot_2"
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f).height(rowHeightDp)) {
                        val id3 = gridIds.getOrNull(3)
                        if (id3 != null) {
                            WidgetHostDisplay(
                                appWidgetHost = appWidgetHost,
                                appWidgetId = id3,
                                widgetHeightDp = rowHeightInt,
                                maxWidgetHeightDp = rowHeightDp,
                                widgetPadding = widgetPadding,
                                uiStyle = uiStyle,
                                allowLauncherSwipeInterception = allowSwipeInterception,
                                refreshTrigger = refreshTrigger,
                                onLongClickWidget = onLongClickWidget,
                                onLongPressReleased = onLongPressReleased,
                                onSwipeUp = onSwipeUp,
                                onSwipeDown = onSwipeDown,
                                onCancelLongPress = onCancelLongPress
                            )
                        } else {
                            EmptyWidgetSlot(
                                onLongClick = onLongClickWidget,
                                modifier = Modifier.fillMaxSize(),
                                testTag = "empty_widget_slot_3"
                            )
                        }
                    }
                }
            }
        }

        WidgetLayoutMode.GRID_1_PLUS_2 -> {
            val gridIds = widgetIds.take(layoutMode.maxVisibleSlots)
            val effectiveTotalHeight = widgetHeightDp.dp
                .coerceAtLeast(minOnePlusTwoHeightDp)
                .coerceAtMost(availableHeightDp)
            val usableHeight = (effectiveTotalHeight - gridGap).coerceAtLeast(minSlotHeightDp * 2f)
            val topLargeHeight = (usableHeight * 0.56f).coerceAtLeast(minSlotHeightDp)
            val bottomSmallHeight = (usableHeight - topLargeHeight).coerceAtLeast((minSlotHeightDp * 0.8f).coerceAtLeast(40.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(gridGap),
                modifier = containerBoundsModifier.testTag("widget_grid_1_plus_2_layout")
            ) {
                // Large primary widget spanning top row
                val id0 = gridIds.getOrNull(0)
                if (id0 != null) {
                    WidgetHostDisplay(
                        appWidgetHost = appWidgetHost,
                        appWidgetId = id0,
                        widgetHeightDp = topLargeHeight.value.toInt(),
                        maxWidgetHeightDp = topLargeHeight,
                        widgetPadding = widgetPadding,
                        uiStyle = uiStyle,
                        allowLauncherSwipeInterception = allowSwipeInterception,
                        refreshTrigger = refreshTrigger,
                        onLongClickWidget = onLongClickWidget,
                        onLongPressReleased = onLongPressReleased,
                        onSwipeUp = onSwipeUp,
                        onSwipeDown = onSwipeDown,
                        onCancelLongPress = onCancelLongPress
                    )
                } else {
                    EmptyWidgetSlot(
                        onLongClick = onLongClickWidget,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(topLargeHeight),
                        testTag = "empty_widget_slot_0"
                    )
                }

                // Two smaller widgets side-by-side below
                Row(
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f).height(bottomSmallHeight)) {
                        val id1 = gridIds.getOrNull(1)
                        if (id1 != null) {
                            WidgetHostDisplay(
                                appWidgetHost = appWidgetHost,
                                appWidgetId = id1,
                                widgetHeightDp = bottomSmallHeight.value.toInt(),
                                maxWidgetHeightDp = bottomSmallHeight,
                                widgetPadding = widgetPadding,
                                uiStyle = uiStyle,
                                allowLauncherSwipeInterception = allowSwipeInterception,
                                refreshTrigger = refreshTrigger,
                                onLongClickWidget = onLongClickWidget,
                                onLongPressReleased = onLongPressReleased,
                                onSwipeUp = onSwipeUp,
                                onSwipeDown = onSwipeDown,
                                onCancelLongPress = onCancelLongPress
                            )
                        } else {
                            EmptyWidgetSlot(
                                onLongClick = onLongClickWidget,
                                modifier = Modifier.fillMaxSize(),
                                testTag = "empty_widget_slot_1"
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f).height(bottomSmallHeight)) {
                        val id2 = gridIds.getOrNull(2)
                        if (id2 != null) {
                            WidgetHostDisplay(
                                appWidgetHost = appWidgetHost,
                                appWidgetId = id2,
                                widgetHeightDp = bottomSmallHeight.value.toInt(),
                                maxWidgetHeightDp = bottomSmallHeight,
                                widgetPadding = widgetPadding,
                                uiStyle = uiStyle,
                                allowLauncherSwipeInterception = allowSwipeInterception,
                                refreshTrigger = refreshTrigger,
                                onLongClickWidget = onLongClickWidget,
                                onLongPressReleased = onLongPressReleased,
                                onSwipeUp = onSwipeUp,
                                onSwipeDown = onSwipeDown,
                                onCancelLongPress = onCancelLongPress
                            )
                        } else {
                            EmptyWidgetSlot(
                                onLongClick = onLongClickWidget,
                                modifier = Modifier.fillMaxSize(),
                                testTag = "empty_widget_slot_2"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyWidgetSlot(
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val emptySlotDescription = stringResource(R.string.context_menu_home_options)
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics {
                this.contentDescription = emptySlotDescription
                onLongClick {
                    onLongClick()
                    true
                }
            }
            .pointerInput(onLongClick) {
                detectTapGestures(
                    onLongPress = {
                        onLongClick()
                    }
                )
            }
    )
}

@Composable
private fun CarouselDotIndicatorRow(
    pageCount: Int,
    currentPage: Int,
    contentDescription: String,
    onSelectPage: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag("widget_carousel_indicator")
    ) {
        for (index in 0 until pageCount) {
            val isSelected = index == currentPage
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(if (isSelected) 16.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    )
                    .clickable { onSelectPage(index) }
                    .testTag("widget_carousel_dot_$index")
            )
        }
    }
}
