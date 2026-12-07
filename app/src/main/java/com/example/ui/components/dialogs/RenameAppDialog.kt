package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LauncherUiShapes

/**
 * Material 3 modal dialogue allowing the user to customise or reset the display name
 * of an installed application from the App Drawer context menu.
 *
 * The edited name is reflected consistently across the App Drawer, Dock, Folders, and Search,
 * while Search continues matching both the custom name and [originalName].
 */
@Composable
fun RenameAppDialog(
    initialName: String,
    originalName: String,
    uiStyle: String = "Rounded",
    onDismiss: () -> Unit,
    onSave: (newName: String) -> Unit,
    onReset: () -> Unit
) {
    var renameInputText by remember(initialName) { mutableStateOf(initialName) }
    val hasCustomName = initialName.trim() != originalName.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        modifier = Modifier.testTag("rename_app_dialog"),
        title = { Text(stringResource(R.string.dialog_rename_app_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = renameInputText,
                    onValueChange = { renameInputText = it },
                    label = { Text(stringResource(R.string.dialog_rename_app_label)) },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(uiStyle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_app_text_field")
                )
                if (hasCustomName) {
                    Text(
                        text = stringResource(R.string.dialog_rename_app_original_format, originalName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .testTag("rename_app_original_hint")
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasCustomName) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("rename_app_reset_button")
                    ) {
                        Text(stringResource(R.string.action_reset))
                    }
                }
                Button(
                    onClick = {
                        val trimmed = renameInputText.trim()
                        if (trimmed.isNotBlank()) {
                            onSave(trimmed)
                        }
                    },
                    enabled = renameInputText.trim().isNotBlank(),
                    modifier = Modifier.testTag("rename_app_save_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("rename_app_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
