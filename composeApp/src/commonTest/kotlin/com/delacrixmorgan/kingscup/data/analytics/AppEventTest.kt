package com.delacrixmorgan.kingscup.data.analytics

import com.delacrixmorgan.kingscup.data.deck.Deck
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppEventTest {
    @Test
    fun builtInDecksAreReportedByTheirId() {
        assertEquals(mapOf("deck" to "classic"), AppEvent.DeckUsed(Deck.Classic).parameters)
        assertEquals(mapOf("deck" to "ringOfFire"), AppEvent.TrialStarted(Deck.RingOfFire).parameters)
    }

    @Test
    fun nothingAboutAnOwnDeckIsReported() {
        val deck = Deck.Classic.copyNamed("Anna's birthday")
        assertEquals(mapOf("deck" to "own"), AppEvent.DeckUsed(deck).parameters)
        assertEquals(mapOf("deck" to "own"), AppEvent.TrialStarted(deck).parameters)
    }

    /** Firebase drops names it doesn't accept without an error. */
    @Test
    fun namesAreAcceptedByFirebase() {
        val events = listOf(
            AppEvent.GameFinished,
            AppEvent.DeckUsed(Deck.Classic),
            AppEvent.ShopOpened,
            AppEvent.TrialStarted(Deck.Classic),
            AppEvent.UnlockBought,
        )
        assertEquals(events.size, events.map { it.name }.toSet().size)
        (events.map { it.name } + events.flatMap { it.parameters.keys }).forEach { name ->
            assertTrue(Regex("[a-z][a-z0-9_]{0,39}").matches(name), name)
        }
    }
}
