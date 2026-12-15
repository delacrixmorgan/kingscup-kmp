package com.delacrixmorgan.kingscup

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.apps
import dev.gitlive.firebase.crashlytics.crashlytics
import dev.gitlive.firebase.initialize
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.setUnhandledExceptionHook
import kotlin.native.terminateWithUnhandledException

/**
 * Configures the default FirebaseApp from GoogleService-Info.plist and enables Crashlytics.
 * Call once at launch from Swift, before any other Kotlin code runs.
 *
 * The Firebase iOS SDK only sees an uncaught Kotlin exception as a native abort, so the hook records the Kotlin stack
 * trace as a non-fatal first (best-effort, it may not be persisted before the process terminates).
 */
@OptIn(ExperimentalNativeApi::class)
fun initCrashReporting() {
    if (Firebase.apps().isEmpty()) Firebase.initialize()
    configureCrashlytics()
    setUnhandledExceptionHook { throwable ->
        Firebase.crashlytics.recordException(throwable)
        terminateWithUnhandledException(throwable)
    }
}
