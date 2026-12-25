package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * The cup spilling over, in the sizes of the drawing in Cup.kt: foam bursts out and lifts the crown, drops fly off, and drips
 * run down into a puddle.
 *
 * Everything follows from [millis], the time since it started. So it can also run back into the cup, and there is nothing to
 * remember for a game that was over already.
 *
 * @param phase Where a movement that repeats after this many milliseconds is, from 0 to 1. For what goes on once it is spilt.
 */
internal class CupOverflow(private val millis: Float, private val phase: (periodMillis: Long) -> Float) {
    /** Grows from 0 to 1 as the spill comes to rest, so that what goes on afterwards doesn't start with a jump. */
    private val calm = progress(CALM_START, CALM_MILLIS)

    val crownLift: Float get() = CROWN_LIFT * settle(millis - CROWN_START) + 3F * calm * wave(3_200)
    val crownDegrees: Float get() = CROWN_DEGREES * settle(millis - CROWN_START - 40F) + 1.1F * calm * wave(4_700)

    fun DrawScope.drawPuddle() {
        val spread = PuddleEasing.transform(progress(PUDDLE_START, PUDDLE_MILLIS))
        if (spread == 0F) return
        val foot = sideX(Drip.Longest.across, CUP_BOTTOM)
        // Drink with foam on it, as foam alone hardly shows on a light table. They don't lie quite on top of each other.
        drawPool(DrinkColor, foot, spread, left = 88F, right = 348F, top = 598F, bottom = 623F)
        drawPool(DrinkColor, foot, spread, left = 398F, right = 422F, top = 601F, bottom = 613F)
        drawPool(FoamColor, foot, spread, left = 128F, right = 384F, top = 590F, bottom = 610F)
    }

    /** Runs out from the [foot] of the drip that feeds it. */
    private fun DrawScope.drawPool(color: Color, foot: Float, spread: Float, left: Float, right: Float, top: Float, bottom: Float) {
        val height = (bottom - top) * spread
        drawRoundRect(
            color = color,
            topLeft = Offset(lerp(foot, left, spread), (top + bottom - height) / 2),
            size = Size((right - left) * spread, height),
            cornerRadius = CornerRadius(height / 2),
        )
    }

    /** Rising through the drink. Call this where only the drink is drawn. */
    fun DrawScope.drawBubbles() {
        bubbles.forEach { bubble ->
            val rise = (phase(BUBBLE_PERIOD_MILLIS) + bubble.start) % 1F
            val y = lerp(CUP_BOTTOM, RIM + 30F, rise)
            val radius = bubble.radius * calm * minOf(rise * 5F, (1F - rise) * 8F, 1F)
            if (radius > 0F) drawCircle(FoamColor, radius, Offset(sideX(bubble.across, y) + 4F * sin(rise * 14F), y), alpha = 0.6F)
        }
    }

    /** @param path To build the foam in. It is emptied first. */
    fun DrawScope.drawFoam(cup: Path, path: Path) {
        path.rewind()
        path.addHead()
        Drip.entries.forEach { path.addDrip(it) }
        clipPath(cup) { translate(left = -5F, top = 13F) { drawPath(path, FoamShadowColor) } }
        drawPath(path, FoamColor)
        glints.forEach { glint ->
            val radius = glint.radius * settle(millis - lumps[glint.lump].start - 60F).coerceAtLeast(0F)
            if (radius > 0F) drawCircle(GlintColor, radius, lumps[glint.lump].center + glint.offset)
        }
    }

    fun DrawScope.drawSplash() = splash.forEach { drop ->
        val age = millis - SPLASH_START - drop.delayMillis
        if (age <= 0F || age >= SPLASH_MILLIS) return@forEach
        val seconds = age / 1_000F
        val speedY = drop.speed.y + GRAVITY * seconds
        val center = Offset(
            x = sideX(drop.across, RIM) + drop.speed.x * seconds,
            y = rimY(drop.across) + drop.speed.y * seconds + GRAVITY * seconds * seconds / 2,
        )
        // The faster it goes the longer its tail, and it gets smaller until it is gone
        val radius = drop.radius * ((SPLASH_MILLIS - age) / 250F).coerceAtMost(1F)
        val stretch = 0.75F + hypot(drop.speed.x, speedY) / 1_100F
        withTransform({
            translate(center.x, center.y)
            rotate(atan2(speedY, drop.speed.x) * 180F / PI.toFloat(), Offset.Zero)
            scale(radius * stretch, radius, Offset.Zero)
        }) { drawPath(dropPath, drop.color) }
    }

