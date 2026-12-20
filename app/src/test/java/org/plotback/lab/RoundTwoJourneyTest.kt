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
class RoundTwoJourneyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun scienceAndStudioOwnOnlyTheirActiveActions() {
        val host = ui.activity.voiceActions
        fun say(text: String) {
            ui.runOnIdle {
                val controls = host.snapshot()
                requireNotNull(resolveVoice(text, controls)) { "$text in ${controls.map { it.key }}" }.run()
            }
            ui.waitForIdle()
        }
        say("open science")
        ui.runOnIdle { assertNull(resolveVoice("open examination", host.snapshot())) }
        say("start practice")
        say("next")
        say("Back to investigations")
        say("Close challenge")
        say("open virtual")
        ui.runOnIdle { assertNull(resolveVoice("open science", host.snapshot())) }
        say("open circuit")
        say("Free build")
        ui.runOnIdle { assertNull(resolveVoice("open exam", host.snapshot())) }
    }
}
