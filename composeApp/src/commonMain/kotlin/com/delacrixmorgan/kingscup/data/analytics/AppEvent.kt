package com.delacrixmorgan.kingscup.data.analytics

import com.delacrixmorgan.kingscup.data.deck.Deck

/**
 * Something worth counting, see docs/monetisation/PLAN.md. The names end up in the reports, so they must never change.
 *
 * Nothing people type may be in here. The name and the id of their own deck stay on the device, see [reportedName].
 */
sealed class AppEvent(val name: String, val parameters: Map<String, String> = emptyMap()) {
    /** The fourth King was pulled. */
    data object GameFinished : AppEvent("game_finished")

    /** The first card of a game was pulled, with this deck. */
    data class DeckUsed(val deck: Deck) : AppEvent("deck_used", mapOf(PARAMETER_DECK to deck.reportedName))

    // There is no shop yet, so nothing sends the events below.

    data object ShopOpened : AppEvent("shop_opened")

    /** The free game with a paid deck has started. */
    data class TrialStarted(val deck: Deck) : AppEvent("trial_started", mapOf(PARAMETER_DECK to deck.reportedName))

    /** The purchase went through. Not for a purchase that is restored. */
    data object UnlockBought : AppEvent("unlock_bought")
}

/** Must be registered as an event-scoped custom dimension in Google Analytics to show up in reports. */
private const val PARAMETER_DECK = "deck"

private const val OWN_DECK = "own"

/** The id of a deck that comes with the app, and the same word for every deck people made themselves. */
private val Deck.reportedName: String get() = if (isBuiltIn) id else OWN_DECK
