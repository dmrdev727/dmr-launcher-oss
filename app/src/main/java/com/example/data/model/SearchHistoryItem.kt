package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

sealed class SearchHistoryItem {
    abstract val timestamp: Long

    data class AppItem(
        val packageName: String,
        val label: String,
        val className: String = "",
        override val timestamp: Long = System.currentTimeMillis()
    ) : SearchHistoryItem()

    data class WebItem(
        val url: String,
        val title: String,
        val webId: Long = -1L,
        override val timestamp: Long = System.currentTimeMillis()
    ) : SearchHistoryItem()

    data class SearchQueryItem(
        val query: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : SearchHistoryItem()

    data class ActivityItem(
        val packageName: String,
        val className: String,
        val label: String,
        val appName: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : SearchHistoryItem()

    data class SettingItem(
        val title: String,
        val description: String,
        val actionIntent: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : SearchHistoryItem()

    data class AppShortcutItem(
        val packageName: String,
        val shortcutId: String,
        val label: String,
        val appName: String = "",
        override val timestamp: Long = System.currentTimeMillis()
    ) : SearchHistoryItem()
}

fun isSameSearchHistoryItem(a: SearchHistoryItem, b: SearchHistoryItem): Boolean {
    return when {
        a is SearchHistoryItem.AppItem && b is SearchHistoryItem.AppItem ->
            a.packageName == b.packageName &&
                (a.className == b.className || a.className.isBlank() || b.className.isBlank())
        a is SearchHistoryItem.WebItem && b is SearchHistoryItem.WebItem ->
            a.url == b.url || (a.webId != -1L && a.webId == b.webId)
        a is SearchHistoryItem.SearchQueryItem && b is SearchHistoryItem.SearchQueryItem ->
            a.query.equals(b.query, ignoreCase = true)
        a is SearchHistoryItem.ActivityItem && b is SearchHistoryItem.ActivityItem ->
            a.packageName == b.packageName && a.className == b.className
        a is SearchHistoryItem.SettingItem && b is SearchHistoryItem.SettingItem ->
            a.actionIntent == b.actionIntent || a.title == b.title
        a is SearchHistoryItem.AppShortcutItem && b is SearchHistoryItem.AppShortcutItem ->
            a.packageName == b.packageName && a.shortcutId == b.shortcutId
        else -> false
    }
}

fun matchesSearchQuery(item: SearchHistoryItem, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (tokens.isEmpty()) return true
    return matchesSearchTokens(item, tokens)
}

fun matchesSearchTokens(item: SearchHistoryItem, tokens: List<String>): Boolean {
    if (tokens.isEmpty()) return true
    return when (item) {
        is SearchHistoryItem.AppItem -> {
            val label = item.label
            val pkg = item.packageName
            tokens.all { t -> label.contains(t, ignoreCase = true) || pkg.contains(t, ignoreCase = true) }
        }
        is SearchHistoryItem.WebItem -> {
            val title = item.title
            val url = item.url
            tokens.all { t -> title.contains(t, ignoreCase = true) || url.contains(t, ignoreCase = true) }
        }
        is SearchHistoryItem.SearchQueryItem -> {
            val queryText = item.query
            tokens.all { t -> queryText.contains(t, ignoreCase = true) }
        }
        is SearchHistoryItem.ActivityItem -> {
            val label = item.label
            val app = item.appName
            val cls = item.className
            val pkg = item.packageName
            tokens.all { t ->
                label.contains(t, ignoreCase = true) || app.contains(t, ignoreCase = true) ||
                cls.contains(t, ignoreCase = true) || pkg.contains(t, ignoreCase = true)
            }
        }
        is SearchHistoryItem.SettingItem -> {
            val title = item.title
            val desc = item.description
            val intent = item.actionIntent
            tokens.all { t ->
                title.contains(t, ignoreCase = true) || desc.contains(t, ignoreCase = true) || intent.contains(t, ignoreCase = true)
            }
        }
        is SearchHistoryItem.AppShortcutItem -> {
            val label = item.label
            val app = item.appName
            val id = item.shortcutId
            val pkg = item.packageName
            tokens.all { t ->
                label.contains(t, ignoreCase = true) || app.contains(t, ignoreCase = true) ||
                id.contains(t, ignoreCase = true) || pkg.contains(t, ignoreCase = true)
            }
        }
    }
}


fun searchHistoryItemToJson(item: SearchHistoryItem): JSONObject {
    val obj = JSONObject()
    when (item) {
        is SearchHistoryItem.AppItem -> {
            obj.put("type", "APP")
            obj.put("packageName", item.packageName)
            obj.put("label", item.label)
            if (item.className.isNotBlank()) {
                obj.put("className", item.className)
            }
            obj.put("timestamp", item.timestamp)
        }
        is SearchHistoryItem.WebItem -> {
            obj.put("type", "WEB")
            obj.put("url", item.url)
            obj.put("title", item.title)
            obj.put("webId", item.webId)
            obj.put("timestamp", item.timestamp)
        }
        is SearchHistoryItem.SearchQueryItem -> {
            obj.put("type", "SEARCH")
            obj.put("query", item.query)
            obj.put("timestamp", item.timestamp)
        }
        is SearchHistoryItem.ActivityItem -> {
            obj.put("type", "ACTIVITY")
            obj.put("packageName", item.packageName)
            obj.put("className", item.className)
            obj.put("label", item.label)
            obj.put("appName", item.appName)
            obj.put("timestamp", item.timestamp)
        }
        is SearchHistoryItem.SettingItem -> {
            obj.put("type", "SETTING")
            obj.put("title", item.title)
            obj.put("description", item.description)
            obj.put("actionIntent", item.actionIntent)
            obj.put("timestamp", item.timestamp)
        }
        is SearchHistoryItem.AppShortcutItem -> {
            obj.put("type", "APP_SHORTCUT")
            obj.put("packageName", item.packageName)
            obj.put("shortcutId", item.shortcutId)
            obj.put("label", item.label)
            obj.put("appName", item.appName)
            obj.put("timestamp", item.timestamp)
        }
    }
    return obj
}

fun searchHistoryItemFromJson(obj: JSONObject): SearchHistoryItem? {
    val ts = obj.optLong("timestamp", System.currentTimeMillis())
    return when (obj.optString("type")) {
        "APP" -> SearchHistoryItem.AppItem(
            packageName = obj.optString("packageName"),
            label = obj.optString("label"),
            className = obj.optString("className", ""),
            timestamp = ts
        )
        "WEB" -> SearchHistoryItem.WebItem(
            url = obj.optString("url"),
            title = obj.optString("title"),
            webId = obj.optLong("webId", -1L),
            timestamp = ts
        )
        "SEARCH" -> SearchHistoryItem.SearchQueryItem(
            query = obj.optString("query"),
            timestamp = ts
        )
        "ACTIVITY" -> SearchHistoryItem.ActivityItem(
            packageName = obj.optString("packageName"),
            className = obj.optString("className"),
            label = obj.optString("label"),
            appName = obj.optString("appName"),
            timestamp = ts
        )
        "SETTING" -> SearchHistoryItem.SettingItem(
            title = obj.optString("title"),
            description = obj.optString("description"),
            actionIntent = obj.optString("actionIntent"),
            timestamp = ts
        )
        "APP_SHORTCUT" -> SearchHistoryItem.AppShortcutItem(
            packageName = obj.optString("packageName"),
            shortcutId = obj.optString("shortcutId"),
            label = obj.optString("label"),
            appName = obj.optString("appName", ""),
            timestamp = ts
        )
        else -> null
    }
}

fun searchHistoryListToJson(items: List<SearchHistoryItem>): String {
    val arr = JSONArray()
    items.forEach { arr.put(searchHistoryItemToJson(it)) }
    return arr.toString()
}

fun searchHistoryListFromJson(jsonString: String): List<SearchHistoryItem> {
    if (jsonString.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(jsonString)
        val list = mutableListOf<SearchHistoryItem>()
        for (i in 0 until arr.length()) {
            val item = searchHistoryItemFromJson(arr.getJSONObject(i))
            if (item != null) list.add(item)
        }
        list
    } catch (e: Exception) {
        emptyList()
    }
}
