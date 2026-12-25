package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoudCardLayoutTest {
    private val phone = DpSize(360.dp, 740.dp)
    private val phoneSideways = DpSize(740.dp, 360.dp)
    private val tablet = DpSize(820.dp, 1180.dp)

    @Test
    fun anUprightPhoneUsesTheTallArrangementAtItsOwnSize() {
        val layout = LoudCardLayout.of(phone, CardFacing.Bottom)

        assertFalse(layout.isWide)
        assertEquals(1F, layout.scale)
        assertEquals(phone, layout.size)
    }

    @Test
    fun aCardPulledFromTheSideUsesTheWideArrangement() {
        val layout = LoudCardLayout.of(phone, CardFacing.Left)

        assertTrue(layout.isWide)
        assertEquals(360F / 352F, layout.scale, absoluteTolerance = 0.001F)
        assertEquals(352F, layout.size.height.value, absoluteTolerance = 0.001F)
    }

    @Test
    fun turningThePhoneAndTheCardTogetherChangesNothing() {
        val upright = LoudCardLayout.of(phone, CardFacing.Bottom)
        val sideways = LoudCardLayout.of(phoneSideways, CardFacing.Left)

        assertEquals(upright, sideways)
    }

    @Test
    fun oppositeSidesGetTheSameArrangement() {
        listOf(phone, phoneSideways, tablet).forEach { screen ->
            assertEquals(LoudCardLayout.of(screen, CardFacing.Bottom), LoudCardLayout.of(screen, CardFacing.Top))
            assertEquals(LoudCardLayout.of(screen, CardFacing.Left), LoudCardLayout.of(screen, CardFacing.Right))
        }
    }

    @Test
    fun dashesAndCrownsStopGrowingOnTablets() {
        assertEquals(1F, LoudCardLayout.of(phone, CardFacing.Bottom).edgeScale)
        assertEquals(1.7F, LoudCardLayout.of(tablet, CardFacing.Bottom).edgeScale)
    }
}
