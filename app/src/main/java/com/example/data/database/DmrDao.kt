package com.example.data.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.example.data.model.AppCategoryEntity
import com.example.data.model.AppLaunchEventEntity
import com.example.data.model.CategoryMappingEntity
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.WebsiteShortcutEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for DMR Launcher Room database.
 * Handles persistent storage of app categories, website shortcuts, dock arrangements,
 * folders, and launch history for saturation calculations.
 */
@Dao
interface DmrDao {

    // --- APP CATEGORIES ---
    @Query("SELECT * FROM app_categories ORDER BY displayOrder ASC, id ASC")
    fun getAllCategories(): Flow<List<AppCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: AppCategoryEntity): Long

    @Query("UPDATE app_categories SET displayOrder = :displayOrder WHERE id = :categoryId")
    suspend fun updateCategoryOrder(categoryId: Long, displayOrder: Int)

    @Query("DELETE FROM app_categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: Long)

    @Query("SELECT * FROM category_mappings")
    fun getAllCategoryMappings(): Flow<List<CategoryMappingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setCategoryMapping(mapping: CategoryMappingEntity)

    @Query("DELETE FROM category_mappings WHERE packageName = :packageName")
    suspend fun removeCategoryMapping(packageName: String)

    @Query("DELETE FROM category_mappings WHERE categoryId = :categoryId")
    suspend fun deleteMappingsForCategory(categoryId: Long)

    @Query("DELETE FROM category_mappings")
    suspend fun clearAllCategoryMappings()

    @Query("DELETE FROM app_categories")
    suspend fun clearAllCategories()

    @Query("SELECT * FROM app_categories ORDER BY displayOrder ASC, id ASC")
    suspend fun getAllCategoriesList(): List<AppCategoryEntity>

    @Query("SELECT * FROM category_mappings")
    suspend fun getAllCategoryMappingsList(): List<CategoryMappingEntity>

    // --- WEBSITE SHORTCUTS ---
    @Query("SELECT * FROM website_shortcuts ORDER BY title ASC")
    fun getAllWebsiteShortcuts(): Flow<List<WebsiteShortcutEntity>>

    @Query("SELECT * FROM website_shortcuts ORDER BY title ASC")
    suspend fun getAllWebsiteShortcutsList(): List<WebsiteShortcutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWebsiteShortcut(shortcut: WebsiteShortcutEntity): Long

    @Query("DELETE FROM website_shortcuts WHERE id = :id")
    suspend fun deleteWebsiteShortcut(id: Long)

    @Query("DELETE FROM website_shortcuts")
    suspend fun clearAllWebsiteShortcuts()

    // --- DOCK SLOTS ---
    @Query("SELECT * FROM dock_slots ORDER BY slotIndex ASC")
    fun getAllDockSlots(): Flow<List<DockSlotEntity>>

    @Query("SELECT * FROM dock_slots ORDER BY slotIndex ASC")
    suspend fun getAllDockSlotsList(): List<DockSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDockSlot(slot: DockSlotEntity)

    @Query("DELETE FROM dock_slots WHERE slotIndex = :slotIndex")
    suspend fun clearDockSlot(slotIndex: Int)

    @Query("DELETE FROM dock_slots")
    suspend fun clearAllDockSlots()

    // --- FOLDERS ---
    @Query("SELECT * FROM folders")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAllFoldersList(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :folderId")
    suspend fun getFolderById(folderId: Long): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()

    @Query("UPDATE folders SET name = :newName WHERE id = :folderId")
    suspend fun updateFolderName(folderId: Long, newName: String)

    @Query("SELECT * FROM folder_items WHERE folderId = :folderId ORDER BY displayOrder ASC")
    fun getFolderItems(folderId: Long): Flow<List<FolderItemEntity>>

    @Query("SELECT * FROM folder_items")
    fun getAllFolderItems(): Flow<List<FolderItemEntity>>

    @Query("SELECT * FROM folder_items")
    suspend fun getAllFolderItemsList(): List<FolderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderItem(item: FolderItemEntity): Long

    @Query("DELETE FROM folder_items WHERE id = :itemId")
    suspend fun deleteFolderItem(itemId: Long)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId AND targetId = :targetId")
    suspend fun deleteFolderItemByTarget(folderId: Long, targetId: String)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId")
    suspend fun deleteAllItemsInFolder(folderId: Long)

    @Query("DELETE FROM folder_items")
    suspend fun clearAllFolderItems()

    // --- LAUNCH EVENTS & SATURATION ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordLaunchEvent(event: AppLaunchEventEntity)

    @Query("SELECT COUNT(*) FROM app_launch_events WHERE targetKey = :targetKey AND launchTimestamp >= :minTimestamp")
    suspend fun getLaunchCountInWindow(targetKey: String, minTimestamp: Long): Int

    @Query("SELECT MAX(launchTimestamp) FROM app_launch_events WHERE targetKey = :targetKey AND launchTimestamp >= :minTimestamp")
    suspend fun getLatestLaunchTimestamp(targetKey: String, minTimestamp: Long): Long?

    @Query("SELECT launchTimestamp FROM app_launch_events WHERE targetKey = :targetKey AND launchTimestamp >= :minTimestamp ORDER BY launchTimestamp ASC")
    suspend fun getLaunchTimestamps(targetKey: String, minTimestamp: Long): List<Long>

    @Query("DELETE FROM app_launch_events WHERE launchTimestamp < :cutoffTimestamp")
    suspend fun purgeOldLaunchEvents(cutoffTimestamp: Long)

    // --- PINNED SHORTCUTS (Add to Home) ---
    @Query("SELECT * FROM pinned_shortcuts ORDER BY label ASC")
    fun getAllPinnedShortcuts(): Flow<List<PinnedShortcutEntity>>

    @Query("SELECT * FROM pinned_shortcuts ORDER BY label ASC")
    suspend fun getAllPinnedShortcutsList(): List<PinnedShortcutEntity>

    @Query("SELECT * FROM pinned_shortcuts WHERE shortcutId = :shortcutId AND packageName = :packageName LIMIT 1")
    suspend fun getPinnedShortcut(shortcutId: String, packageName: String): PinnedShortcutEntity?

    @Query("SELECT * FROM pinned_shortcuts WHERE id = :id LIMIT 1")
    suspend fun getPinnedShortcutById(id: Long): PinnedShortcutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPinnedShortcut(shortcut: PinnedShortcutEntity): Long

    @Query("DELETE FROM pinned_shortcuts WHERE id = :id")
    suspend fun deletePinnedShortcut(id: Long)

    @Query("DELETE FROM pinned_shortcuts WHERE shortcutId = :shortcutId AND packageName = :packageName")
    suspend fun deletePinnedShortcutByShortcutId(shortcutId: String, packageName: String)

    @Query("DELETE FROM pinned_shortcuts WHERE packageName = :packageName")
    suspend fun deletePinnedShortcutsForPackage(packageName: String)

    @Query("UPDATE pinned_shortcuts SET isHidden = :isHidden WHERE id = :id")
    suspend fun setPinnedShortcutHidden(id: Long, isHidden: Boolean)

    @Query("UPDATE pinned_shortcuts SET categoryId = :categoryId WHERE id = :id")
    suspend fun setPinnedShortcutCategory(id: Long, categoryId: Long?)

    @Query("UPDATE pinned_shortcuts SET folderId = :folderId WHERE id = :id")
    suspend fun setPinnedShortcutFolder(id: Long, folderId: Long?)

    @Query("UPDATE pinned_shortcuts SET label = :label WHERE id = :id")
    suspend fun updatePinnedShortcutLabel(id: Long, label: String)

    @Query("DELETE FROM pinned_shortcuts")
    suspend fun clearAllPinnedShortcuts()

    // --- TRANSACTIONAL BACKUP RESTORE ---
    /**
     * Atomically replaces all backup-managed Room collections within a single SQLite transaction.
     * Any collection passed as null is left untouched so partial or legacy backups remain safe.
     */
    @Transaction
    suspend fun applyBackupData(
        dockSlots: List<DockSlotEntity>?,
        folders: List<FolderEntity>?,
        folderItems: List<FolderItemEntity>?,
        websiteShortcuts: List<WebsiteShortcutEntity>?,
        pinnedShortcuts: List<PinnedShortcutEntity>?,
        categories: List<AppCategoryEntity>?,
        categoryMappings: List<CategoryMappingEntity>?
    ) {
        if (dockSlots != null) {
            clearAllDockSlots()
            dockSlots.forEach { insertDockSlot(it) }
        }
        if (folders != null) {
            clearAllFolders()
            folders.forEach { insertFolder(it) }
        }
        if (folderItems != null) {
            clearAllFolderItems()
            folderItems.forEach { insertFolderItem(it) }
        }
        if (websiteShortcuts != null) {
            clearAllWebsiteShortcuts()
            websiteShortcuts.forEach { insertWebsiteShortcut(it) }
        }
        if (pinnedShortcuts != null) {
            clearAllPinnedShortcuts()
            pinnedShortcuts.forEach { insertPinnedShortcut(it) }
        }
        if (categories != null) {
            clearAllCategories()
            categories.forEach { insertCategory(it) }
        }
        if (categoryMappings != null) {
            clearAllCategoryMappings()
            categoryMappings.forEach { setCategoryMapping(it) }
        }
    }
}
