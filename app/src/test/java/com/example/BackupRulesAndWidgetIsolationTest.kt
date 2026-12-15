package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.res.XmlResourceParser
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LauncherSettings
import com.example.data.repository.LauncherSettingsSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRulesAndWidgetIsolationTest {

    private data class BackupRuleEntry(
        val tag: String,
        val domain: String,
        val path: String
    )

    private fun parseXmlRules(parser: XmlResourceParser, targetParentTag: String): List<BackupRuleEntry> {
        val entries = mutableListOf<BackupRuleEntry>()
        var inTargetSection = false
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        targetParentTag -> inTargetSection = true
                        "include", "exclude" -> if (inTargetSection) {
                            entries.add(
                                BackupRuleEntry(
                                    tag = parser.name,
                                    domain = parser.getAttributeValue(null, "domain").orEmpty(),
                                    path = parser.getAttributeValue(null, "path").orEmpty()
                                )
                            )
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == targetParentTag) {
                        inTargetSection = false
                    }
                }
            }
            eventType = parser.next()
        }
        return entries
    }

    @Test
    fun widgetIdsAreStoredInExcludedHostPrefsWhileUserConfigStaysInLauncherPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcherPrefs = context.getSharedPreferences(LauncherSettingsSerializer.LAUNCHER_PREFS_NAME, Context.MODE_PRIVATE)
        val widgetHostPrefs = context.getSharedPreferences(LauncherSettingsSerializer.WIDGET_HOST_PREFS_NAME, Context.MODE_PRIVATE)
        launcherPrefs.edit().clear().commit()
        widgetHostPrefs.edit().clear().commit()

        try {
            val serializer = LauncherSettingsSerializer(context, launcherPrefs, widgetHostPrefs)
            val customSettings = LauncherSettings(
                appWidgetId = 101,
                appWidgetIds = listOf(101, 202),
                widgetLayoutMode = "CAROUSEL",
                widgetHeightDp = 360,
                widgetPosition = "BOTTOM",
                widgetPadding = "SMALL",
                disableLauncherSwipesOnWidgets = true,
                hideCarouselPageIndicator = true,
                uiStyle = "Square",
                adaptiveIconShape = "Square",
                themeMode = "DARK"
            )

            serializer.saveSettings(customSettings)

            // Device-bound widget IDs must ONLY live in dmr_widget_host_prefs
            assertFalse(launcherPrefs.contains("appWidgetId"))
            assertFalse(launcherPrefs.contains("appWidgetIdsStr"))
            assertEquals(101, widgetHostPrefs.getInt("appWidgetId", -1))
            assertEquals("101,202", widgetHostPrefs.getString("appWidgetIdsStr", null))

            // User widget layout & theme configuration must still live in dmr_launcher_prefs
            assertEquals("CAROUSEL", launcherPrefs.getString("widgetLayoutMode", null))
            assertEquals(360, launcherPrefs.getInt("widgetHeightDp", -1))
            assertEquals("BOTTOM", launcherPrefs.getString("widgetPosition", null))
            assertEquals("SMALL", launcherPrefs.getString("widgetPadding", null))
            assertTrue(launcherPrefs.getBoolean("disableLauncherSwipesOnWidgets", false))
            assertTrue(launcherPrefs.getBoolean("hideCarouselPageIndicator", false))
            assertEquals("Square", launcherPrefs.getString("uiStyle", null))
            assertEquals("Square", launcherPrefs.getString("adaptiveIconShape", null))
            assertEquals("DARK", launcherPrefs.getString("themeMode", null))

            val reloaded = serializer.loadSettings()
            assertEquals(listOf(101, 202), reloaded.resolvedAppWidgetIds)
            assertEquals(101, reloaded.appWidgetId)
            assertEquals("CAROUSEL", reloaded.widgetLayoutMode)
            assertEquals(360, reloaded.widgetHeightDp)
        } finally {
            launcherPrefs.edit().clear().commit()
            widgetHostPrefs.edit().clear().commit()
        }
    }

    @Test
    fun legacyWidgetIdsInLauncherPrefsMigrateCleanlyToWidgetHostPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcherPrefs = context.getSharedPreferences(LauncherSettingsSerializer.LAUNCHER_PREFS_NAME, Context.MODE_PRIVATE)
        val widgetHostPrefs = context.getSharedPreferences(LauncherSettingsSerializer.WIDGET_HOST_PREFS_NAME, Context.MODE_PRIVATE)
        launcherPrefs.edit().clear().commit()
        widgetHostPrefs.edit().clear().commit()

        try {
            launcherPrefs.edit()
                .putInt("appWidgetId", 77)
                .putString("appWidgetIdsStr", "77,88")
                .putString("widgetLayoutMode", "STACKED")
                .commit()

            val serializer = LauncherSettingsSerializer(context, launcherPrefs, widgetHostPrefs)
            val migrated = serializer.loadSettings()

            assertEquals(listOf(77, 88), migrated.resolvedAppWidgetIds)
            assertEquals(77, migrated.appWidgetId)
            assertEquals("STACKED", migrated.widgetLayoutMode)

            // Legacy keys should be removed from backed-up dmr_launcher_prefs and stored in dmr_widget_host_prefs
            assertFalse(launcherPrefs.contains("appWidgetId"))
            assertFalse(launcherPrefs.contains("appWidgetIdsStr"))
            assertEquals("STACKED", launcherPrefs.getString("widgetLayoutMode", null))
            assertEquals(77, widgetHostPrefs.getInt("appWidgetId", -1))
            assertEquals("77,88", widgetHostPrefs.getString("appWidgetIdsStr", null))
        } finally {
            launcherPrefs.edit().clear().commit()
            widgetHostPrefs.edit().clear().commit()
        }
    }

    @Test
    fun backupAndDataExtractionRulesExplicitlyIncludeConfigAndExcludeWidgetHostPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Auto Backup remains enabled
        assertTrue((context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0)

        val expectedRules = listOf(
            BackupRuleEntry("include", "sharedpref", "dmr_launcher_prefs.xml"),
            BackupRuleEntry("include", "database", "."),
            BackupRuleEntry("include", "file", "pinned_shortcut_icons"),
            BackupRuleEntry("exclude", "sharedpref", "dmr_widget_host_prefs.xml")
        )

        context.resources.getXml(R.xml.backup_rules).use { parser ->
            val rules = parseXmlRules(parser, "full-backup-content")
            assertEquals(expectedRules, rules)
        }

        context.resources.getXml(R.xml.data_extraction_rules).use { parser ->
            val cloudRules = parseXmlRules(parser, "cloud-backup")
            assertEquals(expectedRules, cloudRules)
        }

        context.resources.getXml(R.xml.data_extraction_rules).use { parser ->
            val transferRules = parseXmlRules(parser, "device-transfer")
            assertEquals(expectedRules, transferRules)
        }
    }
}
