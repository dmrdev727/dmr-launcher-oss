package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.data.model.LauncherShortcut

/**
 * Memory-efficient global LRU cache for rendered app icon bitmaps.
 * Scaled specifically to the device's icon density and dimension to prevent memory bloat
 * when users have 200+ installed applications.
 * Prevents rapid GC churn and OutOfMemoryError crashes during fast list scrolling.
 */
object IconBitmapCache {
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    // In the foreground: allocate up to 1/8th of total available heap for icon bitmaps (min 16MB, max 64MB).
    // Comfortably accommodates 200-400+ installed application icons in memory while DMR Launcher is active,
    // eliminating lag and main-thread re-rendering when swiping between App Drawer pages, Search, and Settings.
    private val cacheSizeKb = (maxMemoryKb / 8).coerceIn(16384, 65536)

    private val cache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return (bitmap.byteCount / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
    fun clear() {
        cache.evictAll()
    }
    fun trimToSize(maxSizeKb: Int) {
        cache.trimToSize(maxSizeKb)
    }
    fun size(): Int = cache.size()
    fun maxSize(): Int = cache.maxSize()

    /**
     * Evicts non-dock icons from the bitmap cache when memory pressure occurs,
     * retaining essential dock applications so home screen resumption remains instantaneous.
     */
    fun evictExceptDock(dockPackageNames: Set<String>) {
        val snapshot = cache.snapshot()
        for ((key, _) in snapshot) {
            val isDock = dockPackageNames.any { pkg -> key.startsWith("${pkg}_") }
            if (!isDock) {
                cache.remove(key)
            }
        }
    }
}

/**
 * Lightweight cache to check if an installed application's icon is adaptive without retaining drawables.
 */
object AdaptiveIconCheckCache {
    private val cache = LruCache<String, Boolean>(500)

    fun isAdaptive(packageName: String, context: android.content.Context?, directDrawable: Drawable? = null): Boolean {
        // If the direct drawable is already an AdaptiveIconDrawable, immediately confirm and cache
        if (directDrawable != null && extractAdaptiveIcon(directDrawable) != null) {
            cache.put(packageName, true)
            return true
        }

        cache.get(packageName)?.let { return it }
        if (context == null) return directDrawable?.let { extractAdaptiveIcon(it) != null } ?: false

        return try {
            val d = if (packageName == context.packageName) {
                androidx.core.content.res.ResourcesCompat.getDrawable(
                    context.resources,
                    com.example.R.mipmap.ic_launcher,
                    context.theme
                ) ?: context.packageManager.getApplicationIcon(packageName)
            } else {
                context.packageManager.getApplicationIcon(packageName)
            }
            val result = extractAdaptiveIcon(d) != null
            cache.put(packageName, result)
            result
        } catch (_: Throwable) {
            false
        }
    }

    fun clear() {
        cache.evictAll()
    }
}

private val HEXAGON_SHAPE: Shape = HexagonShape()
private val FLOWER_SHAPE: Shape = FlowerShape()

/**
 * Returns the Compose Shape corresponding to the adaptive icon shape setting.
 */
fun getAdaptiveIconShape(shapeName: String, enableAdaptiveIcons: Boolean = true): Shape {
    if (!enableAdaptiveIcons) return RectangleShape
    return when (shapeName.trim()) {
        "Circle" -> CircleShape
        "Squircle" -> RoundedCornerShape(28)
        "Rounded Square" -> RoundedCornerShape(18)
        "Hexagon", "hexagon" -> HEXAGON_SHAPE
        "Flower", "flower", "Petal", "petal" -> FLOWER_SHAPE
        "Teardrop" -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 50, bottomEndPercent = 12)
        "Square" -> RoundedCornerShape(4.dp)
        "System" -> RoundedCornerShape(28)
        else -> RoundedCornerShape(28)
    }
}

/**
 * Robustly extracts an AdaptiveIconDrawable if the provided drawable is an adaptive icon
 * or wrapped inside a platform or OEM DrawableWrapper, InsetDrawable, WrappedDrawable, or LayerDrawable.
 */
