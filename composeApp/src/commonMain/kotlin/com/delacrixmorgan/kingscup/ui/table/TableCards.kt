package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.delacrixmorgan.kingscup.theme.color.Tones
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.ui.component.loud.cardBackSplit
import com.delacrixmorgan.kingscup.ui.component.loud.notReadAloud
import com.delacrixmorgan.kingscup.ui.motion.alsoWithReducedMotion
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import com.delacrixmorgan.kingscup.ui.motion.withMotion
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.table_card
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

internal object TableCardDefaults {
    /** Relative to the width of the card. */
    const val CORNER_RADIUS = 0.166F
    val Outline = 1.5.dp
    val Lift = 10.dp
}

/**
 * The cards around the edge, face down. Tapping one pulls it. After a long press the finger can also skim along the
 * cards: the one under it lifts up, and letting go pulls that one. Letting go in the middle pulls none.
 *
 * @param gaps The places without a card.
 * @param deals A new number deals the cards from the middle. With 0 they are there already.
 * @param isSweeping Sends the cards into the cup in the middle, one after the other. Ends with [onSwept].
 * @param middle What the cards lie around.
 */
@Composable
internal fun TableCards(
    layout: TableLayout,
    gaps: Set<Int>,
    deals: Int,
    isSweeping: Boolean,
    onSwept: () -> Unit,
    onPull: (Int) -> Unit,
    modifier: Modifier = Modifier,
    middle: @Composable () -> Unit,
) {
    val colors = MaterialTheme.loudColors
    val density = LocalDensity.current
    val art = remember(layout.cardSize, density) { CardBackArt(with(density) { layout.cardSize.toSize() }) }
    val label = stringResource(Res.string.table_card)
    val currentGaps by rememberUpdatedState(gaps)
    val currentOnPull by rememberUpdatedState(onPull)
    val interactionSources = remember(layout.slots.size) { List(layout.slots.size) { MutableInteractionSource() } }

    val dealDuration = DEAL_MILLIS + DEAL_STAGGER_MILLIS * layout.slots.lastIndex
    val dealClock = remember(deals) { Animatable(if (deals == 0) dealDuration.toFloat() else 0F) }
    val isMotionReduced = isMotionReduced()
    LaunchedEffect(dealClock) {
        withMotion(isMotionReduced) { dealClock.animateTo(dealDuration.toFloat(), tween(dealDuration, easing = LinearEasing)) }
    }

    val cardsLeft = layout.slots.indices.filter { it !in gaps }
    val sweepClock = remember(isSweeping) { Animatable(0F) }
    val fadeOut = remember(isSweeping) { Animatable(1F) } // Instead of the sweep
    val currentOnSwept by rememberUpdatedState(onSwept)
    LaunchedEffect(sweepClock) {
        if (isSweeping) {
            if (isMotionReduced) {
                alsoWithReducedMotion { fadeOut.animateTo(0F, tween(SWEEP_FADE_MILLIS)) }
                currentOnSwept()
                return@LaunchedEffect
            }
            // The cup needs its time too when there are only a few cards
            val duration = maxOf(SWEEP_MILLIS + SWEEP_STAGGER_MILLIS * cardsLeft.lastIndex, SWELL_MILLIS)
            sweepClock.animateTo(duration.toFloat(), tween(duration, easing = LinearEasing))
            currentOnSwept()
        }
    }

    val isDealing by remember(dealClock) { derivedStateOf { dealClock.value < dealDuration } }

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(layout, interactionSources) {
                detectSkims(
                    interactionSources = interactionSources,
                    cardAt = { finger -> layout.cardAt(DpOffset(finger.x.toDp(), finger.y.toDp())) { it !in currentGaps } },
                    onPull = { currentOnPull(it) },
                )
            }
            .pointerInput(layout) {
                // Taps on a card never get here, so this is for the gaps.
                detectTapGestures { tap ->
                    layout.cardNear(DpOffset(tap.x.toDp(), tap.y.toDp())) { it !in currentGaps }?.let(currentOnPull)
                }
            },
        contentAlignment = AbsoluteAlignment.TopLeft, // Where the slots are measured from, in every language
    ) {
        // First, so the Tab key starts in the middle and doesn't have to go past all the cards. It only lies on top of them
        // while they come out of the cup or go into it.
        Box(Modifier.fillMaxSize().zIndex(if (isSweeping || isDealing) 1F else 0F), AbsoluteAlignment.TopLeft) { middle() }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = fadeOut.value }
                .semantics { isTraversalGroup = true }
                .notReadAloud(layout.slots.size),
            contentAlignment = AbsoluteAlignment.TopLeft,
        ) {
            cardsLeft.forEachIndexed { index, position ->
                // Only counts during the sweep, so that pulling a card leaves the others as they are
                val sweepOrder = if (isSweeping) index else 0
                key(position) {
                    TableCard(
                        position = position,
                        layout = layout,
                        art = art,
                        tones = colors.cardBack,
                        outline = colors.table.upper,
                        label = label,
                        dealClock = dealClock,
                        sweepClock = sweepClock,
                        sweepOrder = sweepOrder,
                        interactionSource = interactionSources[position],
                        onPull = onPull,
                    )
                }
            }
        }
    }
}

