package com.delacrixmorgan.kingscup.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight

/** Only for the Material components in the style guide. Everything else uses [loudType]. */
val AppTypography: Typography
    @Composable get() {
        val baseline = Typography()
        val body = appFonts.body
        return Typography(
            bodyLarge = baseline.bodyLarge.copy(fontFamily = body),
            bodyMedium = baseline.bodyMedium.copy(fontFamily = body),
            bodySmall = baseline.bodySmall.copy(fontFamily = body),
            labelLarge = baseline.labelLarge.copy(fontFamily = body, fontWeight = FontWeight.Bold),
            labelMedium = baseline.labelMedium.copy(fontFamily = body),
            labelSmall = baseline.labelSmall.copy(fontFamily = body),
        )
    }