fun extractAdaptiveIcon(drawable: Drawable?): AdaptiveIconDrawable? {
    if (drawable == null) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (drawable is AdaptiveIconDrawable) return drawable
        if (drawable is android.graphics.drawable.DrawableWrapper) {
            val inner = drawable.drawable
            val extracted = extractAdaptiveIcon(inner)
            if (extracted != null) return extracted
        }
        if (drawable is android.graphics.drawable.InsetDrawable) {
            val inner = drawable.drawable
            val extracted = extractAdaptiveIcon(inner)
            if (extracted != null) return extracted
        }
        val unwrapped = DrawableCompat.unwrap<Drawable>(drawable)
        if (unwrapped !== drawable) {
            val extracted = extractAdaptiveIcon(unwrapped)
            if (extracted != null) return extracted
        }
        if (drawable is android.graphics.drawable.LayerDrawable) {
            for (i in 0 until drawable.numberOfLayers) {
                val layer = drawable.getDrawable(i)
                val extracted = extractAdaptiveIcon(layer)
                if (extracted != null) return extracted
            }
        }
        try {
            val method = drawable.javaClass.getMethod("getDrawable")
            val wrapped = method.invoke(drawable) as? Drawable
            val extracted = extractAdaptiveIcon(wrapped)
            if (extracted != null) return extracted
        } catch (_: Throwable) {}
        try {
            val method = drawable.javaClass.getMethod("getWrappedDrawable")
            val wrapped = method.invoke(drawable) as? Drawable
            val extracted = extractAdaptiveIcon(wrapped)
            if (extracted != null) return extracted
        } catch (_: Throwable) {}
    }
    return null
}

/**
 * Checks whether a rendered bitmap contains any non-transparent pixels.
 */
private fun isBitmapEmpty(bitmap: Bitmap): Boolean {
    val step = (bitmap.width / 8).coerceAtLeast(1)
    for (x in 0 until bitmap.width step step) {
        for (y in 0 until bitmap.height step step) {
            if ((bitmap.getPixel(x, y) ushr 24) > 10) {
                return false
            }
        }
    }
    return true
}

/**
 * Safely draws a drawable onto a canvas centered within safe optical bounds.
 */
private fun drawCenteredDrawable(
    drawable: Drawable,
    canvas: Canvas,
    canvasSize: Int,
    insetFactor: Float = 0f
) {
    val intrinsicWidth = drawable.intrinsicWidth
    val intrinsicHeight = drawable.intrinsicHeight

    val targetSize = if (insetFactor > 0f) {
        (canvasSize * (1f - insetFactor * 2f)).toInt().coerceAtLeast(1)
    } else {
        canvasSize
    }

    if (intrinsicWidth > 0 && intrinsicHeight > 0) {
        val aspect = intrinsicWidth.toFloat() / intrinsicHeight.toFloat()
        val drawW: Int
        val drawH: Int
        if (aspect >= 1f) {
            drawW = targetSize
            drawH = (targetSize / aspect).toInt().coerceAtLeast(1)
        } else {
            drawH = targetSize
            drawW = (targetSize * aspect).toInt().coerceAtLeast(1)
        }
        val left = (canvasSize - drawW) / 2
        val top = (canvasSize - drawH) / 2
        drawable.setBounds(left, top, left + drawW, top + drawH)
    } else {
        val offset = (canvasSize - targetSize) / 2
        drawable.setBounds(offset, offset, offset + targetSize, offset + targetSize)
    }

    drawable.draw(canvas)
}

/**
 * Renders an adaptive icon into a bitmap, handling foreground safe zones and legacy icon padding.
 */
fun renderAdaptiveIconBitmap(
    drawable: Drawable,
    size: Int,
    accentColor: Color = Color(0xFF6366F1),
    enableLegacyReshaping: Boolean = true,
    isMiniPreview: Boolean = false
): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    try {
        val adaptive = extractAdaptiveIcon(drawable)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && adaptive != null) {
            val bg = adaptive.background
            val fg = adaptive.foreground

            // Render background layer
            if (bg != null) {
                val bgOffset = (size * 0.25f).toInt()
                bg.setBounds(-bgOffset, -bgOffset, size + bgOffset, size + bgOffset)
                bg.draw(canvas)
            }

            // Render foreground layer directly onto canvas
            var foregroundDrawn = false
            if (fg != null) {
                try {
                    val fgOffset = (size * 0.25f).toInt()
                    fg.setBounds(-fgOffset, -fgOffset, size + fgOffset, size + fgOffset)
                    fg.draw(canvas)
                    foregroundDrawn = true
                } catch (_: Throwable) {}
            }

            if (!foregroundDrawn) {
                drawable.setBounds(0, 0, size, size)
                drawable.draw(canvas)
            }

            if (!isBitmapEmpty(bitmap)) {
                return bitmap
            }
        }

        if (enableLegacyReshaping) {
            val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor.toArgb()
            }
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)
            drawCenteredDrawable(drawable, canvas, size, insetFactor = 0.15f)
        } else {
            drawCenteredDrawable(drawable, canvas, size, insetFactor = 0f)
        }
    } catch (_: Throwable) {
        try {
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
        } catch (_: Throwable) {}
    }

    return bitmap
}

