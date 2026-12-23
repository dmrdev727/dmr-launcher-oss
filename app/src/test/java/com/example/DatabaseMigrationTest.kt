package com.example

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import com.example.data.database.DmrDatabase
import com.example.data.database.DmrDatabase.Companion.MIGRATION_1_2
import com.example.data.database.DmrDatabase.Companion.MIGRATION_1_3
import com.example.data.database.DmrDatabase.Companion.MIGRATION_2_3
import com.example.data.model.DockSlotEntity
import com.example.data.repository.LauncherRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Unit tests verifying Room 3 SQLite migrations via SQLiteConnection and automatic dock seeding fallback.
 * Ensures upgrading between database versions preserves user dock slots, categories,
 * folders, and website shortcuts without table drop regressions.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class DatabaseMigrationTest {

    private fun createInMemoryConnection(): SQLiteConnection {
        return AndroidSQLiteDriver().open(":memory:")
    }

    @Test
    fun testMigration2To3PreservesExistingDockSlotsAndCategories() = runBlocking {
        val connection = createInMemoryConnection()
        try {
            // Setup Database Version 2 schema
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `app_categories` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `displayOrder` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `dock_slots` (
                    `slotIndex` INTEGER PRIMARY KEY NOT NULL,
                    `itemType` TEXT NOT NULL,
                    `targetId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `app_launch_events` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `targetKey` TEXT NOT NULL,
                    `launchTimestamp` INTEGER NOT NULL
                )
                """.trimIndent()
            )

            // Populate existing user dock slots and categories before migration
            connection.execSQL("INSERT INTO `dock_slots` (`slotIndex`, `itemType`, `targetId`) VALUES (0, 'APP', 'com.android.chrome')")
            connection.execSQL("INSERT INTO `dock_slots` (`slotIndex`, `itemType`, `targetId`) VALUES (1, 'APP', 'com.google.android.dialer')")
            connection.execSQL("INSERT INTO `app_categories` (`id`, `name`, `displayOrder`) VALUES (1, 'Favourites', 0)")

            // Execute non-destructive migration from version 2 to 3
            MIGRATION_2_3.migrate(connection)

            // 1. Verify pinned_shortcuts table exists and works
            connection.execSQL(
                """
                INSERT INTO `pinned_shortcuts` (
                    `shortcutId`, `packageName`, `label`, `appName`, `isHidden`, `createdTimestamp`
                ) VALUES ('sc_1', 'com.android.chrome', 'DMR Web', 'Chrome', 0, 1000)
                """.trimIndent()
            )
            connection.prepare("SELECT `label` FROM `pinned_shortcuts` WHERE `shortcutId` = 'sc_1'").use { stmt ->
                assertTrue(stmt.step())
                assertEquals("DMR Web", stmt.getText(0))
            }

            // 2. CRITICAL: Verify existing dock slots were NOT dropped or wiped
            connection.prepare("SELECT `slotIndex`, `targetId` FROM `dock_slots` ORDER BY `slotIndex` ASC").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(0L, stmt.getLong(0))
                assertEquals("com.android.chrome", stmt.getText(1))

                assertTrue(stmt.step())
                assertEquals(1L, stmt.getLong(0))
                assertEquals("com.google.android.dialer", stmt.getText(1))
            }

            // 3. Verify categories were preserved intact
            connection.prepare("SELECT `name` FROM `app_categories` WHERE `id` = 1").use { stmt ->
                assertTrue(stmt.step())
                assertEquals("Favourites", stmt.getText(0))
            }
        } finally {
            connection.close()
        }
    }

    @Test
    fun testMigration1To2CreatesAppLaunchEvents() = runBlocking {
        val connection = createInMemoryConnection()
        try {
            // Execute migration 1 -> 2
            MIGRATION_1_2.migrate(connection)

            connection.execSQL("INSERT INTO `app_launch_events` (`targetKey`, `launchTimestamp`) VALUES ('com.test.app', 12345)")
            connection.prepare("SELECT `targetKey`, `launchTimestamp` FROM `app_launch_events`").use { stmt ->
                assertTrue(stmt.step())
                assertEquals("com.test.app", stmt.getText(0))
                assertEquals(12345L, stmt.getLong(1))
            }
        } finally {
            connection.close()
        }
    }

    @Test
    fun testMigration1To3DirectMigration() = runBlocking {
        val connection = createInMemoryConnection()
        try {
            // Execute direct migration 1 -> 3
            MIGRATION_1_3.migrate(connection)

            // Both tables must exist
            connection.execSQL("INSERT INTO `app_launch_events` (`targetKey`, `launchTimestamp`) VALUES ('pkg1', 999)")
            connection.execSQL("INSERT INTO `pinned_shortcuts` (`shortcutId`, `packageName`, `label`, `appName`, `isHidden`, `createdTimestamp`) VALUES ('sc1', 'pkg1', 'Label', 'App', 0, 999)")

            connection.prepare("SELECT COUNT(*) FROM `app_launch_events`").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(1L, stmt.getLong(0))
            }

            connection.prepare("SELECT COUNT(*) FROM `pinned_shortcuts`").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(1L, stmt.getLong(0))
            }
        } finally {
            connection.close()
        }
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

        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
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
        } finally {
            db.close()
        }
    }

    private suspend fun LauncherRepository.daoGetAllDockSlotsList(): List<DockSlotEntity> {
        val method = javaClass.getDeclaredField("dao").apply { isAccessible = true }
        val dmrDao = method.get(this) as com.example.data.database.DmrDao
        return dmrDao.getAllDockSlotsList()
    }
}
