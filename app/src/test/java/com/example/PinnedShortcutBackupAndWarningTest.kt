package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.DmrDatabase
import com.example.data.model.LauncherSettings
import com.example.data.model.PinnedShortcutEntity
import com.example.data.repository.LauncherBackupManager
import com.example.ui.screens.settings.BackupSummaryWarningDialog
import com.example.ui.screens.settings.RestoreMissingShortcutsDialog
import com.example.ui.screens.settings.shouldShowBackupWarning
import com.example.ui.theme.DMRLauncherTheme
import com.example.util.PinnedShortcutHelper
import com.example.util.PinnedShortcutReconcileResult
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PinnedShortcutBackupAndWarningTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun backupExportEmbedsIconBase64AndRestoreRecreatesIconFile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val dao = db.dmrDao()
            val backupManager = LauncherBackupManager(dao)

            val bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.CYAN)
            }
            val originalPath = PinnedShortcutHelper.saveShortcutIconToDisk(
                context = context,
                packageName = "com.android.chrome",
                shortcutId = "pwa_docs",
                bitmap = bitmap
            )
            assertNotNull(originalPath)

            dao.insertPinnedShortcut(
                PinnedShortcutEntity(
                    id = 10L,
                    shortcutId = "pwa_docs",
                    packageName = "com.android.chrome",
                    label = "PWA Docs",
                    appName = "Chrome",
                    iconPath = originalPath
                )
            )

            val exportedJson = backupManager.exportFullBackupJson(LauncherSettings(), emptyList())
            val pinnedArr = JSONObject(exportedJson).getJSONArray("pinnedShortcuts")
            assertTrue(pinnedArr.getJSONObject(0).has("iconBase64"))
            assertTrue(pinnedArr.getJSONObject(0).getString("iconBase64").isNotBlank())

            // Simulate reinstall / new device by deleting the original icon file and clearing DB
            File(originalPath!!).delete()
            dao.clearAllPinnedShortcuts()

            val result = backupManager.importFullBackupJson(
                jsonString = exportedJson,
                updateSettings = { },
                saveSearchHistory = { },
                restorePinnedIcon = { pkg, scId, base64 ->
                    PinnedShortcutHelper.saveShortcutIconFromBase64(context, pkg, scId, base64)
                }
            )

            assertEquals(1, result.totalPinnedShortcuts)
            val restored = dao.getPinnedShortcut("pwa_docs", "com.android.chrome")
            assertNotNull(restored)
            assertNotNull(restored!!.iconPath)
            val restoredFile = File(restored.iconPath!!)
            assertTrue("Expected restored icon file to exist", restoredFile.exists())
            assertNotNull(BitmapFactory.decodeFile(restoredFile.absolutePath))
        } finally {
            db.close()
        }
    }

    @Test
    fun backupImportReportsMissingPinnedShortcutsFromReconciler() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder<DmrDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        try {
            val dao = db.dmrDao()
            val backupManager = LauncherBackupManager(dao)

            dao.insertPinnedShortcut(
                PinnedShortcutEntity(
                    id = 1L,
                    shortcutId = "kept_shortcut",
                    packageName = "com.example.notes",
                    label = "Notes New",
                    appName = "Notes"
                )
            )
            dao.insertPinnedShortcut(
                PinnedShortcutEntity(
                    id = 2L,
                    shortcutId = "lost_pwa",
                    packageName = "com.android.chrome",
                    label = "PWA Docs",
                    appName = "Chrome"
                )
            )

            val exportedJson = backupManager.exportFullBackupJson(LauncherSettings(), emptyList())
            val result = backupManager.importFullBackupJson(
                jsonString = exportedJson,
                updateSettings = { },
                saveSearchHistory = { },
                reconcilePinnedShortcuts = {
                    PinnedShortcutReconcileResult(
                        availableKeys = setOf("com.example.notes" to "kept_shortcut"),
                        missingKeys = setOf("com.android.chrome" to "lost_pwa")
                    )
                }
            )

            assertEquals(2, result.totalPinnedShortcuts)
            assertEquals(1, result.availablePinnedShortcuts)
            assertEquals(1, result.missingPinnedShortcuts)
            assertEquals(listOf("PWA Docs"), result.missingShortcutLabels)
        } finally {
            db.close()
        }
    }

    @Test
    fun backupSummaryWarningDialogShowsDynamicCountsAndHandlesActions() {
        var cancelled = false
        var continued = false

        composeTestRule.setContent {
            DMRLauncherTheme {
                BackupSummaryWarningDialog(
                    pinnedShortcutCount = 3,
                    widgetCount = 2,
                    showNotificationAccessWarning = false,
                    uiStyle = "Modern",
                    onCancel = { cancelled = true },
                    onContinueBackup = { continued = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("backup_warning_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Back Up Warning").assertIsDisplayed()
        composeTestRule.onNodeWithText("3 shortcuts may need to be re-added after reinstalling.")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("2 widgets must be re-added after reinstalling.")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("backup_warning_row_notifications").assertDoesNotExist()

        composeTestRule.onNodeWithTag("backup_warning_cancel_button").performClick()
        assertTrue(cancelled)

        composeTestRule.onNodeWithTag("backup_warning_continue_button").performClick()
        assertTrue(continued)
    }

    @Test
    fun backupSummaryWarningDialogHidesIrrelevantRows() {
        composeTestRule.setContent {
            DMRLauncherTheme {
                BackupSummaryWarningDialog(
                    pinnedShortcutCount = 0,
                    widgetCount = 1,
                    showNotificationAccessWarning = false,
                    uiStyle = "Modern",
                    onCancel = {},
                    onContinueBackup = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("backup_warning_row_pinned").assertDoesNotExist()
        composeTestRule.onNodeWithTag("backup_warning_row_notifications").assertDoesNotExist()
        composeTestRule.onNodeWithTag("backup_warning_row_widgets").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 widget must be re-added after reinstalling.").assertIsDisplayed()
    }

    @Test
    fun shouldShowBackupWarningReturnsTrueOnlyWhenItemsWouldBeLost() {
        assertFalse(shouldShowBackupWarning(pinnedShortcutCount = 0, widgetCount = 0, showNotificationAccessWarning = false))
        assertTrue(shouldShowBackupWarning(pinnedShortcutCount = 1, widgetCount = 0, showNotificationAccessWarning = false))
        assertTrue(shouldShowBackupWarning(pinnedShortcutCount = 0, widgetCount = 2, showNotificationAccessWarning = false))
        assertTrue(shouldShowBackupWarning(pinnedShortcutCount = 0, widgetCount = 0, showNotificationAccessWarning = true))
    }

    @Test
    fun restoreMissingShortcutsDialogListsLabelsAndHandlesButtons() {
        var dismissed = false
        var manageClicked = false

        composeTestRule.setContent {
            DMRLauncherTheme {
                RestoreMissingShortcutsDialog(
                    missingLabels = listOf("PWA Docs", "Transit Map"),
                    uiStyle = "Modern",
                    onDismiss = { dismissed = true },
                    onOpenPinnedShortcuts = { manageClicked = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("restore_missing_shortcuts_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("• PWA Docs").assertIsDisplayed()
        composeTestRule.onNodeWithText("• Transit Map").assertIsDisplayed()

        composeTestRule.onNodeWithTag("restore_missing_manage_button").performClick()
        assertTrue(manageClicked)

        composeTestRule.onNodeWithTag("restore_missing_ok_button").performClick()
        assertTrue(dismissed)
    }
}
