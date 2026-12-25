package com.delacrixmorgan.kingscup.data.game

import com.delacrixmorgan.kingscup.data.card.model.BuiltInRule
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.defaultRule
import com.delacrixmorgan.kingscup.data.card.model.jokerRules
import kotlinx.serialization.Serializable

/**
 * A card on the table. It doesn't hold its rule, because that depends on the deck being played.
 *
 * @property jokerId Which of the Jokers this is, as the id of the rule it has in Classic. Null for the other cards.
 */
@Serializable
data class GameCard(
    val suit: Card.SuitType,
    val rank: Card.RankType,
    val jokerId: String? = null,
) {
    val isKing: Boolean get() = rank == Card.RankType.King
    val isJoker: Boolean get() = rank == Card.RankType.Joker

    val classicRule: BuiltInRule
        get() = checkNotNull(rank.defaultRule() ?: jokerRules.firstOrNull { it.id == jokerId }) { "No rule for $this" }

    companion object {
        /** The 52 cards that every game has. */
        val suited: List<GameCard> =
            (Card.SuitType.entries - Card.SuitType.Joker).flatMap { suit ->
                (Card.RankType.entries - Card.RankType.Joker).map { rank -> GameCard(suit, rank) }
            }

        /** All the Jokers. A game with Jokers has a few of these. */
        val jokers: List<GameCard> =
            jokerRules.map { GameCard(Card.SuitType.Joker, Card.RankType.Joker, jokerId = it.id) }
    }
}
