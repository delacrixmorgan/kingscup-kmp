package com.delacrixmorgan.kingscup.ui.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.component.AnimatedEmoji
import com.delacrixmorgan.kingscup.ui.component.AppBar
import com.delacrixmorgan.kingscup.ui.component.AppScaffold
import com.delacrixmorgan.kingscup.ui.component.Confetti
import com.delacrixmorgan.kingscup.ui.component.NavigationBackIcon
import com.delacrixmorgan.kingscup.ui.component.bounceClickEffect
import com.delacrixmorgan.kingscup.ui.extensions.getMaterialShape
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.card_buttonDone
import kingscup.composeapp.generated.resources.card_buttonGameOver
import kingscup.composeapp.generated.resources.ic_done
import kingscup.composeapp.generated.resources.ic_local_drink
import kingscup.composeapp.generated.resources.rules_kingDescription
import kingscup.composeapp.generated.resources.rules_kingEmoji
import kingscup.composeapp.generated.resources.rules_kingLabel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CardRoot(viewModel: CardViewModel, navHostController: NavHostController) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CardScreen(state = state, onAction = { viewModel.onAction(navHostController, it) })
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        onBackCompleted = { viewModel.onAction(navHostController, CardAction.OnCloseScreen) },
    )
}

@Composable
fun CardScreen(
    state: CardUiState,
    onAction: (CardAction) -> Unit,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    AppScaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = state.rank,
                navigationIcon = { NavigationBackIcon { onAction(CardAction.OnCloseScreen) } },
                scrollBehavior = scrollBehavior,
            )
        },
        content = { innerPadding ->
            BoxWithConstraints(Modifier.fillMaxSize().padding(innerPadding)) {
                if (maxWidth >= ExpandedLayoutMinWidth) {
                    CardTwoPaneLayout(state = state, onAction = onAction, haptic = haptic)
                } else {
                    CardSinglePaneLayout(state = state, onAction = onAction, haptic = haptic)
                }
            }
        }
    )
    if (state.hasGameEnded) {
        Confetti()
    }
}

private val ExpandedLayoutMinWidth = 600.dp
private val MaxCardSize = 480.dp
private val MaxContentWidth = 480.dp

@Composable
private fun CardSinglePaneLayout(
    state: CardUiState,
    onAction: (CardAction) -> Unit,
    haptic: HapticFeedback,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CardFace(
            state = state,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = MaxCardSize)
                .fillMaxWidth()
                .aspectRatio(1F)
        )
        Spacer(Modifier.height(16.dp))
        CardDetails(
            state = state,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
        )
        Spacer(Modifier.weight(1F))
        CardCloseButton(state = state, onAction = onAction, haptic = haptic)
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun CardTwoPaneLayout(
    state: CardUiState,
    onAction: (CardAction) -> Unit,
    haptic: HapticFeedback,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1F).fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            // Largest square that fits the pane, so the card never stretches past the screen height.
            CardFace(state = state, modifier = Modifier.aspectRatio(1F))
        }
        Column(
            modifier = Modifier
                .weight(1F)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CardDetails(state = state, modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxWidth())
            Spacer(Modifier.height(32.dp))
            CardCloseButton(state = state, onAction = onAction, haptic = haptic)
        }
    }
}

@Composable
private fun CardFace(state: CardUiState, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = state.suit.getMaterialShape()
        ),
        contentAlignment = Alignment.Center
    ) {
        state.emoji?.let { AnimatedEmoji(stringResource(it)) }
    }
}

@Composable
private fun CardDetails(state: CardUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        state.label?.let {
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        state.description?.let {
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.titleLargeEmphasized,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CardCloseButton(
    state: CardUiState,
    onAction: (CardAction) -> Unit,
    haptic: HapticFeedback,
) {
    val size = ButtonDefaults.ExtraLargeContainerHeight
    Button(
        modifier = Modifier
            .heightIn(size)
            .padding(horizontal = 16.dp)
            .bounceClickEffect(),
        contentPadding = ButtonDefaults.contentPaddingFor(size),
        enabled = state.closeButtonEnabled,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onAction(CardAction.OnCloseScreen)
        },
    ) {
        Icon(
            painter = painterResource(if (!state.hasGameEnded) Res.drawable.ic_done else Res.drawable.ic_local_drink),
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(size)),
            contentDescription = null
        )
        Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(size)))
        Text(
            text = if (!state.hasGameEnded) stringResource(Res.string.card_buttonDone) else stringResource(Res.string.card_buttonGameOver),
            style = ButtonDefaults.textStyleFor(size)
        )
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        CardScreen(
            state = CardUiState(
                suit = Card.SuitType.Joker,
                rank = "K",
                emoji = Res.string.rules_kingEmoji,
                label = Res.string.rules_kingLabel,
                description = Res.string.rules_kingDescription,
            ),
            onAction = {}
        )
    }
}

@Preview(widthDp = 841, heightDp = 701)
@Composable
private fun ExpandedPreview() {
    AppTheme {
        CardScreen(
            state = CardUiState(
                suit = Card.SuitType.Joker,
                rank = "K",
                emoji = Res.string.rules_kingEmoji,
                label = Res.string.rules_kingLabel,
                description = Res.string.rules_kingDescription,
            ),
            onAction = {}
        )
    }
}
