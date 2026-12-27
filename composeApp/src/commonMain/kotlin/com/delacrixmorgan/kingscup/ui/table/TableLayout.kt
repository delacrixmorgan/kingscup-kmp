package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.delacrixmorgan.kingscup.ui.component.loud.CardFacing
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Where a card lies.
 *
 * @property degrees Points the foot of the card off the screen, so 0 at the bottom, and clockwise from there.
 * @property facing The side of the screen it lies at. In the corners, the nearest one.
 */
internal data class TableSlot(val center: DpOffset, val degrees: Float, val facing: CardFacing) {
    /** How far the card is turned away from its side, which is only in the corners. */
    val tilt: Float
        get() {
            val turn = (degrees - facing.degrees) % 360F
            return if (turn < -180F) turn + 360F else if (turn > 180F) turn - 360F else turn
        }
}

/**
 * Lays out the cards along a rounded rectangle just inside [bounds], clockwise from the top left. They share it evenly,
 * so the size of the cards follows from the space and the number of cards.
 *
 * @property bounds The part of the screen without a camera or system buttons. On a half-open phone, only the flat half.
 * @property cardSize Of a card at the bottom. The ones at the sides are turned.
 * @property cornerInset From the edges to where the corners start, which is also where the crowns are.
 */
internal class TableLayout private constructor(
    val bounds: DpRect,
    val slots: List<TableSlot>,
    val cardSize: DpSize,
    val cornerInset: Dp,
    private val tapsFrom: Dp,
) {
    val center: DpOffset = DpOffset((bounds.left + bounds.right) / 2, (bounds.top + bounds.bottom) / 2)

    /** The space that the cards leave in the middle. */
    val innerSize: DpSize = DpSize(
        width = bounds.width - cardSize.height * 2 - InnerMargin,
        height = bounds.height - cardSize.height * 2 - InnerMargin,
    )

    /** The card at this [point], or else the one that a tap there would pull. */
    fun cardAt(point: DpOffset, isOnTable: (Int) -> Boolean): Int? =
        slots.indices.lastOrNull { isOnTable(it) && slots[it].covers(point) } ?: cardNear(point, isOnTable) // The last one is on top

    private fun TableSlot.covers(point: DpOffset): Boolean {
        val angle = degrees / 180F * PI.toFloat()
        val fromCenter = point - center
        val across = fromCenter.x * cos(angle) + fromCenter.y * sin(angle)
        val along = fromCenter.y * cos(angle) - fromCenter.x * sin(angle)
        return maxOf(across, -across) <= cardSize.width / 2 && maxOf(along, -along) <= cardSize.height / 2
    }

    /** For a tap that isn't on a card: the closest card that is still there, unless the tap is too far away. */
    fun cardNear(point: DpOffset, isOnTable: (Int) -> Boolean): Int? {
        val toEdge = minOf(point.x - bounds.left, bounds.right - point.x, minOf(point.y - bounds.top, bounds.bottom - point.y))
        if (toEdge > cardSize.height + TapMargin || point.y < tapsFrom) return null
        return slots.indices
            .filter(isOnTable)
            .map { it to slots[it].center.distanceTo(point) }
            .filter { (_, distance) -> distance < cardSize.width * TAP_REACH }
            .minByOrNull { (_, distance) -> distance }
            ?.first
    }

    companion object {
        private const val CARD_SHARE = 0.924F // The rest is the gap between two cards
        private const val CORNER_RADIUS = 1.03F // Of the height of a card
        private const val TAP_REACH = 1.5F // Card widths
        private val EdgeMargin = 3.dp
        private val InnerMargin = 12.dp
        private val TapMargin = 8.dp

        /** With less space than this, for example none at all, cards would get a size below 0 or one that isn't a number. */
        private val MinSize = 12.dp

        /** @param tapsFrom Taps above this are not for the cards. */
        fun of(bounds: DpRect, cardCount: Int, tapsFrom: Dp = 0.dp): TableLayout {
            val width = maxOf(bounds.width, MinSize).value
            val height = maxOf(bounds.height, MinSize).value
            val ratio = (maxOf(width, height) / minOf(width, height)).coerceIn(1.42F, 2.06F)

            // Bigger cards make the path shorter, which makes the cards smaller, so this closes in on the right size.
            var cardWidth = 30F
            lateinit var path: CardPath
            repeat(40) {
                path = CardPath(width, height, inset = cardWidth * ratio / 2 + EdgeMargin.value, radius = cardWidth * ratio * CORNER_RADIUS)
                cardWidth = path.length / cardCount * CARD_SHARE
            }

            val share = path.length / cardCount
            return TableLayout(
                bounds = bounds,
                slots = List(cardCount) { index ->
                    val (x, y, degrees) = path.at((index + 0.5F) * share)
                    TableSlot(DpOffset(bounds.left + x.dp, bounds.top + y.dp), degrees, facingOf(degrees))
                },
                cardSize = DpSize(cardWidth.dp, (cardWidth * ratio).dp),
                cornerInset = (path.inset + path.radius).dp,
                tapsFrom = tapsFrom,
            )
        }

        private fun facingOf(degrees: Float): CardFacing = when {
            abs(degrees) <= 45F -> CardFacing.Bottom
            abs(degrees) >= 135F -> CardFacing.Top
            degrees > 0F -> CardFacing.Left
            else -> CardFacing.Right
        }
    }
}

private fun DpOffset.distanceTo(other: DpOffset): Dp = hypot((x - other.x).value, (y - other.y).value).dp

/** The rounded rectangle through the middle of the cards, clockwise from where the top edge starts. */
private class CardPath(private val width: Float, private val height: Float, val inset: Float, val radius: Float) {
    private val start = inset + radius
    private val across = width - start * 2
    private val down = height - start * 2
    private val corner = radius * PI.toFloat() / 2

    val length: Float = across * 2 + down * 2 + corner * 4

    /** The place at this [distance] along the path, and how much a card is turned there. */
    fun at(distance: Float): Triple<Float, Float, Float> {
        val right = width - start
        val bottom = height - start
        var rest = distance
        if (rest <= across) return Triple(start + rest, inset, -180F)
        rest -= across
        if (rest <= corner) return onCorner(right, start, rest, from = -90F)
        rest -= corner
        if (rest <= down) return Triple(width - inset, start + rest, -90F)
        rest -= down
        if (rest <= corner) return onCorner(right, bottom, rest, from = 0F)
        rest -= corner
        if (rest <= across) return Triple(right - rest, height - inset, 0F)
        rest -= across
        if (rest <= corner) return onCorner(start, bottom, rest, from = 90F)
        rest -= corner
        if (rest <= down) return Triple(inset, bottom - rest, 90F)
        return onCorner(start, start, min(rest - down, corner), from = 180F)
    }

    private fun onCorner(centerX: Float, centerY: Float, distance: Float, from: Float): Triple<Float, Float, Float> {
        val degrees = from + distance / corner * 90F
        val angle = degrees / 180F * PI.toFloat()
        return Triple(centerX + radius * cos(angle), centerY + radius * sin(angle), degrees - 90F)
    }
}
