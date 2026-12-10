package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.R
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.folder.FolderContextMenuDialog
import com.example.ui.components.folder.FolderGridItem
import com.example.ui.components.folder.FolderItemRemovalConfirmationDialog
import com.example.ui.components.folder.calculateClampedFolderOffset
import com.example.ui.components.folder.calculateFolderScaleTransformOrigin
import com.example.ui.components.folder.calculateFolderWindowLayout
import com.example.ui.theme.LauncherUiShapes
import com.example.util.AnimationHelper
import com.example.util.NavigationKeyHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Overlay Dialog displaying the contents of an opened Folder, dynamically sized to its contents,
 * centred on its dock icon location (clamped within screen safe margins), and animated from that icon.
 */
@Composable
fun FolderDialog(
    folder: DockSlotContent.Folder,
    settings: LauncherSettings? = null,
    notificationPackages: Set<String> = emptySet(),
    anchorBoundsInScreen: Rect? = null,
    onDismiss: () -> Unit,
    onShortcutClick: (LauncherShortcut) -> Unit,
    onRemoveItem: (shortcut: LauncherShortcut) -> Unit,
    onReorderItems: ((folderId: Long, newOrder: List<LauncherShortcut>) -> Unit)? = null,
    onAddMoreApps: ((folder: DockSlotContent.Folder) -> Unit)? = null,
    onRenamePinnedShortcut: ((pinnedId: Long, newName: String) -> Unit)? = null,
    onHideAppShortcut: ((packageName: String, shortcutId: String) -> Unit)? = null,
    onResetAppShortcuts: ((packageName: String) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedShortcutForContext by remember { mutableStateOf<LauncherShortcut?>(null) }
    var itemPendingRemoval by remember { mutableStateOf<LauncherShortcut?>(null) }
    var pinnedShortcutToRename by remember { mutableStateOf<LauncherShortcut.Pinned?>(null) }
    var showRearrangeDialog by remember { mutableStateOf(false) }

    val enableNotificationIndicators = settings?.enableNotificationIndicators ?: false
    val effectiveUiStyle = settings?.uiStyle ?: "Rounded"
    val folderAnimationType = settings?.folderAnimationType ?: "Scale"
    val animationSpeedMultiplier = settings?.animationSpeedMultiplier ?: "Normal (1.0x)"
    val enableAnimations = settings?.enableAnimations ?: true
    val configuredFolderColumns = (settings?.folderColumns ?: 3).coerceIn(1, 10)
    val isEmptyFolder = folder.items.isEmpty()

    // When a folder is empty, always keep the title and all three title bar buttons visible
    val showTitleName = isEmptyFolder || (settings?.showFolderTitleName ?: true)
    val showAddButton = (isEmptyFolder || (settings?.showFolderAddButton ?: true)) &&
        (isEmptyFolder || onAddMoreApps != null)
    val showReorderButton = if (isEmptyFolder) {
        true
    } else {
        (settings?.showFolderReorderButton ?: true) && folder.items.size > 1 && onReorderItems != null
    }
    val showCloseButton = isEmptyFolder || (settings?.showFolderCloseButton ?: true)
    val showTitleBar = showTitleName || showAddButton || showReorderButton || showCloseButton
    val visibleActionButtonCount =
        (if (showAddButton) 1 else 0) +
        (if (showReorderButton) 1 else 0) +
        (if (showCloseButton) 1 else 0)

    val coroutineScope = rememberCoroutineScope()
    var isClosing by remember { mutableStateOf(false) }

    // Focus requesters for D-pad / controller navigation inside the folder dialog
    val firstItemFocusRequester = remember { FocusRequester() }
    val closeButtonFocusRequester = remember { FocusRequester() }
    val addAppsButtonFocusRequester = remember { FocusRequester() }
    val rearrangeButtonFocusRequester = remember { FocusRequester() }

    val focusHeaderAction: () -> Boolean = {
        val target = when {
            showCloseButton -> closeButtonFocusRequester
            showReorderButton -> rearrangeButtonFocusRequester
            showAddButton -> addAppsButtonFocusRequester
            else -> null
        }
        if (target != null) {
            try {
                target.requestFocus()
                true
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }
    }

    val speedMult = AnimationHelper.getDurationMultiplier(animationSpeedMultiplier, enableAnimations)
    val isFolderAnimated = enableAnimations && speedMult > 0f && !folderAnimationType.equals("Instant", ignoreCase = true)

    val initialScale = if (!isFolderAnimated || folderAnimationType.equals("Fade", ignoreCase = true)) 1.0f else 0.35f
    val initialAlpha = if (!isFolderAnimated) 1.0f else 0.0f
    val scaleAnim = remember(folder.folderId) { Animatable(initialScale) }
    val alphaAnim = remember(folder.folderId) { Animatable(initialAlpha) }
    val backdropAnim = remember(folder.folderId) { Animatable(initialAlpha) }

    // Automatically request focus on the first item in the folder dialog upon opening
    LaunchedEffect(folder.folderId) {
        delay(60)
        try {
            if (folder.items.isNotEmpty()) {
                firstItemFocusRequester.requestFocus()
            } else {
                focusHeaderAction()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    LaunchedEffect(folder.folderId, folderAnimationType, isFolderAnimated) {
        if (isFolderAnimated) {
            launch {
                if (folderAnimationType.equals("Scale", ignoreCase = true)) {
                    val stiffness = when {
                        speedMult <= 0.5f -> 1400f
                        speedMult >= 1.5f -> 350f
                        else -> 700f
                    }
                    scaleAnim.animateTo(1.0f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness))
                } else {
                    scaleAnim.snapTo(1.0f)
                }
            }
            launch {
                val dur = (240 * speedMult).toInt().coerceAtLeast(1)
                alphaAnim.animateTo(1.0f, animationSpec = tween(durationMillis = dur))
            }
            launch {
                val dur = (200 * speedMult).toInt().coerceAtLeast(1)
                backdropAnim.animateTo(1.0f, animationSpec = tween(durationMillis = dur))
            }
        } else {
            scaleAnim.snapTo(1.0f)
            alphaAnim.snapTo(1.0f)
            backdropAnim.snapTo(1.0f)
        }
    }

    val dismissAnimated = {
        if (!isClosing) {
            isClosing = true
            if (isFolderAnimated) {
                coroutineScope.launch {
                    val dur = (160 * speedMult).toInt().coerceAtLeast(1)
                    launch {
                        if (folderAnimationType.equals("Scale", ignoreCase = true)) {
                            scaleAnim.animateTo(0.35f, animationSpec = tween(durationMillis = dur))
                        }
                    }
                    launch {
                        alphaAnim.animateTo(0.0f, animationSpec = tween(durationMillis = dur))
                    }
                    launch {
                        backdropAnim.animateTo(0.0f, animationSpec = tween(durationMillis = dur))
                    }
                    delay(dur.toLong())
                    onDismiss()
                }
            } else {
                onDismiss()
            }
        }
    }

    BackHandler(enabled = true) {
        dismissAnimated()
    }

    val safeSystemInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    Dialog(
        onDismissRequest = { dismissAnimated() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.let { w ->
                w.setDimAmount(0f)
                w.setBackgroundDrawableResource(android.R.color.transparent)
                w.setWindowAnimations(0)
                w.setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                w.setFlags(
                    android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                )
                WindowCompat.setDecorFitsSystemWindows(w, false)
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
            (view.parent as? android.view.View)?.fitsSystemWindows = false
            onDispose {}
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAnim.value * 0.45f))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { dismissAnimated() }
                    )
                }
        ) {
            val density = LocalDensity.current
            val layoutDirection = LocalLayoutDirection.current
            val fallbackOriginX = safeSystemInsets.getLeft(density, layoutDirection).toFloat()
            val fallbackOriginY = safeSystemInsets.getTop(density).toFloat()
            var containerOriginOnScreen by remember { mutableStateOf<Offset?>(null) }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(safeSystemInsets)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            containerOriginOnScreen = coords.localToScreen(Offset.Zero)
                        }
                    }
            ) {
                val safetyMarginDp = 16.dp
                val safetyMarginPx = with(density) { safetyMarginDp.roundToPx() }
                val layoutSpec = calculateFolderWindowLayout(
                    itemCount = folder.items.size,
                    configuredFolderColumns = configuredFolderColumns,
                    iconScalePercent = settings?.iconScalePercent ?: 100,
                    iconLabelFontSizeSp = settings?.iconLabelFontSizeSp ?: 11,
                    availableWidthDp = maxWidth,
                    availableHeightDp = maxHeight,
                    actionButtonCount = visibleActionButtonCount,
                    safetyMarginDp = safetyMarginDp,
                    enableLabelTextWrapping = settings?.enableLabelTextWrapping ?: true,
                    hasVisibleTitleBar = showTitleBar,
                    folderWindowHeightMode = settings?.folderWindowHeightMode ?: "ADAPTABLE",
                    folderWindowMaxRows = settings?.folderWindowMaxRows ?: 3
                )
                val resolvedOrigin = containerOriginOnScreen ?: Offset(fallbackOriginX, fallbackOriginY)
                val anchorCenterLocal = anchorBoundsInScreen?.center?.minus(resolvedOrigin)
                var cardTopLeftInContainer by remember { mutableStateOf(Offset.Zero) }

                Layout(
                    content = {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = LauncherUiShapes.getDialogShape(effectiveUiStyle),
                            tonalElevation = 12.dp,
                            modifier = Modifier
                                .testTag("folder_dialog")
                                .width(layoutSpec.cardWidthDp)
                                .onPlaced { coords ->
                                    cardTopLeftInContainer = coords.positionInParent()
                                }
                                .graphicsLayer {
                                    transformOrigin = calculateFolderScaleTransformOrigin(
                                        cardTopLeftPx = cardTopLeftInContainer,
                                        cardWidthPx = size.width,
                                        cardHeightPx = size.height,
                                        anchorCenterLocal = anchorCenterLocal
                                    )
                                    scaleX = scaleAnim.value
                                    scaleY = scaleAnim.value
                                    alpha = alphaAnim.value
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = { /* Consume clicks inside the dialog so backdrop does not dismiss */ }
                                    )
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = layoutSpec.cardHorizontalPaddingDp, vertical = 20.dp)
                            ) {
                                if (showTitleBar) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = if (showTitleName) Arrangement.SpaceBetween else Arrangement.End,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("folder_dialog_title_bar")
                                    ) {
                                        if (showTitleName) {
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("folder_dialog_title")
                                            )
                                        }
                                        if (visibleActionButtonCount > 0) {
                                            Row {
                                                if (showAddButton) {
                                                    val addInteraction = remember { MutableInteractionSource() }
                                                    val isAddFocused by addInteraction.collectIsFocusedAsState()

                                                    IconButton(
                                                        onClick = { onAddMoreApps?.invoke(folder) },
                                                        enabled = onAddMoreApps != null,
                                                        interactionSource = addInteraction,
                                                        modifier = Modifier
                                                            .testTag("folder_add_button")
                                                            .focusRequester(addAppsButtonFocusRequester)
                                                            .accessibleFocusBorder(shape = CircleShape, isFocused = isAddFocused)
                                                            .onPreviewKeyEvent { event ->
                                                                if (NavigationKeyHelper.isDirectionDown(event) && folder.items.isNotEmpty()) {
                                                                    try {
                                                                        firstItemFocusRequester.requestFocus()
                                                                        true
                                                                    } catch (e: Exception) {
                                                                        false
                                                                    }
                                                                } else false
                                                            }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Add,
                                                            contentDescription = stringResource(R.string.folder_add_apps_cd),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                if (showReorderButton) {
                                                    val rearrangeInteraction = remember { MutableInteractionSource() }
                                                    val isRearrangeFocused by rearrangeInteraction.collectIsFocusedAsState()
                                                    val canReorder = folder.items.size > 1 && onReorderItems != null

                                                    IconButton(
                                                        onClick = { showRearrangeDialog = true },
                                                        enabled = canReorder,
                                                        interactionSource = rearrangeInteraction,
                                                        modifier = Modifier
                                                            .testTag("folder_rearrange_button")
                                                            .focusRequester(rearrangeButtonFocusRequester)
                                                            .accessibleFocusBorder(shape = CircleShape, isFocused = isRearrangeFocused)
                                                            .onPreviewKeyEvent { event ->
                                                                if (NavigationKeyHelper.isDirectionDown(event) && folder.items.isNotEmpty()) {
                                                                    try {
                                                                        firstItemFocusRequester.requestFocus()
                                                                        true
                                                                    } catch (e: Exception) {
                                                                        false
                                                                    }
                                                                } else false
                                                            }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.SwapVert,
                                                            contentDescription = stringResource(R.string.folder_rearrange_apps_cd),
                                                            tint = if (canReorder) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                            }
                                                        )
                                                    }
                                                }
                                                if (showCloseButton) {
                                                    val closeInteraction = remember { MutableInteractionSource() }
                                                    val isCloseFocused by closeInteraction.collectIsFocusedAsState()

                                                    IconButton(
                                                        onClick = { dismissAnimated() },
                                                        interactionSource = closeInteraction,
                                                        modifier = Modifier
                                                            .testTag("folder_close_button")
                                                            .focusRequester(closeButtonFocusRequester)
                                                            .accessibleFocusBorder(shape = CircleShape, isFocused = isCloseFocused)
                                                            .onPreviewKeyEvent { event ->
                                                                if (NavigationKeyHelper.isDirectionDown(event) && folder.items.isNotEmpty()) {
                                                                    try {
                                                                        firstItemFocusRequester.requestFocus()
                                                                        true
                                                                    } catch (e: Exception) {
                                                                        false
                                                                    }
                                                                } else false
                                                            }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = stringResource(R.string.folder_close_cd),
                                                            tint = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))
                                }

                                if (folder.items.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.folder_empty_message),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(layoutSpec.effectiveColumns),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(layoutSpec.gridHorizontalSpacingDp),
                                        modifier = Modifier
                                            .testTag("folder_dialog_grid")
                                            .fillMaxWidth()
                                            .heightIn(max = layoutSpec.maxGridHeightDp)
                                    ) {
                                        itemsIndexed(
                                            items = folder.items,
                                            key = { index, item -> "${item.id}_${item.label}_$index" }
                                        ) { index, item ->
                                            val itemHasNotification = enableNotificationIndicators && item is LauncherShortcut.App && notificationPackages.contains(item.packageName)
                                            val isTopRow = (index < layoutSpec.effectiveColumns)

                                            FolderGridItem(
                                                item = item,
                                                settings = settings,
                                                hasNotification = itemHasNotification,
                                                iconSize = layoutSpec.effectiveIconBaseSizeDp,
                                                focusRequester = if (index == 0) firstItemFocusRequester else null,
                                                onDirectionalKey = { isUp, _, _, _ ->
                                                    if (isUp && isTopRow) {
                                                        focusHeaderAction()
                                                    } else {
                                                        false
                                                    }
                                                },
                                                onClick = {
                                                    onShortcutClick(item)
                                                    dismissAnimated()
                                                },
                                                onLongClick = {
                                                    selectedShortcutForContext = item
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { measurables, constraints ->
                    val placeable = measurables.first().measure(
                        constraints.copy(minWidth = 0, minHeight = 0)
                    )
                    val offset = calculateClampedFolderOffset(
                        containerWidthPx = constraints.maxWidth,
                        containerHeightPx = constraints.maxHeight,
                        cardWidthPx = placeable.width,
                        cardHeightPx = placeable.height,
                        safetyMarginPx = safetyMarginPx,
                        anchorCenterLocal = anchorCenterLocal,
                        locationSetting = settings?.folderWindowLocation ?: "ICON_CENTRED"
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(offset.x, offset.y)
                    }
                }
            }
        }
    }

    // Context Menu for an item inside the Folder
    selectedShortcutForContext?.let { shortcut ->
        FolderContextMenuDialog(
            shortcut = shortcut,
            context = context,
            uiStyle = effectiveUiStyle,
            hiddenAppShortcutKeys = settings?.hiddenAppShortcutKeys ?: emptySet(),
            onDismiss = { selectedShortcutForContext = null },
            onOpen = {
                onShortcutClick(it)
                dismissAnimated()
            },
            onRemoveRequest = {
                itemPendingRemoval = it
            },
            onRenamePinnedShortcutRequest = { sc ->
                pinnedShortcutToRename = sc
            },
            onHideAppShortcut = onHideAppShortcut,
            onResetAppShortcuts = onResetAppShortcuts
        )
    }

    // Modal dialog to rename a pinned shortcut inside the folder
    pinnedShortcutToRename?.let { shortcut ->
        com.example.ui.components.dialogs.RenamePinnedShortcutDialog(
            initialName = shortcut.label,
            uiStyle = effectiveUiStyle,
            onDismiss = { pinnedShortcutToRename = null },
            onSave = { newName ->
                onRenamePinnedShortcut?.invoke(shortcut.pinnedId, newName)
                pinnedShortcutToRename = null
            }
        )
    }

    // Confirmation Dialog before removing item from folder
    itemPendingRemoval?.let { shortcut ->
        FolderItemRemovalConfirmationDialog(
            shortcut = shortcut,
            folderName = folder.name,
            uiStyle = effectiveUiStyle,
            onConfirm = { onRemoveItem(it) },
            onDismiss = { itemPendingRemoval = null }
        )
    }

    if (showRearrangeDialog) {
        RearrangeFolderDialog(
            folder = folder,
            settings = settings,
            onDismiss = { showRearrangeDialog = false },
            onSaveLayout = { newOrder ->
                onReorderItems?.invoke(folder.folderId, newOrder)
                showRearrangeDialog = false
            }
        )
    }
}
