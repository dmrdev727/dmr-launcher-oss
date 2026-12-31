package com.example.util

import android.app.ActivityOptions
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Process
import android.util.Base64
import android.util.Log
import android.util.LruCache
import android.widget.Toast
import androidx.annotation.RequiresApi
import com.example.R
import com.example.data.model.PinnedShortcutEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Summary of reconciling restored pinned shortcuts against Android's [LauncherApps] shortcut service.
 */
data class PinnedShortcutReconcileResult(
    val availableKeys: Set<Pair<String, String>> = emptySet(),
    val missingKeys: Set<Pair<String, String>> = emptySet()
)

/**
 * Utility helper for managing, persisting, and launching Pinned Shortcuts
 * (e.g. Progressive Web Apps or "Add to Home" links from web browsers and other apps).
 *
 * All operations respect Material Design guidelines and British English terminology.
 */
object PinnedShortcutHelper {

    private const val TAG = "PinnedShortcutHelper"
    private const val ICONS_DIR = "pinned_shortcut_icons"

    private const val MAX_ICON_SIZE_PX = 192
    private const val MAX_BACKUP_ICON_BYTES = 512 * 1024

    // Byte-bounded in-memory LRU cache (max 4 MB) to prevent disk reads on recomposition without unbounded bitmap growth
    private val iconCache = object : LruCache<String, Bitmap>(4096) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return (bitmap.byteCount / 1024).coerceAtLeast(1)
        }
    }

    /**
     * Clears in-memory icon cache when UI is hidden or under memory pressure.
     */
    fun clearIconCache() {
        iconCache.evictAll()
    }

    private fun scaleBitmapToMaxSize(bitmap: Bitmap, maxSizePx: Int = MAX_ICON_SIZE_PX): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxSizePx && h <= maxSizePx) return bitmap
        val aspect = w.toFloat() / h.coerceAtLeast(1).toFloat()
        val targetW: Int
        val targetH: Int
        if (aspect >= 1f) {
            targetW = maxSizePx
            targetH = (maxSizePx / aspect).toInt().coerceAtLeast(1)
        } else {
            targetH = maxSizePx
            targetW = (maxSizePx * aspect).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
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

            val boundedBitmap = scaleBitmapToMaxSize(bitmap, MAX_ICON_SIZE_PX)
            FileOutputStream(targetFile).use { out ->
                boundedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            val absolutePath = targetFile.absolutePath
            iconCache.put(absolutePath, boundedBitmap)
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
     * Loads a cached icon bitmap directly from internal disk storage, downsampled to [maxSizePx].
     */
    fun loadShortcutIconBitmap(iconPath: String?, maxSizePx: Int = MAX_ICON_SIZE_PX): Bitmap? {
        if (iconPath.isNullOrBlank()) return null
        return try {
            val file = File(iconPath)
            if (file.exists() && file.canRead()) {
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFile(file.absolutePath, options)
                if (options.outWidth <= 0 || options.outHeight <= 0) {
                    return BitmapFactory.decodeFile(file.absolutePath)
                }
                options.inSampleSize = calculateInSampleSize(options, maxSizePx, maxSizePx)
                options.inJustDecodeBounds = false
                options.inPreferredConfig = Bitmap.Config.ARGB_8888
                BitmapFactory.decodeFile(file.absolutePath, options)?.let { decoded ->
                    scaleBitmapToMaxSize(decoded, maxSizePx)
                }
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
     * Reads a persisted shortcut icon file and encodes it as a compact Base64 string for JSON backups.
     * Returns null if the file does not exist, is unreadable, or exceeds [MAX_BACKUP_ICON_BYTES].
     */
    fun encodeIconFileToBase64(iconPath: String?): String? {
        if (iconPath.isNullOrBlank()) return null
        return try {
            val file = File(iconPath)
            if (!file.exists() || !file.canRead()) return null
            if (file.length() <= 0L || file.length() > MAX_BACKUP_ICON_BYTES) return null
            val bytes = file.readBytes()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to encode pinned shortcut icon from $iconPath", e)
            null
        }
    }

    /**
     * Decodes a Base64-encoded icon from a backup JSON, validates it as a bitmap, and persists it
     * to this install's private files directory.
     */
    suspend fun saveShortcutIconFromBase64(
        context: Context,
        packageName: String,
        shortcutId: String,
        iconBase64: String
    ): String? = withContext(Dispatchers.IO) {
        if (iconBase64.isBlank()) return@withContext null
        try {
            val bytes = Base64.decode(iconBase64, Base64.DEFAULT)
            if (bytes.isEmpty() || bytes.size > MAX_BACKUP_ICON_BYTES) return@withContext null
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            saveShortcutIconToDisk(
                context = context,
                packageName = packageName,
                shortcutId = shortcutId,
                bitmap = bitmap
            )
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to restore pinned shortcut icon for $packageName / $shortcutId", e)
            null
        }
    }

    /**
     * Reconciles restored pinned shortcuts against Android's [LauncherApps] shortcut service.
     * Re-pins any restored shortcut IDs that Android still recognises (grouped per package so
     * existing pinned shortcuts for the same package are never accidentally unpinned).
     *
     * When DMR Launcher lacks shortcut host permission (e.g. not currently set as default launcher)
     * or on API < 26, fails open with no missing keys so users are not shown false warnings.
     */
    fun reconcileAndRepinShortcuts(
        context: Context,
        shortcuts: List<PinnedShortcutEntity>
    ): PinnedShortcutReconcileResult {
        if (shortcuts.isEmpty() || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return PinnedShortcutReconcileResult()
        }
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return PinnedShortcutReconcileResult()
        if (!launcherApps.hasShortcutHostPermission()) {
            return PinnedShortcutReconcileResult()
        }

        val userHandle = Process.myUserHandle()
        val available = mutableSetOf<Pair<String, String>>()
        val missing = mutableSetOf<Pair<String, String>>()

        shortcuts.groupBy { it.packageName }.forEach { (packageName, pkgShortcuts) ->
            val knownIds = queryKnownShortcutIdsForPackage(launcherApps, packageName)
            if (knownIds == null) {
                // Unable to query package (transient/system error) — do not mark as missing
                return@forEach
            }
            val currentlyPinnedIds = queryCurrentlyPinnedIdsForPackage(launcherApps, packageName)
            val restorableIds = pkgShortcuts.map { it.shortcutId }.filter { it in knownIds }
            val needsRepin = restorableIds.any { it !in currentlyPinnedIds }

            if (needsRepin) {
                val mergedPins = (currentlyPinnedIds + restorableIds).toList()
                try {
                    launcherApps.pinShortcuts(packageName, mergedPins, userHandle)
                } catch (e: Throwable) {
                    Log.w(TAG, "pinShortcuts failed during restore for $packageName", e)
                }
            }

            pkgShortcuts.forEach { ps ->
                val key = ps.packageName to ps.shortcutId
                if (ps.shortcutId in knownIds) {
                    available.add(key)
                } else {
                    missing.add(key)
                }
            }
        }

        return PinnedShortcutReconcileResult(
            availableKeys = available,
            missingKeys = missing
        )
    }

    /**
     * Finds a single unambiguous missing/unavailable restored shortcut with the same package name
     * and label so a newly re-pinned PWA or shortcut can relink in place without losing its folder,
     * dock slot, category, or hidden state.
     */
    fun findUnavailableRelinkCandidate(
        context: Context,
        existingShortcuts: List<PinnedShortcutEntity>,
        packageName: String,
        label: String
    ): PinnedShortcutEntity? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val normalizedLabel = label.trim()
        if (normalizedLabel.isEmpty()) return null

        val matchingByPkgAndLabel = existingShortcuts.filter {
            it.packageName == packageName &&
                it.label.trim().equals(normalizedLabel, ignoreCase = true)
        }
        if (matchingByPkgAndLabel.isEmpty()) return null

        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return null
        if (!launcherApps.hasShortcutHostPermission()) return null

        val knownIds = queryKnownShortcutIdsForPackage(launcherApps, packageName) ?: return null
        val unavailableMatches = matchingByPkgAndLabel.filter { it.shortcutId !in knownIds }
        return unavailableMatches.singleOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun queryKnownShortcutIdsForPackage(
        launcherApps: LauncherApps,
        packageName: String
    ): Set<String>? = try {
        var flags = LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            flags = flags or LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED
        }
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setQueryFlags(flags)
        }
        launcherApps.getShortcuts(query, Process.myUserHandle())
            ?.map { it.id }
            ?.toSet()
            ?: emptySet()
    } catch (e: Throwable) {
        Log.w(TAG, "Failed to query shortcuts for $packageName", e)
        null
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun queryCurrentlyPinnedIdsForPackage(
        launcherApps: LauncherApps,
        packageName: String
    ): Set<String> = try {
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        }
        launcherApps.getShortcuts(query, Process.myUserHandle())
            ?.map { it.id }
            ?.toSet()
            ?: emptySet()
    } catch (_: Throwable) {
        emptySet()
    }

    /**
     * Launches an accepted pinned shortcut using Android LauncherApps system service.
     * If launching initially fails because the shortcut is unpinned after a restore,
     * attempts to re-pin it once (preserving existing pins for the same package) and retries.
     * When the shortcut is no longer registered with Android, shows an explanatory toast
     * instead of silently opening the parent browser/application.
     */
    fun launchPinnedShortcut(
        context: Context,
        shortcutId: String,
        packageName: String,
        label: String? = null,
        appName: String? = null
    ): Boolean {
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

                val userHandle = Process.myUserHandle()
                try {
                    launcherApps.startShortcut(
                        packageName,
                        shortcutId,
                        null,
                        options,
                        userHandle
                    )
                    return true
                } catch (e: Throwable) {
                    Log.e(TAG, "LauncherApps.startShortcut failed for $packageName / $shortcutId", e)
                }

                // Attempt one re-pin + retry if Android still knows about this shortcut ID
                val knownIds = queryKnownShortcutIdsForPackage(launcherApps, packageName)
                if (knownIds != null && shortcutId in knownIds) {
                    try {
                        val currentlyPinned = queryCurrentlyPinnedIdsForPackage(launcherApps, packageName)
                        if (shortcutId !in currentlyPinned) {
                            launcherApps.pinShortcuts(
                                packageName,
                                (currentlyPinned + shortcutId).toList(),
                                userHandle
                            )
                        }
                        launcherApps.startShortcut(
                            packageName,
                            shortcutId,
                            null,
                            options,
                            userHandle
                        )
                        return true
                    } catch (e: Throwable) {
                        Log.e(TAG, "Retry after re-pin failed for $packageName / $shortcutId", e)
                    }
                }

                // Shortcut is missing from Android's shortcut service: inform the user clearly
                val displayLabel = label?.takeIf { it.isNotBlank() } ?: shortcutId
                val displayApp = appName?.takeIf { it.isNotBlank() } ?: packageName.substringAfterLast('.')
                try {
                    Toast.makeText(
                        context,
                        context.getString(R.string.toast_pinned_shortcut_unavailable, displayLabel, displayApp),
                        Toast.LENGTH_LONG
                    ).show()
                } catch (_: Throwable) {}
                return false
            }
        }

        // Fallback when API < 26 or DMR Launcher does not currently hold shortcut host permission
        return AppLaunchHelper.launchApp(context, packageName)
    }
}
