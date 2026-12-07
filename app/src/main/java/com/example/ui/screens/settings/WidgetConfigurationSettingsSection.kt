package com.example.ui.screens.settings

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.WidgetLayoutMode
import com.example.ui.components.WidgetSelectionDialog
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.screens.home.ManagedWidgetsSection
import com.example.ui.screens.home.WidgetCarouselIndicatorCard
import com.example.ui.screens.home.WidgetLayoutPickerSection
import com.example.ui.screens.home.WidgetSwipeIsolationCard
import com.example.ui.screens.home.rememberWidgetProviderBinder
import com.example.ui.theme.LauncherUiShapes
import com.example.util.NavigationKeyHelper
import kotlin.math.roundToInt

/**
 * Spoke: Dedicated Widget Configuration Settings Screen.
 *
 * Structure (single vertically scrollable flow):
 * 1. Scrollable [WidgetConfigurationLivePreviewCard] at the top updating immediately as draft
 *    settings change and scrolling cleanly off-screen with the rest of the settings.
 * 2. Widget Layout Picker (Single, Carousel, Stacked, Side-by-Side, 2x2 Grid, 1+2 Grid)
 *    & Swipe Gesture Isolation toggle.
 * 3. Compact Manage Widgets list (title, subtitle, Configure, move Up/Down, and Delete on one row)
 *    plus Add Widget / Remove All Widgets.
 * 4. Placement Position (Top, Centre, Bottom), Widget Padding (Small, Medium, Large),
 *    and Widget Height slider.
 *
 * All edits mutate [draftSettings] via [onSettingsChange] so the parent SettingsScreen
 * Apply Changes / Discard workflow and AppWidgetHost lifecycle stay completely atomic.
 */
