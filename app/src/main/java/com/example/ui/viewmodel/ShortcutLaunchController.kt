package com.example.ui.viewmodel

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.repository.LauncherRepository
import com.example.util.AppLaunchHelper

/**
 * Handles launching apps and web shortcuts with customizable window transition animations.
 */
class ShortcutLaunchController(
    private val repository: LauncherRepository
) {

    suspend fun launchShortcut(
        context: Context,
        shortcut: LauncherShortcut,
        currentSettings: LauncherSettings
    ) {
        val animType = currentSettings.launchAnimationType
        val enableAnims = currentSettings.enableAnimations
        val isInstant = !enableAnims ||
                animType.equals("None", ignoreCase = true) ||
                animType.equals("Instant", ignoreCase = true) ||
                currentSettings.animationSpeedMultiplier.equals("Disabled (0x)", ignoreCase = true)
        val isStandard = animType.equals("Standard", ignoreCase = true)

        val (enterRes, exitRes) = when {
            isInstant -> Pair(R.anim.no_anim, R.anim.no_anim)
            isStandard -> Pair(0, 0)
            animType.equals("Slide", ignoreCase = true) -> Pair(R.anim.slide_enter, R.anim.slide_exit)
            animType.equals("Zoom", ignoreCase = true) || animType.equals("Zoom from Icon", ignoreCase = true) -> Pair(R.anim.zoom_enter, R.anim.fade_expand_exit)
            animType.equals("Fade", ignoreCase = true) -> Pair(R.anim.fade_enter, R.anim.fade_expand_exit)
            else -> Pair(R.anim.fade_expand_enter, R.anim.fade_expand_exit)
        }

        val options = try {
            if (isInstant) {
                ActivityOptions.makeCustomAnimation(context, R.anim.no_anim, R.anim.no_anim).toBundle()
            } else if (enterRes != 0 && exitRes != 0) {
                ActivityOptions.makeCustomAnimation(context, enterRes, exitRes).toBundle()
            } else null
        } catch (_: Exception) {
            null
        }

        when (shortcut) {
            is LauncherShortcut.App -> {
                repository.recordAndCheckLaunch(shortcut.packageName)
                AppLaunchHelper.launchApp(
                    context = context,
                    packageName = shortcut.packageName,
                    activityName = shortcut.className,
                    options = options,
                    appName = shortcut.label
                )
            }
            is LauncherShortcut.WebShortcut -> {
                repository.recordAndCheckLaunch(shortcut.id)
                try {
                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(shortcut.url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (isInstant) addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    }
                    if (options != null) context.startActivity(webIntent, options)
                    else context.startActivity(webIntent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            is LauncherShortcut.Pinned -> {
                repository.recordAndCheckLaunch(shortcut.id)
                com.example.util.PinnedShortcutHelper.launchPinnedShortcut(
                    context = context,
                    shortcutId = shortcut.shortcutId,
                    packageName = shortcut.packageName,
                    label = shortcut.label,
                    appName = shortcut.appName
                )
            }
        }

        val act = context as? Activity ?: (context as? ContextWrapper)?.let {
            var c: Context? = it
            while (c is ContextWrapper) {
                if (c is Activity) break
                c = c.baseContext
            }
            c as? Activity
        }

        if (act != null) {
            try {
                if (isInstant) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        act.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, R.anim.no_anim, R.anim.no_anim)
                    } else {
                        @Suppress("DEPRECATION")
                        act.overridePendingTransition(R.anim.no_anim, R.anim.no_anim)
                    }
                } else if (enterRes != 0 && exitRes != 0) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        act.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, enterRes, exitRes)
                    } else {
                        @Suppress("DEPRECATION")
                        act.overridePendingTransition(enterRes, exitRes)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    fun expandNotificationShade(context: Context) {
        try {
            val statusBarService = context.getSystemService("statusbar")
            val statusBarManagerClass = Class.forName("android.app.StatusBarManager")
            val method = statusBarManagerClass.getMethod("expandNotificationsPanel")
            method.invoke(statusBarService)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
