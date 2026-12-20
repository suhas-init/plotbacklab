package org.plotback.lab

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScienceCommandJourneyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    // Exercise the actual enabled actions, including the additional confirmation
    // turn policy. This checks dispatch, not a microphone or acoustic recognition.
    @Test fun practiceThroughTeacherReplay() {
        val host = ui.activity.voiceActions
        fun command(text: String, consequential: Boolean = false) {
            ui.runOnIdle {
                val controls = host.snapshot()
                val action = requireNotNull(resolveVoice(text, controls)) {
                    "$text in ${controls.map { it.key }}"
                }
                assertEquals(text, consequential, action.needsConfirmation(host.dialog?.science == true))
                action.run()
            }
            ui.waitForIdle()
        }
        fun choose(number: String) = command("option $number", true)
        fun commit() = command("next", true)

        command("start practice")
        command("next")
        choose("one")
        commit()
        command("read graph")
        command("next point")
        command("previous point")
        choose("three")
        commit()
        command("read evidence")
        choose("one")
        commit()
        command("read evidence")
        choose("three")
        choose("four")
        commit()
        ui.onNodeWithText("A3 stays on record", substring = true).assertExists()
        choose("one")
        commit()
        command("compare readings")
        command("next")
        choose("one")
        choose("four")
        commit()
        command("read evidence")
        choose("one")
        command("save investigation", true)
        command("read section")
        ui.onNodeWithText("Teacher replay").assertExists()
        ui.onNodeWithText("Export selected (0)").assertIsNotEnabled()
    }
}
