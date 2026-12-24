package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.CardDialog
import com.delacrixmorgan.kingscup.ui.component.loud.CardDialogColors
import com.delacrixmorgan.kingscup.ui.component.loud.OneLineText
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import com.delacrixmorgan.kingscup.ui.settings.NEW_GAME_EMOJI
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_applyDescription
import kingscup.composeapp.generated.resources.deck_applyDiscard
import kingscup.composeapp.generated.resources.deck_applyTitle
import kingscup.composeapp.generated.resources.deck_buttonApply
import kingscup.composeapp.generated.resources.settings_newGameLabel
import org.jetbrains.compose.resources.stringResource

/** For changes in the middle of a game. @param isLow On a low sheet, which needs the space for the cards. */
@Composable
internal fun ApplyChangesButton(onClick: () -> Unit, isLow: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.loudColors
    Box(
        modifier
            .fillMaxWidth()
            .focusRing(CircleShape)
            .clip(CircleShape)
            .background(colors.selected)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = if (isLow) 48.dp else 60.dp)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        OneLineText(stringResource(Res.string.deck_buttonApply), loudType.button, colors.onSelected)
    }
}

/** The game that is being played can't come back, and neither can the changes. Going back leaves both as they are. */
@Composable
internal fun ApplyChangesDialog(onKeepChanging: () -> Unit, onDiscard: () -> Unit, onStartNewGame: () -> Unit) {
    val colors = MaterialTheme.loudColors
    CardDialog(
        emoji = NEW_GAME_EMOJI,
        title = stringResource(Res.string.deck_applyTitle),
        description = stringResource(Res.string.deck_applyDescription),
        mainButton = stringResource(Res.string.settings_newGameLabel),
        otherButton = stringResource(Res.string.deck_applyDiscard),
        colors = CardDialogColors(colors.newGame, colors.onNewGame, colors.newGameButtonText, colors.newGameCancelButton),
        onMainButton = onStartNewGame,
        onDismiss = onKeepChanging,
        onOtherButton = onDiscard,
    )
}
