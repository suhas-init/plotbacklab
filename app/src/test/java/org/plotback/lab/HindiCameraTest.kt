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

/** The camera reader and swing-timer screens show Hindi chrome; English is unchanged. Camera hardware is not exercised. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HindiCameraTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    @After fun reset() {
        org.plotback.lab.domain.Spoken.hindi = false
        ui.activityRule.scenario.onActivity { it.getSharedPreferences(AppLanguage.PREFS, 0).edit().remove(AppLanguage.KEY).commit() }
    }

    private fun screenText() = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
        .flatMap { it.config[SemanticsProperties.Text].map { text -> text.text } }

    @Test fun readerAndSwingTimerAreHindiAndEnglishIsUnchanged() {
        for (page in listOf(LabPage.READER, LabPage.CAMERA)) {
            ui.runOnUiThread { model.navigate(page) }; ui.waitForIdle()
            val en = screenText()
            assertTrue("$page English action in $en", en.any { it.contains("Allow camera") })
            assertTrue("$page English has no Devanagari: $en", en.none { line -> line.any { it in '\u0900'..'\u097F' } })
        }
        ui.activityRule.scenario.onActivity { it.switchLanguage(AppLanguage.HINDI) }; ui.waitForIdle()
        for (page in listOf(LabPage.READER, LabPage.CAMERA)) {
            ui.runOnUiThread { model.navigate(page) }; ui.waitForIdle()
            val hi = screenText()
            assertTrue("$page Hindi action in $hi", hi.any { it.contains("कैमरे की अनुमति दें") })
            assertTrue("$page Hindi directions in $hi", hi.any { it.contains("कैमरे") || it.contains("गोलक") })
        }
    }
}
