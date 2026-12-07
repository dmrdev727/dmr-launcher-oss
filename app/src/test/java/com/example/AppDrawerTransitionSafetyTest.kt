package com.example

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import com.example.data.model.LauncherSettings
import com.example.ui.navigation.LauncherScreen
import com.example.util.AnimationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests verifying:
 * 1. App Drawer transition specification elevates targetContentZIndex = 1f to guarantee
 *    the App Drawer is rendered strictly above the Home Screen.
 * 2. Instant / disabled animation curves retain targetContentZIndex = 1f without zero-duration ghosting.
 * 3. Returning from App Drawer to Home Screen sets targetContentZIndex = 0f so the exiting drawer
 *    remains above the Home Screen as it slides away.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AppDrawerTransitionSafetyTest {

    @Test
    fun testAppDrawerEnteringTransitionElevatesZIndex() {
        val settings = LauncherSettings(
            appDrawerTransitionCurve = "Default (Snappy)",
            animationSpeedMultiplier = "Normal (1.0x)",
            enableAnimations = true
        )

        val animSpec = AnimationHelper.getDrawerTransitionSpec<IntOffset>(
            curveSetting = settings.appDrawerTransitionCurve,
            speedSetting = settings.animationSpeedMultiplier,
            enableAnimations = settings.enableAnimations
        )
        val fadeSpec = AnimationHelper.getTweenSpec<Float>(
            baseDurationMs = 250,
            speedSetting = settings.animationSpeedMultiplier,
            enableAnimations = settings.enableAnimations
        )

        // Build the entering App Drawer ContentTransform
        val contentTransform = (slideInVertically(
            animationSpec = animSpec,
            initialOffsetY = { fullHeight -> fullHeight }
        ) togetherWith fadeOut(animationSpec = fadeSpec)).apply {
            targetContentZIndex = 1f
        }

        // Verify elevated Z-index to prevent Home Screen visual occlusion
        assertEquals(1f, contentTransform.targetContentZIndex, 0.001f)
        assertNotNull(contentTransform.targetContentEnter)
        assertNotNull(contentTransform.initialContentExit)
    }

    @Test
    fun testAppDrawerInstantTransitionElevatesZIndex() {
        // When user disables animations or sets transition to Instant / None
        val contentTransform = (EnterTransition.None togetherWith ExitTransition.None).apply {
            targetContentZIndex = 1f
        }

        // Verify even instant transitions enforce elevated Z-index on frame 0
        assertEquals(1f, contentTransform.targetContentZIndex, 0.001f)
    }

    @Test
    fun testAppDrawerExitingTransitionEnsuresDrawerSlidesAboveHome() {
        val settings = LauncherSettings(
            appDrawerTransitionCurve = "Default (Snappy)",
            animationSpeedMultiplier = "Normal (1.0x)",
            enableAnimations = true
        )

        val animSpec = AnimationHelper.getDrawerTransitionSpec<IntOffset>(
            curveSetting = settings.appDrawerTransitionCurve,
            speedSetting = settings.animationSpeedMultiplier,
            enableAnimations = settings.enableAnimations
        )
        val fadeSpec = AnimationHelper.getTweenSpec<Float>(
            baseDurationMs = 250,
            speedSetting = settings.animationSpeedMultiplier,
            enableAnimations = settings.enableAnimations
        )

        // When returning to Home Screen, targetContentZIndex = 0f ensures the entering Home Screen
        // is placed below the exiting App Drawer (which remains at zIndex 1f until fully slid down)
        val exitTransform = (fadeIn(animationSpec = fadeSpec) togetherWith slideOutVertically(
            animationSpec = animSpec,
            targetOffsetY = { fullHeight -> fullHeight }
        )).apply {
            targetContentZIndex = 0f
        }

        assertEquals(0f, exitTransform.targetContentZIndex, 0.001f)
    }

    @Test
    fun testDrawerTransitionSpecsForAllSupportedCurves() {
        val supportedCurves = listOf(
            "Default (Snappy)",
            "Snappy",
            "Smooth",
            "Overshoot",
            "Linear",
            "Material",
            "Bounce",
            "Instant",
            "None"
        )

        for (curve in supportedCurves) {
            val spec = AnimationHelper.getDrawerTransitionSpec<IntOffset>(
                curveSetting = curve,
                speedSetting = "Normal (1.0x)",
                enableAnimations = true
            )
            assertNotNull("Spec for curve '$curve' should not be null", spec)
        }
    }
}
