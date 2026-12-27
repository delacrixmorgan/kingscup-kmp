package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.nav.CloseOnBack
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.adaptive.cameraInsets
import com.delacrixmorgan.kingscup.ui.adaptive.currentFold
import com.delacrixmorgan.kingscup.ui.adaptive.rememberScreenCornerRadius
import com.delacrixmorgan.kingscup.ui.component.loud.LoudConfetti
import com.delacrixmorgan.kingscup.ui.component.loud.ScreenInsets
import com.delacrixmorgan.kingscup.ui.component.loud.coveredBySomething
import com.delacrixmorgan.kingscup.ui.component.loud.loudBackground
import com.delacrixmorgan.kingscup.ui.component.loud.rememberCupState
import com.delacrixmorgan.kingscup.ui.keyboard.OnMainKey
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import com.delacrixmorgan.kingscup.ui.motion.withMotion
import kotlin.random.Random

/** @param isCovered There is a sheet over the table, which takes the back gesture. */
@Composable
fun TableRoot(viewModel: TableViewModel, isCovered: Boolean, onOpenDecks: () -> Unit, onEditCard: (GameCard) -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // A card that is open takes the back gesture. On the table it leaves the app, with the game saved.
    val isCardOpen = (uiState as? TableUiState.Playing)?.openCard != null
    CloseOnBack(layers = if (!isCovered && isCardOpen) 1 else 0, onBack = viewModel::putAway)
    TableScreen(
        uiState = uiState,
        onPull = viewModel::pull,
        onPullRandom = viewModel::pullRandom,
        onPutAway = viewModel::putAway,
        onUndo = viewModel::undo,
        onReadJokerAgain = viewModel::readJokerAgain,
        onStartNewGame = viewModel::startNewGame,
        onOpenDecks = onOpenDecks,
        onEditCard = onEditCard,
        isCovered = isCovered,
    )
}

@Composable
fun TableScreen(
    uiState: TableUiState,
    onPull: (position: Int) -> Unit,
    onPullRandom: () -> Unit,
    onPutAway: () -> Unit,
    onUndo: () -> Unit,
    onReadJokerAgain: (joker: GameCard, isUpsideDown: Boolean) -> Unit,
    onStartNewGame: () -> Unit,
    onOpenDecks: () -> Unit,
    onEditCard: (GameCard) -> Unit,
    modifier: Modifier = Modifier,
    fold: Fold? = currentFold(),
    isCovered: Boolean = false,
) {
    when (uiState) {
        // Only as long as it takes to read a small file
        TableUiState.Loading -> Box(modifier.fillMaxSize().loudBackground(MaterialTheme.loudColors.table))
        is TableUiState.Playing ->
            Table(uiState, fold, onPull, onPullRandom, onPutAway, onUndo, onReadJokerAgain, onStartNewGame, onOpenDecks, onEditCard, isCovered, modifier)
    }
}