    /** The foam on the rim: a band that follows it, with lumps on top. */
    private fun Path.addHead() {
        val spread = HeadEasing.transform(progress(FOAM_START, HEAD_MILLIS))
        if (spread == 0F) return
        val left = 0.5F - 0.52F * spread
        val right = 0.5F + 0.52F * spread
        val thickness = BAND * spread
        val slope = -RIM_BULGE * 4F * (1F - 2F * left) // At the left end, which gives the curve in between
        val bend = slope * (right - left) / 2
        moveTo(sideX(left, RIM), rimY(left) - 8F)
        quadraticTo(sideX(0.5F, RIM), rimY(left) - 8F + bend, sideX(right, RIM), rimY(right) - 8F)
        lineTo(sideX(right, RIM), rimY(right) + thickness)
        quadraticTo(sideX(0.5F, RIM), rimY(left) + thickness + bend, sideX(left, RIM), rimY(left) + thickness)
        close()
        val end = (thickness + 8F) / 2
        for (across in listOf(left, right)) {
            addOval(Rect(Offset(sideX(across, RIM), rimY(across) - 8F + end), end), Path.Direction.Clockwise)
        }
        lumps.forEachIndexed { index, lump ->
            val breath = 1F + 0.035F * calm * wave(3_800, index * 0.23F)
            val radius = lump.radius * settle(millis - lump.start).coerceAtLeast(0F) * breath
            if (radius > 0F) addOval(Rect(lump.center, radius), Path.Direction.Clockwise)
        }
    }

    /** Runs down along the side of the cup: wide where it leaves the foam, then thin, with a heavy round end. */
    private fun Path.addDrip(drip: Drip) {
        val run = DripEasing.transform(progress(drip.start, drip.millis))
        if (run == 0F) return
        val length = drip.length * run
        val fullEnd = drip.width / 2 * (1F + 0.25F * sin(PI.toFloat() * run)) // Heavier while it runs
        // Until it is long enough for its whole shape it is only a bump
        val shape = (length / (DRIP_FILLET + 2 * fullEnd)).coerceAtMost(1F)
        val end = fullEnd * shape
        val fillet = DRIP_FILLET * shape
        val neck = drip.width * lerp(0.5F, 0.33F, shape)

        val top = rimY(drip.across) + BAND - 3F
        val bottom = top + length
        val shoulder = top + fillet
        val waist = lerp(shoulder, bottom - end, 0.5F)
        fun x(y: Float) = sideX(drip.across, y)
        val round = end * 0.5523F // Makes a curve a quarter of a circle

        moveTo(x(top) - neck - fillet, top - 8F)
        lineTo(x(top) + neck + fillet, top - 8F)
        lineTo(x(top) + neck + fillet, top)
        quadraticTo(x(top) + neck, top, x(shoulder) + neck, shoulder)
        cubicTo(x(waist) + neck, waist, x(bottom) + end, bottom - end * 2, x(bottom) + end, bottom - end)
        cubicTo(x(bottom) + end, bottom - end + round, x(bottom) + round, bottom, x(bottom), bottom)
        cubicTo(x(bottom) - round, bottom, x(bottom) - end, bottom - end + round, x(bottom) - end, bottom - end)
        cubicTo(x(bottom) - end, bottom - end * 2, x(waist) - neck, waist, x(shoulder) - neck, shoulder)
        quadraticTo(x(top) - neck, top, x(top) - neck - fillet, top)
        close()

        // Now and then a little more runs down into the puddle
        if (drip == Drip.Longest) {
            val slide = (phase(BEAD_PERIOD_MILLIS) / BEAD_PART).coerceAtMost(1F)
            val y = lerp(top, bottom - end, slide * slide)
            val radius = drip.width * 0.47F * calm * sin(PI.toFloat() * slide).coerceAtLeast(0F)
            if (radius > neck) addOval(Rect(x(y) - radius, y - radius * 3F, x(y) + radius, y + radius), Path.Direction.Clockwise)
        }
    }

    private fun progress(start: Float, duration: Float): Float = ((millis - start) / duration).coerceIn(0F, 1F)

    private fun wave(periodMillis: Long, shift: Float = 0F): Float = sin((phase(periodMillis) + shift) * 2F * PI.toFloat())

