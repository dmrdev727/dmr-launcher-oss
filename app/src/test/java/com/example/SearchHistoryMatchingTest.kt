package com.example

import com.example.data.model.SearchHistoryItem
import com.example.data.model.matchesSearchQuery
import com.example.data.model.matchesSearchTokens
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHistoryMatchingTest {

    @Test
    fun testAppItemMatching() {
        val app = SearchHistoryItem.AppItem(
            packageName = "com.google.android.apps.photos",
            label = "Google Photos"
        )

        assertTrue(matchesSearchQuery(app, "photos"))
        assertTrue(matchesSearchQuery(app, "Google"))
        assertTrue(matchesSearchQuery(app, "goo pho"))
        assertTrue(matchesSearchTokens(app, listOf("google", "photos")))
        assertTrue(matchesSearchTokens(app, listOf("com.google")))
        assertFalse(matchesSearchQuery(app, "camera"))
    }

    @Test
    fun testWebItemMatching() {
        val web = SearchHistoryItem.WebItem(
            url = "https://news.ycombinator.com",
            title = "Hacker News",
            webId = 12L
        )

        assertTrue(matchesSearchQuery(web, "hacker"))
        assertTrue(matchesSearchQuery(web, "news"))
        assertTrue(matchesSearchQuery(web, "ycombinator"))
        assertTrue(matchesSearchTokens(web, listOf("hacker", "news")))
        assertFalse(matchesSearchQuery(web, "reddit"))
    }

    @Test
    fun testSearchQueryItemMatching() {
        val queryItem = SearchHistoryItem.SearchQueryItem(
            query = "kotlin coroutines tutorial"
        )

        assertTrue(matchesSearchQuery(queryItem, "kotlin"))
        assertTrue(matchesSearchQuery(queryItem, "coroutines"))
        assertTrue(matchesSearchTokens(queryItem, listOf("kotlin", "tutorial")))
        assertFalse(matchesSearchQuery(queryItem, "flutter"))
    }

    @Test
    fun testActivityItemMatching() {
        val act = SearchHistoryItem.ActivityItem(
            packageName = "com.android.settings",
            className = "com.android.settings.DisplaySettings",
            label = "Display Settings",
            appName = "Settings"
        )

        assertTrue(matchesSearchQuery(act, "display"))
        assertTrue(matchesSearchQuery(act, "settings"))
        assertTrue(matchesSearchTokens(act, listOf("display", "settings")))
        assertFalse(matchesSearchQuery(act, "bluetooth"))
    }

    @Test
    fun testSettingItemMatching() {
        val setting = SearchHistoryItem.SettingItem(
            title = "Wallpaper & Colour",
            description = "Customise background colours, wallpaper presets, and UI theme",
            actionIntent = "WALLPAPER_COLOUR"
        )

        assertTrue(matchesSearchQuery(setting, "wallpaper"))
        assertTrue(matchesSearchQuery(setting, "colour"))
        assertTrue(matchesSearchQuery(setting, "preset"))
        assertFalse(matchesSearchQuery(setting, "dock"))
    }

    @Test
    fun testAppShortcutItemMatching() {
        val shortcut = SearchHistoryItem.AppShortcutItem(
            packageName = "com.google.android.youtube",
            shortcutId = "subscriptions_shortcut",
            label = "Subscriptions",
            appName = "YouTube"
        )

        assertTrue(matchesSearchQuery(shortcut, "subscriptions"))
        assertTrue(matchesSearchQuery(shortcut, "youtube"))
        assertTrue(matchesSearchTokens(shortcut, listOf("youtube", "sub")))
        assertFalse(matchesSearchQuery(shortcut, "netflix"))
    }
}
