package com.delacrixmorgan.kingscup.di

import com.delacrixmorgan.kingscup.canCountVisits
import com.delacrixmorgan.kingscup.core.local.LocalDataStore
import com.delacrixmorgan.kingscup.data.analytics.EventLogger
import com.delacrixmorgan.kingscup.data.analytics.FirebaseEventLogger
import com.delacrixmorgan.kingscup.data.analytics.NoEventLogger
import com.delacrixmorgan.kingscup.data.deck.DeckRepository
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.platform.Platform
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.platform
import com.delacrixmorgan.kingscup.platformModule
import com.delacrixmorgan.kingscup.ui.decks.DecksViewModel
import com.delacrixmorgan.kingscup.ui.settings.SettingsViewModel
import com.delacrixmorgan.kingscup.ui.styleguide.theme.ThemeViewModel
import com.delacrixmorgan.kingscup.ui.table.TableViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/** Lives as long as the app, for work that has to finish after a screen is gone. */
private const val APPLICATION_SCOPE = "ApplicationScope"

fun initKoin(appDeclaration: KoinAppDeclaration = {}) =
    startKoin {
        appDeclaration()
        modules(
            platformModule(),
            viewModelModule(),
            repositoryModule(),
        )
    }

fun viewModelModule() = module {
    viewModel { TableViewModel(get(), get(), get(), get()) }
    viewModel { DecksViewModel(get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), canCountVisits) }
    viewModel { ThemeViewModel(get()) }
}

fun repositoryModule() = module {
    single<EventLogger> { if (platform == Platform.Web) NoEventLogger else FirebaseEventLogger }
    single<PreferencesRepository> { PreferencesRepository(get(qualifier = named(LocalDataStore.Preferences.name))) }
    single<CoroutineScope>(named(APPLICATION_SCOPE)) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single<GameRepository> { GameRepository(get(named(LocalDataStore.Game.name)), get(named(APPLICATION_SCOPE))) }
    single<DeckRepository> { DeckRepository(get(named(LocalDataStore.Game.name)), get(named(APPLICATION_SCOPE)), Dispatchers.Default) }
}
