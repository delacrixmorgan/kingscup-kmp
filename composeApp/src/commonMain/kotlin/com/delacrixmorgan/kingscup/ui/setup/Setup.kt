package com.delacrixmorgan.kingscup.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.theme.appListItemColors
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.adaptive.currentWindowLayout
import com.delacrixmorgan.kingscup.ui.component.ResponsiveColumn
import com.delacrixmorgan.kingscup.ui.component.AppBar
import com.delacrixmorgan.kingscup.ui.component.AppScaffold
import com.delacrixmorgan.kingscup.ui.component.NavigationBackIcon
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.ic_bedtime
import kingscup.composeapp.generated.resources.ic_chevron_right
import kingscup.composeapp.generated.resources.ic_play_arrow
import kingscup.composeapp.generated.resources.ic_settings_suggest
import kingscup.composeapp.generated.resources.ic_wb_sunny
import kingscup.composeapp.generated.resources.setup_buttonPlay
import kingscup.composeapp.generated.resources.setup_jokersDescription
import kingscup.composeapp.generated.resources.setup_jokersLabel
import kingscup.composeapp.generated.resources.setup_rulesDescription
import kingscup.composeapp.generated.resources.setup_rulesLabel
import kingscup.composeapp.generated.resources.setup_themeDark
import kingscup.composeapp.generated.resources.setup_themeLabel
import kingscup.composeapp.generated.resources.setup_themeLight
import kingscup.composeapp.generated.resources.setup_themeSystem
import kingscup.composeapp.generated.resources.setup_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SetupRoot(viewModel: SetupViewModel, navHostController: NavHostController) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SetupScreen(state = state, onAction = { viewModel.onAction(navHostController, it) })
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SetupScreen(
    state: SetupUiState,
    onAction: (SetupAction) -> Unit,
) {
    AppScaffold(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(Res.string.setup_title),
                navigationIcon = { NavigationBackIcon { onAction(SetupAction.OnBackClicked) } },
                scrollBehavior = scrollBehavior,
            )
        },
        content = { innerPadding ->
            val windowLayout = currentWindowLayout()
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
            if (windowLayout.prefersSideBySide) {
                // Wide or short landscape windows: settings on one side, Play always visible on the other.
                Row(contentModifier) {
                    ResponsiveColumn(Modifier.weight(1F)) {
                        ToggleSection(state, onAction)
                        Spacer(Modifier.height(16.dp))
                    }
                    Box(Modifier.weight(1F).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        PlayButton(onAction)
                    }
                }
            } else {
                ResponsiveColumn(contentModifier) {
                    ToggleSection(state, onAction)
                    Spacer(Modifier.height(16.dp))
                    Spacer(Modifier.weight(1F))
                    PlayButton(onAction, Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayButton(onAction: (SetupAction) -> Unit, modifier: Modifier = Modifier) {
    val size = ButtonDefaults.ExtraLargeContainerHeight
    Button(
        modifier = modifier
            .heightIn(size)
            .padding(horizontal = 16.dp),
        contentPadding = ButtonDefaults.contentPaddingFor(size),
        onClick = { onAction(SetupAction.OnStartClicked) }
    ) {
        Icon(
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(size)),
            contentDescription = null,
            painter = painterResource(Res.drawable.ic_play_arrow)
        )
        Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(size)))
        Text(stringResource(Res.string.setup_buttonPlay), style = ButtonDefaults.textStyleFor(size))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ToggleSection(
    state: SetupUiState,
    onAction: (SetupAction) -> Unit,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        ListItem(
            modifier = Modifier.clickable {
                haptic.performHapticFeedback(if (!state.jokersEnabled) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onAction(SetupAction.OnJokerSettingsToggled)
            },
            colors = appListItemColors(),
            headlineContent = { Text(stringResource(Res.string.setup_jokersLabel)) },
            supportingContent = { Text(stringResource(Res.string.setup_jokersDescription)) },
            trailingContent = {
                Switch(
                    checked = state.jokersEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                        onAction(SetupAction.OnJokerSettingsToggled)
                    }
                )
            }
        )

        ListItem(
            modifier = Modifier.clickable { onAction(SetupAction.OnRulesClicked) },
            colors = appListItemColors(),
            headlineContent = { Text(stringResource(Res.string.setup_rulesLabel)) },
            supportingContent = { Text(stringResource(Res.string.setup_rulesDescription)) },
            trailingContent = { Icon(painter = painterResource(Res.drawable.ic_chevron_right), contentDescription = null) }
        )

        ListItem(
            colors = appListItemColors(),
            headlineContent = { Text(stringResource(Res.string.setup_themeLabel)) }
        )
        FlowRow(
            Modifier
                .background(appListItemColors().containerColor)
                .padding(16.dp)
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
        ) {
            ThemePreference.entries.forEach { theme ->
                val (icon, name) = when (theme) {
                    ThemePreference.System -> Res.drawable.ic_settings_suggest to stringResource(Res.string.setup_themeSystem)
                    ThemePreference.Light -> Res.drawable.ic_wb_sunny to stringResource(Res.string.setup_themeLight)
                    ThemePreference.Dark -> Res.drawable.ic_bedtime to stringResource(Res.string.setup_themeDark)
                }
                ToggleButton(
                    modifier = Modifier.weight(1F).semantics { role = Role.RadioButton },
                    checked = state.selectedTheme == theme,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onAction(SetupAction.OnThemeSelected(theme))
                    },
                    shapes = when (theme.ordinal) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        ThemePreference.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                ) {
                    Icon(painter = painterResource(icon), contentDescription = name)
                    Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                    Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        SetupScreen(
            state = SetupUiState(),
            onAction = {}
        )
    }
}