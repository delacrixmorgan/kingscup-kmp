package com.delacrixmorgan.kingscup

import android.app.Application
import android.content.ClipboardManager
import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import com.delacrixmorgan.kingscup.ui.settings.SettingsLinks
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_applyDiscard
import kingscup.composeapp.generated.resources.deck_applyTitle
import kingscup.composeapp.generated.resources.deck_buttonApply
import kingscup.composeapp.generated.resources.deck_buttonClose
import kingscup.composeapp.generated.resources.deck_classic
import kingscup.composeapp.generated.resources.deck_inPlay
import kingscup.composeapp.generated.resources.deck_ringOfFire
import kingscup.composeapp.generated.resources.deck_title
import kingscup.composeapp.generated.resources.locale_bannerVolunteerTitle
import kingscup.composeapp.generated.resources.locale_selectTitle
import kingscup.composeapp.generated.resources.settings_appInfoLabel
import kingscup.composeapp.generated.resources.settings_buttonBack
import kingscup.composeapp.generated.resources.settings_developerLabel
import kingscup.composeapp.generated.resources.settings_newGameCancel
import kingscup.composeapp.generated.resources.settings_newGameConfirmTitle
import kingscup.composeapp.generated.resources.settings_newGameLabel
import kingscup.composeapp.generated.resources.settings_noMailAppCopy
import kingscup.composeapp.generated.resources.settings_noMailAppTitle
import kingscup.composeapp.generated.resources.settings_privacyPolicyLabel
import kingscup.composeapp.generated.resources.settings_rateUsLabel
import kingscup.composeapp.generated.resources.settings_sendFeedbackLabel
import kingscup.composeapp.generated.resources.settings_shuffleCancel
import kingscup.composeapp.generated.resources.settings_shuffleConfirmTitle
import kingscup.composeapp.generated.resources.settings_shuffleLabel
import kingscup.composeapp.generated.resources.settings_sourceCodeLabel
import kingscup.composeapp.generated.resources.settings_themeDark
import kingscup.composeapp.generated.resources.settings_themeLabel
import kingscup.composeapp.generated.resources.settings_title
import kingscup.composeapp.generated.resources.settings_translatedBy
import kingscup.composeapp.generated.resources.settings_version
import kingscup.composeapp.generated.resources.settings_webLabel
import kingscup.composeapp.generated.resources.styleGuide_buttons
import kingscup.composeapp.generated.resources.styleGuide_cardColors
import kingscup.composeapp.generated.resources.styleGuide_cards
import kingscup.composeapp.generated.resources.styleGuide_cup
import kingscup.composeapp.generated.resources.styleGuide_icons
import kingscup.composeapp.generated.resources.styleGuide_sharedColors
import kingscup.composeapp.generated.resources.styleGuide_themeColors
import kingscup.composeapp.generated.resources.styleGuide_title
import kingscup.composeapp.generated.resources.styleGuide_type
import kingscup.composeapp.generated.resources.table_buttonRandomCard
import kingscup.composeapp.generated.resources.table_buttonUndo
import kingscup.composeapp.generated.resources.table_card
import kingscup.composeapp.generated.resources.table_cardsLeft
import kingscup.composeapp.generated.resources.table_kingsPulled
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.mp.KoinPlatform
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** Goes through the whole app the way people do: every screen, sheet and link can be reached and left again. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w411dp-h891dp")
class EveryScreenTest {
    @get:Rule(order = 0)
    val appModules = AppModules()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    private fun text(resource: StringResource, vararg arguments: Any): String = runBlocking { getString(resource, *arguments) }

    private fun tapText(resource: StringResource) = app.onNodeWithText(text(resource)).performScrollTo().performClick()
    private fun tapButton(resource: StringResource) = app.onNodeWithContentDescription(text(resource)).performClick()
    private fun goBack() = app.runOnUiThread { app.activity.onBackPressedDispatcher.onBackPressed() }

    /** Dialogs and bottom sheets have a window of their own, which the system sends the back button to. */
    private fun goBackFromDialog() = app.runOnUiThread { ShadowDialog.getLatestDialog().onBackPressed() }

    /** The sheets and screens have their name as a heading. */
    private fun waitForHeading(resource: StringResource) = app.waitUntil(TIMEOUT) { heading() == text(resource) }

