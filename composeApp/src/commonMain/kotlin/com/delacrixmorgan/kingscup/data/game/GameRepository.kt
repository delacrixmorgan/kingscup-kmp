package com.delacrixmorgan.kingscup.data.game

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.serialization.json.Json

/**
 * Holds the current game, and saves it on the device after every change.
 *
 * @param externalScope Lives as long as the app, so a save finishes even when the screen that asked for it is gone.
 */
class GameRepository(
    private val dataStore: DataStore<Preferences>,
    private val externalScope: CoroutineScope,
) {
    companion object {
        internal val KEY_GAME = stringPreferencesKey("game")
        private val json = Json { ignoreUnknownKeys = true }
    }

    private val _game = MutableStateFlow<Game?>(null)

    /** Null until [load] has finished. */
    val game: StateFlow<Game?> = _game.asStateFlow()

    /** Picks up the saved game, or deals a new one if there is none or it can't be read. */
    suspend fun load(jokersEnabled: Boolean) {
        externalScope.async {
            if (_game.value != null) return@async
            val loaded = savedGame()?.withJokers(jokersEnabled) ?: Game.deal(jokersEnabled)
            if (_game.compareAndSet(null, loaded)) save()
        }.await()
    }

    /** Changes the game, for example `update { it.pull(position) }`. The new game is visible before it is saved. */
    suspend fun update(change: (Game) -> Game) {
        val before = _game.getAndUpdate { game -> game?.let(change) }
        if (_game.value != before) externalScope.async { save() }.await()
    }

    private suspend fun savedGame(): Game? {
        val saved = try {
            dataStore.data.first()[KEY_GAME]
        } catch (_: IOException) {
            null
        } ?: return null
        return try {
            json.decodeFromString<Game>(saved).takeIf { it.isValid }
        } catch (_: IllegalArgumentException) { // Includes SerializationException
            null
        }
    }

    private suspend fun save() {
        try {
            // Reads the game inside edit, so the last write always has the newest game.
            dataStore.edit { it[KEY_GAME] = json.encodeToString(_game.value) }
        } catch (_: IOException) {
            // For example a full disk. The game goes on, it just can't be picked up again later.
        }
    }
}
