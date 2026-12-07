package com.example

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle

/**
 * Trampoline activity for app store (such as F-Droid) and external app launcher entry points.
 *
 * Background:
 * App store clients require an activity declaring [Intent.ACTION_MAIN] and [Intent.CATEGORY_LAUNCHER]
 * to display the "Open" button on the store listing.
 *
 * When CATEGORY_LAUNCHER is declared directly on the main Home screen activity (which also declares
 * [Intent.CATEGORY_HOME]), modern Android OEM gesture navigation engines (such as Samsung One UI,
 * Xiaomi HyperOS, and Google Pixel Quickstep) often mistake the launcher for a standard application
 * task and leak a snapshot card into the Android Recents (Overview) carousel.
 *
 * By isolating CATEGORY_LAUNCHER into this lightweight, translucent Trampoline activity:
 * 1. App store listings preserve their "Open" button.
 * 2. MainActivity remains a pure, dedicated Home activity (CATEGORY_HOME + CATEGORY_DEFAULT),
 *    which the Android OS and OEM gesture engines treat strictly as the desktop surface.
 * 3. If DMR Launcher OSS is not yet the default Home app, launching [MainActivity] without
 *    [Intent.CATEGORY_HOME] prevents modern Android from blocking or redirecting the launch back
 *    to the existing default launcher. Once set as the default Home app, [Intent.CATEGORY_HOME]
 *    is included to route cleanly to the active home surface.
 * 4. This trampoline uses an isolated taskAffinity and a translucent no-animation theme rather than
 *    Theme.NoDisplay so modern Android WindowManager transitions reliably bring [MainActivity] forward
 *    before [finish] closes the trampoline cleanly.
 */
class LauncherTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isDefaultHome = isDefaultHomeApp()

        // Only attach CATEGORY_HOME when DMR Launcher OSS already holds the default Home role;
        // otherwise modern Android blocks/redirects CATEGORY_HOME launches back to the current launcher.
        val targetIntent = Intent(this, MainActivity::class.java).apply {
            if (isDefaultHome) {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            } else {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        try {
            startActivity(targetIntent)
            suppressTransitionAnimation()
        } catch (e: Throwable) {
            e.printStackTrace()
        }

        // Immediately terminate this trampoline once MainActivity has been dispatched
        finish()
        suppressTransitionAnimation()
    }

    /**
     * Suppresses open/close transition animations so the trampoline hands off to MainActivity seamlessly.
     */
    private fun suppressTransitionAnimation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    /**
     * Checks whether DMR Launcher OSS is currently resolved as the system's default Home app.
     */
    private fun isDefaultHomeApp(): Boolean {
        return try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val resolveInfo = packageManager.resolveActivity(
                homeIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            resolveInfo?.activityInfo?.packageName == packageName
        } catch (_: Throwable) {
            false
        }
    }
}
