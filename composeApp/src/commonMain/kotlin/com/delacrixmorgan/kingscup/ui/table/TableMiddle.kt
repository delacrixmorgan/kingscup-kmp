package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.width
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.StillEmoji
import com.delacrixmorgan.kingscup.ui.component.loud.Cup
import com.delacrixmorgan.kingscup.ui.component.loud.CupState
import com.delacrixmorgan.kingscup.ui.component.loud.LoudNumber
import com.delacrixmorgan.kingscup.ui.component.loud.OneLineText
import com.delacrixmorgan.kingscup.ui.component.loud.RoundIconButton
import com.delacrixmorgan.kingscup.ui.component.loud.coveredBySomething
import com.delacrixmorgan.kingscup.ui.component.loud.describe
import com.delacrixmorgan.kingscup.ui.component.loud.drawCrown
import com.delacrixmorgan.kingscup.ui.component.loud.spokenKings
import com.delacrixmorgan.kingscup.ui.component.loud.text
import com.delacrixmorgan.kingscup.ui.decks.displayName
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_title
import kingscup.composeapp.generated.resources.ic_book
import kingscup.composeapp.generated.resources.ic_undo
import kingscup.composeapp.generated.resources.table_buttonRandomCard
import kingscup.composeapp.generated.resources.table_buttonUndo
import kingscup.composeapp.generated.resources.table_cardsLeft
import kingscup.composeapp.generated.resources.table_jokerInPlay
import kingscup.composeapp.generated.resources.table_left
import kingscup.composeapp.generated.resources.table_pullAnyCard
import kingscup.composeapp.generated.resources.table_tauntEight
import kingscup.composeapp.generated.resources.table_tauntFive
import kingscup.composeapp.generated.resources.table_tauntFour
import kingscup.composeapp.generated.resources.table_tauntNine
import kingscup.composeapp.generated.resources.table_tauntOne
import kingscup.composeapp.generated.resources.table_tauntSeven
import kingscup.composeapp.generated.resources.table_tauntSix
import kingscup.composeapp.generated.resources.table_tauntTen
import kingscup.composeapp.generated.resources.table_tauntThree
import kingscup.composeapp.generated.resources.table_tauntTwo
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The four crowns around the middle of the table, one for each King. */
@Composable
internal fun TableCrowns(layout: TableLayout, kingsPulled: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.loudColors
    Canvas(modifier.fillMaxSize()) {
        val left = (layout.bounds.left + layout.cornerInset).toPx()
        val top = (layout.bounds.top + layout.cornerInset).toPx()
        val right = (layout.bounds.right - layout.cornerInset).toPx()
        val bottom = (layout.bounds.bottom - layout.cornerInset).toPx()
        listOf(
            Offset(left, top) to -45F,
            Offset(right, top) to 45F,
            Offset(right, bottom) to 135F,
            Offset(left, bottom) to -135F,
        ).forEachIndexed { index, (center, degrees) ->
            val isPulled = index < kingsPulled
            drawCrown(
                center = center,
                width = 27.dp.toPx() * (layout.cardSize.height / 62.dp),
                degrees = degrees,
                fill = if (isPulled) colors.crown else null,
                outline = if (isPulled) colors.crown else colors.emptyCrown,
            )
        }
    }
}

/** How the middle of the table is arranged. Drawn at this [size], then scaled to the space that the cards leave. */
internal enum class MiddleArrangement(val size: DpSize) {
    /** The text above and below the cup. */
    Tall(DpSize(208.dp, 600.dp)),

    /** The text on either side of the cup, still for both sides of the table. */
    Wide(DpSize(600.dp, 212.dp)),

    /** Only the cup and its buttons, for the flat half of a half-open phone. The text is on the [Scoreboard]. */
    HalfOpen(DpSize(260.dp, 152.dp));

    fun scaleFor(space: DpSize): Float = minOf(space.width / size.width, space.height / size.height, MAX_SCALE)

    companion object {
        private const val MAX_SCALE = 2.1F

        fun of(space: DpSize, isHalfOpen: Boolean): MiddleArrangement = when {
            isHalfOpen -> HalfOpen
            Wide.scaleFor(space) > Tall.scaleFor(space) -> Wide
            else -> Tall
        }
    }
}

/**
 * Everything between the cards: the cup, and around it the same text for both sides of the table.
 *
 * @param drops A new number makes the cup react to a card that landed in it.
 * @param isSweeping Leaves only the cup, which swells while the last cards go into it.
 */
