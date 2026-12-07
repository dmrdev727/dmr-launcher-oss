package com.example.ui.components.contextmenu

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.LauncherUiShapes

/**
 * Confirmation dialog for hiding an application from the app drawer.
 */
@Composable
fun HideAppConfirmationDialog(
    appName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    uiStyle: String = "Rounded"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.dialog_hide_app_title)) },
        text = { Text(stringResource(R.string.dialog_hide_app_msg, appName)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_hide), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Confirmation dialog for hiding a website shortcut.
 */
@Composable
fun HideWebShortcutConfirmationDialog(
    shortcutLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    uiStyle: String = "Rounded"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.dialog_hide_shortcut_title)) },
        text = { Text(stringResource(R.string.dialog_hide_shortcut_msg, shortcutLabel)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_hide), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Confirmation dialog for hiding a pinned shortcut.
 */
@Composable
fun HidePinnedShortcutConfirmationDialog(
    shortcutLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    uiStyle: String = "Rounded"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.dialog_hide_shortcut_title)) },
        text = { Text(stringResource(R.string.dialog_hide_shortcut_msg, shortcutLabel)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_hide), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Dialog to create a new category directly from the context menu.
 */
@Composable
fun CreateCategoryFromContextDialog(
    onDismiss: () -> Unit,
    onCategoryCreated: (name: String) -> Unit,
    uiStyle: String = "Rounded"
) {
    var newCategoryInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        title = { Text(stringResource(R.string.drawer_add_category)) },
        text = {
            OutlinedTextField(
                value = newCategoryInput,
                onValueChange = { newCategoryInput = it },
                label = { Text(stringResource(R.string.drawer_category_name_placeholder)) },
                placeholder = { Text(stringResource(R.string.category_dialog_name_placeholder_example)) },
                singleLine = true,
                shape = LauncherUiShapes.getPillShape(uiStyle),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val name = newCategoryInput.trim()
                    if (name.isNotBlank()) {
                        onCategoryCreated(name)
                    }
                },
                enabled = newCategoryInput.isNotBlank()
            ) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
