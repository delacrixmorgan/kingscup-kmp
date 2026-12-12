package com.delacrixmorgan.kingscup.ui.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.adaptive.HingeInfo
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.adaptive.HingeSplitLayout
import com.delacrixmorgan.kingscup.ui.adaptive.currentWindowLayout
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
import kotlin.math.max
import kotlin.math.min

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
            val windowLayout = currentWindowLayout()
            val hinge = windowLayout.separatingHinge
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
            when {
                // Half-opened: card face on one side of the fold, details and the button on the other.
                hinge != null -> CardHingeLayout(hinge = hinge, state = state, onAction = onAction, haptic = haptic, modifier = contentModifier)
                windowLayout.prefersSideBySide -> CardTwoPaneLayout(state = state, onAction = onAction, haptic = haptic, modifier = contentModifier)
                else -> CardSinglePaneLayout(state = state, onAction = onAction, haptic = haptic, modifier = contentModifier)
            }
        }
    )
    if (state.hasGameEnded) {
        Confetti()
    }
}

private val MaxCardSize = 480.dp
private val MinCardSize = 160.dp
private val MaxContentWidth = 480.dp

/**
 * Card face on top, details below it, button at the bottom.
 *
 * The details and button are measured first and the card face takes the height that is left
 * (up to [MaxCardSize]), so everything fits on screen even when the description wraps. Only when
 * the face would shrink below [MinCardSize] (for example in split screen) does the content scroll.
 */
@Composable
private fun CardSinglePaneLayout(
    state: CardUiState,
    onAction: (CardAction) -> Unit,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val availableHeight = maxHeight
        Layout(
            contents = listOf(
                { CardFace(state = state, modifier = Modifier.fillMaxSize()) },
                {
                    CardDetails(
                        state = state,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .widthIn(max = MaxContentWidth)
                            .fillMaxWidth()
                    )
                },
                { CardCloseButton(state = state, onAction = onAction, haptic = haptic) },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) { (faceMeasurables, detailsMeasurables, buttonMeasurables), constraints ->
            val width = constraints.maxWidth
            val looseConstraints = Constraints(maxWidth = width)
            val details = detailsMeasurables.first().measure(looseConstraints)
            val button = buttonMeasurables.first().measure(looseConstraints)

            val faceToDetailsGap = 16.dp.roundToPx()
            val minDetailsToButtonGap = 24.dp.roundToPx()
            val bottomGap = 32.dp.roundToPx()
            val fixedHeight = faceToDetailsGap + details.height + minDetailsToButtonGap + button.height + bottomGap

            val maxFaceSize = min(width - 32.dp.roundToPx(), MaxCardSize.roundToPx()).coerceAtLeast(0)
            val minFaceSize = min(MinCardSize.roundToPx(), maxFaceSize)
            val faceSize = (availableHeight.roundToPx() - fixedHeight).coerceIn(minFaceSize, maxFaceSize)
            val face = faceMeasurables.first().measure(Constraints.fixed(faceSize, faceSize))

            // At least the screen height, so the button sits at the bottom when there is spare room.
            val height = max(faceSize + fixedHeight, availableHeight.roundToPx())
            layout(width, height) {
                face.place((width - faceSize) / 2, 0)
                details.place((width - details.width) / 2, faceSize + faceToDetailsGap)
                button.place((width - button.width) / 2, height - bottomGap - button.height)
            }
        }
    }
}

@Composable
private fun CardTwoPaneLayout(
    state: CardUiState,
    onAction: (CardAction) -> Unit,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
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
        CardDetailsPane(
            state = state,
            onAction = onAction,
            haptic = haptic,
            modifier = Modifier.weight(1F).fillMaxHeight()
        )
    }
}

@Composable
private fun CardHingeLayout(
    hinge: HingeInfo,
    state: CardUiState,
    onAction: (CardAction) -> Unit,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    HingeSplitLayout(
        hinge = hinge,
        modifier = modifier,
        first = { CardFace(state = state, modifier = Modifier.padding(16.dp).widthIn(max = MaxCardSize).aspectRatio(1F)) },
        second = {
            CardDetailsPane(
                state = state,
                onAction = onAction,
                haptic = haptic,
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
            )
        }
    )
}

@Composable
private fun CardDetailsPane(
    state: CardUiState,
    onAction: (CardAction) -> Unit,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CardDetails(state = state, modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxWidth())
        Spacer(Modifier.height(32.dp))
        CardCloseButton(state = state, onAction = onAction, haptic = haptic)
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

@FoldablePreviews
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
