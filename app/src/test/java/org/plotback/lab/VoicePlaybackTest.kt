package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test

class VoicePlaybackTest {
    private class FakeSpeech(val onStart: () -> Unit) : LabAudio {
        override val voice = VoiceState.AVAILABLE
        override val error: String? = null
        override val cursor: Int? = null
        override var playing = false
        override val touchExploration = false
        override var quiet = false
        override var slow = false
        override var slowTones = false
        private var done: (() -> Unit)? = null
        override fun read(message: String) { onStart(); playing = true }
        override fun readThen(message: String, done: () -> Unit) { read(message); this.done = done }
        override fun stop() { playing = false; done = null }
        override fun playTones(frequencies: List<Double>, highlight: Boolean) { onStart(); playing = true }
        fun finish() { val callback = done; stop(); callback?.invoke() }
    }

    @Test fun fakeSpeechAndRecognitionCannotMoveTwice() {
        val mic = FakeRecognizer()
        val turns = CommandTurns(mic) { 10L }
        val actions = VoiceActions()
        actions.cancelTurn = turns::cancel
        val speech = FakeSpeech { actions.cancelTurn?.invoke() }
        val navigation = mutableListOf<String>()
        actions.controls[1] = SpokenAction("Pitch lab", "Pitch lab", false) { navigation += "pitch" }
        fun listen() = turns.begin { raw -> raw?.let { resolveVoice(it, actions.snapshot())?.run?.invoke() } }
        listen()
        val late = mic.onResult!!
        speech.readThen("Open pitch", ::listen)
        late("open pitch",1f)
        assertTrue(navigation.isEmpty())
        speech.finish()
        val accepted = mic.onResult!!
        accepted("open pitch", 1f)
        accepted("open pitch", 1f)
        assertEquals(listOf("pitch"),navigation)
        actions.session.active = true
        actions.interrupt()
        assertFalse(actions.session.active)
        assertNull(mic.onResult)
    }
}
