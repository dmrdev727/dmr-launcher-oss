package com.example.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LauncherUiShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LauncherSettings
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.components.getAdaptiveIconShape
import com.example.util.NavigationKeyHelper
import com.example.util.WebSearchHelper

/**
 * Row item for launching a direct web search query or URL.
 * Follows the user's selected Icon Shape setting.
 */
@Composable
fun SearchDirectWebActionItem(
    query: String,
    settings: LauncherSettings = LauncherSettings(),
    focusRequester: FocusRequester? = null,
    onDirectionalKey: ((isUp: Boolean, isDown: Boolean) -> Boolean)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconShape = remember(settings.adaptiveIconShape, settings.enableAdaptiveIcons) {
        getAdaptiveIconShape(settings.adaptiveIconShape, settings.enableAdaptiveIcons)
    }
    val isUrl = WebSearchHelper.isDirectUrl(query)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = LauncherUiShapes.getItemShape(settings.uiStyle)
    val focusMod = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(focusMod)
            .onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectAction(event)) {
                    onClick()
                    true
                } else {
                    val isUp = NavigationKeyHelper.isDirectionUp(event)
                    val isDown = NavigationKeyHelper.isDirectionDown(event)
                    if (isUp || isDown) {
                        onDirectionalKey?.invoke(isUp, isDown) ?: false
                    } else {
                        false
                    }
                }
            }
            .accessibleFocusBorder(shape = shape, isFocused = isFocused, highlightBackground = true)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(iconShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isUrl) Icons.Default.OpenInBrowser else Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isUrl) stringResource(R.string.search_open_url_format, query) else stringResource(R.string.search_web_for_query, query),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isUrl) stringResource(R.string.search_direct_web_link) else stringResource(R.string.search_in_default_browser),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
