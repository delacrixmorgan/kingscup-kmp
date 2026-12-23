package com.delacrixmorgan.kingscup

import com.delacrixmorgan.kingscup.data.platform.Environment
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.analytics.analytics

private const val PROPERTY_APP_LOCALE = "app_locale"
private const val PROPERTY_DEVICE_LOCALE = "device_locale"
private const val PROPERTY_VALUE_MAX_LENGTH = 36

/**
 * Enables Analytics for Release builds only. Must run after the default FirebaseApp is initialised.
 */
fun configureAnalytics() {
    Firebase.analytics.setAnalyticsCollectionEnabled(environment == Environment.Release)
}

/**
 * Both names must be registered as user-scoped custom dimensions in Google Analytics to show up in reports.
 *
 * @param appLocale the language the app is showing, e.g. "en".
 * @param deviceLocale the language of the device, e.g. "ms-MY". Differs from [appLocale] when a translation is missing.
 */
fun logLocale(appLocale: String, deviceLocale: String) {
    Firebase.analytics.setUserProperty(PROPERTY_APP_LOCALE, appLocale)
    // Drops extensions such as "-u-mu-celsius", which would split one language into many values.
    Firebase.analytics.setUserProperty(PROPERTY_DEVICE_LOCALE, deviceLocale.substringBefore("-u-").take(PROPERTY_VALUE_MAX_LENGTH))
}
