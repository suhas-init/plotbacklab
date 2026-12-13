package org.plotback.lab

import android.graphics.Bitmap
import android.graphics.Canvas
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.domain.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder
import java.io.File

/** Opt-in, synthetic measurements and OCR fixtures. These images are for layout review only. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReviewScreens {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val folder = File(requireNotNull(System.getProperty("demoFrames"))).apply { mkdirs() }

    private fun shot(name: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        val nodes = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
        ui.runOnIdle {
            nodes.forEach { it.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) }
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        check(layouts.isNotEmpty())
        // Fractional glyph widths can exceed the rounded integer layout by a pixel.
        for (t in layouts) {
            val fits = (0 until t.lineCount).all { i ->
                !t.isLineEllipsized(i) && t.getLineRight(i) - t.getLineLeft(i) <= t.size.width + 1f &&
                    t.getLineLeft(i) >= -1f && t.getLineBottom(i) <= t.size.height + 1f
            }
            check(fits && t.getLineEnd(t.lineCount - 1) == t.layoutInput.text.length) {
                "$name clipped ${t.layoutInput.text} ${t.size} ${t.getLineRight(0)} ${t.getLineBottom(0)}"
            }
        }
    }

    private fun change(action: LabModel.() -> Unit) = ui.runOnIdle { ui.activity.model.action() }
    private fun see(text: String) = ui.onNodeWithText(text).apply {
        if (!isDisplayed()) performScrollTo()
        assertIsDisplayed()
    }
    private fun click(text: String) = see(text).performClick()
    private fun graph() = change {
        navigate(LabPage.DATA)
        startData(RainSource.example)
        rain = rain.copy(stage = RainStage.PLOT).save(45).copy(selected = 1).save(80)
            .copy(selected = 2).save(65).copy(selected = 1, stage = RainStage.GRAPH)
    }

    @Test fun surfaces() {
        change { appearance = Appearance.PAPER }
        shot("paper-home")
        click("All experiments")
        shot("catalogue")
        click("Measure light")
        shot("missing")
        click("Home")
        val sensors = shadowOf(ui.activity.getSystemService(SensorManager::class.java))
        val light = SensorBuilder.newBuilder().setType(Sensor.TYPE_LIGHT).build()
        sensors.addSensor(light)
        click("All experiments")
        click("Measure light")
        change {
            sensors.sendSensorEventToListeners(SensorEventBuilder.newBuilder(light, floatArrayOf(38f)).build(), light)
            check(this.light.save(120.0, 0))
            this.light.prediction = "Lower"
            check(this.light.save(38.0, 500))
        }
        shot("light")
        click("Explore readings")
        shot("light-list")
        click("Home")
        shot("resume")
        click("Read a lab sheet")
        change { camera.denied = true }
        shot("denied")
        click("Home")
        initializeWithoutVoice()
        click("Accessibility")
        shot("settings")
        see("Test voice")
        shot("voice")
        click("Done")
        graph()
        for ((look, high) in listOf(Appearance.PAPER to false, Appearance.NIGHT to false, Appearance.NIGHT to true)) {
            change { appearance = look; highContrast = high }
            shot("graph-$look-$high")
        }
        click("Large point view")
        shot("large")
        click("Edit value")
        shot("editor")
        click("Adjust without keyboard")
        shot("buttons")
    }

    private fun small(name: String) {
        shot("$name-home")
        graph()
        shot("$name-graph")
        see("Play graph")
        shot("$name-controls")
        click("Edit value")
        ui.onNode(hasSetTextAction()).performTextReplacement("9999")
        see("Save July")
        shot("$name-entry")
        click("Adjust without keyboard")
        see("Set zero")
        shot("$name-adjust")
        click("Save July")
        click("Review graph")
        see("Undo last save").performClick()
        see("Restored July, 80 millimetres.")
        shot("$name-undo")
        click("Answer question")
        see("Tie for highest")
        shot("$name-choices")
    }

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun narrow() = small("small")

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun enlarged() {
        RuntimeEnvironment.setFontScale(2f)
        ui.activityRule.scenario.recreate()
        small("zoom")
    }

    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi")
    fun landscape() = small("wide")

    @Test @Config(qualifiers = "w350dp-h720dp-xxhdpi")
    fun dense() = small("dense")

    @Test fun tableWorkflow() {
        click("Explore a data table")
        shot("source")
        click("Scan a table")
        shot("framing")
        change { camera.captureFixture() }
        shot("reposition")
        change { camera.captureFixture(teacherPage("June 9 mm", "July 45 mm", "August 65 mm")) }
        shot("disagreement")
        change { camera.captureFixture() }
        shot("table-review")
        click("Show recognized lines")
        see("Read view 2")
        shot("raw-review")
        click("Use this table")
        shot("teacher-table")
    }

    @Test fun shortenedViewport() {
        graph()
        click("Edit value")
        val audio = ui.runOnIdle { Feedback(ui.activity) }
        try {
            ui.runOnIdle {
                val activity = ui.activity
                activity.setContent { Box(Modifier.height(360.dp)) { Lab(activity.model, audio) } }
            }
            ui.onNode(hasSetTextAction()).performScrollTo().performClick().performTextReplacement("8")
            see("Save July")
            shot("short")
        } finally {
            ui.runOnIdle { audio.close() }
        }
    }

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun practiceAndAccessAtLargeText() {
        RuntimeEnvironment.setFontScale(2f)
        ui.activityRule.scenario.recreate()
        click("All experiments")
        click("Motion tracker")
        click("Camera practice")
        change {
            camera.start()
            camera.recordMotion(camera.session, Tracking(periods = listOf(1.4), running = true))
            camera.suspendCapture()
        }
        see("1 of 10 full swings kept.")
        shot("practice-continued")
        click("Start practice from zero")
        see("Keep work")
        shot("practice-reset")
        click("Keep work")
        click("Accessibility")
        click("Test TalkBack controls")
        click("Next test point")
        see("Test point 2. July, 80 millimetres.")
        shot("talkback-controls")
    }
}
