package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.localemanager.rememberLocaleHelper
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.component.loud.SheetHeader
import com.delacrixmorgan.kingscup.ui.component.loud.SheetLayout
import com.delacrixmorgan.kingscup.ui.component.loud.SheetPreview
import com.delacrixmorgan.kingscup.ui.component.loud.choice
import com.delacrixmorgan.kingscup.ui.component.loud.padding
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.locale_bannerVolunteerDescription
import kingscup.composeapp.generated.resources.locale_bannerVolunteerTitle
import kingscup.composeapp.generated.resources.locale_selectTitle
import org.jetbrains.compose.resources.stringResource

/** Only for phones where the app can change its own language, so not for iPhones. */
@Composable
internal fun LanguagesRoot(layout: SheetLayout, onBack: () -> Unit, onClose: () -> Unit) {
    val localeHelper = rememberLocaleHelper()
    val selected = localeHelper.getSystemLanguage()
    WithLinks { onOpenLink ->
        Languages(
            selected = selected,
            layout = layout,
            onBack = onBack,
            onClose = onClose,
            onSelect = { language ->
                if (language != selected) localeHelper.setLanguage(language.code)
                onBack() // To the settings, which are in the new language
            },
            onOpenLink = onOpenLink,
        )
    }
}

@Composable
internal fun Languages(
    selected: LocalePreference,
    layout: SheetLayout,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onSelect: (LocalePreference) -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val colors = MaterialTheme.loudColors
    val columns = if (layout.isTwoColumns) 2 else 1
    val rows = remember(columns) { LocalePreference.entries.chunked(columns) }
    val listState = rememberLazyListState((selected.ordinal / columns - 2).coerceAtLeast(0)) // The selected one, with a few above it
    Box(Modifier.fillMaxSize().background(colors.sheet).padding(layout)) {
        Column(Modifier.padding(horizontal = layout.margin), Arrangement.spacedBy(layout.gap)) {
            SheetHeader(stringResource(Res.string.locale_selectTitle), onBack, onClose = onClose)
            LazyColumn(
                modifier = Modifier.weight(1F).fillMaxWidth().clip(RoundedCornerShape(20.dp)).selectableGroup(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(RowGap),
            ) {
                itemsIndexed(rows, key = { _, languages -> languages.first().code }) { index, languages ->
                    Row(
                        Modifier.clip(if (index == rows.lastIndex) LastRowShape else FirstRowsShape).height(IntrinsicSize.Min),
                        Arrangement.spacedBy(RowGap),
                    ) {
                        languages.forEach { language ->
                            LanguageRow(language, isSelected = language == selected, onSelect, Modifier.weight(1F).fillMaxHeight())
                        }
                        repeat(columns - languages.size) { Spacer(Modifier.weight(1F).fillMaxHeight().background(colors.sheetRow)) }
                    }
                }
                item(key = "volunteer") {
                    RowGroup(Modifier.padding(top = 12.dp - RowGap)) {
                        LinkRow(
                            title = stringResource(Res.string.locale_bannerVolunteerTitle),
                            description = stringResource(Res.string.locale_bannerVolunteerDescription),
                            isExternal = true,
                            onClick = { onOpenLink(SettingsLinks.TRANSLATION_REQUEST) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(language: LocalePreference, isSelected: Boolean, onSelect: (LocalePreference) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.loudColors
    SettingsRow(
        title = language.localisedName,
        description = language.credit(),
        emoji = language.emoji,
        color = if (isSelected) colors.onSelected else colors.onTable,
        modifier = modifier
            .focusRing(RectangleShape)
            .background(if (isSelected) colors.selected else colors.sheetRow)
            .selectable(isSelected, role = Role.RadioButton) { onSelect(language) }
            .choice(isSelected),
    )
}

private val FirstRowsShape = RoundedCornerShape(0.dp)
private val LastRowShape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        SheetPreview { layout -> Languages(LocalePreference.English, layout, onBack = {}, onClose = {}, onSelect = {}, onOpenLink = {}) }
    }
}
