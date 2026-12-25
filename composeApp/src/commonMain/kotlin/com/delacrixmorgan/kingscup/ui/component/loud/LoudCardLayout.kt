package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.min

/** The side of the screen a card is read from, which is the side it was pulled from. */
enum class CardFacing(val degrees: Float) {
    Bottom(0F),
    Left(90F),
    Top(180F),
    Right(-90F);

    val isSideways: Boolean get() = this == Left || this == Right
}

/** The parts of the screen with a camera or system buttons, from the sides of the screen. */
@Immutable
data class ScreenInsets(val left: Dp = 0.dp, val top: Dp = 0.dp, val right: Dp = 0.dp, val bottom: Dp = 0.dp) {
    /** At the left hand of whoever reads the card. */
    fun leftOf(facing: CardFacing): Dp = when (facing) {
        CardFacing.Bottom -> left
        CardFacing.Left -> top
        CardFacing.Top -> right
        CardFacing.Right -> bottom
    }

    /** At the right hand of whoever reads the card. */
    fun rightOf(facing: CardFacing): Dp = when (facing) {
        CardFacing.Bottom -> right
        CardFacing.Left -> bottom
        CardFacing.Top -> left
        CardFacing.Right -> top
    }

    /** What is left of the screen. */
    fun boundsIn(screen: DpSize): DpRect = DpRect(left, top, screen.width - right, screen.height - bottom)

    companion object {
        val None = ScreenInsets()
    }
}

/**
 * How the text on a card is arranged for the space it has. There is a tall and a wide arrangement, both drawn for one
 * size of phone and scaled up or down as a whole.
 *
 * @property isWide The number sits beside the text instead of above it.
 * @property scale From the design to the screen.
 * @property size The space for the text, in the sizes of the design and turned to face the reader.
 * @property edgeScale The same for the dashes and crowns. These belong to the screen, so they don't turn with the text.
 */
internal data class LoudCardLayout(
    val isWide: Boolean,
    val scale: Float,
    val size: DpSize,
    val edgeScale: Float,
) {
    companion object {
        private val Tall = DpSize(360.dp, 690.dp)
        private val Wide = DpSize(660.dp, 352.dp)

        fun of(screen: DpSize, facing: CardFacing): LoudCardLayout {
            val turned = if (facing.isSideways) DpSize(screen.height, screen.width) else screen
            val tallScale = min(turned.width / Tall.width, turned.height / Tall.height)
            val wideScale = min(turned.width / Wide.width, turned.height / Wide.height)
            val scale = maxOf(tallScale, wideScale)
            return LoudCardLayout(
                isWide = wideScale > tallScale,
                scale = scale,
                size = turned / scale,
                edgeScale = (min(screen.width.value, screen.height.value) / 360F).coerceIn(0.95F, 1.7F),
            )
        }
    }
}
