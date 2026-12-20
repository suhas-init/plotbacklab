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
        tap("Science challenge")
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
}
