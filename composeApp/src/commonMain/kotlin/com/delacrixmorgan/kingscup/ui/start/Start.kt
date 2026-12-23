package com.delacrixmorgan.kingscup.ui.start

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalDensity
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.adaptive.HingeSplitLayout
import com.delacrixmorgan.kingscup.ui.adaptive.currentWindowLayout
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.composables.core.SheetDetent.Companion.FullyExpanded
import com.composables.core.SheetDetent.Companion.Hidden
import com.composables.core.rememberModalBottomSheetState
import com.delacrixmorgan.kingscup.data.localemanager.rememberLocaleHelper
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.component.BoxBackground
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.app_name
import kingscup.composeapp.generated.resources.ic_arrow_forward
import kingscup.composeapp.generated.resources.ic_chevron_right
import kingscup.composeapp.generated.resources.ic_devices
import kingscup.composeapp.generated.resources.ic_favorite
import kingscup.composeapp.generated.resources.ic_public
import kingscup.composeapp.generated.resources.img_logo
import kingscup.composeapp.generated.resources.start_bannerWebDescription
import kingscup.composeapp.generated.resources.start_bannerWebTitle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun StartRoot(viewModel: StartViewModel, navHostController: NavHostController) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StartScreen(state = state, onAction = { viewModel.onAction(navHostController, it) })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartScreen(
    state: StartUiState,
    onAction: (StartAction) -> Unit,
    uriHandler: UriHandler = LocalUriHandler.current,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
) {
    val localeHelper = rememberLocaleHelper()
    BoxBackground {
        StartContent(onAction)
    }

    val sheetState = rememberModalBottomSheetState(initialDetent = Hidden)
    LocaleBottomSheetSelector(
        sheetState = sheetState,
        state = state,
        onAction = onAction
    )

    LaunchedEffect(state.showLocalisationBottomSheet, lifecycleOwner) {
        sheetState.targetDetent = if (state.showLocalisationBottomSheet) FullyExpanded else Hidden
    }
    LaunchedEffect(state.selectedLocale, lifecycleOwner) {
        localeHelper.setLanguage(state.selectedLocale.code)
    }
    LaunchedEffect(state.openContactUs, lifecycleOwner) {
        if (state.openContactUs) {
            val email = "delacrixmorgan@gmail.com"
            val subject = "King's Cup - Translation Request"
            uriHandler.openUri("mailto:$email?subject=$subject")
            onAction(StartAction.OpenContactUs(open = false))
        }
    }
    LaunchedEffect(state.openWebVersion, lifecycleOwner) {
        if (state.openWebVersion) {
            uriHandler.openUri(WebVersionUrl)
            onAction(StartAction.OpenWebVersion(open = false))
        }
    }
    LaunchedEffect(state.openAppSettings, lifecycleOwner) {
        if (state.openAppSettings) {
            localeHelper.openAppSettings()
            onAction(StartAction.OnLocalisationAppSettingsOpened)
        }
    }
}

private const val WebVersionUrl = "https://delacrixmorgan.github.io/kingscup-kmp/"

/** BoxBackground splits the screen 2.12 : 1, so the colour boundary sits this share of the height above the bottom. */
private const val BackgroundBoundaryFraction = 1F / 3.12F
private val LargeFabSize = 96.dp
private val ShortWindowHeight = 600.dp

