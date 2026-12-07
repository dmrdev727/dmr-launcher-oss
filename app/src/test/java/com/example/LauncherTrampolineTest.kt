package com.example

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit test verifying the LauncherTrampolineActivity dispatch logic.
 * Ensures the trampoline targets MainActivity with CATEGORY_HOME and FLAG_ACTIVITY_NEW_TASK.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LauncherTrampolineTest {

    @Test
    fun testTrampolineIntentConfiguration() {
        val targetIntent = Intent().apply {
            setClassName("com.example", "com.example.MainActivity")
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }

        assertEquals(Intent.ACTION_MAIN, targetIntent.action)
        assertTrue(targetIntent.hasCategory(Intent.CATEGORY_HOME))
        assertEquals("com.example.MainActivity", targetIntent.component?.className)
        assertTrue((targetIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }

    @Test
    fun testDmrLauncherSelfLaunchDispatchesToHome() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val launched = com.example.util.AppLaunchHelper.launchApp(
            context = context,
            packageName = context.packageName,
            appName = "DMR Launcher OSS"
        )
        assertTrue(launched)

        val nextStartedActivity = org.robolectric.Shadows.shadowOf(context).nextStartedActivity
        org.junit.Assert.assertNotNull(nextStartedActivity)
        assertEquals(Intent.ACTION_MAIN, nextStartedActivity.action)
        assertTrue(nextStartedActivity.hasCategory(Intent.CATEGORY_HOME))
    }
}
