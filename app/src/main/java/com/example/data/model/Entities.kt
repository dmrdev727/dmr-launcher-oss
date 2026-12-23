package com.example.data.model

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Represents a user-defined category in DMR Launcher (e.g., "Games", "Work", "Social").
 * Used to organize applications into separate swipable pages in the App Drawer.
 */
@Entity(tableName = "app_categories")
data class AppCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val displayOrder: Int = 0
)

/**
 * Maps an installed application (identified by package name) to a user category ID.
 */
@Entity(tableName = "category_mappings", primaryKeys = ["packageName"])
data class CategoryMappingEntity(
    val packageName: String,
    val categoryId: Long
)

/**
 * Represents a user-created website shortcut that can be added to the App Drawer,
 * Dock, or Folders.
 */
@Entity(tableName = "website_shortcuts")
data class WebsiteShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val iconColorHex: String = "#6200EE",
    val createdTimestamp: Long = System.currentTimeMillis()
)

/**
 * Represents a slot in the DMR Launcher Dock (parallel to the system navigation bar).
 * slotIndex ranges from 0 to dockSize - 1.
 * itemType can be: "APP", "WEBSITE", "FOLDER" or "EMPTY".
 */
@Entity(tableName = "dock_slots")
data class DockSlotEntity(
    @PrimaryKey val slotIndex: Int,
    val itemType: String, // "APP", "WEBSITE", "FOLDER", "EMPTY"
    val targetId: String // packageName for APP, website ID for WEBSITE, folder ID for FOLDER
)

/**
 * Represents an application folder placed in the Dock or Home Screen.
 */
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

/**
 * Items contained inside a folder.
 * itemType: "APP" or "WEBSITE"
 */
@Entity(tableName = "folder_items")
data class FolderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long,
    val itemType: String, // "APP" or "WEBSITE"
    val targetId: String, // packageName or website ID
    val displayOrder: Int
)

/**
 * Records application or shortcut launch events with timestamp.
 * Used for the Application Repeated Launch Visual Deterrent rule:
 * If launched >= 2 times within a 10 minute period, desaturate icon by 50% for 60 minutes.
 */
@Entity(tableName = "app_launch_events")
data class AppLaunchEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetKey: String, // packageName or "web_{id}"
    val launchTimestamp: Long = System.currentTimeMillis()
)

/**
 * Represents a pinned shortcut added from an external app (e.g. Chrome PWA / Add to Home).
 * Pinned shortcuts can be assigned to categories, added to folders, hidden, and searched.
 */
@Entity(tableName = "pinned_shortcuts")
data class PinnedShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shortcutId: String,
    val packageName: String,
    val label: String,
    val appName: String = "",
    val iconPath: String? = null,
    val categoryId: Long? = null,
    val folderId: Long? = null,
    val isHidden: Boolean = false,
    val createdTimestamp: Long = System.currentTimeMillis()
)
