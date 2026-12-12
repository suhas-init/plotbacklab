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
        click("Experiments")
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
        click("All labs")
        click("Home")
        click("Data Lab")
        capture("table")
        click("Start plotting")
        capture("june")
        type("45")
        click("Save point")
        capture("june45")
        click("Plot July")
        type("80")
        click("Save point")
        capture("july80")
        click("Plot August")
        type("65")
        click("Save point")
        capture("aug65")
        click("Review graph")
        see("Play graph tones")
        capture("graph")
        click("Play graph tones")
        val points = listOf(45, 80, 65).mapIndexed { i, v -> org.plotback.lab.domain.Point(i.toDouble(), v.toDouble()) }
        val samples = toneSamples(graphFrequencies(points))
        val data = java.nio.ByteBuffer.allocate(samples.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        samples.forEach { data.putShort(it) }
        java.io.File(frames, "graph.pcm").writeBytes(data.array())
        ui.onNodeWithContentDescription("Edit Point 2 of 3. July, 80 millimetres.").performScrollTo().performClick()
        type("8")
        click("Save changes")
        capture("edit")
        click("Review graph")
        see("Play graph tones")
        capture("badgraph")
        click("Undo last save")
        see("Play graph tones")
        capture("undo")
        click("Answer question")
        capture("question")
        click("July")
        see("Lock answer")
        capture("choice")
        click("Lock answer")
        capture("locked")
        click("Reveal solution")
        capture("result")
    }
}
