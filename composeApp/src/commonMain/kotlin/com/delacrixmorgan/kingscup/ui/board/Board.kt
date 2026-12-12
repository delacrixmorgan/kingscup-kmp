package com.delacrixmorgan.kingscup.ui.board

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.adaptive.HingeSplitLayout
import com.delacrixmorgan.kingscup.ui.adaptive.currentWindowLayout
import com.delacrixmorgan.kingscup.ui.card.CardViewModel
import com.delacrixmorgan.kingscup.ui.component.AppScaffold
import com.delacrixmorgan.kingscup.ui.component.BouncyLazyRow
import com.delacrixmorgan.kingscup.ui.component.CrownList
import com.delacrixmorgan.kingscup.ui.component.NavigationPauseIcon

@Composable
fun BoardRoot(viewModel: BoardViewModel, navHostController: NavHostController) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BoardScreen(state = state, onAction = { viewModel.onAction(navHostController, it) })
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        onBackCompleted = { viewModel.onAction(navHostController, BoardAction.OnPauseClicked) },
    )

    val onCardDismissed = navHostController.currentBackStackEntry
        ?.savedStateHandle
        ?.getStateFlow(CardViewModel.ON_CARD_DISMISSED, false)
    LaunchedEffect(onCardDismissed?.value) {
        if (onCardDismissed?.value == true) {
            viewModel.onAction(navHostController, BoardAction.OnCardDismissed)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BoardScreen(
    state: BoardUiState,
    onAction: (BoardAction) -> Unit,
) {
    val lazyListState = rememberLazyListState()
    AppScaffold(
        containerColor = MaterialTheme.colorScheme.primaryFixed,
        topBar = {
            Row(
                // safeDrawing keeps the crowns and pause button clear of cutouts and side navigation bars.
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(16.dp))
                CrownList(counter = state.kingCounter)
                Spacer(Modifier.weight(1F))
                if (!state.hasGameEnded) {
                    NavigationPauseIcon(onClicked = { onAction(BoardAction.OnPauseClicked) })
                }
            }
        },
        content = { innerPadding ->
            val windowLayout = currentWindowLayout()
            val hinge = windowLayout.separatingHinge
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
            when {
                // Half-opened: status on one side of the fold, the cards on the other. In tabletop
                // posture the cards land on the flat bottom half, where they are easy to tap.
                hinge != null -> HingeSplitLayout(
                    hinge = hinge,
                    modifier = contentModifier,
                    first = {
                        BoardStatusSection(state, onAction, Modifier.fillMaxSize(), endsAtScreenEdge = !hinge.isVertical)
                    },
                    second = {
                        BoardCardRow(state, onAction, lazyListState, SideBySideCardHeightFraction, Modifier.fillMaxSize())
                    }
                )
                // Too short to stack (phones and cover screens in landscape): status beside the cards.
                windowLayout.isHeightCompact && windowLayout.isLandscape -> Row(contentModifier) {
                    BoardStatusSection(state, onAction, Modifier.weight(1F).fillMaxHeight(), endsAtScreenEdge = false)
                    BoardCardRow(state, onAction, lazyListState, SideBySideCardHeightFraction, Modifier.weight(1F).fillMaxHeight())
                }
                // A Column measures weighted children last, so the cards take their share first and
                // the status section gets whatever height is left.
                else -> Column(contentModifier) {
                    BoardStatusSection(state, onAction, Modifier.weight(1F).fillMaxWidth())
                    BoardCardRow(state, onAction, lazyListState, StackedCardHeightFraction, Modifier.fillMaxWidth())
                }
            }
        }
    )
    if (state.showPauseBottomSheet) {
        BoardPauseDialog(onAction)
    }
}

/** Share of the available height the card row may use when stacked under the status section. */
private const val StackedCardHeightFraction = 0.36F

/** Share of its own pane the card row may use when it sits beside, or across a fold from, the status section. */
private const val SideBySideCardHeightFraction = 0.75F

private val MinCardWidth = 96.dp
private val MaxCardWidth = 240.dp
private const val CardAspectRatio = 63F / 88F

/**
 * Sizes the cards from the height available instead of a fixed width, so the row never takes
 * up the whole screen on short windows and does not look tiny on large ones.
 */
@Composable
private fun BoardCardRow(
    state: BoardUiState,
    onAction: (BoardAction) -> Unit,
    lazyListState: LazyListState,
    heightFraction: Float,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val verticalPadding = if (maxHeight < 400.dp) 16.dp else 32.dp
        val cardHeight = (maxHeight - verticalPadding * 2) * heightFraction
        val cardWidth = (cardHeight * CardAspectRatio).coerceIn(MinCardWidth, MaxCardWidth)
        BouncyLazyRow(
            modifier = Modifier.padding(vertical = verticalPadding),
            state = lazyListState,
            cards = state.cards,
            cardWidth = cardWidth,
            animateBounce = state.gameInSession,
            onItemClicked = { onAction(BoardAction.OnCardClicked(it)) }
        )
    }
}

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        BoardScreen(
            state = BoardUiState(),
            onAction = {}
        )
    }
}
