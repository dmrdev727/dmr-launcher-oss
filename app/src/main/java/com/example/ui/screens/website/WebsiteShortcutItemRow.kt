package com.example.ui.screens.website

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.components.accessibleFocusBorder
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.WebsiteShortcutEntity
import com.example.ui.theme.parseHexColor

/**
 * Modular row composable displaying an individual existing website shortcut card with
 * icon, title, target URL, category badge, edit action, and delete action.
 */
@Composable
fun WebsiteShortcutItemRow(
    shortcut: WebsiteShortcutEntity,
    categoryName: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shortcutColor = parseHexColor(shortcut.iconColorHex, MaterialTheme.colorScheme.primary)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(shortcutColor)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = shortcut.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (categoryName != null) {
                    val displayCatName = if (categoryName == "Uncategorised") {
                        stringResource(R.string.drawer_tab_uncategorised)
                    } else {
                        categoryName
                    }
                    Text(
                        text = stringResource(R.string.website_shortcuts_category_prefix, displayCatName),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row {
                val editInteraction = remember { MutableInteractionSource() }
                val isEditFocused by editInteraction.collectIsFocusedAsState()

                IconButton(
                    onClick = onEdit,
                    interactionSource = editInteraction,
                    modifier = Modifier.accessibleFocusBorder(shape = CircleShape, isFocused = isEditFocused)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.action_edit_shortcut),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                val deleteInteraction = remember { MutableInteractionSource() }
                val isDeleteFocused by deleteInteraction.collectIsFocusedAsState()

                IconButton(
                    onClick = onDelete,
                    interactionSource = deleteInteraction,
                    modifier = Modifier.accessibleFocusBorder(shape = CircleShape, isFocused = isDeleteFocused)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
