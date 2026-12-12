package com.delacrixmorgan.kingscup.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.ui.component.JokerList
import com.delacrixmorgan.kingscup.ui.component.bounceClickEffect
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.board_buttonExitGame
import kingscup.composeapp.generated.resources.board_buttonNewGame
import kingscup.composeapp.generated.resources.board_cardsLeft
import kingscup.composeapp.generated.resources.board_gameOver
import kingscup.composeapp.generated.resources.board_tauntOne
import kingscup.composeapp.generated.resources.ic_close
import kingscup.composeapp.generated.resources.ic_restart_alt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun BoardStatusSection(
    state: BoardUiState,
    onAction: (BoardAction) -> Unit,
    modifier: Modifier = Modifier,
    endsAtScreenEdge: Boolean = true,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    BoxWithConstraints(modifier) {
        val cookieSize = (maxHeight * 0.26F).coerceIn(56.dp, 160.dp)
        if (state.jokerEnabled) {
            // The tabs always hug the screen edges, at every window size.
            JokerList(
                jokers = state.jokers,
                // Beside the cards or a fold, the end tabs no longer touch a screen edge.
                attachedEnd = endsAtScreenEdge,
                onJokerClicked = { onAction(BoardAction.OnJokerClicked(it)) },
            )
        }
        // Only the status text is capped, so it stays readable on wide windows.
        StatusColumn(
            state = state,
            onAction = onAction,
            cookieSize = cookieSize,
            haptic = haptic,
            modifier = Modifier.align(Alignment.Center).widthIn(max = MaxStatusWidth)
        )
    }
}

private val MaxStatusWidth = 600.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatusColumn(
    state: BoardUiState,
    onAction: (BoardAction) -> Unit,
    cookieSize: Dp,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    // Scrolls rather than clipping the game-over buttons when there is not enough height.
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 52.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(cookieSize).background(MaterialTheme.colorScheme.secondaryContainer, MaterialShapes.Cookie12Sided.toShape()))
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (!state.hasGameEnded) stringResource(state.taunt ?: Res.string.board_tauntOne) else stringResource(Res.string.board_gameOver),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onPrimaryFixed,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.board_cardsLeft, state.cards.size),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryFixed,
                textAlign = TextAlign.Center
            )
            if (state.hasGameEnded) {
                Spacer(Modifier.height(16.dp))
                val size = ButtonDefaults.MediumContainerHeight
                Button(
                    modifier = Modifier
                        .heightIn(size)
                        .padding(horizontal = 16.dp)
                        .align(Alignment.CenterHorizontally)
                        .bounceClickEffect(),
                    contentPadding = ButtonDefaults.contentPaddingFor(size),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onAction(BoardAction.OnRestartClicked)
                    },
                ) {
                    Icon(
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(size)),
                        painter = painterResource(Res.drawable.ic_restart_alt),
                        contentDescription = null
                    )
                    Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(size)))
                    Text(stringResource(Res.string.board_buttonNewGame), style = ButtonDefaults.textStyleFor(size))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    modifier = Modifier
                        .heightIn(size)
                        .padding(horizontal = 16.dp)
                        .align(Alignment.CenterHorizontally)
                        .bounceClickEffect(),
                    contentPadding = ButtonDefaults.contentPaddingFor(size),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onAction(BoardAction.OnExitClicked)
                    },
                ) {
                    Icon(
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(size)),
                        painter = painterResource(Res.drawable.ic_close),
                        contentDescription = null
                    )
                    Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(size)))
                    Text(stringResource(Res.string.board_buttonExitGame), style = ButtonDefaults.textStyleFor(size))
                }
            }
        }
    }
}