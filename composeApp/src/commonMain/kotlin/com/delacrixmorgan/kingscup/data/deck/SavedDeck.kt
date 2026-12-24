package com.delacrixmorgan.kingscup.data.deck

import com.delacrixmorgan.kingscup.data.card.model.BuiltInRule
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.CustomRule
import com.delacrixmorgan.kingscup.data.card.model.Rule
import com.delacrixmorgan.kingscup.data.card.model.builtInRules
import kotlinx.serialization.Serializable

/** How a [Deck] is written to the device. A card this version doesn't know falls back to Classic when read. */
@Serializable
internal data class SavedDeck(
    val id: String,
    val name: String,
    val ranks: Map<String, SavedRule> = emptyMap(),
    val jokers: Map<String, SavedRule> = emptyMap(),
) {
    fun toDeck(): Deck = Deck(
        id = id,
        name = name,
        rankRules = ranks.toRules { key -> Card.RankType.entries.firstOrNull { it.name == key } },
        jokerRules = jokers.toRules { it },
    )

    private fun <K : Any> Map<String, SavedRule>.toRules(toKey: (String) -> K?): Map<K, Rule> {
        return entries.mapNotNull { (key, saved) ->
            val rule = saved.toRule() ?: return@mapNotNull null
            toKey(key)?.let { it to rule }
        }.toMap()
    }
}

/** How a [DeckSetup] is kept by the system while its changes aren't applied yet. */
@Serializable
internal data class SavedDeckSetup(val decks: List<SavedDeck>, val selectedId: String, val jokersEnabled: Boolean) {
    fun toDeckSetup(): DeckSetup = DeckSetup(decks.map { it.toDeck() }, selectedId, jokersEnabled)
}

/** Either the [id] of a built-in rule, so it stays translated, or the text someone typed. */
@Serializable
internal data class SavedRule(
    val id: String? = null,
    val emoji: String = "",
    val label: String = "",
    val description: String = "",
) {
    fun toRule(): Rule? {
        return if (id != null) builtInRules.firstOrNull { it.id == id } else CustomRule(emoji, label, description)
    }
}

internal fun Deck.toSavedDeck(): SavedDeck = SavedDeck(
    id = id,
    name = name.orEmpty(),
    ranks = rankRules.entries.associate { (rank, rule) -> rank.name to rule.toSavedRule() },
    jokers = jokerRules.mapValues { (_, rule) -> rule.toSavedRule() },
)

internal fun DeckSetup.toSavedDeckSetup(): SavedDeckSetup =
    SavedDeckSetup(ownDecks.map { it.toSavedDeck() }, selectedId, jokersEnabled)

private fun Rule.toSavedRule(): SavedRule = when (this) {
    is BuiltInRule -> SavedRule(id = id)
    is CustomRule -> SavedRule(emoji = emoji, label = label, description = description)
}