@Composable
private fun Table(
    state: TableUiState.Playing,
    fold: Fold?,
    onPull: (position: Int) -> Unit,
    onPullRandom: () -> Unit,
    onPutAway: () -> Unit,
    onUndo: () -> Unit,
    onReadJokerAgain: (joker: GameCard, isUpsideDown: Boolean) -> Unit,
    onStartNewGame: () -> Unit,
    onOpenDecks: () -> Unit,
    onEditCard: (GameCard) -> Unit,
    isCovered: Boolean,
    modifier: Modifier = Modifier,
) {
    val isMotionReduced = isMotionReduced()
    val motion = remember { TableMotion().apply { show(state) } }
    motion.isReduced = isMotionReduced
    LaunchedEffect(state) { motion.show(state) }
    OnMainKey(isEnabled = !isCovered) {
        when {
            state.openCard != null -> if (motion.flying.lastOrNull()?.isReadable == true) onPutAway()
            motion.stage == TableStage.Over -> onStartNewGame()
            !state.game.isOver -> onPullRandom()
        }
    }

    val insets = tableInsets()
    val screenCornerRadius = rememberScreenCornerRadius()
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
        val screen = DpSize(maxWidth, maxHeight)
        // Android can measure a window before it has a size. There is nothing to see then, and all sizes here are shares of it.
        if (screen.width <= 0.dp || screen.height <= 0.dp) return@BoxWithConstraints
        val cardCount = state.game.cards.size
        val geometry = remember(screen, insets, screenCornerRadius, cardCount, fold) {
            TableGeometry.of(screen, insets, screenCornerRadius, cardCount, fold)
        }
        val layout = geometry.layout
        val bounds = insets.boundsIn(screen)
        Spacer(Modifier.fillMaxSize().loudBackground(MaterialTheme.loudColors.table, geometry.fold))

        val isOver = motion.stage == TableStage.Over
        val cup = rememberCupState(state.game.kingsPulled, isOverflowing = isOver)
        val isKingInTheAir = motion.flying.any { it.face?.card?.card?.isKing == true }
        LaunchedEffect(state.game.kingsPulled, isKingInTheAir, isOver) {
            withMotion(isMotionReduced) {
                when {
                    isOver -> cup.overflow()
                    !isKingInTheAir || cup.isOverflowing -> cup.fillTo(state.game.kingsPulled)
                }
            }
        }

        // An open card covers all of this
        val covered = Modifier.fillMaxSize().coveredBySomething(state.openCard != null)
        Box(covered, contentAlignment = AbsoluteAlignment.TopLeft) {
            if (isOver) {
                TableEnding(geometry, bounds, state.game.cardsLeft, cup, isNew = motion.isEndingNew, onUndo, onStartNewGame, onOpenDecks)
            } else {
                val isSweeping = motion.stage == TableStage.Sweeping
                if (geometry.fold == null) {
                    TableCrowns(layout, state.game.kingsPulled)
                } else {
                    Scoreboard(
                        bounds = bounds.copy(bottom = geometry.fold.top),
                        game = state.game,
                        deck = state.deck,
                        isSweeping = isSweeping,
                        onReadJokerAgain = { onReadJokerAgain(it, false) },
                    )
                }
                val arrangement = MiddleArrangement.of(layout.innerSize, isHalfOpen = geometry.fold != null)
                TableCards(layout, motion.gaps, motion.deals, isSweeping, motion::onSwept, onPull) {
                    ScaledInside(layout.bounds, arrangement.scaleFor(layout.innerSize), arrangement.size) {
                        TableMiddle(
                            arrangement = arrangement,
                            game = state.game,
                            deck = state.deck,
                            cup = cup,
                            drops = motion.drops,
                            isSweeping = isSweeping,
                            onPullRandom = onPullRandom,
                            onUndo = onUndo,
                            onReadJokerAgain = onReadJokerAgain,
                            onOpenDecks = onOpenDecks,
                        )
                    }
                }
            }
        }

        motion.flying.forEach { card ->
            key(card) {
                FlyingLoudCard(card, geometry, insets, motion::onArrived, onPutAway, onEditCard)
            }
        }
        motion.confetti?.let { show -> key(show) { LoudConfetti(show, screen, motion::onConfettiLanded) } }
    }
}

/** Keeps the cards clear of the camera and the navigation bar, also when that is only the line of gesture navigation. */
@Composable
private fun tableInsets(): ScreenInsets {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val insets = cameraInsets().union(WindowInsets.navigationBars).union(WindowInsets.tappableElement)
    return with(density) {
        ScreenInsets(
            left = insets.getLeft(density, layoutDirection).toDp(),
            top = insets.getTop(density).toDp(),
            right = insets.getRight(density, layoutDirection).toDp(),
            bottom = insets.getBottom(density).toDp(),
        )
    }
}

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        TableScreen(
            uiState = TableUiState.Playing(Game.deal(jokers = true, Random(1)), Deck.Classic),
            onPull = {},
            onPullRandom = {},
            onPutAway = {},
            onUndo = {},
            onReadJokerAgain = { _, _ -> },
            onStartNewGame = {},
            onOpenDecks = {},
            onEditCard = {},
        )
    }
}
