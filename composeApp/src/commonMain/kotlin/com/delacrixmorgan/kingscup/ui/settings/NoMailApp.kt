package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.ui.component.loud.CardDialog
import com.delacrixmorgan.kingscup.ui.component.loud.CardDialogColors
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_buttonClose
import kingscup.composeapp.generated.resources.settings_noMailAppCopy
import kingscup.composeapp.generated.resources.settings_noMailAppDescription
import kingscup.composeapp.generated.resources.settings_noMailAppTitle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Gives [content] a way to open links, and shows the address to write to on a phone without a mail app. */
@Composable
internal fun WithLinks(content: @Composable (onOpenLink: (String) -> Unit) -> Unit) {
    val uriHandler = LocalUriHandler.current
    var isMailAppMissing by rememberSaveable { mutableStateOf(false) }
    content { uri -> uriHandler.open(uri, onFailed = { if (SettingsLinks.isMail(uri)) isMailAppMissing = true }) }
    if (isMailAppMissing) NoMailAppDialog(onClose = { isMailAppMissing = false })
}

@Composable
private fun NoMailAppDialog(onClose: () -> Unit) {
    val colors = MaterialTheme.loudColors.spade
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    CardDialog(
        emoji = "\uD83E\uDD14", // 🤔
        title = stringResource(Res.string.settings_noMailAppTitle),
        description = stringResource(Res.string.settings_noMailAppDescription, SettingsLinks.MAIL_ADDRESS),
        mainButton = stringResource(Res.string.settings_noMailAppCopy),
        otherButton = stringResource(Res.string.deck_buttonClose),
        colors = CardDialogColors(colors.tones, colors.content, onMainButton = colors.tones.upper, otherButton = colors.button),
        onMainButton = {
            scope.launch {
                clipboard.setClipEntry(textClipEntry(SettingsLinks.MAIL_ADDRESS))
                onClose()
            }
        },
        onDismiss = onClose,
        descriptionContainer = { SelectionContainer { it() } },
    )
}
