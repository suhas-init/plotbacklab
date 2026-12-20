package org.plotback.lab.virtualstem

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.Appearance
import org.plotback.lab.MainActivity
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun click(label: String) =
        ui.onNodeWithText(label).apply { if (!isDisplayed()) performScrollTo() }.performClick()

    private fun type(value: String) =
        ui.onNode(hasSetTextAction()).performScrollTo().performTextReplacement(value)

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h800dp-xhdpi", fontScale = 2f)
    fun extraLargeWave() {
        click("Virtual STEM")
        click("Virtual practicals")
        click("Wave lab")
        type("Twice the frequency halves wavelength")
        click("Lock prediction and explore")
        ui.onNodeWithText("0.75 m").performScrollTo().assertIsDisplayed()
        click("Increase · Amplitude in millimetres")
        ui.onNodeWithText("0.75 m").performScrollTo().assertIsDisplayed()
        frame("wave-200")
        click("Increase · Frequency in hertz")
        ui.onNodeWithText("0.66666667 m").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun compareBuoyancyAndKeepObservation() {
        click("Virtual STEM")
        click("Virtual practicals")
        click("Density and buoyancy")
        type("The wooden block floats")
        click("Lock prediction and explore")
        ui.onNodeWithText("Floats").assertExists()
        click("Record this result")
        click("Stone")
        ui.onNodeWithText("Sinks").performScrollTo()
        frame("density")
        ui.onNodeWithText("The setup changed.", substring = true).assertExists()
        click("Wood block")
        ui.onNodeWithText("Floats").assertExists()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h640dp-xhdpi")
    fun narrowHindiAndRecreation() {
        ui.runOnIdle { ui.activity.model.textScale = org.plotback.lab.TextScale.EXTRA }
        click("Virtual STEM")
        click("Explore a diagram")
        click("Plant cell")
        click("Next region")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText(
                "1. Cell wall, left, upper. Cellulose provides support outside the membrane."
            )
            .assertExists()
        ui.runOnIdle { ui.activity.switchLanguage(org.plotback.lab.AppLanguage.HINDI) }
        ui.waitForIdle()
        ui.onNodeWithText("पादप कोशिका").assertExists()
        ui.onNodeWithText("अगला भाग").performScrollTo().assertHasClickAction().performClick()
        ui.onNodeWithText("2. कोशिका झिल्ली, बाएँ, ऊपर.", substring = true).assertExists()
        frame("narrow-hi")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w720dp-h360dp-land-xhdpi")
    fun landscapeConnectAndUndo() {
        click("Virtual STEM")
        click("Build a circuit")
        click("Complete the loop")
        type("0.03")
        click("Lock prediction and explore")
        click("Connect from Battery 1 · negative, zero volts")
        ui.onNode(hasText("Resistor 2 ·", substring = true) and isSelectable())
            .performScrollTo()
            .performClick()
        click("Connect to Resistor 2 · second")
        ui.onNodeWithText("0.03 A").performScrollTo()
        frame("landscape")
        click("Undo")
        ui.onNodeWithText("0 A").assertExists()
        click("Redo")
        ui.onNodeWithText("0.03 A").assertExists()
    }

    @Test
    fun teacherJourney() {
        click("Virtual STEM")
        click("Teacher lessons")
        click("Create or resume a lesson")
        fun input(index: Int, text: String) {
            ui.onAllNodes(hasSetTextAction())[index].performScrollTo().performTextReplacement(text)
        }
        input(0, "Balance puzzle")
        input(1, "Make equal moments with unequal masses.")
        input(2, "Adjust the right lever arm and compare.")
        input(3, "Why did the beam tilt?")
        click("Preview lesson")
        frame("teacher")
        click("Save new lesson")
        click("Start lesson · Balance puzzle")
        ui.onNodeWithText("Adjust the right lever arm and compare.").assertExists()
        input(0, "The longer arm wins.")
        click("Lock prediction and explore")
        ui.onNodeWithText("Balanced").assertExists()
        input(0, "Both moments are equal.")
        click("Save lesson response")
        click("Studio")
        click("Saved work")
        ui.onNode(hasText("Balance puzzle ·", substring = true) and hasClickAction())
            .performScrollTo()
            .performClick()
        ui.onNodeWithText("Saved response · Both moments are equal.").assertExists()
    }

    private fun frame(name: String) {
        val folder = System.getProperty("demoFrames") ?: System.getenv("PLOTBACK_SCREENSHOTS") ?: return
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap =
                android.graphics.Bitmap.createBitmap(
                    view.width,
                    view.height,
                    android.graphics.Bitmap.Config.ARGB_8888,
                )
            view.draw(android.graphics.Canvas(bitmap))
            File(folder, "vstem-$name.png").outputStream().use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            bitmap.recycle()
        }
    }

    @Test
    fun mapNavigation() {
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

    @Test
    fun mathTree() {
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

    @Test
    fun balance() {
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

    @Test
    fun cuesRespectTextMode() {
        click("Virtual STEM")
        click("Sound and touch")
        click("Text only • app sounds off")
        ui.onNodeWithText("Left to right").assertIsNotEnabled()
        click("Studio")
        click("Sound and touch")
        ui.onNodeWithText("Text only • app sounds off").assertIsSelected()
    }

    @Test
    fun switchAndReopen() {
        ui.runOnIdle {
            ui.activity.model.appearance = Appearance.NIGHT
            ui.activity.model.highContrast = false
        }
        click("Virtual STEM")
        frame("studio")
        click("Build a circuit")
        click("Predict the current")
        type("0.03 A because 6 / 200")
        click("Lock prediction and explore")
        ui.onNodeWithText("0 A").assertExists()
        ui.onNode(hasText("Switch 3 · Open", substring = true) and hasClickAction())
            .performScrollTo()
            .performClick()
        click("Close switch")
        ui.onNodeWithText("0.03 A").performScrollTo()
        frame("circuit")
        click("Record this result")
        type("I saw a loop")
        click("Review explanation")
        click("Open switch")
        click("Studio")
        click("Saved work")
        ui.onNode(hasText("Predict the current ·", substring = true) and hasClickAction())
            .performScrollTo()
            .performClick()
        ui.onNodeWithText("0.03 A").assertExists()
        ui.onNodeWithText("Completed · I saw a loop").assertExists()
    }
}