@Composable
fun SettingsWidgetConfigurationContent(
    draftSettings: LauncherSettings,
    externalAppWidgetHost: AppWidgetHost? = null,
    bottomBlankSpaceDp: Dp = 24.dp,
    onSettingsChange: (LauncherSettings) -> Unit
) {
    val context = LocalContext.current
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }

    // Reuse launcher-wide AppWidgetHost when supplied so startListening()/stopListening() stay
    // continuously active across Home <-> Settings transitions; otherwise manage a scoped host.
    val managesOwnHost = externalAppWidgetHost == null
    val appWidgetHost = remember(context, externalAppWidgetHost) {
        externalAppWidgetHost ?: AppWidgetHost(context.applicationContext, 2048)
    }

    DisposableEffect(appWidgetHost, managesOwnHost) {
        if (managesOwnHost) {
            try {
                appWidgetHost.startListening()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        onDispose {
            if (managesOwnHost) {
                try {
                    appWidgetHost.stopListening()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    val latestDraftSettings by rememberUpdatedState(draftSettings)
    val latestOnSettingsChange by rememberUpdatedState(onSettingsChange)

    var showWidgetSelectionMenu by remember { mutableStateOf(false) }
    var previewRefreshEpoch by remember { mutableStateOf(0) }

    // Binds a newly picked AppWidgetProvider into the current draft settings without prematurely
    // committing or deleting previous IDs from the AppWidgetHost until Apply / Discard.
    val onRequestSelectWidgetProvider = rememberWidgetProviderBinder(
        appWidgetHost = appWidgetHost,
        appWidgetManager = appWidgetManager,
        widgetHeightDp = draftSettings.widgetHeightDp,
        widgetPadding = draftSettings.widgetPadding,
        onWidgetBound = { boundId, targetSlotIndex ->
            val current = latestDraftSettings
            val slotToApply = if (current.resolvedWidgetLayoutMode == WidgetLayoutMode.SINGLE) {
                0
            } else {
                targetSlotIndex
            }
            val updated = if (slotToApply != null) {
                current.withReplacedAppWidgetId(slotToApply, boundId).first
            } else {
                current.withAddedAppWidgetId(boundId)
            }
            latestOnSettingsChange(updated)
            previewRefreshEpoch++
            showWidgetSelectionMenu = false
        }
    )

    val widgetConfigureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        try {
            appWidgetHost.startListening()
        } catch (_: Exception) {}
        previewRefreshEpoch++
    }

    val widgetIds = draftSettings.resolvedAppWidgetIds
    val layoutMode = draftSettings.resolvedWidgetLayoutMode
    val containerShape = LauncherUiShapes.getContainerShape(draftSettings.uiStyle)
    val screenBackgroundColor = MaterialTheme.colorScheme.background
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        var previewContainerHeightPx by remember { mutableStateOf(0) }
        val previewContainerHeightDp = with(density) { previewContainerHeightPx.toDp() }
        val controlsMinHeight = (viewportHeight - previewContainerHeightDp).coerceAtLeast(0.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag("widget_configuration_screen")
        ) {
            // --- 1. SCROLLABLE LIVE PREVIEW WITH TRANSPARENT CUTOUT ---
            val outerHorizontalPadding = 16.dp
            val outerTopPadding = 8.dp
            val outerBottomPadding = 16.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size -> previewContainerHeightPx = size.height }
                    .drawBehind {
                        // Fill margins and corner spandrels around the Live Preview card with the
                        // opaque settings background while leaving the preview card interior transparent
                        // so the user's wallpaper shows directly behind the widgets.
                        val horizontalPx = outerHorizontalPadding.toPx()
                        val topPx = outerTopPadding.toPx()
                        val bottomPx = outerBottomPadding.toPx()
                        val previewWidth = (size.width - horizontalPx * 2f).coerceAtLeast(0f)
                        val previewHeight = (size.height - topPx - bottomPx).coerceAtLeast(0f)
                        val cutoutOutline = containerShape.createOutline(
                            size = Size(previewWidth, previewHeight),
                            layoutDirection = layoutDirection,
                            density = this
                        )
                        val cutoutPath = Path().apply {
                            addOutline(cutoutOutline)
                        }
                        val framePath = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(0f, 0f, size.width, size.height))
                            addPath(cutoutPath, Offset(horizontalPx, topPx))
                        }
                        drawPath(path = framePath, color = screenBackgroundColor)
                    }
                    .padding(
                        start = outerHorizontalPadding,
                        end = outerHorizontalPadding,
                        top = outerTopPadding,
                        bottom = outerBottomPadding
                    )
            ) {
                WidgetConfigurationLivePreviewCard(
                    draftSettings = draftSettings,
                    layoutMode = layoutMode,
                    widgetIds = widgetIds,
                    appWidgetHost = appWidgetHost,
                    refreshTrigger = previewRefreshEpoch,
                    onQuickAddWidget = {
                        showWidgetSelectionMenu = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // --- 2. OPAQUE CONFIGURATION CONTROLS ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = controlsMinHeight)
                    .background(screenBackgroundColor)
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                // Card A: Layout Mode & Swipe Gesture Isolation
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = containerShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    WidgetLayoutPickerSection(
                        selectedMode = layoutMode,
                        uiStyle = draftSettings.uiStyle,
                        onSelectMode = { chosenMode ->
                            onSettingsChange(draftSettings.copy(widgetLayoutMode = chosenMode.key))
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    WidgetSwipeIsolationCard(
                        checked = draftSettings.effectiveDisableLauncherSwipesOnWidgets,
                        lockedByCarousel = layoutMode.forcesSwipeIsolation,
                        uiStyle = draftSettings.uiStyle,
                        onCheckedChange = { enabled ->
                            onSettingsChange(draftSettings.copy(disableLauncherSwipesOnWidgets = enabled))
                        }
                    )

                    // Show Carousel page indicator option exclusively when Carousel layout is active
                    if (layoutMode == WidgetLayoutMode.CAROUSEL) {
                        Spacer(modifier = Modifier.height(10.dp))

                        WidgetCarouselIndicatorCard(
                            checked = draftSettings.hideCarouselPageIndicator,
                            uiStyle = draftSettings.uiStyle,
                            onCheckedChange = { hideIndicator ->
                                onSettingsChange(
                                    draftSettings.copy(hideCarouselPageIndicator = hideIndicator)
                                )
                            }
                        )
                    }
                }
            }

            // Card B: Managed Widgets (Add, Reorder, Configure, Remove)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = containerShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ManagedWidgetsSection(
                        widgetIds = widgetIds,
                        layoutMode = layoutMode,
                        uiStyle = draftSettings.uiStyle,
                        appWidgetManager = appWidgetManager,
                        onAddWidget = {
                            showWidgetSelectionMenu = true
                        },
                        onConfigureSlot = { widgetId, info ->
                            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                                component = info.configure
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            }
                            try {
                                widgetConfigureLauncher.launch(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        },
                        onMoveSlot = { fromIndex, toIndex ->
                            onSettingsChange(draftSettings.withMovedAppWidget(fromIndex, toIndex))
                        },
                        onRemoveSlot = { slotIndex ->
                            // Deferred deletion: only remove from draftSettings; SettingsScreen
                            // deletes orphaned IDs from AppWidgetHost upon Apply / Save.
                            onSettingsChange(draftSettings.withRemovedAppWidgetAt(slotIndex).first)
                        }
                    )

                    if (widgetIds.size > 1) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        val removeAllInteraction = remember { MutableInteractionSource() }
                        val isRemoveAllFocused by removeAllInteraction.collectIsFocusedAsState()

                        OutlinedButton(
                            onClick = {
                                onSettingsChange(draftSettings.withAppWidgetIds(emptyList()))
                            },
                            interactionSource = removeAllInteraction,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .accessibleFocusBorder(
                                    shape = LauncherUiShapes.getItemShape(draftSettings.uiStyle),
                                    isFocused = isRemoveAllFocused
                                )
                                .testTag("widget_remove_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RemoveCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.widget_remove_all),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            // Card C: Placement Position, Padding & Height Slider
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = containerShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Placement Position (Top, Centre, Bottom)
                    Text(
                        text = stringResource(R.string.widget_placement_position),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val positions = listOf(
                            "TOP" to stringResource(R.string.widget_position_top),
                            "CENTER" to stringResource(R.string.widget_position_centre),
                            "BOTTOM" to stringResource(R.string.widget_position_bottom)
                        )
                        positions.forEach { (posKey, posLabel) ->
                            WidgetOptionChip(
                                label = posLabel,
                                isSelected = draftSettings.widgetPosition == posKey,
                                uiStyle = draftSettings.uiStyle,
                                onClick = {
                                    onSettingsChange(draftSettings.copy(widgetPosition = posKey))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("widget_position_$posKey")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Widget Padding (Small, Medium, Large)
                    Text(
                        text = stringResource(R.string.widget_padding_label),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val paddings = listOf(
                            "SMALL" to stringResource(R.string.widget_padding_small),
                            "MEDIUM" to stringResource(R.string.widget_padding_medium),
                            "LARGE" to stringResource(R.string.widget_padding_large)
                        )
                        paddings.forEach { (padKey, padLabel) ->
                            WidgetOptionChip(
                                label = padLabel,
                                isSelected = draftSettings.widgetPadding == padKey,
                                uiStyle = draftSettings.uiStyle,
                                onClick = {
                                    onSettingsChange(draftSettings.copy(widgetPadding = padKey))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("widget_padding_$padKey")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    // Accessible, Controller-friendly Widget Height Slider
                    SettingsSliderItem(
                        title = stringResource(R.string.widget_height_title),
                        value = draftSettings.widgetHeightDp.toFloat().coerceIn(100f, 1000f),
                        onValueChange = { newHeight ->
                            val snapped = (newHeight / 10f).roundToInt() * 10
                            onSettingsChange(draftSettings.copy(widgetHeightDp = snapped.coerceIn(100, 1000)))
                        },
                        valueRange = 100f..1000f,
                        steps = 89,
                        stepIncrement = 10f,
                        displayValue = stringResource(R.string.dock_padding_dp_format, draftSettings.widgetHeightDp),
                        uiStyle = draftSettings.uiStyle,
                        modifier = Modifier.testTag("widget_height_slider")
                    )
                }
            }

                }

                SettingsBottomSpacer(bottomBlankSpaceDp)
            }
        }
    }

    if (showWidgetSelectionMenu) {
        WidgetSelectionDialog(
            settings = draftSettings,
            appWidgetHost = appWidgetHost,
            targetSlotIndex = null,
            deleteFromHostOnRemove = false,
            onDismiss = {
                showWidgetSelectionMenu = false
            },
            onWidgetSelected = {
                showWidgetSelectionMenu = false
            },
            onUpdateSettings = { transform ->
                onSettingsChange(transform(draftSettings))
            },
            onRequestSelectProvider = onRequestSelectWidgetProvider
        )
    }
}

/**
 * Accessible radio-button selector chip with 48dp touch target, keyboard/controller focus ring,
 * and TalkBack selection semantics.
 */
@Composable
private fun WidgetOptionChip(
    label: String,
    isSelected: Boolean,
    uiStyle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemShape = LauncherUiShapes.getItemShape(uiStyle)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Surface(
        shape = itemShape,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .accessibleFocusBorder(shape = itemShape, isFocused = isFocused, highlightBackground = true)
            .onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectKey(event)) {
                    if (event.type == KeyEventType.KeyDown) {
                        onClick()
                    }
                    true
                } else {
                    false
                }
            }
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(vertical = 11.dp),
            textAlign = TextAlign.Center
        )
    }
}
