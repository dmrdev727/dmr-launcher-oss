package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.appwidget.AppWidgetHost
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.WidgetLayoutMode
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.screens.home.HomeWidgetContentLayout
import com.example.ui.screens.home.WallpaperBackground
import com.example.ui.theme.LauncherUiShapes
import com.example.ui.theme.parseHexColor

/**
 * Resolves the background colour for the Widget Configuration live preview stage.
 * Returns [Color.Transparent] when using the system wallpaper so the user's actual wallpaper
 * renders cleanly behind the preview widgets, or their custom solid wallpaper colour otherwise.
 */
internal fun resolveLivePreviewStageBackgroundColor(
    effectiveUseSystemWallpaper: Boolean,
    effectiveWallpaperColorHex: String,
    fallbackBackground: Color
): Color = if (effectiveUseSystemWallpaper) {
    Color.Transparent
} else {
    parseHexColor(effectiveWallpaperColorHex, fallbackBackground)
}

/**
 * Scrollable Home Screen preview rendered at the top of the Widget Configuration settings screen.
 *
 * Adapts its height automatically to its configured widget contents (or compact empty prompt)
 * and uses [HomeWidgetContentLayout] with the live [appWidgetHost] and current [draftSettings]
 * so layout mode switches, widget additions/reordering, placement, internal padding, and height
 * adjustments are reflected accurately in real time over a transparent wallpaper-backed stage.
 */
@Composable
fun WidgetConfigurationLivePreviewCard(
    draftSettings: LauncherSettings,
    layoutMode: WidgetLayoutMode,
    widgetIds: List<Int>,
    appWidgetHost: AppWidgetHost,
    onQuickAddWidget: () -> Unit,
    modifier: Modifier = Modifier,
    refreshTrigger: Int = 0
) {
    // Resolve day/night wallpaper & accent styling identically to HomeScreen so contrast and tint
    // match what the user will see upon returning home.
    val isSystemDark = isSystemInDarkTheme()
    val isEffectiveDark = remember(draftSettings.themeMode, isSystemDark) {
        when (draftSettings.themeMode.uppercase()) {
            "DARK" -> true
            "LIGHT" -> false
            else -> isSystemDark
        }
    }
    val effectiveUseSystemWp = draftSettings.effectiveUseSystemWallpaper(isEffectiveDark)
    val effectiveWpHex = draftSettings.effectiveWallpaperColorHex(isEffectiveDark)
    val effectiveThemeHex = draftSettings.effectiveThemeColorHex(isEffectiveDark)
    val effectiveGradientTint = draftSettings.effectiveEnableWallpaperGradientTint(isEffectiveDark)
    val effectiveGradientTintHex = draftSettings.effectiveWallpaperGradientTintColorHex(isEffectiveDark)

    val fallbackBg = MaterialTheme.colorScheme.surfaceVariant
    val stageBackgroundColor = remember(effectiveUseSystemWp, effectiveWpHex, fallbackBg) {
        resolveLivePreviewStageBackgroundColor(
            effectiveUseSystemWallpaper = effectiveUseSystemWp,
            effectiveWallpaperColorHex = effectiveWpHex,
            fallbackBackground = fallbackBg
        )
    }

    val previewAlignment = when (draftSettings.widgetPosition) {
        "CENTER" -> Alignment.Center
        "BOTTOM" -> Alignment.BottomCenter
        else -> Alignment.TopCenter
    }

    val containerShape = LauncherUiShapes.getContainerShape(draftSettings.uiStyle)

    Card(
        shape = containerShape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .wrapContentHeight()
            .testTag("widget_settings_live_preview")
    ) {
        // Transparent stage (or custom solid wallpaper colour) exposing the user's wallpaper behind widgets
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(stageBackgroundColor)
                .testTag("widget_live_preview_stage")
        ) {
            WallpaperBackground(
                effectiveUseSystemWp = effectiveUseSystemWp,
                effectiveGradientTint = effectiveGradientTint,
                effectiveGradientTintHex = effectiveGradientTintHex,
                effectiveThemeHex = effectiveThemeHex,
                modifier = Modifier.matchParentSize()
            )

            Box(
                contentAlignment = previewAlignment,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(8.dp)
                    .testTag("widget_live_preview_area_${draftSettings.widgetPosition}")
            ) {
                if (widgetIds.isEmpty()) {
                    EmptyWidgetLivePreviewPrompt(
                        onQuickAddWidget = onQuickAddWidget
                    )
                } else {
                    val maxPreviewBoundsHeightDp = (
                        (draftSettings.widgetHeightDp.coerceIn(100, 1000) + 64) *
                            widgetIds.size.coerceIn(1, 4)
                        ).dp
                    HomeWidgetContentLayout(
                        widgetIds = widgetIds,
                        layoutMode = layoutMode,
                        appWidgetHost = appWidgetHost,
                        widgetHeightDp = draftSettings.widgetHeightDp,
                        availableHeightDp = maxPreviewBoundsHeightDp,
                        widgetPadding = draftSettings.widgetPadding,
                        uiStyle = draftSettings.uiStyle,
                        enableAnimations = draftSettings.enableAnimations,
                        allowSwipeInterception = !draftSettings.effectiveDisableLauncherSwipesOnWidgets,
                        hideCarouselPageIndicator = draftSettings.hideCarouselPageIndicator,
                        refreshTrigger = refreshTrigger
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWidgetLivePreviewPrompt(
    onQuickAddWidget: () -> Unit
) {
    val addButtonInteraction = remember { MutableInteractionSource() }
    val isAddFocused by addButtonInteraction.collectIsFocusedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag("widget_live_preview_empty")
    ) {
        Icon(
            imageVector = Icons.Default.Widgets,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.widget_config_live_preview_empty),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.widget_config_live_preview_empty_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        FilledTonalButton(
            onClick = onQuickAddWidget,
            interactionSource = addButtonInteraction,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .accessibleFocusBorder(shape = CircleShape, isFocused = isAddFocused)
                .testTag("widget_preview_empty_add_button")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.widget_add_another),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}
