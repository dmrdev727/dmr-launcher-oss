package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

import com.example.data.model.LauncherSettings

/**
 * Low-overhead NotificationListenerService that monitors active notifications for installed apps.
 * Provides a lightweight set of package names with outstanding notifications for icon badge overlays.
 */
class NotificationIndicatorService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        updateNotificationPackages()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance == this) {
            instance = null
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        updateNotificationPackages()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        updateNotificationPackages()
    }

    fun updateNotificationPackages() {
        try {
            val activeNotifs = activeNotifications ?: emptyArray()
            val packages = mutableSetOf<String>()
            val ownPkg = packageName
            val current = currentSettings

            for (sbn in activeNotifs) {
                if (shouldIncludeNotification(sbn, ownPkg, current)) {
                    sbn.packageName?.let { packages.add(it) }
                }
            }
            cachedNotificationPackages = packages
            onNotificationsChangedListener?.invoke(packages)
        } catch (e: Throwable) {
            Log.e(TAG, "Error querying active notifications", e)
        }
    }

    private fun shouldIncludeNotification(
        sbn: StatusBarNotification?,
        ownPkg: String,
        settings: LauncherSettings?
    ): Boolean {
        if (sbn == null) return false
        val pkg = sbn.packageName
        if (pkg.isNullOrBlank() || pkg == ownPkg) return false

        // Check if package is in the user's ignored notification apps list
        if (settings != null && settings.ignoredNotificationPackages.contains(pkg)) {
            return false
        }

        val notif = sbn.notification ?: return false
        val isOngoing = sbn.isOngoing ||
                ((notif.flags and Notification.FLAG_ONGOING_EVENT) != 0) ||
                ((notif.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0)

        if (settings == null) {
            return !isOngoing
        }

        // 1. Ongoing / Persistent Filter
        if (isOngoing && !settings.notificationFilterOngoing) {
            return false
        }

        val category = notif.category?.lowercase() ?: ""
        val template = notif.extras?.getString(Notification.EXTRA_TEMPLATE) ?: ""

        // 2. Playing Media Filter
        val isMedia = category == Notification.CATEGORY_TRANSPORT ||
                category == "transport" ||
                template.contains("MediaStyle", ignoreCase = true) ||
                (notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true)
        if (isMedia) {
            return settings.notificationFilterMedia
        }

        // 3. Phone Calls & Voicemail Filter
        val isCall = category == Notification.CATEGORY_CALL ||
                category == Notification.CATEGORY_MISSED_CALL ||
                category == "voicemail" ||
                template.contains("CallStyle", ignoreCase = true)
        if (isCall) {
            return settings.notificationFilterCalls
        }

        // 4. Messages, Email & Chats Filter
        val isMessage = category == Notification.CATEGORY_MESSAGE ||
                category == Notification.CATEGORY_SOCIAL ||
                category == Notification.CATEGORY_EMAIL ||
                template.contains("MessagingStyle", ignoreCase = true) ||
                template.contains("InboxStyle", ignoreCase = true)
        if (isMessage) {
            return settings.notificationFilterMessages
        }

        // 5. System & Status Notifications Filter
        val isSystem = category == Notification.CATEGORY_SYSTEM ||
                category == Notification.CATEGORY_SERVICE ||
                category == Notification.CATEGORY_STATUS ||
                category == Notification.CATEGORY_NAVIGATION ||
                category == Notification.CATEGORY_LOCATION_SHARING ||
                category == Notification.CATEGORY_PROGRESS ||
                category == Notification.CATEGORY_ERROR ||
                category == Notification.CATEGORY_ALARM
        if (isSystem) {
            return settings.notificationFilterSystem
        }

        // 6. Silent & Low Priority Filter
        val isSilent = notif.priority <= Notification.PRIORITY_LOW || notif.priority <= Notification.PRIORITY_MIN
        if (isSilent && !settings.notificationFilterSilent) {
            return false
        }

        // 7. General / Other Notifications Filter
        return settings.notificationFilterOther
    }

    companion object {
        private const val TAG = "NotificationIndicator"

        @Volatile
        var instance: NotificationIndicatorService? = null
            private set

        @Volatile
        var currentSettings: LauncherSettings? = null

        @Volatile
        var cachedNotificationPackages: Set<String> = emptySet()
            private set

        var onNotificationsChangedListener: ((Set<String>) -> Unit)? = null

        fun updateSettings(settings: LauncherSettings) {
            currentSettings = settings
            instance?.updateNotificationPackages()
        }

        fun isNotificationAccessGranted(context: Context): Boolean {
            return try {
                val packageName = context.packageName
                val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                if (!flat.isNullOrEmpty()) {
                    val names = flat.split(":")
                    for (name in names) {
                        val cn = ComponentName.unflattenFromString(name)
                        if (cn != null && cn.packageName == packageName) {
                            return true
                        }
                    }
                }
                false
            } catch (e: Throwable) {
                false
            }
        }

        fun openNotificationAccessSettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                try {
                    val intent = Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (ex: Exception) {
                    // Fallback
                }
            }
        }

        fun getActiveNotificationPackages(context: Context): Set<String> {
            val service = instance
            if (service != null) {
                service.updateNotificationPackages()
            } else {
                ensureServiceConnected(context)
            }
            return cachedNotificationPackages
        }

        /**
         * Ensures that the NotificationListenerService is bound and active.
         * Resolves the issue where Android's NotificationManagerService fails to rebind the service
         * following an app update.
         */
        fun ensureServiceConnected(context: Context) {
            if (!isNotificationAccessGranted(context)) return

            val currentInstance = instance
            if (currentInstance != null) {
                try {
                    currentInstance.updateNotificationPackages()
                } catch (e: Throwable) {
                    Log.w(TAG, "Error updating notifications on existing instance", e)
                }
                return
            }

            val componentName = ComponentName(context, NotificationIndicatorService::class.java)

            // Method 1: Request OS rebind (API 24+)
            try {
                requestRebind(componentName)
            } catch (e: Throwable) {
                Log.w(TAG, "requestRebind failed: ${e.message}")
            }

            // Method 2: Cycle component enabled state (Disabled -> Enabled).
            // This forces Android's NotificationManagerService to re-evaluate the enabled listeners table
            // and reconnect the service without requiring user intervention in system settings.
            try {
                val pm = context.packageManager
                pm.setComponentEnabledSetting(
                    componentName,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
                pm.setComponentEnabledSetting(
                    componentName,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Component toggle rebind failed: ${e.message}")
            }
        }
    }
}
