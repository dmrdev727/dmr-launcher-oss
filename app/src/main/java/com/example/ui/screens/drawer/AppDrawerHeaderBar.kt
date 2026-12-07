package com.example.ui.screens.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppCategoryEntity
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.theme.LauncherUiShapes
import com.example.util.NavigationKeyHelper

/**
 * Top header card for the App Drawer with optional search button,
 * scrollable category tabs, and settings shortcut.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerHeaderBar(
    categoryTabList: List<String>,
    selectedTabIndex: Int,
    categories: List<AppCategoryEntity>,
    searchPosition: String,
    uiStyle: String = "Rounded",
    onCategoryClick: (categoryName: String) -> Unit,
    onCategoryLongClick: (AppCategoryEntity) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnHome: () -> Unit = {},
    headerFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = LauncherUiShapes.getContainerShape(uiStyle),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (searchPosition == "TOP") {
                val searchInteractionSource = remember { MutableInteractionSource() }
                val isSearchFocused by searchInteractionSource.collectIsFocusedAsState()
                IconButton(
                    onClick = onOpenSearch,
                    interactionSource = searchInteractionSource,
                    modifier = Modifier
                        .padding(start = 4.dp, end = 0.dp)
                        .onPreviewKeyEvent { event ->
                            if (NavigationKeyHelper.isDirectionUp(event)) {
                                onReturnHome()
                                true
                            } else if (NavigationKeyHelper.isSelectAction(event)) {
                                onOpenSearch()
                                true
                            } else {
                                false
                            }
                        }
                        .accessibleFocusBorder(shape = CircleShape, isFocused = isSearchFocused)
                        .testTag("app_drawer_top_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (categoryTabList.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    edgePadding = if (searchPosition == "TOP") 4.dp else 12.dp,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = {},
                    modifier = Modifier.weight(1f)
                ) {
                    categoryTabList.forEachIndexed { index, catName ->
                        val isSelected = index == selectedTabIndex
                        val categoryEntity = categories.find { it.name == catName }
                        val tabInteractionSource = remember { MutableInteractionSource() }
                        val isTabFocused by tabInteractionSource.collectIsFocusedAsState()
                        val tabFocusModifier = if (headerFocusRequester != null && isSelected) Modifier.focusRequester(headerFocusRequester) else Modifier
                        val tabShape = LauncherUiShapes.getItemShape(uiStyle)
                        val displayTabName = when (catName) {
                            "All Apps" -> stringResource(R.string.drawer_tab_all_apps)
                            "Uncategorised" -> stringResource(R.string.drawer_tab_uncategorised)
                            else -> catName
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .then(tabFocusModifier)
                                .onPreviewKeyEvent { event ->
                                    if (NavigationKeyHelper.isDirectionUp(event)) {
                                        onReturnHome()
                                        true
                                    } else if (NavigationKeyHelper.isSelectAction(event)) {
                                        onCategoryClick(catName)
                                        true
                                    } else if (NavigationKeyHelper.isContextOrMenuAction(event)) {
                                        if (categoryEntity != null) {
                                            onCategoryLongClick(categoryEntity)
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .accessibleFocusBorder(shape = tabShape, isFocused = isTabFocused)
                                .clip(tabShape)
                                .combinedClickable(
                                    interactionSource = tabInteractionSource,
                                    indication = null,
                                    onClick = { onCategoryClick(catName) },
                                    onLongClick = {
                                        if (categoryEntity != null) {
                                            onCategoryLongClick(categoryEntity)
                                        }
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayTabName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            val settingsInteractionSource = remember { MutableInteractionSource() }
            val isSettingsFocused by settingsInteractionSource.collectIsFocusedAsState()
            IconButton(
                onClick = onOpenSettings,
                interactionSource = settingsInteractionSource,
                modifier = Modifier
                    .padding(start = 0.dp, end = 4.dp)
                    .onPreviewKeyEvent { event ->
                        if (NavigationKeyHelper.isDirectionUp(event)) {
                            onReturnHome()
                            true
                        } else if (NavigationKeyHelper.isSelectAction(event)) {
                            onOpenSettings()
                            true
                        } else {
                            false
                        }
                    }
                    .accessibleFocusBorder(shape = CircleShape, isFocused = isSettingsFocused)
                    .testTag("app_drawer_top_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
