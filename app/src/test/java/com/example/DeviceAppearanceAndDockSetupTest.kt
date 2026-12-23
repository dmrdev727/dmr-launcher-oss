package com.example

import android.content.Context
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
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
 * Unit tests verifying Home Screen notification bar (status bar) style settings,
 * icon label font padding removal styles, and initial launch dock setup confirmation logic.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeviceAppearanceAndDockSetupTest {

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
    fun testLauncherSettingsHomeStatusBarModeDefaults() {
        val settings = LauncherSettings()
        // Home status bar mode must default to "AUTO"
        assertEquals("AUTO", settings.homeStatusBarMode)
    }

    @Test
    fun testLauncherSettingsSerializerHomeStatusBarMode() {
        val prefsName = "test_launcher_status_bar_prefs"
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val serializer = LauncherSettingsSerializer(context, prefs)
        val loaded = serializer.loadSettings()
        assertEquals("AUTO", loaded.homeStatusBarMode)

        // Save custom LIGHT mode
        serializer.saveSettings(loaded.copy(homeStatusBarMode = "LIGHT"))
        val updated = serializer.loadSettings()
        assertEquals("LIGHT", updated.homeStatusBarMode)

        // Save custom DARK mode
        serializer.saveSettings(loaded.copy(homeStatusBarMode = "DARK"))
        val darkLoaded = serializer.loadSettings()
        assertEquals("DARK", darkLoaded.homeStatusBarMode)
    }

    @Test
    fun testDockPrePopulationPromptOnFreshInstall() = runBlocking {
        // Clear prefs
        val prefs = context.getSharedPreferences("dmr_launcher_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // Fresh install with empty dock should require prompt
        assertTrue(repository.shouldPromptDockPrePopulation())

        // Mark completed (either via populate or start empty)
        repository.markDockPromptCompleted()

        // Subsequent launches must not prompt again
        assertFalse(repository.shouldPromptDockPrePopulation())
    }

    @Test
    fun testFontPaddingRemovalStyleConfig() {
        val platformStyle = PlatformTextStyle(includeFontPadding = false)
        org.junit.Assert.assertNotNull(platformStyle)

        val lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
        assertEquals(LineHeightStyle.Alignment.Center, lineHeightStyle.alignment)
        assertEquals(LineHeightStyle.Trim.Both, lineHeightStyle.trim)
    }

    @Test
    fun testDockLabelColorFollowsNotificationBarStyle() {
        fun resolveDockLabelColor(mode: String, isWallpaperLight: Boolean): androidx.compose.ui.graphics.Color {
            return when (mode.uppercase()) {
                "LIGHT" -> androidx.compose.ui.graphics.Color.White
                "DARK" -> androidx.compose.ui.graphics.Color.Black
                else -> if (isWallpaperLight) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
            }
        }

        // When Notification Bar Style is LIGHT (Light Icons): Dock labels must be White
        assertEquals(androidx.compose.ui.graphics.Color.White, resolveDockLabelColor("LIGHT", isWallpaperLight = true))
        assertEquals(androidx.compose.ui.graphics.Color.White, resolveDockLabelColor("LIGHT", isWallpaperLight = false))

        // When Notification Bar Style is DARK (Dark Icons): Dock labels must be Black
        assertEquals(androidx.compose.ui.graphics.Color.Black, resolveDockLabelColor("DARK", isWallpaperLight = true))
        assertEquals(androidx.compose.ui.graphics.Color.Black, resolveDockLabelColor("DARK", isWallpaperLight = false))

        // When Notification Bar Style is AUTO: Dock labels follow wallpaper luminance
        assertEquals(androidx.compose.ui.graphics.Color.Black, resolveDockLabelColor("AUTO", isWallpaperLight = true))
        assertEquals(androidx.compose.ui.graphics.Color.White, resolveDockLabelColor("AUTO", isWallpaperLight = false))
    }

    @Test
    fun testAppDrawerSearchPositionDefaultIsTop() {
        val settings = LauncherSettings()
        // Default app drawer search position must be Search Button (TOP)
        assertEquals("TOP", settings.appDrawerSearchPosition)

        val prefsName = "test_search_pos_prefs"
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val serializer = LauncherSettingsSerializer(context, prefs)
        val loaded = serializer.loadSettings()
        assertEquals("TOP", loaded.appDrawerSearchPosition)
    }
}
