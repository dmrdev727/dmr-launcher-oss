package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.PinnedShortcutEntity
import com.example.ui.components.getAdaptiveIconShape
import com.example.ui.theme.LauncherUiShapes
import com.example.util.PinnedShortcutHelper

/**
 * Pinned Shortcuts Management Screen:
 * Accessible from DMR Launcher Settings Menu.
 * Allows viewing, renaming, hiding/unhiding, and deleting pinned shortcuts
 * (Progressive Web Apps and deep app links created via 'Add to Home screen').
 *
 * All user-facing terminology strictly follows British English.
 */
@Composable
fun PinnedShortcutsScreen(
    pinnedShortcuts: List<PinnedShortcutEntity>,
    settings: LauncherSettings,
    onToggleHide: (id: Long, hide: Boolean) -> Unit,
    onRenameShortcut: (id: Long, newLabel: String) -> Unit,
    onDeleteShortcut: (id: Long) -> Unit,
    onBackClick: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val clearFocusAndHideKeyboard = {
        try {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        } catch (_: Exception) {}
    }

    BackHandler {
        clearFocusAndHideKeyboard()
        onBackClick()
    }

    var shortcutToRename by remember { mutableStateOf<PinnedShortcutEntity?>(null) }
    var shortcutToDelete by remember { mutableStateOf<PinnedShortcutEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val containerShape = LauncherUiShapes.getContainerShape(settings.uiStyle)
    val itemShape = LauncherUiShapes.getItemShape(settings.uiStyle)
    val iconShape = remember(settings.adaptiveIconShape) {
        getAdaptiveIconShape(settings.adaptiveIconShape)
    }

    Column(
        modifier = Modifier
            .testTag("pinned_shortcuts_screen")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        // --- Top Bar ---
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("pinned_shortcuts_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.pinned_shortcuts_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = pluralStringResource(R.plurals.pinned_shortcuts_total, pinnedShortcuts.size, pinnedShortcuts.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Information Card
            item(key = "info_card") {
                Card(
                    shape = containerShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(24.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.pinned_shortcuts_info),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (pinnedShortcuts.isEmpty()) {
                item(key = "empty_state") {
                    Card(
                        shape = containerShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = stringResource(R.string.pinned_shortcuts_empty_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = stringResource(R.string.pinned_shortcuts_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = pinnedShortcuts,
                    key = { _, shortcut -> "pinned_${shortcut.id}" }
                ) { _, shortcut ->
                    val iconBitmap = remember(shortcut.iconPath) {
                        PinnedShortcutHelper.getOrLoadShortcutIconBitmap(shortcut.iconPath)
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = itemShape,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pinned_shortcut_item_${shortcut.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            // Icon Preview
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(iconShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap.asImageBitmap(),
                                        contentDescription = shortcut.label,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = shortcut.label.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            // Text details
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = shortcut.label,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (shortcut.appName.isNotBlank()) {
                                        Text(
                                            text = shortcut.appName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Active / Hidden pill badge
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (shortcut.isHidden) {
                                                    MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                                } else {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                }
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (shortcut.isHidden) {
                                                stringResource(R.string.pinned_shortcuts_status_hidden)
                                            } else {
                                                stringResource(R.string.pinned_shortcuts_status_active)
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 10.sp
                                            ),
                                            color = if (shortcut.isHidden) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                }
                            }

                            // Actions
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Toggle Hide / Unhide
                                IconButton(
                                    onClick = { onToggleHide(shortcut.id, !shortcut.isHidden) },
                                    modifier = Modifier.testTag("toggle_hide_pinned_shortcut_${shortcut.id}")
                                ) {
                                    Icon(
                                        imageVector = if (shortcut.isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (shortcut.isHidden) {
                                            stringResource(R.string.pinned_shortcuts_action_unhide)
                                        } else {
                                            stringResource(R.string.pinned_shortcuts_action_hide)
                                        },
                                        tint = if (shortcut.isHidden) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                // Edit Label
                                IconButton(
                                    onClick = {
                                        shortcutToRename = shortcut
                                        renameInput = shortcut.label
                                    },
                                    modifier = Modifier.testTag("edit_pinned_shortcut_${shortcut.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.pinned_shortcuts_action_edit),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Delete / Unpin
                                IconButton(
                                    onClick = { shortcutToDelete = shortcut },
                                    modifier = Modifier.testTag("delete_pinned_shortcut_${shortcut.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.pinned_shortcuts_action_remove),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Edit Label Dialog ---
    shortcutToRename?.let { shortcut ->
        AlertDialog(
            onDismissRequest = {
                clearFocusAndHideKeyboard()
                shortcutToRename = null
            },
            shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
            title = {
                Text(
                    text = stringResource(R.string.pinned_shortcuts_dialog_edit_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.pinned_shortcuts_dialog_edit_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        shape = LauncherUiShapes.getItemShape(settings.uiStyle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_pinned_shortcut_text_field")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameInput.trim()
                        if (trimmed.isNotBlank()) {
                            onRenameShortcut(shortcut.id, trimmed)
                        }
                        clearFocusAndHideKeyboard()
                        shortcutToRename = null
                    },
                    modifier = Modifier.testTag("save_pinned_shortcut_label_button")
                ) {
                    Text(stringResource(R.string.action_save), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        clearFocusAndHideKeyboard()
                        shortcutToRename = null
                    }
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // --- Remove Confirmation Dialog ---
    shortcutToDelete?.let { shortcut ->
        AlertDialog(
            onDismissRequest = { shortcutToDelete = null },
            shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
            title = {
                Text(
                    text = stringResource(R.string.pinned_shortcuts_dialog_delete_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.pinned_shortcuts_dialog_delete_desc, shortcut.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteShortcut(shortcut.id)
                        shortcutToDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_pinned_shortcut_button")
                ) {
                    Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { shortcutToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
