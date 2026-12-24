package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

private const val CROWN_WIDTH = 40F
private const val CROWN_HEIGHT = 34F

private val crownPath: Path by lazy {
    PathParser()
        .parsePathString(
            "M5 26L2 6L13 15L20 3L27 15L38 6L35 26Z" +
                "M6.5 29H33.5A1.5 1.5 0 0 1 35 30.5V31.5A1.5 1.5 0 0 1 33.5 33H6.5A1.5 1.5 0 0 1 5 31.5V30.5A1.5 1.5 0 0 1 6.5 29Z"
        )
        .toPath()
}

/** One of the four crowns in the corners. [fill] is null for a King that is still in the deck. */
fun DrawScope.drawCrown(center: Offset, width: Float, degrees: Float, fill: Color?, outline: Color) {
    withTransform({
        translate(center.x, center.y)
        rotate(degrees, pivot = Offset.Zero)
        scale(width / CROWN_WIDTH, width / CROWN_WIDTH, pivot = Offset.Zero)
        translate(-CROWN_WIDTH / 2, -CROWN_HEIGHT / 2)
    }) {
        if (fill != null) drawPath(crownPath, fill)
        drawPath(crownPath, outline, style = Stroke(width = if (fill != null) 1.5F else 2.6F, join = StrokeJoin.Round))
    }
}
