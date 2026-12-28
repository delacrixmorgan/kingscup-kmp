package com.delacrixmorgan.kingscup.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.delacrixmorgan.kingscup.ui.decks.DecksRoot
import com.delacrixmorgan.kingscup.ui.decks.DecksViewModel
import com.delacrixmorgan.kingscup.ui.settings.LanguagesRoot
import com.delacrixmorgan.kingscup.ui.settings.SettingsRoot
import com.delacrixmorgan.kingscup.ui.styleguide.StyleGuideRoot
import com.delacrixmorgan.kingscup.ui.table.TableRoot
import com.delacrixmorgan.kingscup.ui.table.TableViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AppNavDisplay(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(savedRoutes, Route.Table)
    val navigator = remember(backStack) { Navigator(backStack) }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = navigator::goBack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Route.Table> { TableWithSheets(onOpenStyleGuide = { navigator.open(Route.StyleGuide) }) }
            entry<Route.StyleGuide> { StyleGuideRoot(koinViewModel(), onBack = navigator::goBack) }
        },
    )
}

@Composable
private fun TableWithSheets(onOpenStyleGuide: () -> Unit) {
    val tableViewModel = koinViewModel<TableViewModel>()
    val decksViewModel = koinViewModel<DecksViewModel>()
    DecksRoot(
        viewModel = decksViewModel,
        settings = { layout ->
            SettingsRoot(
                viewModel = koinViewModel(),
                layout = layout,
                onBack = decksViewModel::goBack,
                onClose = decksViewModel::close,
                onStartNewGame = decksViewModel::startNewGame,
                onShuffleCards = decksViewModel::shuffleCards,
                onOpenLanguages = decksViewModel::openLanguages,
                onOpenStyleGuide = onOpenStyleGuide,
            )
        },
        languages = { layout -> LanguagesRoot(layout, onBack = decksViewModel::goBack, onClose = decksViewModel::close) },
    ) { isCovered ->
        TableRoot(tableViewModel, isCovered, onOpenDecks = decksViewModel::openDeckList, onEditCard = decksViewModel::editOpenCard)
    }
}
