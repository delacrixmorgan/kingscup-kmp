package com.delacrixmorgan.kingscup.ui.keyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.dp

/**
 * Shows where the keyboard is. A button only gets the focus from a keyboard, so nobody sees this on a touchscreen.
 *
 * Light with dark inside it, so it stands out on every colour. Put it before the button itself.
 */
internal fun Modifier.focusRing(shape: Shape): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    onFocusChanged { isFocused = it.isFocused }.drawWithContent {
        drawContent()
        if (isFocused) {
            val width = RingWidth.toPx()
            drawRing(shape, width, margin = width / 2, Color.White)
            drawRing(shape, width, margin = width * 1.5F, RingDark)
        }
    }
}

private fun DrawScope.drawRing(shape: Shape, width: Float, margin: Float, color: Color) {
    if (size.minDimension <= margin * 2) return
    inset(margin) {
        val outline = shape.createOutline(Size(size.width, size.height), layoutDirection, this)
        drawOutline(outline, color, style = Stroke(width))
    }
}

private val RingWidth = 2.5.dp
private val RingDark = Color(0xFF0F1539)
