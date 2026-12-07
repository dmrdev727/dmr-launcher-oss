package com.example.ui.screens.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AppIconView
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Alphabetised list/grid category view with A-Z fast scroll scrubber and pull-down gesture.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListAppDrawerCategoryView(
    items: List<LauncherShortcut>,
    columns: Int,
    settings: LauncherSettings,
    notificationPackages: Set<String> = emptySet(),
    onShortcutClick: (LauncherShortcut) -> Unit,
    onLongClickShortcut: (LauncherShortcut) -> Unit,
    onBlankSpaceLongClick: () -> Unit,
    onSwipeDown: () -> Unit,
    onRequestFocusHeader: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var isInteracting by remember { mutableStateOf(false) }
    var clearHighlightJob by remember { mutableStateOf<Job?>(null) }

    val listNestedScrollConnection = remember(gridState) {
        object : NestedScrollConnection {
            private var accumY = 0f
            private var isGestureActive = false
            private var gestureStartedAtTop = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (!isGestureActive) {
                        isGestureActive = true
                        gestureStartedAtTop = (gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0)
                    }
                    if (available.y < 0f) {
                        accumY = 0f
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    if (gestureStartedAtTop && gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0 && consumed.y == 0f) {
                        accumY += available.y
                        if (accumY > 100f) {
                            accumY = 0f
                            gestureStartedAtTop = false
                            isGestureActive = false
                            onSwipeDown()
                            return available
                        }
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                accumY = 0f
                isGestureActive = false
                gestureStartedAtTop = false
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                accumY = 0f
                isGestureActive = false
                gestureStartedAtTop = false
                return Velocity.Zero
            }
        }
    }

    val alphabet = remember { listOf('#') + ('A'..'Z').toList() }
    var scrollJob by remember { mutableStateOf<Job?>(null) }

    fun onLetterSelect(char: Char) {
        clearHighlightJob?.cancel()
        activeLetter = char
        isInteracting = true

        val targetIdx = findTargetIndex(char, items)
        if (targetIdx in items.indices) {
            scrollJob?.cancel()
            scrollJob = coroutineScope.launch {
                try {
                    gridState.scrollToItem(targetIdx)
                } catch (_: Throwable) {}
            }
        }
    }

    fun onLetterDragEnd() {
        clearHighlightJob?.cancel()
        clearHighlightJob = coroutineScope.launch {
            delay(1200)
            activeLetter = null
            isInteracting = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
            if (items.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = { onBlankSpaceLongClick() }
                            )
                        }
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.drawer_empty_category),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
            val distinctItems = remember(items) { items.distinctBy { it.id } }
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns.coerceAtLeast(1)),
                    state = gridState,
                    contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 32.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(listNestedScrollConnection)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = { onBlankSpaceLongClick() }
                            )
                        }
                ) {
                    itemsIndexed(
                        items = distinctItems,
                        key = { index, shortcut -> "${shortcut.id}_$index" }
                    ) { itemIndex, shortcut ->
                        val highlighted = activeLetter != null && isItemHighlighted(activeLetter, shortcut)

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    else Color.Transparent
                                )
                                .then(
                                    if (highlighted) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                        ) {
                            val enableNotificationIndicators = settings.enableNotificationIndicators && settings.enableDrawerNotificationIndicators
                            val notificationIndicatorColor = parseHexColor(settings.notificationIndicatorColorHex, MaterialTheme.colorScheme.primary)
                            val hasNotification = enableNotificationIndicators && shortcut is LauncherShortcut.App && notificationPackages.contains(shortcut.packageName)
                            AppIconView(
                                shortcut = shortcut,
                                showLabel = settings.showDrawerAppNames,
                                enableLabelTextWrapping = settings.enableLabelTextWrapping,
                                iconSize = 44.dp,
                                iconScalePercent = settings.iconScalePercent,
                                iconLabelFontSizeSp = settings.iconLabelFontSizeSp,
                                globalSaturationPercent = settings.iconSaturationPercent,
                                globalHueShiftDegrees = settings.iconHueShiftDegrees,
                                isLaunchDeterrentEnabled = settings.isLaunchDeterrentEnabled,
                                deterrentSaturationPercent = settings.deterrentSaturationPercent,
                                enableGlobalColorFilter = settings.enableGlobalIconColorFilter,
                                iconColorFilterRedPercent = settings.iconColorFilterRedPercent,
                                iconColorFilterGreenPercent = settings.iconColorFilterGreenPercent,
                                iconColorFilterBluePercent = settings.iconColorFilterBluePercent,
                                enableAdaptiveIcons = settings.enableAdaptiveIcons,
                                enableLegacyAdaptiveIcons = settings.enableLegacyAdaptiveIcons,
                                adaptiveIconShape = settings.adaptiveIconShape,
                                enableThemedAdaptiveIcons = settings.enableThemedAdaptiveIcons,
                                enablePressAnimation = settings.enableIconPressAnimation,
                                animationSpeedMultiplier = settings.animationSpeedMultiplier,
                                enableAnimations = settings.enableAnimations,
                                hasNotification = hasNotification,
                                notificationIndicatorStyle = settings.notificationIndicatorStyle,
                                notificationIndicatorColor = notificationIndicatorColor,
                                notificationDotSizePercent = settings.notificationDotSizePercent,
                                enableNotificationDotPulseAnimation = settings.enableNotificationDotPulseAnimation,
                                onDirectionalKey = { isUp, _, _, _ ->
                                    if (isUp && itemIndex < columns) {
                                        onRequestFocusHeader()
                                        true
                                    } else {
                                        false
                                    }
                                },
                                onClick = { onShortcutClick(shortcut) },
                                onLongClick = { onLongClickShortcut(shortcut) }
                            )
                        }
                    }
                }
            }

            // Alphabet Fast Scroll bar on the right side
            AlphabetFastScrollView(
                alphabet = alphabet,
                onLetterSelected = { char -> onLetterSelect(char) },
                onDragStart = { isInteracting = true },
                onDragEnd = { onLetterDragEnd() },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(vertical = 8.dp)
            )

            // Floating letter badge overlay in center when dragging/pressing
            AnimatedVisibility(
                visible = isInteracting && activeLetter != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeLetter?.toString() ?: "",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Touch and drag A-Z alphabet sidebar scrubber.
 */
@Composable
fun AlphabetFastScrollView(
    alphabet: List<Char>,
    onLetterSelected: (Char) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    val currentOnSelected by rememberUpdatedState(onLetterSelected)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    fun handleTouchOffset(offsetY: Float) {
        if (alphabet.isNotEmpty() && heightPx > 0f) {
            val ratio = (offsetY / heightPx).coerceIn(0f, 0.999f)
            val charIndex = (ratio * alphabet.size).toInt().coerceIn(0, alphabet.size - 1)
            currentOnSelected(alphabet[charIndex])
        }
    }

    Box(
        modifier = modifier
            .width(28.dp)
            .fillMaxHeight()
            .onGloballyPositioned { coords ->
                if (coords.size.height > 0) {
                    heightPx = coords.size.height.toFloat()
                }
            }
            .pointerInput(alphabet) {
                detectTapGestures(
                    onPress = { offset ->
                        currentOnDragStart()
                        handleTouchOffset(offset.y)
                        tryAwaitRelease()
                        currentOnDragEnd()
                    }
                )
            }
            .pointerInput(alphabet) {
                detectDragGestures(
                    onDragStart = { offset ->
                        currentOnDragStart()
                        handleTouchOffset(offset.y)
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragEnd() },
                    onDrag = { change, _ ->
                        change.consume()
                        handleTouchOffset(change.position.y)
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            alphabet.forEach { char ->
                Text(
                    text = char.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

private fun findTargetIndex(char: Char, items: List<LauncherShortcut>): Int {
    if (items.isEmpty()) return -1
    return if (char == '#') {
        val idx = items.indexOfFirst {
            val firstChar = it.label.trim().firstOrNull()
            firstChar != null && !firstChar.isLetter()
        }
        if (idx >= 0) idx else 0
    } else {
        val idx = items.indexOfFirst {
            it.label.trim().startsWith(char.toString(), ignoreCase = true)
        }
        if (idx >= 0) return idx
        val nextIdx = items.indexOfFirst {
            val firstChar = it.label.trim().firstOrNull()?.uppercaseChar()
            firstChar != null && firstChar.isLetter() && firstChar.code > char.code
        }
        if (nextIdx >= 0) nextIdx else items.size - 1
    }
}

private fun isItemHighlighted(char: Char?, shortcut: LauncherShortcut): Boolean {
    if (char == null) return false
    val firstChar = shortcut.label.trim().firstOrNull() ?: return false
    return if (char == '#') {
        !firstChar.isLetter()
    } else {
        firstChar.equals(char, ignoreCase = true)
    }
}
