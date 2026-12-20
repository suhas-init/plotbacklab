package org.plotback.lab.science

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.Spoken

/**
 * Deterministic checks for the uncertainty engine: the arithmetic, the edge cases the
 * curriculum demands (missing values, zero baselines, incorrect units, duplicates,
 * negatives, interruptions, stale evidence, insufficient observations) and the rule that
 * nothing is ever silently discarded.
 */
class UncertaintyTest {

    private fun e(value: Double?, unit: String = "lux", quality: String? = null,
                  interrupted: Boolean = false) = Uncertainty.Entry("R", value, unit, quality, interrupted)

    @Test fun meanRangeAndSampleSpreadOfAHealthySample() {
        val a = Uncertainty.analyze(listOf(e(120.0), e(118.0), e(122.0), e(120.0)))
        assertEquals(120.0, a.mean!!, 1e-9)
        assertEquals(4.0, a.range!!, 1e-9)
        // Unbiased n-1 estimate for {120,118,122,120}: sqrt(8/3) = 1.6330; engine reports 1.63.
        assertEquals(1.63, a.sampleSd!!, 0.005)
        assertEquals(2.0, a.resolution!!, 1e-9)
        assertTrue(a.adequate)
        assertFalse(Uncertainty.recommendation(a).repeat)
    }

    @Test fun missingObservationsAreCountedNeverTreatedAsZero() {
        val a = Uncertainty.analyze(listOf(e(120.0), e(null), e(118.0)))
        assertEquals(1, a.missingCount)
        assertEquals(2, a.usableCount)
        assertEquals(119.0, a.mean!!, 1e-9)
        assertTrue(a.missingValues)
        assertFalse(a.adequate)
        assertTrue(Uncertainty.recommendation(a).repeat)
    }

    @Test fun zeroBaselineGivesNoPercentage() {
        assertNull(Uncertainty.percentageDifference(12.0, 0.0))
        assertNull(Uncertainty.percentageDifference(0.0, 0.0))
        assertNotNull(Uncertainty.percentageDifference(12.0, 120.0))
        assertEquals(10.0, Uncertainty.percentageDifference(132.0, 120.0)!!, 1e-9)
        val said = Uncertainty.compare(12.0, 0.0, "lux")
        assertTrue(said.contains("absolute"))
        assertFalse(said.contains("percent,"))
    }

    @Test fun incorrectUnitsAreFlaggedAndBlockComparison() {
        val a = Uncertainty.analyze(listOf(e(120.0, "lux"), e(1.5, "seconds")))
        assertTrue(a.mixedUnits)
        assertTrue(Uncertainty.recommendation(a).repeat)
        assertTrue(Uncertainty.recommendation(a).reason.contains("units"))
    }

    @Test fun duplicateObservationsAreReportedNotRemoved() {
        val entries = listOf(e(120.0), e(120.0), e(119.0))
        val a = Uncertainty.analyze(entries)
        assertEquals(1, a.duplicateCount)
        assertEquals(3, a.usableCount)
        // The duplicate stays in the usable list: the engine never drops an observation.
        assertEquals(3, a.usable.size)
    }

    @Test fun negativeValuesInANonNegativeQuantityAskForARepeat() {
        val a = Uncertainty.analyze(listOf(e(120.0), e(-5.0), e(121.0)))
        assertEquals(1, a.negativeCount)
        assertTrue(Uncertainty.recommendation(a).repeat)
    }

    @Test fun interruptedMeasurementsNeverCountAsObservations() {
        val a = Uncertainty.analyze(listOf(e(120.0), e(90.0, interrupted = true), e(122.0)))
        assertEquals(1, a.interruptedCount)
        assertEquals(2, a.usableCount)
        assertTrue(a.interruptedValues)
        assertTrue(Uncertainty.recommendation(a).repeat)
        // The interruption reason wins even when a stale flag is also present.
        assertTrue(Uncertainty.recommendation(Uncertainty.analyze(
            listOf(e(120.0), e(1.0, interrupted = true), e(2.0, quality = "stale")))).reason.contains("interrupted"))
    }

    @Test fun staleEvidenceIsFlaggedAndKept() {
        val a = Uncertainty.analyze(listOf(e(120.0), e(45.0, quality = "Stale evidence. Reused sensor event.")))
        assertEquals(1, a.staleCount)
        assertEquals(1, a.usableCount)
        assertEquals(120.0, a.mean!!, 1e-9)
        assertTrue(Uncertainty.recommendation(a).repeat)
        assertTrue(Uncertainty.recommendation(a).reason.contains("stale"))
    }

    @Test fun insufficientObservationsCannotEstablishASpread() {
        assertNull(Uncertainty.sampleSd(listOf(120.0)))
        assertEquals(0.71, Uncertainty.sampleSd(listOf(120.0, 121.0))!!, 0.005)
        val one = Uncertainty.analyze(listOf(e(120.0)))
        assertFalse(one.sufficient)
        assertTrue(Uncertainty.recommendation(one).repeat)
        val none = Uncertainty.analyze(emptyList())
        assertEquals(0, none.usableCount)
        assertTrue(Uncertainty.recommendation(none).repeat)
        assertEquals(0, none.mean?.let { 1 } ?: 0)
    }

    @Test fun outlierCandidatesAreFlaggedButNeverDiscarded() {
        val values = listOf(120.0, 119.0, 121.0, 300.0)
        val a = Uncertainty.analyze(values.map { e(it) })
        assertEquals(listOf(300.0), a.outliers)
        // The outlier remains in the usable sample.
        assertEquals(4, a.usableCount)
        assertEquals(165.0, a.mean!!, 1e-9)
        assertTrue(Uncertainty.recommendation(a).repeat)
    }

    @Test fun resolutionCantBeClaimedWithoutDistinctValues() {
        assertNull(Uncertainty.resolution(listOf(120.0)))
        assertNull(Uncertainty.resolution(listOf(120.0, 120.0, 120.0)))
        assertEquals(0.5, Uncertainty.resolution(listOf(120.0, 120.5, 121.0))!!, 1e-9)
    }

    @Test fun explanationIsSpokenInEnglishAndHindiWithTheSameNumbers() {
        val entries = listOf(e(120.0), e(null), e(45.0, quality = "stale"))
        val english = Uncertainty.explain(Uncertainty.analyze(entries), "lux")
        Spoken.hindi = true
        val hindi = Uncertainty.explain(Uncertainty.analyze(entries), "lux")
        Spoken.hindi = false
        assertTrue(english, english.contains("3"))
        assertTrue(english, english.contains("120"))
        assertTrue(hindi, hindi.any { it.code in 0x900..0x97F })
        assertTrue(hindi, hindi.contains("120"))
        // The Hindi sentences must be real translations, not an English fallback.
        assertTrue(hindi, hindi != english)
    }

    @Test fun explanationsNeverClaimACause() {
        val a = Uncertainty.analyze(listOf(e(120.0), e(90.0), e(200.0)))
        val text = Uncertainty.explain(a, "lux").lowercase()
        for (causal in listOf(" because ", "proves", "caused by", "therefore the lamp")) {
            assertFalse(text, text.contains(causal))
        }
    }

    @Test fun untrustedInputIsRejectedInsteadOfCorruptingStatistics() {
        val a = Uncertainty.analyze(listOf(e(Double.NaN), e(Double.POSITIVE_INFINITY), e(120.0)))
        assertEquals(1, a.usableCount)
        assertEquals(120.0, a.mean!!, 1e-9)
    }
}
