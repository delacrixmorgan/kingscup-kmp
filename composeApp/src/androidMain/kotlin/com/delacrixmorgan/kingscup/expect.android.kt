package com.delacrixmorgan.kingscup

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.delacrixmorgan.kingscup.core.local.LocalDataStore
import com.delacrixmorgan.kingscup.data.platform.Environment
import com.delacrixmorgan.kingscup.data.platform.Platform
import com.delacrixmorgan.kingscup.ui.settings.SettingsLinks
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

actual val platform: Platform by lazy { Platform.Android }

actual val environment: Environment by lazy { if (BuildConfig.BUILD_TYPE == "release") Environment.Release else Environment.Debug }
//actual val environment: Environment by lazy { Environment.Release }

actual val rateUsStoreLink: String? = SettingsLinks.GOOGLE_PLAY

actual val canCountVisits: Boolean = false

actual fun platformModule(): Module = module {
    single(named(LocalDataStore.Preferences.name)) { dataStore(get(), LocalDataStore.Preferences.path) }
    single(named(LocalDataStore.Game.name)) { dataStore(get(), LocalDataStore.Game.path) }
}

fun dataStore(context: Context, path: String): DataStore<Preferences> = createDataStore(
    producePath = { context.filesDir.resolve(path).absolutePath }
)

actual fun getVersionCode(): String {
    return BuildConfig.VERSION_CODE.toString()
}

actual fun getVersionName(): String {
    return BuildConfig.VERSION_NAME
}