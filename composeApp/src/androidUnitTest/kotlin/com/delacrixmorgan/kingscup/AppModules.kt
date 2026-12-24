package com.delacrixmorgan.kingscup

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.delacrixmorgan.kingscup.core.local.LocalDataStore
import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.di.repositoryModule
import com.delacrixmorgan.kingscup.di.viewModelModule
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.rules.ExternalResource
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.robolectric.RuntimeEnvironment

/** What the whole app needs in a test. It has to be there before the app opens, because that reads the theme straight away. */
class AppModules : ExternalResource() {
    override fun before() {
        val dataStores = module {
            LocalDataStore.entries.forEach { store -> single<DataStore<Preferences>>(named(store.name)) { FakeDataStore() } }
        }
        // Made up, so the tests report nothing
        val firebase = FirebaseOptions.Builder().setApplicationId("1:1:android:1").setApiKey("test").setProjectId("test").build()
        FirebaseApp.initializeApp(RuntimeEnvironment.getApplication(), firebase)
        startKoin { modules(dataStores, repositoryModule(), viewModelModule()) }
    }

    override fun after() {
        stopKoin()
        FirebaseApp.getInstance().delete()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
    }
}
