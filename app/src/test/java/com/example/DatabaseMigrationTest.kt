package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.example.data.database.DmrDatabase
import com.example.data.database.DmrDatabase.Companion.MIGRATION_1_2
import com.example.data.database.DmrDatabase.Companion.MIGRATION_1_3
import com.example.data.database.DmrDatabase.Companion.MIGRATION_2_3
import com.example.data.model.DockSlotEntity
import com.example.data.repository.LauncherRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Unit tests verifying Room SQLite migrations and automatic dock seeding fallback.
 * Ensures upgrading between database versions preserves user dock slots, categories,
 * folders, and website shortcuts without table drop regressions.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class DatabaseMigrationTest {

    private fun createInMemorySqliteDatabase(context: Context): SupportSQLiteDatabase {
        val config = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null) // in-memory
            .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {}
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    @Test
    fun testMigration2To3PreservesExistingDockSlotsAndCategories() {
        val context = RuntimeEnvironment.getApplication()
        val db = createInMemorySqliteDatabase(context)

        // Setup Database Version 2 schema
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `app_categories` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `displayOrder` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `dock_slots` (
                `slotIndex` INTEGER PRIMARY KEY NOT NULL,
                `itemType` TEXT NOT NULL,
                `targetId` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `app_launch_events` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `targetKey` TEXT NOT NULL,
                `launchTimestamp` INTEGER NOT NULL
            )
            """.trimIndent()
        )

        // Populate existing user dock slots and categories before migration
        db.execSQL("INSERT INTO `dock_slots` (`slotIndex`, `itemType`, `targetId`) VALUES (0, 'APP', 'com.android.chrome')")
        db.execSQL("INSERT INTO `dock_slots` (`slotIndex`, `itemType`, `targetId`) VALUES (1, 'APP', 'com.google.android.dialer')")
        db.execSQL("INSERT INTO `app_categories` (`id`, `name`, `displayOrder`) VALUES (1, 'Favourites', 0)")

        // Execute non-destructive migration from version 2 to 3
        MIGRATION_2_3.migrate(db)

        // 1. Verify pinned_shortcuts table exists and works
        db.execSQL(
            """
            INSERT INTO `pinned_shortcuts` (
                `shortcutId`, `packageName`, `label`, `appName`, `isHidden`, `createdTimestamp`
            ) VALUES ('sc_1', 'com.android.chrome', 'DMR Web', 'Chrome', 0, 1000)
            """.trimIndent()
        )
        val pinnedCursor = db.query("SELECT * FROM `pinned_shortcuts` WHERE `shortcutId` = 'sc_1'")
        assertTrue(pinnedCursor.moveToFirst())
        assertEquals("DMR Web", pinnedCursor.getString(pinnedCursor.getColumnIndexOrThrow("label")))
        pinnedCursor.close()

        // 2. CRITICAL: Verify existing dock slots were NOT dropped or wiped
        val dockCursor = db.query("SELECT * FROM `dock_slots` ORDER BY `slotIndex` ASC")
        assertEquals(2, dockCursor.count)
        assertTrue(dockCursor.moveToFirst())
        assertEquals(0, dockCursor.getInt(dockCursor.getColumnIndexOrThrow("slotIndex")))
        assertEquals("com.android.chrome", dockCursor.getString(dockCursor.getColumnIndexOrThrow("targetId")))

        assertTrue(dockCursor.moveToNext())
        assertEquals(1, dockCursor.getInt(dockCursor.getColumnIndexOrThrow("slotIndex")))
        assertEquals("com.google.android.dialer", dockCursor.getString(dockCursor.getColumnIndexOrThrow("targetId")))
        dockCursor.close()

        // 3. Verify categories were preserved intact
        val catCursor = db.query("SELECT * FROM `app_categories` WHERE `id` = 1")
        assertTrue(catCursor.moveToFirst())
        assertEquals("Favourites", catCursor.getString(catCursor.getColumnIndexOrThrow("name")))
        catCursor.close()
    }

    @Test
    fun testMigration1To2CreatesAppLaunchEvents() {
        val context = RuntimeEnvironment.getApplication()
        val db = createInMemorySqliteDatabase(context)

        // Execute migration 1 -> 2
        MIGRATION_1_2.migrate(db)

        db.execSQL("INSERT INTO `app_launch_events` (`targetKey`, `launchTimestamp`) VALUES ('com.test.app', 12345)")
        val cursor = db.query("SELECT * FROM `app_launch_events`")
        assertTrue(cursor.moveToFirst())
        assertEquals("com.test.app", cursor.getString(cursor.getColumnIndexOrThrow("targetKey")))
        assertEquals(12345L, cursor.getLong(cursor.getColumnIndexOrThrow("launchTimestamp")))
        cursor.close()
    }

    @Test
    fun testMigration1To3DirectMigration() {
        val context = RuntimeEnvironment.getApplication()
        val db = createInMemorySqliteDatabase(context)

        // Execute direct migration 1 -> 3
        MIGRATION_1_3.migrate(db)

        // Both tables must exist
        db.execSQL("INSERT INTO `app_launch_events` (`targetKey`, `launchTimestamp`) VALUES ('pkg1', 999)")
        db.execSQL("INSERT INTO `pinned_shortcuts` (`shortcutId`, `packageName`, `label`, `appName`, `isHidden`, `createdTimestamp`) VALUES ('sc1', 'pkg1', 'Label', 'App', 0, 999)")

        val cursorEvents = db.query("SELECT COUNT(*) FROM `app_launch_events`")
        assertTrue(cursorEvents.moveToFirst())
        assertEquals(1, cursorEvents.getInt(0))
        cursorEvents.close()

        val cursorPinned = db.query("SELECT COUNT(*) FROM `pinned_shortcuts`")
        assertTrue(cursorPinned.moveToFirst())
        assertEquals(1, cursorPinned.getInt(0))
        cursorPinned.close()
    }

    @Test
    fun testSeedDefaultDockSlotsWhenEmpty() = runBlocking {
        val context = RuntimeEnvironment.getApplication()

        // Register mock utilities in Robolectric package manager
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)
        val dialerResolve = android.content.pm.ResolveInfo().apply {
            activityInfo = android.content.pm.ActivityInfo().apply {
                packageName = "com.android.dialer"
                name = "com.android.dialer.DialtactsActivity"
            }
        }
        shadowPm.addResolveInfoForIntent(android.content.Intent(android.content.Intent.ACTION_DIAL), dialerResolve)

        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            DmrDatabase::class.java
        ).allowMainThreadQueries().build()

        val repo = LauncherRepository(context, db.dmrDao())

        // Initial state: dock_slots table is empty
        assertEquals(0, repo.daoGetAllDockSlotsList().size)

        // Execute seed
        repo.seedDefaultDockSlotsIfEmpty(slotCount = 4)

        // Must now be seeded with detected utilities
        val slots = repo.daoGetAllDockSlotsList()
        assertTrue(slots.isNotEmpty())
        assertEquals("com.android.dialer", slots.first().targetId)

        // Calling seed again should respect existing slots and not duplicate
        val countBefore = slots.size
        repo.seedDefaultDockSlotsIfEmpty(slotCount = 4)
        val countAfter = repo.daoGetAllDockSlotsList().size
        assertEquals(countBefore, countAfter)
    }

    private suspend fun LauncherRepository.daoGetAllDockSlotsList(): List<DockSlotEntity> {
        val method = javaClass.getDeclaredField("dao").apply { isAccessible = true }
        val dmrDao = method.get(this) as com.example.data.database.DmrDao
        return dmrDao.getAllDockSlotsList()
    }
}
