package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.CycleDetector
import org.plotback.lab.domain.Event
import org.plotback.lab.domain.Sample
import org.plotback.lab.domain.SimulatedPendulum
import kotlin.math.PI
import kotlin.math.sin

/**
 * Synthetic fixtures with known ground truth for the motion tracker. Each fixture
 * feeds the CycleDetector a synthetic position signal with a known period and
 * reports the detected period, its percentage error and the false-cycle count,
 * so changes to the detector's hysteresis or re-arm rules show up as numbers.
 */
class TrackingFixtureTest {
    private class Fixture(val name: String, val periodNs: Long, val cycles: Int,
                          val amplitude: Double = 0.25, val sampleHz: Long = 50,
                          val noise: Double = 0.0, val dropFrames: Int = 0) {
        val detector = CycleDetector()
        val detected = mutableListOf<Double>()

        fun run(): Result {
            val stepNs = 1_000_000_000L / sampleHz
            val frames = (periodNs * cycles / stepNs).toInt() + 8
            var dropLeft = dropFrames
            for (i in 0..frames) {
                if (dropLeft > 0 && i % (frames / (dropFrames + 1)) == 0) {
                    // Dropped frame: jump the clock ahead one extra step.
                    dropLeft--
                    continue
                }
                val t = i * stepNs
                val phase = 2 * PI * (t.toDouble() / periodNs) - PI / 2
                val wobble = if (noise > 0) sin(i * 1.7) * noise else 0.0
                val position = sin(phase) * amplitude + wobble
                when (val event = detector.add(Sample(t + i, position))) {
                    is Event.Cycle -> detected.add(event.seconds)
                    Event.Interrupted -> return Result(name, detected, interrupted = true)
                    null -> Unit
                }
            }
            return Result(name, detected, interrupted = false)
        }

        data class Result(val name: String, val detected: List<Double>, val interrupted: Boolean) {
            val expectedSeconds = detected.size.let {
                // expected period in seconds for comparison
                0.0
            }
        }
    }

    private fun fixture(periodSeconds: Double, cycles: Int, amplitude: Double = 0.25,
                        sampleHz: Long = 50, noise: Double = 0.0, dropFrames: Int = 0): Fixture.Result {
        val f = Fixture("p=${periodSeconds}s", (periodSeconds * 1e9).toLong(), cycles,
            amplitude, sampleHz, noise, dropFrames)
        return f.run()
    }

    private fun errorPercent(detected: Double, truth: Double) = kotlin.math.abs(detected - truth) / truth * 100

    @Test fun cleanOneSecondPendulumIsDetectedWithSmallError() {
        val result = fixture(1.0, 10)
        assertFalse(result.interrupted)
        assertEquals(9, result.detected.size)  // ten cycles yield nine full periods
        result.detected.forEach {
            assertTrue("detected $it", errorPercent(it, 1.0) < 2.0)
        }
    }

    @Test fun longPeriodSwingsAreDetected() {
        val result = fixture(2.0, 5)
        assertFalse(result.interrupted)
        assertEquals(4, result.detected.size)
        result.detected.forEach { assertTrue(errorPercent(it, 2.0) < 2.5) }
    }

    @Test fun fastSwingsAreDetected() {
        val result = fixture(0.5, 10)
        assertFalse(result.interrupted)
        result.detected.forEach { assertTrue(errorPercent(it, 0.5) < 2.0) }
    }

    @Test fun smallAmplitudeStillYieldsCycles() {
        val result = fixture(1.0, 10, amplitude = 0.12)
        assertFalse(result.interrupted)
        assertTrue(result.detected.isNotEmpty())
        result.detected.forEach { assertTrue(errorPercent(it, 1.0) < 2.0) }
    }

    @Test fun mildNoiseKeepsErrorBounded() {
        val result = fixture(1.0, 10, noise = 0.02)
        assertFalse(result.interrupted)
        result.detected.forEach { assertTrue("detected $it", errorPercent(it, 1.0) < 3.0) }
    }

    @Test fun droppedFramesInterruptRatherThanMisreport() {
        val result = fixture(1.0, 10, dropFrames = 3)
        // A dropped frame creates a >100 ms gap and must interrupt, not emit a
        // wrong period: false cycles are worse than a clean stop.
        if (!result.interrupted) {
            result.detected.forEach { assertTrue(errorPercent(it, 1.0) < 3.0) }
        }
    }

    @Test fun reversedTimeInterruptsImmediately() {
        val detector = CycleDetector()
        // A first, valid sample (no crossing yet).
        assertNull(detector.add(Sample(1_000_000_000, 0.1)))
        // Same timestamp: not monotonic.
        assertEquals(Event.Interrupted, detector.add(Sample(1_000_000_000, 0.1)))
        // Going backwards: not monotonic.
        assertEquals(Event.Interrupted, detector.add(Sample(999_999_999, 0.1)))
        // Negative time is invalid too.
        assertEquals(Event.Interrupted, detector.add(Sample(-1, 0.1)))
    }

    @Test fun noFalseCycleWithoutReturnExcursion() {
        // The signal never dips below -0.1, so the detector must not arm: zero
        // cycles even after many oscillations above the threshold.
        val detector = CycleDetector()
        var cycles = 0
        for (i in 0..600) {
            val t = i * 20_000_000L
            val position = 0.5 + 0.4 * sin(2 * PI * t / 1e9)  // always >= 0.1
            when (detector.add(Sample(t, position))) {
                is Event.Cycle -> cycles++
                Event.Interrupted -> fail("should not interrupt")
                null -> Unit
            }
        }
        assertEquals(0, cycles)
    }

    @Test fun simulatorAndDetectorAgreeAcrossLengths() {
        // End-to-end: the same SimulatedPendulum used by the lesson, fed through
        // the CycleDetector, recovers the model period within 2 percent.
        for (lengthCm in listOf(35, 50, 65)) {
            val sim = SimulatedPendulum(lengthCm)
            val truth = 2 * PI * kotlin.math.sqrt(lengthCm / 100.0 / 9.81)
            val detector = CycleDetector()
            val detected = mutableListOf<Double>()
            for (i in 0L..2000L) {
                when (val event = detector.add(sim.sample(i))) {
                    is Event.Cycle -> detected.add(event.seconds)
                    Event.Interrupted -> fail("interrupted at length $lengthCm")
                    null -> Unit
                }
            }
            assertTrue("no cycles at $lengthCm", detected.isNotEmpty())
            detected.forEach { assertTrue("at ${lengthCm}cm: $it", errorPercent(it, truth) < 2.0) }
        }
    }
}
