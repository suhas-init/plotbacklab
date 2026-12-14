package org.plotback.lab

import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.domain.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowTextToSpeech
import java.time.Duration
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecoveryTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val sensors get() = shadowOf(ui.activity.getSystemService(SensorManager::class.java))
    private fun click(label: String) {
        ui.onNode(hasText(label) and hasClickAction()).apply {
            if (!isDisplayed()) performScrollTo()
        }.assertIsDisplayed().assertIsEnabled().performClick()
    }
    private fun emit(sensor: Sensor, vararg sample: Float) = ui.runOnIdle {
        sensors.sendSensorEventToListeners(SensorEventBuilder.newBuilder(sensor, sample).build(), sensor)
    }

    @Test fun twoAnglesResumePausedAndExploreOriginalRecord() {
        val gravity = SensorBuilder.newBuilder().setType(Sensor.TYPE_GRAVITY).build()
        sensors.addSensor(gravity)
        click("All experiments")
        click("Measure an angle")
        repeat(5) { emit(gravity, 0f, 0f, 9.81f) }
        click("Save reading")
        click("Higher")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        repeat(5) { emit(gravity, 0f, 9.81f, 0f) }
        click("Save reading")
        click("Home")
        click("Continue angle lab · 2 readings")
        ui.onNodeWithText("Start measuring").assertExists()
        ui.runOnIdle { assertTrue(sensors.listeners.isEmpty()) }
        click("Explore readings")
        click("Previous point")
        ui.onNodeWithText("Previous point").assertIsNotEnabled()
        click("Large point view")
        click("Show all points")
        ui.runOnIdle {
            assertTrue(ui.activity.model.readback().contains("Reading 1. 0.00 degrees."))
            assertTrue(ui.activity.model.readback().contains("90.00 degrees lower than reading 2"))
        }
        click("Return to readings")
        ui.runOnIdle { assertTrue(sensors.listeners.isEmpty()) }
    }

    @Test fun unchangedLightSurvivesWithinSessionOnly() {
        val light = SensorBuilder.newBuilder().setType(Sensor.TYPE_LIGHT).build()
        sensors.addSensor(light)
        click("All experiments")
        click("Measure light")
        emit(light, 139f)
        click("Save reading")
        click("About the same")
        click("Save in 3 seconds")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(4))
        ui.mainClock.advanceTimeBy(4100)
        ui.onNodeWithText("No change at this precision", substring = true).assertExists()
        click("Save in 3 seconds")
        click("Accessibility")
        ui.mainClock.advanceTimeBy(4000)
        click("Done")
        ui.mainClock.advanceTimeBy(100)
        click("Start measuring")
        ui.onNodeWithText("Save reading").assertIsNotEnabled()
        ui.runOnIdle { assertEquals(2, ui.activity.model.light.values.size) }
    }

    private fun draft() {
        click("Explore a data table")
        click("Use example table")
        click("Start plotting")
        ui.onNode(hasSetTextAction()).performTextReplacement("45")
        click("Save June")
        click("Plot July")
        ui.onNode(hasSetTextAction()).performTextReplacement("81")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun draftAcrossRecreationDiscardDialogAndClear() {
        draft()
        click("Accessibility")
        ui.activityRule.scenario.recreate()
        ui.runOnIdle { ui.activity.window.decorView.requestFocusFromTouch() }
        ui.onRoot().performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Tab) }
        click("Done")
        ui.mainClock.advanceTimeBy(100)
        ui.onNodeWithText("Accessibility").assertIsFocused()
        ui.onNode(hasSetTextAction()).assertTextContains("81")
        click("Back")
        click("Keep work")
        ui.onNode(hasSetTextAction()).assertTextContains("81")
        click("Home")
        click("Continue rainfall · July, point 2 of 3")
        ui.onNode(hasSetTextAction()).assertTextContains("81")
        click("Clear lesson")
        click("Clear")
        click("Use example table")
        click("Start plotting")
        ui.onNode(hasSetTextAction()).assertTextContains("")
        ui.onNodeWithText("Save June").assertIsNotEnabled()
    }

    @Test fun privateAnswerSurvivesOtherTaskAndRecreation() {
        draft()
        click("Save July")
        click("Plot August")
        ui.onNode(hasSetTextAction()).performTextReplacement("65")
        click("Save August")
        click("Review graph")
        click("Answer question")
        click("June")
        fun checkSealed() {
            val hidden = Regex("has the highest|matches the table|Check your entry|correct answer|solution is", RegexOption.IGNORE_CASE)
            for (unmerged in listOf(true, false)) {
                ui.onAllNodes(SemanticsMatcher("unrevealed result") { node ->
                    val c = node.config
                    hidden.containsMatchIn(listOf(c.getOrNull(SemanticsProperties.Text),
                        c.getOrNull(SemanticsProperties.ContentDescription),
                        c.getOrNull(SemanticsProperties.StateDescription)).joinToString())
                }, useUnmergedTree = unmerged).assertCountEquals(0)
            }
            ui.runOnIdle { assertFalse(hidden.containsMatchIn(ui.activity.model.readback())) }
        }
        checkSealed()
        click("Lock answer")
        click("Home")
        click("All experiments")
        click("Pitch lab")
        click("Home")
        ui.activityRule.scenario.recreate()
        click("Explore a data table")
        checkSealed()
        ui.onNodeWithText("You chose June.").assertIsDisplayed()
        click("Reveal solution")
        ui.onNodeWithText("July was 80 mm in the table and 81 mm", substring = true).assertExists()
    }

    @Test fun offlineVoiceStopIgnoresLateCompletion() {
        ui.runOnIdle {
            val owner = Feedback(ui.activity)
            val voice = Voice("local", Locale.ENGLISH, Voice.QUALITY_NORMAL, Voice.LATENCY_NORMAL, false, emptySet())
            ShadowTextToSpeech.addVoice(voice)
            val tts = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
            tts.onInitListener.onInit(TextToSpeech.SUCCESS)
            shadowOf(Looper.getMainLooper()).idle()
            try {
                assertEquals(VoiceState.AVAILABLE, owner.voice)
                owner.read("Reading one. ".repeat(550))
                assertTrue(owner.playing)
                owner.stop()
                tts.utteranceProgressListener.onDone("1-1")
                shadowOf(Looper.getMainLooper()).idle()
                assertEquals(1, tts.spokenTextList.size)
                assertFalse(owner.playing)
                owner.playTones(listOf(440.0), true)
                owner.playTones(listOf(550.0, 660.0), true)
                owner.stop()
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3))
                assertFalse(owner.playing)
                assertNull(owner.cursor)
            } finally { owner.close() }
        }
    }
