package com.example.ui.theme

import android.content.Context
import android.os.Build
import android.util.TypedValue
import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils

/**
 * Robust hex colour parser with fallback support for ARGB and RGB hex formats.
 */
fun parseHexColor(colorHex: String?, defaultColor: Color = Color.White): Color {
    if (colorHex.isNullOrBlank()) return defaultColor
    return try {
        Color(android.graphics.Color.parseColor(colorHex.trim()))
    } catch (e: Exception) {
        defaultColor
    }
}

/**
 * Determines whether a given Compose Color is light or dark based on perceived luminance.
 */
fun isColorLight(color: Color): Boolean {
    return try {
        ColorUtils.calculateLuminance(color.toArgb()) > 0.5
    } catch (e: Exception) {
        false
    }
}

/**
 * Determines whether a given hex string represents a light colour.
 */
fun isColorLightHex(colorHex: String?): Boolean {
    if (colorHex.isNullOrBlank()) return false
    return try {
        ColorUtils.calculateLuminance(android.graphics.Color.parseColor(colorHex.trim())) > 0.5
    } catch (e: Exception) {
        false
    }
}

/**
 * Converts a Compose Color to an uppercase 6-digit (#RRGGBB) or 8-digit (#AARRGGBB) hex string.
 */
fun Color.toHex(includeAlpha: Boolean = false): String {
    val argb = this.toArgb()
    return if (includeAlpha) {
        String.format("#%08X", argb)
    } else {
        String.format("#%06X", 0xFFFFFF and argb)
    }
}

/**
 * Normalises a 6-digit hex colour string (with or without leading '#') to uppercase "#RRGGBB",
 * or returns null if the input is not a valid 6-digit hex code.
 */
fun normalizeSixDigitHexOrNull(raw: String): String? {
    val cleaned = raw.trim().let { if (it.startsWith("#")) it.substring(1) else it }
    if (!cleaned.matches(Regex("^[A-Fa-f0-9]{6}$"))) return null
    return "#${cleaned.uppercase()}"
}

/**
 * Formats integer RGB channels (clamped to 0..255) into an uppercase "#RRGGBB" hex string.
 */
fun rgbToHex(red: Int, green: Int, blue: Int): String =
    String.format("#%02X%02X%02X", red.coerceIn(0, 255), green.coerceIn(0, 255), blue.coerceIn(0, 255))

/**
 * Extracts integer RGB channels (0..255) from a hex string with fallback to [defaultColor].
 */
fun parseRgbFromHex(colorHex: String?, defaultColor: Color = Color(0xFF6366F1)): Triple<Int, Int, Int> {
    val argb = parseHexColor(colorHex, defaultColor).toArgb()
    return Triple((argb shr 16) and 0xFF, (argb shr 8) and 0xFF, argb and 0xFF)
}

/**
 * Shifts perceived lightness proportionally via HSL while preserving hue and saturation.
 * Moves roughly ~5 RGB units in midtones/greyscale without hue drift when clamping at 0 or 255.
 */
fun adjustRgbLightness(
    red: Int,
    green: Int,
    blue: Int,
    brighten: Boolean
): Triple<Int, Int, Int> {
    val r = red.coerceIn(0, 255)
    val g = green.coerceIn(0, 255)
    val b = blue.coerceIn(0, 255)

    if (brighten && r == 255 && g == 255 && b == 255) return Triple(255, 255, 255)
    if (!brighten && r == 0 && g == 0 && b == 0) return Triple(0, 0, 0)

    val hsl = FloatArray(3)
    ColorUtils.RGBToHSL(r, g, b, hsl)
    val baseL = hsl[2]
    val direction = if (brighten) 1f else -1f

    // Try ~2% lightness step (equivalent to ~5/255 in neutral shades); nudge up slightly if integer rounding stalls
    for (step in floatArrayOf(0.02f, 0.025f, 0.035f, 0.05f)) {
        val candidateHsl = floatArrayOf(hsl[0], hsl[1], (baseL + direction * step).coerceIn(0f, 1f))
        val argb = ColorUtils.HSLToColor(candidateHsl)
        val nr = (argb shr 16) and 0xFF
        val ng = (argb shr 8) and 0xFF
        val nb = argb and 0xFF
        if (nr != r || ng != g || nb != b) {
            return Triple(nr, ng, nb)
        }
    }
    return if (brighten) Triple(255, 255, 255) else Triple(0, 0, 0)
}

