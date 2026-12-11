package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.graphics.drawable.DrawableCompat

/**
 * Isolated API 26+ (Android O and newer) AdaptiveIconDrawable helpers.
 * Kept in a dedicated class annotated with [@RequiresApi] so Android 7 (API 24/25) ART
 * never attempts to load or verify [AdaptiveIconDrawable] references at runtime.
 */
@RequiresApi(Build.VERSION_CODES.O)
internal object AdaptiveIconApi26Helper {

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private object Api33Helper {
        fun getMonochrome(adaptive: AdaptiveIconDrawable): Drawable? = adaptive.monochrome
    }

    private fun extractAdaptiveIconInternal(drawable: Drawable?): AdaptiveIconDrawable? {
        if (drawable == null) return null
        if (drawable is AdaptiveIconDrawable) return drawable
        if (drawable is DrawableWrapper) {
            val extracted = extractAdaptiveIconInternal(drawable.drawable)
            if (extracted != null) return extracted
        }
        if (drawable is InsetDrawable) {
            val extracted = extractAdaptiveIconInternal(drawable.drawable)
            if (extracted != null) return extracted
        }
        val unwrapped = DrawableCompat.unwrap<Drawable>(drawable)
        if (unwrapped !== drawable) {
            val extracted = extractAdaptiveIconInternal(unwrapped)
            if (extracted != null) return extracted
        }
        if (drawable is LayerDrawable) {
            for (i in 0 until drawable.numberOfLayers) {
                val extracted = extractAdaptiveIconInternal(drawable.getDrawable(i))
                if (extracted != null) return extracted
            }
        }
        try {
            val method = drawable.javaClass.getMethod("getDrawable")
            val wrapped = method.invoke(drawable) as? Drawable
            val extracted = extractAdaptiveIconInternal(wrapped)
            if (extracted != null) return extracted
        } catch (_: Throwable) {}
        try {
            val method = drawable.javaClass.getMethod("getWrappedDrawable")
            val wrapped = method.invoke(drawable) as? Drawable
            val extracted = extractAdaptiveIconInternal(wrapped)
            if (extracted != null) return extracted
        } catch (_: Throwable) {}
        return null
    }

    fun isAdaptiveIcon(drawable: Drawable?): Boolean = extractAdaptiveIconInternal(drawable) != null

    fun unwrapAdaptiveDrawable(drawable: Drawable?): Drawable? = extractAdaptiveIconInternal(drawable)

    fun tryRenderAdaptiveBitmap(
        drawable: Drawable,
        size: Int,
        isBitmapEmpty: (Bitmap) -> Boolean
    ): Bitmap? {
        val adaptive = extractAdaptiveIconInternal(drawable) ?: return null
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bg = adaptive.background
        val fg = adaptive.foreground
        if (bg != null) {
            val bgOffset = (size * 0.25f).toInt()
            val oldBgBounds = bg.copyBounds()
            try {
                bg.setBounds(-bgOffset, -bgOffset, size + bgOffset, size + bgOffset)
                bg.draw(canvas)
            } finally {
                bg.bounds = oldBgBounds
            }
        }

        var foregroundDrawn = false
        if (fg != null) {
            val oldFgBounds = fg.copyBounds()
            try {
                val fgOffset = (size * 0.25f).toInt()
                fg.setBounds(-fgOffset, -fgOffset, size + fgOffset, size + fgOffset)
                fg.draw(canvas)
                foregroundDrawn = true
            } catch (_: Throwable) {
            } finally {
                fg.bounds = oldFgBounds
            }
        }

        if (!foregroundDrawn) {
            val oldBounds = drawable.copyBounds()
            try {
                drawable.setBounds(0, 0, size, size)
                drawable.draw(canvas)
            } finally {
                drawable.bounds = oldBounds
            }
        }

        return if (!isBitmapEmpty(bitmap)) bitmap else null
    }

    fun tryRenderThemedAdaptiveBitmap(
        drawable: Drawable,
        size: Int,
        primaryArgb: Int,
        containerArgb: Int,
        isBitmapEmpty: (Bitmap) -> Boolean
    ): Bitmap? {
        val adaptive = extractAdaptiveIconInternal(drawable) ?: return null
        val fgDrawable: Drawable? = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Api33Helper.getMonochrome(adaptive)
        } else {
            null
        }) ?: adaptive.foreground

        if (fgDrawable == null) return null

        val fgBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        return try {
            val fgCanvas = Canvas(fgBitmap)
            val offset = (size * 0.25f).toInt()
            val copy = fgDrawable.constantState?.newDrawable()?.mutate() ?: fgDrawable.mutate()
            copy.setBounds(-offset, -offset, size + offset, size + offset)
            DrawableCompat.setTint(copy, primaryArgb)
            copy.draw(fgCanvas)

            if (!isBitmapEmpty(fgBitmap)) {
                val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val resultCanvas = Canvas(result)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = containerArgb }
                resultCanvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)
                resultCanvas.drawBitmap(fgBitmap, 0f, 0f, null)
                result
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            fgBitmap.recycle()
        }
    }

    fun tryRenderDockCacheBitmap(
        drawable: Drawable,
        size: Int,
        densityDpi: Int
    ): Bitmap? {
        val adaptive = extractAdaptiveIconInternal(drawable) ?: return null
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.density = densityDpi
        val canvas = Canvas(bmp)
        val bg = adaptive.background
        val fg = adaptive.foreground
        val offset = (size * 0.25f).toInt()
        if (bg != null) {
            val oldBgBounds = bg.copyBounds()
            try {
                bg.setBounds(-offset, -offset, size + offset, size + offset)
                bg.draw(canvas)
            } finally {
                bg.bounds = oldBgBounds
            }
        }
        if (fg != null) {
            val oldFgBounds = fg.copyBounds()
            try {
                fg.setBounds(-offset, -offset, size + offset, size + offset)
                fg.draw(canvas)
            } finally {
                fg.bounds = oldFgBounds
            }
        }
        return bmp
    }
}
