package com.example.data.cache

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import com.example.data.model.LauncherShortcut
import com.example.ui.components.extractAdaptiveIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Disk cache manager for Dock icons and Dock folder icons.
 * Enables instant loading of dock items on boot on slow devices.
 */
class DockIconCache(private val context: Context) {
    private val cacheDir = File(context.cacheDir, "dock_icon_cache")
    private val metaFile = File(cacheDir, "dock_apps_meta.json")
    private val drawerCacheDir = File(context.cacheDir, "app_drawer_cache")

    init {
        // Clean up legacy app_drawer_cache directory from disk to reclaim flash storage and prevent memory inflation
        try {
            if (drawerCacheDir.exists()) {
                drawerCacheDir.deleteRecursively()
            }
        } catch (_: Throwable) {}
    }

    /**
     * Decodes a bitmap from file with inSampleSize downsampling to the desired size.
     */
    private fun decodeSampledBitmapFromFile(path: String, reqWidth: Int = 144, reqHeight: Int = 144): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(path, options)
            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888
            BitmapFactory.decodeFile(path, options)
        } catch (e: Throwable) {
            null
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun cacheFileName(packageName: String, className: String): String {
        val sanitizedClass = className.replace('/', '_')
        return if (sanitizedClass.isBlank()) {
            "$packageName.png"
        } else {
            "${packageName}_${sanitizedClass}.png"
        }
    }

    /**
     * Fast-loads cached dock app shortcuts from disk cache.
     */
    suspend fun getCachedDockApps(): List<LauncherShortcut.App> = withContext(Dispatchers.IO) {
        if (!metaFile.exists()) return@withContext emptyList()
        val result = mutableListOf<LauncherShortcut.App>()
        try {
            val jsonStr = metaFile.readText()
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val pkgName = obj.optString("packageName")
                val label = obj.optString("label")
                val className = obj.optString("className")
                if (pkgName.isNotBlank()) {
                    val componentId = LauncherShortcut.appComponentId(pkgName, className)
                    val componentImageFile = File(cacheDir, cacheFileName(pkgName, className))
                    val legacyImageFile = File(cacheDir, "$pkgName.png")
                    val imageFile = when {
                        componentImageFile.exists() && componentImageFile.length() > 0 -> componentImageFile
                        legacyImageFile.exists() && legacyImageFile.length() > 0 -> legacyImageFile
                        else -> null
                    }
                    val drawable = if (imageFile != null) {
                        try {
                            val bitmap = decodeSampledBitmapFromFile(imageFile.absolutePath, 192, 192)
                            if (bitmap != null) {
                                bitmap.density = context.resources.displayMetrics.densityDpi
                                BitmapDrawable(context.resources, bitmap)
                            } else null
                        } catch (e: Throwable) {
                            null
                        }
                    } else null

                    result.add(
                        LauncherShortcut.App(
                            id = componentId,
                            label = if (label.isNotBlank()) label else pkgName,
                            packageName = pkgName,
                            className = className,
                            icon = drawable
                        )
                    )
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        result
    }

    /**
     * Saves dock app shortcuts (labels, package names, class names, and icon Bitmaps) to disk cache.
     */
    suspend fun saveDockAppsCache(apps: List<LauncherShortcut.App>) = withContext(Dispatchers.IO) {
        try {
            if (!cacheDir.exists()) {
                cacheDir.mkdirs()
            }
            val jsonArray = JSONArray()
            val validFileNames = mutableSetOf<String>()

            for (app in apps) {
                val fileName = cacheFileName(app.packageName, app.className)
                validFileNames.add(fileName)
                val obj = JSONObject().apply {
                    put("id", app.id)
                    put("packageName", app.packageName)
                    put("label", app.label)
                    put("className", app.className)
                }
                jsonArray.put(obj)

                val iconDrawable = app.icon ?: run {
                    try {
                        if (app.className.isNotBlank()) {
                            context.packageManager.getActivityIcon(ComponentName(app.packageName, app.className))
                        } else {
                            context.packageManager.getApplicationIcon(app.packageName)
                        }
                    } catch (_: Throwable) {
                        try {
                            context.packageManager.getApplicationIcon(app.packageName)
                        } catch (_: Throwable) {
                            null
                        }
                    }
                }

                if (iconDrawable != null) {
                    val imageFile = File(cacheDir, fileName)
                    try {
                        val density = context.resources.displayMetrics.densityDpi
                        val adaptive = extractAdaptiveIcon(iconDrawable)
                        val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && adaptive != null) {
                            val size = 192
                            val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                            b.density = density
                            val canvas = Canvas(b)
                            val bg = adaptive.background
                            val fg = adaptive.foreground
                            val offset = (size * 0.25f).toInt()
                            if (bg != null) {
                                bg.setBounds(-offset, -offset, size + offset, size + offset)
                                bg.draw(canvas)
                            }
                            if (fg != null) {
                                fg.setBounds(-offset, -offset, size + offset, size + offset)
                                fg.draw(canvas)
                            }
                            b
                        } else {
                            val width = iconDrawable.intrinsicWidth.takeIf { it > 0 } ?: 192
                            val height = iconDrawable.intrinsicHeight.takeIf { it > 0 } ?: 192
                            val b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            b.density = density
                            val canvas = Canvas(b)
                            val oldBounds = iconDrawable.bounds
                            iconDrawable.setBounds(0, 0, width, height)
                            iconDrawable.draw(canvas)
                            iconDrawable.bounds = oldBounds
                            b
                        }

                        FileOutputStream(imageFile).use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    } catch (e: Throwable) {
                        e.printStackTrace()
                    }
                }
            }

            metaFile.writeText(jsonArray.toString())

            // Clean up old cached images not in current dock
            cacheDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".png") && file.name !in validFileNames) {
                    file.delete()
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    /**
     * Given target dock keys ("pkg/cls" or legacy "pkg"), loads cached ones, and for any missing targets
     * performs a targeted fast PackageManager query just for those specific dock apps/activities.
     */
    suspend fun getFastDockApps(dockPackages: Set<String>): List<LauncherShortcut.App> = withContext(Dispatchers.IO) {
        if (dockPackages.isEmpty()) return@withContext emptyList()

        val cached = getCachedDockApps().associateBy { it.id }.toMutableMap()
        val missingTargets = dockPackages.filterNot { target ->
            cached.containsKey(target) || (!target.contains('/') && cached.values.any { it.packageName == target })
        }.toSet()

        if (missingTargets.isNotEmpty()) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(mainIntent, 0)
                }
            } catch (_: Throwable) {
                emptyList()
            }

            val newlyLoaded = mutableListOf<LauncherShortcut.App>()
            try {
                for (ri in resolveInfos) {
                    try {
                        val actInfo = ri.activityInfo ?: continue
                        val pkg = actInfo.packageName ?: continue
                        val cls = actInfo.name ?: ""
                        val compId = LauncherShortcut.appComponentId(pkg, cls)
                        if (compId in missingTargets || pkg in missingTargets) {
                            val label = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }
                            val icon = try { ri.loadIcon(pm) } catch (_: Throwable) { null }
                            val app = LauncherShortcut.App(
                                id = compId,
                                label = label,
                                packageName = pkg,
                                className = cls,
                                icon = icon
                            )
                            cached[compId] = app
                            newlyLoaded.add(app)
                        }
                    } catch (_: Throwable) {}
                }
            } catch (_: Throwable) {}
            if (newlyLoaded.isNotEmpty()) {
                saveDockAppsCache(cached.values.toList())
            }
        }

        cached.values.toList()
    }

    /**
     * App drawer shortcuts do not pre-decode bitmaps into RAM to conserve heap memory.
     * Icons are rendered lazily on-demand when each icon item enters the viewport.
     */
    suspend fun getCachedAppDrawerApps(): List<LauncherShortcut.App> = emptyList()

    /**
     * App drawer disk bitmap caching omitted to eliminate flash disk wear and memory churn.
     */
    suspend fun saveAppDrawerAppsCache(apps: List<LauncherShortcut.App>) {
        // No-op: icons are rendered on demand by AdaptiveIconRenderer
    }

    /**
     * Clears all cached icon images and metadata (dock and app drawer) from disk.
     */
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        try {
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { it.delete() }
            }
            if (drawerCacheDir.exists()) {
                drawerCacheDir.listFiles()?.forEach { it.delete() }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
