package org.plotback.lab

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IntroUiTest {
    @After fun resetSpokenLanguage() { org.plotback.lab.domain.Spoken.hindi = false }
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private fun prefs() = ApplicationProvider.getApplicationContext<android.content.Context>()
        .getSharedPreferences(AppLanguage.PREFS, android.content.Context.MODE_PRIVATE)

    private fun click(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }

    @Test fun introCanBeSkippedAndRunsAgainFromSettings() {
        ui.runOnUiThread { model.intro = 0 }; ui.waitForIdle()
        ui.onNodeWithText("Welcome to PlotBack Lab").assertExists()
        click("Skip the introduction")
        assertEquals(-1, model.intro)
        ui.onNodeWithText("What would you like to do?").assertExists()
        ui.runOnUiThread { model.settings = true }; ui.waitForIdle()
        click("Run the introduction again")
        ui.onNodeWithText("Welcome to PlotBack Lab").assertExists()
    }

    @Test fun walkThroughReachesTheEndWithoutAnyPermission() {
        ui.runOnUiThread { model.intro = 0 }; ui.waitForIdle()
        click("Next"); ui.onNodeWithText("Reading and listening").assertExists()
        click("Next"); ui.onNodeWithText("Touch and graphs").assertExists()
        click("Next point")
        ui.onNodeWithText("Point 2 of 3", substring = true).assertExists()
        click("Next"); ui.onNodeWithText("Help is always here").assertExists()
        click("Start using PlotBack Lab")
        ui.onNodeWithText("What would you like to do?").assertExists()
    }

    @Test fun switchingToHindiKeepsTheOpenPracticeAndShowsHindi() {
        ui.runOnUiThread { model.navigate(LabPage.EXAM) }; ui.waitForIdle()
        click("Begin practice")
        val id = model.exam.attempt!!.currentId
        ui.activityRule.scenario.onActivity { it.switchLanguage(AppLanguage.HINDI) }
        ui.waitForIdle()
        assertEquals(id, model.exam.attempt!!.currentId)
        assertEquals("hi", prefs().getString(AppLanguage.KEY, null))
        // Leaving the screen pauses the practice; it is resumable and shown in Hindi.
        ui.onNodeWithText("अभ्यास रुका हुआ है").assertExists()
        click("अभ्यास फिर शुरू करें")
        ui.onNodeWithText("प्रश्न 1 /", substring = true).assertExists()
        val hindiPrompt = model.exam.bank.questions.first { it.id == model.exam.attempt!!.currentId }.prompt
        assertTrue(hindiPrompt.any { it in '\u0900'..'\u097F' })
        ui.onNodeWithText(hindiPrompt).assertExists()
        ui.onNodeWithText("सभी उत्तरों की समीक्षा करें").assertExists()
        prefs().edit().remove(AppLanguage.KEY).commit()
    }

    @Test fun textSizeAndProfilesApplyAndUndo() {
        ui.runOnUiThread { model.settings = true }; ui.waitForIdle()
        click("Large text")
        assertEquals(TextScale.LARGE, model.textScale)
        click("Low vision")
        assertEquals(TextScale.EXTRA, model.textScale)
        click("Undo")
        assertEquals(TextScale.LARGE, model.textScale)
        click("Restore default settings")
        assertEquals(TextScale.STANDARD, model.textScale)
    }
}
