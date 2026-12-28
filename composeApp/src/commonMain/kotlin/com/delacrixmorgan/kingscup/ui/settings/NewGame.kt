package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.AnimatedEmoji
import com.delacrixmorgan.kingscup.ui.component.loud.CardDialog
import com.delacrixmorgan.kingscup.ui.component.loud.CardDialogColors
import com.delacrixmorgan.kingscup.ui.component.loud.loudBackground
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.settings_newGameCancel
import kingscup.composeapp.generated.resources.settings_newGameConfirmDescription
import kingscup.composeapp.generated.resources.settings_newGameConfirmTitle
import kingscup.composeapp.generated.resources.settings_newGameDescription
import kingscup.composeapp.generated.resources.settings_newGameLabel
import kingscup.composeapp.generated.resources.settings_shuffleCancel
import kingscup.composeapp.generated.resources.settings_shuffleConfirmDescription
import kingscup.composeapp.generated.resources.settings_shuffleConfirmTitle
import kingscup.composeapp.generated.resources.settings_shuffleDescription
import kingscup.composeapp.generated.resources.settings_shuffleLabel
import org.jetbrains.compose.resources.stringResource

/** For starting again in the middle of a game. */
@Composable
internal fun NewGameBanner(onClick: () -> Unit) = GameBanner(
    title = stringResource(Res.string.settings_newGameLabel),
    description = stringResource(Res.string.settings_newGameDescription),
    emoji = NEW_GAME_EMOJI,
    onClick = onClick,
)

/** For another order before the first card is pulled. */
@Composable
internal fun ShuffleBanner(onClick: () -> Unit) = GameBanner(
    title = stringResource(Res.string.settings_shuffleLabel),
    description = stringResource(Res.string.settings_shuffleDescription),
    emoji = SHUFFLE_EMOJI,
    onClick = onClick,
)

@Composable
private fun GameBanner(title: String, description: String, emoji: String, onClick: () -> Unit) {
    val colors = MaterialTheme.loudColors
    Row(
        Modifier
            .fillMaxWidth()
            .focusRing(RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .loudBackground(colors.newGame, left = 0.7F, right = 0.35F)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1F), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                color = colors.onNewGame,
                style = loudType.sheetTitle.copy(fontSize = 27.sp),
            )
            Text(
                text = description,
                color = colors.onNewGame,
                style = loudType.settingsRow.copy(fontSize = 16.sp),
            )
        }
        Box(Modifier.clearAndSetSemantics {}) { AnimatedEmoji(emoji, size = 46.dp, iterations = 1) }
    }
}

/** Asks once more, because the game that is being played can't come back. */
@Composable
internal fun NewGameDialog(onKeepPlaying: () -> Unit, onStartNewGame: () -> Unit) {
    val colors = MaterialTheme.loudColors
    CardDialog(
        emoji = NEW_GAME_EMOJI,
        title = stringResource(Res.string.settings_newGameConfirmTitle),
        description = stringResource(Res.string.settings_newGameConfirmDescription),
        mainButton = stringResource(Res.string.settings_newGameLabel),
        otherButton = stringResource(Res.string.settings_newGameCancel),
        colors = CardDialogColors(colors.newGame, colors.onNewGame, colors.newGameButtonText, colors.newGameCancelButton),
        onMainButton = onStartNewGame,
        onDismiss = onKeepPlaying,
    )
}

/** Asks first as well, so that a tap by mistake doesn't change the table. */
@Composable
internal fun ShuffleDialog(onKeepOrder: () -> Unit, onShuffle: () -> Unit) {
    val colors = MaterialTheme.loudColors
    CardDialog(
        emoji = SHUFFLE_EMOJI,
        title = stringResource(Res.string.settings_shuffleConfirmTitle),
        description = stringResource(Res.string.settings_shuffleConfirmDescription),
        mainButton = stringResource(Res.string.settings_shuffleLabel),
        otherButton = stringResource(Res.string.settings_shuffleCancel),
        colors = CardDialogColors(colors.newGame, colors.onNewGame, colors.newGameButtonText, colors.newGameCancelButton),
        onMainButton = onShuffle,
        onDismiss = onKeepOrder,
    )
}

internal const val NEW_GAME_EMOJI = "\uD83C\uDF7B" // 🍻
private const val SHUFFLE_EMOJI = "\uD83E\uDEE3" // 🫣
