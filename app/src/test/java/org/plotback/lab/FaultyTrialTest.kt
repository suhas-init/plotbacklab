package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*

class FaultyTrialTest {
    private fun response(
        record: TrialRecord, decision: TrialDecision, reason: Fault, period: Double? = null,
        cannot: Boolean = false, meaning: Meaning = record.expectedMeaning
    ) = TrialResponse(meaning, period, cannot, decision, reason, "", Confidence.MEDIUM)

    private val a = TrialBank.byId("total-as-period")!!
    private val b = TrialBank.byId("lost-count")!!
    private val c = TrialBank.byId("labelled-total")!!
    private val d = TrialBank.byId("mistyped-total")!!

    @Test fun identicalTotalsGiveThreeDifferentDecisions() {
        assertEquals(20.0, a.timerSeconds, 0.0)
        assertEquals(20.0, b.timerSeconds, 0.0)
        assertEquals(20.0, c.timerSeconds, 0.0)
        assertEquals(Fault.TOTAL_AS_PERIOD, a.fault)
        assertEquals(Fault.LOST_COUNT, b.fault)
        assertEquals(Fault.NONE, c.fault)
        assertEquals(Fault.MISTYPED, d.fault)
        assertEquals(TrialDecision.CORRECT, a.expectedDecision)
        assertEquals(TrialDecision.REPEAT, b.expectedDecision)
        assertEquals(TrialDecision.KEEP, c.expectedDecision)
        assertEquals(TrialDecision.CORRECT, d.expectedDecision)
    }

    @Test fun correctDerivationIsTwoSecondsAndFourSecondsSquared() {
        val grade = grade(a, response(a, TrialDecision.CORRECT, Fault.TOTAL_AS_PERIOD, period = 2.0))
        assertTrue(grade.allOk)
        assertEquals(2.0, a.truePeriod!!, 1e-12)
        assertEquals(4.0, a.truePeriod!! * a.truePeriod!!, 1e-12)
        assertTrue(grade.feedback.first().contains("4.0 seconds squared"))
    }

    @Test fun plausibleTheoryValueDoesNotRescueALostCount() {
        // 2.0 s is close to 2 pi sqrt(1/9.81), but with no count it is a guess.
        val guess = grade(b, response(b, TrialDecision.KEEP, Fault.NONE, period = 2.0))
        assertFalse(guess.derivationOk)
        assertFalse(guess.decisionOk)
        assertNull(b.truePeriod)
        val honest = grade(b, response(b, TrialDecision.REPEAT, Fault.LOST_COUNT, cannot = true))
        assertTrue(honest.allOk)
    }

    @Test fun lostCountCannotBeCorrectedFromAFormula() {
        val g = grade(b, response(b, TrialDecision.CORRECT, Fault.LOST_COUNT, period = 2.0))
        assertFalse(g.decisionOk)
        assertFalse(g.derivationOk)
    }

    @Test fun validTotalColumnIsKept() {
        assertTrue(grade(c, response(c, TrialDecision.KEEP, Fault.NONE, period = 2.0)).allOk)
        val needless = grade(c, response(c, TrialDecision.REPEAT, Fault.NONE, period = 2.0))
        assertFalse(needless.decisionOk)
    }

    @Test fun mistypedTotalIsDistinctFromConfusedTotalAndLostCount() {
        val wrongReason = grade(d, response(d, TrialDecision.CORRECT, Fault.TOTAL_AS_PERIOD, period = 2.0))
        assertTrue(wrongReason.decisionOk)
        assertFalse(wrongReason.reasonOk)
        assertTrue(grade(d, response(d, TrialDecision.CORRECT, Fault.MISTYPED, period = 2.0)).allOk)
    }

    @Test fun orderVariesButIsStablePerSeed() {
        assertEquals(TrialBank.ordered(7).map { it.id }, TrialBank.ordered(7).map { it.id })
        val orders = (1L..20L).map { TrialBank.ordered(it).map { r -> r.id } }.toSet()
        assertTrue(orders.size > 3)
        assertEquals(4, TrialBank.ordered(3).size)
    }

    @Test fun transferChecksTheUnseenItem() {
        assertTrue(Transfer.correct(1.5))
        assertFalse(Transfer.correct(12.0))
        assertTrue(Transfer.check(12.0).contains("total"))
        assertTrue(Transfer.check(96.0).contains("multiplied"))
        assertEquals("Enter a number of seconds.", Transfer.check(null))
    }

    @Test fun exampleGraphGivesTheDocumentedPeriodsSquared() {
        val squares = ExampleGraph.observations.map { it.periodSquared!! }
        assertEquals(listOf(1.0, 2.25, 4.0), squares)
        val fit = fitPeriodSquared(ExampleGraph.observations) as Fit.Ok
        assertEquals(4.0, fit.slope, 1e-9)
        assertEquals(0.0, fit.intercept, 1e-9)
        assertEquals(4 * Math.PI * Math.PI / 4.0, fit.g, 1e-9)
        assertEquals(4.024, EXPECTED_SLOPE, 0.001)
    }

