package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview

/**
 * Previews a screen at the window sizes a foldable produces. The short cover-screen landscape
 * preview is the one most likely to show clipped content.
 */
@Preview(name = "Phone", device = Devices.PHONE)
@Preview(name = "Cover screen", device = "spec:width=344dp,height=882dp")
@Preview(name = "Cover screen landscape", device = "spec:width=882dp,height=344dp")
@Preview(name = "Unfolded", device = Devices.FOLDABLE)
@Preview(name = "Unfolded landscape", device = "spec:width=841dp,height=701dp")
annotation class FoldablePreviews
