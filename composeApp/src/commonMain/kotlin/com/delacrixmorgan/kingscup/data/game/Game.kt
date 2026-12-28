package com.delacrixmorgan.kingscup.data.game

import kotlin.random.Random
import kotlinx.serialization.Serializable

/**
 * One game, from a shuffled deck to the fourth King. Every change returns a new game, and a change that isn't possible
 * returns the same one.
 *
 * Only the order of the cards and what was pulled is stored. The counts follow from that, so undo can't get them wrong.
 *
 * @property cards The whole deck in table order. Cards keep their position when others are pulled.
 * @property pulled Positions of the pulled cards, in the order they were pulled.
 * @property isCardOpen Whether the last pulled card is still being read.
 */
@Serializable
data class Game(
    val cards: List<GameCard>,
    val pulled: List<Int> = emptyList(),
    val isCardOpen: Boolean = false,
) {
    val openCard: GameCard? get() = if (isCardOpen) cards[pulled.last()] else null
    val cardsLeft: Int get() = cards.size - pulled.size
    val kingsPulled: Int get() = pulled.count { cards[it].isKing }
    val jokersInPlay: List<GameCard> get() = pulled.map { cards[it] }.filter { it.isJoker }
    val hasJokers: Boolean get() = cards.any { it.isJoker }

    val isStarted: Boolean get() = pulled.isNotEmpty()
    val canUndo: Boolean get() = isStarted

    /** True from the moment the last King is pulled, so also while it is still open. */
    val isOver: Boolean get() = kingsPulled == KINGS

    val isInProgress: Boolean get() = isStarted && !isOver

    fun isPulled(position: Int): Boolean = position in pulled

    fun pull(position: Int): Game {
        if (isCardOpen || isOver || position !in cards.indices || isPulled(position)) return this
        return copy(pulled = pulled + position, isCardOpen = true)
    }

    fun pullRandom(random: Random = Random): Game {
        val position = cards.indices.filterNot(::isPulled).randomOrNull(random) ?: return this
        return pull(position)
    }

    fun putAway(): Game = copy(isCardOpen = false)

    /** Puts the last pulled card back where it was, whether it is still open or already put away. */
    fun undo(): Game = copy(pulled = pulled.dropLast(1), isCardOpen = false)

    /** For when the Jokers switch changes. A game that has started keeps its cards, so the switch waits for the next one. */
    fun withJokers(enabled: Boolean, random: Random = Random): Game {
        return if (isStarted || hasJokers == enabled) this else deal(enabled, random)
    }

    /** The same cards in another order, so also the same Jokers. Only before the first card is pulled. */
    fun shuffled(random: Random = Random): Game = if (isStarted) this else copy(cards = cards.shuffled(random))

    /** False for a save that can be read but isn't a game that could have been played. */
    internal val isValid: Boolean
        get() {
            val (jokers, suited) = cards.partition { it.isJoker }
            return suited.size == GameCard.suited.size && suited.toSet() == GameCard.suited.toSet() &&
                (jokers.isEmpty() || jokers.size == JOKERS) &&
                jokers.toSet().size == jokers.size && GameCard.jokers.containsAll(jokers) &&
                pulled.toSet().size == pulled.size && pulled.all { it in cards.indices } &&
                (!isCardOpen || isStarted)
        }

    companion object {
        const val KINGS = 4
        const val JOKERS = 4

        fun deal(jokers: Boolean, random: Random = Random): Game {
            val jokerCards = if (jokers) GameCard.jokers.shuffled(random).take(JOKERS) else emptyList()
            return Game(cards = (GameCard.suited + jokerCards).shuffled(random))
        }
    }
}
