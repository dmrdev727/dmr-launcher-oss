package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

@Composable
fun DMRLauncherTheme(
    themeMode: String = "SYSTEM", // "SYSTEM", "DARK", "LIGHT"
    wallpaperColorHex: String = "#000000",
    themeColorHex: String = "#6366F1",
    dockWidgetOpacity: Float = 0.85f,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = remember(themeMode, systemInDark) {
        when (themeMode.uppercase()) {
            "DARK" -> true
            "LIGHT" -> false
            else -> systemInDark
        }
    }

    val themePrimaryColor = remember(themeColorHex, isDark) {
        val fallback = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
        parseHexColor(themeColorHex, fallback)
    }

    val wallpaperColor = remember(wallpaperColorHex, isDark) {
        val fallback = if (isDark) Color(0xFF09090B) else Color(0xFFF8FAFC)
        parseHexColor(wallpaperColorHex, fallback)
    }

    val isPrimaryLight = remember(themePrimaryColor) { isColorLight(themePrimaryColor) }

    val customColorScheme = if (isDark) {
        val sectionSurface = parseHexColor(wallpaperColorHex, Color(0xFF18181B))
        val isSurfaceLight = isColorLight(sectionSurface)
        darkColorScheme(
            primary = themePrimaryColor,
            onPrimary = if (isPrimaryLight) Color.Black else Color.White,
            primaryContainer = themePrimaryColor.copy(alpha = 0.25f),
            onPrimaryContainer = if (isPrimaryLight) Color.Black else Color(0xFFE0E7FF),
            secondary = themePrimaryColor,
            onSecondary = if (isPrimaryLight) Color.Black else Color.White,
            secondaryContainer = themePrimaryColor.copy(alpha = 0.15f),
            background = Color.Black,
            surface = sectionSurface,
            surfaceVariant = Color(0xFF27272A),
            onBackground = Color(0xFFF4F4F5),
            onSurface = if (isSurfaceLight) Color(0xFF0F172A) else Color(0xFFF4F4F5),
            onSurfaceVariant = if (isSurfaceLight) Color(0xFF475569) else Color(0xFFA1A1AA),
            outlineVariant = Color(0xFF3F3F46)
        )
    } else {
        val sectionSurface = parseHexColor(wallpaperColorHex, Color(0xFFF1F5F9))
        val isSurfaceLight = isColorLight(sectionSurface)
        lightColorScheme(
            primary = themePrimaryColor,
            onPrimary = if (isPrimaryLight) Color.Black else Color.White,
            primaryContainer = themePrimaryColor.copy(alpha = 0.18f),
            onPrimaryContainer = if (isPrimaryLight) Color(0xFF1E1B4B) else themePrimaryColor,
            secondary = themePrimaryColor,
            onSecondary = if (isPrimaryLight) Color.Black else Color.White,
            secondaryContainer = themePrimaryColor.copy(alpha = 0.12f),
            background = Color.White,
            surface = sectionSurface,
            surfaceVariant = Color(0xFFE2E8F0),
            onBackground = Color(0xFF0F172A),
            onSurface = if (isSurfaceLight) Color(0xFF0F172A) else Color(0xFFF4F4F5),
            onSurfaceVariant = if (isSurfaceLight) Color(0xFF64748B) else Color(0xFFA1A1AA),
            outlineVariant = Color(0xFFCBD5E1)
        )
    }

    MaterialTheme(
        colorScheme = customColorScheme,
        typography = Typography,
        content = content
    )
}

/**
 * Legacy alias for template compatibility.
 */
@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    DMRLauncherTheme(
        themeMode = "SYSTEM",
        wallpaperColorHex = "#000000",
        themeColorHex = "#6366F1",
        content = content
    )
}
