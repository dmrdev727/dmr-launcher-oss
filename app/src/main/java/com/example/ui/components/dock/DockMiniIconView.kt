package com.example.ui.components.dock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LauncherShortcut
import com.example.ui.components.AdaptiveIconCheckCache
import com.example.ui.components.createLauncherColorFilter
import com.example.ui.components.getAdaptiveIconShape
import com.example.ui.components.renderAdaptiveIconBitmap
import com.example.ui.components.renderThemedAdaptiveIcon

/**
 * Thumbnail icon renderer for individual items inside a 2x2 dock folder preview.
 */
@Composable
fun MiniIconView(
    shortcut: LauncherShortcut?,
    isLaunchDeterrentEnabled: Boolean = true,
    deterrentSaturationPercent: Int = 50,
    enableAdaptiveIcons: Boolean = true,
    enableLegacyAdaptiveIcons: Boolean = false,
    adaptiveIconShape: String = "System",
    enableThemedAdaptiveIcons: Boolean = false,
    modifier: Modifier = Modifier
) {
    val definedShape = remember(adaptiveIconShape) {
        getAdaptiveIconShape(adaptiveIconShape, true)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        if (shortcut != null) {
            val effectiveSat = if (shortcut.isDesaturated && isLaunchDeterrentEnabled) {
                deterrentSaturationPercent / 100f
            } else {
                1.0f
            }.coerceIn(0f, 1f)
            val colorFilter = remember(effectiveSat) {
                if (effectiveSat < 0.99f) createLauncherColorFilter(effectiveSaturation = effectiveSat) else null
            }
            when (shortcut) {
                is LauncherShortcut.App -> {
                    val context = LocalContext.current
                    val isAdaptive = remember(shortcut.packageName, shortcut.icon, context) {
                        try {
                            AdaptiveIconCheckCache.isAdaptive(shortcut.packageName, context, shortcut.icon)
                        } catch (_: Throwable) {
                            false
                        }
                    }
                    val itemShape = remember(enableAdaptiveIcons, enableLegacyAdaptiveIcons, isAdaptive, definedShape) {
                        if (enableAdaptiveIcons && (isAdaptive || enableLegacyAdaptiveIcons)) definedShape else androidx.compose.ui.graphics.RectangleShape
                    }
                    val themePrimary = MaterialTheme.colorScheme.primary
                    val themeContainer = MaterialTheme.colorScheme.secondaryContainer
                    val bitmap = remember(shortcut.packageName, shortcut.className, shortcut.icon, enableAdaptiveIcons, enableLegacyAdaptiveIcons, enableThemedAdaptiveIcons, themePrimary, themeContainer, context) {
                        val drawable = shortcut.icon ?: run {
                            try {
                                if (shortcut.className.isNotBlank()) {
                                    context.packageManager.getActivityIcon(
                                        android.content.ComponentName(shortcut.packageName, shortcut.className)
                                    )
                                } else {
                                    context.packageManager.getApplicationIcon(shortcut.packageName)
                                }
                            } catch (_: Throwable) {
                                try {
                                    context.packageManager.getApplicationIcon(shortcut.packageName)
                                } catch (_: Throwable) {
                                    null
                                }
                            }
                        } ?: return@remember null
                        val targetSize = 72
                        try {
                            if (enableAdaptiveIcons) {
                                if (enableThemedAdaptiveIcons) {
                                    renderThemedAdaptiveIcon(
                                        drawable = drawable,
                                        size = targetSize,
                                        primaryColor = themePrimary,
                                        containerColor = themeContainer,
                                        enableLegacyReshaping = enableLegacyAdaptiveIcons,
                                        isMiniPreview = true
                                    )
                                } else {
                                    renderAdaptiveIconBitmap(
                                        drawable = drawable,
                                        size = targetSize,
                                        accentColor = themePrimary,
                                        enableLegacyReshaping = enableLegacyAdaptiveIcons,
                                        isMiniPreview = true
                                    )
                                }
                            } else {
                                val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else targetSize
                                val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else targetSize
                                val bmp = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
                                val canvas = android.graphics.Canvas(bmp)
                                val oldBounds = drawable.copyBounds()
                                try {
                                    drawable.setBounds(0, 0, width, height)
                                    drawable.draw(canvas)
                                } finally {
                                    drawable.bounds = oldBounds
                                }
                                bmp
                            }
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = shortcut.label,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(itemShape)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .aspectRatio(1f)
                                .clip(itemShape)
                                .background(if (enableThemedAdaptiveIcons) themePrimary else MaterialTheme.colorScheme.primary)
                        ) {
                            Text(
                                text = shortcut.label.take(1).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
                is LauncherShortcut.WebShortcut -> {
                    val themeAccentColor = MaterialTheme.colorScheme.primary
                    val themeTertiary = MaterialTheme.colorScheme.tertiary
                    val parsedColor = remember(shortcut.iconColorHex, enableThemedAdaptiveIcons, themeAccentColor, themeTertiary) {
                        if (enableThemedAdaptiveIcons) {
                            themeAccentColor
                        } else {
                            try {
                                Color(android.graphics.Color.parseColor(shortcut.iconColorHex))
                            } catch (e: Exception) {
                                themeTertiary
                            }
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .aspectRatio(1f)
                            .clip(definedShape)
                            .background(parsedColor)
                    ) {
                        Text(
                            text = shortcut.label.take(1).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                is LauncherShortcut.Pinned -> {
                    val bitmap = remember(shortcut.iconPath, shortcut.iconBitmap) {
                        shortcut.iconBitmap ?: com.example.util.PinnedShortcutHelper.getOrLoadShortcutIconBitmap(shortcut.iconPath)
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = shortcut.label,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(definedShape)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .aspectRatio(1f)
                                .clip(definedShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        ) {
                            Text(
                                text = shortcut.label.take(1).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
                )
            }
        }
    }
}
