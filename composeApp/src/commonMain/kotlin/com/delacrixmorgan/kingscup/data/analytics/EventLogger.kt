package com.delacrixmorgan.kingscup.data.analytics

import com.delacrixmorgan.kingscup.logEvent

fun interface EventLogger {
    fun log(event: AppEvent)
}

/** For the phone apps. Only release builds send anything, see configureAnalytics. */
object FirebaseEventLogger : EventLogger {
    override fun log(event: AppEvent) = logEvent(event.name, event.parameters)
}

/** For the web version. Visitors there are only asked whether their visit and language may be counted, not how they play. */
object NoEventLogger : EventLogger {
    override fun log(event: AppEvent) = Unit
}
