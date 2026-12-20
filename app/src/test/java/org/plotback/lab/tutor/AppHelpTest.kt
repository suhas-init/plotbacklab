package org.plotback.lab.tutor

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.MainActivity
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** End to end through MainActivity: the real model feeds the help panel and edits invalidate answers. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppHelpTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun click(label: String) = ui.onNodeWithText(label).performScrollTo().performClick()
    private fun exists(text: String) = ui.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test fun angleHelpAnswersFromSavedReadingsAndForgetsThemOnUndo() {
        click("All experiments")
        click("Measure an angle")
        ui.runOnIdle {
            val book = ui.activity.model.tilt
            book.active = true
            book.save(0.0, 1000)
            book.prediction = "Higher"
            book.save(30.0, 2000)
        }
        click("Ask about this experiment")
        ui.onNodeWithText("Which reading was highest?").assertExists()
        click("How much did it change?")
        ui.onNodeWithText("rose by 30.00 degrees", substring = true).assertExists()
        assertTrue(exists("Percentage change is not used for angles"))
        ui.runOnIdle { ui.activity.model.tilt.undo() }
        ui.waitForIdle()
        assertFalse(exists("30.00 degrees"))
        assertTrue(exists("only one reading"))
        click("Close help")
    }

    @Test fun evidenceChallengeLocksReadingAnswers() {
        click("All experiments")
        click("Evidence Challenge")
        click("Ask about this experiment")
        ui.onNode(hasSetTextAction()).performTextReplacement("Which reading was highest?")
        click("Search notes")
        ui.onNodeWithText("off during an assessment", substring = true).assertExists()
    }
}
