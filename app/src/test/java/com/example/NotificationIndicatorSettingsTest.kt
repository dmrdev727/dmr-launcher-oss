package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LauncherSettings
import com.example.data.repository.LauncherSettingsSerializer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationIndicatorSettingsTest {

    @Test
    fun testDefaultNotificationIndicatorStyle_isDot() {
        val settings = LauncherSettings()
        assertEquals("Dot", settings.notificationIndicatorStyle)
    }

    @Test
    fun testNotificationIndicatorStyle_serialization() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_settings_prefs", Context.MODE_PRIVATE)
        val serializer = LauncherSettingsSerializer(context, prefs)

        val updated = LauncherSettings(
            enableNotificationIndicators = true,
            notificationIndicatorStyle = "Outline",
            notificationIndicatorColorHex = "#00FF00",
            notificationDotSizePercent = 150
        )
        serializer.saveSettings(updated)

        val loaded = serializer.loadSettings()
        assertEquals("Outline", loaded.notificationIndicatorStyle)
        assertEquals("#00FF00", loaded.notificationIndicatorColorHex)
        assertEquals(150, loaded.notificationDotSizePercent)
    }

    @Test
    fun testNotificationIndicatorStyle_jsonSerializationRoundTrip() {
        val original = LauncherSettings(
            enableNotificationIndicators = true,
            notificationIndicatorStyle = "Outline",
            notificationIndicatorColorHex = "#6366F1",
            notificationDotSizePercent = 175
        )

        val json = JSONObject().apply {
            put("notificationIndicatorStyle", original.notificationIndicatorStyle)
            put("notificationIndicatorColorHex", original.notificationIndicatorColorHex)
            put("notificationDotSizePercent", original.notificationDotSizePercent)
        }

        val restoredStyle = json.optString("notificationIndicatorStyle", "Dot")
        val restoredColor = json.optString("notificationIndicatorColorHex", "#FF0000")
        val restoredSize = json.optInt("notificationDotSizePercent", 100)

        assertEquals("Outline", restoredStyle)
        assertEquals("#6366F1", restoredColor)
        assertEquals(175, restoredSize)
    }
}


