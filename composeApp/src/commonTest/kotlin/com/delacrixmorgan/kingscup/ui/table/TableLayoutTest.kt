package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.ui.component.loud.CardFacing
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TableLayoutTest {
    private fun layout(width: Int, height: Int, cards: Int = 56) = TableLayout.of(DpRect(0.dp, 0.dp, width.dp, height.dp), cards)

    private val screens = listOf(360 to 740, 740 to 360, 344 to 882, 841 to 701, 841 to 337, 820 to 1180, 1180 to 820)

    @Test
    fun sizesMatchTheReference() {
        // Screen, card, space in the middle: the table in docs/redesign/REFERENCE.md
        listOf(
            Triple(360 to 740, 30 to 62, 225 to 605),
            Triple(740 to 360, 30 to 62, 605 to 225),
            Triple(344 to 882, 34 to 69, 194 to 732),
            Triple(841 to 701, 45 to 63, 703 to 563),
            Triple(841 to 337, 32 to 66, 697 to 192),
            Triple(820 to 1180, 58 to 83, 642 to 1002),
            Triple(1180 to 820, 58 to 83, 1002 to 642),
        ).forEach { (screen, card, middle) ->
            val layout = layout(screen.first, screen.second)
            assertAbout(card, layout.cardSize, "Card on $screen")
            assertAbout(middle, layout.innerSize, "Middle on $screen")
        }
    }

    @Test
    fun withoutJokersCardsAreALittleBigger() {
        val growth = layout(360, 740, cards = 52).cardSize.width / layout(360, 740, cards = 56).cardSize.width
        assertEquals(1.06F, growth, absoluteTolerance = 0.01F)
    }

    @Test
    fun everyCardStaysInsideTheBounds() {
        screens.forEach { (width, height) ->
            val bounds = DpRect(10.dp, 50.dp, width.dp, height.dp)
            val layout = TableLayout.of(bounds, 56)
            val margin = 1.dp // On tablets, tilted cards reach a hair further than the straight ones
            layout.slots.forEach { slot ->
                corners(slot, layout.cardSize).forEach { corner ->
                    assertTrue(corner.x > bounds.left - margin && corner.x < bounds.right + margin, "$slot on $width × $height")
                    assertTrue(corner.y > bounds.top - margin && corner.y < bounds.bottom + margin, "$slot on $width × $height")
                }
            }
        }
    }

    @Test
    fun withoutSpaceSizesAreStillNumbers() {
        listOf(0 to 0, 0 to 740, 360 to 0, 1 to 1, 6 to 6, -10 to -10, -24 to 300).forEach { (width, height) ->
            val layout = layout(width, height)
            assertTrue(layout.cardSize.width > 0.dp && layout.cardSize.height > 0.dp, "${layout.cardSize} on $width × $height")
            layout.slots.forEach { slot ->
                val numbers = listOf(slot.center.x.value, slot.center.y.value, slot.degrees)
                assertTrue(numbers.all { it.isFinite() }, "$slot on $width × $height")
            }
        }
    }

    @Test
    fun cardsStayInsideTheRoundCornersOfThePhone() {
        val layout = layout(402, 874)
        val radius = 62F // iPhone 17
        layout.slots.flatMap { corners(it, layout.cardSize) }
            .filter { it.x.value < radius && it.y.value < radius }
            .forEach { assertTrue(hypot(radius - it.x.value, radius - it.y.value) < radius, "$it is cut off") }
    }

    @Test
    fun cardsAreEvenlySpacedAndGoClockwiseFromTheTopLeft() {
        screens.forEach { (width, height) ->
            val layout = layout(width, height)
            assertTrue(layout.slots.first().center.x < layout.center.x && layout.slots.first().center.y < layout.center.y)
            val distances = layout.slots.indices.map { index ->
                val (from, to) = layout.slots[index].center to layout.slots[(index + 1) % 56].center
                hypot((to.x - from.x).value, (to.y - from.y).value)
            }
            // A little less in the corners, where the path is round
            assertTrue(distances.min() > distances.max() * 0.95F, "$width × $height: $distances")
        }
    }

    @Test
    fun cardsFaceTheSideTheyLieAt() {
        val layout = layout(360, 740)
        fun facingAt(x: Int, y: Int) = layout.slots[layout.cardNear(DpOffset(x.dp, y.dp)) { true }!!].facing

        assertEquals(CardFacing.Top, facingAt(180, 30))
        assertEquals(CardFacing.Right, facingAt(330, 370))
        assertEquals(CardFacing.Bottom, facingAt(180, 710))
        assertEquals(CardFacing.Left, facingAt(30, 370))
        layout.slots.forEach { assertTrue(abs(it.tilt) <= 45.01F, "$it is tilted by ${it.tilt}") }
        assertEquals(0F, layout.slots.first().tilt, absoluteTolerance = 0.01F)
    }

    @Test
    fun tapOnAGapPullsTheNearestCardThatIsLeft() {
        val layout = layout(360, 740)
        val gap = layout.slots[20].center

        assertEquals(20, layout.cardNear(gap) { true })
        assertEquals(21, layout.cardNear(gap) { it != 20 && it != 19 })
        assertNull(layout.cardNear(gap) { it !in 18..22 }, "Too far from any card")
        assertNull(layout.cardNear(layout.center) { true }, "The middle isn't a gap")
    }

    @Test
    fun aFingerIsOnTheCardItTouches() {
        screens.forEach { (width, height) ->
            val layout = layout(width, height)
            layout.slots.forEachIndexed { index, slot ->
                assertEquals(index, layout.cardAt(slot.center) { true })
                // The foot of a card, near the edge of the screen, where the cards in the corners spread out
                val foot = corners(slot, layout.cardSize * 0.9F).takeLast(2)
                foot.forEach { assertEquals(index, layout.cardAt(it) { true }, "$slot on $width × $height") }
            }
        }
    }

    @Test
    fun aFingerOnAGapIsOnTheNearestCardAndInTheMiddleOnNone() {
        val layout = layout(360, 740)
        assertEquals(21, layout.cardAt(layout.slots[20].center) { it != 20 && it != 19 })
        assertNull(layout.cardAt(layout.center) { true })
    }

    private fun assertAbout(expected: Pair<Int, Int>, actual: DpSize, message: String) {
        assertEquals(expected.first.toFloat(), actual.width.value, absoluteTolerance = 1F, message)
        assertEquals(expected.second.toFloat(), actual.height.value, absoluteTolerance = 1F, message)
    }

    private fun corners(slot: TableSlot, size: DpSize): List<DpOffset> {
        val angle = slot.degrees / 180F * PI.toFloat()
        return listOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1).map { (horizontal, vertical) ->
            val x = size.width / 2 * horizontal
            val y = size.height / 2 * vertical
            slot.center + DpOffset(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
        }
    }
}
