package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.SubmissionGate.Result.*

class RoundTwoTest {
    @Test fun submissionNeedsTwoSpecificConsecutiveReviewCommands() {
        val gate = SubmissionGate()
        assertEquals(OTHER, gate.consume("submit exam", null))
        assertEquals(OTHER, gate.consume("my answer is submit exam", "a"))
        for (word in listOf("yes", "cancel", "option one", "confirm")) {
            assertEquals(REQUEST, gate.consume("submit exam", "a"))
            assertEquals(CANCEL, gate.consume(word, "a"))
        }
        gate.consume("submit exam", "a")
        assertEquals(CANCEL, gate.consume("confirm submission", "b"))
        gate.consume("submit exam", "a")
        gate.reset()
        assertEquals(OTHER, gate.consume("confirm submission", "a"))
        assertEquals(REQUEST, gate.consume("परीक्षा जमा करें", "a"))
        assertEquals(ACCEPT, gate.consume("जमा करने की पुष्टि करें", "a"))
        assertEquals(OTHER, gate.consume("confirm submission", "a"))
    }

    @Test fun decimalsFractionsAndUnits() {
        assertEquals("minus 0 point 0 5 centimetres, 1 over 2 seconds, 45 degrees",
            spokenQuantities("-0.05 cm, 1/2 s, 45°", false))
        assertEquals("0 लक्स, 12 दशमलव 5 प्रतिशत, 440 हर्ट्ज़",
            spokenQuantities("0 lux, 12.5%, 440 Hz", true))
        assertEquals("2 cm/s", spokenQuantities("2 cm/s", false))
    }

    @Test fun commandAvailabilityFollowsTheForeground() {
        val host = VoiceActions()
        val dialog = VoiceActions(host.session)
        host.controls[0] = SpokenAction("Science challenge", "science.open", false) {}
        dialog.controls[0] = SpokenAction("Practice · pendulum mystery", "science.practice", false) {}
        assertNotNull(resolveVoice("विज्ञान चुनौती खोलें", host.snapshot()))
        host.dialog = dialog
        assertNull(resolveVoice("open science", host.snapshot()))
        assertEquals("science.practice", resolveVoice("start practice", host.snapshot())?.key)
        host.dialog = null
        assertNull(resolveVoice("start practice", host.snapshot()))
    }

    @Test fun restoredSheetRetainsOriginalAndDoesNotTransferCompletionToAnEdit() {
        val store = MemoryDraftStore()
        fun session() = SheetSession().also { it.store = store }
        val s = session()
        s.load(listOf("शीर्षक", "चरण १. दूरी मापें।", "२. समय लिखें।"), SheetOrigin.TYPED)
        assertTrue(s.confirm())
        assertEquals(2, s.steps.size)
        s.mark(0, true)
        s.note(0, "10 cm")
        s.mark(1, true)
        s.backToReview()
        s.correct(1, "१. ऊँचाई मापें।")
        val resumed = session()
        assertTrue(resumed.restore())
        assertTrue(resumed.confirm())
        assertTrue(resumed.original[1].contains("दूरी"))
        assertFalse(resumed.isDone(0))
        assertTrue(resumed.isDone(1))
        assertFalse(resumed.readSteps().contains("10 cm"))
    }

    @Test fun commandWordsAreOnlyDraftContentDuringDictation() {
        val q = org.plotback.lab.curriculum.Question("spoken-one", "activity", org.plotback.lab.curriculum.QType.SPOKEN,
            "Explain.", emptyList(), null, "Explanation.", listOf("Rubric."))
        val bank = org.plotback.lab.curriculum.Bank(emptyList(), listOf(q), emptyList(), org.plotback.lab.curriculum.Origin.FIXTURE)
        val clock = object : org.plotback.lab.domain.MonotonicClock { override fun elapsedMs() = 1L }
        val hub = ExamHub(clock)
        hub.useBank(bank)
        assertTrue(hub.begin())
        val a = hub.attempt!!
        a.promptFinished()
        val turn = a.startListening()!!
        val text = "submit exam confirm submission"
        a.onHeard(turn, a.currentId, text, .95f)
        assertNull(reviewId(hub))
        assertNull(a.result())
        assertEquals(text, a.answerText(0, true))
        a.confirm()
        a.review()
        assertNotNull(reviewId(hub))
        assertNull(a.result())
    }
}