/**
 * Renders a themed (monochrome) adaptive icon using system/theme colours.
 */
fun renderThemedAdaptiveIcon(
    drawable: Drawable,
    size: Int,
    primaryColor: Color,
    containerColor: Color,
    enableLegacyReshaping: Boolean = true,
    isMiniPreview: Boolean = false
): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    try {
        val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = containerColor.toArgb()
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        val adaptive = extractAdaptiveIcon(drawable)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && adaptive != null) {
            var fgDrawable: Drawable? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                fgDrawable = adaptive.monochrome
            }
            if (fgDrawable == null) {
                fgDrawable = adaptive.foreground
            }

            var themedDrawn = false
            if (fgDrawable != null) {
                try {
                    val fgBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val fgCanvas = Canvas(fgBitmap)

                    val offset = (size * 0.25f).toInt()
                    fgDrawable.setBounds(-offset, -offset, size + offset, size + offset)
                    val tinted = fgDrawable.mutate()
                    DrawableCompat.setTint(tinted, primaryColor.toArgb())
                    tinted.draw(fgCanvas)

                    if (!isBitmapEmpty(fgBitmap)) {
                        canvas.drawBitmap(fgBitmap, 0f, 0f, null)
                        themedDrawn = true
                    }
                    fgBitmap.recycle()
                } catch (_: Throwable) {}
            }

            if (!themedDrawn) {
                val tinted = drawable.mutate()
                DrawableCompat.setTint(tinted, primaryColor.toArgb())
                drawCenteredDrawable(tinted, canvas, size, insetFactor = 0.15f)
            }
        } else {
            val tinted = drawable.mutate()
            DrawableCompat.setTint(tinted, primaryColor.toArgb())
            drawCenteredDrawable(tinted, canvas, size, insetFactor = if (enableLegacyReshaping) 0.15f else 0f)
        }
    } catch (_: Throwable) {
        try {
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
        } catch (_: Throwable) {}
    }

    return bitmap
}

/**
 * Safely fetches or creates an app icon Bitmap with LRU caching and Throwable protection.
 */
fun getOrRenderAppIconBitmap(
    shortcut: LauncherShortcut.App,
    enableAdaptiveIcons: Boolean,
    enableLegacyAdaptiveIcons: Boolean,
    enableThemedAdaptiveIcons: Boolean,
    themePrimary: Color,
    themeContainer: Color,
    targetSize: Int = 144,
    context: android.content.Context? = null
): Bitmap? {
    // Normalise icon target size into two standard buckets (mini preview: 72, standard: 144)
    // Eliminates redundant cached bitmaps for slight density/padding variations of the same app
    val effectiveSize = if (targetSize <= 80) 72 else 144
    val cacheKey = "${shortcut.packageName}_${shortcut.className}_${effectiveSize}_${enableAdaptiveIcons}_${enableLegacyAdaptiveIcons}_${enableThemedAdaptiveIcons}_${themePrimary.toArgb()}_${themeContainer.toArgb()}"

    IconBitmapCache.get(cacheKey)?.let { return it }

    val rawDrawable = shortcut.icon
    val adaptiveFromRaw = extractAdaptiveIcon(rawDrawable)
    val candidateDrawable: Drawable? = if (adaptiveFromRaw != null) {
        adaptiveFromRaw
    } else if (context != null) {
        try {
            val pmDrawable = if (shortcut.packageName == context.packageName) {
                androidx.core.content.res.ResourcesCompat.getDrawable(
                    context.resources,
                    com.example.R.mipmap.ic_launcher,
                    context.theme
                ) ?: context.packageManager.getApplicationIcon(shortcut.packageName)
            } else {
                val activityDrawable = if (shortcut.className.isNotBlank()) {
                    try {
                        context.packageManager.getActivityIcon(
                            android.content.ComponentName(shortcut.packageName, shortcut.className)
                        )
                    } catch (_: Throwable) {
                        null
                    }
                } else null
                activityDrawable ?: context.packageManager.getApplicationIcon(shortcut.packageName)
            }
            extractAdaptiveIcon(pmDrawable) ?: rawDrawable ?: pmDrawable
        } catch (_: Throwable) {
            rawDrawable
        }
    } else {
        rawDrawable
    }

    val drawable = candidateDrawable ?: return null

    return try {
        val bitmap = if (enableAdaptiveIcons && enableThemedAdaptiveIcons) {
            renderThemedAdaptiveIcon(
                drawable = drawable,
                size = effectiveSize,
                primaryColor = themePrimary,
                containerColor = themeContainer,
                enableLegacyReshaping = enableLegacyAdaptiveIcons
            )
        } else if (enableAdaptiveIcons) {
            renderAdaptiveIconBitmap(
                drawable = drawable,
                size = effectiveSize,
                accentColor = themePrimary,
                enableLegacyReshaping = enableLegacyAdaptiveIcons
            )
        } else {
            drawable.toBitmap(width = effectiveSize, height = effectiveSize)
        }
        if (bitmap != null) {
            IconBitmapCache.put(cacheKey, bitmap)
        }
        bitmap
    } catch (_: Throwable) {
        null
    }
}

