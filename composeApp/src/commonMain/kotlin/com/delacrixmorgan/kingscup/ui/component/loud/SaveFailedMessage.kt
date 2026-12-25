package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.padding
import com.delacrixmorgan.kingscup.ui.component.loud.text
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_saveFailed
import org.jetbrains.compose.resources.stringResource

/** What went wrong, for as long as it takes to try again. */
@Composable
internal fun SaveFailedMessage(containerColor: Color, contentColor: Color, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.deck_saveFailed),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = contentColor,
        style = loudType.settingsRow.copy(fontSize = 15.sp),
    )
}
