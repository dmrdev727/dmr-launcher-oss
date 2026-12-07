package com.example

import android.app.Activity
import android.content.Intent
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
 * By isolating CATEGORY_LAUNCHER into this lightweight, windowless Trampoline activity:
 * 1. App store listings preserve their "Open" button.
 * 2. MainActivity remains a pure, dedicated Home activity (CATEGORY_HOME + CATEGORY_DEFAULT),
 *    which the Android OS and OEM gesture engines treat strictly as the desktop surface.
 * 3. This trampoline dispatches an explicit Home intent to [MainActivity] and calls [finish] immediately
 *    during [onCreate], producing zero UI flashes and leaving no task in the Recents list.
 */
class LauncherTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Route directly to DMR Launcher's MainActivity with Home category
        val targetIntent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }

        try {
            startActivity(targetIntent)
        } catch (e: Throwable) {
            e.printStackTrace()
        }

        // Immediately terminate this trampoline before any window rendering occurs
        finish()
    }
}