/**
 * Helper function to create a unified ColorFilter for launcher icons.
 * Applies saturation, hue shift, and colour theme filter with configurable strength.
 */
fun createLauncherColorFilter(
    effectiveSaturation: Float = 1.0f,
    globalHueShiftDegrees: Float = 0f,
    enableGlobalColorFilter: Boolean = false,
    redPercent: Int = 100,
    greenPercent: Int = 100,
    bluePercent: Int = 100
): ColorFilter? {
    val cm = ColorMatrix()
    var isModified = false

    // 1. Saturation Filter
    if (effectiveSaturation < 0.99f) {
        val satMatrix = ColorMatrix().apply { setToSaturation(effectiveSaturation.coerceIn(0f, 1f)) }
        cm.timesAssign(satMatrix)
        isModified = true
    }

    // 2. Icon Hue Shift Filter (if set > 0°)
    if (globalHueShiftDegrees % 360f != 0f) {
        val hue = (globalHueShiftDegrees % 360f + 360f) % 360f
        val rad = Math.toRadians(hue.toDouble())
        val cos = Math.cos(rad).toFloat()
        val sin = Math.sin(rad).toFloat()
        val lumR = 0.213f
        val lumG = 0.715f
        val lumB = 0.072f
        val hueMatrix = ColorMatrix(floatArrayOf(
            lumR + cos * (1f - lumR) + sin * (-lumR), lumG + cos * (-lumG) + sin * (-lumG), lumB + cos * (-lumB) + sin * (1f - lumB), 0f, 0f,
            lumR + cos * (-lumR) + sin * 0.143f, lumG + cos * (1f - lumG) + sin * 0.140f, lumB + cos * (-lumB) + sin * (-0.283f), 0f, 0f,
            lumR + cos * (-lumR) + sin * (-(1f - lumR)), lumG + cos * (-lumG) + sin * lumG, lumB + cos * (1f - lumB) + sin * lumB, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ))
        cm.timesAssign(hueMatrix)
        isModified = true
    }

    // 3. Icon Colour Theme RGB Filter (if enabled)
    if (enableGlobalColorFilter) {
        val rScale = (redPercent / 100f).coerceIn(0f, 1f)
        val gScale = (greenPercent / 100f).coerceIn(0f, 1f)
        val bScale = (bluePercent / 100f).coerceIn(0f, 1f)

        val rgbMatrix = ColorMatrix(floatArrayOf(
            rScale, 0f,     0f,     0f, 0f,
            0f,     gScale, 0f,     0f, 0f,
            0f,     0f,     bScale, 0f, 0f,
            0f,     0f,     0f,     1f, 0f
        ))
        cm.timesAssign(rgbMatrix)
        isModified = true
    }

    return if (isModified) ColorFilter.colorMatrix(cm) else null
}
