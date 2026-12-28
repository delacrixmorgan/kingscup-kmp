package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delacrixmorgan.kingscup.data.localemanager.rememberLocaleHelper
import com.delacrixmorgan.kingscup.data.platform.Platform
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import com.delacrixmorgan.kingscup.getVersionCode
import com.delacrixmorgan.kingscup.getVersionName
import com.delacrixmorgan.kingscup.platform
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.component.loud.SaveFailedMessage
import com.delacrixmorgan.kingscup.ui.component.loud.SheetHeader
import com.delacrixmorgan.kingscup.ui.component.loud.SheetLayout
import com.delacrixmorgan.kingscup.ui.component.loud.SheetPreview
import com.delacrixmorgan.kingscup.ui.component.loud.SwitchRow
import com.delacrixmorgan.kingscup.ui.component.loud.padding
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.locale_selectTitle
import kingscup.composeapp.generated.resources.settings_androidAppLabel
import kingscup.composeapp.generated.resources.settings_appInfoLabel
import kingscup.composeapp.generated.resources.settings_privacyPolicyLabel
import kingscup.composeapp.generated.resources.settings_rateUsLabel
import kingscup.composeapp.generated.resources.settings_sendFeedbackLabel
import kingscup.composeapp.generated.resources.settings_themeLabel
import kingscup.composeapp.generated.resources.settings_title
import kingscup.composeapp.generated.resources.settings_version
import kingscup.composeapp.generated.resources.settings_visitsDescription
import kingscup.composeapp.generated.resources.settings_visitsLabel
import kingscup.composeapp.generated.resources.settings_webDescription
import kingscup.composeapp.generated.resources.settings_webLabel
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsRoot(
    viewModel: SettingsViewModel,
    layout: SheetLayout,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onStartNewGame: () -> Unit,
    onShuffleCards: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenStyleGuide: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val localeHelper = rememberLocaleHelper()
    WithLinks { onOpenLink ->
        Settings(
            uiState = uiState,
            language = localeHelper.getSystemLanguage(),
            isLanguageSetOutside = !localeHelper.canSetLanguage,
            layout = layout,
            onBack = onBack,
            onClose = onClose,
            onStartNewGame = onStartNewGame,
            onShuffleCards = onShuffleCards,
            onChangeLanguage = { if (localeHelper.canSetLanguage) onOpenLanguages() else localeHelper.openAppSettings() },
            onSetTheme = viewModel::setTheme,
            onSetCountsVisits = viewModel::setCountsVisits,
            onOpenLink = onOpenLink,
            onOpenStyleGuide = onOpenStyleGuide,
        )
    }
}

