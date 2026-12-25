package com.delacrixmorgan.kingscup

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

/** Saves in localStorage, which stays after the tab is closed. */
fun createDataStore(name: String): DataStore<Preferences> = BrowserDataStore(
    PreferenceDataStoreFactory.create(
        storage = WebLocalStorage(PreferencesSerializer, name),
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }, // Start again instead of crashing on every visit
    )
)

/**
 * For a browser that doesn't let the app save, for example because cookies are blocked or there is no space left. Its errors
 * aren't an [Exception], so the app wouldn't expect them. The game still works then, but can't be picked up again later.
 */
private class BrowserDataStore(private val delegate: DataStore<Preferences>) : DataStore<Preferences> {
    override val data: Flow<Preferences> = delegate.data.catch { if (it is Exception) throw it else emit(emptyPreferences()) }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = try {
        delegate.updateData(transform)
    } catch (e: Exception) {
        throw e
    } catch (e: Throwable) {
        throw IOException("The browser can't save", e)
    }
}
