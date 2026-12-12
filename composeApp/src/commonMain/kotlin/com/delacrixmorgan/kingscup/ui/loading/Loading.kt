package com.delacrixmorgan.kingscup.ui.loading

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.adaptive.HingeSplitLayout
import com.delacrixmorgan.kingscup.ui.adaptive.currentWindowLayout
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.loading_title
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoadingRoot(viewModel: LoadingViewModel, navHostController: NavHostController) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoadingScreen(state = state, onAction = { viewModel.onAction(navHostController, it) })
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingScreen(
    state: LoadingUiState,
    onAction: (LoadingAction) -> Unit,
    haptic: HapticFeedback = LocalHapticFeedback.current
) {
    val scale = remember { Animatable(0F) }
    val indicator = @Composable {
        LoadingIndicator(
            modifier = Modifier.size(128.dp)
                .graphicsLayer(
                    scaleX = scale.value,
                    scaleY = scale.value,
                ),
            color = MaterialTheme.colorScheme.secondaryContainer
        )
    }
    val title = @Composable {
        Text(
            text = stringResource(Res.string.loading_title),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )
    }
    val hinge = currentWindowLayout().separatingHinge
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        if (hinge != null) {
            // Half-opened: keep the indicator and the title off the fold.
            HingeSplitLayout(hinge = hinge, modifier = Modifier.fillMaxSize(), first = { indicator() }, second = { title() })
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                indicator()
                title()
            }
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        onBackCompleted = {},
    )
    LaunchedEffect(Unit) {
        delay(200L)
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        scale.animateTo(
            targetValue = 1F,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }
    LaunchedEffect(state.openBoardScreen) {
        if (state.openBoardScreen) {
            delay(1_500L)
            onAction(LoadingAction.OpenBoardScreen)
        }
    }
}

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        LoadingScreen(
            state = LoadingUiState(),
            onAction = {}
        )
    }
}