package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.runtime.Composable
import com.delacrixmorgan.kingscup.data.deck.Deck
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_classic
import kingscup.composeapp.generated.resources.deck_ringOfFire
import org.jetbrains.compose.resources.stringResource

/** The built-in decks follow the app's language, and a typed name stays as typed. */
@Composable
internal fun Deck.displayName(): String = name ?: when (id) {
    Deck.RingOfFire.id -> stringResource(Res.string.deck_ringOfFire)
    else -> stringResource(Res.string.deck_classic)
}
