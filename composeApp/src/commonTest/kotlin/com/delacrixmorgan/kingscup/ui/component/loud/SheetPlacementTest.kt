package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SheetPlacementTest {
    private fun placement(width: Int, height: Int, fold: Fold? = null, isTyping: Boolean = false) =
        SheetPlacement.of(DpSize(width.dp, height.dp), fold, isTyping)

    private val foldInTheMiddle = Fold(350.dp, 350.dp)

    @Test
    fun phonesShowThemOnTheWholeScreen() {
        listOf(360 to 740, 740 to 360, 344 to 882, 882 to 344, 411 to 430, 420 to 701).forEach { (width, height) ->
            val placement = placement(width, height)
            assertEquals(SheetKind.WholeScreen, placement.kind, "$width × $height")
            assertEquals(DpSize(width.dp, height.dp), DpSize(placement.bounds.width, placement.bounds.height))
        }
    }

    @Test
    fun tabletsAndOpenFoldablesShowAPanelInTheMiddle() {
        listOf(820 to 1180, 1180 to 820, 841 to 701, 673 to 841).forEach { (width, height) ->
            val placement = placement(width, height)
            val bounds = placement.bounds
            assertEquals(SheetKind.Panel, placement.kind, "$width × $height")
            assertEquals(bounds.left.value, width - bounds.right.value, absoluteTolerance = 0.01F)
            assertEquals(bounds.top.value, height - bounds.bottom.value, absoluteTolerance = 0.01F)
            assertTrue(bounds.left >= 35.dp && bounds.top >= 35.dp, "The table shows around it on $width × $height")
        }
    }

    @Test
    fun lowAndWideOnesHaveTwoColumns() {
        listOf(740 to 360, 882 to 344, 841 to 701, 1180 to 820).forEach { (width, height) ->
            assertTrue(placement(width, height).isTwoColumns, "$width × $height")
        }
        listOf(360 to 740, 344 to 882, 820 to 1180, 411 to 430, 420 to 701).forEach { (width, height) ->
            assertFalse(placement(width, height).isTwoColumns, "$width × $height")
        }
    }

    @Test
    fun halfOpenTheyLieOnTheFlatHalf() {
        val placement = placement(841, 701, foldInTheMiddle)
        assertEquals(SheetKind.Half, placement.kind)
        assertEquals(364.dp, placement.bounds.top)
        assertEquals(701.dp, placement.bounds.bottom)
        assertTrue(placement.isTwoColumns)
    }

    @Test
    fun halfOpenTheyStandUpWhileTyping() {
        // The keyboard covers the flat half
        val bounds = placement(841, 701, foldInTheMiddle, isTyping = true).bounds
        assertEquals(0.dp, bounds.top)
        assertEquals(350.dp, bounds.bottom)
    }

    @Test
    fun aFoldNearTheEdgeIsIgnored() {
        assertEquals(SheetKind.Panel, placement(841, 701, Fold(100.dp, 100.dp)).kind)
    }
}
