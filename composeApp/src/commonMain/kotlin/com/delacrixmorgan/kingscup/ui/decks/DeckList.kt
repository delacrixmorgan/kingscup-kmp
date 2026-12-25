package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.Rule
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.theme.color.LoudColors
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.component.StillEmoji
import com.delacrixmorgan.kingscup.ui.component.loud.CardSymbol
import com.delacrixmorgan.kingscup.ui.component.loud.LoudNumber
import com.delacrixmorgan.kingscup.ui.component.loud.SaveFailedMessage
import com.delacrixmorgan.kingscup.ui.component.loud.SheetButton
import com.delacrixmorgan.kingscup.ui.component.loud.SheetLayout
import com.delacrixmorgan.kingscup.ui.component.loud.SwitchRow
import com.delacrixmorgan.kingscup.ui.component.loud.hiddenFromScreenReader
import com.delacrixmorgan.kingscup.ui.component.loud.padding
import com.delacrixmorgan.kingscup.ui.component.loud.readWithDescriptions
import com.delacrixmorgan.kingscup.ui.component.loud.spokenName
import com.delacrixmorgan.kingscup.ui.component.loud.text
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.card_buttonEdit
import kingscup.composeapp.generated.resources.deck_buttonChange
import kingscup.composeapp.generated.resources.deck_buttonClose
import kingscup.composeapp.generated.resources.deck_buttonNew
import kingscup.composeapp.generated.resources.deck_inPlay
import kingscup.composeapp.generated.resources.deck_jokersDescription
import kingscup.composeapp.generated.resources.deck_jokersLabel
import kingscup.composeapp.generated.resources.deck_jokersNextGame
import kingscup.composeapp.generated.resources.deck_title
import kingscup.composeapp.generated.resources.ic_close
import kingscup.composeapp.generated.resources.ic_edit
import kingscup.composeapp.generated.resources.ic_play
import kingscup.composeapp.generated.resources.ic_settings
import kingscup.composeapp.generated.resources.settings_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** All decks, and every card of the one that is being played. */
@Composable
internal fun DeckList(
    uiState: DecksUiState,
    panel: DeckPanel?,
    listState: LazyListState,
    layout: SheetLayout,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectDeck: (id: String) -> Unit,
    onAddDeck: () -> Unit,
    onSetJokersEnabled: (Boolean) -> Unit,
    onEditCard: (GameCard) -> Unit,
    onShowPanel: (DeckPanel?) -> Unit,
    onRenameDeck: (name: String) -> Unit,
    onDeleteDeck: () -> Unit,
    onApplyChanges: () -> Unit,
) {
    val colors = MaterialTheme.loudColors
    Box(Modifier.fillMaxSize().background(colors.sheet).padding(layout)) {
        Column(verticalArrangement = Arrangement.spacedBy(layout.gap)) {
            Row(
                Modifier.padding(horizontal = layout.margin).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.deck_title),
                    modifier = Modifier.weight(1F).semantics { heading() },
                    color = colors.onTable,
                    style = loudType.sheetTitle,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SheetButton(Res.drawable.ic_settings, stringResource(Res.string.settings_title), onOpenSettings)
                    SheetButton(Res.drawable.ic_close, stringResource(Res.string.deck_buttonClose), onClose)
                }
            }
            DeckTabs(
                margin = layout.margin,
                decks = uiState.decks,
                selectedDeck = uiState.selectedDeck,
                deckInPlayId = uiState.deckInPlayId,
                onSelectDeck = onSelectDeck,
                onChangeDeck = { onShowPanel(if (panel == null) DeckPanel.Rename else null) },
                onAddDeck = onAddDeck,
            )
            val deck = uiState.selectedDeck
            if (panel != null && !deck.isBuiltIn) {
                val name = deck.displayName()
                val panelModifier = Modifier.padding(horizontal = layout.margin)
                when (panel) {
                    DeckPanel.Rename -> RenameDeck(
                        name = name,
                        takenNames = uiState.decks.filter { it.id != deck.id }.map { it.displayName() },
                        onDelete = { onShowPanel(DeckPanel.Delete) },
                        onSave = onRenameDeck,
                        modifier = panelModifier,
                    )
                    DeckPanel.Delete -> DeleteDeck(name, onKeep = { onShowPanel(null) }, onDelete = onDeleteDeck, modifier = panelModifier)
                }
            }
            if (uiState.hasSaveFailed) {
                SaveFailedMessage(
                    containerColor = colors.saveFailed,
                    contentColor = colors.onSaveFailed,
                    modifier = Modifier.padding(horizontal = layout.margin),
                )
            }
            Column(Modifier.weight(1F, fill = false).padding(horizontal = layout.margin)) {
                CardList(
                    uiState = uiState,
                    columns = if (layout.isTwoColumns) 2 else 1,
                    listState = listState,
                    onSetJokersEnabled = onSetJokersEnabled,
                    onEditCard = onEditCard,
                    modifier = Modifier.weight(1F, fill = false),
                )
                // The panel has a main button of its own, and the keyboard needs the space
                val isMotionReduced = isMotionReduced()
                AnimatedVisibility(
                    visible = uiState.hasChanges && panel == null,
                    enter = if (isMotionReduced) fadeIn() else fadeIn() + expandVertically(),
                    exit = if (isMotionReduced) ExitTransition.None else fadeOut() + shrinkVertically(),
                ) {
                    ApplyChangesButton(
                        onClick = onApplyChanges,
                        isLow = layout.isTwoColumns,
                        modifier = Modifier.padding(top = layout.gap, bottom = if (layout.isTwoColumns) 14.dp else 0.dp),
                    )
                }
            }
        }
    }
}

