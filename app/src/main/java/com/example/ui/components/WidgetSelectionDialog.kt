package com.example.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.ui.screens.home.widgetSlotBadgeLabel
import com.example.ui.theme.LauncherUiShapes

data class WidgetItem(
    val appName: String,
    val widgetName: String,
    val providerInfo: AppWidgetProviderInfo,
    val appIconDrawable: android.graphics.drawable.Drawable?,
    val cellCols: Int,
    val cellRows: Int,
    val isConfigurable: Boolean
)

@Composable
fun WidgetSelectionDialog(
    settings: LauncherSettings,
    appWidgetHost: AppWidgetHost,
    targetSlotIndex: Int? = null,
    deleteFromHostOnRemove: Boolean = true,
    onDismiss: () -> Unit,
    onWidgetSelected: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onRequestSelectProvider: (AppWidgetProviderInfo, targetSlotIndex: Int?) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    // Load available Home-screen widget items, filtering out hidden-from-picker providers
    val widgetItems = remember(context) {
        val providers = try {
            appWidgetManager.installedProviders
        } catch (e: Exception) {
            emptyList<AppWidgetProviderInfo>()
        }
        val pm = context.packageManager
        providers
            .filter { info ->
                val supportsHome = info.widgetCategory == 0 ||
                    (info.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0
                val hideFromPicker = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_HIDE_FROM_PICKER) != 0
                supportsHome && !hideFromPicker
            }
            .map { info ->
                val appLabel = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString()
                } catch (e: Exception) {
                    info.provider.packageName
                }
                val widgetLabel = try {
                    info.loadLabel(pm)
                } catch (e: Exception) {
                    resources.getString(R.string.widget_default_label)
                }
                val cols = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
                    info.targetCellWidth.coerceIn(1, 6)
                } else {
                    ((info.minWidth + 30) / 70).coerceIn(1, 5)
                }
                val rows = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
                    info.targetCellHeight.coerceIn(1, 6)
                } else {
                    ((info.minHeight + 30) / 70).coerceIn(1, 5)
                }
                WidgetItem(
                    appName = appLabel,
                    widgetName = widgetLabel,
                    providerInfo = info,
                    appIconDrawable = null,
                    cellCols = cols,
                    cellRows = rows,
                    isConfigurable = info.configure != null
                )
            }
            .distinctBy { "${it.providerInfo.provider.flattenToString()}_${it.widgetName}" }
            .sortedWith(compareBy({ it.appName.lowercase() }, { it.widgetName.lowercase() }))
    }

    val filteredWidgets = remember(searchQuery, widgetItems) {
        if (searchQuery.isBlank()) {
            widgetItems
        } else {
            val q = searchQuery.trim().lowercase()
            widgetItems.filter {
                it.appName.lowercase().contains(q) || it.widgetName.lowercase().contains(q)
            }
        }
    }

    val targetWidgetId = remember(settings.resolvedAppWidgetIds, targetSlotIndex) {
        if (targetSlotIndex != null) {
            settings.resolvedAppWidgetIds.getOrNull(targetSlotIndex)
        } else {
            null
        }
    }

    val targetWidgetInfo = remember(targetWidgetId, context) {
        if (targetWidgetId != null && targetWidgetId != -1) {
            try {
                appWidgetManager.getAppWidgetInfo(targetWidgetId)
            } catch (e: Exception) {
                null
            }
        } else null
    }

    val targetSlotDisplayName = remember(targetWidgetInfo, targetSlotIndex, settings.resolvedWidgetLayoutMode, context, resources) {
        val loadedName = try {
            targetWidgetInfo?.loadLabel(context.packageManager)
        } catch (_: Exception) {
            null
        }
        when {
            !loadedName.isNullOrBlank() -> loadedName
            targetSlotIndex != null -> widgetSlotBadgeLabel(context, settings.resolvedWidgetLayoutMode, targetSlotIndex)
            else -> resources.getString(R.string.widget_none)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = LauncherUiShapes.getDialogShape(settings.uiStyle),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .padding(vertical = 16.dp)
                .testTag("widget_selection_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = stringResource(R.string.widget_selection_icon_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.widget_selection_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Target Mode Banner (Adding vs Replacing specific slot)
                if (targetSlotIndex != null || settings.hasAnyWidget) {
                    Card(
                        shape = LauncherUiShapes.getItemShape(settings.uiStyle),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_picker_mode_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (targetSlotIndex != null) {
                                    Text(
                                        text = stringResource(R.string.widget_picker_replacing_mode, targetSlotDisplayName),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.widget_picker_adding_mode),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (targetSlotIndex != null && targetWidgetId != null && targetWidgetId != -1) {
                                OutlinedButton(
                                    onClick = {
                                        if (deleteFromHostOnRemove) {
                                            try {
                                                appWidgetHost.deleteAppWidgetId(targetWidgetId)
                                            } catch (e: Exception) {
                                                e.printStackTrace()
                                            }
                                        }
                                        onUpdateSettings { it.withRemovedAppWidgetAt(targetSlotIndex).first }
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.action_remove),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_remove))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.widget_search_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = LauncherUiShapes.getPillShape(settings.uiStyle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widget_search_field")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = pluralStringResource(R.plurals.widget_installed_count, filteredWidgets.size, filteredWidgets.size),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                // List of Widgets
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(
                        items = filteredWidgets,
                        key = { "${it.providerInfo.provider.flattenToString()}_${it.widgetName}" }
                    ) { item ->
                        val isSelected = targetSlotIndex != null &&
                            targetWidgetInfo?.provider == item.providerInfo.provider
                        WidgetListItemCard(
                            item = item,
                            isSelected = isSelected,
                            uiStyle = settings.uiStyle,
                            onSelect = {
                                onRequestSelectProvider(item.providerInfo, targetSlotIndex)
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetListItemCard(
    item: WidgetItem,
    isSelected: Boolean,
    uiStyle: String = "Rounded",
    onSelect: () -> Unit
) {
    val context = LocalContext.current

    // Dynamic bitmap preview extraction capped to card preview bounds (max 480x240 px)
    val previewBitmap = remember(item.providerInfo, context) {
        try {
            val density = context.resources.displayMetrics.densityDpi
            val d = item.providerInfo.loadPreviewImage(context, density) ?: item.providerInfo.loadIcon(context, density)
            if (d != null) {
                val rawW = maxOf(1, d.intrinsicWidth)
                val rawH = maxOf(1, d.intrinsicHeight)
                val scale = minOf(480f / rawW, 240f / rawH, 1f)
                val targetW = (rawW * scale).toInt().coerceAtLeast(1)
                val targetH = (rawH * scale).toInt().coerceAtLeast(1)
                d.toBitmap(targetW, targetH).asImageBitmap()
            } else null
        } catch (_: Throwable) {
            null
        }
    }

    val itemShape = LauncherUiShapes.getItemShape(uiStyle)

    Card(
        shape = itemShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // App Icon (loaded lazily only for visible rows)
                val appBitmap = remember(item.appIconDrawable, item.providerInfo.provider.packageName, context) {
                    try {
                        val drawable = item.appIconDrawable ?: context.packageManager.getApplicationIcon(
                            item.providerInfo.provider.packageName
                        )
                        drawable.toBitmap(72, 72).asImageBitmap()
                    } catch (_: Throwable) {
                        null
                    }
                }

                if (appBitmap != null) {
                    Image(
                        bitmap = appBitmap,
                        contentDescription = item.appName,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.widgetName,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.widget_selected_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = stringResource(R.string.widget_size_cells_format, item.cellCols, item.cellRows),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (item.isConfigurable) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = stringResource(R.string.widget_configurable_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Non-interactable Widget Live Preview Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 90.dp, max = 160.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = itemShape
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = itemShape
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = stringResource(R.string.widget_preview_cd, item.widgetName),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.widgetName,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
