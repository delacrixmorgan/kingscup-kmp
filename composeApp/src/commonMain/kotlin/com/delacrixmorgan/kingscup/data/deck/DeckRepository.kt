package com.delacrixmorgan.kingscup.data.deck

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement

/**
 * The built-in decks, and the ones people made themselves, which are saved on the device.
 *
 * @param externalScope Lives as long as the app, so a save finishes even when the screen that asked for it is gone.
 */
class DeckRepository(
    private val dataStore: DataStore<Preferences>,
    private val externalScope: CoroutineScope,
    private val defaultDispatcher: CoroutineDispatcher,
) {
    companion object {
        internal val KEY_DECKS = stringPreferencesKey("decks")
        internal val KEY_SELECTED_DECK = stringPreferencesKey("selectedDeck")
        private val json = Json { ignoreUnknownKeys = true }
    }

    private val preferencesFlow: Flow<Preferences>
        get() = dataStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val decksFlow: Flow<List<Deck>>
        get() = preferencesFlow
            .map { Deck.builtIn + it.savedDecks() }
            .distinctUntilChanged()
            .flowOn(defaultDispatcher)

    val selectedDeckFlow: Flow<Deck>
        get() = preferencesFlow
            .map { preferences ->
                val id = preferences[KEY_SELECTED_DECK]
                (Deck.builtIn + preferences.savedDecks()).firstOrNull { it.id == id } ?: Deck.Classic
            }
            .distinctUntilChanged()
            .flowOn(defaultDispatcher)

    /**
     * Replaces the decks people made themselves, and which deck is selected. That is saved together, so it can't go half
     * wrong. Throws an [IOException] if it can't be written.
     */
    suspend fun saveDecks(ownDecks: List<Deck>, selectedId: String) {
        require(ownDecks.none { it.isBuiltIn }) { "Built-in decks can't be changed, save a copy instead" }
        externalScope.async {
            dataStore.edit { preferences ->
                preferences[KEY_DECKS] = json.encodeToString(ownDecks.map { it.toSavedDeck() })
                preferences[KEY_SELECTED_DECK] = selectedId
            }
        }.await()
    }

    private fun Preferences.savedDecks(): List<Deck> {
        val saved = this[KEY_DECKS] ?: return emptyList()
        val decks = decodeOrNull { json.decodeFromString<JsonArray>(saved) } ?: return emptyList()
        // One at a time, so a deck that can't be read doesn't take the others with it.
        return decks.mapNotNull { deck -> decodeOrNull { json.decodeFromJsonElement<SavedDeck>(deck).toDeck() } }
    }

    private inline fun <T> decodeOrNull(decode: () -> T): T? = try {
        decode()
    } catch (_: IllegalArgumentException) { // Includes SerializationException
        null
    }
}
