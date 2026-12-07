package com.example

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.components.FlowerShape
import com.example.ui.components.getAdaptiveIconShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FlowerIconShapeTest {

    @Test
    fun testGetAdaptiveIconShape_resolvesFlower() {
        val shape = getAdaptiveIconShape("Flower", enableAdaptiveIcons = true)
        assertTrue("Expected FlowerShape instance", shape is FlowerShape)
    }

    @Test
    fun testGetAdaptiveIconShape_resolvesPetal() {
        val shape = getAdaptiveIconShape("Petal", enableAdaptiveIcons = true)
        assertTrue("Expected FlowerShape instance", shape is FlowerShape)
    }

    @Test
    fun testGetAdaptiveIconShape_caseInsensitive() {
        val shape = getAdaptiveIconShape("flower", enableAdaptiveIcons = true)
        assertTrue("Expected FlowerShape instance", shape is FlowerShape)
    }

    @Test
    fun testGetAdaptiveIconShape_whenDisabled_returnsRectangle() {
        val shape = getAdaptiveIconShape("Flower", enableAdaptiveIcons = false)
        assertEquals(RectangleShape, shape)
    }

    @Test
    fun testFlowerShape_outlineGeneration() {
        val flower = FlowerShape(valleyDepthPercent = 0.26f)
        val outline = flower.createOutline(
            size = Size(100f, 100f),
            layoutDirection = LayoutDirection.Ltr,
            density = Density(1f)
        )

        assertTrue(outline is Outline.Generic)
        val bounds = outline.bounds
        assertNotNull(bounds)
        assertTrue(bounds.width > 0f)
        assertTrue(bounds.height > 0f)
    }

    @Test
    fun testFlowerShape_zeroSize_doesNotThrow() {
        val flower = FlowerShape()
        val outline = flower.createOutline(
            size = Size.Zero,
            layoutDirection = LayoutDirection.Ltr,
            density = Density(1f)
        )
        assertTrue(outline is Outline.Generic)
    }

    @Test
    fun testFlowerShape_equalityAndHashCode() {
        val shape1 = FlowerShape(0.26f)
        val shape2 = FlowerShape(0.26f)
        val shape3 = FlowerShape(0.15f)

        assertEquals(shape1, shape2)
        assertEquals(shape1.hashCode(), shape2.hashCode())
        assertNotEquals(shape1, shape3)
    }
}
