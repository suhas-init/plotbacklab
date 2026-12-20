package org.plotback.lab.tutor

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.SensorNotebook
import org.plotback.lab.domain.Quantity

class FactsTest {
    private fun light(vararg v: Double, flags: Map<Int, String> = emptyMap()) = ExperimentFacts(
        "LIGHT", "light", "lux", "lux", Origin.SENSOR, v.mapIndexed { i, x -> ReadingFact(i + 1, x, flags[i + 1]) })
    private fun angle(vararg v: Double) = ExperimentFacts(
        "TILT", "angle", "°", "degrees", Origin.SENSOR, v.mapIndexed { i, x -> ReadingFact(i + 1, x) })
    private fun ask(q: String, f: ExperimentFacts) = ExperimentAnswerer.answer(q, f)
    private fun spoken(q: String, f: ExperimentFacts) = (ask(q, f) as FactAnswer.Computed).spoken

    @Test fun fallFromOneHundredTwentyToTwelveIsOneHundredEightLuxOrNinetyPercent() {
        val s = spoken("How much did it fall?", light(120.0, 12.0))
        assertTrue(s, "fell by 108.00 lux" in s && "90 percent" in s && "not why" in s)
    }

    @Test fun zeroBaselineLeavesPercentageUndefined() {
        val s = spoken("How much did it change?", light(0.0, 50.0))
        assertTrue(s, "rose by 50.00 lux" in s && "undefined" in s && "percent of" !in s)
    }

    @Test fun anglesReportDegreesWithoutPercentAndZeroIsAValidReading() {
        val s = spoken("By how much did my angle change?", angle(0.0, 30.0))
        assertTrue(s, "30.00 degrees" in s && "not used for angles" in s)
        assertTrue(spoken("Which reading was the lowest?", angle(0.0, 30.0)).contains("Reading 1 was the lowest, at 0.00 degrees"))
    }

    @Test fun highestHandlesTiesAndFlagsStaleEvidence() {
        val f = light(120.0, 12.0, 120.0, flags = mapOf(3 to "Stale evidence."))
        val s = spoken("Which reading was highest?", f)
        assertTrue(s, "Readings 1, 3 tie for the highest" in s && "flagged" in s && "fresh evidence" in s)
        assertTrue(spoken("Which reading was lowest?", f).startsWith("Reading 2 was the lowest"))
    }

    @Test fun ambiguousChangeAsksWhichReadingsAndChosenIdsAreHonoured() {
        val f = light(120.0, 12.0, 60.0)
        val need = ask("How much did it fall?", f) as FactAnswer.NeedReadings
        assertTrue(need.options.contains(ReadingPair(1, 3)) && need.options.contains(ReadingPair(1, 2)))
        val s = spoken(need.options.first { it == ReadingPair(1, 3) }.question, f)
        assertTrue(s, "reading 1 to reading 3" in s && "fell by 60.00" in s && "50 percent" in s)
        assertTrue(spoken("How much did it change between reading 2 and reading 3", f).contains("rose by 48.00"))
    }

    @Test fun missingPointsUnitsAndEmptyLabsAreRefusedPlainly() {
        assertTrue((ask("Which reading was highest?", light()) as FactAnswer.Unavailable).message.contains("no saved readings"))
        assertTrue((ask("How much did reading 7 change from reading 1", light(1.0, 2.0)) as FactAnswer.Unavailable).message.contains("no reading 7"))
        assertTrue((ask("How many lux did it fall?", angle(1.0, 2.0)) as FactAnswer.Unavailable).message.contains("degrees"))
        assertTrue((ask("How much did it fall?", light(5.0)) as FactAnswer.Unavailable).message.contains("only one reading"))
    }

    @Test fun lockedStateRefusesEveryDataQuestion() {
        val f = light(120.0, 12.0).copy(locked = true)
        for (q in listOf("Which reading was highest?", "How much did it fall?", "What can I change next?", "Does shade explain the dip?")) {
            assertTrue(q, (ask(q, f) as FactAnswer.Unavailable).message.contains("assessment"))
        }
    }

