package com.example

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.example.data.database.DmrDatabase
import com.example.data.manager.CategoryManager
import com.example.data.manager.DockManager
import com.example.data.model.AppCategoryEntity
import com.example.data.model.DockSlotContent
import com.example.data.model.DockSlotEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.PinnedShortcutEntity
import com.example.data.repository.LauncherRepository
import com.example.ui.screens.CategoriesScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Unit and Compose UI tests verifying:
 * 1. Renaming the Uncategorised App Drawer tab updates LauncherSettings, CategoryManager, and CategoriesScreen.
 * 2. Visual deterrent (icon desaturation) launch counters are completely isolated between
 *    host applications and pinned shortcuts/PWAs.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UncategorisedRenameAndDeterrentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var app: Application
    private lateinit var database: DmrDatabase
    private lateinit var repository: LauncherRepository
    private lateinit var dockManager: DockManager
    private lateinit var categoryManager: CategoryManager

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        app = RuntimeEnvironment.getApplication()
        database = androidx.room3.Room.inMemoryDatabaseBuilder<DmrDatabase>(app)
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .build()

        repository = LauncherRepository(app, database.dmrDao())
        dockManager = DockManager(repository)
        categoryManager = CategoryManager(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        database.close()
    }

    @Test
    fun testRenameUncategorisedCategoryUpdatesSettingsAndFlow() = runBlocking {
        // Initial state: Uncategorised default name
        val initialSettings = repository.loadSettings()
        assertEquals("Uncategorised", initialSettings.uncategorisedCategoryName)

        // Rename via CategoryManager
        categoryManager.renameCategory(CategoryManager.UNCATEGORISED_CATEGORY_ID, "General")

        val updatedSettings = repository.loadSettings()
        assertEquals("General", updatedSettings.uncategorisedCategoryName)

        // Blank input should fall back to default "Uncategorised"
        categoryManager.renameCategory(CategoryManager.UNCATEGORISED_CATEGORY_ID, "   ")
        val fallbackSettings = repository.loadSettings()
        assertEquals("Uncategorised", fallbackSettings.uncategorisedCategoryName)
    }

    @Test
    fun testVisualDeterrentIsolationBetweenHostAppAndPinnedShortcut() = runBlocking {
        val hostPackage = "com.android.chrome"
        val pinnedKey = "pinned_1"

        // 1. Initially neither is desaturated
        assertFalse(repository.isItemDesaturated(hostPackage))
        assertFalse(repository.isItemDesaturated(pinnedKey))

        // 2. Trigger deterrent on the host app (two launches within 10 minutes)
        repository.recordAndCheckLaunch(hostPackage)
        repository.recordAndCheckLaunch(hostPackage)

        // Host app is now desaturated
        assertTrue(repository.isItemDesaturated(hostPackage))
        // Pinned shortcut MUST NOT be desaturated
        assertFalse(repository.isItemDesaturated(pinnedKey))

        // 3. Resolve dock slots with desatKeys containing only the host app
        val desatKeys = setOf(hostPackage)
        val pinnedEntity = PinnedShortcutEntity(
            id = 1L,
            shortcutId = "shortcut_news",
            packageName = hostPackage,
            label = "News",
            appName = "Google Chrome"
        )
        val dockSlot = DockSlotEntity(slotIndex = 0, itemType = "PINNED_SHORTCUT", targetId = "1")

        val resolved = dockManager.resolveDockSlots(
            slots = listOf(dockSlot),
            apps = emptyList(),
            webShortcuts = emptyList(),
            folders = emptyList(),
            folderItems = emptyList(),
            settings = LauncherSettings(dockRowCount = 1, dockSlotCount = 1),
            desatKeys = desatKeys,
            pinnedShortcuts = listOf(pinnedEntity)
        )

        assertEquals(1, resolved.size)
        val slot = resolved[0]
        assertTrue(slot is DockSlotContent.SingleShortcut)
        val shortcut = (slot as DockSlotContent.SingleShortcut).shortcut
        assertTrue(shortcut is LauncherShortcut.Pinned)
        val pinnedShortcut = shortcut as LauncherShortcut.Pinned

        // Crucial Assertion: Pinned shortcut must NOT be desaturated even though host is
        assertFalse(pinnedShortcut.isDesaturated)

        // 4. Trigger deterrent specifically on the pinned shortcut
        repository.recordAndCheckLaunch(pinnedKey)
        repository.recordAndCheckLaunch(pinnedKey)
        assertTrue(repository.isItemDesaturated(pinnedKey))

        // When pinnedKey is in desatKeys, the pinned shortcut is desaturated
        val desatKeysWithPinned = setOf(hostPackage, pinnedKey)
        val resolvedWithPinnedDesat = dockManager.resolveDockSlots(
            slots = listOf(dockSlot),
            apps = emptyList(),
            webShortcuts = emptyList(),
            folders = emptyList(),
            folderItems = emptyList(),
            settings = LauncherSettings(dockRowCount = 1, dockSlotCount = 1),
            desatKeys = desatKeysWithPinned,
            pinnedShortcuts = listOf(pinnedEntity)
        )
        val slot2 = resolvedWithPinnedDesat[0] as DockSlotContent.SingleShortcut
        assertTrue((slot2.shortcut as LauncherShortcut.Pinned).isDesaturated)
    }

    @Test
    fun testPinnedShortcutLaunchDoesNotTriggerHostAppDeterrent() = runBlocking {
        val hostPackage = "com.android.chrome"
        val pinnedKey1 = "pinned_1"
        val pinnedKey2 = "pinned_2"

        // Launch pinnedKey1 twice
        repository.recordAndCheckLaunch(pinnedKey1)
        repository.recordAndCheckLaunch(pinnedKey1)

        // pinnedKey1 must be desaturated
        assertTrue(repository.isItemDesaturated(pinnedKey1))

        // Host package must NOT be desaturated
        assertFalse(repository.isItemDesaturated(hostPackage))

        // Another pinned shortcut from the same host package must NOT be desaturated
        assertFalse(repository.isItemDesaturated(pinnedKey2))
    }

    @Test
    fun testDockAppSlotDynamicallyBindsToDesatKeys() = runBlocking {
        val appPackage = "com.test.browser"
        val appShortcut = LauncherShortcut.App(
            id = appPackage,
            label = "Browser",
            packageName = appPackage,
            className = "com.test.browser.MainActivity",
            isDesaturated = false // Initially false in in-memory list
        )
        val dockSlot = DockSlotEntity(slotIndex = 0, itemType = "APP", targetId = appPackage)

        // 1. Resolve when app is NOT in desatKeys
        val resolvedInitial = dockManager.resolveDockSlots(
            slots = listOf(dockSlot),
            apps = listOf(appShortcut),
            webShortcuts = emptyList(),
            folders = emptyList(),
            folderItems = emptyList(),
            settings = LauncherSettings(dockRowCount = 1, dockSlotCount = 1),
            desatKeys = emptySet()
        )
        val slotInitial = resolvedInitial[0] as DockSlotContent.SingleShortcut
        val resolvedAppInitial = slotInitial.shortcut as LauncherShortcut.App
        assertFalse(resolvedAppInitial.isDesaturated)

        // 2. Resolve when app IS in desatKeys (real-time update without recreating apps list)
        val resolvedDesat = dockManager.resolveDockSlots(
            slots = listOf(dockSlot),
            apps = listOf(appShortcut),
            webShortcuts = emptyList(),
            folders = emptyList(),
            folderItems = emptyList(),
            settings = LauncherSettings(dockRowCount = 1, dockSlotCount = 1),
            desatKeys = setOf(appPackage)
        )
        val slotDesat = resolvedDesat[0] as DockSlotContent.SingleShortcut
        val resolvedAppDesat = slotDesat.shortcut as LauncherShortcut.App
        // Must dynamically reflect desatKeys!
        assertTrue(resolvedAppDesat.isDesaturated)
    }

    @Test
    fun testDockFolderAppDynamicallyBindsToDesatKeys() = runBlocking {
        val appPackage = "com.test.social"
        val appShortcut = LauncherShortcut.App(
            id = appPackage,
            label = "Social",
            packageName = appPackage,
            className = "com.test.social.MainActivity",
            isDesaturated = false
        )
        val folder = com.example.data.model.FolderEntity(id = 10L, name = "Social Hub")
        val folderItem = com.example.data.model.FolderItemEntity(folderId = 10L, itemType = "APP", targetId = appPackage, displayOrder = 0)
        val dockSlot = DockSlotEntity(slotIndex = 0, itemType = "FOLDER", targetId = "10")

        val resolvedDesat = dockManager.resolveDockSlots(
            slots = listOf(dockSlot),
            apps = listOf(appShortcut),
            webShortcuts = emptyList(),
            folders = listOf(folder),
            folderItems = listOf(folderItem),
            settings = LauncherSettings(dockRowCount = 1, dockSlotCount = 1),
            desatKeys = setOf(appPackage)
        )
        val folderSlot = resolvedDesat[0] as DockSlotContent.Folder
        assertEquals(1, folderSlot.items.size)
        val itemInFolder = folderSlot.items[0]
        assertTrue(itemInFolder.isDesaturated)
    }

    @Test
    fun testResolveDisplayNameHandlesRenamedUncategorisedAndFallback() {
        val defaultEntity = AppCategoryEntity(
            id = CategoryManager.UNCATEGORISED_CATEGORY_ID,
            name = CategoryManager.UNCATEGORISED_CATEGORY_NAME,
            displayOrder = 0
        )
        assertEquals(
            "Uncategorised",
            CategoryManager.resolveDisplayName(defaultEntity, LauncherSettings(), "Uncategorised")
        )
        assertEquals(
            "Inbox",
            CategoryManager.resolveDisplayName(
                defaultEntity,
                LauncherSettings(uncategorisedCategoryName = "Inbox"),
                "Uncategorised"
            )
        )
        val renamedEntity = defaultEntity.copy(name = "General")
        assertEquals(
            "General",
            CategoryManager.resolveDisplayName(renamedEntity, LauncherSettings(), "Uncategorised")
        )
        val userCategory = AppCategoryEntity(id = 42L, name = "Work", displayOrder = 1)
        assertEquals(
            "Work",
            CategoryManager.resolveDisplayName(userCategory, LauncherSettings(uncategorisedCategoryName = "General"), "Uncategorised")
        )
    }

    @Test
    fun testCategoriesScreenDisplaysRenamedUncategorisedAndPreFillsRenameDialog() {
        val renamedUncategorised = AppCategoryEntity(
            id = CategoryManager.UNCATEGORISED_CATEGORY_ID,
            name = "General",
            displayOrder = 0
        )
        val workCategory = AppCategoryEntity(
            id = 2L,
            name = "Work",
            displayOrder = 1
        )
        var renamedId: Long? = null
        var renamedValue: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                CategoriesScreen(
                    categories = listOf(renamedUncategorised, workCategory),
                    settings = LauncherSettings(uncategorisedCategoryName = "General"),
                    onAddCategory = {},
                    onDeleteCategory = {},
                    onRenameCategory = { id, newName ->
                        renamedId = id
                        renamedValue = newName
                    },
                    onBackClick = {}
                )
            }
        }

        // Current Categories list renders custom name instead of default "Uncategorised"
        composeTestRule.onNodeWithText("General").assertIsDisplayed()
        composeTestRule.onNodeWithText("Uncategorised").assertDoesNotExist()

        // Rename dialog pre-populates with custom name and submits edited value
        composeTestRule.onNodeWithTag("rename_category_uncategorised_button").performClick()
        composeTestRule.onNodeWithTag("rename_category_input")
            .assertIsDisplayed()
            .assertTextContains("General")
        composeTestRule.onNodeWithTag("rename_category_input").performTextReplacement("Inbox")
        composeTestRule.onNodeWithTag("save_category_rename_button").performClick()

        assertEquals(CategoryManager.UNCATEGORISED_CATEGORY_ID, renamedId)
        assertEquals("Inbox", renamedValue)
    }

    @Test
    fun testCustomCategoryNamedUncategorisedKeepsAssignAndDeleteControls() {
        val customNamedCategory = AppCategoryEntity(
            id = 7L,
            name = "Uncategorised",
            displayOrder = 1
        )
        var deletedId: Long? = null

        composeTestRule.setContent {
            MaterialTheme {
                CategoriesScreen(
                    categories = listOf(
                        AppCategoryEntity(
                            id = CategoryManager.UNCATEGORISED_CATEGORY_ID,
                            name = "General",
                            displayOrder = 0
                        ),
                        customNamedCategory
                    ),
                    settings = LauncherSettings(uncategorisedCategoryName = "General"),
                    onAddCategory = {},
                    onDeleteCategory = { id -> deletedId = id },
                    onBackClick = {}
                )
            }
        }

        composeTestRule.onNodeWithText("General").assertIsDisplayed()
        composeTestRule.onNodeWithText("Uncategorised").assertIsDisplayed()
        composeTestRule.onNodeWithText("Assign").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Delete Category").performClick()
        assertEquals(7L, deletedId)
    }
}
