package com.example.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.DockSlotContent
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.ui.components.folder.FolderFloatingDragOverlay
import com.example.ui.components.folder.FolderReorderDropPlaceholder
import com.example.ui.components.folder.FolderReorderItemCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Folder Edit View displaying the current layout and locations of all icons in a Dock Folder.
 * Allows users to drag and drop icons smoothly into their desired order and save the new layout
 * with a confirmation dialogue.
 */
@Composable
fun RearrangeFolderDialog(
    folder: DockSlotContent.Folder,
    settings: LauncherSettings? = null,
    onDismiss: () -> Unit,
    onSaveLayout: (reorderedItems: List<LauncherShortcut>) -> Unit
) {
    var items by remember(folder) { mutableStateOf(folder.items) }
    var showConfirmationDialog by remember { mutableStateOf(false) }

    val effectiveUiStyle = settings?.uiStyle ?: "Rounded"

    val configuredFolderColumns = (settings?.folderColumns ?: 3).coerceIn(1, 10)
    val folderColumns = if (items.isNotEmpty()) {
        minOf(items.size, configuredFolderColumns)
    } else {
        configuredFolderColumns
    }

    val gridState = rememberLazyGridState()

    var draggedItem by remember { mutableStateOf<LauncherShortcut?>(null) }
    var draggedItemId by remember { mutableStateOf<String?>(null) }
    var currentDragOffsetInContainer by remember { mutableStateOf(Offset.Zero) }
    var dragCardSize by remember { mutableStateOf(Size.Zero) }

    var containerWindowBounds by remember { mutableStateOf(Rect.Zero) }
    val itemWindowBounds = remember { mutableStateMapOf<String, Rect>() }

    val density = LocalDensity.current

    // Function to calculate grid slot underneath current drag input using live visible items geometry
    fun checkAndReorderToCurrentPosition(currentId: String) {
        if (items.isEmpty()) return

        val visible = gridState.layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return

        val cardWidth = if (dragCardSize.width > 0f) dragCardSize.width else 100f
        val cardHeight = if (dragCardSize.height > 0f) dragCardSize.height else 100f
        val currentCenterInContainer = currentDragOffsetInContainer + Offset(cardWidth / 2f, cardHeight / 2f)

        // Find the visible item whose center is closest to currentCenterInContainer in the grid viewport
        val closestItem = visible.minByOrNull { info ->
            val itemCenterX = info.offset.x + (info.size.width / 2f)
            val itemCenterY = info.offset.y + (info.size.height / 2f)
            val dx = itemCenterX - currentCenterInContainer.x
            val dy = itemCenterY - currentCenterInContainer.y
            (dx * dx) + (dy * dy)
        }

        if (closestItem != null) {
            val targetIndex = closestItem.index.coerceIn(0, items.size - 1)
            val fromIndex = items.indexOfFirst { it.id == currentId }
            if (fromIndex != -1 && targetIndex != fromIndex) {
                val mutable = items.toMutableList()
                val moved = mutable.removeAt(fromIndex)
                mutable.add(targetIndex, moved)
                items = mutable
            }
        }
    }

    // Auto-scroll loop when the dragged icon is held near the top or bottom of the grid
    LaunchedEffect(draggedItemId) {
        val currentId = draggedItemId ?: return@LaunchedEffect
        while (isActive && draggedItemId == currentId) {
            val scrollThresholdPx = with(density) { 56.dp.toPx() }
            val containerHeight = containerWindowBounds.height
            if (containerHeight > 0f) {
                val cardH = if (dragCardSize.height > 0f) dragCardSize.height else with(density) { 84.dp.toPx() }
                val dragCenterY = currentDragOffsetInContainer.y + (cardH / 2f)

                val scrollDelta = when {
                    dragCenterY < scrollThresholdPx -> {
                        val factor = ((scrollThresholdPx - dragCenterY) / scrollThresholdPx).coerceIn(0.1f, 2.0f)
                        -10f * factor * density.density
                    }
                    dragCenterY > containerHeight - scrollThresholdPx -> {
                        val factor = ((dragCenterY - (containerHeight - scrollThresholdPx)) / scrollThresholdPx).coerceIn(0.1f, 2.0f)
                        10f * factor * density.density
                    }
                    else -> 0f
                }

                if (scrollDelta != 0f) {
                    gridState.scrollBy(scrollDelta)
                    checkAndReorderToCurrentPosition(currentId)
                }
            }
            delay(16L)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = LauncherUiShapes.getDialogShape(effectiveUiStyle),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .padding(horizontal = 4.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.rearrange_folder_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = pluralStringResource(R.plurals.rearrange_folder_subtitle, items.size, folder.name, items.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.rearrange_folder_instructions),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                // Interactive drag-and-drop grid container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 520.dp)
                        .onGloballyPositioned { coordinates ->
                            containerWindowBounds = coordinates.boundsInWindow()
                        }
                        .pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    val visible = gridState.layoutInfo.visibleItemsInfo
                                    val match = visible.find { info ->
                                        offset.x >= info.offset.x &&
                                                offset.x <= info.offset.x + info.size.width &&
                                                offset.y >= info.offset.y &&
                                                offset.y <= info.offset.y + info.size.height
                                    }
                                    if (match != null && match.index in items.indices) {
                                        val shortcut = items[match.index]
                                        draggedItem = shortcut
                                        draggedItemId = shortcut.id
                                        dragCardSize = Size(match.size.width.toFloat(), match.size.height.toFloat())
                                        currentDragOffsetInContainer = Offset(match.offset.x.toFloat(), match.offset.y.toFloat())
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (draggedItemId != null) {
                                        change.consume()
                                        currentDragOffsetInContainer += dragAmount
                                        checkAndReorderToCurrentPosition(draggedItemId!!)
                                    }
                                },
                                onDragEnd = {
                                    draggedItemId = null
                                    draggedItem = null
                                },
                                onDragCancel = {
                                    draggedItemId = null
                                    draggedItem = null
                                }
                            )
                        }
                ) {
                    if (items.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.folder_empty_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(folderColumns),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                        ) {
                            itemsIndexed(
                                items = items,
                                key = { index, shortcut -> "${shortcut.id}_$index" }
                            ) { index, shortcut ->
                                val isBeingDragged = draggedItemId == shortcut.id

                                Box(
                                    modifier = Modifier
                                        .onGloballyPositioned { coordinates ->
                                            if (coordinates.isAttached) {
                                                val b = coordinates.boundsInWindow()
                                                if (b.width > 0 && b.height > 0) {
                                                    if (!isBeingDragged) {
                                                        itemWindowBounds[shortcut.id] = b
                                                    }
                                                    if (dragCardSize == Size.Zero) {
                                                        dragCardSize = b.size
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    if (isBeingDragged) {
                                        FolderReorderDropPlaceholder(
                                            cardHeight = dragCardSize.height
                                        )
                                    } else {
                                        FolderReorderItemCard(
                                            shortcut = shortcut,
                                            index = index,
                                            totalItems = items.size,
                                            settings = settings,
                                            onMoveEarlier = {
                                                if (index > 0) {
                                                    val mutable = items.toMutableList()
                                                    val item = mutable.removeAt(index)
                                                    mutable.add(index - 1, item)
                                                    items = mutable
                                                }
                                            },
                                            onMoveLater = {
                                                if (index < items.size - 1) {
                                                    val mutable = items.toMutableList()
                                                    val item = mutable.removeAt(index)
                                                    mutable.add(index + 1, item)
                                                    items = mutable
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating Dragged Card Overlay
                    if (draggedItemId != null && draggedItem != null && dragCardSize.width > 0f) {
                        FolderFloatingDragOverlay(
                            item = draggedItem!!,
                            dragCardSize = dragCardSize,
                            dragOffset = currentDragOffsetInContainer,
                            settings = settings
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Action buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }

                    Button(
                        onClick = { showConfirmationDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.rearrange_folder_save_layout))
                    }
                }
            }
        }
    }

    // Confirmation dialogue before applying updated layout
    if (showConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmationDialog = false },
            shape = LauncherUiShapes.getDialogShape(effectiveUiStyle),
            title = {
                Text(stringResource(R.string.rearrange_folder_confirm_title))
            },
            text = {
                Text(stringResource(R.string.rearrange_folder_confirm_message, folder.name))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmationDialog = false
                        onSaveLayout(items)
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmationDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
