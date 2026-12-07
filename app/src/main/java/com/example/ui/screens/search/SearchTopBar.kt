package com.example.ui.screens.search

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.theme.LauncherUiShapes
import com.example.util.NavigationKeyHelper

/**
 * Top app bar with search input field, clear button, and back navigation.
 */
@Composable
fun SearchTopBar(
    searchQuery: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onSearchSubmit: () -> Unit,
    uiStyle: String = "Rounded",
    onNavigateDown: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val backInteractionSource = remember { MutableInteractionSource() }
        val isBackFocused by backInteractionSource.collectIsFocusedAsState()
        IconButton(
            onClick = onBackClick,
            interactionSource = backInteractionSource,
            modifier = Modifier
                .onPreviewKeyEvent { event ->
                    if (NavigationKeyHelper.isSelectAction(event)) {
                        onBackClick()
                        true
                    } else if (NavigationKeyHelper.isDirectionDown(event)) {
                        onNavigateDown?.invoke()
                        true
                    } else {
                        false
                    }
                }
                .accessibleFocusBorder(shape = CircleShape, isFocused = isBackFocused)
                .testTag("search_back_button")
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            modifier = Modifier
                .weight(1f)
                .testTag("search_input_field")
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (NavigationKeyHelper.isDirectionDown(event)) {
                        onNavigateDown?.invoke()
                        true
                    } else if (NavigationKeyHelper.isDirectionUp(event)) {
                        onBackClick()
                        true
                    } else if (NavigationKeyHelper.isBackAction(event)) {
                        onBackClick()
                        true
                    } else {
                        false
                    }
                },
            singleLine = true,
            shape = LauncherUiShapes.getPillShape(uiStyle),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    val clearInteractionSource = remember { MutableInteractionSource() }
                    val isClearFocused by clearInteractionSource.collectIsFocusedAsState()
                    IconButton(
                        onClick = { onQueryChange("") },
                        interactionSource = clearInteractionSource,
                        modifier = Modifier
                            .onPreviewKeyEvent { event ->
                                if (NavigationKeyHelper.isSelectAction(event)) {
                                    onQueryChange("")
                                    true
                                } else if (NavigationKeyHelper.isDirectionDown(event)) {
                                    onNavigateDown?.invoke()
                                    true
                                } else {
                                    false
                                }
                            }
                            .accessibleFocusBorder(shape = CircleShape, isFocused = isClearFocused)
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { onSearchSubmit() }
            )
        )
    }
}
