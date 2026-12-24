package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import com.delacrixmorgan.kingscup.ui.component.loud.ConfettiShow
import com.delacrixmorgan.kingscup.ui.component.loud.ScreenInsets
import com.delacrixmorgan.kingscup.ui.motion.alsoWithReducedMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Turns each change of the game into movement. The game itself never waits for that: a card is put away the moment
 * someone taps, and this only shows it on its way.
 */
@Stable
internal class TableMotion {
    /** Cards then fade in and out where they lie open, instead of flying and flipping, and there is no confetti. */
    var isReduced: Boolean = false

    var stage: TableStage by mutableStateOf(TableStage.Playing)
        private set

    /** False for a game that was over already when the app opened, and with reduced motion. The ending is then just there. */
    var isEndingNew: Boolean by mutableStateOf(false)
        private set

    /** Null when there is none in the air. A game that was over already when the app opened has nothing to celebrate. */
    var confetti: ConfettiShow? by mutableStateOf(null)
        private set

    /** The cards above the table, from bottom to top. Usually none or one, and more when people are quick. */
    var flying: List<FlyingCard> by mutableStateOf(emptyList())
        private set

    /** The places without a card, which includes those a card is still returning to. */
    var gaps: Set<Int> by mutableStateOf(emptySet())
        private set

    /** Goes up every time the cards have to be dealt: with a new deck, and when they come back after the ending. */
    var deals: Int by mutableIntStateOf(0)
        private set

    /** Goes up with every card that lands in the cup. */
    var drops: Int by mutableIntStateOf(0)
        private set

    private var shown: TableUiState.Playing? = null

    fun show(state: TableUiState.Playing) {
        val before = shown
        shown = state
        if (before == null || before.game.cards != state.game.cards) {
            // Nothing to move from, for example when the app opens with a card that was still being read.
            flying = listOfNotNull(state.openCard?.let { FlyingCard(FlyingFace(it, state.game), CardPlace.Open, isFaceUp = true) })
            stage = if (state.isEnded) TableStage.Over else TableStage.Playing
            isEndingNew = false
            confetti = null
            if (!state.game.isStarted) deals++
        } else {
            val closed = before.openCard
            val opened = state.openCard
            if (closed != null && !closed.isSameCardAs(opened)) close(closed, state)
            if (stage != TableStage.Playing && !state.isEnded) {
                // The last King was put back, so the cup returns it together with the cards that were swept into it.
                stage = TableStage.Playing
                deals++
            } else {
                (before.game.pulled - state.game.pulled.toSet()).filter { it != closed?.position }.forEach(::returnToTable)
            }
            if (stage == TableStage.Playing && opened?.isLastKing != true) confetti = null
            if (opened != null) open(opened, state)
            sweepWhenEnded()
        }
        updateGaps()
    }

    /** Call this when [move] has finished, unless the card has already started on another one. */
    fun onArrived(card: FlyingCard, move: CardMove) {
        if (card.move !== move || move.to == CardPlace.Open) return
        flying -= card
        sweepWhenEnded()
        if (move.to == CardPlace.Cup && stage == TableStage.Playing) drops++
        updateGaps()
    }

    /** Call this when the last card of the sweep is in the cup. */
    fun onSwept() {
        if (stage != TableStage.Sweeping) return
        stage = TableStage.Over
        isEndingNew = !isReduced
        if (!isReduced) confetti = ConfettiShow.GameOver
    }

    fun onConfettiLanded() {
        confetti = null
    }

    /** The last King goes into the cup first. When it was too quick to be seen at all, there is nothing to wait for. */
    private fun sweepWhenEnded() {
        val isEnded = shown?.isEnded == true
        if (stage == TableStage.Playing && isEnded && flying.none { it.move.to == CardPlace.Cup }) stage = TableStage.Sweeping
    }

