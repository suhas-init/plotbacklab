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
class RenderTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val frames = java.io.File(requireNotNull(System.getProperty("demoFrames")))

    private fun capture(name: String) {
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            java.io.File(frames, "$name.png").outputStream().use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            bitmap.recycle()
        }
    }
    private fun see(label: String) = ui.onNodeWithText(label).apply {
        if (!isDisplayed()) performScrollTo()
    }
    private fun click(label:String) = see(label).performClick()
    private fun type(value:String) = ui.onNode(hasSetTextAction()).performTextReplacement(value)
    @Test fun demo(){
        capture("home")
        click("All experiments")
        capture("science")
        click("Pendulum lab")
        capture("intro")
        click("It takes longer")
        capture("start")
        click("Start simulation")
        repeat(50) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(70))
            capture("swing$it")
        }
        click("Pause simulation")
        ui.onNodeWithText("3 of 10 swings").assertExists()
        capture("pause")
        click("Resume practice")
        for (i in 0..149) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(70))
            capture("resume$i")
            if (ui.onAllNodesWithText("Plot a point").fetchSemanticsNodes().isNotEmpty()) break
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(12))
        capture("finish")
        click("Plot a point")
        capture("plot")
        click("Home")
        click("Explore a data table")
        click("Use example table")
        capture("table")
        click("Start plotting")
        capture("june")
        type("45")
        click("Save June")
        capture("june45")
        click("Plot July")
        type("80")
        click("Save July")
        capture("july80")
        click("Plot August")
        type("65")
        click("Save August")
        capture("aug65")
        click("Review graph")
        click("Previous point")
        fun graph(name: String) {
            see("Play graph")
            capture(name)
            val samples = toneSamples(ui.runOnIdle { ui.activity.model.rain.series().frequencies })
            val buffer = java.nio.ByteBuffer.allocate(samples.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            samples.forEach { buffer.putShort(it) }
            java.io.File(frames, "$name.pcm").writeBytes(buffer.array())
        }
        graph("graph")
        click("Edit value")
        type("8")
        click("Save July")
        capture("edit")
        click("Review graph")
        graph("badgraph")
        click("Large point view")
        capture("compare")
        click("Large point view")
        click("Undo last save")
        graph("undo")
        val original = java.io.File(frames, "graph.pcm").readBytes()
        val changed = java.io.File(frames, "badgraph.pcm").readBytes()
        check(original.contentEquals(java.io.File(frames, "undo.pcm").readBytes()))
        val stride = original.size / 3
        for (index in 0..2) {
            val range = index * stride until (index + 1) * stride
            check(original.sliceArray(range).contentEquals(changed.sliceArray(range)) == (index != 1))
        }
        click("Answer question")
        capture("question")
        ui.onNode(hasText("July") and hasClickAction()).performScrollTo().performClick()
        see("Lock answer")
        capture("choice")
        click("Lock answer")
        capture("locked")
        click("Reveal solution")
        capture("result")
    }
}
