package com.delacrixmorgan.kingscup.data.deck

import com.delacrixmorgan.kingscup.data.game.Game

/** Everything that can be chosen for a game: the decks people made themselves, which deck to play with, and the Jokers switch. */
data class DeckSetup(
    val ownDecks: List<Deck> = emptyList(),
    val selectedId: String = Deck.Classic.id,
    val jokersEnabled: Boolean = true,
) {
    val decks: List<Deck> get() = Deck.builtIn + ownDecks
    val selectedDeck: Deck get() = decks.firstOrNull { it.id == selectedId } ?: Deck.Classic

    /** Adds a deck, or replaces the one with the same id, and plays with it from now on. */
    fun withSelected(deck: Deck): DeckSetup {
        require(!deck.isBuiltIn) { "Built-in decks can't be changed, save a copy instead" }
        val isNew = ownDecks.none { it.id == deck.id }
        return copy(
            ownDecks = if (isNew) ownDecks + deck else ownDecks.map { if (it.id == deck.id) deck else it },
            selectedId = deck.id,
        )
    }

    /** Goes back to Classic if it was the selected one. */
    fun without(deck: Deck): DeckSetup = copy(
        ownDecks = ownDecks.filter { it.id != deck.id },
        selectedId = if (selectedId == deck.id) Deck.Classic.id else selectedId,
    )

    /**
     * Whether going from [current] to this setup changes the [game] that is being played. Another deck always does, also a
     * new one that still has the same rules. Another name doesn't.
     */
    fun changesGame(game: Game, current: DeckSetup): Boolean {
        val hasSameDeck = selectedDeck.id == current.selectedDeck.id && selectedDeck.hasSameRulesAs(current.selectedDeck)
        // The game can be without the current switch when that was used after the last King, which was then taken back
        val hasSameJokers = jokersEnabled == current.jokersEnabled || jokersEnabled == game.hasJokers
        return game.isInProgress && !(hasSameDeck && hasSameJokers)
    }
}