@Composable
internal fun TableMiddle(
    arrangement: MiddleArrangement,
    game: Game,
    deck: Deck,
    cup: CupState,
    drops: Int,
    isSweeping: Boolean,
    onPullRandom: () -> Unit,
    onUndo: () -> Unit,
    onReadJokerAgain: (joker: GameCard, isUpsideDown: Boolean) -> Unit,
    onOpenDecks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fade = Modifier.fadedOut(isSweeping)
    // A screen reader starts here, instead of going past all the cards first
    Box(modifier.size(arrangement.size).semantics { isTraversalGroup = true; traversalIndex = -1F }) {
        when (arrangement) {
            MiddleArrangement.Tall -> ForBothSides { isUpsideDown ->
                Column(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = HalfMargin).height(HalfHeight).then(fade),
                    Arrangement.Center,
                    Alignment.CenterHorizontally,
                ) {
                    Jokers(game, deck, JokerSize.Tall, { onReadJokerAgain(it, isUpsideDown) }, Modifier.padding(bottom = 10.dp))
                    GameStatus(game, deck)
                }
            }
            MiddleArrangement.Wide -> ForBothSides {
                Column(
                    Modifier.align(Alignment.CenterStart).width(WideTextWidth).then(fade),
                    Arrangement.Center,
                    Alignment.CenterHorizontally,
                ) { GameStatus(game, deck) }
            }
            MiddleArrangement.HalfOpen -> Unit
        }
        CupButton(cup, drops, isSweeping, enabled = !game.isOver, onPullRandom, Modifier.align(Alignment.Center))
        if (arrangement == MiddleArrangement.Wide) {
            // On top of the cup, which they almost touch
            ForBothSides { isUpsideDown ->
                Jokers(game, deck, JokerSize.Wide, { onReadJokerAgain(it, isUpsideDown) }, Modifier.align(Alignment.BottomCenter).then(fade))
            }
        }
        val buttonMargin = if (arrangement == MiddleArrangement.HalfOpen) 0.dp else arrangement.size.width / 2 - ButtonReach
        RoundIconButton(
            icon = Res.drawable.ic_undo,
            contentDescription = stringResource(Res.string.table_buttonUndo),
            containerColor = MaterialTheme.loudColors.tableButton,
            contentColor = MaterialTheme.loudColors.onTable,
            onClick = onUndo,
            enabled = game.canUndo && !isSweeping,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = buttonMargin).then(fade),
        )
        RoundIconButton(
            icon = Res.drawable.ic_book,
            contentDescription = stringResource(Res.string.deck_title),
            containerColor = MaterialTheme.loudColors.tableButton,
            contentColor = MaterialTheme.loudColors.onTable,
            onClick = onOpenDecks,
            enabled = !isSweeping,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = buttonMargin).then(fade),
        )
    }
}

/** Everything except the cup makes way for the sweep. */
@Composable
internal fun Modifier.fadedOut(isSweeping: Boolean): Modifier {
    val alpha by animateFloatAsState(if (isSweeping) 0F else 1F, tween(TEXT_FADE_MILLIS))
    return graphicsLayer { this.alpha = alpha }
}

/** Says everything twice, for the people on either side of the table. A screen reader and the Tab key only need one of the two. */
@Composable
internal fun BoxScope.ForBothSides(content: @Composable BoxScope.(isUpsideDown: Boolean) -> Unit) {
    Box(Modifier.matchParentSize().rotate(180F).coveredBySomething()) { content(true) }
    Box(Modifier.matchParentSize()) { content(false) }
}

/**
 * Puts something in the middle of [bounds], larger or smaller than it was drawn. The density does the scaling, so text
 * stays sharp.
 */
@Composable
internal fun ScaledInside(bounds: DpRect, scale: Float, size: DpSize, content: @Composable () -> Unit) {
    if (!(scale > 0F)) return // No space left, and fitting text at a scale of 0 never ends
    val density = LocalDensity.current
    Box(
        Modifier.absoluteOffset(bounds.left, bounds.top).size(bounds.width, bounds.height),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
            Box(Modifier.requiredSize(size)) { content() }
        }
    }
}

/** How many cards are left, what to do, and with which deck. */
@Composable
private fun GameStatus(game: Game, deck: Deck) {
    val color = MaterialTheme.loudColors.onTable
    CardsLeft(game.cardsLeft, color, kingsPulled = game.kingsPulled)
    OneLineText(
        text = stringResource(game.taunt),
        style = loudType.taunt,
        color = color,
        modifier = Modifier.padding(top = 12.dp).heightIn(max = 34.dp),
    )
    OneLineText(
        text = deck.displayName(),
        style = loudType.settingsRow.copy(fontSize = 15.sp),
        color = color.copy(alpha = 0.85F),
        modifier = Modifier.padding(top = 4.dp).widthIn(max = 124.dp).heightIn(max = 24.dp),
    )
}

/**
 * The big number, with a small word at its top corner that doesn't push it out of the middle.
 *
 * @param kingsPulled For a screen reader, which also says when this or the number changes. Null when something else tells it.
 * @param wordWidth The space beside the number. Longer words get smaller, so they stay clear of the cards.
 */
