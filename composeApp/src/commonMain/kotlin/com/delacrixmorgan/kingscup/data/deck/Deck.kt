package com.delacrixmorgan.kingscup.data.deck

import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.Normal
import com.delacrixmorgan.kingscup.data.card.model.Rule
import com.delacrixmorgan.kingscup.data.game.GameCard
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * The rules people play with. Only the cards that differ from Classic are stored.
 *
 * @property name Typed in by a player. Null for the built-in decks, whose names follow the app's language.
 * @property rankRules The changed cards. All four suits share one rule.
 * @property jokerRules The changed Jokers, by [GameCard.jokerId].
 */
data class Deck(
    val id: String,
    val name: String?,
    val rankRules: Map<Card.RankType, Rule> = emptyMap(),
    val jokerRules: Map<String, Rule> = emptyMap(),
) {
    val isBuiltIn: Boolean get() = builtIn.any { it.id == id }

    fun ruleFor(card: GameCard): Rule {
        return (if (card.isJoker) jokerRules[card.jokerId] else rankRules[card.rank]) ?: card.classicRule
    }

    fun withRule(card: GameCard, rule: Rule): Deck = when {
        card.jokerId != null -> copy(jokerRules = jokerRules.with(card.jokerId, rule, card))
        else -> copy(rankRules = rankRules.with(card.rank, rule, card))
    }

    private fun <K> Map<K, Rule>.with(key: K, rule: Rule, card: GameCard): Map<K, Rule> =
        if (rule == card.classicRule) this - key else this + (key to rule)

    fun hasSameRulesAs(other: Deck): Boolean = rankRules == other.rankRules && jokerRules == other.jokerRules

    /** The same rules in a new deck, which can be changed. */
    @OptIn(ExperimentalUuidApi::class)
    fun copyNamed(name: String): Deck = copy(id = Uuid.random().toString(), name = name)

    companion object {
        val Classic = Deck(id = "classic", name = null)

        val RingOfFire = Deck(
            id = "ringOfFire",
            name = null,
            rankRules = mapOf(
                Card.RankType.Jack to Normal.MakeARule,
                Card.RankType.Nine to Normal.Rhyme,
                Card.RankType.Four to Normal.Floor,
            ),
        )

        /** The decks that come with the app. These can't be changed, only copied. */
        val builtIn: List<Deck> = listOf(Classic, RingOfFire)
    }
}