    private fun heading(): String? = app
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        .fetchSemanticsNodes()
        .mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text }
        .filter { it != text(Res.string.settings_themeLabel) } // A part of the settings
        .singleOrNull()

    private fun waitForTable(cardsLeft: Int = 56) = app.waitUntil(TIMEOUT) {
        val table = app.onAllNodes(hasContentDescription(text(Res.string.table_cardsLeft, cardsLeft.toString())))
        table.fetchSemanticsNodes().size == 1 && heading() == null
    }

    private fun openDecks() {
        tapButton(Res.string.deck_title)
        waitForHeading(Res.string.deck_title)
    }

    private fun openSettings() {
        openDecks()
        tapButton(Res.string.settings_title)
        waitForHeading(Res.string.settings_title)
    }

    private fun openLanguages() {
        tapText(Res.string.locale_selectTitle)
        waitForHeading(Res.string.locale_selectTitle)
    }

    /** Lies over the settings, which keep their heading. */
    private fun openAppInfo() {
        tapText(Res.string.settings_appInfoLabel)
        app.waitUntil(TIMEOUT) { app.onAllNodes(hasText(text(Res.string.styleGuide_title))).fetchSemanticsNodes().size == 1 }
        app.waitForIdle()
    }

    /** The only screen with more headings than its name. */
    private fun waitForStyleGuide() = app.waitUntil(TIMEOUT) {
        val title = hasText(text(Res.string.styleGuide_title)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        app.onAllNodes(title).fetchSemanticsNodes().size == 1
    }

    @Test
    fun everySheetGoesBackToTheOneBefore() {
        waitForTable()
        listOf({ tapButton(Res.string.settings_buttonBack) }, ::goBack).forEach { leave ->
            openSettings()
            openLanguages()
            leave()
            waitForHeading(Res.string.settings_title)
            leave()
            waitForHeading(Res.string.deck_title)
            goBack()
            waitForTable()
        }
    }

    @Test
    fun everySheetClosesToTheTable() {
        waitForTable()
        openDecks()
        tapButton(Res.string.deck_buttonClose)
        waitForTable()

        openSettings()
        tapButton(Res.string.deck_buttonClose)
        waitForTable()

        openSettings()
        openLanguages()
        tapButton(Res.string.deck_buttonClose)
        waitForTable()
    }

    @Test
    fun theStyleGuideOpensAndGoesBackToTheSettings() {
        waitForTable()
        openSettings()
        listOf({ tapButton(Res.string.settings_buttonBack) }, ::goBack).forEach { leave ->
            openAppInfo()
            tapText(Res.string.styleGuide_title)
            waitForStyleGuide()
            styleGuideSections.forEach { section ->
                app.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text(section)))
                app.waitForIdle()
            }
            leave()
            waitForHeading(Res.string.settings_title)
        }
    }

    @Test
    fun everyLinkOpens() {
        waitForTable()
        openSettings()
        assertOpens(
            Res.string.settings_webLabel to SettingsLinks.WEB_VERSION,
            Res.string.settings_sendFeedbackLabel to SettingsLinks.FEEDBACK,
            Res.string.settings_rateUsLabel to assertNotNull(SettingsLinks.RATE_US),
            Res.string.settings_privacyPolicyLabel to SettingsLinks.PRIVACY_POLICY,
        )
        app.onNodeWithText(text(Res.string.settings_version, "${getVersionName()} (${getVersionCode()})")).performScrollTo()

        openAppInfo()
        assertOpens(
            Res.string.settings_developerLabel to SettingsLinks.DEVELOPER,
            Res.string.settings_sourceCodeLabel to SettingsLinks.SOURCE_CODE,
        )
        goBackFromDialog()
        waitForHeading(Res.string.settings_title)

        openLanguages()
        app.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text(Res.string.locale_bannerVolunteerTitle)))
        app.onNodeWithText(text(Res.string.locale_bannerVolunteerTitle)).performClick()
        assertOpened(SettingsLinks.TRANSLATION_REQUEST)
    }

    @Test
    fun withoutAMailAppTheAddressCanBeCopied() {
        waitForTable()
        openSettings()
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true) // Now links fail without an app for them
        tapText(Res.string.settings_sendFeedbackLabel)
        app.onNodeWithText(text(Res.string.settings_noMailAppTitle)).assertExists()
        app.onNodeWithText(text(Res.string.settings_noMailAppCopy)).performClick()
        app.waitForIdle()
        app.onNodeWithText(text(Res.string.settings_noMailAppTitle)).assertDoesNotExist()
        val clipboard = assertNotNull(app.activity.getSystemService(ClipboardManager::class.java))
        assertEquals(SettingsLinks.MAIL_ADDRESS, clipboard.primaryClip?.getItemAt(0)?.text)
    }

    private fun assertOpens(vararg links: Pair<StringResource, String>) = links.forEach { (label, link) ->
        tapText(label)
        assertOpened(link)
    }

    private fun assertOpened(link: String) {
        app.waitForIdle()
        val opened = assertNotNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity, link)
        assertEquals(Intent.ACTION_VIEW, opened.action)
        assertEquals(link, opened.dataString)
    }

    @Test
    fun everyLanguageIsListedWithItsTranslator() {
        waitForTable()
        openSettings()
        openLanguages()
        LocalePreference.entries.forEach { language ->
            val row = hasText(language.localisedName)
            app.onNode(hasScrollToNodeAction()).performScrollToNode(row)
            val texts = app.onNode(row).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
            val credit = language.contributorName?.let { text(Res.string.settings_translatedBy, it) }
            assertEquals(listOfNotNull(language.localisedName, credit), texts)
        }
    }

    @Test
    fun choosingALanguageTellsTheSystemAndGoesBackToTheSettings() {
        waitForTable()
        openSettings()
        openLanguages()
        val german = hasText(LocalePreference.German.localisedName)
        app.onNode(hasScrollToNodeAction()).performScrollToNode(german)
        app.onNode(german).performClick()
        waitForHeading(Res.string.settings_title)
        assertEquals("de", AppCompatDelegate.getApplicationLocales().toLanguageTags())
    }

    @Test
    fun theThemeCanBeChosen() {
        waitForTable()
        openSettings()
        tapText(Res.string.settings_themeDark)
        app.waitForIdle()
        app.onNodeWithText(text(Res.string.settings_themeDark)).assertIsSelected()
    }

    @Test
    fun aNewGameIsOnlyThereDuringAGameAndAsksFirst() {
        waitForTable()
        openSettings()
        app.onNodeWithText(text(Res.string.settings_newGameLabel)).assertDoesNotExist()
        app.onNodeWithText(text(Res.string.settings_shuffleLabel)).assertExists()
        tapButton(Res.string.deck_buttonClose)
        waitForTable()

        tapButton(Res.string.table_buttonRandomCard)
        app.waitUntil(TIMEOUT) { game().openCard != null }
        app.waitForIdle()
        goBack() // Puts the card away
        waitForTable(cardsLeft = 55)
        openSettings()
        app.onNodeWithText(text(Res.string.settings_shuffleLabel)).assertDoesNotExist()

        tapText(Res.string.settings_newGameLabel)
        app.onNodeWithText(text(Res.string.settings_newGameConfirmTitle)).assertExists()
        app.onNodeWithText(text(Res.string.settings_newGameCancel)).performClick()
        app.onNodeWithText(text(Res.string.settings_newGameConfirmTitle)).assertDoesNotExist()
        assertEquals(1, game().pulled.size)

        tapText(Res.string.settings_newGameLabel)
        app.onNode(isDialog()).performTouchInput { click(Offset(centerX, 4F)) } // Beside the card
        app.onNodeWithText(text(Res.string.settings_newGameConfirmTitle)).assertDoesNotExist()
        assertEquals(1, game().pulled.size)

        tapText(Res.string.settings_newGameLabel)
        app.onNode(hasText(text(Res.string.settings_newGameLabel)) and hasAnyAncestor(isDialog())).performClick()
        waitForTable()
    }

    @Test
    fun aNewDeckCanBeShuffledAndAsksFirst() {
        waitForTable()
        val before = game().cards
        openSettings()

        tapText(Res.string.settings_shuffleLabel)
        app.onNodeWithText(text(Res.string.settings_shuffleConfirmTitle)).assertExists()
        app.onNodeWithText(text(Res.string.settings_shuffleCancel)).performClick()
        app.onNodeWithText(text(Res.string.settings_shuffleConfirmTitle)).assertDoesNotExist()
        assertEquals(before, game().cards)

        tapText(Res.string.settings_shuffleLabel)
        app.onNode(hasText(text(Res.string.settings_shuffleLabel)) and hasAnyAncestor(isDialog())).performClick()
        waitForTable()
        assertNotEquals(before, game().cards)
        assertEquals(before.toSet(), game().cards.toSet())
    }

    @Test
    fun changesDuringAGameAreAppliedOrDiscarded() {
        waitForTable()
        tapButton(Res.string.table_buttonRandomCard)
        app.waitUntil(TIMEOUT) { game().openCard != null }
        app.waitForIdle()
        goBack() // Puts the card away
        waitForTable(cardsLeft = 55)

        openDecks()
        app.onNodeWithText(text(Res.string.deck_buttonApply)).assertDoesNotExist()
        chooseRingOfFire()
        app.onNodeWithText(text(Res.string.deck_buttonApply)).performClick()
        app.onNodeWithText(text(Res.string.deck_applyDiscard)).performClick()
        waitForTable(cardsLeft = 55)

        openDecks()
        app.onNodeWithText(text(Res.string.deck_classic)).assertIsSelected()
        chooseRingOfFire()
        app.onNodeWithContentDescription(text(Res.string.deck_inPlay)).assertTextContains(text(Res.string.deck_classic))
        tapButton(Res.string.deck_buttonClose)
        app.onNodeWithText(text(Res.string.deck_applyTitle)).assertExists()
        goBackFromDialog()
        app.onNodeWithText(text(Res.string.deck_applyTitle)).assertDoesNotExist()
        app.onNodeWithText(text(Res.string.deck_ringOfFire)).assertIsSelected()

        app.onNodeWithText(text(Res.string.deck_buttonApply)).performClick()
        app.onNodeWithText(text(Res.string.settings_newGameLabel)).performClick()
        waitForTable()
        openDecks()
        app.onNodeWithText(text(Res.string.deck_ringOfFire)).assertIsSelected()
        app.onNodeWithContentDescription(text(Res.string.deck_inPlay)).assertTextContains(text(Res.string.deck_ringOfFire))
    }

    private fun chooseRingOfFire() {
        app.onNodeWithText(text(Res.string.deck_ringOfFire)).performClick()
        app.waitUntil(TIMEOUT) { app.onAllNodes(hasText(text(Res.string.deck_buttonApply))).fetchSemanticsNodes().size == 1 }
        app.waitForIdle()
    }

    /** What a screen reader finds on the table, on a card, and on the table again. */
    @Test
    fun aScreenReaderOnlyFindsWhatIsOnTop() {
        waitForTable()
        app.waitForIdle()
        fun cardsOnTheTable() = (1..56).count { app.onAllNodes(hasContentDescription(text(Res.string.table_card, it.toString()))).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(56, cardsOnTheTable())
        app.onNodeWithContentDescription(text(Res.string.table_cardsLeft, "56"))
            .assert(hasStateDescription(text(Res.string.table_kingsPulled, "0", "4")))

        tapButton(Res.string.table_buttonRandomCard)
        app.waitUntil(TIMEOUT) { game().openCard != null }
        app.waitForIdle()
        assertEquals(0, cardsOnTheTable())
        app.onNodeWithContentDescription(text(Res.string.table_buttonRandomCard)).assertDoesNotExist()
        // The card opposite says the same, but only one of them is spoken
        app.onAllNodes(hasText(runBlocking { getString(game().openCard!!.classicRule.label) }.trim())).assertCountEquals(1)
        app.onNodeWithContentDescription(text(Res.string.deck_buttonClose)).assertExists()

        goBack()
        waitForTable(cardsLeft = 55)
        assertEquals(55, cardsOnTheTable())
    }

    @Test
    fun anOpenCardCanOnlyBeClosedAndTheTableHasUndo() {
        waitForTable()
        tapButton(Res.string.table_buttonRandomCard)
        app.waitUntil(TIMEOUT) { game().openCard != null }
        app.waitForIdle()
        app.onNodeWithContentDescription(text(Res.string.table_buttonUndo)).assertDoesNotExist()

        tapButton(Res.string.deck_buttonClose)
        waitForTable(cardsLeft = 55)
        assertEquals(1, game().pulled.size)

        tapButton(Res.string.table_buttonUndo)
        waitForTable()
        assertEquals(0, game().pulled.size)
    }

    private fun game() = assertNotNull(KoinPlatform.getKoin().get<GameRepository>().game.value)

    @Test
    fun theStyleGuideIsStillOpenAfterTheSystemClosedTheApp() {
        waitForTable()
        openSettings()
        openAppInfo()
        tapText(Res.string.styleGuide_title)
        waitForStyleGuide()
        app.activityRule.scenario.recreate()
        waitForStyleGuide()
        goBack()
        waitForHeading(Res.string.settings_title)
    }

    private companion object {
        const val TIMEOUT = 10_000L

        val styleGuideSections = listOf(
            Res.string.styleGuide_cardColors,
            Res.string.styleGuide_themeColors,
            Res.string.styleGuide_sharedColors,
            Res.string.styleGuide_type,
            Res.string.styleGuide_icons,
            Res.string.styleGuide_buttons,
            Res.string.styleGuide_cards,
            Res.string.styleGuide_cup,
        )
    }
}
