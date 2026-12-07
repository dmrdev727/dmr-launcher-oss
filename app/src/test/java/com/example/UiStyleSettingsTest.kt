package com.example

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import com.example.data.model.LauncherSettings
import com.example.ui.theme.LauncherUiShapes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStyleSettingsTest {

    @Test
    fun testLauncherSettings_defaultUiStyleIsRounded() {
        val settings = LauncherSettings()
        assertEquals(LauncherUiShapes.STYLE_ROUNDED, settings.uiStyle)
    }

    @Test
    fun testLauncherSettings_customUiStyleCopy() {
        val original = LauncherSettings()
        val updated = original.copy(uiStyle = LauncherUiShapes.STYLE_HEXAGONAL)
        assertEquals(LauncherUiShapes.STYLE_HEXAGONAL, updated.uiStyle)
    }

    @Test
    fun testLauncherUiShapes_allSupportedStylesList() {
        val styles = LauncherUiShapes.ALL_STYLES
        assertEquals(5, styles.size)
        assertTrue(styles.contains(LauncherUiShapes.STYLE_ROUNDED))
        assertTrue(styles.contains(LauncherUiShapes.STYLE_SLIGHTLY_ROUNDED))
        assertTrue(styles.contains(LauncherUiShapes.STYLE_SQUARE))
        assertTrue(styles.contains(LauncherUiShapes.STYLE_HEXAGONAL))
        assertTrue(styles.contains(LauncherUiShapes.STYLE_PETAL))
    }

    @Test
    fun testLauncherUiShapes_normalization() {
        assertEquals(LauncherUiShapes.STYLE_ROUNDED, LauncherUiShapes.normalizeStyle("Rounded"))
        assertEquals(LauncherUiShapes.STYLE_ROUNDED, LauncherUiShapes.normalizeStyle("ROUNDED"))
        assertEquals(LauncherUiShapes.STYLE_ROUNDED, LauncherUiShapes.normalizeStyle(null))
        assertEquals(LauncherUiShapes.STYLE_ROUNDED, LauncherUiShapes.normalizeStyle(""))

        assertEquals(LauncherUiShapes.STYLE_SLIGHTLY_ROUNDED, LauncherUiShapes.normalizeStyle("Slightly Rounded"))
        assertEquals(LauncherUiShapes.STYLE_SLIGHTLY_ROUNDED, LauncherUiShapes.normalizeStyle("slightly_rounded"))
        assertEquals(LauncherUiShapes.STYLE_SLIGHTLY_ROUNDED, LauncherUiShapes.normalizeStyle("subtle"))

        assertEquals(LauncherUiShapes.STYLE_SQUARE, LauncherUiShapes.normalizeStyle("Square"))
        assertEquals(LauncherUiShapes.STYLE_SQUARE, LauncherUiShapes.normalizeStyle("sharp"))
        assertEquals(LauncherUiShapes.STYLE_SQUARE, LauncherUiShapes.normalizeStyle("flat"))

        assertEquals(LauncherUiShapes.STYLE_HEXAGONAL, LauncherUiShapes.normalizeStyle("Hexagonal"))
        assertEquals(LauncherUiShapes.STYLE_HEXAGONAL, LauncherUiShapes.normalizeStyle("hexagon"))
        assertEquals(LauncherUiShapes.STYLE_HEXAGONAL, LauncherUiShapes.normalizeStyle("chamfered"))
        assertEquals(LauncherUiShapes.STYLE_HEXAGONAL, LauncherUiShapes.normalizeStyle("cut"))

        assertEquals(LauncherUiShapes.STYLE_PETAL, LauncherUiShapes.normalizeStyle("Petal"))
        assertEquals(LauncherUiShapes.STYLE_PETAL, LauncherUiShapes.normalizeStyle("petal"))
        assertEquals(LauncherUiShapes.STYLE_PETAL, LauncherUiShapes.normalizeStyle("flower"))
        assertEquals(LauncherUiShapes.STYLE_PETAL, LauncherUiShapes.normalizeStyle("floral"))
    }

    @Test
    fun testLauncherUiShapes_shapeResolversReturnNonNull() {
        LauncherUiShapes.ALL_STYLES.forEach { style ->
            val container = LauncherUiShapes.getContainerShape(style)
            val pill = LauncherUiShapes.getPillShape(style)
            val item = LauncherUiShapes.getItemShape(style)
            val dialog = LauncherUiShapes.getDialogShape(style)
            val widget = LauncherUiShapes.getWidgetShape(style)

            assertNotNull(container)
            assertNotNull(pill)
            assertNotNull(item)
            assertNotNull(dialog)
            assertNotNull(widget)
        }
    }

    @Test
    fun testLauncherUiShapes_squareProducesRectangleShape() {
        assertEquals(RectangleShape, LauncherUiShapes.getContainerShape(LauncherUiShapes.STYLE_SQUARE))
        assertEquals(RectangleShape, LauncherUiShapes.getPillShape(LauncherUiShapes.STYLE_SQUARE))
        assertEquals(RectangleShape, LauncherUiShapes.getItemShape(LauncherUiShapes.STYLE_SQUARE))
        assertEquals(RectangleShape, LauncherUiShapes.getDialogShape(LauncherUiShapes.STYLE_SQUARE))
        assertEquals(RectangleShape, LauncherUiShapes.getWidgetShape(LauncherUiShapes.STYLE_SQUARE))
    }

    @Test
    fun testLauncherUiShapes_hexagonalProducesCutCornerShape() {
        assertTrue(LauncherUiShapes.getContainerShape(LauncherUiShapes.STYLE_HEXAGONAL) is CutCornerShape)
        assertTrue(LauncherUiShapes.getPillShape(LauncherUiShapes.STYLE_HEXAGONAL) is CutCornerShape)
        assertTrue(LauncherUiShapes.getItemShape(LauncherUiShapes.STYLE_HEXAGONAL) is CutCornerShape)
        assertTrue(LauncherUiShapes.getDialogShape(LauncherUiShapes.STYLE_HEXAGONAL) is CutCornerShape)
        assertTrue(LauncherUiShapes.getWidgetShape(LauncherUiShapes.STYLE_HEXAGONAL) is CutCornerShape)
    }

    @Test
    fun testLauncherUiShapes_roundedProducesRoundedCornerShape() {
        assertTrue(LauncherUiShapes.getContainerShape(LauncherUiShapes.STYLE_ROUNDED) is RoundedCornerShape)
        assertTrue(LauncherUiShapes.getPillShape(LauncherUiShapes.STYLE_ROUNDED) is RoundedCornerShape)
        assertTrue(LauncherUiShapes.getItemShape(LauncherUiShapes.STYLE_ROUNDED) is RoundedCornerShape)
        assertTrue(LauncherUiShapes.getDialogShape(LauncherUiShapes.STYLE_ROUNDED) is RoundedCornerShape)
        assertTrue(LauncherUiShapes.getWidgetShape(LauncherUiShapes.STYLE_ROUNDED) is RoundedCornerShape)
    }

    @Test
    fun testLauncherUiShapes_descriptionsAvailableForAllStyles() {
        LauncherUiShapes.ALL_STYLES.forEach { style ->
            val description = LauncherUiShapes.getDescriptionForStyle(style)
            assertTrue(description.isNotBlank())
        }
    }
}
