package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.data.platform.Platform
import com.delacrixmorgan.kingscup.platform
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.card_ace
import kingscup.composeapp.generated.resources.card_clubs
import kingscup.composeapp.generated.resources.card_diamonds
import kingscup.composeapp.generated.resources.card_hearts
import kingscup.composeapp.generated.resources.card_jack
import kingscup.composeapp.generated.resources.card_joker
import kingscup.composeapp.generated.resources.card_king
import kingscup.composeapp.generated.resources.card_name
import kingscup.composeapp.generated.resources.card_queen
import kingscup.composeapp.generated.resources.card_spades
import kingscup.composeapp.generated.resources.table_kingsPulled
import org.jetbrains.compose.resources.stringResource

/** For what is covered by something else, or on its way out. A screen reader should only find what is on top. */
internal fun Modifier.hiddenFromScreenReader(isHidden: Boolean = true): Modifier =
    if (isHidden) clearAndSetSemantics {} else this

/** For what lies under something else. Neither a screen reader nor the Tab key should get there. */
internal fun Modifier.coveredBySomething(isCovered: Boolean = true): Modifier =
    if (isCovered) focusProperties { canFocus = false }.hiddenFromScreenReader() else this

/** Says the [state] as well. Compose doesn't pass that on to a browser, so there it is a part of the [description]. */
internal fun SemanticsPropertyReceiver.describe(description: String, state: String?) {
    val isWeb = platform == Platform.Web
    contentDescription = if (isWeb && state != null) "$description, $state" else description
    if (!isWeb && state != null) stateDescription = state
}

/**
 * For a [text] on a button that also has something with a description. A browser only reads the descriptions then, so a card
 * would have a name but no rule.
 */
internal fun Modifier.readWithDescriptions(text: String): Modifier =
    if (platform == Platform.Web) semantics { contentDescription = text } else this

/** For one of several choices. In a browser it has to be checked and not selected, or a screen reader doesn't say which one it is. */
internal fun Modifier.choice(isSelected: Boolean): Modifier =
    if (platform == Platform.Web) semantics { toggleableState = ToggleableState(isSelected) } else this

/** In a browser everything new is read aloud. That is right for a card that opens, but not for all the cards that come back after it. */
internal fun Modifier.notReadAloud(size: Int): Modifier =
    if (platform == Platform.Web) semantics { collectionInfo = CollectionInfo(rowCount = size, columnCount = 1) } else this

/** "Queen of Diamonds", because the letter and the drawn suit don't say that by themselves. */
@Composable
internal fun GameCard.spokenName(): String {
    val suitName = when (suit) {
        Card.SuitType.Spade -> Res.string.card_spades
        Card.SuitType.Heart -> Res.string.card_hearts
        Card.SuitType.Club -> Res.string.card_clubs
        Card.SuitType.Diamond -> Res.string.card_diamonds
        Card.SuitType.Joker -> return stringResource(Res.string.card_joker)
    }
    return stringResource(Res.string.card_name, rank.spokenName(), stringResource(suitName))
}

@Composable
internal fun Card.RankType.spokenName(): String = when (this) {
    Card.RankType.Ace -> stringResource(Res.string.card_ace)
    Card.RankType.King -> stringResource(Res.string.card_king)
    Card.RankType.Queen -> stringResource(Res.string.card_queen)
    Card.RankType.Jack -> stringResource(Res.string.card_jack)
    Card.RankType.Joker -> stringResource(Res.string.card_joker)
    else -> toString()
}

/** What the crowns in the corners show. */
@Composable
internal fun spokenKings(kingsPulled: Int): String =
    stringResource(Res.string.table_kingsPulled, kingsPulled.toString(), Game.KINGS.toString())