    @Test fun fitRejectsUnsafeInputs() {
        fun obs(id: String, m: Double?, t: Double, n: Int?, ok: Boolean = true, p: Provenance = Provenance.MANUAL) =
            TimedObservation(id, m, t, n, ok, p)
        // duplicate lengths only
        assertTrue(fitPeriodSquared(listOf(obs("1", 0.5, 14.0, 10), obs("2", 0.5, 14.2, 10))) is Fit.Rejected)
        // one point
        assertTrue(fitPeriodSquared(listOf(obs("1", 0.5, 14.0, 10))) is Fit.Rejected)
        // zero count and unconfirmed count are excluded, leaving too few
        val guarded = fitPeriodSquared(listOf(obs("1", 0.25, 10.0, 10), obs("2", 1.0, 20.0, 0),
            obs("3", 0.5, 14.0, null, false)))
        assertTrue(guarded is Fit.Rejected)
        // mixed origin rejected
        val mixed = fitPeriodSquared(listOf(obs("1", 0.25, 10.0, 10), obs("2", 1.0, 20.0, 10, p = Provenance.SIMULATED)))
        assertTrue((mixed as Fit.Rejected).reason.contains("different sources"))
        // unknown length is not treated as zero
        assertTrue(fitPeriodSquared(listOf(obs("1", null, 10.0, 10), obs("2", 1.0, 20.0, 10))) is Fit.Rejected)
        // falling line
        assertTrue(fitPeriodSquared(listOf(obs("1", 0.25, 20.0, 10), obs("2", 1.0, 10.0, 10))) is Fit.Rejected)
        // nonfinite and absurd lengths
        assertTrue(fitPeriodSquared(listOf(obs("1", 0.25, Double.NaN, 10), obs("2", 9.0, 10.0, 10))) is Fit.Rejected)
    }

    @Test fun fitCountsExcludedTimings() {
        val ok = fitPeriodSquared(listOf(
            TimedObservation("1", 0.25, 10.0, 10, true, Provenance.MANUAL),
            TimedObservation("2", 1.0, 20.0, 10, true, Provenance.MANUAL),
            TimedObservation("3", 0.5, 14.0, null, false, Provenance.MANUAL))) as Fit.Ok
        assertEquals(2, ok.points)
        assertEquals(1, ok.excluded)
    }

    @Test fun uncertaintyScalesWithCycleCount() {
        assertEquals(0.02, periodUncertainty(10), 1e-12)
        assertEquals(0.04, periodUncertainty(5), 1e-12)
        assertTrue(periodUncertainty(0).isNaN())
        assertEquals(0.08, squaredUncertainty(2.0, 0.02), 1e-12)
    }

    @Test fun strictParsingRefusesAmbiguousInput() {
        assertEquals(10, Strict.count("10"))
        assertNull(Strict.count("10.0"))
        assertNull(Strict.count("0"))
        assertNull(Strict.count("1e1"))
        assertNull(Strict.count("99999999999999999999"))
        assertNull(Strict.count(""))
        assertEquals(1.5, Strict.decimal("1,5")!!, 0.0)
        assertEquals(1.5, Strict.decimal("1.5")!!, 0.0)
        assertNull(Strict.decimal("1,500"))
        assertNull(Strict.decimal("1.500,5"))
        assertNull(Strict.decimal("NaN"))
        assertNull(Strict.decimal("-2"))
        assertNull(Strict.decimal(""))
    }

    private class Clock(var now: Long = 1000) : MonotonicClock { override fun elapsedMs() = now }

    @Test fun timerUsesTheMonotonicClockAndSeparatesCancelledRuns() {
        val clock = Clock()
        val timer = IntervalTimer(clock)
        assertEquals(Interval.Invalid, timer.stop())
        assertTrue(timer.start())
        assertFalse(timer.start())
        clock.now += 20_000
        assertEquals(20.0, (timer.stop() as Interval.Completed).seconds, 0.0)
        timer.start()
        clock.now += 3_000
        timer.cancel()
        assertEquals(1, timer.cancelled)
        assertFalse(timer.running)
        assertEquals(Interval.Invalid, timer.stop())
    }

    @Test fun anIntervalSpanningARestartIsInvalid() {
        var boot = 5L
        val clock = Clock()
        val timer = IntervalTimer(clock) { boot }
        timer.start()
        boot = 6
        clock.now += 1000
        assertEquals(Interval.Invalid, timer.stop())
        // a backwards clock is also invalid
        boot = 6
        timer.start()
        clock.now -= 10
        assertEquals(Interval.Invalid, timer.stop())
    }

    @Test fun observationWithZeroOrUnknownCountIsNotUsable() {
        assertFalse(TimedObservation("x", 1.0, 20.0, 0, true, Provenance.MANUAL).usable)
        assertFalse(TimedObservation("x", 1.0, 20.0, null, false, Provenance.MANUAL).usable)
        assertFalse(TimedObservation("x", 1.0, 20.0, 10, false, Provenance.MANUAL).usable)
        assertNull(TimedObservation("x", 1.0, 20.0, 10, false, Provenance.MANUAL).period)
        assertEquals(2.0, TimedObservation("x", 1.0, 20.0, 10, true, Provenance.MANUAL).period!!, 0.0)
    }
}
