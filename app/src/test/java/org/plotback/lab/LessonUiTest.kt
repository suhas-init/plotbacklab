package org.plotback.lab

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LessonUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun click(label: String) {
        ui.onNodeWithText(label).performScrollTo().performClick()
    }

    private fun finishRun() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(19))
        ui.onNodeWithText("10 of 10 swings").assertExists()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun enlargedTextAndReducedMotion() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        ui.activityRule.scenario.recreate()
        org.junit.Assert.assertEquals(2f, ui.activity.resources.configuration.fontScale, 0f)
        ui.onNodeWithText("SIMULATION").performScrollTo().assertIsDisplayed()
        ui.onNodeWithContentDescription("Accessibility settings").performScrollTo().performClick()
        ui.onNodeWithText("Reduce motion").performScrollTo().performClick()
        ui.onNodeWithText("Done").performClick()
        click("I’m unsure")
        ui.onNodeWithText("Start simulation").performScrollTo().assertIsDisplayed()
    }

    @Test fun practiceThroughChallenge() {
        ui.onNodeWithText("SIMULATION").assertIsDisplayed()
        click("It takes longer")
        val readings = listOf("35" to "1.41", "50" to "2.01", "65" to "2.62")
        readings.forEachIndexed { i, (length, squared) ->
            click("Start simulation")
            if (i == 0) {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
                click("Pause simulation")
                ui.onNodeWithText("Paused.", substring = true).assertExists()
                click("Resume practice")
            }
            finishRun()
            click("Plot a point")
            val inputs = ui.onAllNodes(hasSetTextAction())
            inputs[0].performTextInput(length)
            inputs[1].performTextInput(squared)
            click("Save point")
            ui.onNodeWithText("Point saved").assertExists()
            if (i < 2) click("Next length · ${readings[i + 1].first} cm")
        }
        click("Take the challenge")
        click("50 cm")
        click("Lock prediction")
        click("Start simulation")
        finishRun()
        click("Continue")
        ui.onNodeWithText("Target reached").assertDoesNotExist()
        click("Reveal result")
        ui.onNodeWithText("Target reached").assertExists()
        click("Clear session")
        ui.onNodeWithText("Clear all").performClick()
        ui.onNodeWithText("Pendulum lab").assertExists()
    }
}
