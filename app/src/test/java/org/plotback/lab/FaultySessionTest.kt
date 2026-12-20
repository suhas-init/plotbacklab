package org.plotback.lab

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.domain.*
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class FaultySessionTest {
    private class Clock(var now: Long = 5_000) : MonotonicClock { override fun elapsedMs() = now }

    private fun answer(s: FaultySession, correct: Boolean = true) {
        val r = s.currentRecord!!
        s.chooseMeaning(if (correct) r.expectedMeaning else Meaning.ONE_CYCLE)
        val period = r.truePeriod
        if (period == null) s.cannotDeriveYet() else s.enterDerived(period.toString())
        s.decide(if (correct) r.expectedDecision else TrialDecision.KEEP)
        s.giveReason(if (correct) r.fault else Fault.NONE, "")
        s.commit(Confidence.MEDIUM)
    }

    private fun finishDrill(s: FaultySession) {
        repeat(s.queue.size) { answer(s); s.nextRecord() }
    }

    @Test fun practiceJourneyFromPredictionToSavedExplanation() {
        val s = FaultySession(Clock())
        s.begin(FaultMode.PRACTICE)
        assertEquals(FaultStage.CASE, s.stage)
        finishDrill(s)
        assertEquals(FaultStage.TRANSFER, s.stage)
        s.transferDraft.text = "12"
        assertFalse(s.submitTransfer())
        assertTrue(s.transferNote.contains("total"))
        s.transferDraft.text = "1.5"
        assertTrue(s.submitTransfer())
        s.toGraph()
        assertEquals(FaultStage.GRAPH, s.stage)
        val (obs, example) = s.graphObservations()
        assertTrue(example)
        assertEquals(3, obs.size)
        s.toExplanation()
        assertFalse(s.canSave)
        s.explanation = "The 20 was the total for ten cycles, so one period is 2.0 seconds."
        assertTrue(s.canSave)
        val doc = s.toDoc(null, null)!!
        assertEquals(FAULTY_KIND, doc.kind)
        assertEquals(4, s.attempts.size)
        assertEquals(4, doc.checkRows.size)
        assertTrue(doc.explanation.startsWith("The 20 was the total"))
    }

    @Test fun duplicateCommitAndRetryKeepTheFirstAttempt() {
        val s = FaultySession(Clock())
        s.begin(FaultMode.PRACTICE)
        answer(s, correct = false)
        assertEquals(1, s.attempts.size)
        assertFalse(s.commit(Confidence.HIGH))
        assertEquals(1, s.attempts.size)
        val first = s.attempts.first()
        s.tryAgain()
        assertEquals(CaseStep.MEANING, s.caseStep)
        answer(s)
        assertEquals(2, s.attempts.size)
        assertEquals(first, s.attempts[0])
        assertEquals(listOf(1, 2), s.attempts.map { it.number })
        assertFalse(s.attempts[0].grade.allOk)
        assertTrue(s.attempts[1].grade.allOk)
    }

    @Test fun stepsCannotBeSkippedOrAnswered_outOfOrder() {
        val s = FaultySession(Clock())
        s.begin(FaultMode.PRACTICE)
        s.decide(TrialDecision.KEEP)
        assertNull(s.decision)
        assertFalse(s.commit(Confidence.HIGH))
        s.giveReason(Fault.NONE, "")
        assertNull(s.reason)
        s.chooseMeaning(Meaning.TOTAL)
        assertEquals(CaseStep.DERIVE, s.caseStep)
        assertFalse(s.enterDerived("abc"))
        assertFalse(s.enterDerived("-2"))
        s.begin(FaultMode.LIVE)
        assertEquals(FaultMode.PRACTICE, s.mode)
    }

    @Test fun liveTimingUsesMonotonicClockAndKeepsPartialIntervalsOut() {
        val clock = Clock()
        val s = FaultySession(clock)
        s.begin(FaultMode.LIVE)
        s.toPrediction(); s.predict("It will be longer.")
        assertFalse(s.useLength("1,500"))
        assertTrue(s.useLength("1.0"))
        s.beginCountdown(); assertTrue(s.go())
        clock.now += 20_000
        assertTrue(s.stopTiming())
        assertEquals(FaultStage.COUNT, s.stage)
        assertEquals(20.0, s.pendingSeconds!!, 0.0)
        assertTrue(s.observations.isEmpty())
        assertFalse(s.confirmCount("10.5"))
        assertTrue(s.confirmCount("10"))
        assertEquals(2.0, s.observations.single().period!!, 0.0)
        assertTrue(s.writeEntry("20.0"))
        assertEquals(Fault.TOTAL_AS_PERIOD, s.currentRecord!!.fault)
        assertEquals(TrialDecision.CORRECT, s.currentRecord!!.expectedDecision)
    }

    @Test fun cancelledAndTooShortTimingsLeaveNoObservation() {
        val clock = Clock()
        val s = FaultySession(clock)
        s.begin(FaultMode.LIVE); s.toPrediction(); s.predict("It will be longer."); s.useLength("0.5")
        s.beginCountdown(); s.go(); clock.now += 4000
        s.cancelTiming()
        assertTrue(s.observations.isEmpty())
        assertEquals(MeasurePhase.READY, s.phase)
        s.beginCountdown(); s.go(); clock.now += 300
        assertFalse(s.stopTiming())
        assertEquals(FaultStage.MEASURE, s.stage)
        assertNull(s.pendingSeconds)
    }

    @Test fun lostCountIsExcludedFromTheGraphAndNeverInferred() {
        val clock = Clock()
        val s = FaultySession(clock)
        s.begin(FaultMode.LIVE); s.toPrediction(); s.predict("It will be longer."); s.useLength("1.0")
        s.beginCountdown(); s.go(); clock.now += 20_000; s.stopTiming()
        assertTrue(s.confirmCount(null))
        val obs = s.observations.single()
        assertNull(obs.cycles)
        assertFalse(obs.usable)
        s.writeEntry("2.0")
        assertEquals(Fault.LOST_COUNT, s.currentRecord!!.fault)
        assertNull(s.currentRecord!!.truePeriod)
        assertEquals(TrialDecision.REPEAT, s.currentRecord!!.expectedDecision)
    }

    @Test fun interruptedTimingIsNeverResumed() {
        val clock = Clock()
        val s = FaultySession(clock)
        s.begin(FaultMode.LIVE); s.toPrediction(); s.predict("It will be longer."); s.useLength("1.0")
        s.beginCountdown(); s.go()
        s.interrupt()
        assertEquals(MeasurePhase.READY, s.phase)
        assertTrue(s.interrupted)
        clock.now += 20_000
        assertFalse(s.stopTiming())
        assertTrue(s.observations.isEmpty())
    }

    @Test fun lockCoversEveryAssessmentStageAndTheReview() {
        val s = FaultySession(Clock())
        assertFalse(s.locked)
        s.begin(FaultMode.PRACTICE)
        assertTrue(s.locked)
        finishDrill(s)
        assertTrue(s.locked)
        s.transferDraft.text = "1.5"; s.submitTransfer(); s.toGraph()
        assertFalse(s.locked)
        s.toExplanation()
        assertTrue(s.locked)
        s.explanation = "My reasons."
        val doc = s.toDoc(null, null)!!
        s.saved(doc)
        assertFalse(s.locked)
        s.openSaved(doc)
        assertTrue(s.locked)
        s.revealTeacherView()
        assertFalse(s.locked)
    }

    @Test fun snapshotRestoresAnUnfinishedInvestigationAfterProcessDeath() {
        val clock = Clock()
        val s = FaultySession(clock)
        s.begin(FaultMode.LIVE); s.toPrediction(); s.predict("It will be longer."); s.useLength("1.0")
        s.beginCountdown(); s.go(); clock.now += 20_000; s.stopTiming(); s.confirmCount("10"); s.writeEntry("20")
        answer(s)
        s.nextRecord()
        s.chooseMeaning(Meaning.TOTAL)
        val json = s.snapshot()
        assertTrue(json.length < FileDraftStore.MAX)
        val restored = FaultySession(Clock())
        assertTrue(restored.restore(json))
        assertEquals(s.stage, restored.stage)
        assertEquals(s.caseIndex, restored.caseIndex)
        assertEquals(s.caseStep, restored.caseStep)
        assertEquals(Meaning.TOTAL, restored.meaning)
        assertEquals(s.seed, restored.seed)
        assertEquals(s.queue.map { it.id }, restored.queue.map { it.id })
        assertEquals(s.observations.toList(), restored.observations.toList())
        assertEquals(1, restored.attempts.size)
        assertEquals(s.attempts[0].response, restored.attempts[0].response)
        assertTrue(restored.attempts[0].grade.allOk)
        assertEquals(s.prediction, restored.prediction)
    }

    @Test fun restoringAMeasurementInProgressMarksItInterrupted() {
        val clock = Clock()
        val s = FaultySession(clock)
        s.begin(FaultMode.LIVE); s.toPrediction(); s.predict("It will be longer."); s.useLength("1.0")
        s.beginCountdown(); s.go()
        val restored = FaultySession(Clock())
        assertTrue(restored.restore(s.snapshot()))
        assertEquals(FaultStage.MEASURE, restored.stage)
        assertEquals(MeasurePhase.READY, restored.phase)
        assertTrue(restored.interrupted)
        assertTrue(restored.notice.contains("not saved"))
    }

    @Test fun unreadableOrNewerSnapshotsAreRefusedAndLeaveAFreshSession() {
        val s = FaultySession(Clock())
        assertFalse(s.restore("{not json"))
        assertFalse(s.restore("{\"schema\":99}"))
        assertFalse(s.restore("x".repeat(70_000)))
        assertEquals(FaultStage.WELCOME, s.stage)
    }

    @Test fun clearingOneInvestigationLeavesNothingForTheNext() {
        val s = FaultySession(Clock())
        s.begin(FaultMode.PRACTICE)
        answer(s)
        s.clear()
        assertEquals(FaultStage.WELCOME, s.stage)
        assertTrue(s.attempts.isEmpty())
        assertNull(s.meaning)
        assertEquals("", s.snapshot())
        s.begin(FaultMode.PRACTICE)
        assertTrue(s.attempts.isEmpty())
    }

    @Test fun savedDocumentRoundTripsThroughTheRealStoreAndHidesChecksFirst() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase("investigations.db")
        val store = NotebookStore(context)
        val s = FaultySession(Clock())
        s.begin(FaultMode.PRACTICE)
        finishDrill(s)
        s.transferDraft.text = "1.5"; s.submitTransfer(); s.toGraph(); s.toExplanation()
        s.explanation = "A total is not a period."
        s.repeatNote = "I would repeat case B."
        val doc = s.toDoc(null, null)!!
        assertTrue(store.save(doc))
        assertTrue(store.save(doc))
        assertEquals(1, store.list().size)
        val loaded = store.load(doc.id)!!
        assertEquals(FAULTY_KIND, loaded.kind)
        val reopened = FaultySession(Clock())
        reopened.openSaved(loaded)
        assertEquals(FaultStage.REVIEW, reopened.stage)
        assertTrue(reopened.locked)
        assertFalse(reopened.teacherView)
        assertTrue(loaded.explanation.contains("What I would repeat: I would repeat case B."))
        assertTrue(loaded.studentRows.none { it.label.startsWith("Check") })
        assertEquals(4, loaded.checkRows.size)
        // originals are preserved: every stored value is a timer reading, never a derived period
        assertTrue(loaded.studentRows.all { it.y == 20.0 })
    }

    @Test fun draftStoreWritesAtomicallyAndKeepsThePreviousDraftOnRefusal() {
        val dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "drafts-test")
        dir.deleteRecursively()
        val store = FileDraftStore(dir)
        assertTrue(store.write("faulty-v1", "{\"a\":1}"))
        assertEquals("{\"a\":1}", store.read("faulty-v1"))
        assertFalse(store.write("faulty-v1", "x".repeat(FileDraftStore.MAX + 1)))
        assertEquals("{\"a\":1}", store.read("faulty-v1"))
        assertTrue(store.write("faulty-v1", ""))
        assertNull(store.read("faulty-v1"))
        assertThrows(IllegalArgumentException::class.java) { store.write("../evil", "x") }
    }

    @Test fun modelRestoresADraftOnceAndContinueIsOffered() {
        val store = MemoryDraftStore()
        val first = LabModel()
        first.attachDrafts(store)
        first.faulty.begin(FaultMode.PRACTICE)
        assertTrue(store.items.containsKey(FAULTY_DRAFT))
        val second = LabModel()
        second.attachDrafts(store)
        assertEquals(FaultStage.CASE, second.faulty.stage)
        assertEquals(LabPage.FAULTY, second.lastTask)
        assertNotNull(second.resumeLabel())
        second.clearSessionData()
        assertFalse(store.items.containsKey(FAULTY_DRAFT))
    }

    @Test fun aFailedDraftWriteIsReportedWithoutLosingTheSession() {
        val store = MemoryDraftStore()
        val model = LabModel()
        model.attachDrafts(store)
        store.failWrites = true
        model.faulty.begin(FaultMode.PRACTICE)
        assertEquals(FaultStage.CASE, model.faulty.stage)
        assertTrue(model.storeNotice.contains("could not be saved"))
    }
}