    private fun open(card: OpenCard, state: TableUiState.Playing) {
        val face = FlyingFace(card, state.game)
        val inTheAir = flying.firstOrNull { it.position == card.position && it.isSameCardAs(card) }
        val flyingCard = inTheAir
            ?: FlyingCard(face, card.position?.let(CardPlace::Slot) ?: CardPlace.Middle, isFaceUp = false)
        flyingCard.face = face
        if (flyingCard.move.to != CardPlace.Open) {
            flyingCard.moveTo(CardPlace.Open, if (isReduced) CardMotion.FadingIn else CardMotion.Opening, isFaceUp = true)
            if (card.isLastKing && !isReduced) confetti = ConfettiShow.LastKing
        }
        if (flying.lastOrNull() != flyingCard) flying = flying - flyingCard + flyingCard
    }

    private fun close(card: OpenCard, state: TableUiState.Playing) {
        val flyingCard = flying.firstOrNull { it.position == card.position && it.isSameCardAs(card) } ?: return
        if (card.position != null && !state.game.isPulled(card.position)) {
            flyingCard.moveTo(CardPlace.Slot(card.position), if (isReduced) CardMotion.FadingOut else CardMotion.Returning, isFaceUp = false)
        } else {
            flyingCard.moveTo(CardPlace.Cup, if (isReduced) CardMotion.FadingOut else CardMotion.PuttingAway, isFaceUp = true)
        }
    }

    /** For undo on the table, where the card has usually disappeared into the cup already. */
    private fun returnToTable(position: Int) {
        val inTheAir = flying.firstOrNull { it.position == position }
        if (inTheAir != null) {
            inTheAir.moveTo(CardPlace.Slot(position), if (isReduced) CardMotion.FadingOut else CardMotion.Returning, isFaceUp = false)
        } else if (!isReduced) {
            val card = FlyingCard(face = null, CardPlace.OutOfCup(position), isFaceUp = false)
            card.moveTo(CardPlace.Slot(position), CardMotion.ReturningFromCup, isFaceUp = false)
            flying += card
        }
    }

    private fun updateGaps() {
        val returning = flying.mapNotNull { it.position }
        gaps = shown?.game?.pulled.orEmpty().toSet() + returning
    }
}

/** What the table looks like. The game is over from the moment the last King is pulled, and this follows a little later. */
internal enum class TableStage {
    Playing,

    /** The cards that nobody pulled are on their way into the cup. */
    Sweeping,

    /** The cards are gone and the ending is there. */
    Over,
}

/** True once the last King has been read as well. */
private val TableUiState.Playing.isEnded: Boolean get() = game.isOver && openCard == null

/** What a flying card says. It keeps this until it lands, also when the game has moved on. */
@Immutable
internal class FlyingFace(val card: OpenCard, val deckSize: Int, val pulled: List<Int>, val kingsPulled: Int) {
    constructor(card: OpenCard, game: Game) : this(card, game.cards.size, game.pulled, game.kingsPulled)
}

/**
 * A card on its way between the table, the screen and the cup.
 *
 * @param face Null for a card that only shows its back.
 */
@Stable
internal class FlyingCard(face: FlyingFace?, start: CardPlace, isFaceUp: Boolean) {
    /** Its place on the table. Null for a Joker that is read again. */
    val position: Int? = if (face != null) face.card.position else start.position

    var face: FlyingFace? by mutableStateOf(face)

    var move: CardMove by mutableStateOf(CardMove.resting(start, isFaceUp))
        private set

    /** From 0, when it shows its face, to 1, when it shows its back. */
    val turn: Float get() = move.turn

    /** Only less than 1 with reduced motion. */
    val alpha: Float get() = move.alpha

    val isOpen: Boolean get() = move.to == CardPlace.Open

    /** Before it shows its face nobody has seen the card, so a tap on it is only a double tap. */
    val isReadable: Boolean get() = turn < 0.5F && alpha > 0.5F

    fun isSameCardAs(other: OpenCard): Boolean = face?.card?.isSameCardAs(other) ?: true

    fun placement(geometry: TableGeometry): CardPlacement = move.placement(geometry)

