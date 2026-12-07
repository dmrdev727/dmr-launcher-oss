package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.WebsiteShortcutEntity
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.screens.website.CreateWebsiteShortcutCard
import com.example.ui.screens.website.EditWebsiteShortcutDialog
import com.example.ui.screens.website.WebsiteShortcutItemRow

/**
 * Website Shortcut Management Menu:
 * Accessed from DMR Launcher Settings Menu.
 * Allows creating, editing, managing, and deleting Website Shortcuts with custom icon colours and category assignment.
 *
 * Implements a unified scrolling layout where the "Create New Website Shortcut" menu card scrolls naturally
 * alongside the list of existing website shortcuts when the user scrolls down, maximising screen space for
 * the list of existing websites.
 */
@Composable
fun WebsiteShortcutsScreen(
    shortcuts: List<WebsiteShortcutEntity>,
    categories: List<AppCategoryEntity> = emptyList(),
    allShortcuts: List<LauncherShortcut> = emptyList(),
    onAddShortcut: (title: String, url: String, colorHex: String, categoryId: Long?) -> Unit,
    onUpdateShortcut: (id: Long, title: String, url: String, colorHex: String, categoryId: Long?) -> Unit = { _, _, _, _, _ -> },
    onDeleteShortcut: (id: Long) -> Unit,
    settings: LauncherSettings = LauncherSettings(),
    onRecordRecentColor: (String) -> Unit = {},
    onBackClick: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Dismiss soft keyboard and release focus when navigating back or performing actions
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
        onBackClick()
    }

    var editingShortcut by remember { mutableStateOf<WebsiteShortcutEntity?>(null) }

    val shortcutCategoryMap = remember(allShortcuts) {
        allShortcuts.filterIsInstance<LauncherShortcut.WebShortcut>()
            .associate { it.webId to it.categoryId }
    }

    val categoryNameMap = remember(categories) {
        categories.associate { it.id to it.name }
    }

    Column(
        modifier = Modifier
            .testTag("website_shortcuts_screen")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        // Persistent Top Header Bar anchored at the top
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            val isBackFocused by backInteraction.collectIsFocusedAsState()

            IconButton(
                onClick = {
                    clearFocusAndHideKeyboard()
                    onBackClick()
                },
                interactionSource = backInteraction,
                modifier = Modifier.accessibleFocusBorder(shape = CircleShape, isFocused = isBackFocused)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.website_shortcuts_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Single Unified LazyColumn: Create Menu scrolls up smoothly with Existing Websites
        val distinctShortcuts = remember(shortcuts) { shortcuts.distinctBy { it.id } }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("website_shortcuts_scroll_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Item 1: Create New Website Shortcut Card (scrolls with the list)
            item(key = "create_shortcut_card") {
                CreateWebsiteShortcutCard(
                    settings = settings,
                    categories = categories,
                    categoryNameMap = categoryNameMap,
                    onAddShortcut = onAddShortcut,
                    onClearFocus = clearFocusAndHideKeyboard,
                    onRecordRecentColor = onRecordRecentColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Item 2: Section Header for Existing Websites
            item(key = "existing_websites_header") {
                Text(
                    text = pluralStringResource(R.plurals.website_shortcuts_existing_header, shortcuts.size, shortcuts.size),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                )
            }

            // Item 3: Empty State Notice or List of Shortcuts
            if (shortcuts.isEmpty()) {
                item(key = "empty_shortcuts_notice") {
                    Text(
                        text = stringResource(R.string.website_shortcuts_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                    )
                }
            } else {
                itemsIndexed(distinctShortcuts, key = { index, shortcut -> "web_sc_${index}_${shortcut.id}" }) { _, shortcut ->
                    val catId = shortcutCategoryMap[shortcut.id]
                    val categoryName = if (catId != null) categoryNameMap[catId] else null

                    WebsiteShortcutItemRow(
                        shortcut = shortcut,
                        categoryName = categoryName,
                        onEdit = {
                            clearFocusAndHideKeyboard()
                            editingShortcut = shortcut
                        },
                        onDelete = { onDeleteShortcut(shortcut.id) }
                    )
                }
            }
        }
    }

    // Modal Edit Shortcut Dialog
    editingShortcut?.let { target ->
        EditWebsiteShortcutDialog(
            shortcut = target,
            initialCategoryId = shortcutCategoryMap[target.id],
            settings = settings,
            categories = categories,
            categoryNameMap = categoryNameMap,
            onConfirm = { id, title, url, colorHex, categoryId ->
                clearFocusAndHideKeyboard()
                onUpdateShortcut(id, title, url, colorHex, categoryId)
                editingShortcut = null
            },
            onDismiss = {
                clearFocusAndHideKeyboard()
                editingShortcut = null
            },
            onRecordRecentColor = onRecordRecentColor
        )
    }
}
