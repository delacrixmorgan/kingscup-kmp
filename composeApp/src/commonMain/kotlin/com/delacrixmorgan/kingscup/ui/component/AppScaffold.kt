package com.delacrixmorgan.kingscup.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalWindowInfo

/** The colour behind an [AppScaffold], so its [AppBar] can blend in once content scrolls under it. */
internal val LocalAppScaffoldContainerColor = staticCompositionLocalOf { Color.Unspecified }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    topBar: @Composable (TopAppBarScrollBehavior) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.background,
) {
    val scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    // Folding, unfolding or rotating can leave content that no longer scrolls under a collapsed bar,
    // which would then never expand again and hide the back button. Expand it on every resize.
    val windowSize = LocalWindowInfo.current.containerSize
    LaunchedEffect(windowSize) {
        scrollBehavior.state.heightOffset = 0F
        scrollBehavior.state.contentOffset = 0F
    }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        // safeDrawing adds display cutouts to the system bars, so content stays clear of camera
        // holes and side navigation bars in landscape while the container colour still fills the screen.
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CompositionLocalProvider(LocalAppScaffoldContainerColor provides containerColor) {
                topBar(scrollBehavior)
            }
        },
        content = { innerPadding -> content(innerPadding) }
    )
}