package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import androidx.compose.ui.util.lerp
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.Cup
import com.delacrixmorgan.kingscup.ui.component.loud.CupState
import com.delacrixmorgan.kingscup.ui.component.loud.OneLineText
import com.delacrixmorgan.kingscup.ui.component.loud.RoundIconButton
import com.delacrixmorgan.kingscup.ui.component.loud.drawCrown
import com.delacrixmorgan.kingscup.ui.component.loud.fitText
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_title
import kingscup.composeapp.generated.resources.ic_book
import kingscup.composeapp.generated.resources.ic_undo
import kingscup.composeapp.generated.resources.table_buttonNewGame
import kingscup.composeapp.generated.resources.table_buttonUndo
import kingscup.composeapp.generated.resources.table_cardsLeft
import kingscup.composeapp.generated.resources.table_gameOver
import org.jetbrains.compose.resources.stringResource

/** How the ending is arranged, and the smallest space it is made for. More space only moves its parts further apart. */
internal enum class EndingArrangement(val size: DpSize) {
    /** The text above and below the cup. */
    Tall(DpSize(350.dp, 716.dp)),

    /** The text on either side of the cup. */
    Wide(DpSize(716.dp, 340.dp)),

    /** The cup and the buttons beside each other on the flat half. The text is on the [EndingScoreboard]. */
    HalfOpen(DpSize(660.dp, 260.dp));

    fun scaleFor(space: DpSize): Float = minOf(space.width / size.width, space.height / size.height, MAX_SCALE)

    companion object {
        private const val MAX_SCALE = 2.1F

        fun of(space: DpSize, isHalfOpen: Boolean): EndingArrangement = when {
            isHalfOpen -> HalfOpen
            Wide.scaleFor(space) > Tall.scaleFor(space) -> Wide
            else -> Tall
        }
    }
}

/**
 * What is left once the cards are swept into the cup: the cup spilling over, and for both sides of the table what to do now.
 *
 * @param bounds The part of the screen without a camera or system buttons.
 * @param isNew Brings everything in with a movement. False for a game that was over already when the app opened.
 */
@Composable
internal fun TableEnding(
    geometry: TableGeometry,
    bounds: DpRect,
    cardsLeft: Int,
    cup: CupState,
    isNew: Boolean,
    onUndo: () -> Unit,
    onStartNewGame: () -> Unit,
    onOpenDecks: () -> Unit,
) {
    // Undo and a new game change the count just before the ending goes away
    val finalCount = remember { cardsLeft }
    val clock = remember { Animatable(if (isNew) 0F else ENTRANCE_MILLIS.toFloat()) }
    LaunchedEffect(clock) { clock.animateTo(ENTRANCE_MILLIS.toFloat(), tween(ENTRANCE_MILLIS, easing = LinearEasing)) }
    /** From 0 to 1 while the entrance runs. Read this only while drawing. */
    fun progress(delay: Int, duration: Int): Float = ((clock.value - delay) / duration).coerceIn(0F, 1F)

    EndingCrowns(bounds, progress = { index -> PopEasing.transform(progress(CROWN_STAGGER_MILLIS * index, POP_MILLIS)) })

    val fade = Modifier.graphicsLayer { alpha = FadeEasing.transform(progress(FADE_DELAY_MILLIS, FADE_MILLIS)) }
    val pop = Modifier.graphicsLayer {
        // Lands from the swelling of the sweep: wide and flat first, then its own shape
        val pop = progress(delay = 0, POP_MILLIS)
        if (pop < POP_PEAK) {
            val up = PopEasing.transform(pop / POP_PEAK)
            scaleX = lerp(0.9F, 1.12F, up)
            scaleY = lerp(0.9F, 0.94F, up)
        } else {
            val down = PopEasing.transform((pop - POP_PEAK) / (1F - POP_PEAK))
            scaleX = lerp(1.12F, 1F, down)
            scaleY = lerp(0.94F, 1F, down)
        }
    }

    if (geometry.fold != null) EndingScoreboard(bounds.copy(bottom = geometry.fold.top), finalCount, fade)

    val space = if (geometry.fold != null) geometry.layout.bounds else bounds
    val arrangement = EndingArrangement.of(space.size, isHalfOpen = geometry.fold != null)
    val scale = arrangement.scaleFor(space.size)
    ScaledInside(space, scale, space.size / scale) {
        when (arrangement) {
            EndingArrangement.Tall -> Box(Modifier.fillMaxSize()) {
                ForBothSides {
                    EndingHalf(finalCount, onStartNewGame, Modifier.align(Alignment.BottomCenter).padding(bottom = HalfMargin).then(fade))
                }
                Cup(cup, Modifier.align(Alignment.Center).size(CupWidth, CupHeight).then(pop))
                UndoButton(onUndo, Modifier.align(Alignment.CenterStart).padding(start = 33.dp))
                DecksButton(onOpenDecks, Modifier.align(Alignment.CenterEnd).padding(end = 33.dp))
            }
            EndingArrangement.Wide -> Box(Modifier.fillMaxSize()) {
                ForBothSides {
                    EndingHalf(finalCount, onStartNewGame, Modifier.align(Alignment.CenterStart).padding(start = 24.dp).then(fade))
                }
                // The buttons don't fit beside the cup here, so they are below it
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Cup(cup, Modifier.size(CupWidth, CupHeight).then(pop))
                    Row(Modifier.padding(top = 17.dp), Arrangement.spacedBy(18.dp)) {
                        UndoButton(onUndo)
                        DecksButton(onOpenDecks)
                    }
                }
            }
            EndingArrangement.HalfOpen -> Row(
                Modifier.fillMaxSize(),
                Arrangement.Center,
                Alignment.CenterVertically,
            ) {
                UndoButton(onUndo)
                Cup(cup, Modifier.padding(start = 44.dp, end = 24.dp).size(CupWidth, CupHeight).then(pop))
                NewGameButton(onStartNewGame, fade)
                DecksButton(onOpenDecks, Modifier.padding(start = 24.dp))
            }
        }
    }
}