/** @param isLanguageSetOutside In the settings of the phone, as on iOS. */
@Composable
internal fun Settings(
    uiState: SettingsUiState,
    language: LocalePreference,
    isLanguageSetOutside: Boolean,
    layout: SheetLayout,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onStartNewGame: () -> Unit,
    onShuffleCards: () -> Unit,
    onChangeLanguage: () -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetCountsVisits: (Boolean) -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenStyleGuide: () -> Unit,
) {
    val colors = MaterialTheme.loudColors
    var isStartingAgain by remember { mutableStateOf(false) } // Keeps the banner in place while the sheet goes away
    var isConfirmingNewGame by rememberSaveable { mutableStateOf(false) }
    var isConfirmingShuffle by rememberSaveable { mutableStateOf(false) }
    var isAppInfoOpen by rememberSaveable { mutableStateOf(false) }
    val preferences: @Composable () -> Unit = {
        if (uiState.isGameInProgress || isStartingAgain) {
            NewGameBanner(onClick = { isConfirmingNewGame = true })
        } else if (uiState.isDeckNew) {
            ShuffleBanner(onClick = { isConfirmingShuffle = true })
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.settings_themeLabel),
                modifier = Modifier.padding(start = 18.dp, top = 4.dp).semantics { heading() },
                color = colors.onTable,
                style = loudType.settingsRow,
            )
            ThemeTiles(uiState.theme, onSetTheme)
        }
        RowGroup {
            LinkRow(
                title = stringResource(Res.string.locale_selectTitle),
                description = language.localisedName,
                emoji = language.emoji,
                isExternal = isLanguageSetOutside,
                onClick = onChangeLanguage,
            )
        }
    }
    val links: @Composable () -> Unit = {
        RowGroup {
            if (platform == Platform.Web) {
                // The App Store comes beside it once the app is there
                LinkRow(
                    title = stringResource(Res.string.settings_androidAppLabel),
                    description = "Google Play",
                    isExternal = true,
                    onClick = { onOpenLink(SettingsLinks.GOOGLE_PLAY) },
                )
            } else {
                LinkRow(
                    title = stringResource(Res.string.settings_webLabel),
                    description = stringResource(Res.string.settings_webDescription),
                    isExternal = true,
                    onClick = { onOpenLink(SettingsLinks.WEB_VERSION) },
                )
            }
            LinkRow(
                title = stringResource(Res.string.settings_appInfoLabel),
                description = stringResource(Res.string.settings_version, "${getVersionName()} (${getVersionCode()})"),
                onClick = { isAppInfoOpen = true },
            )
        }
        RowGroup {
            LinkRow(stringResource(Res.string.settings_sendFeedbackLabel), { onOpenLink(SettingsLinks.FEEDBACK) }, isExternal = true)
            SettingsLinks.RATE_US?.let { link ->
                LinkRow(stringResource(Res.string.settings_rateUsLabel), { onOpenLink(link) }, isExternal = true)
            }
            LinkRow(stringResource(Res.string.settings_privacyPolicyLabel), { onOpenLink(SettingsLinks.PRIVACY_POLICY) }, isExternal = true)
            uiState.countsVisits?.let { countsVisits ->
                SwitchRow(
                    title = stringResource(Res.string.settings_visitsLabel),
                    description = stringResource(Res.string.settings_visitsDescription),
                    isOn = countsVisits,
                    onSwitch = onSetCountsVisits,
                )
            }
        }
    }

    Box(Modifier.fillMaxSize().background(colors.sheet).padding(layout)) {
        Column(Modifier.padding(horizontal = layout.margin), Arrangement.spacedBy(layout.gap)) {
            SheetHeader(stringResource(Res.string.settings_title), onBack, onClose = onClose)
            if (uiState.hasSaveFailed) SaveFailedMessage(containerColor = colors.saveFailed, contentColor = colors.onSaveFailed)
            Row(
                Modifier.weight(1F).clip(RoundedCornerShape(22.dp)).verticalScroll(rememberScrollState()),
                Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1F), Arrangement.spacedBy(12.dp)) {
                    preferences()
                    if (!layout.isTwoColumns) links()
                }
                if (layout.isTwoColumns) Column(Modifier.weight(1F), Arrangement.spacedBy(12.dp)) { links() }
            }
        }
    }

    if (isConfirmingNewGame) {
        NewGameDialog(
            onKeepPlaying = { isConfirmingNewGame = false },
            onStartNewGame = {
                isConfirmingNewGame = false
                isStartingAgain = true
                onStartNewGame()
            },
        )
    }
    if (isConfirmingShuffle) {
        ShuffleDialog(
            onKeepOrder = { isConfirmingShuffle = false },
            onShuffle = {
                isConfirmingShuffle = false
                onShuffleCards()
            },
        )
    }
    if (isAppInfoOpen) {
        AppInfoSheet(
            onClose = { isAppInfoOpen = false },
            onOpenLink = onOpenLink,
            onOpenStyleGuide = {
                isAppInfoOpen = false // It would stay on top of the style guide
                onOpenStyleGuide()
            },
        )
    }
}

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        SheetPreview { layout ->
            Settings(
                uiState = SettingsUiState(ThemePreference.System, isGameInProgress = true),
                language = LocalePreference.English,
                isLanguageSetOutside = false,
                layout = layout,
                onBack = {},
                onClose = {},
                onStartNewGame = {},
                onShuffleCards = {},
                onChangeLanguage = {},
                onSetTheme = {},
                onSetCountsVisits = {},
                onOpenLink = {},
                onOpenStyleGuide = {},
            )
        }
    }
}