    companion object {
        /** From the first foam until the puddle lies still. */
        const val DURATION_MILLIS = 2_100

        val FoamColor = Color(0xFFFFE3B3)
        private val FoamShadowColor = Color(0xFFE66D50)
        private val GlintColor = Color(0xFFFFF6E3)

        private const val FOAM_START = 60F
        private const val HEAD_MILLIS = 260F
        private const val CROWN_START = 90F
        private const val CROWN_LIFT = 30F
        private const val CROWN_DEGREES = -5F
        private const val SPLASH_START = 80F
        private const val SPLASH_MILLIS = 820F
        private const val GRAVITY = 2_300F
        private const val PUDDLE_START = 1_080F
        private const val PUDDLE_MILLIS = 900F
        private const val CALM_START = 1_300F
        private const val CALM_MILLIS = 800F
        private const val BUBBLE_PERIOD_MILLIS = 5_000L
        private const val BEAD_PERIOD_MILLIS = 5_600L
        private const val BEAD_PART = 0.4F

        private const val CUP_BOTTOM = 603F
        private const val RIM = 300F
        private const val RIM_BULGE = 13F
        private const val BAND = 20F
        private const val DRIP_FILLET = 15F

        private val HeadEasing = CubicBezierEasing(0.4F, 0F, 0.4F, 1F)
        private val DripEasing = CubicBezierEasing(0.35F, 0.15F, 0.2F, 1F)
        private val PuddleEasing = CubicBezierEasing(0.15F, 0.7F, 0.25F, 1F)

        /** Shoots past 1 and swings back to it, like something on a spring that got a kick. */
        private fun settle(millis: Float): Float {
            if (millis <= 0F) return 0F
            val seconds = millis / 1_000F
            return 1F - exp(-6F * seconds) * cos(12F * seconds)
        }

        /** The cup gets narrower towards the bottom. @param across From 0 at its left side to 1 at its right side. */
        private fun sideX(across: Float, y: Float): Float {
            val inwards = 70F * (y - RIM) / (CUP_BOTTOM - RIM)
            return lerp(89F + inwards, 372F - inwards, across)
        }

        private fun rimY(across: Float): Float = RIM - RIM_BULGE * 4F * across * (1F - across)

        private class Lump(val center: Offset, val radius: Float) {
            /** From the middle outwards. */
            val start: Float = FOAM_START + 0.55F * abs(center.x - 230F)
        }

        private val lumps = listOf(
            Lump(Offset(86F, 303F), 22F),
            Lump(Offset(120F, 288F), 29F),
            Lump(Offset(166F, 284F), 25F),
            Lump(Offset(212F, 274F), 33F),
            Lump(Offset(262F, 281F), 27F),
            Lump(Offset(306F, 281F), 31F),
            Lump(Offset(346F, 294F), 24F),
            Lump(Offset(376F, 305F), 19F),
        )

        private class Glint(val lump: Int, val offset: Offset, val radius: Float)

        private val glints = listOf(
            Glint(lump = 1, Offset(-8F, -8F), 8F),
            Glint(lump = 1, Offset(8F, 3F), 4F),
            Glint(lump = 3, Offset(-9F, -9F), 9F),
            Glint(lump = 3, Offset(9F, 1F), 5F),
            Glint(lump = 5, Offset(4F, -9F), 8F),
            Glint(lump = 5, Offset(-10F, 3F), 4F),
        )

        private class Bubble(val across: Float, val radius: Float, val start: Float)

        /** Evenly apart and all as fast, so they never end up rising in a row. */
        private val bubbles = listOf(
            Bubble(across = 0.2F, radius = 6F, start = 0F),
            Bubble(across = 0.36F, radius = 4F, start = 0.67F),
            Bubble(across = 0.5F, radius = 7F, start = 0.33F),
            Bubble(across = 0.63F, radius = 4.5F, start = 0.83F),
            Bubble(across = 0.74F, radius = 5.5F, start = 0.17F),
            Bubble(across = 0.4F, radius = 5F, start = 0.5F),
        )

        private class Drop(val across: Float, val speed: Offset, val radius: Float, val delayMillis: Float, val color: Color)

        /** Mostly over both sides, as the crown is in the way in the middle. */
        private val splash = Random(4).let { random ->
            List(14) { index ->
                val side = if (index % 2 == 0) -1F else 1F
                val outwards = (index / 2 + random.nextFloat()) / 7
                Drop(
                    across = 0.5F + side * lerp(0.2F, 0.52F, outwards),
                    speed = Offset(
                        x = side * lerp(60F, 430F, outwards),
                        y = -lerp(430F, 860F, random.nextFloat()),
                    ),
                    radius = lerp(5F, 15F, random.nextFloat()),
                    delayMillis = lerp(0F, 130F, random.nextFloat()),
                    color = if (index % 4 < 2) FoamColor else DrinkColor,
                )
            }
        }

        /** A drop on its way to the right, with a radius of 1. */
        private val dropPath: Path by lazy {
            PathParser().parsePathString("M-2.4 0C-1.4 -0.2 -0.8 -1 0 -1C0.55 -1 1 -0.55 1 0C1 0.55 0.55 1 0 1C-0.8 1 -1.4 0.2 -2.4 0Z").toPath()
        }
    }

    /** @property across Where it leaves the rim, from 0 at the left side of the cup to 1 at the right side. */
    private enum class Drip(val across: Float, val width: Float, val length: Float, val start: Float, val millis: Float) {
        Left(across = 0.06F, width = 34F, length = 158F, start = 200F, millis = 1_400F),
        MiddleLeft(across = 0.25F, width = 24F, length = 62F, start = 330F, millis = 1_000F),
        Middle(across = 0.45F, width = 30F, length = 112F, start = 260F, millis = 1_300F),
        MiddleRight(across = 0.7F, width = 24F, length = 50F, start = 400F, millis = 900F),

        /** All the way down, into the puddle. */
        Longest(across = 0.92F, width = 36F, length = 296F, start = 160F, millis = 1_300F),
    }
}