    /** Carries on from wherever the card is now, so a quick second tap never makes it jump. */
    fun moveTo(place: CardPlace, motion: CardMotion, isFaceUp: Boolean) {
        val isFade = motion.isFade
        // A fading card is face up where it is read from the start. When it was fading already, it goes on from there.
        val start = if (isFade && place == CardPlace.Open) CardPlace.Open else move.currentPlace
        val turnTo = if (isFaceUp || isFade) 0F else 1F
        move = CardMove(
            from = start,
            to = place,
            turnFrom = if (isFade) turnTo else move.turn,
            turnTo = turnTo,
            motion = motion,
            alphaFrom = if (move.isFade || !isFade || place != CardPlace.Open) move.alpha else 0F,
        )
    }
}

/** One movement from start to end. A change of direction is a new movement, which starts at the [currentPlace] of this one. */
@Stable
internal class CardMove(
    private val from: CardPlace,
    val to: CardPlace,
    private val turnFrom: Float,
    private val turnTo: Float,
    private val motion: CardMotion?,
    private val alphaFrom: Float = 1F,
) {
    private val progress = Animatable(if (motion == null) 1F else 0F)
    private val turnProgress = Animatable(if (motion == null) 1F else 0F)

    val isMoving: Boolean get() = progress.value < 1F
    val isFade: Boolean get() = motion?.isFade == true
    val turn: Float get() = lerp(turnFrom, turnTo, turnProgress.value)
    val alpha: Float get() = lerp(alphaFrom, if (isFade && to != CardPlace.Open) 0F else 1F, progress.value)

    val currentPlace: CardPlace
        get() = when (val fraction = if (isFade) 0F else progress.value) {
            0F -> from
            1F -> to
            else -> CardPlace.Between(from, to, fraction)
        }

    fun placement(geometry: TableGeometry): CardPlacement = currentPlace.placement(geometry)

    suspend fun run() {
        if (motion == null) return
        if (motion.isFade) {
            alsoWithReducedMotion { progress.animateTo(1F, tween(motion.millis, easing = motion.easing)) }
            return
        }
        coroutineScope {
            launch { progress.animateTo(1F, tween(motion.millis, easing = motion.easing)) }
            launch { turnProgress.animateTo(1F, tween(motion.turnMillis, easing = motion.turnEasing)) }
        }
    }

    companion object {
        fun resting(place: CardPlace, isFaceUp: Boolean): CardMove {
            val turn = if (isFaceUp) 0F else 1F
            return CardMove(place, place, turn, turn, motion = null)
        }
    }
}

/** The times and easings from docs/redesign/REFERENCE.md. */
internal enum class CardMotion(
    val millis: Int,
    val easing: Easing,
    val turnMillis: Int = millis,
    val turnEasing: Easing = easing,
    val isFade: Boolean = false,
) {
    Opening(
        millis = 560,
        easing = CubicBezierEasing(0.3F, 0.35F, 0.05F, 1F),
        turnMillis = 403,
        turnEasing = CubicBezierEasing(0.35F, 0.2F, 0.3F, 1F),
    ),
    PuttingAway(millis = 340, easing = CubicBezierEasing(0.5F, 0F, 0.75F, 0.6F)),
    Returning(millis = 400, easing = CubicBezierEasing(0.4F, 0F, 0.2F, 1F), turnMillis = 320, turnEasing = EaseInOut),
    ReturningFromCup(millis = 360, easing = CubicBezierEasing(0.2F, 0.9F, 0.25F, 1F)),

    // With reduced motion
    FadingIn(millis = 160, easing = LinearEasing, isFade = true),
    FadingOut(millis = 140, easing = LinearEasing, isFade = true),
}

/**
 * Everything that decides where a card is on the screen. It changes when the screen turns or folds.
 *
 * @property fold Where a half-open phone folds. The table is then on the flat half, and an open card on both.
 */
