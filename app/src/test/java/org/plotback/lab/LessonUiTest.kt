package org.plotback.lab

import android.hardware.Sensor
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import android.hardware.SensorManager
import android.os.Looper
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.SensorBuilder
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
        ui.onNodeWithText(label).apply {
            if (!isDisplayed()) performScrollTo()
        }.performClick()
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
        click("All experiments")
        click("Pendulum lab")
        ui.onNodeWithText("Simulated motion").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Accessibility").performScrollTo().assertIsDisplayed().performClick()
        ui.onNodeWithText("Reduce motion").performScrollTo().performClick()
        click("Done")
        click("I’m unsure")
        ui.onNodeWithText("Start simulation").performScrollTo().assertIsDisplayed()
    }

    @Test fun lightReadingsAndRecovery() {
        val sensors = shadowOf(ui.activity.getSystemService(SensorManager::class.java))
        val light = SensorBuilder.newBuilder().setType(Sensor.TYPE_LIGHT).build()
        sensors.addSensor(light)
        fun emit(lux: Float) {
            ui.runOnIdle {
                val event = SensorEventBuilder.newBuilder(light, floatArrayOf(lux)).build()
                sensors.sendSensorEventToListeners(event, light)
            }
        }
        click("All experiments")
        click("Measure light")
        ui.onNodeWithText("Save reading").assertIsNotEnabled()
        emit(100f)
        click("Save reading")
        click("Lower")
        click("Save in 3 seconds")
        click("Cancel timer")
        click("Save in 3 seconds")
        emit(15f)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3))
        ui.mainClock.advanceTimeBy(3200)
        ui.onNodeWithText("85.00 lux lower", substring = true).assertExists()
        click("Back")
        ui.runOnIdle { org.junit.Assert.assertTrue(sensors.listeners.isEmpty()) }
        click("Measure light")
        ui.onNodeWithText("85.00 lux lower", substring = true).assertExists()
        click("Undo last reading")
        click("Clear readings")
        ui.onNodeWithText("Clear").performClick()
        ui.onNodeWithText("Saved readings").assertDoesNotExist()
    }

    @Test fun angleWaitsForStableReadings() {
        val sensors = shadowOf(ui.activity.getSystemService(SensorManager::class.java))
        val gravity = SensorBuilder.newBuilder().setType(Sensor.TYPE_GRAVITY).build()
        sensors.addSensor(gravity)
        fun emit(y: Float, z: Float) {
            ui.runOnIdle {
                val event = SensorEventBuilder.newBuilder(gravity, floatArrayOf(0f, y, z)).build()
                sensors.sendSensorEventToListeners(event, gravity)
            }
        }
        click("All experiments")
        click("Measure an angle")
        emit(0f, 9.81f)
        repeat(4) { emit(9.81f, 0f) }
        ui.onNodeWithText("Save reading").assertIsNotEnabled()
        emit(9.81f, 0f)
        ui.onNodeWithText("90.00 degrees").assertExists()
        click("Save in 3 seconds")
        emit(0f, 0f)
        ui.mainClock.advanceTimeBy(3200)
        ui.onNodeWithText("Could not save.", substring = true).assertExists()
        ui.onNodeWithText("Saved readings").assertDoesNotExist()
    }

    @Test fun libraryAndPitchChallenge() {
        click("All experiments")
        click("Pitch lab")
        click("Higher frequency")
        ui.onNodeWithText("660 hertz").assertExists()
        click("Play a pair")
        click("Higher")
        ui.onNodeWithText("out of 1.", substring = true).assertExists()
        click("Next pair")
        ui.onNodeWithText("out of 1.", substring = true).assertDoesNotExist()
        click("Back")
        click("Measure light")
        ui.onNodeWithText("Read current value").assertExists()
        click("Back")
        click("Measure an angle")
        ui.onNodeWithText("Read current value").assertExists()
    }

    @Test fun readerNavigationAndClear() {
        val feedback = ui.runOnIdle { Feedback(ui.activity) }
        var cleared = false
        try {
            ui.runOnIdle {
                ui.activity.setContent {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        ReadingPanel(listOf("Science", "Reflection"), feedback) { cleared = true }
                    }
                }
            }
            ui.onNodeWithText("Previous line").assertIsNotEnabled()
            click("Next line")
            ui.onNodeWithText("Line 2 of 2. Reflection").assertExists()
            ui.onNodeWithText("Next line").assertIsNotEnabled()
            click("Previous line")
            ui.onNodeWithText("Line 1 of 2. Science").assertExists()
            click("Clear and scan again")
            ui.runOnIdle { org.junit.Assert.assertTrue(cleared) }
        } finally {
            ui.runOnIdle { feedback.close() }
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun narrowRainfallAndVoiceFallback() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        ui.activityRule.scenario.recreate()
        click("Explore a data table")
        click("Use example table")
        initializeWithoutVoice()
        click("Read table")
        ui.onNodeWithText("Offline English speech unavailable.", substring = true).performScrollTo().assertIsDisplayed()
        click("Start plotting")
        click("Adjust without keyboard")
        click("Step 1 · change to 10")
        repeat(4) { click("Add 10") }
        click("Step 10 · change to 100")
        click("Step 100 · change to 1000")
        click("Step 1000 · change to 1")
        repeat(5) { click("Add 1") }
        ui.onNodeWithText("Draft 45 millimetres").assertExists()
        click("Hide value controls")
        click("Save June")
        ui.onNodeWithText("Read this step").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Accessibility").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Plot July").performScrollTo().assertIsDisplayed()
        click("Home")
        click("Explore a data table")
        ui.onNodeWithText("Saved. Point 1 of 3. June, 45 millimetres.").performScrollTo().assertIsDisplayed()
    }

    @Test fun rainGraphUndoAndExplicitReveal() {
        click("Explore a data table")
        click("Use example table")
        click("Start plotting")
        fun type(value: String) = ui.onNode(hasSetTextAction()).performTextReplacement(value)
        type("2.5")
        ui.onNodeWithText("Save June").assertIsNotEnabled()
        for ((month, value) in listOf("June" to "45", "July" to "80", "August" to "65")) {
            if (month != "June") click("Plot $month")
            type(value)
            click("Save $month")
        }
        click("Review graph")
        click("Previous point")
        click("Edit value")
        val editorId = ui.onNode(hasSetTextAction()).fetchSemanticsNode().id
        type("8")
        click("Save July")
        org.junit.Assert.assertEquals(editorId, ui.onNode(hasSetTextAction()).fetchSemanticsNode().id)
        ui.onNodeWithText("Saved. Point 2 of 3. July, 8 millimetres.").assertExists()
        click("Review graph")
        click("Undo last save")
        ui.onNodeWithContentDescription("Point 2 of 3. July. 80 millimetres.").assertExists()
        ui.onNodeWithText("Restored July, 80 millimetres.").assertExists()
        click("Answer question")
        ui.onNodeWithText("Lock answer").assertIsNotEnabled()
        ui.onNode(hasText("July") and hasClickAction()).performScrollTo().performClick()
        ui.onNode(hasText("June") and hasClickAction()).performScrollTo().performClick()
        click("Lock answer")
        click("Home")
        click("Explore a data table")
        ui.onNodeWithText("has the highest", substring = true).assertDoesNotExist()
        ui.onNodeWithContentDescription("has the highest", substring = true).assertDoesNotExist()
        click("Reveal solution")
        ui.onNodeWithText("July has the highest", substring = true).assertExists()
        ui.onNodeWithText("You chose June.").assertExists()
        click("Clear lesson")
        ui.onNodeWithText("Clear").performClick()
        ui.onNodeWithText("Use example table").assertExists()
    }

    @Test fun cameraAccessIsOptional() {
        click("All experiments")
        for (lab in listOf("Motion tracker", "Read a lab sheet")) {
            click(lab)
            ui.onNodeWithText("Allow camera").assertExists()
            click("Back")
        }
        click("Pendulum lab")
        click("It takes longer")
        click("Back")
        click("Pendulum lab")
        ui.onNodeWithText("Start simulation").assertExists()
    }

    @Test fun practiceThroughChallenge() {
        click("All experiments")
        click("Pendulum lab")
        ui.onNodeWithText("Simulated motion").assertIsDisplayed()
        click("It takes longer")
        val readings = listOf("35" to "1.41", "50" to "2.01", "65" to "2.62")
        readings.forEachIndexed { i, (length, squared) ->
            click("Start simulation")
            if (i == 0) {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
                val control = ui.onNodeWithText("Pause simulation").fetchSemanticsNode().id
                click("Pause simulation")
                org.junit.Assert.assertEquals(control, ui.onNodeWithText("Resume practice").fetchSemanticsNode().id)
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

internal fun initializeWithoutVoice() {
    val engine = org.robolectric.shadows.ShadowTextToSpeech.getLastTextToSpeechInstance()
    shadowOf(engine).onInitListener.onInit(android.speech.tts.TextToSpeech.SUCCESS)
    shadowOf(Looper.getMainLooper()).idle()
}
