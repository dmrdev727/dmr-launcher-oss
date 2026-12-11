package com.example.util

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DynamicAppShortcut(
    val id: String,
    val packageName: String,
    val shortcutId: String,
    val shortLabel: String,
    val longLabel: String?,
    val appName: String = "",
    val iconBitmap: Bitmap? = null,
    val intent: Intent?,
    @Deprecated("Use iconBitmap to prevent Context retention and eliminate UI thread rasterization")
    val icon: Drawable? = null
)

object AppShortcutHelper {

    // Fast in-memory LRU cache to prevent repeated Binder IPC overhead and eliminate UI stutter
    private val shortcutCache = LruCache<String, List<DynamicAppShortcut>>(30)

    /**
     * Clears cached shortcuts (e.g. after package changes or memory trim).
     */
    fun clearCache() {
        shortcutCache.evictAll()
    }

    /**
     * Clears cached shortcuts for a specific package so fresh shortcuts are queried.
     */
    fun clearCacheForPackage(packageName: String) {
        shortcutCache.remove(packageName)
    }

    /**
     * Queries dynamic and manifest shortcuts for a given package on Dispatchers.IO.
     * Prevents UI thread IPC and rasterizes icons into standalone Bitmaps decoupled from Context.
     */
    suspend fun getDynamicShortcutsForPackage(
        context: Context,
        packageName: String,
        maxCount: Int = 5
    ): List<DynamicAppShortcut> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val cached = shortcutCache.get(packageName)
        if (cached != null) {
            return@withContext cached.take(maxCount)
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        val mapped = try {
            Api25ShortcutHelper.getDynamicShortcutsForPackage(appContext, packageName)
        } catch (_: Throwable) {
            emptyList()
        }
        if (mapped.isNotEmpty()) {
            shortcutCache.put(packageName, mapped)
        }
        mapped.take(maxCount)
    }

    /**
     * Queries all dynamic and manifest app shortcuts across all installed applications on Dispatchers.IO.
     * Tries global shortcut query first, and seamlessly falls back to querying per-package if global query returns empty
     * or throws SecurityException on OEM ROMs.
     */
    suspend fun getAllDynamicShortcuts(context: Context): List<DynamicAppShortcut> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        try {
            Api25ShortcutHelper.getAllDynamicShortcuts(context.applicationContext)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun launchDynamicShortcut(context: Context, shortcut: DynamicAppShortcut) {
        val options = try {
            ActivityOptions.makeCustomAnimation(
                context,
                R.anim.fade_expand_enter,
                R.anim.fade_expand_exit
            ).toBundle()
        } catch (_: Exception) {
            null
        }

        var launched = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            launched = try {
                Api25ShortcutHelper.startShortcut(context, shortcut.packageName, shortcut.shortcutId, options)
            } catch (_: Throwable) {
                false
            }
        }

        if (!launched) {
            shortcut.intent?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try {
                    if (options != null) {
                        context.startActivity(intent, options)
                    } else {
                        context.startActivity(intent)
                    }
                    launched = true
                } catch (_: Throwable) {
                    try {
                        context.startActivity(intent)
                        launched = true
                    } catch (_: Throwable) {}
                }
            }
        }

