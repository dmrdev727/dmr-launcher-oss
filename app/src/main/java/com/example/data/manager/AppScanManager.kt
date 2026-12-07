package com.example.data.manager

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import com.example.data.model.LauncherShortcut
import com.example.data.repository.LauncherRepository
import com.example.ui.viewmodel.AppActivitySearchItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manages package discovery, app activity enumeration for search,
 * and initial fast disk-caching of app icons.
 */
class AppScanManager(
    private val app: Application,
    private val repository: LauncherRepository
) {

    suspend fun scanInstalledApps(desaturatedKeys: Set<String>): List<LauncherShortcut.App> {
        val apps = repository.getInstalledApps()
        val appsWithDesaturation = apps.map { app ->
            val isDesat = desaturatedKeys.contains(app.id) || desaturatedKeys.contains(app.packageName)
            app.copy(isDesaturated = isDesat)
        }

        // Only cache dock items to disk for instant boot; drawer apps render lazily with zero pre-decoded bitmaps
        withContext(Dispatchers.IO) {
            val dockTargetKeys = repository.getDockAppPackageNames()
            val dockApps = appsWithDesaturation.filter {
                it.id in dockTargetKeys || it.packageName in dockTargetKeys
            }
            if (dockApps.isNotEmpty()) {
                repository.saveDockAppsCache(dockApps)
            }
        }

        return appsWithDesaturation
    }

    suspend fun loadInitialCachedApps(desaturatedKeys: Set<String>): List<LauncherShortcut.App> = withContext(Dispatchers.IO) {
        val dockPkgNames = repository.getDockAppPackageNames()
        val cachedDockApps = if (dockPkgNames.isNotEmpty()) {
            repository.getFastDockApps(dockPkgNames)
        } else emptyList()

        if (cachedDockApps.isNotEmpty()) {
            cachedDockApps.map { app ->
                app.copy(
                    isDesaturated = desaturatedKeys.contains(app.id) || desaturatedKeys.contains(app.packageName)
                )
            }.sortedBy { it.label.lowercase() }
        } else {
            emptyList()
        }
    }

    /**
     * Enumerates app activities across installed packages on the device.
     *
     * Rigorously filters activities so that ONLY directly launchable activities are indexed:
     * 1. Skips launcher's own internal activities.
     * 2. Requires exported == true (accessible to third-party launchers).
     * 3. Requires isEnabled == true and verifies package manager component enabled setting.
     * 4. Enforces permission security checks: skips activities or applications requiring permissions
     *    that this launcher does not hold (preventing SecurityException crashes).
     * 5. Pre-resolves intent via PackageManager to confirm the OS considers the activity executable.
     */
    suspend fun loadAllActivities(): List<AppActivitySearchItem> = withContext(Dispatchers.IO) {
        val pm = app.packageManager
        val packages = try {
            pm.getInstalledPackages(PackageManager.GET_ACTIVITIES)
        } catch (_: Throwable) {
            emptyList()
        }
        val activityItems = mutableListOf<AppActivitySearchItem>()
        for (pkg in packages) {
            try {
                // Check if the application itself enforces a permission restriction on its components
                val appPermission = pkg.applicationInfo?.permission
                if (!appPermission.isNullOrBlank()) {
                    val appPermGranted = try {
                        pm.checkPermission(appPermission, app.packageName) == PackageManager.PERMISSION_GRANTED
                    } catch (_: Throwable) {
                        false
                    }
                    if (!appPermGranted) continue
                }

                val appName = try {
                    pkg.applicationInfo?.loadLabel(pm)?.toString()
                } catch (_: Throwable) {
                    null
                } ?: pkg.packageName

                val activities = pkg.activities ?: continue
                for (activityInfo in activities) {
                    try {
                        // Skip launcher's own internal activities
                        if (activityInfo.packageName == app.packageName) continue

                        // Activity must be explicitly exported to be accessible by third-party applications
                        if (!activityInfo.exported) continue

                        // Activity must be enabled in manifest
                        if (!activityInfo.isEnabled) continue

                        // Activity must not be disabled dynamically in PackageManager component settings
                        val compName = ComponentName(activityInfo.packageName, activityInfo.name)
                        val compEnabled = try {
                            val state = pm.getComponentEnabledSetting(compName)
                            state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED &&
                                state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER &&
                                state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED
                        } catch (_: Throwable) {
                            true
                        }
                        if (!compEnabled) continue

                        // Activity permission verification: verify launcher holds any required permission
                        val actPermission = activityInfo.permission
                        if (!actPermission.isNullOrBlank()) {
                            val isPermGranted = try {
                                pm.checkPermission(actPermission, app.packageName) == PackageManager.PERMISSION_GRANTED
                            } catch (_: Throwable) {
                                false
                            }
                            if (!isPermGranted) continue
                        }

                        // Validate that the system can resolve an explicit component or action intent to this activity
                        val isResolvable = try {
                            val cleanIntent = Intent().setComponent(compName)
                            val resolvedClean = pm.resolveActivity(cleanIntent, 0)
                            if (resolvedClean != null) {
                                true
                            } else {
                                val mainIntent = Intent(Intent.ACTION_MAIN).setComponent(compName)
                                pm.resolveActivity(mainIntent, 0) != null
                            }
                        } catch (_: Throwable) {
                            false
                        }
                        if (!isResolvable) continue

                        val activityLabel = try {
                            activityInfo.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                        } catch (_: Throwable) {
                            null
                        } ?: activityInfo.name.substringAfterLast('.')

                        // Note: We do not eagerly load the activity Drawable icon here.
                        // Loading hundreds or thousands of Drawables during scan wastes tens of megabytes of heap memory.
                        // Icons are lazily loaded on demand when the individual row is rendered in the search results.
                        activityItems.add(
                            AppActivitySearchItem(
                                label = activityLabel,
                                packageName = activityInfo.packageName,
                                className = activityInfo.name,
                                appName = appName
                            )
                        )
                    } catch (_: Throwable) {
                        // Skip problematic activity safely
                    }
                }
            } catch (_: Throwable) {
                // Skip problematic package safely
            }
        }
        activityItems.distinctBy { "${it.packageName}_${it.className}" }.sortedBy { it.label.lowercase() }
    }
}
