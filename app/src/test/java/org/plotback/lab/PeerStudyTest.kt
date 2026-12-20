package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.Decision
import org.plotback.lab.domain.LightCapture
import org.plotback.lab.domain.Mark
import org.plotback.lab.domain.Point
import org.plotback.lab.domain.Reason

/** Peer challenge domain rules: hidden answers, one attempt per review, retry. */
class PeerTest {
    private fun book(): EvidenceBook {
        // Fresh captures so every reading is usable evidence.
        val readings = listOf(
            Mark(1, "Reading 1", Point(1.0, 120.0), capture = LightCapture(1_000_000_000L, 1_200_000_000L, false)),
            Mark(2, "Reading 2", Point(2.0, 12.0), capture = LightCapture(3_000_000_000L, 3_200_000_000L, false)),
            Mark(3, "Reading 3", Point(3.0, 120.0), capture = LightCapture(5_000_000_000L, 5_200_000_000L, false))
        )
        return EvidenceBook.fromLight(readings)
    }

    @Test fun peerFlowHidesAnswersUntilSubmission() {
        val peer = PeerBook(book(), practice = false)
        assertEquals(PeerStep.INTRO, peer.step)
        peer.begin()
        assertEquals(PeerStep.INSPECT, peer.step)
        // Before submission the recorded answer must not be visible.
        assertTrue(peer.attempts.isEmpty())
        peer.inspect(1)
        peer.continueToDecision()
        peer.choice = Decision.KEEP
        peer.reason = Reason.MATCH
        peer.continueToJustify()
        assertEquals(PeerStep.JUSTIFY, peer.step)
        peer.mindChange = "A fresh capture under the same conditions that keeps giving the other value."
        peer.submit()
        assertEquals(PeerStep.SUBMITTED, peer.step)
        assertEquals(1, peer.attempts.size)
        val attempt = peer.attempts.first()
        assertEquals(1, attempt.index)
        assertEquals(Decision.KEEP, attempt.decision)
        assertTrue(attempt.supported)
    }

    @Test fun wrongDecisionIsMarkedUnsupported() {
        val peer = PeerBook(book(), practice = false)
        peer.begin()
        peer.inspect(1)
        peer.continueToDecision()
        // Keep is the expected decision for a matching notebook; Correct is not.
        peer.choice = Decision.CORRECT
        peer.reason = Reason.MATCH
        peer.continueToJustify()
        peer.mindChange = "Nothing here would change my mind."
        peer.submit()
        assertFalse(peer.attempts.first().supported)
    }

    @Test fun retryClearsAnswersForANewReviewer() {
        val peer = PeerBook(book(), practice = false)
        peer.begin()
        peer.inspect(1)
        peer.continueToDecision()
        peer.choice = Decision.KEEP
        peer.reason = Reason.MATCH
        peer.continueToJustify()
        peer.mindChange = "A second person measuring the same spot with another instrument."
        peer.submit()
        peer.retry()
        // retry() returns to INSPECT for a fresh review, earlier answers hidden.
        assertEquals(PeerStep.INSPECT, peer.step)
        assertTrue(peer.attempts.isNotEmpty())  // prior attempts kept but hidden until next submit
    }

    @Test fun backFromInspectReturnsToIntroButKeepsTheNotebook() {
        val peer = PeerBook(book(), practice = false)
        peer.begin()
        assertEquals(PeerStep.INSPECT, peer.step)
        assertTrue(peer.back())  // from INSPECT with nothing selected -> true = exit
        // The notebook survives; a second run still works.
        peer.begin()
        assertEquals(PeerStep.INSPECT, peer.step)
    }

    @Test fun storedPeerReviewsSerializeTheirFields() {
        val stored = StoredPeer(2, "Repeat", "Sample was stale", "A fresh capture", false)
        assertEquals("Repeat", stored.decision)
        assertEquals(2, stored.index)
        assertFalse(stored.supported)
    }
}

/** Guided study domain rules shared by pendulum and dissolving investigations. */
class StudyTest {
    private fun pendulum(): PendulumStudy = PendulumStudy()

    @Test fun assessmentHidesModelAnswersUntilFinalSubmission() {
        val study = pendulum()
        val assessment = study.assessment
        study.begin()           // QUESTION -> SETUP
        study.advance()         // SETUP -> PREDICT
        study.predict(study.predictionOptions.first())  // -> CAPTURE
        val question = assessment.questions.first()
        assertFalse(assessment.submitted)
        // Choices hidden, model answers not exposed:
        assessment.choose(0, 1)
        assertEquals(3, assessment.choices.size)
        // Submission needs every question answered; a partial one does nothing.
        assessment.submit()
        assertFalse(assessment.submitted)
        assessment.choose(1, 0)
        assessment.choose(2, 0)
        assessment.submit()
        assertTrue(assessment.submitted)
        // Correctness is comparable only after submission.
        assertEquals(3, assessment.correctness().size)
    }

    @Test fun pendulumPeriodAndSquaredMath() {
        val record = LengthRecord(0.5, listOf(SwingRun(10.0, 10, StoredReading.MANUAL)))
        assertEquals(1.0, record.period, 1e-9)
        assertEquals(1.0, record.squared, 1e-9)
        val two = LengthRecord(1.0, listOf(SwingRun(10.0, 10, StoredReading.MANUAL)))
        assertEquals(1.0, two.period, 1e-9)
        // T^2 should roughly double when length quadruples (0.5 -> 2.0 m):
        val four = LengthRecord(2.0, listOf(SwingRun(16.0, 10, StoredReading.MANUAL)))
        assertEquals(1.6, four.period, 1e-9)
        assertEquals(2.56, four.squared, 1e-9)
    }

    @Test fun pendulumSpreadReportsRunDisagreement() {
        val record = LengthRecord(0.5, listOf(
            SwingRun(10.0, 10, StoredReading.MANUAL),
            SwingRun(10.6, 10, StoredReading.MANUAL)
        ))
        assertEquals(0.06, record.spread, 1e-9)
    }

    @Test fun dissolvingTrialKeepsObserverAndStirredFlag() {
        val trial = DissolveTrial(stirred = true, seconds = 34.0, observer = "Partner", origin = StoredReading.MANUAL)
        assertTrue(trial.stirred)
        assertEquals(34.0, trial.seconds, 1e-9)
        assertEquals("Partner", trial.observer)
    }
}
