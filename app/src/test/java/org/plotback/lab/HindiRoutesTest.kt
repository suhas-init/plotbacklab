package org.plotback.lab

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.domain.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HindiRoutesTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    @After fun reset() {
        org.plotback.lab.domain.Spoken.hindi = false
        ui.activityRule.scenario.onActivity { it.getSharedPreferences(AppLanguage.PREFS, 0).edit().remove(AppLanguage.KEY).commit() }
    }

    private fun toHindi() {
        ui.activityRule.scenario.onActivity { it.switchLanguage(AppLanguage.HINDI) }
        ui.waitForIdle()
    }
    private fun paneTitles() = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.PaneTitle] }
    private fun click(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }

    @Test fun faultyTrialRouteSpeaksAndShowsHindiAndKeepsMeaning() {
        toHindi()
        ui.runOnUiThread { model.navigate(LabPage.FAULTY) }; ui.waitForIdle()
        ui.onNodeWithText("असली लोलक का समय नापें").assertExists()
        assertTrue(paneTitles().toString(), paneTitles().any { it.startsWith("गलत माप खोजें") })
        click("दिए गए मापों से अभ्यास करें")
        ui.onNodeWithText("रिकॉर्ड 1 /", substring = true).assertExists()
        click("कुल, गिनती और इकाई अलग-अलग दिखाएँ")
        // values and units keep their digits; only words change
        val r = model.faulty.currentRecord!!
        ui.onNodeWithText("मूल टाइमर का कुल समय: ${r.timerSeconds.oneDp()} सेकंड।").assertExists()
        ui.onNodeWithText("मैं कहाँ हूँ?").assertExists()
        assertEquals(r.id, model.faulty.currentRecord!!.id)
    }

    @Test fun languageSwitchKeepsFaultyProgress() {
        ui.runOnUiThread { model.navigate(LabPage.FAULTY) }; ui.waitForIdle()
        click("Practise with supplied readings")
        val id = model.faulty.currentRecord!!.id
        toHindi()
        assertEquals(id, model.faulty.currentRecord!!.id)
        assertEquals(FaultStage.CASE, model.faulty.stage)
    }

    @Test fun screenReaderTitlesFollowTheLanguage() {
        toHindi()
        ui.runOnUiThread { model.navigate(LabPage.EXAM) }; ui.waitForIdle()
        assertTrue(paneTitles().toString(), paneTitles().contains("परीक्षा का अभ्यास करें"))
        click("अभ्यास शुरू करें")
        assertTrue(paneTitles().toString(), paneTitles().any { it.startsWith("अभ्यास परीक्षा · प्रश्न") })
    }

    @Test fun missingHindiVoiceExplainsHowToInstallIt() {
        toHindi()
        ui.runOnUiThread { model.settings = true }; ui.waitForIdle()
        // Robolectric has no speech engine: the status must be one of the Hindi voice messages, never English.
        val texts = listOf("ऑफ़लाइन हिन्दी आवाज़ इंस्टॉल नहीं है", "आवाज़ विफल रही", "ऑफ़लाइन आवाज़ें जाँची जा रही हैं", "ऑफ़लाइन हिन्दी आवाज़ मिली")
        assertTrue(texts.any { ui.onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty() })
        ui.onNodeWithText("Offline English", substring = true).assertDoesNotExist()
    }

    @Test fun graphReadbackSpeaksHindiUnitsWithTheSameNumbers() {
        val marks = listOf(Mark(0, "लंबाई 0.25 मी", Point(0.25, 1.0)), Mark(1, "लंबाई 1 मी", Point(1.0, 4.0)))
        val series = Series(Quantity.TIME2, marks)
        val english = series.description(series.marks[1])
        Spoken.hindi = true
        val hindi = series.description(series.marks[1])
        assertTrue(hindi, hindi.startsWith("बिंदु 2 / 2") && hindi.contains("सेकंड वर्ग") && hindi.contains("1 मीटर") && hindi.contains(" 4 "))
        assertTrue(english, english.contains("seconds squared") && english.contains(" 4 "))
        val cmp = series.compare(series.marks[1]); assertTrue(cmp, cmp.contains("3") && cmp.contains("सेकंड वर्ग अधिक"))
    }
}
