package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.LauncherUiShapes

import androidx.compose.ui.res.stringResource
import com.example.R

/**
 * Material 3 modal dialogue allowing the user to customise the label of a pinned shortcut.
 * Accessible from long press context menus across Home Screen, Folders, App Drawer, and Search.
 */
@Composable
fun RenamePinnedShortcutDialog(
    initialName: String,
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onSave: (newName: String) -> Unit
) {
    var renameInputText by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.dialog_rename_shortcut_title)) },
        text = {
            OutlinedTextField(
                value = renameInputText,
                onValueChange = { renameInputText = it },
                label = { Text(stringResource(R.string.dialog_rename_shortcut_label)) },
                singleLine = true,
                shape = LauncherUiShapes.getPillShape(uiStyle),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_pinned_shortcut_text_field")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = renameInputText.trim()
                    if (trimmed.isNotBlank()) {
                        onSave(trimmed)
                    }
                },
                modifier = Modifier.testTag("rename_pinned_shortcut_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("rename_pinned_shortcut_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
