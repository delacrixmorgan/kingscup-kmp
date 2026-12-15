package com.delacrixmorgan.kingscup

import com.delacrixmorgan.kingscup.data.platform.Environment
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.crashlytics.crashlytics

/**
 * Enables Crashlytics reporting for Release builds only. Must run after the default FirebaseApp is initialised.
 */
fun configureCrashlytics() {
    Firebase.crashlytics.setCrashlyticsCollectionEnabled(environment == Environment.Release)
}
