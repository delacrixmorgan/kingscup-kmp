package com.delacrixmorgan.kingscup.theme.color

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Two tones that meet in a diagonal line across the screen. */
@Immutable
data class Tones(val upper: Color, val lower: Color)

/**
 * One of the six card designs.
 *
 * @property content Numbers, text and the dashes around the edge.
 * @property crown A crown for a King that has been pulled, and [crownOutline] the line around it.
 * @property emptyCrown The outline of a crown for a King that is still in the deck.
 * @property button Behind the round buttons on the card.
 * @property field Behind the text while it is being changed, and behind the rules to swap in.
 */
@Immutable
data class CardColors(
    val tones: Tones,
    val content: Color,
    val crown: Color,
    val crownOutline: Color,
    val emptyCrown: Color,
    val button: Color,
    val field: Color,
)

/**
 * The colours of the app, as listed in docs/redesign/REFERENCE.md. The Material colour scheme is made from them.
 */
@Immutable
data class LoudColors(
    val table: Tones,
    val onTable: Color,
    val tableButton: Color,
    val emptyCrown: Color,
    val sheet: Color,
    val sheetRow: Color,
    val outline: Color,
    val spade: CardColors,
    val heart: CardColors,
    val club: CardColors,
    val diamond: CardColors,
    val king: CardColors,
    val joker: CardColors,
) {
    // The same in both themes
    val cardBack = Tones(Color(0xFFFF2E6E), Color(0xFFE0195A))
    val crown = Color(0xFFFFC933)
    val mainButton = Color(0xFFFFC928)
    val onMainButton = Color(0xFF2B1608)

    /** The deck that is being played. */
    val selected = crown
    val onSelected = Color(0xFF1F1330)
    val switchOn = cardBack.upper

    /** Behind the question whether to delete something. The brighter pink of the cards is too light for white text. */
    val delete = cardBack.lower
    val onDelete = Color.White

    /** On the button that deletes it, which is [onDelete]. */
    val deleteButtonText = Color(0xFFA80F42)

    /** Behind starting again, and the question whether to. */
    val newGame = Tones(cardBack.lower, Color(0xFFC4124C))
    val onNewGame = Color.White

    /** On the button that confirms it, which is [onNewGame]. */
    val newGameButtonText = deleteButtonText

    /** Behind the button that keeps the game going. */
    val newGameCancelButton = DarkCardButton

    /** Behind the message that a change couldn't be saved. */
    val saveFailed = cardBack.lower
    val onSaveFailed = Color.White

    /** The disc behind an emoji that would disappear into its card. */
    val emojiDisc = Color(0xFF2B1608)

    companion object {
        val Dark = LoudColors(
            table = Tones(Color(0xFF0F1539), Color(0xFF161D4D)),
            onTable = Color.White,
            tableButton = Color.White.copy(alpha = 0.14F),
            emptyCrown = Color.White.copy(alpha = 0.5F),
            sheet = Color(0xFF161D4D),
            sheetRow = Color(0xFF2A3370),
            outline = Color(0xFF7F89D6),
            spade = darkCard(Color(0xFF3346E0), Color(0xFF2A3AC6)),
            heart = darkCard(Color(0xFFFF2E6E), Color(0xFFE71D5D)),
            club = darkCard(Color(0xFF29338A), Color(0xFF323D9C)),
            diamond = darkCard(Color(0xFFE8452E), Color(0xFFD23520)),
            king = kingCard(Color(0xFFFFC928), Color(0xFFF7B500), Color(0xFF2B1608), DarkCardButton, DarkCardField),
            joker = darkCard(Color(0xFF8B1460), Color(0xFF79094F)),
        )

        val Light = LoudColors(
            table = Tones(Color(0xFFFFFFFF), Color(0xFFECEFFE)),
            onTable = Color(0xFF161D4D),
            tableButton = Color(0xFFDFE4FF),
            emptyCrown = Color(0xFF161D4D).copy(alpha = 0.5F),
            sheet = Color(0xFFFFFFFF),
            sheetRow = Color(0xFFE6E8F7),
            outline = Color(0xFF8D90BD),
            spade = lightCard(Color(0xFFC9D1FF), Color(0xFFB5C0FF), Color(0xFF1B2791)),
            heart = lightCard(Color(0xFFFFC2D4), Color(0xFFFFAEC6), Color(0xFF8F0A3B)),
            club = lightCard(Color(0xFFDCDFF2), Color(0xFFCCD1EA), Color(0xFF161D4D)),
            diamond = lightCard(Color(0xFFFFCDBD), Color(0xFFFFB9A4), Color(0xFF8A1F0C)),
            king = kingCard(Color(0xFFFFDF70), Color(0xFFFFD23F), Color(0xFF4A2A00), LightCardButton, LightCardField),
            joker = lightCard(Color(0xFFF3C4E4), Color(0xFFEAB0D7), Color(0xFF66063F)),
        )
    }
}

val LocalLoudColors = staticCompositionLocalOf { LoudColors.Dark }

val MaterialTheme.loudColors: LoudColors
    @Composable @ReadOnlyComposable get() = LocalLoudColors.current

private val DarkCardButton = Color.Black.copy(alpha = 0.24F)
private val LightCardButton = Color.White.copy(alpha = 0.6F)
private val DarkCardField = Color.Black.copy(alpha = 0.2F)
private val LightCardField = LightCardButton
private val CardCrown = Color(0xFFFFC933)
private val CardCrownOutline = Color(0xFF2B1608)

private fun darkCard(upper: Color, lower: Color) = CardColors(
    tones = Tones(upper, lower),
    content = Color.White,
    crown = CardCrown,
    crownOutline = CardCrownOutline,
    emptyCrown = Color.White.copy(alpha = 0.75F),
    button = DarkCardButton,
    field = DarkCardField,
)

private fun lightCard(upper: Color, lower: Color, content: Color) = CardColors(
    tones = Tones(upper, lower),
    content = content,
    crown = CardCrown,
    crownOutline = CardCrownOutline,
    emptyCrown = Color.Black.copy(alpha = 0.4F),
    button = LightCardButton,
    field = LightCardField,
)

/** Yellow and white disappear on gold, so everything on a King uses its dark text colour. */
private fun kingCard(upper: Color, lower: Color, content: Color, button: Color, field: Color) = CardColors(
    tones = Tones(upper, lower),
    content = content,
    crown = content,
    crownOutline = content,
    emptyCrown = Color(0xFF2B1608).copy(alpha = 0.6F),
    button = button,
    field = field,
)
