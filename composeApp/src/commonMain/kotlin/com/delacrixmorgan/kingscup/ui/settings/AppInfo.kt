package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.KeepStatusBarHidden
import com.delacrixmorgan.kingscup.ui.component.loud.OneLineText
import com.delacrixmorgan.kingscup.ui.component.loud.SheetMargin
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.settings_appInfoLabel
import kingscup.composeapp.generated.resources.settings_developerLabel
import kingscup.composeapp.generated.resources.settings_sourceCodeLabel
import kingscup.composeapp.generated.resources.styleGuide_title
import org.jetbrains.compose.resources.stringResource

/** Who made the app and how. Lies over the settings, which stay open underneath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppInfoSheet(onClose: () -> Unit, onOpenLink: (String) -> Unit, onOpenStyleGuide: () -> Unit) {
    val colors = MaterialTheme.loudColors
    val density = LocalDensity.current
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = colors.sheet,
        contentColor = colors.onTable,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.onTable.copy(alpha = 0.6F)) },
    ) {
        KeepStatusBarHidden()
        CompositionLocalProvider(LocalDensity provides density) { // As large as the settings, also on a tablet
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(start = SheetMargin, end = SheetMargin, bottom = 18.dp),
                Arrangement.spacedBy(16.dp),
            ) {
                OneLineText(
                    text = stringResource(Res.string.settings_appInfoLabel),
                    style = loudType.sheetTitle.copy(textAlign = TextAlign.Center),
                    color = colors.onTable,
                    modifier = Modifier.fillMaxWidth().semantics { heading() },
                )
                RowGroup {
                    LinkRow(stringResource(Res.string.settings_developerLabel), { onOpenLink(SettingsLinks.DEVELOPER) }, isExternal = true)
                    LinkRow(stringResource(Res.string.settings_sourceCodeLabel), { onOpenLink(SettingsLinks.SOURCE_CODE) }, isExternal = true)
                    LinkRow(stringResource(Res.string.styleGuide_title), onOpenStyleGuide)
                }
            }
        }
    }
}
