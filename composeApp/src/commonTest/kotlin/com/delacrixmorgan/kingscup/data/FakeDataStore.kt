package com.delacrixmorgan.kingscup.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps preferences in memory. Two repositories that share one behave like the app before and after a restart. */
class FakeDataStore : DataStore<Preferences> {
    private val preferences = MutableStateFlow(emptyPreferences())
    private val mutex = Mutex()

    var isBroken = false

    /** Reading still works, as on a phone without any space left. */
    var isFull = false
    var writeTimeInMs = 0L

    override val data: Flow<Preferences> = flow {
        if (isBroken) throw IOException("Can't read")
        emitAll(preferences)
    }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = mutex.withLock {
        if (isBroken || isFull) throw IOException("Can't write")
        delay(writeTimeInMs)
        transform(preferences.value).also { preferences.value = it }
    }
}