@Test fun reviewedScanCannotSilentlyReplaceWork() {
        draft()
        click("Scan a table")
        ui.onNodeWithText("Allow camera").assertExists()
        ui.runOnIdle { ui.activity.model.camera.captureFixture() }
        ui.onNodeWithText("Use this table").assertDoesNotExist()
        ui.runOnIdle { ui.activity.model.camera.captureFixture() }
        click("Show recognized lines")
        ui.onAllNodesWithText("June 90 mm").assertCountEquals(2)
        click("Use this table")
        click("Keep work")
        click("Return to my lesson")
        ui.onNode(hasSetTextAction()).assertTextContains("81")
        click("Scan a table")
        ui.runOnIdle { repeat(2) { ui.activity.model.camera.captureFixture() } }
        click("Use this table")
        click("Replace lesson")
        ui.onNodeWithText("Teacher table · scanned and confirmed").assertIsDisplayed()
        click("Start plotting")
        ui.onNodeWithText("Source · June, 90 mm").assertExists()
        ui.onNode(hasSetTextAction()).assertTextContains("")
        ui.runOnIdle {
            val model = ui.activity.model
            assertTrue(model.rain.revisions.isEmpty())
            assertTrue(model.camera.lines.isEmpty())
            assertNull(model.camera.confirmedView)
            assertTrue(model.readback().contains("90 millimetres"))
        }
    }

    @Test fun readerOffersDataLabOnlyForASupportedPage() {
        click("Read a lab sheet")
        ui.runOnIdle { ui.activity.model.camera.captureFixture(teacherPage("Science", "Measure the light.")) }
        ui.onNodeWithText("Use in Data Lab").assertDoesNotExist()
        click("Next line")
        ui.runOnIdle { assertEquals("Line 2 of 2. Measure the light.", ui.activity.model.readback()) }
        click("Clear and scan again")
        ui.runOnIdle { ui.activity.model.camera.captureFixture() }
        click("Use in Data Lab")
        ui.onNodeWithText("Use this table").assertDoesNotExist()
        ui.runOnIdle { ui.activity.model.camera.captureFixture() }
        click("Use this table")
        ui.onNodeWithText("Teacher table · scanned and confirmed").assertExists()
    }
@Test fun passiveVisitDoesNotHideADraftAndKeyboardErrorsStayEditable() {
        draft()
        click("Home")
        click("Read a lab sheet")
        click("Home")
        click("Continue rainfall · July, point 2 of 3")
        val field = ui.onNode(hasSetTextAction())
        for (bad in listOf("99999", "1e3", "1.2")) {
            field.performTextReplacement(bad)
            field.assertTextContains(bad)
            ui.onNodeWithText("Use one to four digits, 0 to 9999.").assertExists()
            ui.onNodeWithText("Save July").assertIsNotEnabled()
        }
        field.performTextClearance()
        click("Adjust without keyboard")
        click("Set zero")
        click("Save July")
        ui.runOnIdle { assertEquals(listOf(45, 0), ui.activity.model.rain.points) }
    }

    @Test fun quietModeAndSettingsDoNotRestartInterruptedPractice() {
        click("Pendulum lab")
        click("I’m unsure")
        click("Start simulation")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(4))
        click("Accessibility")
        click("Quiet mode")
        ui.onNodeWithText("Test tones").assertIsNotEnabled()
        click("Done")
        click("Home")
        click("Continue pendulum · measure")
        ui.onNodeWithText("Resume practice").assertIsEnabled()
        ui.runOnIdle {
            val model = ui.activity.model
            assertTrue(model.quiet)
            assertTrue(model.lesson.run.periods.isNotEmpty())
            assertFalse(model.camera.active || model.tilt.active || model.light.active)
        }
    }

    @Test fun screenReaderPracticeAndConfirmedSessionClearPreservePreferences() {
        draft()
        click("Accessibility")
        ui.runOnIdle { ui.activity.model.quiet = true }
        click("Test TalkBack controls")
        click("Next test point")
        ui.onNodeWithText("Test point 2. July, 80 millimetres.").assertExists()
        click("Clear all session data")
        click("Keep work")
        ui.runOnIdle { assertTrue(ui.activity.model.dataStarted) }
        click("Clear all session data")
        click("Clear session data")
        ui.onNodeWithText("Session data cleared. Accessibility settings kept.").assertExists()
        ui.runOnIdle {
            val model = ui.activity.model
            assertFalse(model.dataStarted)
            assertTrue(model.rain.points.isEmpty())
            assertTrue(model.rainDraft.text.isEmpty())
            assertTrue(model.quiet)
            assertNull(model.lastTask)
            assertEquals(LabPage.HOME, model.page)
        }
    }
}
