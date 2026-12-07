package com.example

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.components.HexagonShape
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
class HexagonIconShapeTest {

    @Test
    fun testGetAdaptiveIconShape_resolvesHexagon() {
        val shape = getAdaptiveIconShape("Hexagon", enableAdaptiveIcons = true)
        assertTrue("Expected HexagonShape instance", shape is HexagonShape)
    }

    @Test
    fun testGetAdaptiveIconShape_caseInsensitive() {
        val shape = getAdaptiveIconShape("hexagon", enableAdaptiveIcons = true)
        assertTrue("Expected HexagonShape instance", shape is HexagonShape)
    }

    @Test
    fun testGetAdaptiveIconShape_whenDisabled_returnsRectangle() {
        val shape = getAdaptiveIconShape("Hexagon", enableAdaptiveIcons = false)
        assertEquals(RectangleShape, shape)
    }

    @Test
    fun testHexagonShape_outlineGeneration() {
        val hexagon = HexagonShape(cornerRadiusPercent = 0.08f)
        val outline = hexagon.createOutline(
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
    fun testHexagonShape_sharpVerticesOutline() {
        val hexagon = HexagonShape(cornerRadiusPercent = 0f)
        val outline = hexagon.createOutline(
            size = Size(120f, 120f),
            layoutDirection = LayoutDirection.Ltr,
            density = Density(1f)
        )

        assertTrue(outline is Outline.Generic)
        val bounds = outline.bounds
        assertEquals(120f, bounds.width, 0.5f)
        assertEquals(120f, bounds.height, 0.5f)
    }

    @Test
    fun testHexagonShape_zeroSize_doesNotThrow() {
        val hexagon = HexagonShape()
        val outline = hexagon.createOutline(
            size = Size.Zero,
            layoutDirection = LayoutDirection.Ltr,
            density = Density(1f)
        )
        assertTrue(outline is Outline.Generic)
    }

    @Test
    fun testHexagonShape_equalityAndHashCode() {
        val shape1 = HexagonShape(0.08f)
        val shape2 = HexagonShape(0.08f)
        val shape3 = HexagonShape(0.12f)

        assertEquals(shape1, shape2)
        assertEquals(shape1.hashCode(), shape2.hashCode())
        assertNotEquals(shape1, shape3)
    }
}
