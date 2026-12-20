package org.plotback.lab

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The data, sensor, pitch, study, evidence and Duo screens show Hindi and keep their main action. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HindiMoreScreensTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    @After fun reset() {
        org.plotback.lab.domain.Spoken.hindi = false
        ui.activityRule.scenario.onActivity { it.getSharedPreferences(AppLanguage.PREFS, 0).edit().remove(AppLanguage.KEY).commit() }
    }

    private fun screenText() = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
        .flatMap { it.config[SemanticsProperties.Text].map { text -> text.text } }

    private fun check(page: LabPage, action: String) {
        ui.runOnUiThread { model.navigate(page) }; ui.waitForIdle()
        val text = screenText()
        assertTrue("$page has Devanagari text: $text", text.any { line -> line.any { it in '\u0900'..'\u097F' } })
        assertTrue("$page: $action in $text", text.any { it.contains(action) })
    }

    @Test fun eachScreenShowsHindiAndItsPrimaryAction() {
        ui.activityRule.scenario.onActivity { it.switchLanguage(AppLanguage.HINDI) }; ui.waitForIdle()
        check(LabPage.DATA, "उदाहरण तालिका उपयोग करें")
        check(LabPage.LIGHT, "लोलक से अभ्यास करें")
        check(LabPage.TILT, "लोलक से अभ्यास करें")
        check(LabPage.SOUND, "440 हर्ट्ज़ बजाएँ")
        check(LabPage.STUDY, "जाँच शुरू करें")
        check(LabPage.DISSOLVE, "जाँच शुरू करें")
        check(LabPage.EVIDENCE, "साथी का अभ्यास · उदाहरण डेटा")
        check(LabPage.DUO, "यह फ़ोन शिक्षार्थी का फ़ोन है")
        check(LabPage.SIM, "मुझे पक्का पता नहीं")
    }

    @Test fun englishIsUnchangedOnTheSameScreens() {
        for ((page, action) in listOf(LabPage.DATA to "Use example table", LabPage.LIGHT to "Practise with a pendulum",
            LabPage.SOUND to "Play 440 Hz", LabPage.STUDY to "Begin investigation", LabPage.EVIDENCE to "Peer practice · example data",
            LabPage.DUO to "This phone is the learner's phone", LabPage.SIM to "I’m unsure")) {
            ui.runOnUiThread { model.navigate(page) }; ui.waitForIdle()
            assertTrue("$page: $action in ${screenText()}", screenText().any { it.contains(action) })
        }
    }

    @Test fun hindiDataLabWalksFromTheTableToTheFirstPoint() {
        ui.activityRule.scenario.onActivity { it.switchLanguage(AppLanguage.HINDI) }; ui.waitForIdle()
        ui.runOnUiThread { model.navigate(LabPage.DATA) }; ui.waitForIdle()
        ui.onNodeWithText("उदाहरण तालिका उपयोग करें").performScrollTo().performClick(); ui.waitForIdle()
        ui.onNodeWithText("वर्षा की तालिका").assertExists()
        ui.onNodeWithContentDescription("जुलाई, 80 मिलीमीटर।").assertExists()
        ui.onNodeWithText("बिंदु बनाना शुरू करें").performScrollTo().performClick(); ui.waitForIdle()
        ui.onNodeWithText("जून का बिंदु बनाएँ").assertExists()
    }
}