/** @param onChangeDeck For a second tap on a deck someone made themselves. */
@Composable
private fun DeckTabs(
    margin: Dp,
    decks: List<Deck>,
    selectedDeck: Deck,
    deckInPlayId: String,
    onSelectDeck: (id: String) -> Unit,
    onChangeDeck: () -> Unit,
    onAddDeck: () -> Unit,
) {
    val colors = MaterialTheme.loudColors
    val selectedIndex = decks.indexOfFirst { it.id == selectedDeck.id }.coerceAtLeast(0)
    val state = rememberLazyListState(selectedIndex)
    val isMotionReduced = isMotionReduced()
    LaunchedEffect(selectedIndex, decks.size) {
        // Only moves for a deck that isn't completely visible, such as a new one at the end
        val layout = state.layoutInfo
        val tab = layout.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
        val isVisible = tab != null && tab.offset >= 0 && tab.offset + tab.size <= layout.viewportEndOffset
        when {
            isVisible -> Unit
            isMotionReduced -> state.scrollToItem(selectedIndex)
            else -> state.animateScrollToItem(selectedIndex)
        }
    }
    LazyRow(
        Modifier.fillMaxWidth().selectableGroup(),
        state = state,
        contentPadding = PaddingValues(horizontal = margin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(decks, key = { it.id }) { deck ->
            val isSelected = deck.id == selectedDeck.id
            val canChange = isSelected && !deck.isBuiltIn
            DeckTab(
                name = deck.displayName(),
                color = if (isSelected) colors.onSelected else colors.onTable,
                modifier = Modifier
                    .background(if (isSelected) colors.selected else colors.sheetRow)
                    .selectable(isSelected, role = Role.Tab) { if (canChange) onChangeDeck() else onSelectDeck(deck.id) },
                isInPlay = deck.id == deckInPlayId,
                hasPen = canChange,
            )
        }
        item(key = "new") {
            DeckTab(
                name = stringResource(Res.string.deck_buttonNew),
                color = colors.onTable,
                modifier = Modifier.border(2.dp, colors.outline, CircleShape).clickable(role = Role.Button, onClick = onAddDeck),
            )
        }
    }
}

/**
 * Built like a Material chip: a label of one line, with an icon of 18 before or after it.
 *
 * @param isInPlay Has an icon in front. Not a check mark, because on a chip that says it is selected.
 */
@Composable
private fun DeckTab(name: String, color: Color, modifier: Modifier, isInPlay: Boolean = false, hasPen: Boolean = false) {
    Row(
        Modifier
            .focusRing(CircleShape)
            .clip(CircleShape)
            .then(modifier)
            .heightIn(min = 48.dp)
            .padding(start = if (isInPlay) 12.dp else 16.dp, end = if (hasPen) 12.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isInPlay) {
            Icon(painterResource(Res.drawable.ic_play), stringResource(Res.string.deck_inPlay), Modifier.size(18.dp), tint = color)
        }
        Text(name, Modifier.readWithDescriptions(name), color, style = loudType.settingsRow.copy(fontSize = 16.sp), maxLines = 1)
        if (hasPen) {
            Icon(painterResource(Res.drawable.ic_edit), stringResource(Res.string.deck_buttonChange), Modifier.size(18.dp), tint = color)
        }
    }
}

@Composable
private fun CardList(
    uiState: DecksUiState,
    columns: Int,
    listState: LazyListState,
    onSetJokersEnabled: (Boolean) -> Unit,
    onEditCard: (GameCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val deck = uiState.selectedDeck
    LazyColumn(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)), listState) {
        items(listedCards.chunked(columns), key = { it.first().rank.name }) { cards ->
            CardsBeside(cards, columns, deck, onEditCard)
        }
        item(key = "jokers") {
            JokersSwitch(uiState.jokersEnabled, uiState.jokersWaitForNextGame, onSetJokersEnabled)
        }
        if (uiState.jokersEnabled) {
            items(GameCard.jokers.chunked(columns), key = { "joker " + it.first().jokerId }) { cards ->
                CardsBeside(cards, columns, deck, onEditCard)
            }
        }
    }
}

