package com.example.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.hypot

/**
 * Symmetrical 6-sided regular vertical hexagon shape with gentle corner fillets.
 * Designed for adaptive app icons, shortcut tiles, and launcher icon badges.
 *
 * @param cornerRadiusPercent Ratio of the icon bounding box to curve each of the 6 vertices.
 * Default is 0.08f (subtle rounded corners). Set to 0f for sharp vertices.
 */
@Immutable
class HexagonShape(
    val cornerRadiusPercent: Float = 0.08f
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

        // 6 polygon vertices (Pointy-top orientation, symmetrical across X and Y axes)
        val vertices = arrayOf(
            0.5f * w to 0f,
            w to 0.25f * h,
            w to 0.75f * h,
            0.5f * w to h,
            0f to 0.75f * h,
            0f to 0.25f * h
        )

        val path = Path()
        val r = (minOf(w, h) * cornerRadiusPercent).coerceAtLeast(0f)

        if (r <= 0.001f) {
            path.moveTo(vertices[0].first, vertices[0].second)
            for (i in 1..5) {
                path.lineTo(vertices[i].first, vertices[i].second)
            }
            path.close()
        } else {
            val numVertices = vertices.size
            for (i in 0 until numVertices) {
                val curr = vertices[i]
                val prev = vertices[(i + numVertices - 1) % numVertices]
                val next = vertices[(i + 1) % numVertices]

                val dPrevX = prev.first - curr.first
                val dPrevY = prev.second - curr.second
                val lenPrev = hypot(dPrevX.toDouble(), dPrevY.toDouble()).toFloat().coerceAtLeast(0.0001f)
                val inX = curr.first + (dPrevX / lenPrev) * minOf(r, lenPrev / 2f)
                val inY = curr.second + (dPrevY / lenPrev) * minOf(r, lenPrev / 2f)

                val dNextX = next.first - curr.first
                val dNextY = next.second - curr.second
                val lenNext = hypot(dNextX.toDouble(), dNextY.toDouble()).toFloat().coerceAtLeast(0.0001f)
                val outX = curr.first + (dNextX / lenNext) * minOf(r, lenNext / 2f)
                val outY = curr.second + (dNextY / lenNext) * minOf(r, lenNext / 2f)

                if (i == 0) {
                    path.moveTo(outX, outY)
                } else {
                    path.lineTo(inX, inY)
                    path.quadraticTo(curr.first, curr.second, outX, outY)
                }
            }

            // Connect last edge back to vertex 0 and round vertex 0
            val curr0 = vertices[0]
            val prev0 = vertices[5]
            val dPrevX0 = prev0.first - curr0.first
            val dPrevY0 = prev0.second - curr0.second
            val lenPrev0 = hypot(dPrevX0.toDouble(), dPrevY0.toDouble()).toFloat().coerceAtLeast(0.0001f)
            val inX0 = curr0.first + (dPrevX0 / lenPrev0) * minOf(r, lenPrev0 / 2f)
            val inY0 = curr0.second + (dPrevY0 / lenPrev0) * minOf(r, lenPrev0 / 2f)

            path.lineTo(inX0, inY0)

            val next0 = vertices[1]
            val dNextX0 = next0.first - curr0.first
            val dNextY0 = next0.second - curr0.second
            val lenNext0 = hypot(dNextX0.toDouble(), dNextY0.toDouble()).toFloat().coerceAtLeast(0.0001f)
            val outX0 = curr0.first + (dNextX0 / lenNext0) * minOf(r, lenNext0 / 2f)
            val outY0 = curr0.second + (dNextY0 / lenNext0) * minOf(r, lenNext0 / 2f)

            path.quadraticTo(curr0.first, curr0.second, outX0, outY0)
            path.close()
        }

        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HexagonShape) return false
        return cornerRadiusPercent == other.cornerRadiusPercent
    }

    override fun hashCode(): Int {
        return cornerRadiusPercent.hashCode()
    }
}
