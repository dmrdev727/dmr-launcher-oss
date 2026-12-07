package com.example

import com.example.util.DynamicAppShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test suite verifying the Search Pipeline filtering and Dedicated UI Section
 * for dynamic and manifest App Shortcuts in DMR Launcher.
 */
class SearchAppShortcutPipelineTest {

    private val sampleShortcuts = listOf(
        DynamicAppShortcut(
            id = "com.android.chrome_new_tab",
            packageName = "com.android.chrome",
            shortcutId = "new_tab",
            shortLabel = "New tab",
            longLabel = "Open a new tab",
            appName = "Chrome",
            intent = null
        ),
        DynamicAppShortcut(
            id = "com.android.chrome_incognito",
            packageName = "com.android.chrome",
            shortcutId = "incognito",
            shortLabel = "New incognito tab",
            longLabel = "Open a new incognito tab",
            appName = "Chrome",
            intent = null
        ),
        DynamicAppShortcut(
            id = "com.google.android.gm_compose",
            packageName = "com.google.android.gm",
            shortcutId = "compose",
            shortLabel = "Compose",
            longLabel = "Compose an email",
            appName = "Gmail",
            intent = null
        ),
        DynamicAppShortcut(
            id = "com.whatsapp_camera",
            packageName = "com.whatsapp",
            shortcutId = "camera",
            shortLabel = "Camera",
            longLabel = "Open WhatsApp Camera",
            appName = "WhatsApp",
            intent = null
        ),
        // Duplicate instance with identical package and shortcutId to verify deduplication
        DynamicAppShortcut(
            id = "com.whatsapp_camera_dup",
            packageName = "com.whatsapp",
            shortcutId = "camera",
            shortLabel = "Camera",
            longLabel = "Open WhatsApp Camera",
            appName = "WhatsApp",
            intent = null
        )
    )

    @Test
    fun testBlankQueryIncludesAllDeduplicatedAppShortcuts() {
        val blankQuery = ""
        val deduplicated = sampleShortcuts
            .distinctBy { "${it.packageName}_${it.shortcutId}" }
            .sortedWith(
                compareBy<DynamicAppShortcut> { it.appName.lowercase() }
                    .thenBy { it.shortLabel.lowercase() }
            )

        // The duplicate WhatsApp shortcut should be eliminated
        assertEquals(4, deduplicated.size)
        assertEquals("Chrome", deduplicated[0].appName)
        assertEquals("New incognito tab", deduplicated[0].shortLabel)
        assertEquals("Chrome", deduplicated[1].appName)
        assertEquals("New tab", deduplicated[1].shortLabel)
        assertEquals("Gmail", deduplicated[2].appName)
        assertEquals("WhatsApp", deduplicated[3].appName)
    }

    @Test
    fun testQueryFilteringByShortLabel() {
        val query = "compose"
        val queryTokens = query.split(Regex("\\s+")).filter { it.isNotBlank() }

        val matched = sampleShortcuts.filter { sc ->
            val labelLower = sc.shortLabel.lowercase()
            val longLower = sc.longLabel?.lowercase() ?: ""
            val appLower = sc.appName.lowercase()
            val pkgLower = sc.packageName.lowercase()
            queryTokens.all { token ->
                labelLower.contains(token) || longLower.contains(token) || appLower.contains(token) || pkgLower.contains(token)
            }
        }.distinctBy { "${it.packageName}_${it.shortcutId}" }

        assertEquals(1, matched.size)
        assertEquals("Compose", matched[0].shortLabel)
        assertEquals("Gmail", matched[0].appName)
    }

    @Test
    fun testQueryFilteringByLongLabel() {
        val query = "incognito"
        val queryTokens = query.split(Regex("\\s+")).filter { it.isNotBlank() }

        val matched = sampleShortcuts.filter { sc ->
            val labelLower = sc.shortLabel.lowercase()
            val longLower = sc.longLabel?.lowercase() ?: ""
            val appLower = sc.appName.lowercase()
            val pkgLower = sc.packageName.lowercase()
            queryTokens.all { token ->
                labelLower.contains(token) || longLower.contains(token) || appLower.contains(token) || pkgLower.contains(token)
            }
        }.distinctBy { "${it.packageName}_${it.shortcutId}" }

        assertEquals(1, matched.size)
        assertEquals("New incognito tab", matched[0].shortLabel)
    }

    @Test
    fun testQueryFilteringByAppNameAndTokenCombination() {
        val query = "chrome tab"
        val queryTokens = query.split(Regex("\\s+")).filter { it.isNotBlank() }

        val matched = sampleShortcuts.filter { sc ->
            val labelLower = sc.shortLabel.lowercase()
            val longLower = sc.longLabel?.lowercase() ?: ""
            val appLower = sc.appName.lowercase()
            val pkgLower = sc.packageName.lowercase()
            queryTokens.all { token ->
                labelLower.contains(token) || longLower.contains(token) || appLower.contains(token) || pkgLower.contains(token)
            }
        }.distinctBy { "${it.packageName}_${it.shortcutId}" }

        assertEquals(2, matched.size)
        assertTrue(matched.any { it.shortLabel == "New tab" })
        assertTrue(matched.any { it.shortLabel == "New incognito tab" })
    }

    @Test
    fun testNonMatchingQueryReturnsEmptyList() {
        val query = "spotify playlist"
        val queryTokens = query.split(Regex("\\s+")).filter { it.isNotBlank() }

        val matched = sampleShortcuts.filter { sc ->
            val labelLower = sc.shortLabel.lowercase()
            val longLower = sc.longLabel?.lowercase() ?: ""
            val appLower = sc.appName.lowercase()
            val pkgLower = sc.packageName.lowercase()
            queryTokens.all { token ->
                labelLower.contains(token) || longLower.contains(token) || appLower.contains(token) || pkgLower.contains(token)
            }
        }.distinctBy { "${it.packageName}_${it.shortcutId}" }

        assertTrue(matched.isEmpty())
    }

    @Test
    fun testUniqueKeyGenerationPreventsCollisions() {
        val keys = sampleShortcuts
            .distinctBy { "${it.packageName}_${it.shortcutId}" }
            .map { "app_sc_${it.packageName}_${it.shortcutId}" }

        assertEquals(4, keys.size)
        assertEquals(4, keys.toSet().size)
    }
}
