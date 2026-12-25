package com.delacrixmorgan.kingscup.nav

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.elementNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class NavigatorTest {
    private val backStack = mutableListOf<NavKey>(Route.Table)
    private val navigator = Navigator(backStack)

    @Test
    fun aScreenIsOpenedOnceAndLeftAgain() {
        navigator.open(Route.StyleGuide)
        navigator.open(Route.StyleGuide) // A quick second tap
        assertEquals(listOf<NavKey>(Route.Table, Route.StyleGuide), backStack)
        navigator.goBack()
        assertEquals(listOf<NavKey>(Route.Table), backStack)
    }

    @Test
    fun theTableIsNeverLeft() {
        navigator.goBack()
        assertEquals(listOf<NavKey>(Route.Table), backStack)
    }

    /** On iOS the app stops when it saves a screen that is missing here. */
    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun everyScreenCanBeSaved() {
        val screens = Route.serializer().descriptor.getElementDescriptor(1).elementNames.toList()
        assertEquals(2, screens.size)
        screens.forEach { assertNotNull(savedRoutes.serializersModule.getPolymorphic(NavKey::class, it), it) }
    }
}
