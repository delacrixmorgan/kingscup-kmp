package com.delacrixmorgan.kingscup

import android.app.Application
import com.delacrixmorgan.kingscup.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        configureCrashlytics()
        configureAnalytics()
        initKoin {
            androidContext(this@App)
            androidLogger()
        }
    }
}