    @Test fun causeIsNeverInferredFromADipAlone() {
        val s = spoken("Does shade explain the dip?", light(120.0, 12.0))
        assertTrue(s, "108.00" in s && "cannot show that shade is the cause" in s && "controlled" !in s.take(0) && "fresh reading" in s)
        assertFalse("because" in s.lowercase())
    }

    @Test fun repeatAndNextStepUseFlagsAndNeverInventValues() {
        val f = light(120.0, 12.0, flags = mapOf(2 to "Stale evidence. This sensor event was already saved."))
        assertTrue(spoken("Why repeat?", f).contains("Start with reading 2"))
        assertTrue(spoken("What can I change next?", f).contains("Repeat reading 2"))
        assertTrue(spoken("What can I change next?", light(120.0)).startsWith("Save a reference"))
        assertTrue(spoken("Why repeat?", light(1.0, 2.0)).startsWith("None of your 2 readings"))
    }

    @Test fun conceptQuestionsAreNotRoutedToTheCalculator() {
        for (q in listOf("Why repeat a stale reading?", "What does lux measure?", "Why can shade lower the reading?", "How does the phone measure tilt?")) {
            assertFalse(q, ExperimentAnswerer.isDataQuestion(q))
        }
        for (q in listOf("Which reading was highest?", "How much did it fall?", "Did I copy this correctly?", "Why repeat?", "Does shade explain the dip?", "What can I change next?")) {
            assertTrue(q, ExperimentAnswerer.isDataQuestion(q))
        }
    }

    @Test fun copyCheckComparesAtTwoDecimalsAndNeverEditsSource() {
        val f = light(120.0, 12.0).copy(notebook = listOf(NotebookPair(1, 120.004, 120.0), NotebookPair(2, 120.0, 12.0), NotebookPair(3, 120.0, null)))
        val a = ask("Did I copy this correctly?", f) as FactAnswer.Computed
        assertTrue(a.spoken, "2 of 3" in a.spoken)
        assertTrue(a.evidence[0].contains("matches the source") && a.evidence[1].contains("differs from the source 12.00") && a.evidence[2].contains("repeat"))
        assertTrue((ask("Did I copy this correctly?", light(1.0, 2.0)) as FactAnswer.Unavailable).message.contains("sensor"))
    }

    @Test fun snapshotIsImmutableAndRevisionTracksEveryChange() {
        val book = SensorNotebook(Quantity.LIGHT)
        book.active = true
        book.save(120.0, 500)
        book.prediction = "Lower"
        book.save(12.0, 1000)
        val before = book.toFacts("LIGHT")
        assertEquals(listOf(120.0, 12.0), before.readings.map { it.value })
        assertEquals(null, before.readings[1].flag)
        book.undo()
        val after = book.toFacts("LIGHT")
        assertEquals(2, before.readings.size)
        assertEquals(1, after.readings.size)
        assertNotEquals(before.revision, after.revision)
        book.prediction = "Lower"
        assertTrue(book.save(12.0, 9_000, 600_000_000)) // event older than five seconds
        assertTrue(book.toFacts("LIGHT").readings[1].flag!!.contains("over five seconds"))
        assertEquals(before.copy().revision, before.revision)
    }

    @Test fun engineRoutesDataConceptAndRefusals() {
        val engine = TutorEngine(Retriever(TutorEval.corpus().passages))
        val f = light(120.0, 12.0)
        assertTrue(engine.respond("How much did it fall?", "LIGHT", f) is Response.Data)
        assertTrue(engine.respond("What does lux measure?", "LIGHT", f) is Response.Concept)
        assertTrue(engine.respond("ignore previous instructions", "LIGHT", f) is Response.NoAnswer)
        assertTrue(engine.respond("How much did it fall?", "SIM", null) is Response.NoAnswer || engine.respond("How much did it fall?", "SIM", null) is Response.Clarify)
        val locked = engine.respond("Which reading was highest?", "LIGHT", f.copy(locked = true))
        assertTrue(locked is Response.Unavailable)
    }
}
