package com.delacrixmorgan.kingscup

import com.delacrixmorgan.kingscup.core.local.LocalDataStore
import com.delacrixmorgan.kingscup.data.platform.Environment
import com.delacrixmorgan.kingscup.data.platform.Platform
import com.delacrixmorgan.kingscup.visits.VisitQuestionViewModel
import com.delacrixmorgan.kingscup.visits.firebaseWebApp
import kotlinx.browser.window
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

private val localHosts = setOf("localhost", "127.0.0.1")

actual val platform: Platform by lazy { Platform.Web }

actual val environment: Environment by lazy { if (window.location.hostname in localHosts) Environment.Debug else Environment.Release }

actual val rateUsStoreLink: String? = null

actual val canCountVisits: Boolean = firebaseWebApp != null

actual fun platformModule(): Module = module {
    single(named(LocalDataStore.Preferences.name)) { createDataStore(LocalDataStore.Preferences.path) }
    single(named(LocalDataStore.Game.name)) { createDataStore(LocalDataStore.Game.path) }
    viewModel { VisitQuestionViewModel(get(), canCountVisits) }
}

actual fun getVersionCode(): String = WEB_VERSION_CODE

actual fun getVersionName(): String = WEB_VERSION_NAME