@Composable
private fun TableCard(
    position: Int,
    layout: TableLayout,
    art: CardBackArt,
    tones: Tones,
    outline: Color,
    label: String,
    dealClock: Animatable<Float, AnimationVector1D>,
    sweepClock: Animatable<Float, AnimationVector1D>,
    sweepOrder: Int,
    interactionSource: MutableInteractionSource,
    onPull: (Int) -> Unit,
) {
    val slot = layout.slots[position]
    Spacer(
        Modifier
            .absoluteOffset(slot.center.x - layout.cardSize.width / 2, slot.center.y - layout.cardSize.height / 2)
            .graphicsLayer {
                val elapsed = (dealClock.value - DEAL_STAGGER_MILLIS * position) / DEAL_MILLIS
                val dealt = DealEasing.transform(elapsed.coerceIn(0F, 1F))
                val sweepElapsed = (sweepClock.value - SWEEP_STAGGER_MILLIS * sweepOrder) / SWEEP_MILLIS
                val swept = SweepEasing.transform(sweepElapsed.coerceIn(0F, 1F))
                val toCenter = 1F - dealt + swept
                translationX = (layout.center.x - slot.center.x).toPx() * toCenter
                translationY = (layout.center.y - slot.center.y).toPx() * toCenter
                rotationZ = slot.degrees - 120F * (1F - dealt) + slot.sweepTurn * swept
                scaleX = 0.7F + 0.3F * dealt - 0.65F * swept
                scaleY = scaleX
                alpha = if (sweepElapsed >= 1F) 0F else dealt
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .size(layout.cardSize)
            .clickable(interactionSource, indication = LiftIndication, role = Role.Button) { onPull(position) }
            .semantics {
                contentDescription = label.replace("%1\$s", (position + 1).toString())
                traversalIndex = position.toFloat() // Around the table, not from side to side
            }
            .drawBehind { drawCardBack(art, tones, outline) }
    )
}

/**
 * Follows a finger that stays down on the cards for as long as a long press, and lifts whichever card it is on. From then
 * on the cards themselves no longer get the touch, so the one that was pressed first lets go.
 */
private suspend fun PointerInputScope.detectSkims(
    interactionSources: List<MutableInteractionSource>,
    cardAt: (Offset) -> Int?,
    onPull: (Int) -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    if (cardAt(down.position) == null) return@awaitEachGesture

    var finger = down.position
    val endedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) break
            finger = change.position
        }
    }
    if (endedEarly != null) return@awaitEachGesture

    val lifted = LiftedCard(interactionSources)
    var pulled: Int? = null
    try {
        lifted.moveTo(cardAt(finger))
        while (true) {
            val changes = awaitPointerEvent(PointerEventPass.Initial).changes
            val change = changes.firstOrNull { it.id == down.id } ?: break
            // Not when the system takes over the touch, for example to go back
            if (change.changedToUp()) pulled = cardAt(change.position)
            changes.forEach { it.consume() }
            if (!change.pressed) break
            lifted.moveTo(cardAt(change.position))
        }
    } finally {
        lifted.moveTo(null)
    }
    pulled?.let(onPull)
}

