package com.delacrixmorgan.kingscup

import com.delacrixmorgan.kingscup.data.platform.Environment
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.analytics.analytics
import dev.gitlive.firebase.analytics.logEvent

private const val PROPERTY_APP_LOCALE = "app_locale"
private const val PROPERTY_DEVICE_LOCALE = "device_locale"
private const val PROPERTY_VALUE_MAX_LENGTH = 36

private var isConfigured = false
private var languages: Languages? = null

private class Languages(val app: String, val device: String)

/**
 * Enables Analytics for Release builds only. Must run after the default FirebaseApp is initialised, which on the web is not
 * before someone agrees, see VisitCounter.
 */
fun configureAnalytics() {
    Firebase.analytics.setAnalyticsCollectionEnabled(environment == Environment.Release)
    isConfigured = true
    reportLanguages()
}

/**
 * Waits for [configureAnalytics], as there may be no Firebase to report to.
 *
 * Both names must be registered as user-scoped custom dimensions in Google Analytics to show up in reports.
 *
 * @param appLocale the language the app is showing, e.g. "en".
 * @param deviceLocale the language of the device, e.g. "ms-MY". Differs from [appLocale] when a translation is missing.
 */
fun logLocale(appLocale: String, deviceLocale: String) {
    // Drops extensions such as "-u-mu-celsius", which would split one language into many values.
    languages = Languages(appLocale, deviceLocale.substringBefore("-u-").take(PROPERTY_VALUE_MAX_LENGTH))
    if (isConfigured) reportLanguages()
}

/** Does nothing before [configureAnalytics], as there may be no Firebase to report to. */
internal fun logEvent(name: String, parameters: Map<String, String>) {
    if (isConfigured) Firebase.analytics.logEvent(name, parameters)
}

private fun reportLanguages() {
    val languages = languages ?: return
    Firebase.analytics.setUserProperty(PROPERTY_APP_LOCALE, languages.app)
    Firebase.analytics.setUserProperty(PROPERTY_DEVICE_LOCALE, languages.device)
}
