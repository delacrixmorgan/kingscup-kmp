package com.delacrixmorgan.kingscup.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope

/** Like the app's own scope: work that fails only affects whoever waits for it. */
val TestScope.externalScope: CoroutineScope
    get() = backgroundScope + SupervisorJob(backgroundScope.coroutineContext.job)
