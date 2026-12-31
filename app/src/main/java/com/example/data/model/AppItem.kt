package com.example.data.model

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.annotation.StringRes

/**
 * Common representation for an launcher item (installed Android app or Website shortcut).
 */
sealed class LauncherShortcut {
    abstract val id: String
    abstract val label: String
    abstract val isDesaturated: Boolean
    abstract val categoryId: Long?

    companion object {
        fun appComponentId(packageName: String, className: String): String =
            if (className.isNotBlank()) "$packageName/$className" else packageName
    }

    data class App(
        override val id: String, // "$packageName/$className" (or packageName when className is blank)
        override val label: String,
        val packageName: String,
        val className: String,
        val icon: Drawable? = null,
        override val isDesaturated: Boolean = false,
        override val categoryId: Long? = null,
        val originalLabel: String = label
    ) : LauncherShortcut()

    data class WebShortcut(
        override val id: String, // "web_{id}"
        override val label: String,
        val webId: Long,
        val url: String,
        val iconColorHex: String,
        override val isDesaturated: Boolean = false,
        override val categoryId: Long? = null
    ) : LauncherShortcut()

    data class Pinned(
        override val id: String, // "pinned_${pinnedId}"
        override val label: String,
        val pinnedId: Long,
        val shortcutId: String,
        val packageName: String,
        val appName: String = "",
        val iconPath: String? = null,
        val iconBitmap: Bitmap? = null,
        val isHidden: Boolean = false,
        val folderId: Long? = null,
        override val isDesaturated: Boolean = false,
        override val categoryId: Long? = null
    ) : LauncherShortcut()
}

/**
 * Display wrapper for Dock Slots (can hold single shortcut, folder, or be empty).
 */
sealed class DockSlotContent {
    data class SingleShortcut(val shortcut: LauncherShortcut) : DockSlotContent()
    data class Folder(
        val folderId: Long,
        val name: String,
        val items: List<LauncherShortcut>
    ) : DockSlotContent()
    object Empty : DockSlotContent()
}

/**
 * Built-in Device Setting item for Search Screen.
 */
data class DeviceSettingSearchItem(
    val title: String,
    val description: String,
    val actionIntent: String,
    @StringRes val titleResId: Int? = null,
    @StringRes val descriptionResId: Int? = null,
    val keywords: List<String> = emptyList()
)
