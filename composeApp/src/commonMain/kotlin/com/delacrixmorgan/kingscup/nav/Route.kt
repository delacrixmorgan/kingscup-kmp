package com.delacrixmorgan.kingscup.nav

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

/** The full screens. The sheets over the table aren't here, because the table stays where it is underneath them. */
@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Table : Route

    @Serializable
    data object StyleGuide : Route
}

/** Names every [Route], because only Android can find them by itself when the system closed the app in the meantime. */
internal val savedRoutes = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Route.Table::class)
            subclass(Route.StyleGuide::class)
        }
    }
}

/** @param backStack The screens that are open, with the one that is visible at the end. */
internal class Navigator(private val backStack: MutableList<NavKey>) {
    /** Does nothing for a second tap while the screen is already opening. */
    fun open(route: Route) {
        if (backStack.lastOrNull() != route) backStack += route
    }

    /** The first screen always stays, as only the system can leave the app. */
    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }
}
