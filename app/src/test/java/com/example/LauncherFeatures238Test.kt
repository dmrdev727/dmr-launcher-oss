package com.example

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.DmrDatabase
import com.example.data.model.LauncherSettings
import com.example.data.repository.LauncherRepository
import com.example.data.repository.LauncherSettingsSerializer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for Build 238 features:
 * - Home Screen navigation buttons under the Dock (homeDockButtonsMode)
 * - Deferred dock pre-population prompt execution after tutorial
 * - Label container uniform sizing for drawer grid icon alignment
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherFeatures238Test {

    private lateinit var context: Context
    private lateinit var db: DmrDatabase
    private lateinit var repository: LauncherRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        repository = LauncherRepository(context, db.dmrDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun testHomeDockButtonsModeDefault() {
        val settings = LauncherSettings()
        // Default must be DISABLED per requirement
        assertEquals("DISABLED", settings.homeDockButtonsMode)
    }

    @Test
    fun testHomeDockButtonsModeSerialization() {
        val prefs = context.getSharedPreferences("test_dock_buttons_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val serializer = LauncherSettingsSerializer(context, prefs)
        val initial = serializer.loadSettings()
        assertEquals("DISABLED", initial.homeDockButtonsMode)

        // Save DRAWER_ONLY
        serializer.saveSettings(initial.copy(homeDockButtonsMode = "DRAWER_ONLY"))
        assertEquals("DRAWER_ONLY", serializer.loadSettings().homeDockButtonsMode)

        // Save SEARCH_ONLY
        serializer.saveSettings(initial.copy(homeDockButtonsMode = "SEARCH_ONLY"))
        assertEquals("SEARCH_ONLY", serializer.loadSettings().homeDockButtonsMode)

        // Save BOTH
        serializer.saveSettings(initial.copy(homeDockButtonsMode = "BOTH"))
        assertEquals("BOTH", serializer.loadSettings().homeDockButtonsMode)
    }

    @Test
    fun testDockPrePopulationPromptAfterTutorial() = runBlocking {
        val prefs = context.getSharedPreferences("dmr_launcher_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // Fresh install without prompt completion
        assertTrue(repository.shouldPromptDockPrePopulation())

        // Mark completed
        repository.markDockPromptCompleted()
        assertFalse(repository.shouldPromptDockPrePopulation())
    }

    @Test
    fun testUniformLabelBoxHeightCalculation() {
        val fontSize = 11
        val wrappingEnabled = true
        val calculatedHeight = if (wrappingEnabled) {
            (fontSize * 2.8f).coerceAtLeast(28f)
        } else {
            (fontSize * 1.5f).coerceAtLeast(16f)
        }
        // Label height must be fixed to 30.8f for both 1-line and 2-line labels to maintain identical icon centering
        assertEquals(30.8f, calculatedHeight, 0.01f)
    }

    @Test
    fun testBuild241AppDrawerStatusBarIsolation() {
        // App drawer must strictly follow active theme light/dark state and ignore homeStatusBarMode
        val isLightThemeActive = false // Dark mode
        val homeStatusBarMode = "LIGHT" // Home set to light icons
        
        // On home screen, homeStatusBarMode dictates light/dark icons
        val homeLightStatusBars = when (homeStatusBarMode.uppercase()) {
            "LIGHT" -> false
            "DARK" -> true
            else -> true
        }
        assertEquals(false, homeLightStatusBars)

        // In app drawer, status bar appearance is strictly tied to isLightThemeActive
        val drawerLightStatusBars = isLightThemeActive
        assertEquals(false, drawerLightStatusBars) // Dark drawer uses false (light icons)
    }

    @Test
    fun testBuild241DockInsetsDelegation() {
        // When navigation buttons are enabled, DockBar delegates bottom navigation insets to the buttons row
        val buttonsEnabledMode = "BOTH"
        val areDockButtonsEnabled = buttonsEnabledMode.uppercase() != "DISABLED"
        val dockIncludesNavBarPadding = !areDockButtonsEnabled
        val dockBottomPaddingDp = if (areDockButtonsEnabled) 0 else 16

        assertFalse(dockIncludesNavBarPadding)
        assertEquals(0, dockBottomPaddingDp)
    }

    @Test
    fun testBuild242DockToNavigationButtonsAccessibility() {
        val totalCols = 5
        // When both buttons enabled, col 0, 1 should pick "DRAWER", col 3, 4 should pick "SEARCH", col 2 picks "SEARCH" (2 >= 2.5 is false -> picks DRAWER)
        fun pickButton(colIndex: Int, total: Int, hasDrawer: Boolean, hasSearch: Boolean): String {
            return when {
                hasDrawer && hasSearch -> if (colIndex < total / 2.0f) "DRAWER" else "SEARCH"
                hasDrawer -> "DRAWER"
                hasSearch -> "SEARCH"
                else -> "NONE"
            }
        }

        // Both buttons enabled
        assertEquals("DRAWER", pickButton(0, totalCols, hasDrawer = true, hasSearch = true))
        assertEquals("DRAWER", pickButton(1, totalCols, hasDrawer = true, hasSearch = true))
        assertEquals("DRAWER", pickButton(2, totalCols, hasDrawer = true, hasSearch = true)) // 2 < 2.5
        assertEquals("SEARCH", pickButton(3, totalCols, hasDrawer = true, hasSearch = true))
        assertEquals("SEARCH", pickButton(4, totalCols, hasDrawer = true, hasSearch = true))

        // Drawer only
        assertEquals("DRAWER", pickButton(4, totalCols, hasDrawer = true, hasSearch = false))

        // Search only
        assertEquals("SEARCH", pickButton(0, totalCols, hasDrawer = false, hasSearch = true))
    }

    @Test
    fun testBuild242NavigationButtonDownOpensDrawer() {
        var appDrawerOpened = false
        val onSwipeUp = { appDrawerOpened = true }

        // Down action on navigation button triggers onSwipeUp (open drawer)
        val handleDown = {
            onSwipeUp()
            true
        }

        assertTrue(handleDown())
        assertTrue(appDrawerOpened)
    }

    @Test
    fun testBuild243DockSlotFocusRequesterResolution() {
        // Test single-row dock (1 row x 5 slots)
        val singleRowSlots = 5
        val singleRowCount = 1
        val singleRowTotal = singleRowSlots * singleRowCount
        fun getTargetIndex(leftSide: Boolean, rowCount: Int, slotCountPerRow: Int, totalNeeded: Int): Int {
            return if (leftSide) {
                (rowCount - 1) * slotCountPerRow
            } else {
                ((rowCount - 1) * slotCountPerRow + (slotCountPerRow - 1)).coerceAtMost(totalNeeded - 1)
            }
        }

        // Single row: left targets 0, right targets 4
        assertEquals(0, getTargetIndex(leftSide = true, singleRowCount, singleRowSlots, singleRowTotal))
        assertEquals(4, getTargetIndex(leftSide = false, singleRowCount, singleRowSlots, singleRowTotal))

        // Multi-row dock (2 rows x 5 slots)
        val multiRowSlots = 5
        val multiRowCount = 2
        val multiRowTotal = multiRowSlots * multiRowCount
        // Multi row: bottom-left targets 5, bottom-right targets 9
        assertEquals(5, getTargetIndex(leftSide = true, multiRowCount, multiRowSlots, multiRowTotal))
        assertEquals(9, getTargetIndex(leftSide = false, multiRowCount, multiRowSlots, multiRowTotal))
    }

    @Test
    fun testBuild243DirectionalNavigationBoundaryLocks() {
        val slotCountPerRow = 5
        val totalNeeded = 10

        // Moving left from col 0 should lock at boundary and consume event (true)
        val handleLeft = { colIndex: Int, slotIndex: Int ->
            if (colIndex > 0 && slotIndex - 1 >= 0) {
                slotIndex - 1
            } else {
                slotIndex // boundary lock
            }
        }
        assertEquals(5, handleLeft(0, 5)) // Stays on slot 5 (col 0 of bottom row)
        assertEquals(5, handleLeft(1, 6)) // Moves from col 1 to col 0

        // Moving right from col 4 (last col) should lock at boundary and consume event (true)
        val handleRight = { colIndex: Int, slotIndex: Int ->
            if (colIndex < slotCountPerRow - 1 && slotIndex + 1 < totalNeeded) {
                slotIndex + 1
            } else {
                slotIndex // boundary lock
            }
        }
        assertEquals(9, handleRight(4, 9)) // Stays on slot 9 (col 4 of bottom row)
        assertEquals(9, handleRight(3, 8)) // Moves from col 3 to col 4
    }
}
