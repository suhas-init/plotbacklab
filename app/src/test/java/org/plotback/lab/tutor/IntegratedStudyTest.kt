package org.plotback.lab.tutor

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.*

class IntegratedStudyTest {
    @Test fun peerAndVivaHideEvenConceptHelp() {
        val model = LabModel()
        val book = model.evidence.practice.first()
        model.evidence.current = book
        assertTrue(helpAllowed(model, LabPage.EVIDENCE))
        assertTrue(tutorFacts(model, LabPage.EVIDENCE)!!.locked)
        model.evidence.peer = PeerBook(book, true)
        assertFalse(helpAllowed(model, LabPage.EVIDENCE))
        model.evidence.peer = null
        book.beginViva()
        assertFalse(helpAllowed(model, LabPage.EVIDENCE))
    }

    @Test fun studySuggestionsUseBundledPassages() {
        val engine = TutorEngine(Retriever(TutorEval.corpus().passages))
        for (page in listOf(LabPage.STUDY, LabPage.DISSOLVE)) {
            assertTrue(page in tutorPages)
            for (question in suggestedQuestions(page, null)) {
                val result = engine.respond(question, labId(page), null)
                assertTrue("$question returned $result", result is Response.Concept)
            }
        }
    }

    @Test fun squaredPeriodsCarryTheirSourceAcrossSnapshotChanges() {
        val model = LabModel()
        model.study.lengths.add(LengthRecord(1.0, listOf(SwingRun(2.0, 1, StoredReading.SIMULATION))))
        val snapshot = tutorFacts(model, LabPage.STUDY)!!
        assertEquals(4.0, snapshot.readings.single().value, 0.0)
        assertEquals("seconds squared", snapshot.spokenUnit)
        assertEquals(Origin.SIMULATION, snapshot.readings.single().source)
        model.study.lengths[0] = LengthRecord(1.0, listOf(SwingRun(20.0, 10, StoredReading.MANUAL)))
        val updated = tutorFacts(model, LabPage.STUDY)!!
        assertNotEquals(snapshot.revision, updated.revision)
        assertEquals(Origin.TIMED, updated.readings.single().source)
    }

    @Test fun dissolvingAdviceUsesItsOwnUnitsAndControls() {
        val model = LabModel()
        for (stirred in listOf(true, false)) {
            model.dissolve.trials.add(DissolveTrial(stirred, if (stirred) 15.0 else 30.0, "Partner", StoredReading.MANUAL))
        }
        val facts = tutorFacts(model, LabPage.DISSOLVE)!!
        val highest = ExperimentAnswerer.answer("Which reading was highest?", facts) as FactAnswer.Computed
        assertTrue(highest.spoken.contains("30.00 seconds"))
        val advice = ExperimentAnswerer.answer("What can I change next?", facts) as FactAnswer.Computed
        assertTrue(advice.spoken.contains("stirring"))
    }

    @Test fun pendingLengthNeverBecomesAZeroAndNewStudiesDiscardOldData() {
        val model = LabModel()
        model.study.lengths.add(LengthRecord(0.5, emptyList()))
        assertNull(model.study.graphSeries())
        assertTrue(tutorFacts(model, LabPage.STUDY)!!.readings.isEmpty())
        model.study.lengths.add(LengthRecord(1.0, listOf(SwingRun(20.0, 10, StoredReading.MANUAL))))
        assertFalse(model.study.enough)
        assertEquals(1, model.study.studyMarks()!!.size)
        model.dissolve.trials.add(DissolveTrial(true, 15.0, "Partner", StoredReading.MANUAL))
        model.study.clear()
        model.dissolve.clear()
        assertTrue(model.study.lengths.isEmpty())
        assertTrue(model.dissolve.trials.isEmpty())
    }
}