@Immutable
internal data class TableGeometry(
    val screen: DpSize,
    val screenCornerRadius: Dp,
    val layout: TableLayout,
    val fold: Fold? = null,
) {
    companion object {
        /** Between the fold and the cards on the flat half. */
        private val FoldMargin = 14.dp

        fun of(screen: DpSize, insets: ScreenInsets, screenCornerRadius: Dp, cardCount: Int, fold: Fold?): TableGeometry {
            val usedFold = fold?.takeIf { it.dividesWindow(screen.height) }
            val bounds = insets.boundsIn(screen)
            val layout = if (usedFold == null) {
                TableLayout.of(bounds, cardCount)
            } else {
                TableLayout.of(bounds.copy(top = usedFold.bottom + FoldMargin), cardCount, tapsFrom = usedFold.bottom)
            }
            return TableGeometry(screen, screenCornerRadius, layout, usedFold)
        }
    }
}

/** How to draw a card of the size of the screen, so that it covers a certain place. */
@Immutable
internal data class CardPlacement(
    val center: DpOffset,
    val degrees: Float,
    val scaleX: Float,
    val scaleY: Float,
    val cornerRadius: Dp,
)

/** Somewhere a card can be. Holds no sizes, so a card stays right when the screen changes under it. */
@Immutable
internal sealed interface CardPlace {
    val position: Int? get() = null

    fun placement(geometry: TableGeometry): CardPlacement

    data object Open : CardPlace {
        override fun placement(geometry: TableGeometry) =
            CardPlacement(geometry.screen.center, degrees = 0F, scaleX = 1F, scaleY = 1F, geometry.screenCornerRadius)
    }

    /** On the table, exactly over the small card. One at the side keeps its sideways shape, so it never has to spin. */
    data class Slot(override val position: Int) : CardPlace {
        override fun placement(geometry: TableGeometry): CardPlacement {
            val slot = geometry.layout.slots[position]
            return smallCard(geometry, slot.center, slot.tilt, isSideways = slot.facing.isSideways)
        }
    }

    /** Where a Joker opens from when it is read again. */
    data object Middle : CardPlace {
        override fun placement(geometry: TableGeometry) = smallCard(geometry, geometry.layout.center)
    }

    data object Cup : CardPlace {
        override fun placement(geometry: TableGeometry) =
            CardPlacement(geometry.layout.center, degrees = -14F, scaleX = 0.09F, scaleY = 0.09F, geometry.screenCornerRadius)
    }

    /** Where a card comes back out of the cup, turned like the place it goes to. */
    data class OutOfCup(override val position: Int) : CardPlace {
        override fun placement(geometry: TableGeometry): CardPlacement {
            val slot = geometry.layout.slots[position]
            return smallCard(geometry, geometry.layout.center, slot.tilt, isSideways = slot.facing.isSideways, scale = 1.5F)
        }
    }

    data class Between(val from: CardPlace, val to: CardPlace, val fraction: Float) : CardPlace {
        override fun placement(geometry: TableGeometry): CardPlacement {
            val start = from.placement(geometry)
            val end = to.placement(geometry)
            return CardPlacement(
                center = lerp(start.center, end.center, fraction),
                degrees = lerp(start.degrees, end.degrees, fraction),
                scaleX = lerp(start.scaleX, end.scaleX, fraction),
                scaleY = lerp(start.scaleY, end.scaleY, fraction),
                cornerRadius = lerp(start.cornerRadius, end.cornerRadius, fraction),
            )
        }
    }
}

private fun smallCard(
    geometry: TableGeometry,
    center: DpOffset,
    degrees: Float = 0F,
    isSideways: Boolean = false,
    scale: Float = 1F,
): CardPlacement {
    val card = geometry.layout.cardSize
    val scaleX = (if (isSideways) card.height else card.width) / geometry.screen.width * scale
    val scaleY = (if (isSideways) card.width else card.height) / geometry.screen.height * scale
    // Both scales are about the same on an upright phone, where the cards have the shape of the screen.
    val cornerRadius = card.width * TableCardDefaults.CORNER_RADIUS * scale / ((scaleX + scaleY) / 2)
    return CardPlacement(center, degrees, scaleX, scaleY, cornerRadius)
}

private val DpSize.center: DpOffset get() = DpOffset(width / 2, height / 2)

private fun OpenCard.isSameCardAs(other: OpenCard?): Boolean =
    other != null && card == other.card && position == other.position
