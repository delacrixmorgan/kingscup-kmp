package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** How full the cup is. Each King adds a quarter, and after the last one it can spill over. */
@Stable
class CupState(kings: Int, isOverflowing: Boolean) {
    private val animatedLevel = Animatable(if (isOverflowing) OVERFLOWING_LEVEL else kings.toFloat())
    private val spill = Animatable(if (isOverflowing) CupOverflow.DURATION_MILLIS.toFloat() else 0F)

    /** In Kings, so 4 is full. */
    internal val level: Float get() = animatedLevel.value

    /** How long it has been spilling over, until everything lies still. */
    internal val spillMillis: Float get() = spill.value

    val isOverflowing: Boolean get() = spillMillis > 0F

    /** If it was spilling over, that runs back into the cup at the same time. */
    suspend fun fillTo(kings: Int) = coroutineScope {
        launch { spill.animateTo(0F, tween(durationMillis = 320, easing = LinearEasing)) }
        launch { animatedLevel.animateTo(kings.toFloat(), tween(durationMillis = 360, easing = FillEasing)) }
    }

    suspend fun overflow() = coroutineScope {
        launch { animatedLevel.animateTo(OVERFLOWING_LEVEL, tween(durationMillis = 260, easing = FillEasing)) }
        launch {
            val end = CupOverflow.DURATION_MILLIS
            spill.animateTo(end.toFloat(), tween(end - spillMillis.roundToInt(), easing = LinearEasing))
        }
    }

    private companion object {
        const val OVERFLOWING_LEVEL = 4.65F
        val FillEasing = CubicBezierEasing(0.4F, 0F, 0.2F, 1F)
    }
}

/** A later change of the values doesn't move the cup. Use [CupState.fillTo] and [CupState.overflow] for that. */
@Composable
fun rememberCupState(kings: Int, isOverflowing: Boolean = false): CupState = remember { CupState(kings, isOverflowing) }

/** The King's Cup from the logo. Give it a width or a height, and the other follows. */
@Composable
fun Cup(state: CupState, modifier: Modifier = Modifier) {
    // An empty cup has nothing to move, so it doesn't keep the screen busy
    val hasDrink by remember(state) { derivedStateOf { state.level > 0F } }
    val waves = if (hasDrink) rememberDrinkWaves() else null
    val foamPath = remember { Path() }
    Spacer(
        modifier
            .aspectRatio(CupSize.width / CupSize.height, matchHeightConstraintsFirst = true)
            .drawBehind {
                scale(size.height / CupSize.height, pivot = Offset.Zero) { drawCup(state, waves, foamPath) }
            }
    )
}

/** How far each wave has come, from 0 to 1. Both ends look the same, so the drink flows on without a seam. */
@Stable
private class DrinkWaves {
    private var elapsed by mutableLongStateOf(0L)

    val front: Float get() = phase(FRONT_WAVE_MILLIS)
    val back: Float get() = phase(BACK_WAVE_MILLIS)

    /** For anything else that moves along with the drink and starts over after [periodMillis]. */
    fun phase(periodMillis: Long): Float = elapsed % periodMillis / periodMillis.toFloat()

    /**
     * The drink flows for as long as a game lasts, but so slowly that it moves less than a pixel in each frame. So this only
     * draws about 30 a second, which leaves the phone at rest for most of the 120 that some of them have.
     */
    suspend fun flow() {
        val start = withInfiniteAnimationFrameMillis { it } - elapsed
        while (true) {
            delay(REST_MILLIS)
            elapsed = withInfiniteAnimationFrameMillis { it } - start
        }
    }

    private companion object {
        const val FRONT_WAVE_MILLIS = 6_000L
        const val BACK_WAVE_MILLIS = 9_000L
        const val REST_MILLIS = 25L // And then the next frame, which makes it 33 on most phones
    }
}

/** With reduced motion the drink lies still. */
@Composable
private fun rememberDrinkWaves(): DrinkWaves {
    val waves = remember { DrinkWaves() }
    val isMotionReduced = isMotionReduced()
    LaunchedEffect(waves, isMotionReduced) { if (!isMotionReduced) waves.flow() }
    return waves
}

private fun DrawScope.drawCup(state: CupState, waves: DrinkWaves?, foamPath: Path) {
    val overflow = if (state.isOverflowing) CupOverflow(state.spillMillis) { waves?.phase(it) ?: 0F } else null
    overflow?.run { drawPuddle() }
    withTransform({
        if (overflow != null) {
            translate(top = -overflow.crownLift)
            rotate(overflow.crownDegrees, CrownPivot)
        }
    }) { drawPath(crownPath, CrownColor) }
    drawPath(cupPath, CupColor)
    if (waves != null && state.level > 0F) {
        val top = CUP_BOTTOM - state.level * LEVEL_HEIGHT
        clipPath(cupPath) {
            // Against each other, and half a wave apart where they start
            translate(left = WAVE_LENGTH * (0.5F - waves.back), top = top) { drawPath(drinkPath, BackWaveColor) }
            translate(left = WAVE_LENGTH * waves.front, top = top) { drawPath(drinkPath, DrinkColor) }
            overflow?.run { drawBubbles() }
        }
    }
    overflow?.run {
        drawFoam(cupPath, foamPath)
        drawSplash()
    }
}

private val CupSize = Size(461F, 603F)
private val CrownPivot = Offset(230F, 270F)
private const val CUP_BOTTOM = 600F
private const val LEVEL_HEIGHT = 68F
private const val WAVE_LENGTH = 172F

private val CrownColor = Color(0xFFFCC70A)
private val CupColor = Color(0xFFD24D43)
internal val DrinkColor = Color(0xFFFF8A5C)
private val BackWaveColor = Color(0xFFE66D50)

private val crownPath: Path by lazy {
    PathParser()
        .parsePathString(
            "M0 50L76 103L62 150Q101 178 140 150L104 103L150 0L212 77L183 128Q230 162 278 128L249 77L311 0L357 103L321 150" +
                "Q360 178 399 150L385 103L461 50L386 258Q230 228 75 258Z" +
                "M77 268Q230 238 384 268L379 288Q230 260 82 288Z"
        )
        .toPath()
}

private val cupPath: Path by lazy {
    PathParser().parsePathString("M89 300Q230 274 372 300L302 603H159Z").toPath()
}

/** Waves on top, and deep enough to fill the whole cup. A wave longer than the cup on either side, to move it by one. */
private val drinkPath: Path by lazy {
    PathParser().parsePathString("M-112 0Q-69 -16 -26 0T60 0T146 0T232 0T318 0T404 0T490 0T576 0V400H-112Z").toPath()
}
