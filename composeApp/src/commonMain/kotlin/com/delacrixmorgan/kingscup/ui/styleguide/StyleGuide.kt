package com.delacrixmorgan.kingscup.ui.styleguide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.adaptive.cameraInsets
import com.delacrixmorgan.kingscup.ui.component.loud.CardFacing
import com.delacrixmorgan.kingscup.ui.component.loud.SheetHeader
import com.delacrixmorgan.kingscup.ui.component.loud.SheetMargin
import com.delacrixmorgan.kingscup.ui.settings.ThemeTiles
import com.delacrixmorgan.kingscup.ui.styleguide.theme.ThemeViewModel
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.styleGuide_buttons
import kingscup.composeapp.generated.resources.styleGuide_buttonsDescription
import kingscup.composeapp.generated.resources.styleGuide_cardColors
import kingscup.composeapp.generated.resources.styleGuide_cardColorsDescription
import kingscup.composeapp.generated.resources.styleGuide_cards
import kingscup.composeapp.generated.resources.styleGuide_cardsDescription
import kingscup.composeapp.generated.resources.styleGuide_cup
import kingscup.composeapp.generated.resources.styleGuide_cupDescription
import kingscup.composeapp.generated.resources.styleGuide_icons
import kingscup.composeapp.generated.resources.styleGuide_intro
import kingscup.composeapp.generated.resources.styleGuide_sharedColors
import kingscup.composeapp.generated.resources.styleGuide_sharedColorsDescription
import kingscup.composeapp.generated.resources.styleGuide_themeColors
import kingscup.composeapp.generated.resources.styleGuide_themeColorsDescription
import kingscup.composeapp.generated.resources.styleGuide_title
import kingscup.composeapp.generated.resources.styleGuide_type
import kingscup.composeapp.generated.resources.styleGuide_typeDescription
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun StyleGuideRoot(viewModel: ThemeViewModel, onBack: () -> Unit) {
    val theme by viewModel.uiState.collectAsStateWithLifecycle()
    StyleGuideScreen(theme, onSetTheme = viewModel::setTheme, onBack = onBack)
}

/**
 * The design (docs/redesign/REFERENCE.md) as the app draws it: the real colours, type and components, in the current
 * theme. Their names are the ones in code, so they aren't translated.
 */
@Composable
fun StyleGuideScreen(theme: ThemePreference?, onSetTheme: (ThemePreference) -> Unit, onBack: () -> Unit) {
    val colors = MaterialTheme.loudColors
    var facing by rememberSaveable { mutableStateOf(CardFacing.Bottom) }
    var openedCard by rememberSaveable { mutableStateOf<SampleCard?>(null) }
    val insets = WindowInsets.safeDrawing.union(cameraInsets())

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.sheet)
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetHeader(stringResource(Res.string.styleGuide_title), onBack, Modifier.padding(horizontal = SheetMargin))
        BoxWithConstraints(Modifier.weight(1F)) {
            val margin = max(SheetMargin, (maxWidth - MaxContentWidth) / 2)
            // A grid, so the cards further down only move once they are on the screen
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 130.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = margin,
                    end = margin,
                    bottom = insets.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding() + 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(Gap),
                verticalArrangement = Arrangement.spacedBy(Gap),
            ) {
                wholeRow {
                    Paragraph(Res.string.styleGuide_intro)
                    ThemeTiles(theme, onSetTheme, Modifier.widthIn(max = 440.dp)) // Wider pictures run behind their names
                }

                section(Res.string.styleGuide_cardColors, Res.string.styleGuide_cardColorsDescription)
                items(colors.cards) { (name, card) -> CardColorTile(name, card) }

                section(Res.string.styleGuide_themeColors, Res.string.styleGuide_themeColorsDescription) {
                    ColorList(colors.changingWithTheme)
                }
                section(Res.string.styleGuide_sharedColors, Res.string.styleGuide_sharedColorsDescription) {
                    ColorList(colors.sameInBothThemes)
                }
                section(Res.string.styleGuide_type, Res.string.styleGuide_typeDescription) { TypeList() }
                section(Res.string.styleGuide_icons) { IconList() }
                section(Res.string.styleGuide_buttons, Res.string.styleGuide_buttonsDescription) { ButtonList() }

                section(Res.string.styleGuide_cards, Res.string.styleGuide_cardsDescription) {
                    FacingChips(facing, onSelect = { facing = it })
                }
                items(SampleCard.entries) { sample -> SampleCardTile(sample, facing, onOpen = { openedCard = sample }) }
                item { CardBackTile() }

                section(Res.string.styleGuide_cup, Res.string.styleGuide_cupDescription) { CupSamples() }
            }
        }
    }

    openedCard?.let { SampleCardDialog(it, facing, onClose = { openedCard = null }) }
}

/** A heading with what belongs to it, and the space after the section before. */
private fun LazyGridScope.section(
    title: StringResource,
    description: StringResource? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) = wholeRow {
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(top = 24.dp).semantics { heading() },
        color = MaterialTheme.loudColors.onTable,
        style = loudType.deckRow,
    )
    if (description != null) Paragraph(description)
    content()
}

private fun LazyGridScope.wholeRow(content: @Composable ColumnScope.() -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) {
    Column(verticalArrangement = Arrangement.spacedBy(Gap), content = content)
}

@Composable
private fun Paragraph(text: StringResource) {
    Text(stringResource(text), color = MaterialTheme.loudColors.onTable.copy(alpha = 0.85F), style = loudType.small)
}

private val Gap = 10.dp
private val MaxContentWidth = 840.dp

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme { StyleGuideScreen(ThemePreference.System, onSetTheme = {}, onBack = {}) }
}
