package com.delacrixmorgan.kingscup.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.delacrixmorgan.kingscup.nav.AppNavHost

@Composable
fun App(modifier: Modifier = Modifier) {
    AppNavHost(modifier = modifier)
}