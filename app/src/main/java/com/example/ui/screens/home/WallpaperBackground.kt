package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.parseHexColor

/**
 * Wallpaper background and status bar gradient tint overlay.
 *
 * When system wallpaper is enabled (`effectiveUseSystemWp = true`), DMR Launcher leverages
 * the Android OS WindowManager native compositor (`FLAG_SHOW_WALLPAPER`) with a transparent window.
 * This avoids extracting full-resolution uncompressed 20–30MB Bitmaps into heap memory,
 * dramatically lowering RAM usage, avoiding GC churn, and saving battery.
 *
 * An optional semi-transparent gradient tint can be overlaid at the top edge to preserve
 * high-contrast status bar and notification readability across diverse wallpapers.
 *
 * All code functionality is verbosely described in comments.
 * All user-visible strings are in British English.
 */
@Composable
fun WallpaperBackground(
    effectiveUseSystemWp: Boolean,
    effectiveGradientTint: Boolean,
    effectiveGradientTintHex: String,
    effectiveThemeHex: String,
    modifier: Modifier = Modifier
) {
    // Semi-transparent gradient tint at top to ensure status bar & notification readability
    if (effectiveGradientTint) {
        val fallbackPrimary = MaterialTheme.colorScheme.primary
        val tintColor = remember(effectiveGradientTintHex, effectiveThemeHex, fallbackPrimary) {
            val hexToUse = if (effectiveGradientTintHex.isNotBlank()) {
                effectiveGradientTintHex
            } else {
                effectiveThemeHex
            }
            parseHexColor(hexToUse, fallbackPrimary)
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    brush = Brush.verticalGradient(
                        0.0f to tintColor.copy(alpha = 0.70f),
                        0.45f to tintColor.copy(alpha = 0.40f),
                        0.80f to tintColor.copy(alpha = 0.12f),
                        1.0f to Color.Transparent
                    )
                )
        )
    }
}
