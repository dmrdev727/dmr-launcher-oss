package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LauncherUiShapes

/**
 * Material 3 modal dialogue presented on fresh app installations asking the user whether
 * they want to pre-populate their Dock with standard utility applications (Phone, Messages,
 * Browser, Camera) or start with a clean empty Dock.
 *
 * All user-facing text strings dynamically follow the active language setting by resolving
 * through [stringResource], enabling immediate re-composition and translation when switching
 * between British English, Japanese, and system default locales.
 */
@Composable
fun DockSetupConfirmationDialog(
    uiStyle: String = "Rounded",
    onConfirmPopulate: () -> Unit,
    onKeepEmpty: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onKeepEmpty,
        shape = LauncherUiShapes.getDialogShape(uiStyle),
        icon = {
            Icon(
                imageVector = Icons.Default.Apps,
                contentDescription = stringResource(R.string.dock_setup_icon_content_description),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.dock_setup_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.dock_setup_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmPopulate,
                modifier = Modifier.testTag("dock_setup_populate_button")
            ) {
                Text(stringResource(R.string.dock_setup_action_populate))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onKeepEmpty,
                modifier = Modifier.testTag("dock_setup_keep_empty_button")
            ) {
                Text(stringResource(R.string.dock_setup_action_keep_empty))
            }
        }
    )
}

