package org.plotback.lab.virtualstem

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.MainActivity
import org.plotback.lab.Appearance
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35], qualifiers="w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun click(label: String) = ui.onNodeWithText(label).apply { if (!isDisplayed()) performScrollTo() }.performClick()
    private fun type(value: String) = ui.onNode(hasSetTextAction()).performScrollTo().performTextReplacement(value)
    @Test fun teacherJourney() {
        click("Virtual STEM")
        click("Teacher lessons")
        click("Create or resume a lesson")
        fun input(index:Int, text:String) {
            ui.onAllNodes(hasSetTextAction())[index].performScrollTo().performTextReplacement(text)
        }
        input(0,"Balance puzzle")
        input(1,"Make equal moments with unequal masses.")
        input(2,"Adjust the right lever arm and compare.")
        input(3,"Why did the beam tilt?")
        click("Preview lesson")
        frame("teacher")
        click("Save new lesson")
        click("Start lesson · Balance puzzle")
        ui.onNodeWithText("Adjust the right lever arm and compare.").assertExists()
        input(0,"The longer arm wins.")
        click("Lock prediction and explore")
        ui.onNodeWithText("Balanced").assertExists()
        input(0,"Both moments are equal.")
        click("Save lesson response")
        click("Studio")
        click("Saved work")
        ui.onNode(hasText("Balance puzzle ·",substring=true) and hasClickAction()).performScrollTo().performClick()
        ui.onNodeWithText("Saved response · Both moments are equal.").assertExists()
    }
    private fun frame(name: String) {
        val folder = System.getProperty("demoFrames") ?: return
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            File(folder,"vstem-$name.png").outputStream().use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)
            }
            bitmap.recycle()
        }
    }
    @Test fun mapNavigation() {
        click("Virtual STEM")
        click("Explore a diagram")
        click("Directional map")
        click("Next region")
        click("Right")
        click("Up")
        ui.onNodeWithText("3. Library, centre, upper. The northern stop.").performScrollTo()
        frame("map")
        click("Overview")
        click("Follow process · 1 / 3")
        ui.onNodeWithText("1. School, left, lower. Start at the western end.").assertExists()
    }
    @Test fun mathTree() {
        click("Virtual STEM")
        click("Mathematics workspace")
        click("Expression explorer")
        click("Numerator")
        click("Exit part")
        click("Denominator")
        frame("math")
        type("2/0")
        ui.onNodeWithText("Cannot divide by zero. Change the denominator.").assertExists()
        click("Undo")
        ui.onNodeWithText("Denominator").assertExists()
    }
    @Test fun balance() {
        click("Virtual STEM")
        click("Virtual practicals")
        click("Lever and balance")
        type("Equal moments")
        click("Lock prediction and explore")
        ui.onNodeWithText("Balanced").assertExists()
        click("Increase · Left mass in kg")
        ui.onNodeWithText("Left side down").performScrollTo()
        frame("lever")
    }
    @Test fun cuesRespectTextMode() {
        click("Virtual STEM")
        click("Sound and touch")
        click("Text only • app sounds off")
        ui.onNodeWithText("Left to right").assertIsNotEnabled()
        click("Studio")
        click("Sound and touch")
        ui.onNodeWithText("Text only • app sounds off").assertIsSelected()
    }
    @Test fun switchAndReopen() {
        ui.runOnIdle { ui.activity.model.appearance=Appearance.NIGHT; ui.activity.model.highContrast=false }
        click("Virtual STEM")
        frame("studio")
        click("Build a circuit")
        click("Predict the current")
        type("0.03 A because 6 / 200")
        click("Lock prediction and explore")
        ui.onNodeWithText("0 A").assertExists()
        ui.onNode(hasText("Switch 3 · Open",substring=true) and hasClickAction()).performScrollTo().performClick()
        click("Close switch")
        ui.onNodeWithText("0.03 A").performScrollTo()
        frame("circuit")
        click("Record this result")
        type("I saw a loop")
        click("Review explanation")
        click("Open switch")
        click("Studio")
        click("Saved work")
        ui.onNode(hasText("Predict the current ·",substring=true) and hasClickAction()).performScrollTo().performClick()
        ui.onNodeWithText("0.03 A").assertExists()
        ui.onNodeWithText("Completed · I saw a loop").assertExists()
    }
}