/**
 * Resolves system dynamic accent colour or theme colour attribute if available on the device.
 */
fun getDeviceAccentColorHex(context: Context): String? {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val colorInt = ContextCompat.getColor(context, android.R.color.system_accent1_500)
            if (colorInt != 0) {
                return String.format("#%06X", 0xFFFFFF and colorInt)
            }
        }
        val typedValue = TypedValue()
        if (context.theme.resolveAttribute(android.R.attr.colorAccent, typedValue, true) &&
            typedValue.type >= TypedValue.TYPE_FIRST_COLOR_INT &&
            typedValue.type <= TypedValue.TYPE_LAST_COLOR_INT
        ) {
            return String.format("#%06X", 0xFFFFFF and typedValue.data)
        }
        if (context.theme.resolveAttribute(android.R.attr.colorPrimary, typedValue, true) &&
            typedValue.type >= TypedValue.TYPE_FIRST_COLOR_INT &&
            typedValue.type <= TypedValue.TYPE_LAST_COLOR_INT
        ) {
            return String.format("#%06X", 0xFFFFFF and typedValue.data)
        }
    } catch (e: Throwable) {
        // Fallback gracefully on reflection/permission error
    }
    return null
}

// --- Standard Preset Palettes across DMR Launcher ---

val WALLPAPER_COLOR_PRESETS = listOf(
    "#000000" to "Deep Black",
    "#121212" to "Dark Slate",
    "#0F172A" to "Midnight",
    "#064E3B" to "Dark Forest",
    "#1E1B4B" to "Deep Purple",
    "#4C0519" to "Crimson",
    "#18181B" to "Charcoal"
)

val WALLPAPER_LIGHT_COLOR_PRESETS = listOf(
    "#FFFFFF" to "Pure White",
    "#EDE9FE" to "Pale Purple",
    "#E0F2FE" to "Pale Blue",
    "#DCFCE7" to "Pale Green",
    "#FFEDD5" to "Pale Orange",
    "#FFE4E6" to "Pale Red",
    "#F1F5F9" to "Light Slate"
)

val THEME_ACCENT_COLOR_PRESETS = listOf(
    "#6366F1" to "Indigo",
    "#06B6D4" to "Cyan",
    "#10B981" to "Emerald",
    "#F59E0B" to "Amber",
    "#F43F5E" to "Rose",
    "#FFFFFF" to "Pure White"
)

val THEME_ACCENT_LIGHT_PRESETS = listOf(
    "#4F46E5" to "Indigo",
    "#0284C7" to "Sky Blue",
    "#059669" to "Emerald",
    "#D97706" to "Amber",
    "#E11D48" to "Rose",
    "#0F172A" to "Charcoal Black"
)

val NOTIFICATION_COLOR_PRESETS = listOf(
    "#FF0000" to "Red",
    "#6366F1" to "Indigo",
    "#06B6D4" to "Cyan",
    "#10B981" to "Emerald",
    "#F59E0B" to "Amber",
    "#F43F5E" to "Rose",
    "#FFFFFF" to "White"
)

val WEBSITE_SHORTCUT_COLOR_PRESETS = listOf(
    "#6366F1" to "Indigo",
    "#06B6D4" to "Cyan",
    "#10B981" to "Emerald",
    "#F59E0B" to "Amber",
    "#F43F5E" to "Rose",
    "#8B5CF6" to "Purple",
    "#EC4899" to "Pink",
    "#3B82F6" to "Blue"
)