@Composable
internal fun CardsLeft(
    cardsLeft: Int,
    color: Color,
    kingsPulled: Int? = null,
    size: Dp = 96.dp,
    wordStyle: TextStyle = loudType.settingsRow,
    wordOffset: DpOffset = DpOffset(3.dp, 2.dp),
    wordWidth: Dp = 55.dp,
) {
    val description = stringResource(Res.string.table_cardsLeft, cardsLeft.toString())
    val kings = kingsPulled?.let { spokenKings(it) }
    Box(
        Modifier.clearAndSetSemantics {
            describe(description, state = kings)
            liveRegion = LiveRegionMode.Polite
        }
    ) {
        LoudNumber(cardsLeft.toString(), size, color, loudType.cardsLeft)
        OneLineText(
            text = stringResource(Res.string.table_left),
            style = wordStyle.copy(lineHeight = 1.em),
            color = color,
            modifier = Modifier.align(Alignment.TopEnd).layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = wordWidth.roundToPx()))
                val gap = wordOffset.x.roundToPx()
                layout(0, 0) {
                    placeable.place(if (layoutDirection == LayoutDirection.Ltr) gap else -gap - placeable.width, wordOffset.y.roundToPx())
                }
            },
        )
    }
}

/** @property touch Everything within this size reacts to a tap, which is never less than 48 dp. */
internal enum class JokerSize(val touch: Dp, val button: Dp, val emoji: Dp) {
    Tall(touch = 48.dp, button = 44.dp, emoji = 24.dp),
    Wide(touch = 48.dp, button = 38.dp, emoji = 21.dp),
    Scoreboard(touch = 60.dp, button = 56.dp, emoji = 32.dp),
}

/** The Jokers that still count, to read them again. */
@Composable
internal fun Jokers(game: Game, deck: Deck, size: JokerSize, onReadAgain: (GameCard) -> Unit, modifier: Modifier = Modifier) {
    if (game.jokersInPlay.isEmpty()) return
    Row(modifier) {
        game.jokersInPlay.forEach { joker -> JokerButton(joker, deck, size, onClick = { onReadAgain(joker) }) }
    }
}

@Composable
private fun JokerButton(joker: GameCard, deck: Deck, size: JokerSize, onClick: () -> Unit) {
    val rule = deck.ruleFor(joker).text()
    val description = stringResource(Res.string.table_jokerInPlay, rule.label)
    Box(
        Modifier
            .size(size.touch)
            .focusRing(RoundedCornerShape(15.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .padding((size.touch - size.button) / 2)
            .clip(RoundedCornerShape(13.dp))
            .background(MaterialTheme.loudColors.tableButton),
        contentAlignment = Alignment.Center,
    ) {
        StillEmoji(rule.emoji, fontSize = with(LocalDensity.current) { size.emoji.toSp() })
    }
}

@Composable
private fun CupButton(
    cup: CupState,
    drops: Int,
    isSweeping: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (isPressed) 0.95F else 1F)
    val isMotionReduced = isMotionReduced()
    val swell by animateFloatAsState(if (isSweeping && !isMotionReduced) 1.3F else 1F, tween(SWELL_MILLIS, easing = SwellEasing))
    val squash = remember { Animatable(0F) }
    LaunchedEffect(drops) {
        if (drops > 0 && !isMotionReduced) {
            squash.snapTo(0F)
            squash.animateTo(
                targetValue = 0F,
                animationSpec = keyframes {
                    durationMillis = SQUASH_MILLIS
                    0F at 0 using SquashEasing
                    1F at SQUASH_MILLIS * 2 / 5 using SquashEasing
                },
            )
        }
    }
    val description = stringResource(Res.string.table_buttonRandomCard)
    Box(
        modifier
            .size(width = 96.dp, height = 126.dp)
            .focusRing(RoundedCornerShape(18.dp))
            .clickable(interactionSource, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .graphicsLayer {
                scaleX = pressScale * swell * (1F + 0.1F * squash.value)
                scaleY = pressScale * swell * (1F - 0.1F * squash.value)
            }
    ) {
        Cup(cup)
    }
}

/** Gets more daring as the cards run out, every five cards. */
internal val Game.taunt: StringResource
    get() = when {
        !isStarted -> Res.string.table_pullAnyCard
        else -> taunts[(pulled.size / 5).coerceAtMost(taunts.lastIndex)]
    }

private val taunts = listOf(
    Res.string.table_tauntOne,
    Res.string.table_tauntTwo,
    Res.string.table_tauntThree,
    Res.string.table_tauntFour,
    Res.string.table_tauntFive,
    Res.string.table_tauntSix,
    Res.string.table_tauntSeven,
    Res.string.table_tauntEight,
    Res.string.table_tauntNine,
    Res.string.table_tauntTen,
)

/** From the middle of the cup to the far side of the button beside it. */
private val ButtonReach: Dp = 101.dp
private val WideTextWidth: Dp = 190.dp
private val HalfHeight: Dp = 206.dp
private val HalfMargin: Dp = 18.dp

private const val TEXT_FADE_MILLIS = 250
internal const val SWELL_MILLIS = 620
private val SwellEasing = CubicBezierEasing(0.3F, 0F, 0.3F, 1F)
private const val SQUASH_MILLIS = 360
private val SquashEasing = CubicBezierEasing(0.34F, 1.56F, 0.64F, 1F)
