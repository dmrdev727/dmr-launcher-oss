package com.example.ui.screens.search

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap

/**
 * Memory-safe LRU bitmap cache for search result activity icons and dynamic deep-link shortcut icons.
 * Prevents redundant GC allocations during fast search typing.
 */
object SearchScreenBitmapCache {
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    // Allocate strictly up to 1/64th of total available heap (min 512KB, max 2MB)
    private val cacheSizeKb = (maxMemoryKb / 64).coerceIn(512, 2048)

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
}

/**
 * Safely resolves and caches an Activity's icon Bitmap lazily on demand from PackageManager.
 * This avoids holding hundreds of raw Drawable objects permanently in memory.
 */
fun getOrRenderActivityIcon(
    context: Context,
    packageName: String,
    className: String,
    targetSize: Int = 120
): Bitmap? {
    val cacheKey = "act_${packageName}/${className}_$targetSize"
    SearchScreenBitmapCache.get(cacheKey)?.let { return it }

    return try {
        val pm = context.packageManager
        val component = android.content.ComponentName(packageName, className)
        val drawable: Drawable? = try {
            pm.getActivityIcon(component)
        } catch (_: Throwable) {
            try {
                pm.getApplicationIcon(packageName)
            } catch (_: Throwable) {
                null
            }
        }
        if (drawable == null) return null

        val bitmap = if (com.example.ui.components.isAdaptiveIconDrawable(drawable)) {
            com.example.ui.components.renderAdaptiveIconBitmap(drawable, targetSize)
        } else {
            drawable.toBitmap(width = targetSize, height = targetSize)
        }
        SearchScreenBitmapCache.put(cacheKey, bitmap)
        bitmap
    } catch (_: Throwable) {
        null
    }
}

/**
 * Safely converts an Activity's Drawable icon to a cached Bitmap.
 */
fun getOrRenderActivityIcon(key: String, drawable: Drawable?, targetSize: Int = 120): Bitmap? {
    if (drawable == null) return null
    val cacheKey = "act_${key}_$targetSize"
    SearchScreenBitmapCache.get(cacheKey)?.let { return it }

    return try {
        val bitmap = if (com.example.ui.components.isAdaptiveIconDrawable(drawable)) {
            com.example.ui.components.renderAdaptiveIconBitmap(drawable, targetSize)
        } else {
            drawable.toBitmap(width = targetSize, height = targetSize)
        }
        SearchScreenBitmapCache.put(cacheKey, bitmap)
        bitmap
    } catch (_: Throwable) {
        null
    }
}
