package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.runtime.Immutable
import androidx.datastore.core.IOException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.delacrixmorgan.kingscup.data.card.model.Rule
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.deck.DeckRepository
import com.delacrixmorgan.kingscup.data.deck.DeckSetup
import com.delacrixmorgan.kingscup.data.deck.SavedDeckSetup
import com.delacrixmorgan.kingscup.data.deck.toSavedDeckSetup
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The sheets over the table: the list of decks, changing a card, and which part of the settings is open. */
class DecksViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val deckRepository: DeckRepository,
    private val gameRepository: GameRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {
    private companion object {
        /** Kept by the system, so a half-written card is still there when the phone closed the app in the meantime. */
        const val KEY_SHEET = "sheet"
        const val KEY_CHANGES = "changes"
        const val KEY_IS_ASKING = "isAskingAboutChanges"
    }

    private val savedSheet: StateFlow<String?> = savedStateHandle.getStateFlow(KEY_SHEET, null)
    private val hasSaveFailed = MutableStateFlow(false)
    private var saving: Job? = null

    /** What the game on the table is played with. */
    private val savedSetup: Flow<DeckSetup> =
        combine(
            deckRepository.decksFlow,
            deckRepository.selectedDeckFlow,
            preferencesRepository.jokerEnabledFlow,
        ) { decks, selectedDeck, jokersEnabled ->
            DeckSetup(ownDecks = decks.filterNot { it.isBuiltIn }, selectedDeck.id, jokersEnabled)
        }

    /** Changes that would affect the game that is being played, so they wait for a new one. Null when there are none. */
    private val savedChanges: StateFlow<String?> = savedStateHandle.getStateFlow(KEY_CHANGES, null)
    private val isAskingAboutChanges: StateFlow<Boolean> = savedStateHandle.getStateFlow(KEY_IS_ASKING, false)

    /** One change at a time, as each one builds on the one before. */
    private val changing = Mutex()

    val uiState: StateFlow<DecksUiState> =
        combine(
            savedSheet,
            combine(savedSetup, savedChanges) { saved, changes -> saved to changes?.toDeckSetup() },
            gameRepository.game,
            hasSaveFailed,
            isAskingAboutChanges,
        ) { sheet, (saved, changes), game, hasSaveFailed, isAskingAboutChanges ->
            val setup = changes ?: saved
            DecksUiState(
                sheet = sheet?.toSheet(),
                decks = setup.decks,
                selectedDeck = setup.selectedDeck,
                deckInPlayId = saved.selectedDeck.id,
                jokersEnabled = setup.jokersEnabled,
                jokersWaitForNextGame = game != null && game.isStarted && game.hasJokers != setup.jokersEnabled,
                hasChanges = changes != null,
                isAskingAboutChanges = changes != null && isAskingAboutChanges,
                hasSaveFailed = hasSaveFailed,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DecksUiState(),
        )

    fun openDeckList() = show(DecksSheet.DeckList())

    /** From the list of decks, which it returns to. */
    fun editCard(card: GameCard) = show(DecksSheet.EditCard(card, isOpenOnTable = false))

    /** From the card that is open on the table, which it returns to. */
    fun editOpenCard(card: GameCard) = show(DecksSheet.EditCard(card, isOpenOnTable = true))

    /** From the list of decks. */
    fun openSettings() = show(DecksSheet.Settings)

    /** From the settings. */
    fun openLanguages() = show(DecksSheet.Languages)

    /**
     * Goes back to where the card was opened from, and to the table from any other sheet. With changes that wait for a new
     * game it asks what to do with them first.
     */
    fun close() {
        val sheet = savedSheet.value?.toSheet()
        when {
            sheet is DecksSheet.EditCard && !sheet.isOpenOnTable -> show(DecksSheet.DeckList())
            savedChanges.value != null -> askAboutChanges()
            else -> show(null)
        }
    }

    /** Whether to start a new game with the changes, or to discard them. */
    fun askAboutChanges() {
        savedStateHandle[KEY_IS_ASKING] = true
    }

    /** Leaves the changes as they are, and the sheet open. */
    fun keepChanging() {
        savedStateHandle[KEY_IS_ASKING] = false
    }

    /** Goes on with the game as it was. */
    fun discardChanges() {
        viewModelScope.launch {
            changing.withLock { forgetChanges() }
            show(null)
        }
    }

    /** With the changes, if there are any. When those can't be saved, the game goes on and the list of decks says so. */
    fun startNewGame() = saveOnce {
        try {
            changing.withLock {
                val saved = savedSetup.first()
                val setup = savedChanges.value?.toDeckSetup() ?: saved
                save(setup, saved)
                gameRepository.update { Game.deal(setup.jokersEnabled) }
                forgetChanges()
            }
            show(null)
        } catch (e: IOException) {
            keepChanging()
            show(DecksSheet.DeckList())
            throw e
        }
    }

    /** For a game that hasn't started. Goes to the table, where the cards are dealt again. */
    fun shuffleCards() {
        viewModelScope.launch {
            gameRepository.update { it.shuffled() }
            show(null)
        }
    }

    /** Closes what was opened last, which can be only a part of the sheet. */
    fun goBack() {
        when (val sheet = savedSheet.value?.toSheet()) {
            is DecksSheet.DeckList if sheet.panel != null -> showDeckPanel(null)
            DecksSheet.Settings -> openDeckList()
            DecksSheet.Languages -> openSettings()
            else -> close()
        }
    }

    /** Only for a deck someone made themselves. @param panel Null closes the one that is open. */
    fun showDeckPanel(panel: DeckPanel?) {
        if (savedSheet.value?.toSheet() is DecksSheet.DeckList) show(DecksSheet.DeckList(panel))
    }

    fun selectDeck(id: String) {
        showDeckPanel(null)
        viewModelScope.launch { reportFailure { change { it.copy(selectedId = id) } } }
    }

    /** Copies the selected deck. @param defaultName In the app's language. It gets a number when it is taken. */
    fun addDeck(defaultName: String) {
        showDeckPanel(null)
        saveOnce { change { it.withSelected(it.copyOfSelectedDeck(defaultName)) } }
    }

    /** The panel only closes once the name is saved. */
    fun renameSelectedDeck(name: String) = changeSelectedDeck { it.withSelected(it.selectedDeck.copy(name = name)) }

    /** Goes back to Classic. */
    fun deleteSelectedDeck() = changeSelectedDeck { it.without(it.selectedDeck) }

    private fun changeSelectedDeck(changeOwn: (DeckSetup) -> DeckSetup) {
        val savedFrom = savedSheet.value
        saveOnce {
            change { if (it.selectedDeck.isBuiltIn) it else changeOwn(it) }
            if (savedSheet.value == savedFrom) showDeckPanel(null)
        }
    }

    fun setJokersEnabled(isEnabled: Boolean) {
        viewModelScope.launch { reportFailure { change { it.copy(jokersEnabled = isEnabled) } } }
    }

    /**
     * Gives the card that is being edited another rule. A built-in deck stays as it is, so this then goes to a copy. The
     * sheet only closes once everything is saved.
     *
     * A card that is open on the table changes at once, as people are reading it.
     */
    fun saveCard(rule: Rule, defaultDeckName: String) {
        val savedFrom = savedSheet.value
        val sheet = savedFrom?.toSheet() as? DecksSheet.EditCard ?: return
        saveOnce {
            change(canWait = !sheet.isOpenOnTable) { setup ->
                val deck = setup.selectedDeck
                if (deck.ruleFor(sheet.card) == rule) return@change setup
                val changeableDeck = if (deck.isBuiltIn) setup.copyOfSelectedDeck(defaultDeckName) else deck
                setup.withSelected(changeableDeck.withRule(sheet.card, rule))
            }
            if (savedSheet.value == savedFrom) close()
        }
    }

    private fun DeckSetup.copyOfSelectedDeck(defaultName: String): Deck {
        val takenNames = decks.mapNotNull { it.name }
        val names = sequenceOf(defaultName) + generateSequence(2) { it + 1 }.map { "$defaultName $it" }
        return selectedDeck.copyNamed(names.first { it !in takenNames })
    }

    /**
     * Saves the change at once, unless it affects the game that is being played.
     *
     * @param canWait False saves it in any case.
     */
    private suspend fun change(canWait: Boolean = true, transform: (DeckSetup) -> DeckSetup) {
        changing.withLock {
            val saved = savedSetup.first()
            val before = savedChanges.value?.toDeckSetup() ?: saved
            val after = transform(before)
            if (after == before) return
            val game = gameRepository.game.value
            if (canWait && game != null && after.changesGame(game, current = saved)) {
                savedStateHandle[KEY_CHANGES] = Json.encodeToString(after.toSavedDeckSetup())
            } else {
                save(after, saved)
                gameRepository.update { it.withJokers(after.jokersEnabled) }
                forgetChanges()
            }
        }
    }

    /** The decks come last, because their rules show in the game at once. The Jokers only join the next one. */
    private suspend fun save(setup: DeckSetup, saved: DeckSetup) {
        if (setup.jokersEnabled != saved.jokersEnabled) preferencesRepository.saveJokerEnabled(setup.jokersEnabled)
        if (setup.ownDecks != saved.ownDecks || setup.selectedId != saved.selectedId) {
            deckRepository.saveDecks(setup.ownDecks, setup.selectedId)
        }
    }

    private fun forgetChanges() {
        savedStateHandle[KEY_CHANGES] = null
        savedStateHandle[KEY_IS_ASKING] = false
    }

    private fun show(sheet: DecksSheet?) {
        hasSaveFailed.value = false
        savedStateHandle[KEY_SHEET] = sheet?.let { Json.encodeToString(it) }
    }

    /** A second tap while the first is still being saved would add a second deck. */
    private fun saveOnce(save: suspend () -> Unit) {
        if (saving?.isActive == true) return
        saving = viewModelScope.launch { reportFailure(save) }
    }

    private suspend fun reportFailure(save: suspend () -> Unit) {
        hasSaveFailed.value = false
        try {
            save()
        } catch (_: IOException) {
            hasSaveFailed.value = true
        }
    }

    private fun String.toSheet(): DecksSheet? = decodeOrNull { Json.decodeFromString<DecksSheet>(this) }

    private fun String.toDeckSetup(): DeckSetup? = decodeOrNull { Json.decodeFromString<SavedDeckSetup>(this).toDeckSetup() }

    private inline fun <T> decodeOrNull(decode: () -> T): T? = try {
        decode()
    } catch (_: IllegalArgumentException) { // Kept by an older version of the app. Includes SerializationException
        null
    }
}

/**
 * @property sheet Null when there is only the table.
 * @property deckInPlayId What the game on the table is played with. Not the [selectedDeck] while that waits for a new game.
 * @property jokersWaitForNextGame The switch was used during a game.
 * @property hasChanges The decks and Jokers shown here wait for a new game, and the game that is being played has the ones
 * from before.
 * @property isAskingAboutChanges Whether to start that new game, or to discard them.
 * @property hasSaveFailed The last change couldn't be written, for example because the phone is full.
 */
@Immutable
data class DecksUiState(
    val sheet: DecksSheet? = null,
    val decks: List<Deck> = Deck.builtIn,
    val selectedDeck: Deck = Deck.Classic,
    val deckInPlayId: String = selectedDeck.id,
    val jokersEnabled: Boolean = true,
    val jokersWaitForNextGame: Boolean = false,
    val hasChanges: Boolean = false,
    val isAskingAboutChanges: Boolean = false,
    val hasSaveFailed: Boolean = false,
)

@Immutable
@Serializable
sealed interface DecksSheet {
    /** @property panel What is open above the cards, for changing the selected deck itself. */
    @Serializable
    data class DeckList(val panel: DeckPanel? = null) : DecksSheet

    /** @property isOpenOnTable The card was pulled and is still being read, underneath this sheet. */
    @Serializable
    data class EditCard(val card: GameCard, val isOpenOnTable: Boolean) : DecksSheet

    @Serializable
    data object Settings : DecksSheet

    /** All the languages to choose from. */
    @Serializable
    data object Languages : DecksSheet
}

enum class DeckPanel { Rename, Delete }
