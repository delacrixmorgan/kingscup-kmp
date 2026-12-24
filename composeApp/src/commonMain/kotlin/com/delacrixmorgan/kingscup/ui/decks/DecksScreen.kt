package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delacrixmorgan.kingscup.data.card.model.Rule
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.nav.CloseOnBack
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import com.delacrixmorgan.kingscup.ui.adaptive.currentFold
import com.delacrixmorgan.kingscup.ui.component.loud.Sheet
import com.delacrixmorgan.kingscup.ui.component.loud.SheetKind
import com.delacrixmorgan.kingscup.ui.component.loud.SheetLayout
import com.delacrixmorgan.kingscup.ui.component.loud.SheetPlacement
import com.delacrixmorgan.kingscup.ui.component.loud.coveredBySomething
import com.delacrixmorgan.kingscup.ui.component.loud.isKeyboardOpen
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_defaultName
import org.jetbrains.compose.resources.stringResource

/**
 * @param settings The content of [DecksSheet.Settings], and [languages] that of [DecksSheet.Languages].
 * @param table Stays where it is underneath the sheets, so the game is exactly the same after closing them. Is told whether
 * a sheet covers it.
 */
@Composable
internal fun DecksRoot(
    viewModel: DecksViewModel,
    settings: @Composable (SheetLayout) -> Unit,
    languages: @Composable (SheetLayout) -> Unit,
    table: @Composable (isCovered: Boolean) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultDeckName = stringResource(Res.string.deck_defaultName)
    Box(Modifier.fillMaxSize()) {
        val isCovered = uiState.sheet != null
        Box(Modifier.coveredBySomething(isCovered)) { table(isCovered) }
        DecksScreen(
            uiState = uiState,
            onClose = viewModel::close,
            onBack = viewModel::goBack,
            onOpenSettings = viewModel::openSettings,
            onSelectDeck = viewModel::selectDeck,
            onAddDeck = { viewModel.addDeck(defaultDeckName) },
            onSetJokersEnabled = viewModel::setJokersEnabled,
            onEditCard = viewModel::editCard,
            onSaveCard = { viewModel.saveCard(it, defaultDeckName) },
            onShowDeckPanel = viewModel::showDeckPanel,
            onRenameDeck = viewModel::renameSelectedDeck,
            onDeleteDeck = viewModel::deleteSelectedDeck,
            onApplyChanges = viewModel::askAboutChanges,
            onKeepChanging = viewModel::keepChanging,
            onDiscardChanges = viewModel::discardChanges,
            onStartNewGame = viewModel::startNewGame,
            settings = settings,
            languages = languages,
        )
    }
}

/**
 * The sheet that is open, or nothing.
 *
 * @param onApplyChanges Asks about them first, and then calls [onStartNewGame], [onDiscardChanges] or [onKeepChanging].
 */
