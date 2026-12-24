package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import io.github.vinceglb.confettikit.compose.ConfettiKit
import io.github.vinceglb.confettikit.core.Angle
import io.github.vinceglb.confettikit.core.Party
import io.github.vinceglb.confettikit.core.Position
import io.github.vinceglb.confettikit.core.emitter.Emitter
import io.github.vinceglb.confettikit.core.models.Shape
import io.github.vinceglb.confettikit.core.models.Size
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

enum class ConfettiShow {
    /** A burst from the middle and jets from the bottom corners, as the last King opens. */
    LastKing,

    /** Rains down on the ending. */
    GameOver,
}

/**
 * Lies over everything, and lets taps through.
 *
 * @param screen Larger screens get more confetti, which also flies further.
 * @param onLanded Take the confetti away then. It would keep the screen drawing for as long as it is there.
 */
@Composable
fun LoudConfetti(show: ConfettiShow, screen: DpSize, onLanded: () -> Unit, modifier: Modifier = Modifier) {
    // Another list would start the show again, for example when a phone is folded.
    val parties = remember(show) {
        val scale = sqrt(screen.width.value * screen.height.value / (360F * 740F))
        when (show) {
            ConfettiShow.LastKing -> lastKing(scale)
            ConfettiShow.GameOver -> gameOver(scale)
        }
    }
    ConfettiKit(
        modifier = modifier.fillMaxSize(),
        parties = parties,
        onParticleSystemEnded = { _, stillGoing -> if (stillGoing == 0) onLanded() },
    )
}

private fun lastKing(scale: Float): List<Party> {
    val burst = party(scale, mass = 4.5F).copy(
        speed = 6.5F * scale,
        maxSpeed = 15.5F * scale,
        damping = 0.985F,
        delay = CARD_OPENS_MILLIS,
        emitter = Emitter(50.milliseconds).max(110),
    )
    val jet = burst.copy(
        speed = 9.5F * scale,
        maxSpeed = 23F * scale,
        spread = 29,
        emitter = Emitter(1_400.milliseconds).perSecond(120),
    )
    return listOf(
        burst,
        jet.copy(angle = Angle.TOP + 30, position = Position.Relative(-0.02, 1.0)),
        jet.copy(angle = Angle.TOP - 30, position = Position.Relative(1.02, 1.0)),
    )
}

private fun gameOver(scale: Float): List<Party> = listOf(
    party(scale, mass = 14F).copy(
        speed = 1.5F,
        maxSpeed = 3.6F,
        angle = Angle.BOTTOM,
        spread = 52,
        damping = 0.99F,
        position = Position.Relative(0.0, -0.02).between(Position.Relative(1.0, -0.02)),
        emitter = Emitter(4_200.milliseconds).perSecond((78 * scale).roundToInt()),
    )
)

/** @param mass The heavier, the slower it falls. That is how the library sees it. */
private fun party(scale: Float, mass: Float) = Party(
    size = listOf(8, 10, 12).map { Size((it * scale.coerceAtMost(1.5F)).roundToInt(), mass) },
    colors = listOf(0xFFC928, 0xFF2E6E, 0xFF8FAE, 0xFFFFFF, 0x8FA0FF, 0x3346E0),
    shapes = listOf(Shape.Rectangle(0.65F), Shape.Rectangle(0.85F)),
    timeToLive = 15_000, // It falls off the screen long before that
    emitter = Emitter(1.milliseconds).max(1),
)

private const val CARD_OPENS_MILLIS = 300
