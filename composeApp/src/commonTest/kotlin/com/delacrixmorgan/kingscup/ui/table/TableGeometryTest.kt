package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import com.delacrixmorgan.kingscup.ui.component.loud.ScreenInsets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TableGeometryTest {
    private fun geometry(width: Int, height: Int, fold: Fold?) =
        TableGeometry.of(DpSize(width.dp, height.dp), ScreenInsets(), screenCornerRadius = 0.dp, cardCount = 56, fold = fold)

    private val fold = Fold(top = 345.dp, bottom = 355.dp)

    @Test
    fun halfOpenNothingLiesAcrossTheFold() {
        val layout = geometry(841, 701, fold).layout
        layout.slots.forEach { slot ->
            val reach = minOf(layout.cardSize.width, layout.cardSize.height) / 2
            assertTrue(slot.center.y - reach > fold.bottom, "$slot")
        }
    }

    @Test
    fun halfOpenTapsOnTheScoreboardPullNothing() {
        val layout = geometry(841, 701, fold).layout
        assertNull(layout.cardNear(DpOffset(400.dp, 330.dp)) { true })
        assertNotNull(layout.cardNear(DpOffset(400.dp, 380.dp)) { true })
    }

    @Test
    fun aFoldThatLeavesOnlyASliverIsIgnored() {
        listOf(Fold(150.dp, 150.dp), Fold(600.dp, 600.dp)).forEach { fold ->
            val geometry = geometry(841, 701, fold)
            assertNull(geometry.fold)
            assertEquals(geometry(841, 701, fold = null).layout.slots, geometry.layout.slots)
        }
    }

    @Test
    fun theTextGoesBesideTheCupOnWideTables() {
        fun middle(width: Int, height: Int) = MiddleArrangement.of(geometry(width, height, null).layout.innerSize, isHalfOpen = false)
        fun ending(width: Int, height: Int) = EndingArrangement.of(DpSize(width.dp, height.dp), isHalfOpen = false)
        listOf(740 to 360, 882 to 344, 841 to 701, 1180 to 820).forEach { (width, height) ->
            assertEquals(MiddleArrangement.Wide, middle(width, height), "$width × $height")
            assertEquals(EndingArrangement.Wide, ending(width, height), "$width × $height")
        }
        listOf(360 to 740, 344 to 882, 820 to 1180, 673 to 841, 420 to 701).forEach { (width, height) ->
            assertEquals(MiddleArrangement.Tall, middle(width, height), "$width × $height")
            assertEquals(EndingArrangement.Tall, ending(width, height), "$width × $height")
        }
    }
}
