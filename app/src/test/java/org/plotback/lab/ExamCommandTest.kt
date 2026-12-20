package org.plotback.lab

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.examcorner.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Spoken navigation commands: English only, one turn, never answer, confirm or submit. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExamCommandTest {
    @After fun reset() { org.plotback.lab.domain.Spoken.hindi = false }
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private val hub get() = model.exam
    private val fake = FakeRecognizer()
    private fun click(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }
    private fun start() {
        ui.runOnUiThread { hub.recognizer = fake; model.navigate(LabPage.EXAM) }; ui.waitForIdle()
        click("Begin practice")
        ui.runOnUiThread { hub.act { it.promptFinished() } }; ui.waitForIdle()
    }
    private fun say(text: String) { ui.runOnUiThread { fake.onResult!!(text, 0.9f) }; ui.waitForIdle() }

    @Test fun nextMovesOnWithoutStoringAnAnswer() {
        start(); click("Say a command")
        assertTrue(hub.commandListening)
        say("next")
        assertEquals(1, hub.attempt!!.index)
        assertEquals(Status.UNANSWERED, hub.attempt!!.status(0))
        assertFalse(hub.commandListening)
    }

    @Test fun submitAndUnknownSpeechChangeNothing() {
        start(); click("Say a command"); say("submit the exam")
        assertEquals(Stage.QUESTION, hub.attempt!!.stage); assertEquals(0, hub.attempt!!.index)
        ui.onNodeWithText("That is not a command", substring = true).assertExists()
        click("Say a command"); say("option b")
        assertEquals(Status.UNANSWERED, hub.attempt!!.status(0))
    }

    @Test fun reviewCommandOpensReviewButNeverSubmits() {
        start(); click("Say a command"); say("review")
        assertEquals(Stage.REVIEW, hub.attempt!!.stage)
        assertNotEquals(Stage.SUBMITTED, hub.attempt!!.stage)
    }

    @Test fun lateCommandAfterTouchNavigationIsIgnored() {
        start(); click("Say a command")
        val late = fake.onResult
        ui.runOnUiThread { hub.act { it.goTo(3) } }; ui.waitForIdle()   // the student pressed a button; listening is cancelled
        assertFalse(hub.commandListening)
        if (late != null) ui.runOnUiThread { late("next", 0.9f) }
        ui.waitForIdle()
        assertEquals(3, hub.attempt!!.index)
    }

    @Test fun missingEngineAndFailureAreExplainedAndNotHidden() {
        start(); fake.support = VoiceSupport.NO_ENGINE
        click("Say a command")
        assertFalse(hub.commandListening)
        assertTrue(hub.commandNote.isNotBlank())
        fake.support = VoiceSupport.READY
        click("Say a command")
        ui.runOnUiThread { fake.onFail!!(Fail.NO_MATCH) }; ui.waitForIdle()
        ui.onNodeWithText("I could not hear a command", substring = true).assertExists()
        assertFalse(hub.commandListening)
    }

    @Test fun commandsAreNotOfferedInHindi() {
        start()
        ui.runOnUiThread { ui.activity.switchLanguage(AppLanguage.HINDI) }; ui.waitForIdle()
        ui.runOnUiThread { hub.recognizer = fake; hub.act { it.promptFinished() } }; ui.waitForIdle()
        ui.onAllNodesWithText("Say a command").assertCountEquals(0)
    }
}
