package com.example.data.database

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import com.example.data.model.AppCategoryEntity
import com.example.data.model.AppLaunchEventEntity
import com.example.data.model.CategoryMappingEntity
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.WebsiteShortcutEntity

/**
 * Main Room 3 Database for DMR Launcher.
 * Features strict, non-destructive SQL migrations ensuring user configuration,
 * custom categories, folders, website shortcuts, and dock layouts are preserved across updates.
 */
@Database(
    entities = [
        AppCategoryEntity::class,
        CategoryMappingEntity::class,
        WebsiteShortcutEntity::class,
        DockSlotEntity::class,
        FolderEntity::class,
        FolderItemEntity::class,
        AppLaunchEventEntity::class,
        PinnedShortcutEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class DmrDatabase : RoomDatabase() {

    abstract fun dmrDao(): DmrDao

    companion object {
        @Volatile
        private var INSTANCE: DmrDatabase? = null

        /**
         * Migration from Database version 1 to 2:
         * Adds the app_launch_events table for tracking repetitive launch visual deterrents.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_launch_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `targetKey` TEXT NOT NULL,
                        `launchTimestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Migration from Database version 2 to 3:
         * Adds the pinned_shortcuts table for Progressive Web Apps (PWAs) and browser 'Add to Home' shortcuts.
         * Preserves existing dock_slots, folders, categories, and website shortcuts without table drops.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pinned_shortcuts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `shortcutId` TEXT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `iconPath` TEXT,
                        `categoryId` INTEGER,
                        `folderId` INTEGER,
                        `isHidden` INTEGER NOT NULL,
                        `createdTimestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Direct Migration from Database version 1 to 3:
         * Sequentially applies version 1 to 2 and version 2 to 3 changes.
         */
        val MIGRATION_1_3 = object : Migration(1, 3) {
            override suspend fun migrate(connection: SQLiteConnection) {
                MIGRATION_1_2.migrate(connection)
                MIGRATION_2_3.migrate(connection)
            }
        }

        fun getInstance(context: Context): DmrDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder<DmrDatabase>(
                    context = context.applicationContext,
                    name = context.applicationContext.getDatabasePath("dmr_launcher.db").absolutePath
                )
                    .setDriver(AndroidSQLiteDriver())
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_1_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
