@file:OptIn(ExperimentalWasmJsInterop::class)

package com.delacrixmorgan.kingscup.visits

import com.delacrixmorgan.kingscup.configureAnalytics
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.analytics.FirebaseAnalytics.ConsentStatus
import dev.gitlive.firebase.analytics.FirebaseAnalytics.ConsentType
import dev.gitlive.firebase.analytics.analytics
import dev.gitlive.firebase.initialize
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

/**
 * Counts visits with Google Analytics, for people who said yes. Firebase only starts then, because starting it already contacts
 * Google. The game goes on when it fails, for example because of an ad blocker.
 */
internal class VisitCounter(private val preferencesRepository: PreferencesRepository, private val firebaseWebApp: FirebaseOptions) {
    private var hasStarted = false

    /** Starts and stops along with the answer, wherever it is given. */
    suspend fun followTheAnswer() {
        preferencesRepository.countsVisitsFlow.distinctUntilChanged().collect { countsVisits ->
            try {
                if (countsVisits == true) start() else stop()
            } catch (_: Throwable) { // What the browser throws isn't an Exception
            }
        }
    }

    private fun start() {
        if (hasStarted) {
            Firebase.analytics.setAnalyticsCollectionEnabled(true)
            return
        }
        Firebase.initialize(options = firebaseWebApp)
        val forAds = listOf(ConsentType.AD_STORAGE, ConsentType.AD_USER_DATA, ConsentType.AD_PERSONALIZATION)
        Firebase.analytics.setConsent(forAds.associateWith { ConsentStatus.DENIED })
        configureAnalytics()
        hasStarted = true
    }

    private fun stop() {
        if (hasStarted) Firebase.analytics.setAnalyticsCollectionEnabled(false)
        forgetVisitor()
    }
}

/** What Google Analytics and Firebase keep in the browser to recognise someone. */
private fun forgetVisitor() {
    val host = window.location.hostname
    document.cookie.split(";").map { it.substringBefore("=").trim() }.filter { it.startsWith("_ga") }.forEach { name ->
        listOf("", "; domain=$host", "; domain=.$host").forEach { domain -> document.cookie = "$name=; path=/; max-age=0$domain" }
    }
    listOf("firebase-installations-database", "firebase-heartbeat-database").forEach(::deleteDatabase)
}

private fun deleteDatabase(name: String): Unit = js("window.indexedDB.deleteDatabase(name)")
