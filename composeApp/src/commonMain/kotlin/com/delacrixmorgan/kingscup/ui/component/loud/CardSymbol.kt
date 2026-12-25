package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.delacrixmorgan.kingscup.data.card.model.Card

/**
 * The suits and the Joker's star. They are drawn, because the fonts don't have them and every phone would then show its
 * own version, or even an emoji.
 */
private enum class SymbolShape(val size: Size, pathData: String) {
    Spade(
        Size(26F, 32F),
        "M13 0C14.5 5 26 12 26 20.5C26 24.5 23 27 19.8 27C17.3 27 15.2 25.8 14.2 23.8C14.3 27.5 15 30 17 32H9" +
            "C11 30 11.7 27.5 11.8 23.8C10.8 25.8 8.7 27 6.2 27C3 27 0 24.5 0 20.5C0 12 11.5 5 13 0Z"
    ),
    Heart(
        Size(32F, 32F),
        "M16 32C14 26.5 0 19.5 0 9C0 3.8 3.8 0 8.4 0C12 0 14.8 2 16 5.5C17.2 2 20 0 23.6 0C28.2 0 32 3.8 32 9" +
            "C32 19.5 18 26.5 16 32Z"
    ),
    Club(
        Size(30F, 32F),
        "M15 0A7.3 7.3 0 0 1 15 14.6A7.3 7.3 0 0 1 15 0ZM7.3 11.7A7.3 7.3 0 0 1 7.3 26.3A7.3 7.3 0 0 1 7.3 11.7Z" +
            "M22.7 11.7A7.3 7.3 0 0 1 22.7 26.3A7.3 7.3 0 0 1 22.7 11.7ZM10 12H20V20H10Z" +
            "M14 18H16C16 24.5 16.6 29.5 18.6 32H11.4C13.4 29.5 14 24.5 14 18Z"
    ),
    Diamond(Size(25F, 32F), "M12.5 0L25 16L12.5 32L0 16Z"),
    Star(
        Size(95.1F, 90.45F),
        "M47.55 0L58.78 34.55L95.1 34.55L65.72 55.9L76.94 90.45L47.55 69.1L18.16 90.45L29.39 55.9L0 34.55L36.33 34.55Z"
    );

    val path: Path by lazy { PathParser().parsePathString(pathData).toPath() }
}

private val Card.SuitType.symbol: SymbolShape
    get() = when (this) {
        Card.SuitType.Spade -> SymbolShape.Spade
        Card.SuitType.Heart -> SymbolShape.Heart
        Card.SuitType.Club -> SymbolShape.Club
        Card.SuitType.Diamond -> SymbolShape.Diamond
        Card.SuitType.Joker -> SymbolShape.Star
    }

@Composable
fun CardSymbol(suit: Card.SuitType, height: Dp, color: Color, modifier: Modifier = Modifier) {
    val symbol = suit.symbol
    Canvas(modifier.size(width = height * (symbol.size.width / symbol.size.height), height = height)) {
        scale(size.height / symbol.size.height, pivot = Offset.Zero) { drawPath(symbol.path, color) }
    }
}
