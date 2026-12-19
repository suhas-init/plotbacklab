package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*

class EvidenceTest {
    @Test fun questionsStayInTheirLabAndRequireSupportingTerms() {
        for (page in listOf(LabPage.SIM, LabPage.LIGHT, LabPage.TILT)) {
            val notes = notesFor(page)
            notes.forEach { assertEquals(it, retrieve(notes, it.question)) }
            assertNull(retrieve(notes, "What is the cost of a sensor?"))
        }
        assertTrue(retrieve(notesFor(LabPage.LIGHT), "Why did shade reduce the lux reading?")!!.passage.contains("blocks"))
        assertTrue(retrieve(notesFor(LabPage.TILT), "Why did the angle change?")!!.passage.contains("rise"))
        assertTrue(retrieve(notesFor(LabPage.SIM), "Does length affect the period?")!!.passage.contains("square root"))
        assertNull(retrieve(notesFor(LabPage.SIM), "What is lux?"))
    }

    @Test fun conclusionUsesFirstPairAndResetsOnReplacement() {
        val book = SensorNotebook(Quantity.LIGHT)
        book.active = true
        book.save(120.0, 500)
        book.prediction = "Higher"
        book.save(12.0, 1000)
        book.save(200.0, 1500)
        assertEquals(Trend.DOWN, book.observed())
        book.conclusion.submitted = true
        book.undo()
        assertTrue(book.conclusion.submitted)
        book.undo()
        assertFalse(book.conclusion.submitted)
        book.prediction = "Lower"
        book.save(12.0, 2000, 500_000_000)
        assertEquals(Trend.RETRY, book.observed())
    }
    @Test fun practiceChangesOnlyTheEvidenceAndRequiresAReason() {
        val practice = EvidenceBook.practiceSet()
        assertEquals(1, practice.map { it.graph.frequencies }.distinct().size)
        assertEquals(setOf(Decision.KEEP, Decision.CORRECT, Decision.REPEAT),
            practice.map { it.current.expected(12.0) }.toSet())
        practice.forEach { book ->
            book.beginViva()
            book.choice = book.current.expected(12.0)
            book.submit()
            assertTrue(book.answers.isEmpty())
            book.reason = Reason.SHAPE
            book.submit()
            book.submit()
            assertFalse(book.answers.single().justified)
            book.correct()
            assertEquals(12.0, book.entries[1], 0.0)
        }
    }

    @Test fun sensorSnapshotSurvivesUndoEditsAndCorrectionAtDisplayedPrecision() {
        val light = SensorNotebook(Quantity.LIGHT)
        light.active = true
        assertTrue(light.save(12.34567, 500))
        light.prediction = "Lower"
        assertTrue(light.save(0.0, 1000))
        val book = EvidenceBook.fromLight(light.values)
        light.undo()
        light.clear()
        assertEquals(Decision.KEEP, book.current.expected(0.0))
        book.select(0)
        assertEquals(12.34567, book.current.original!!, 0.0)
        assertEquals(Decision.KEEP, book.current.expected(12.35))
        book.edit()
        for (value in listOf("-1", "NaN", "1.222", "")) {
            book.draft.text = value
            book.saveEdit()
            assertEquals(EvidenceStep.EDIT, book.step)
        }
        book.draft.text = "1,23"
        book.saveEdit()
        book.beginViva()
        book.choice = Decision.CORRECT
        book.reason = Reason.DIFFERENT
        book.submit()
        book.correct()
        assertEquals(12.35, book.entries.first(), 0.0)
        assertEquals(1.23, book.answers.single().entry, 0.0)
        book.undo()
        assertEquals(1.23, book.entries.first(), 0.0)
        assertEquals(12.34567, book.current.original!!, 0.0)
    }

    @Test fun missingDelayedAndReusedSamplesCannotJustifyCorrections() {
        val light = SensorNotebook(Quantity.LIGHT)
        light.active = true
        light.save(0.0, 100)
        light.prediction = "About the same"
        light.save(0.0, 600, 100_000_000)
        light.startTimer()
        light.finishTimer(light.timer!!, 50.0, 8000, 2_000_000_000)
        light.save(2.0, 9000, 0)
        val source = EvidenceBook.fromLight(light.values).source
        assertTrue(source.first().usable)
        for (item in source.drop(1) + EvidencePoint(null)) {
            assertEquals(Decision.REPEAT, item.expected(0.0))
            assertEquals(Decision.REPEAT, item.expected(50.0))
            assertFalse(item.usable)
        }
    }

    @Test fun repeatPreservesGapAndSessionClearRemovesRecords() {
        val model = LabModel()
        val book = model.evidence.practice.single { it.current.lux == null }
        model.evidence.current = book
        book.beginViva()
        book.choice = Decision.REPEAT
        book.reason = Reason.UNCERTAIN
        book.submit()
        book.beginRepeat()
        book.recordRepeat(0.0)
        book.recordRepeat(3.0)
        assertEquals(0.0, book.answers.single().repeatLux!!, 0.0)
        assertNull(book.current.lux)
        assertEquals(12.0, book.entries[1], 0.0)
        model.clearSessionData()
        assertNull(model.evidence.current)
        assertTrue(model.evidence.practice.all { it.answers.isEmpty() })
    }
}
