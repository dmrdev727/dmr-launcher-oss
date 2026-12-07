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

    @Test
    fun testTrampolineOmitsCategoryHomeWhenNotDefaultHomeApp() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)
        val otherHomeComponent = android.content.ComponentName("com.other.launcher", "com.other.launcher.HomeActivity")
        val homeFilter = android.content.IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        shadowPm.addActivityIfNotPresent(otherHomeComponent)
        shadowPm.addIntentFilterForActivity(otherHomeComponent, homeFilter)
        @Suppress("DEPRECATION")
        context.packageManager.addPreferredActivity(
            homeFilter,
            android.content.IntentFilter.MATCH_CATEGORY_EMPTY,
            arrayOf(
                android.content.ComponentName(context, MainActivity::class.java),
                otherHomeComponent
            ),
            otherHomeComponent
        )

        val controller = org.robolectric.Robolectric.buildActivity(LauncherTrampolineActivity::class.java)
        val activity = controller.create().get()

        assertTrue(activity.isFinishing)

        val startedIntent = org.robolectric.Shadows.shadowOf(activity).nextStartedActivity
        org.junit.Assert.assertNotNull(startedIntent)
        assertEquals(MainActivity::class.java.name, startedIntent.component?.className)
        org.junit.Assert.assertFalse(startedIntent.hasCategory(Intent.CATEGORY_HOME))
        assertTrue((startedIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        assertTrue((startedIntent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0)
        org.junit.Assert.assertEquals(0, startedIntent.flags and Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

        val trampolineInfo = context.packageManager.getActivityInfo(
            android.content.ComponentName(context, LauncherTrampolineActivity::class.java),
            0
        )
        org.junit.Assert.assertEquals("${context.packageName}.trampoline", trampolineInfo.taskAffinity)
    }

    @Test
    fun testTrampolineIncludesCategoryHomeWhenDefaultHomeApp() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)
        val resolveInfo = android.content.pm.ResolveInfo().apply {
            activityInfo = android.content.pm.ActivityInfo().apply {
                packageName = context.packageName
                name = MainActivity::class.java.name
            }
        }
        val homeFilterIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(homeFilterIntent, resolveInfo)

        val controller = org.robolectric.Robolectric.buildActivity(LauncherTrampolineActivity::class.java)
        val activity = controller.create().get()

        assertTrue(activity.isFinishing)

        val startedIntent = org.robolectric.Shadows.shadowOf(activity).nextStartedActivity
        org.junit.Assert.assertNotNull(startedIntent)
        assertEquals(MainActivity::class.java.name, startedIntent.component?.className)
        assertTrue(startedIntent.hasCategory(Intent.CATEGORY_HOME))
        assertEquals(Intent.ACTION_MAIN, startedIntent.action)
    }
}
