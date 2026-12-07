package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.service.NotificationIndicatorService

/**
 * BroadcastReceiver triggered when DMR Launcher OSS is updated (MY_PACKAGE_REPLACED)
 * or device finishes booting (BOOT_COMPLETED).
 * Automatically rebinds and re-establishes the NotificationIndicatorService connection without
 * requiring the user to toggle permissions in system settings.
 */
class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        val action = intent.action
        Log.d("PackageReplacedReceiver", "Received broadcast: $action")
        if (action == Intent.ACTION_MY_PACKAGE_REPLACED || action == Intent.ACTION_BOOT_COMPLETED) {
            try {
                NotificationIndicatorService.ensureServiceConnected(context)
            } catch (e: Throwable) {
                Log.e("PackageReplacedReceiver", "Error re-establishing notification service on update", e)
            }
        }
    }
}
