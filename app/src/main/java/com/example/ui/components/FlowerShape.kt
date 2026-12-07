package com.example.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.cos
import kotlin.math.sin

/**
 * 6-petaled flower / daisy blossom shape matching a classic radial blossom illustration.
 * Features 6 bulbous, circular rounded petals with smoothly rounded valleys between petals
 * and C1-continuous cubic Bézier transitions.
 *
 * @param valleyDepthPercent Ratio of petal valley depth (default 0.26f for gentle, soft rounded nooks).
 */
@Immutable
class FlowerShape(
    val valleyDepthPercent: Float = 0.26f
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            return Outline.Generic(Path())
        }

        val cx = w / 2f
        val cy = h / 2f
        val rOut = minOf(w, h) / 2f
        val clampedDepth = valleyDepthPercent.coerceIn(0.12f, 0.40f)
        val rIn = rOut * (1f - clampedDepth)

        val petalCount = 6
        val nodeCount = petalCount * 2 // 6 peaks + 6 valleys = 12 nodes
        val path = Path()

        // 0 -> Top petal peak (-PI/2), moving clockwise in steps of 30 degrees (PI / 6)
        val baseAngle = -Math.PI / 2.0
        val step = (2.0 * Math.PI) / nodeCount

        val pointsX = FloatArray(nodeCount)
        val pointsY = FloatArray(nodeCount)
        val tanOutX = FloatArray(nodeCount)
        val tanOutY = FloatArray(nodeCount)
        val tanInX = FloatArray(nodeCount)
        val tanInY = FloatArray(nodeCount)

        for (i in 0 until nodeCount) {
            val angle = baseAngle + i * step
            val isPeak = (i % 2 == 0)
            val r = if (isPeak) rOut else rIn

            pointsX[i] = (cx + r * cos(angle)).toFloat()
            pointsY[i] = (cy + r * sin(angle)).toFloat()

            // Clockwise perpendicular tangent direction: (-sin(angle), cos(angle))
            val dirX = -sin(angle)
            val dirY = cos(angle)

            // Generous tangent lengths at both peaks and valleys create soft, circular petals
            // and round out the corners between each petal of the flower.
            val tanLength = if (isPeak) rOut * 0.36f else rIn * 0.28f

            tanOutX[i] = (dirX * tanLength).toFloat()
            tanOutY[i] = (dirY * tanLength).toFloat()
            tanInX[i] = (dirX * tanLength).toFloat()
            tanInY[i] = (dirY * tanLength).toFloat()
        }

        path.moveTo(pointsX[0], pointsY[0])

        for (i in 0 until nodeCount) {
            val nextIdx = (i + 1) % nodeCount
            val c1X = pointsX[i] + tanOutX[i]
            val c1Y = pointsY[i] + tanOutY[i]
            val c2X = pointsX[nextIdx] - tanInX[nextIdx]
            val c2Y = pointsY[nextIdx] - tanInY[nextIdx]

            path.cubicTo(c1X, c1Y, c2X, c2Y, pointsX[nextIdx], pointsY[nextIdx])
        }

        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FlowerShape) return false
        return valleyDepthPercent == other.valleyDepthPercent
    }

    override fun hashCode(): Int {
        return valleyDepthPercent.hashCode()
    }
}
