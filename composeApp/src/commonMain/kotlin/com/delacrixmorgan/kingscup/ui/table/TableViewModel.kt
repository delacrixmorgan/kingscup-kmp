package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.delacrixmorgan.kingscup.data.analytics.AppEvent
import com.delacrixmorgan.kingscup.data.analytics.EventLogger
import com.delacrixmorgan.kingscup.data.card.model.Rule
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.deck.DeckRepository
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The table and the card that is open on it. */
class TableViewModel(
    private val gameRepository: GameRepository,
    private val deckRepository: DeckRepository,
    private val preferencesRepository: PreferencesRepository,
    private val eventLogger: EventLogger,
) : ViewModel() {

    private val jokerReadAgain = MutableStateFlow<JokerReadAgain?>(null)

    // The cards tell one game from the next. Undoing and pulling again doesn't count a game twice.
    private var lastStarted: List<GameCard>? = null
    private var lastFinished: List<GameCard>? = null

    val uiState: StateFlow<TableUiState> =
        combine(gameRepository.game, deckRepository.selectedDeckFlow, jokerReadAgain) { game, deck, joker ->
            if (game == null) TableUiState.Loading else playing(game, deck, joker)
        }
            .onStart {
                gameRepository.load(jokersEnabled = preferencesRepository.jokerEnabledFlow.first())
                skipCountingSavedGame()
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = TableUiState.Loading,
            )

    fun pull(position: Int) = updateGame { it.pull(position) }

    fun pullRandom() = updateGame { it.pullRandom() }

    /** Closes whichever card is open. */
    fun putAway() {
        if (jokerReadAgain.value != null) jokerReadAgain.value = null else updateGame { it.putAway() }
    }

    /** Puts the last pulled card back on the table. */
    fun undo() {
        jokerReadAgain.value = null
        updateGame { it.undo() }
    }

    /** @param isUpsideDown For the person opposite, who has their own row of Jokers. */
    fun readJokerAgain(joker: GameCard, isUpsideDown: Boolean) {
        val game = gameRepository.game.value ?: return
        if (!game.isCardOpen && !game.isOver && joker in game.jokersInPlay) jokerReadAgain.value = JokerReadAgain(joker, isUpsideDown)
    }

    fun startNewGame() {
        jokerReadAgain.value = null
        viewModelScope.launch {
            val jokersEnabled = preferencesRepository.jokerEnabledFlow.first()
            gameRepository.update { Game.deal(jokersEnabled) }
        }
    }

    private fun updateGame(change: (Game) -> Game) {
        viewModelScope.launch {
            gameRepository.update(change)
            countGame()
        }
    }

    private suspend fun countGame() {
        val game = gameRepository.game.value ?: return
        if (game.isStarted && game.cards != lastStarted) {
            lastStarted = game.cards
            eventLogger.log(AppEvent.DeckUsed(deckRepository.selectedDeckFlow.first()))
        }
        if (game.isOver && game.cards != lastFinished) {
            lastFinished = game.cards
            eventLogger.log(AppEvent.GameFinished)
        }
    }

    /** A game that was picked up again was counted when it was played. */
    private fun skipCountingSavedGame() {
        val game = gameRepository.game.value ?: return
        if (game.isStarted) lastStarted = game.cards
        if (game.isOver) lastFinished = game.cards
    }

    private fun playing(game: Game, deck: Deck, joker: JokerReadAgain?): TableUiState.Playing {
        val pulledCard = game.openCard
        return TableUiState.Playing(
            game = game,
            deck = deck,
            openCard = when {
                pulledCard != null -> OpenCard(
                    card = pulledCard,
                    rule = deck.ruleFor(pulledCard),
                    position = game.pulled.last(),
                    isLastKing = game.isOver,
                )
                joker != null -> OpenCard(joker.card, deck.ruleFor(joker.card), isUpsideDown = joker.isUpsideDown)
                else -> null
            },
        )
    }

    private data class JokerReadAgain(val card: GameCard, val isUpsideDown: Boolean)
}

@Immutable
sealed interface TableUiState {
    data object Loading : TableUiState

    data class Playing(val game: Game, val deck: Deck, val openCard: OpenCard? = null) : TableUiState
}

/**
 * The card that fills the screen.
 *
 * @property position Where it came from on the table. Null for a Joker that was pulled before and is only read again.
 * @property isUpsideDown For a Joker that is read again by the person opposite. Other cards face the side they are from.
 */
@Immutable
data class OpenCard(
    val card: GameCard,
    val rule: Rule,
    val position: Int? = null,
    val isUpsideDown: Boolean = false,
    val isLastKing: Boolean = false,
)
