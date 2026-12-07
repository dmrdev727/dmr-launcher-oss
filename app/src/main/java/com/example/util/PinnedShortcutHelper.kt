package com.example.util

import android.app.ActivityOptions
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Process
import android.util.Log
import android.util.LruCache
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Utility helper for managing, persisting, and launching Pinned Shortcuts
 * (e.g. Progressive Web Apps or "Add to Home" links from web browsers and other apps).
 *
 * All operations respect Material Design guidelines and British English terminology.
 */
object PinnedShortcutHelper {

    private const val TAG = "PinnedShortcutHelper"
    private const val ICONS_DIR = "pinned_shortcut_icons"

    // High performance in-memory LRU cache to prevent disk reads on every recomposition
    private val iconCache = LruCache<String, Bitmap>(60)

    /**
     * Clears in-memory icon cache on low-memory condition.
     */
    fun clearIconCache() {
        iconCache.evictAll()
    }

    /**
     * Persists a shortcut bitmap into the app's private files directory.
     * Sanitises the filename to avoid collisions and path injection.
     */
    suspend fun saveShortcutIconToDisk(
        context: Context,
        packageName: String,
        shortcutId: String,
        bitmap: Bitmap
    ): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, ICONS_DIR).apply {
                if (!exists()) mkdirs()
            }
            // Sanitise package and shortcut ID for safe local filename
            val safePkg = packageName.replace("[^a-zA-Z0-9._-]".toRegex(), "_")
            val safeId = shortcutId.replace("[^a-zA-Z0-9._-]".toRegex(), "_")
            val targetFile = File(dir, "${safePkg}_${safeId}.png")

            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            val absolutePath = targetFile.absolutePath
            iconCache.put(absolutePath, bitmap)
            absolutePath
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to save pinned shortcut icon to disk", e)
            null
        }
    }

    /**
     * Loads a cached icon bitmap, utilizing the in-memory LRU cache first.
     */
    fun getOrLoadShortcutIconBitmap(iconPath: String?): Bitmap? {
        if (iconPath.isNullOrBlank()) return null
        val memoryHit = iconCache.get(iconPath)
        if (memoryHit != null) return memoryHit

        val diskBitmap = loadShortcutIconBitmap(iconPath)
        if (diskBitmap != null) {
            iconCache.put(iconPath, diskBitmap)
        }
        return diskBitmap
    }

    /**
     * Loads a cached icon bitmap directly from internal disk storage.
     */
    fun loadShortcutIconBitmap(iconPath: String?): Bitmap? {
        if (iconPath.isNullOrBlank()) return null
        return try {
            val file = File(iconPath)
            if (file.exists() && file.canRead()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                null
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to load cached shortcut icon bitmap from $iconPath", e)
            null
        }
    }

    /**
     * Deletes a cached shortcut icon file from internal storage when unpinned.
     */
    suspend fun deleteShortcutIconFromDisk(iconPath: String?) = withContext(Dispatchers.IO) {
        if (iconPath.isNullOrBlank()) return@withContext
        try {
            iconCache.remove(iconPath)
            val file = File(iconPath)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Throwable) {}
    }

    /**
     * Launches an accepted pinned shortcut using Android LauncherApps system service.
     */
    fun launchPinnedShortcut(context: Context, shortcutId: String, packageName: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            if (launcherApps != null && launcherApps.hasShortcutHostPermission()) {
                val options = try {
                    ActivityOptions.makeCustomAnimation(
                        context,
                        R.anim.fade_expand_enter,
                        R.anim.fade_expand_exit
                    ).toBundle()
                } catch (_: Throwable) {
                    null
                }

                try {
                    launcherApps.startShortcut(
                        packageName,
                        shortcutId,
                        null,
                        options,
                        Process.myUserHandle()
                    )
                    return true
                } catch (e: Throwable) {
                    Log.e(TAG, "LauncherApps.startShortcut failed for $packageName / $shortcutId", e)
                }
            }
        }

        // Fallback: Launch the parent application
        return AppLaunchHelper.launchApp(context, packageName)
    }
}