/** Not a grid, because cards beside each other should be equally high when one of them needs two lines. */
@Composable
private fun CardsBeside(cards: List<GameCard>, columns: Int, deck: Deck, onEditCard: (GameCard) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        cards.forEach { card -> CardRow(card, deck.ruleFor(card), onEditCard, Modifier.weight(1F).fillMaxHeight()) }
        repeat(columns - cards.size) { Spacer(Modifier.weight(1F)) }
    }
}

@Composable
private fun CardRow(card: GameCard, rule: Rule, onEditCard: (GameCard) -> Unit, modifier: Modifier = Modifier) {
    val text = rule.text()
    val contentColor = if (card.isKing) RowColors.king.content else Color.White
    Row(
        modifier
            .focusRing(RectangleShape)
            .background(card.rowColor)
            .clickable(onClickLabel = stringResource(Res.string.card_buttonEdit), role = Role.Button) { onEditCard(card) }
            .heightIn(min = 58.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val rankName = card.rank.spokenName()
        Box(Modifier.width(44.dp).clearAndSetSemantics { contentDescription = rankName }, contentAlignment = Alignment.Center) {
            if (card.isJoker) {
                CardSymbol(card.suit, height = 23.dp, color = contentColor)
            } else {
                LoudNumber(card.rank.toString(), 30.dp, contentColor, loudType.cardNumber)
            }
        }
        Text(text.label, Modifier.weight(1F).readWithDescriptions(text.label), contentColor, style = loudType.deckRow)
        StillEmoji(text.emoji, fontSize = 20.sp, Modifier.hiddenFromScreenReader())
    }
}

@Composable
internal fun JokersSwitch(isEnabled: Boolean, isWaitingForNextGame: Boolean, onSetEnabled: (Boolean) -> Unit) {
    SwitchRow(
        title = stringResource(Res.string.deck_jokersLabel),
        description = stringResource(if (isWaitingForNextGame) Res.string.deck_jokersNextGame else Res.string.deck_jokersDescription),
        isOn = isEnabled,
        onSwitch = onSetEnabled,
        titleStyle = loudType.deckRow,
    )
}

/**
 * One card for every number, as all four suits share a rule. The suit only decides the colour of the sheet for changing it.
 */
private val listedCards: List<GameCard> = run {
    val suits = listOf(Card.SuitType.Spade, Card.SuitType.Diamond, Card.SuitType.Club, Card.SuitType.Heart)
    (Card.RankType.entries - Card.RankType.Joker).mapIndexed { index, rank -> GameCard(suits[index % suits.size], rank) }
}

// The same in both themes
private val RowColors = LoudColors.Dark
private val GameCard.rowColor: Color
    get() = when {
        isKing -> RowColors.king.tones.upper
        isJoker -> RowColors.joker.tones.upper
        else -> rowTones[(listedCards.indexOf(this) - 1) % rowTones.size]
    }
private val rowTones = listOf(RowColors.spade, RowColors.heart, RowColors.diamond, RowColors.joker).map { it.tones.upper }

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        DecksScreen(
            uiState = DecksUiState(sheet = DecksSheet.DeckList(), selectedDeck = Deck.RingOfFire),
            onClose = {},
            onBack = {},
            onOpenSettings = {},
            onSelectDeck = {},
            onAddDeck = {},
            onSetJokersEnabled = {},
            onEditCard = {},
            onSaveCard = {},
            onShowDeckPanel = {},
            onRenameDeck = {},
            onDeleteDeck = {},
            onApplyChanges = {},
            onKeepChanging = {},
            onDiscardChanges = {},
            onStartNewGame = {},
            settings = {},
            languages = {},
        )
    }
}
