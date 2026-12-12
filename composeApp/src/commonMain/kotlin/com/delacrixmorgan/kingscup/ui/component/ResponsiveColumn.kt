package com.delacrixmorgan.kingscup.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.delacrixmorgan.kingscup.ui.adaptive.AdaptiveDefaults

/**
 * A centred, scrollable column capped at [maxContentWidth].
 *
 * The column is at least as tall as the space it is given, so `Spacer(Modifier.weight(1F))` still
 * pushes trailing content (such as a primary button) to the bottom when there is room. When there
 * is not enough room, for example on a short landscape window, the content scrolls instead of
 * being clipped.
 */
@Composable
fun ResponsiveColumn(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = AdaptiveDefaults.MaxContentWidth,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = verticalArrangement,
            content = content
        )
    }
}