@Composable
internal fun DecksScreen(
    uiState: DecksUiState,
    onClose: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectDeck: (id: String) -> Unit,
    onAddDeck: () -> Unit,
    onSetJokersEnabled: (Boolean) -> Unit,
    onEditCard: (GameCard) -> Unit,
    onSaveCard: (Rule) -> Unit,
    onShowDeckPanel: (DeckPanel?) -> Unit,
    onRenameDeck: (name: String) -> Unit,
    onDeleteDeck: () -> Unit,
    onApplyChanges: () -> Unit,
    onKeepChanging: () -> Unit,
    onDiscardChanges: () -> Unit,
    onStartNewGame: () -> Unit,
    settings: @Composable (SheetLayout) -> Unit,
    languages: @Composable (SheetLayout) -> Unit,
    modifier: Modifier = Modifier,
    fold: Fold? = currentFold(),
) {
    CloseOnBack(layers = uiState.sheet.layers, onBack)

    val listState = rememberLazyListState() // Still in the same place after changing a card
    val isTyping = isKeyboardOpen()
    val isMotionReduced = isMotionReduced()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val placement = SheetPlacement.of(DpSize(maxWidth, maxHeight), fold, isTyping)
        AnimatedVisibility(
            visible = uiState.sheet != null && placement.kind != SheetKind.WholeScreen,
            enter = fadeIn(tween(OPEN_MILLIS)),
            exit = fadeOut(tween(CLOSE_MILLIS)),
        ) {
            Spacer(Modifier.fillMaxSize().background(DimColor)) // The table is still there behind the sheet
        }
        AnimatedContent(
            targetState = uiState.sheet,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { if (isMotionReduced) sheetFade() else sheetTransition() },
            // Typed text is saved under this key. The sheet itself won't do, because its hash code differs each time the app starts.
            contentKey = { if (it is DecksSheet.DeckList) "DeckList" else it.toString() },
        ) { sheet ->
            when (sheet) {
                null -> Unit
                is DecksSheet.DeckList -> Sheet(placement, onClose) { layout ->
                    DeckList(
                        uiState = uiState,
                        panel = sheet.panel,
                        listState = listState,
                        layout = layout,
                        onClose = onClose,
                        onOpenSettings = onOpenSettings,
                        onSelectDeck = onSelectDeck,
                        onAddDeck = onAddDeck,
                        onSetJokersEnabled = onSetJokersEnabled,
                        onEditCard = onEditCard,
                        onShowPanel = onShowDeckPanel,
                        onRenameDeck = onRenameDeck,
                        onDeleteDeck = onDeleteDeck,
                        onApplyChanges = onApplyChanges,
                    )
                }
                is DecksSheet.EditCard -> Sheet(placement, onClose) { layout ->
                    EditCard(sheet.card, uiState.selectedDeck, uiState.hasSaveFailed, layout, onClose, onSaveCard)
                }
                DecksSheet.Settings -> Sheet(placement, onClose, settings)
                DecksSheet.Languages -> Sheet(placement, onClose, languages)
            }
        }
    }
    if (uiState.isAskingAboutChanges) ApplyChangesDialog(onKeepChanging, onDiscardChanges, onStartNewGame)
}

/** A new sheet rises over what was there, and leaves the same way. */
private fun AnimatedContentTransitionScope<DecksSheet?>.sheetTransition(): ContentTransform {
    val isOpening = targetState.level > initialState.level
    val transform = if (isOpening) {
        val enter = slideInVertically(tween(OPEN_MILLIS, easing = OpenEasing)) { it / 12 } +
            fadeIn(tween(OPEN_MILLIS, easing = OpenEasing))
        enter togetherWith fadeOut(snap(delayMillis = OPEN_MILLIS))
    } else {
        EnterTransition.None togetherWith
            (slideOutVertically(tween(CLOSE_MILLIS)) { it / 12 } + fadeOut(tween(CLOSE_MILLIS)))
    }
    return ContentTransform(transform.targetContentEnter, transform.initialContentExit, targetState.level.toFloat(), sizeTransform = null)
}

/** Nothing moves with reduced motion. */
private fun AnimatedContentTransitionScope<DecksSheet?>.sheetFade(): ContentTransform {
    val isOpening = targetState.level > initialState.level
    return ContentTransform(
        targetContentEnter = if (isOpening) fadeIn(tween(CLOSE_MILLIS)) else EnterTransition.None,
        initialContentExit = if (isOpening) fadeOut(snap(delayMillis = CLOSE_MILLIS)) else fadeOut(tween(CLOSE_MILLIS)),
        targetContentZIndex = targetState.level.toFloat(),
        sizeTransform = null,
    )
}

private val DecksSheet?.level: Int
    get() = when (this) {
        null -> 0
        is DecksSheet.DeckList -> 1
        is DecksSheet.EditCard, DecksSheet.Settings -> 2
        DecksSheet.Languages -> 3
    }

/** How often people can go back before only the table is left. Changing an open card leaves that card underneath. */
private val DecksSheet?.layers: Int
    get() = when (this) {
        null -> 0
        is DecksSheet.DeckList -> if (panel == null) 1 else 2
        is DecksSheet.EditCard, DecksSheet.Settings -> 2
        DecksSheet.Languages -> 3
    }

private val DimColor = Color(0x8C080A22)
private const val OPEN_MILLIS = 350
private val OpenEasing = CubicBezierEasing(0.16F, 1F, 0.3F, 1F)
private const val CLOSE_MILLIS = 160