        if (!launched) {
            AppLaunchHelper.launchApp(context, shortcut.packageName)
        }
    }

    @RequiresApi(Build.VERSION_CODES.N_MR1)
    private object Api25ShortcutHelper {
        fun getDynamicShortcutsForPackage(
            appContext: Context,
            packageName: String
        ): List<DynamicAppShortcut> {
            val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return emptyList()
            val pm = appContext.packageManager
            val densityDpi = appContext.resources.displayMetrics.densityDpi
            val targetSizePx = (28 * appContext.resources.displayMetrics.density).toInt().coerceIn(48, 128)

            val appLabel = try {
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
            } catch (_: Exception) { packageName }

            return try {
                val query = LauncherApps.ShortcutQuery().apply {
                    setQueryFlags(
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                    )
                    setPackage(packageName)
                }
                val shortcuts = launcherApps.getShortcuts(query, Process.myUserHandle()) ?: emptyList()
                shortcuts.mapNotNull { shortcutInfo ->
                    // Ensure pure pinned shortcuts (e.g. pinned website shortcuts from browsers) never leak into App Shortcuts
                    if (shortcutInfo.isPinned) return@mapNotNull null
                    try {
                        val iconBitmap = try {
                            val drawable = launcherApps.getShortcutIconDrawable(shortcutInfo, densityDpi)
                            drawable?.toBitmap(targetSizePx, targetSizePx)
                        } catch (_: Throwable) {
                            null
                        }
                        DynamicAppShortcut(
                            id = "${shortcutInfo.getPackage()}_${shortcutInfo.id}",
                            packageName = shortcutInfo.getPackage(),
                            shortcutId = shortcutInfo.id,
                            shortLabel = shortcutInfo.shortLabel?.toString() ?: shortcutInfo.id,
                            longLabel = shortcutInfo.longLabel?.toString(),
                            appName = appLabel,
                            iconBitmap = iconBitmap,
                            intent = shortcutInfo.intent
                        )
                    } catch (_: Throwable) {
                        null
                    }
                }
            } catch (_: Throwable) {
                emptyList()
            }
        }

        fun getAllDynamicShortcuts(appContext: Context): List<DynamicAppShortcut> {
            val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return emptyList()
            val pm = appContext.packageManager
            val densityDpi = appContext.resources.displayMetrics.densityDpi
            val targetSizePx = (28 * appContext.resources.displayMetrics.density).toInt().coerceIn(48, 128)

            return try {
                val query = LauncherApps.ShortcutQuery().apply {
                    setQueryFlags(
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                    )
                }
                val globalShortcuts = try {
                    launcherApps.getShortcuts(query, Process.myUserHandle())
                } catch (_: Throwable) {
                    null
                }

                val rawShortcutList: List<ShortcutInfo> = if (!globalShortcuts.isNullOrEmpty()) {
                    globalShortcuts
                } else {
                    val activityList = try {
                        launcherApps.getActivityList(null, Process.myUserHandle())
                    } catch (_: Throwable) {
                        emptyList()
                    }
                    val pkgs = activityList.map { it.applicationInfo.packageName }.distinct()
                    val accumulated = mutableListOf<ShortcutInfo>()
                    for (pkg in pkgs) {
                        try {
                            val pkgQuery = LauncherApps.ShortcutQuery().apply {
                                setQueryFlags(
                                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                                )
                                setPackage(pkg)
                            }
                            val perPkgShortcuts = launcherApps.getShortcuts(pkgQuery, Process.myUserHandle())
                            if (!perPkgShortcuts.isNullOrEmpty()) {
                                accumulated.addAll(perPkgShortcuts)
                            }
                        } catch (_: Throwable) {}
                    }
                    accumulated
                }

                rawShortcutList.mapNotNull { shortcutInfo ->
                    if (shortcutInfo.isPinned) return@mapNotNull null
                    try {
                        val pkg = shortcutInfo.getPackage()
                        val appLabel = try {
                            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                        } catch (_: Throwable) { pkg }
                        val iconBitmap = try {
                            val drawable = launcherApps.getShortcutIconDrawable(shortcutInfo, densityDpi)
                            drawable?.toBitmap(targetSizePx, targetSizePx)
                        } catch (_: Throwable) {
                            null
                        }
                        DynamicAppShortcut(
                            id = "${pkg}_${shortcutInfo.id}",
                            packageName = pkg,
                            shortcutId = shortcutInfo.id,
                            shortLabel = shortcutInfo.shortLabel?.toString() ?: shortcutInfo.id,
                            longLabel = shortcutInfo.longLabel?.toString(),
                            appName = appLabel,
                            iconBitmap = iconBitmap,
                            intent = shortcutInfo.intent
                        )
                    } catch (_: Throwable) {
                        null
                    }
                }.distinctBy { "${it.packageName}_${it.shortcutId}" }
            } catch (_: Throwable) {
                emptyList()
            }
        }

        fun startShortcut(
            context: Context,
            packageName: String,
            shortcutId: String,
            options: Bundle?
        ): Boolean {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return false
            return try {
                launcherApps.startShortcut(packageName, shortcutId, null, options, Process.myUserHandle())
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
