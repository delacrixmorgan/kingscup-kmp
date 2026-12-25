package com.delacrixmorgan.kingscup.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.delacrixmorgan.kingscup.core.local.LocalDataStore
import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.deck.DeckRepository
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertSame

class KoinTest {
    @Test
    fun repositoriesCanBeCreatedAndAreShared() {
        val dataStores = module {
            LocalDataStore.entries.forEach { store -> single<DataStore<Preferences>>(named(store.name)) { FakeDataStore() } }
        }
        val koin = koinApplication { modules(dataStores, repositoryModule()) }.koin
        assertSame(koin.get<GameRepository>(), koin.get<GameRepository>())
        assertSame(koin.get<DeckRepository>(), koin.get<DeckRepository>())
        assertSame(koin.get<PreferencesRepository>(), koin.get<PreferencesRepository>())
    }
}
