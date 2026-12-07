package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.util.Log
import android.widget.Toast
import com.example.R

/**
 * Robust helper to launch applications with multiple fallback strategies:
 * 1. LauncherApps system service (handles dynamic activity aliases, multi-user / work profiles).
 * 2. Standard getLaunchIntentForPackage.
 * 3. Explicit Intent query matching MAIN / LAUNCHER activities.
 * 4. Specific category / action fallbacks (e.g. Calendar URI, Dial, etc.).
 */
object AppLaunchHelper {

    private const val TAG = "AppLaunchHelper"

    fun launchApp(
        context: Context,
        packageName: String,
        activityName: String? = null,
        options: android.os.Bundle? = null,
        appName: String? = null
    ): Boolean {
        // Direct launch handling for DMR Launcher itself: route directly to home screen surface
        if (packageName == context.packageName) {
            try {
                val homeIntent = Intent(context, com.example.MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                }
                if (options != null) {
                    context.startActivity(homeIntent, options)
                } else {
                    context.startActivity(homeIntent)
                }
                return true
            } catch (e: Throwable) {
                Log.w(TAG, "Self launch to MainActivity failed: ${e.message}")
            }
        }

        // Strategy 1: Launch explicit activity if specified
        if (!activityName.isNullOrBlank()) {
            val compName = ComponentName(packageName, activityName)
            var activityLaunched = false

            // Sub-strategy 1A: Clean explicit component Intent (No forced CATEGORY_LAUNCHER).
            // This is the standard, correct Android mechanism to launch arbitrary exported activities.
            try {
                val cleanIntent = Intent().apply {
                    component = compName
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                if (options != null) {
                    context.startActivity(cleanIntent, options)
                } else {
                    context.startActivity(cleanIntent)
                }
                activityLaunched = true
            } catch (e: Throwable) {
                Log.d(TAG, "Sub-strategy 1A (clean explicit) failed for $activityName: ${e.message}")
            }

            // Sub-strategy 1B: Explicit Intent with ACTION_MAIN
            if (!activityLaunched) {
                try {
                    val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                        component = compName
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    }
                    if (options != null) {
                        context.startActivity(mainIntent, options)
                    } else {
                        context.startActivity(mainIntent)
                    }
                    activityLaunched = true
                } catch (e: Throwable) {
                    Log.d(TAG, "Sub-strategy 1B (ACTION_MAIN) failed for $activityName: ${e.message}")
                }
            }

            // Sub-strategy 1C: Explicit Intent with ACTION_VIEW (for viewer/editor activities)
            if (!activityLaunched) {
                try {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        component = compName
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    }
                    if (options != null) {
                        context.startActivity(viewIntent, options)
                    } else {
                        context.startActivity(viewIntent)
                    }
                    activityLaunched = true
                } catch (e: Throwable) {
                    Log.d(TAG, "Sub-strategy 1C (ACTION_VIEW) failed for $activityName: ${e.message}")
                }
            }

            // Sub-strategy 1D: Explicit Intent with CATEGORY_LAUNCHER (for main launcher activity aliases)
            if (!activityLaunched) {
                try {
                    val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_LAUNCHER)
                        component = compName
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    }
                    if (options != null) {
                        context.startActivity(launcherIntent, options)
                    } else {
                        context.startActivity(launcherIntent)
                    }
                    activityLaunched = true
                } catch (e: Throwable) {
                    Log.d(TAG, "Sub-strategy 1D (CATEGORY_LAUNCHER) failed for $activityName: ${e.message}")
                }
            }

            if (activityLaunched) {
                return true
            }

            // Explicit activity could not be started directly (e.g. required internal arguments or signature).
            // Proceed to fall back to the parent application's entry point so the user's action is not a dead end.
            Log.w(TAG, "All explicit activity launch strategies failed for $compName. Falling back to parent application.")
        }

        val targetAppName = appName ?: packageName.substringAfterLast('.')

        // Strategy 2: LauncherApps (Best for Android 7+ and dynamic activity-aliases like Google Calendar)
        try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            if (launcherApps != null) {
                val userHandle = Process.myUserHandle()
                val activityList = launcherApps.getActivityList(packageName, userHandle)
                if (!activityList.isNullOrEmpty()) {
                    val targetActivity = activityList.first().componentName
                    launcherApps.startMainActivity(targetActivity, userHandle, null, options)
                    if (!activityName.isNullOrBlank()) {
                        showActivityFallbackToast(context, targetAppName)
                    }
                    return true
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "LauncherApps launch failed for $packageName: ${e.message}")
        }

        // Strategy 3: Standard getLaunchIntentForPackage
        try {
            val pm = context.packageManager
            val intent = pm.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                if (options != null) {
                    context.startActivity(intent, options)
                } else {
                    context.startActivity(intent)
                }
                if (!activityName.isNullOrBlank()) {
                    showActivityFallbackToast(context, targetAppName)
                }
                return true
            }
        } catch (e: Throwable) {
            Log.w(TAG, "getLaunchIntentForPackage failed for $packageName: ${e.message}")
        }

        // Strategy 4: Query package manager for any main launcher activity
        try {
            val pm = context.packageManager
            val queryIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                `package` = packageName
            }
            val resolveInfos = pm.queryIntentActivities(queryIntent, 0)
            if (resolveInfos.isNotEmpty()) {
                val resolveInfo = resolveInfos[0]
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(resolveInfo.activityInfo.packageName, resolveInfo.activityInfo.name)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                if (options != null) {
                    context.startActivity(intent, options)
                } else {
                    context.startActivity(intent)
                }
                if (!activityName.isNullOrBlank()) {
                    showActivityFallbackToast(context, targetAppName)
                }
                return true
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Resolved activity query failed for $packageName: ${e.message}")
        }

        // Strategy 5: Special package fallbacks (e.g. Google Calendar content provider view intent)
        if (packageName.contains("calendar", ignoreCase = true)) {
            try {
                val calendarIntent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("content://com.android.calendar/time/")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(calendarIntent)
                if (!activityName.isNullOrBlank()) {
                    showActivityFallbackToast(context, targetAppName)
                }
                return true
            } catch (e: Throwable) {
                Log.w(TAG, "Calendar content fallback failed: ${e.message}")
            }
        }

        // All strategies failed -> Inform user gracefully
        val displayName = appName ?: packageName.substringAfterLast('.')
        try {
            Toast.makeText(
                context,
                context.getString(R.string.toast_unable_to_open_app, displayName),
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Throwable) {}

        return false
    }

    private fun showActivityFallbackToast(context: Context, appName: String) {
        try {
            Toast.makeText(
                context,
                context.getString(R.string.toast_activity_fallback, appName),
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Throwable) {}
    }
}
