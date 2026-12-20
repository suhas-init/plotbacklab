package org.plotback.lab

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VoiceJourneyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    @Test fun pitchRouteAndNoSubmissionControl() {
        val controls = ui.activity.voiceActions
        val model = ui.activity.model
        val fake = FakeRecognizer()
        val turns = CommandTurns(fake) { 0 }
        fun say(q: String) {
            ui.runOnIdle {
                turns.begin {
                    val actions = controls.snapshot()
                    requireNotNull(resolveVoice(it!!, actions)) { "$q, ${actions.map { a -> a.key }}" }.run()
                }
                fake.onResult!!(q, 1f)
            }
        }
        say("open experiments")
        say("पिच खोलें")
        say("start practice")
        say("higher")
        say("review")
        assertEquals(1, model.pitch.total)
        assertNotNull(model.pitch.response)
        say("Home")
        say("open exam")
        say("start practice")
        say("review")
        ui.runOnIdle {
            assertEquals(org.plotback.lab.examcorner.Stage.REVIEW, model.exam.stage)
            assertFalse(controls.snapshot().any { "Submit" in it.label })
        }
    }
}