/** The card under a skimming finger. For the card that is the same as a mouse hovering over it. */
private class LiftedCard(private val interactionSources: List<MutableInteractionSource>) {
    private var position: Int? = null
    private var hover = HoverInteraction.Enter()

    fun moveTo(newPosition: Int?) {
        if (newPosition == position) return
        position?.let { interactionSources[it].tryEmit(HoverInteraction.Exit(hover)) }
        position = newPosition
        if (newPosition != null) {
            hover = HoverInteraction.Enter()
            interactionSources[newPosition].tryEmit(hover)
        }
    }
}

/** Every card ends up turned by 200°, and goes there the short way round. */
private val TableSlot.sweepTurn: Float get() = (200F - degrees + 540F) % 360F - 180F

/** The shapes of a small card, which all of them share. */
private class CardBackArt(val size: Size) {
    val cornerRadius = CornerRadius(size.width * TableCardDefaults.CORNER_RADIUS)
    val lower: Path = Path.combine(
        operation = PathOperation.Intersect,
        path1 = Path().apply { addRoundRect(RoundRect(size.toRect(), cornerRadius)) },
        path2 = cardBackSplit(size),
    )
}

private fun DrawScope.drawCardBack(art: CardBackArt, tones: Tones, outline: Color) {
    // Keeps cards apart where they overlap in the corners
    val margin = TableCardDefaults.Outline.toPx()
    drawRoundRect(
        color = outline,
        topLeft = Offset(-margin, -margin),
        size = Size(art.size.width + margin * 2, art.size.height + margin * 2),
        cornerRadius = CornerRadius(art.cornerRadius.x + margin),
    )
    drawRoundRect(tones.upper, size = art.size, cornerRadius = art.cornerRadius)
    drawPath(art.lower, tones.lower)
}

/** Slides a card towards the middle of the table while it is touched, skimmed, hovered over or focused. */
private object LiftIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = LiftNode(interactionSource)
    override fun hashCode(): Int = -1
    override fun equals(other: Any?): Boolean = other === this
}

private class LiftNode(private val interactionSource: InteractionSource) : Modifier.Node(), DrawModifierNode {
    private val lift = Animatable(0F)

    override fun onAttach() {
        coroutineScope.launch {
            var active = 0
            interactionSource.interactions.collectLatest { interaction ->
                when (interaction) {
                    is PressInteraction.Press, is HoverInteraction.Enter, is FocusInteraction.Focus -> active++
                    is PressInteraction.Release, is PressInteraction.Cancel, is HoverInteraction.Exit, is FocusInteraction.Unfocus -> active--
                }
                lift.animateTo(if (active > 0) 1F else 0F, tween(LIFT_MILLIS, easing = LiftEasing))
            }
        }
    }

    override fun ContentDrawScope.draw() {
        translate(top = -TableCardDefaults.Lift.toPx() * lift.value) { this@draw.drawContent() }
    }
}

private const val DEAL_MILLIS = 420
private const val DEAL_STAGGER_MILLIS = 7
private val DealEasing = CubicBezierEasing(0.2F, 0.9F, 0.25F, 1F)

private const val SWEEP_MILLIS = 460
private const val SWEEP_STAGGER_MILLIS = 11
private val SweepEasing = CubicBezierEasing(0.55F, 0F, 0.8F, 0.5F)

private const val SWEEP_FADE_MILLIS = 250 // As the text in the middle

private const val LIFT_MILLIS = 180
private val LiftEasing = CubicBezierEasing(0.2F, 0.8F, 0.2F, 1F)
