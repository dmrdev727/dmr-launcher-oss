package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.AppShortcutHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppShortcutHelperTest {

    @Test
    fun testGetDynamicShortcuts_returnsListWithoutCrashing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shortcuts = AppShortcutHelper.getDynamicShortcutsForPackage(context, "com.example", maxCount = 5)
        assertNotNull(shortcuts)
    }

    @Test
    fun testGetAllDynamicShortcuts_returnsListWithoutCrashing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shortcuts = AppShortcutHelper.getAllDynamicShortcuts(context)
        assertNotNull(shortcuts)
    }

    @Test
    fun testClearCache_doesNotCrash() {
        AppShortcutHelper.clearCache()
        assertTrue(true)
    }
}
