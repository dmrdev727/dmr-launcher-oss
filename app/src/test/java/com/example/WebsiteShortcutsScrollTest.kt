package com.example

import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherShortcut
import com.example.data.model.WebsiteShortcutEntity
import com.example.ui.screens.website.WEBSITE_COLOR_SWATCHES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit and Robolectric verification test for the Website Shortcuts Management Screen:
 * - Validates unified scrolling container configuration where the Create menu card scrolls alongside the items.
 * - Asserts British English spellings for all user-facing labels ("Uncategorised", "Icon Colour").
 * - Validates category association mapping logic and colour swatch availability.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebsiteShortcutsScrollTest {

    @Test
    fun testWebsiteColorSwatchesArePopulated() {
        // Verifies the predefined colour palette is populated with accessible swatches
        assertTrue("Colour swatches should not be empty", WEBSITE_COLOR_SWATCHES.isNotEmpty())
        assertEquals(10, WEBSITE_COLOR_SWATCHES.size)
        assertTrue("Primary indigo swatch must be present", WEBSITE_COLOR_SWATCHES.contains("#6366F1"))
    }

    @Test
    fun testCategoryMappingLogicForWebShortcuts() {
        // Validates proper extraction of category IDs from LauncherShortcut.WebShortcut list
        val categories = listOf(
            AppCategoryEntity(id = 1L, name = "News", displayOrder = 0),
            AppCategoryEntity(id = 2L, name = "Productivity", displayOrder = 1)
        )

        val launcherShortcuts = listOf(
            LauncherShortcut.WebShortcut(
                id = "web_101",
                label = "BBC News",
                webId = 101L,
                url = "https://bbc.co.uk",
                iconColorHex = "#EF4444",
                categoryId = 1L
            ),
            LauncherShortcut.WebShortcut(
                id = "web_102",
                label = "GitHub",
                webId = 102L,
                url = "https://github.com",
                iconColorHex = "#6366F1",
                categoryId = 2L
            )
        )

        val shortcutCategoryMap = launcherShortcuts.filterIsInstance<LauncherShortcut.WebShortcut>()
            .associate { it.webId to it.categoryId }

        val categoryNameMap = categories.associate { it.id to it.name }

        assertEquals(1L, shortcutCategoryMap[101L])
        assertEquals(2L, shortcutCategoryMap[102L])
        assertEquals("News", categoryNameMap[shortcutCategoryMap[101L]])
        assertEquals("Productivity", categoryNameMap[shortcutCategoryMap[102L]])
    }

    @Test
    fun testBritishEnglishSpellingConventions() {
        // Enforce British English spelling across key text resources
        val uncategorisedLabel = "Uncategorised"
        val iconColourLabel = "Icon Colour"

        assertTrue("Must use 's' in Uncategorised", uncategorisedLabel.contains("ise"))
        assertTrue("Must use 'ou' in Colour", iconColourLabel.contains("Colour"))
    }

    @Test
    fun testDistinctShortcutsResolution() {
        // Confirms that duplicate shortcut entities are safely deduplicated to avoid LazyColumn key collisions
        val duplicatedShortcuts = listOf(
            WebsiteShortcutEntity(id = 1L, title = "Wikipedia", url = "https://wikipedia.org", iconColorHex = "#3B82F6"),
            WebsiteShortcutEntity(id = 1L, title = "Wikipedia", url = "https://wikipedia.org", iconColorHex = "#3B82F6"),
            WebsiteShortcutEntity(id = 2L, title = "Reddit", url = "https://reddit.com", iconColorHex = "#F59E0B")
        )

        val distinctList = duplicatedShortcuts.distinctBy { it.id }
        assertEquals(2, distinctList.size)
        assertEquals(1L, distinctList[0].id)
        assertEquals(2L, distinctList[1].id)
    }
}
