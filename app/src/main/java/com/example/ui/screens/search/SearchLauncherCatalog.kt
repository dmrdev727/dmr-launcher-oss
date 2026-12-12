package com.example.ui.screens.search

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

/**
 * Metadata definition for a searchable DMR Launcher internal setting or destination.
 */
data class LauncherSettingSearchItem(
    val title: String,
    val description: String,
    val destinationKey: String,
    val keywords: List<String> = emptyList(),
    val iconVector: ImageVector = Icons.Default.Settings,
    @StringRes val titleResId: Int? = null,
    @StringRes val descriptionResId: Int? = null,
    @StringRes val keywordsResId: Int? = null
)

/**
 * Complete catalog of all internal DMR Launcher settings and screens searchable via the search bar.
 */
val DMR_LAUNCHER_SETTINGS_CATALOG = listOf(
    LauncherSettingSearchItem(
        title = "Launcher Settings",
        description = "Open main DMR Launcher configuration hub",
        destinationKey = "HUB",
        keywords = listOf("settings", "preferences", "config", "options", "setup", "dmr"),
        iconVector = Icons.Default.Settings,
        titleResId = R.string.search_catalog_hub_title,
        descriptionResId = R.string.search_catalog_hub_desc,
        keywordsResId = R.string.search_catalog_hub_keywords
    ),
    LauncherSettingSearchItem(
        title = "Interactive Tutorial",
        description = "Launch the step-by-step DMR Launcher feature walkthrough",
        destinationKey = "TUTORIAL",
        keywords = listOf("tutorial", "help", "guide", "onboarding", "walkthrough", "tips", "intro", "welcome"),
        iconVector = Icons.AutoMirrored.Filled.MenuBook,
        titleResId = R.string.search_catalog_tutorial_title,
        descriptionResId = R.string.search_catalog_tutorial_desc,
        keywordsResId = R.string.search_catalog_tutorial_keywords
    ),
    LauncherSettingSearchItem(
        title = "Launcher Appearance Settings",
        description = "Change theme mode, UI style (corner rounding), wallpaper colour, gradient tint",
        destinationKey = "LAUNCHER_APPEARANCE",
        keywords = listOf("appearance", "launcher appearance", "ui style", "style", "corner", "corners", "rounded", "square", "hexagonal", "wallpaper", "color", "colour", "theme", "dark", "light", "amoled", "background", "gradient", "tint", "oled"),
        iconVector = Icons.Default.Palette,
        titleResId = R.string.search_catalog_appearance_title,
        descriptionResId = R.string.search_catalog_appearance_desc,
        keywordsResId = R.string.search_catalog_appearance_keywords
    ),
    LauncherSettingSearchItem(
        title = "App Categories Manager",
        description = "Organise, reorder, rename and assign apps into custom categories",
        destinationKey = "CATEGORIES",
        keywords = listOf("category", "categories", "group", "folder", "organise", "organize", "tabs", "sections"),
        iconVector = Icons.Default.Category,
        titleResId = R.string.search_catalog_categories_title,
        descriptionResId = R.string.search_catalog_categories_desc,
        keywordsResId = R.string.search_catalog_categories_keywords
    ),
    LauncherSettingSearchItem(
        title = "Website Shortcuts Manager",
        description = "Create and manage quick website bookmarks in app drawer & dock",
        destinationKey = "WEBSITE_SHORTCUTS",
        keywords = listOf("website", "shortcuts", "web", "url", "bookmark", "link", "browser", "internet"),
        iconVector = Icons.Default.Link,
        titleResId = R.string.search_catalog_website_shortcuts_title,
        descriptionResId = R.string.search_catalog_website_shortcuts_desc,
        keywordsResId = R.string.search_catalog_website_shortcuts_keywords
    ),
    LauncherSettingSearchItem(
        title = "Pinned Shortcuts Manager",
        description = "Manage Home Screen shortcuts and Progressive Web Apps",
        destinationKey = "PINNED_SHORTCUTS",
        keywords = listOf("pinned", "shortcuts", "pwa", "progressive", "web", "home", "links", "add to home"),
        iconVector = Icons.Default.Star,
        titleResId = R.string.search_catalog_pinned_shortcuts_title,
        descriptionResId = R.string.search_catalog_pinned_shortcuts_desc,
        keywordsResId = R.string.search_catalog_pinned_shortcuts_keywords
    ),
    LauncherSettingSearchItem(
        title = "Hidden Applications",
        description = "Manage hidden applications and web shortcuts protected with PIN",
        destinationKey = "HIDDEN_APPS",
        keywords = listOf("hidden", "hide", "private", "lock", "pin", "protect", "secret", "apps"),
        iconVector = Icons.Default.VisibilityOff,
        titleResId = R.string.search_catalog_hidden_apps_title,
        descriptionResId = R.string.search_catalog_hidden_apps_desc,
        keywordsResId = R.string.search_catalog_hidden_apps_keywords
    ),
    LauncherSettingSearchItem(
        title = "Notification Indicators Settings",
        description = "Configure notification dot badges and excluded application lists",
        destinationKey = "NOTIFICATION_INDICATORS",
        keywords = listOf("notification", "badge", "dot", "indicator", "alerts", "unread", "notifications"),
        iconVector = Icons.Default.Notifications,
        titleResId = R.string.search_catalog_notification_indicators_title,
        descriptionResId = R.string.search_catalog_notification_indicators_desc,
        keywordsResId = R.string.search_catalog_notification_indicators_keywords
    ),
    LauncherSettingSearchItem(
        title = "App Notification Exclusions",
        description = "Toggle specific applications to show or ignore notification dots",
        destinationKey = "APP_NOTIFICATION_INDICATORS",
        keywords = listOf("notification", "ignore", "exclude", "apps", "whitelist", "blacklist"),
        iconVector = Icons.Default.Notifications,
        titleResId = R.string.search_catalog_app_notification_exclusions_title,
        descriptionResId = R.string.search_catalog_app_notification_exclusions_desc,
        keywordsResId = R.string.search_catalog_app_notification_exclusions_keywords
    ),
    LauncherSettingSearchItem(
        title = "Icon Appearance Settings",
        description = "Customise icon scale, shape, label font size, single-line labels",
        destinationKey = "ICON_APPEARANCE",
        keywords = listOf("icon", "size", "scale", "shape", "adaptive", "label", "font", "circle", "squircle", "teardrop", "square", "color", "colour", "grayscale", "greyscale", "customize", "customise"),
        iconVector = Icons.Default.Apps,
        titleResId = R.string.search_catalog_icon_appearance_title,
        descriptionResId = R.string.search_catalog_icon_appearance_desc,
        keywordsResId = R.string.search_catalog_icon_appearance_keywords
    ),
    LauncherSettingSearchItem(
        title = "Dock Layout Settings",
        description = "Configure home dock rows, slots, widgets, app names, padding",
        destinationKey = "DOCK_LAYOUT",
        keywords = listOf("dock", "home", "rows", "slots", "bottom", "bar", "padding", "indicator"),
        iconVector = Icons.Default.GridView,
        titleResId = R.string.search_catalog_dock_layout_title,
        descriptionResId = R.string.search_catalog_dock_layout_desc,
        keywordsResId = R.string.search_catalog_dock_layout_keywords
    ),
    LauncherSettingSearchItem(
        title = "Folder Layout Settings",
        description = "Configure folder columns, open window position, row height, and title bar",
        destinationKey = "FOLDER_LAYOUT",
        keywords = listOf("folder", "columns", "window", "location", "position", "left", "centre", "center", "right", "height", "rows", "scroll", "title", "bar", "add", "reorder", "close"),
        iconVector = Icons.Default.Folder,
        titleResId = R.string.search_catalog_folder_layout_title,
        descriptionResId = R.string.search_catalog_folder_layout_desc,
        keywordsResId = R.string.search_catalog_folder_layout_keywords
    ),
    LauncherSettingSearchItem(
        title = "Widget Configuration",
        description = "Preview widgets live, choose multi-widget layouts, reorder, and adjust sizing",
        destinationKey = "WIDGET_CONFIGURATION",
        keywords = listOf("widget", "widgets", "layout", "carousel", "stacked", "grid", "side-by-side", "height", "padding", "placement", "swipe", "preview"),
        iconVector = Icons.Default.Widgets,
        titleResId = R.string.search_catalog_widget_config_title,
        descriptionResId = R.string.search_catalog_widget_config_desc,
        keywordsResId = R.string.search_catalog_widget_config_keywords
    ),
    LauncherSettingSearchItem(
        title = "App Drawer Layout Settings",
        description = "Customise drawer columns, alphabetical index, search bar placement",
        destinationKey = "APP_DRAWER_LAYOUT",
        keywords = listOf("drawer", "columns", "alphabetical", "index", "grid", "search", "bar", "scroll", "customize", "customise"),
        iconVector = Icons.AutoMirrored.Filled.Sort,
        titleResId = R.string.search_catalog_drawer_layout_title,
        descriptionResId = R.string.search_catalog_drawer_layout_desc,
        keywordsResId = R.string.search_catalog_drawer_layout_keywords
    ),
    LauncherSettingSearchItem(
        title = "Search Bar Settings",
        description = "Configure swipe-to-search, search history, enter key action, and search result filters",
        destinationKey = "SEARCH",
        keywords = listOf("search", "history", "engine", "google", "duckduckgo", "bing", "ecosia", "startpage", "query", "behavior", "behaviour", "filter", "filters", "hide", "apps", "shortcuts", "settings", "activities", "web"),
        iconVector = Icons.Default.Search,
        titleResId = R.string.search_catalog_search_title,
        descriptionResId = R.string.search_catalog_search_desc,
        keywordsResId = R.string.search_catalog_search_keywords
    ),
    LauncherSettingSearchItem(
        title = "Display & Behaviour Settings",
        description = "Manage animations, transition curves, orientation lock, OLED burn-in protection",
        destinationKey = "DISPLAY_BEHAVIOUR",
        keywords = listOf("animation", "speed", "curve", "orientation", "portrait", "landscape", "burn-in", "oled", "pixel", "shift", "display", "behavior", "behaviour", "center", "centre"),
        iconVector = Icons.Default.Animation,
        titleResId = R.string.search_catalog_display_behaviour_title,
        descriptionResId = R.string.search_catalog_display_behaviour_desc,
        keywordsResId = R.string.search_catalog_display_behaviour_keywords
    )
)

/**
 * Returns [DMR_LAUNCHER_SETTINGS_CATALOG] with titles, descriptions, and search keywords
 * resolved via standard Android resources for the active system locale.
 */
fun getLocalizedLauncherSettingsCatalog(
    context: Context
): List<LauncherSettingSearchItem> {
    return DMR_LAUNCHER_SETTINGS_CATALOG.map { item ->
        val localizedKeywords = item.keywordsResId?.let { resId ->
            context.getString(resId)
                .split(',', '、', ';')
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
        }.orEmpty()
        item.copy(
            title = item.titleResId?.let { context.getString(it) } ?: item.title,
            description = item.descriptionResId?.let { context.getString(it) } ?: item.description,
            keywords = (localizedKeywords + item.keywords).distinct()
        )
    }
}