@Composable
private fun BoxScope.StartContent(onAction: (StartAction) -> Unit) {
    val windowLayout = currentWindowLayout()
    val density = LocalDensity.current
    val topInset = with(density) { WindowInsets.safeDrawing.getTop(this).toDp() }
    val bottomInset = with(density) { WindowInsets.safeDrawing.getBottom(this).toDp() }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        // This box is padded at the top only, so it reaches the bottom of the screen and the screen is
        // maxHeight + topInset tall. Measured from the bottom, the large button sits on the colour boundary.
        val boundaryFromBottom = (maxHeight + topInset) * BackgroundBoundaryFraction
        val actionsBottomSpace = (boundaryFromBottom - LargeFabSize / 2).coerceAtLeast(bottomInset + 16.dp)
        val hinge = windowLayout.separatingHinge
        // Short windows (landscape, cover screens) put the logo beside the title to save height.
        val isShortWindow = maxHeight < ShortWindowHeight

        if (hinge != null && hinge.isVertical) {
            // Book posture: keep the title and the Play button off the fold.
            HingeSplitLayout(
                hinge = hinge,
                modifier = Modifier.fillMaxSize(),
                first = {
                    StartHeader(
                        compact = false,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = boundaryFromBottom + 24.dp)
                    )
                },
                second = {
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StartActions(onAction)
                        StartFooter(isShortWindow, actionsBottomSpace, bottomInset, onAction)
                    }
                }
            )
        } else {
            // Scrolls instead of pushing the logo off the top on very short windows.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StartHeader(compact = isShortWindow)
                Spacer(Modifier.height(24.dp))
                StartActions(onAction)
                StartFooter(isShortWindow, actionsBottomSpace, bottomInset, onAction)
            }
        }
    }
}

@Composable
private fun StartHeader(compact: Boolean, modifier: Modifier = Modifier) {
    val title = @Composable {
        Text(
            stringResource(Res.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onPrimaryFixed
        )
    }
    if (compact) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Image(
                modifier = Modifier.widthIn(max = 64.dp),
                painter = painterResource(Res.drawable.img_logo),
                contentDescription = null
            )
            Spacer(Modifier.width(16.dp))
            title()
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                modifier = Modifier.widthIn(max = 100.dp),
                painter = painterResource(Res.drawable.img_logo),
                contentDescription = null
            )
            Spacer(Modifier.height(36.dp))
            title()
        }
    }
}

@Composable
private fun StartActions(onAction: (StartAction) -> Unit, modifier: Modifier = Modifier) {
    Row(
        // Capped so the side buttons stay close to Play on wide screens.
        modifier = modifier.widthIn(max = 360.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmallFloatingActionButton(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = CircleShape,
            onClick = { onAction(StartAction.OnSupportClicked) },
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_favorite),
                contentDescription = "Support"
            )
        }

        LargeFloatingActionButton(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = CircleShape,
            onClick = { onAction(StartAction.OnSetupClicked) },
        ) {
            Icon(
                modifier = Modifier.size(40.dp),
                painter = painterResource(Res.drawable.ic_arrow_forward),
                contentDescription = "Setup game"
            )
        }

        SmallFloatingActionButton(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = CircleShape,
            onClick = { onAction(StartAction.OnLocalisationClicked) },
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_public),
                contentDescription = "Change Language"
            )
        }
    }
}

/** Fills the space below the buttons, and only grows past [minHeight] when the banner needs more room. */
@Composable
private fun StartFooter(compact: Boolean, minHeight: Dp, bottomInset: Dp, onAction: (StartAction) -> Unit) {
    Box(
        modifier = Modifier.heightIn(min = minHeight),
        contentAlignment = Alignment.BottomCenter
    ) {
        WebVersionBanner(
            compact = compact,
            onClick = { onAction(StartAction.OpenWebVersion(open = true)) },
            modifier = Modifier.padding(
                start = 20.dp,
                end = 20.dp,
                top = if (compact) 8.dp else 24.dp,
                bottom = bottomInset + if (compact) 8.dp else 16.dp
            )
        )
    }
}

@Composable
private fun WebVersionBanner(compact: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .semantics { role = Role.Button },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        // Same tone as the floating action buttons above it.
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                modifier = Modifier.size(if (compact) 24.dp else 32.dp),
                painter = painterResource(Res.drawable.ic_devices),
                contentDescription = null
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1F)) {
                Text(
                    text = stringResource(Res.string.start_bannerWebTitle),
                    style = MaterialTheme.typography.labelLarge
                )
                // Short windows only have room for one line.
                if (!compact) {
                    Text(
                        text = stringResource(Res.string.start_bannerWebDescription),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Icon(
                modifier = Modifier.size(24.dp),
                painter = painterResource(Res.drawable.ic_chevron_right),
                contentDescription = null
            )
        }
    }
}

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        StartScreen(
            state = StartUiState(),
            onAction = {}
        )
    }
}