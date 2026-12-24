package com.delacrixmorgan.kingscup

import com.delacrixmorgan.kingscup.data.platform.Environment
import com.delacrixmorgan.kingscup.data.platform.Platform
import org.koin.core.module.Module

expect val platform: Platform

expect val environment: Environment

/** Null as long as the app isn't in the store of this platform. */
expect val rateUsStoreLink: String?

/** Only in a browser, where people are asked first. Phones have nothing to ask or to switch off. */
expect val canCountVisits: Boolean

expect fun platformModule(): Module

expect fun getVersionCode(): String

expect fun getVersionName(): String