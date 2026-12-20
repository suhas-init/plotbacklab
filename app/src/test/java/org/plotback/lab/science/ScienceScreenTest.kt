package org.plotback.lab.science

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.MainActivity
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScienceScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tap(label: String) {
        ui.onNodeWithText(label).performScrollTo().performClick()
        ui.waitForIdle()
    }

    @Test fun challengeHasHeadingAndRecoversPredictionDraft() {
        tap("Start the challenge")
        tap("Practice · pendulum mystery")
        ui.onNodeWithText("Try the cues").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        ui.onNodeWithText("Try two pitches").assertHasClickAction()
        tap("Continue to prediction")
        ui.onNodeWithText("Record my prediction").assertIsNotEnabled()
        ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("2.1")
        tap("Back to investigations")
        ui.onAllNodesWithText("What if?", substring = true).onFirst().performScrollTo().performClick()
        ui.onNodeWithText("2.1").assertExists()
        tap("Record my prediction")
        ui.onNodeWithText("Next point").assertHasClickAction()
    }

    @Test fun practicePreservesTheLostCountAndReopensSelectiveReplay() {
        fun type(text: String, index: Int = 0) {
            ui.onAllNodes(hasSetTextAction())[index].performScrollTo().performTextReplacement(text)
            ui.waitForIdle()
        }
        tap("Start the challenge")
        tap("Practice · pendulum mystery")
        tap("Continue to prediction")
        type("2.1")
        tap("Record my prediction")
        type("Third period")
        tap("Commit observations")
        tap("Keep")
        tap("Commit and inspect source")
        tap("Repeat")
        type("The count is missing.")
        tap("Commit reasoning")
        ui.onNodeWithText("A3 stays on record", substring = true).assertExists()
        tap("Controls held")
        tap("Compare trials")
        tap("Jump to gap at point 3")
        tap("Explain my findings")
        tap("Unresolved")
        type("Check the count.")
        type("Time ten swings independently.", 2)
        tap("Save conclusion")
        tap("Repeat")
        tap("Save report and review")
        ui.onNodeWithText("Export selected (0)").assertIsNotEnabled()
        tap("Next section")
        tap("Include in export")
        ui.onNodeWithText("Export selected (1)").assertIsEnabled()
        tap("Back to investigations")
        ui.onAllNodesWithText("Teacher replay", substring = true).onFirst().performScrollTo().performClick()
        ui.onNodeWithText("Export selected (0)").assertIsNotEnabled()
        ui.onNodeWithText("Read entire investigation").assertHasClickAction()
    }
}
