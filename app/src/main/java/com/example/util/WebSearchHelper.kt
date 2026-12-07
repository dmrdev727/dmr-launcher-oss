package com.example.util

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.util.Patterns
import java.net.URLEncoder
import java.util.regex.Pattern

/**
 * Handles web search query formulation and direct URL launching with top-level domain detection,
 * routing searches directly to the user's default web browser app with its default search engine.
 */
object WebSearchHelper {

    private val IP_WITH_OPTIONAL_PORT = Pattern.compile(
        "^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)(:[0-9]{1,5})?(/.*)?$"
    )

    private val LOCALHOST_PATTERN = Pattern.compile(
        "^localhost(:[0-9]{1,5})?(/.*)?$",
        Pattern.CASE_INSENSITIVE
    )

    private val COMMON_TLDS = setOf(
        "com", "org", "net", "edu", "gov", "mil", "int", "io", "ai", "co", "app", "dev",
        "uk", "ca", "de", "fr", "au", "nz", "jp", "cn", "in", "br", "nl", "ru", "es", "it",
        "info", "biz", "me", "tv", "xyz", "online", "site", "tech", "store", "news", "cc",
        "cloud", "pro", "design", "photography", "technology", "agency", "blog", "club",
        "vip", "live", "digital", "global", "media", "world", "space", "life", "social", "io"
    )

    /**
     * Resolves the user's default web browser package (e.g., Chrome, Firefox, Samsung Internet, Edge, Brave).
     * Excludes system intent resolvers and Google Search app so web search opens in the browser.
     */
    fun getDefaultBrowserPackage(context: Context): String? {
        return try {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org"))
                .addCategory(Intent.CATEGORY_BROWSABLE)
            val resolveInfo: ResolveInfo? = context.packageManager.resolveActivity(
                browserIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            val pkg = resolveInfo?.activityInfo?.packageName
            if (pkg != null && pkg != "android" && pkg != "com.google.android.googlequicksearchbox") pkg else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Determines whether user input represents a direct URL, IP address, or localhost destination
     * versus a general web search query.
     */
    fun isDirectUrl(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.contains(" ")) return false

        // 1. Explicit protocol scheme
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("ftp://", ignoreCase = true)
        ) {
            return true
        }

        // 2. IPv4 address with optional port & path (e.g., 192.168.1.1, 10.0.0.1:8080)
        if (IP_WITH_OPTIONAL_PORT.matcher(trimmed).matches()) {
            return true
        }

        // 3. Localhost with optional port & path (e.g., localhost:3000)
        if (LOCALHOST_PATTERN.matcher(trimmed).matches()) {
            return true
        }

        // 4. Standard domain names & FQDNs
        val hostWithPort = trimmed.substringBefore('/')
        val host = hostWithPort.substringBefore(':')
        if (!host.contains('.')) return false

        val tld = host.substringAfterLast('.').lowercase()
        if (tld.length < 2 || !tld.all { it in 'a'..'z' }) return false

        if (COMMON_TLDS.contains(tld)) return true

        return try {
            Patterns.WEB_URL.matcher("https://$trimmed").matches()
        } catch (_: Throwable) {
            tld.length in 2..24
        }
    }

    fun launchBrowserOrWebSearch(context: Context, query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return

        val defaultBrowser = getDefaultBrowserPackage(context)

        // 1. Direct URLs: open directly in the default browser
        if (isDirectUrl(trimmed)) {
            val url = if (
                !trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true) &&
                !trimmed.startsWith("ftp://", ignoreCase = true)
            ) {
                if (trimmed.startsWith("localhost", ignoreCase = true) || IP_WITH_OPTIONAL_PORT.matcher(trimmed).matches()) {
                    "http://$trimmed"
                } else {
                    "https://$trimmed"
                }
            } else {
                trimmed
            }
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    if (defaultBrowser != null) {
                        setPackage(defaultBrowser)
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                try {
                    val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addCategory(Intent.CATEGORY_BROWSABLE)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallbackIntent)
                    return
                } catch (_: Exception) {}
            }
            return
        }

        // 2. Search queries: launch in user's default browser with its configured search engine
        try {
            // First attempt: ACTION_WEB_SEARCH explicitly targeted to default browser package
            if (defaultBrowser != null) {
                val targetedSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
                    putExtra(SearchManager.QUERY, trimmed)
                    setPackage(defaultBrowser)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (context.packageManager.queryIntentActivities(targetedSearch, 0).isNotEmpty()) {
                    context.startActivity(targetedSearch)
                    return
                }
            }

            // Second attempt: general ACTION_WEB_SEARCH with browser package preference
            val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, trimmed)
                if (defaultBrowser != null) {
                    setPackage(defaultBrowser)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(searchIntent)
        } catch (_: Exception) {
            // Fallback: Dispatch search query via browser URI
            try {
                val encoded = try {
                    URLEncoder.encode(trimmed, "UTF-8")
                } catch (_: Exception) {
                    trimmed
                }
                // Fall back to DuckDuckGo when the browser does not handle ACTION_WEB_SEARCH directly
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=$encoded")).apply {
                    if (defaultBrowser != null) {
                        setPackage(defaultBrowser)
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
            } catch (_: Exception) {}
        }
    }
}
