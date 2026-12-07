package com.example.ui.screens.drawer

import com.example.data.model.LauncherShortcut

/**
 * Data model for a single page (chunk) of apps or shortcuts in the App Drawer.
 */
data class DrawerPage(
    val categoryName: String,
    val pageIndexInCategory: Int,
    val totalPagesInCategory: Int,
    val items: List<LauncherShortcut>
)
