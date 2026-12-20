package org.plotback.lab

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assume.assumeTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders real frames with Robolectric's native graphics so layout can be inspected by eye.
 * Runs only when PLOTBACK_SCREENSHOTS names an output folder; otherwise it is skipped.
 * These are renderings of the app on a simulated 390x844 phone, not photographs of a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotProbe {
    @After fun resetSpokenLanguage() { org.plotback.lab.domain.Spoken.hindi = false }
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private val out = System.getenv("PLOTBACK_SCREENSHOTS")

    private fun shot(name: String) {
        ui.waitForIdle()
        lateinit var bitmap: android.graphics.Bitmap
        ui.runOnUiThread {
            val view = ui.activity.window.decorView
            bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
        }
        File(out!!).mkdirs()
        File(out, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun capture() {
        assumeTrue(out != null)
        ui.runOnUiThread { model.highContrast = false }
        ui.waitForIdle()
        shot("home-light")
        ui.runOnUiThread { model.highContrast = true }; shot("contrast")
        ui.runOnUiThread { model.highContrast = false }
        ui.onNodeWithText("Voice help").performClick(); shot("voice")
        ui.onNodeWithText("Voice help").performClick()
        ui.runOnUiThread { model.navigate(LabPage.DUO) }; shot("duo")
        ui.runOnUiThread { model.navigate(LabPage.READER) }; shot("reader")
        ui.runOnUiThread { model.navigate(LabPage.HOME) }
        ui.runOnUiThread { model.appearance = Appearance.NIGHT }; shot("home-night")
        ui.runOnUiThread { model.navigate(LabPage.EXAM) }; shot("exam-intro-night")
        ui.onNodeWithText("Begin practice").performScrollTo().performClick(); shot("exam-question-night")
        ui.runOnUiThread { model.settings = true }; shot("settings-night")
        ui.runOnUiThread { model.settings = false; model.navigate(LabPage.DATA) }; shot("data-night")
        ui.runOnUiThread { model.navigate(LabPage.LIGHT) }; shot("light-night")
        ui.runOnUiThread { model.exam.discard(); model.appearance = Appearance.PAPER; model.navigate(LabPage.SHEET) }; shot("sheet-source-light")
        ui.onNodeWithText("Try the example sheet").performScrollTo().performClick(); shot("sheet-review-light")
        ui.onNodeWithText("I checked the text. Make my checklist").performScrollTo().performClick(); shot("sheet-checklist-light")
        ui.runOnUiThread { model.appearance = Appearance.PAPER; model.navigate(LabPage.ACTIVITIES) }; shot("activities-light")
        ui.runOnUiThread { model.activity = "pendulum-count" }; shot("activity-sheet-light")
        ui.runOnUiThread { model.language = AppLanguage.HINDI; model.textScale = TextScale.EXTRA }
        ui.activityRule.scenario.onActivity { it.getSharedPreferences(AppLanguage.PREFS, 0).edit().putString(AppLanguage.KEY, "hi").commit() }
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        ui.runOnUiThread { model.exam.discard(); model.navigate(LabPage.HOME) }; shot("home-hindi-large")
        ui.runOnUiThread { model.textScale = TextScale.STANDARD }; shot("hindi")
        ui.runOnUiThread { model.textScale = TextScale.EXTRA; model.navigate(LabPage.EXAM) }
        shot("exam-hindi-large")
        ui.onNodeWithText("अभ्यास शुरू करें").performScrollTo().performClick(); shot("exam-question-hindi-large")
        ui.runOnUiThread { model.navigate(LabPage.SHEET) }; shot("sheet-checklist-hindi-large")
        ui.runOnUiThread { model.exam.discard(); model.textScale = TextScale.STANDARD; model.navigate(LabPage.FAULTY) }; shot("faulty-hindi")
        ui.onNodeWithText("दिए गए मापों से अभ्यास करें").performScrollTo().performClick(); shot("faulty-case-hindi")
        ui.activityRule.scenario.onActivity { it.getSharedPreferences(AppLanguage.PREFS, 0).edit().remove(AppLanguage.KEY).commit() }
    }
}
