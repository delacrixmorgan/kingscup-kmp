package com.delacrixmorgan.kingscup.visits

import dev.gitlive.firebase.FirebaseOptions
import kotlinx.browser.window

/**
 * The web app in the Firebase project of the phone apps, from Project settings > Your apps in the Firebase console. These aren't
 * secret, because every browser that opens the page gets them.
 *
 * As long as one of them is empty, nobody is asked and nothing is counted.
 */
private const val API_KEY = "" // apiKey
private const val APP_ID = "" // appId
private const val PROJECT_ID = "" // projectId

private const val PUBLISHED_AT = "delacrixmorgan.github.io"

/** Null when visits can't be counted here. Only the published site counts, not the one on your own computer or a copy elsewhere. */
internal val firebaseWebApp: FirebaseOptions? =
    if (window.location.hostname == PUBLISHED_AT) firebaseOptionsOf(API_KEY, APP_ID, PROJECT_ID) else null

private fun firebaseOptionsOf(apiKey: String, appId: String, projectId: String): FirebaseOptions? =
    if (listOf(apiKey, appId, projectId).any { it.isBlank() }) null else FirebaseOptions(applicationId = appId, apiKey = apiKey, projectId = projectId)