@Composable
private fun UndoButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    RoundIconButton(
        icon = Res.drawable.ic_undo,
        contentDescription = stringResource(Res.string.table_buttonUndo),
        containerColor = MaterialTheme.loudColors.tableButton,
        contentColor = MaterialTheme.loudColors.onTable,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun DecksButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    RoundIconButton(
        icon = Res.drawable.ic_book,
        contentDescription = stringResource(Res.string.deck_title),
        containerColor = MaterialTheme.loudColors.tableButton,
        contentColor = MaterialTheme.loudColors.onTable,
        onClick = onClick,
        modifier = modifier,
    )
}

/** The same crowns as on the table, but larger and out in the corners, where the cards were. */
@Composable
private fun EndingCrowns(bounds: DpRect, progress: (index: Int) -> Float) {
    val color = MaterialTheme.loudColors.crown
    Canvas(Modifier.fillMaxSize()) {
        val scale = (minOf(size.width, size.height) / 360.dp.toPx()).coerceIn(0.95F, 1.7F)
        val inset = 40.dp * scale
        val left = (bounds.left + inset).toPx()
        val top = (bounds.top + inset).toPx()
        val right = (bounds.right - inset).toPx()
        val bottom = (bounds.bottom - inset).toPx()
        val centers = listOf(Offset(left, top), Offset(right, top), Offset(right, bottom), Offset(left, bottom))
        repeat(Game.KINGS) { index ->
            val width = 40.dp.toPx() * scale * progress(index)
            if (width > 0F) drawCrown(centers[index], width, degrees = -45F + 90F * index, fill = color, outline = color)
        }
    }
}

@Composable
private fun EndingHalf(cardsLeft: Int, onStartNewGame: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.size(HalfWidth, HalfHeight), Arrangement.Center, Alignment.CenterHorizontally) {
        GameOverTitle(size = 58.dp, space = DpSize(236.dp, 136.dp))
        OneLineText(
            text = stringResource(Res.string.table_cardsLeft, cardsLeft.toString()),
            style = loudType.settingsRow,
            color = MaterialTheme.loudColors.onTable,
            modifier = Modifier.padding(top = 8.dp, bottom = 14.dp).heightIn(max = 24.dp),
        )
        NewGameButton(onStartNewGame)
    }
}

/** As big as it gets already, so it doesn't follow the text size of the phone. Gets smaller when it doesn't fit its [space]. */
@Composable
internal fun GameOverTitle(size: Dp, space: DpSize) {
    val style = loudType.gameOver
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val text = stringResource(Res.string.table_gameOver)
    val title = remember(text, style, size, space, density, measurer) {
        with(density) {
            measurer.fitText(
                text = text,
                style = style.copy(fontSize = size.toSp(), textAlign = TextAlign.Center),
                maxWidth = space.width.roundToPx(),
                maxHeight = space.height.roundToPx(),
            )
        }
    }
    Text(
        text = title.text,
        modifier = Modifier.width(with(density) { title.width.toDp() }),
        color = MaterialTheme.loudColors.onTable,
        style = title.style,
        overflow = TextOverflow.Visible,
    )
}

@Composable
internal fun NewGameButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.loudColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (isPressed) 0.96F else 1F)
    Box(
        modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .height(56.dp)
            .widthIn(max = ButtonWidth)
            .focusRing(CircleShape)
            .clip(CircleShape)
            .background(colors.mainButton)
            .clickable(interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        OneLineText(
            text = stringResource(Res.string.table_buttonNewGame),
            // Like the title, so that long translations still fit when the phone has large text
            style = loudType.taunt.copy(fontSize = with(LocalDensity.current) { 21.dp.toSp() }),
            color = colors.onMainButton,
        )
    }
}

private val HalfWidth = 250.dp
private val HalfHeight = 236.dp
private val HalfMargin = 26.dp
private val CupWidth = 136.dp
private val CupHeight = 178.dp
private val ButtonWidth = 220.dp // Stays clear of the crowns

private const val POP_MILLIS = 500
private const val POP_PEAK = 0.4F
private const val CROWN_STAGGER_MILLIS = 70
private const val FADE_DELAY_MILLIS = 100
private const val FADE_MILLIS = 400
private const val ENTRANCE_MILLIS = POP_MILLIS + CROWN_STAGGER_MILLIS * (Game.KINGS - 1)
private val PopEasing = CubicBezierEasing(0.3F, 1.5F, 0.5F, 1F)
private val FadeEasing = CubicBezierEasing(0.2F, 0.9F, 0.25F, 1F)
