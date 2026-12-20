package org.plotback.lab.science

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.*
import org.plotback.lab.domain.Decision
import org.plotback.lab.domain.Spoken

class RecoveryTest {
    @Test fun tinyObservationsDoNotRoundAway() {
        val result = Uncertainty.analyze(sample("0.001,0.001,0.004", Model.PERIOD)!!, 0.0001)
        assertEquals(0.002, result.mean!!, 1e-10)
        assertEquals(0.003, result.resolution!!, 1e-10)
        assertEquals(0.0001, result.instrumentStep!!, 1e-10)
        assertEquals(listOf(0.004), result.outliers)
        assertEquals(0.001, result.minimum!!, 0.0)
        assertEquals(0.004, result.maximum!!, 0.0)
    }

    @Test fun mixedAndFlaggedSets() {
        val a = sample("?,!4,×,5", Model.LIGHT)!!
        val b = sample("2", Model.PERIOD)!!
        assertEquals(listOf(5.0), Uncertainty.analyze(a).usable)
        assertNull(Uncertainty.analyze(a+b).mean)
        assertTrue(runCatching { Comparison(a,b) }.isFailure)
        listOf("0","-1","NaN","1 lux","1,","Infinity").forEach { assertNull(sample(it, Model.TIME)) }
    }

    @Test fun modelsHavePhysicalDomains() {
        assertEquals(2.006, Model.PERIOD.theory(1.0)!!, 0.001)
        assertEquals(4.0*Model.SQUARED.theory(1.0)!!, Model.SQUARED.theory(4.0)!!, 1e-9)
        assertEquals(1.0, Model.RAMP.theory(30.0,2.0)!!, 1e-9)
        assertEquals(0.25, Model.FREQUENCY.theory(4.0)!!, 0.0)
        assertEquals(6.0, Model.TIME.theory(2.0,12.0)!!, 0.0)
        assertEquals(2.0, Model.SPEED.theory(12.0,6.0)!!, 0.0)
        assertEquals(24.0, Model.PROPORTION.theory(12.0,2.0)!!, 0.0)
        assertNull(Model.LIGHT.theory(3.0))
        assertNull(Model.RAMP.theory(92.0,1.0))
        assertNull(Model.FREQUENCY.theory(0.0))
        assertNull(Model.TIME.theory(-2.0,1.0))
    }

    @Test fun gapPositionsAndSharedScale() {
        val c = Comparison(sample("2,?,4", Model.TIME)!!, sample("2,3", Model.TIME)!!)
        assertEquals(c.tones(0)[0], c.tones(0)[1], 0.0)
        assertEquals(3.0, c.points[1].b!!, 0.0)
        assertTrue(c.unequal)
        assertNull(c.points.last().difference)
        assertTrue(c.tones(1).first() < c.tones(2).first())
    }

    @Test fun changingAndKeepingBlindlyBothFail() {
        assertTrue(puzzles().any { it.initial !in it.revised })
        assertTrue(puzzles().any { it.revised == setOf(it.initial) })
        puzzles().forEach {
            assertFalse(it.supported(it.initial, Decision.entries.first { d -> d !in it.revised }))
            assertTrue(it.supported(it.initial, it.revised.first()))
            assertNotEquals(it.claim, it.transfer)
        }
        assertEquals(Decision.KEEP, puzzles()[3].answer)
    }

    @Test fun reopenAfterInterruptionAndRestrictSharing() {
        val store = MemoryDraftStore()
        val first = Journal.example(1).edit("initial","CORRECT")
        val revised = first.edit("revised","KEEP").edit("why","मेरी बात\nprivate").copy(stage = Step.REPEAT)
        assertTrue(store.write(first.id, revised.encode()))
        val restored = Journal.decode(store.read(first.id)!!)!!
        assertEquals(revised, restored)
        assertEquals("", first["why"])
        assertFalse(restored.supported)
        assertEquals(first.a, restored.a)
        assertEquals("", restored.sections().export(emptySet()))
        assertFalse(restored.sections().export(setOf(0,1)).contains("private"))
        assertNull(Journal.decode("invalid"))
    }

    @Test fun noPrivateAnswersOrMixedConditionsInImports() {
        val rows = listOf(StoredReading.SIMULATION, StoredReading.MANUAL).map {
            StudyRow("", 0.5, 1.4, "private", it)
        }
        val doc = InvestigationDoc.fromStudy(null, "private", InvestigationDoc.PENDULUM, "",
            "seconds", false, rows, "private", emptyList(), "private", "")
        val copies = snapshots(doc)
        assertEquals(2, copies.size)
        assertTrue(copies.none { "private" in it.encode() })
        assertEquals(Source.SIMULATION, copies.first().source)
    }

    @Test fun hindiScientificGuidance() {
        try {
            Spoken.hindi = true
            val messages = Model.entries.flatMap { listOf(it.nameText,it.law,it.unit,it.input) } +
                puzzles().flatMap { listOf(it.claim,it.reason,it.extra,it.transfer) } + Journal.example(0).sections().map { it.title }
            messages.forEach { s -> assertTrue(s, s.any { it.code in 0x900..0x97f }) }
        } finally { Spoken.hindi = false }
    }

    @Test fun appendAndNavigateWithoutReindexingGaps() {
        val initial = Journal(stage = Step.COMPARE, fields = mapOf("a" to "1,?,3", "b" to "1,2"))
        val next = initial.appendRepeat("4")!!
        assertEquals("1,2",initial["b"])
        assertEquals("1,2,4",next["b"])
        assertNull(next.appendRepeat("-1"))
        val graph = Comparison(next.a!!,next.b!!)
        assertEquals(1,graph.nextGap(2,false))
        assertNull(graph.nextGap(1,false))
        assertEquals(1.0,graph.points[2].difference!!,0.0)
        assertTrue(next.sections().any { "1,2,4" in it.content })
    }

    @Test fun equivalentTransferPreservesPrinciple() {
        assertNotEquals(puzzles(1)[2].transfer,puzzles(2)[2].transfer)
        assertEquals(puzzles(1)[2].answer,puzzles(2)[2].answer)
    }

    @Test fun revealedLostCountCreatesGapAndKeepsOriginal() {
        val before = Journal.example(2)
        val after = before.copy(stage = Step.REPEAT)
        assertTrue(before.a!!.last().usable)
        assertFalse(after.a!!.last().usable)
        assertEquals(before["a"],after["a"])
        assertEquals(2,Uncertainty.analyze(after.a!!).usableCount)
        assertEquals(1.91,after.a!!.last().value!!,0.0)
    }

    @Test fun identicalOutlierDifferentSources() {
        val lost = Journal.example(2).copy(stage = Step.COMPARE)
        val confirmed = Journal.example(6).copy(stage = Step.COMPARE)
        assertEquals(lost["a"],confirmed["a"])
        assertEquals(Decision.KEEP, confirmed.puzzle.revised.single())
        assertEquals(Decision.REPEAT, lost.puzzle.revised.single())
        assertTrue(confirmed.a!!.last().usable)
        assertFalse(lost.a!!.last().usable)
    }

    @Test fun compareOnlyValidBReadingsAndPreserveQualitativePredictions() {
        val j = Journal.example(2).edit("b","!9,2,?,4").edit("prediction","Longer period")
        assertEquals(3.0, j.observed!!, 0.0)
        assertFalse(j.predictionText.endsWith(" seconds"))
        assertTrue(j.overview().contains("1.91"))
        assertTrue(j.edit("prediction","2").differenceText().contains("50"))
        assertNull(j.edit("b","!,?").observed)
        assertNull(Journal.decode(j.edit("case","100").encode()))
    }
}
