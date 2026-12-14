package org.plotback.lab

import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*

class InstrumentsTest {
    @Test fun angleUsesGravityAndRejectsInvalidMagnitudes() {
        assertEquals(0.0, inclination(0.0, 0.0, 9.81)!!, .001)
        assertEquals(45.0, inclination(0.0, 6.93, 6.93)!!, .001)
        assertEquals(90.0, inclination(9.81, 0.0, 0.0)!!, .001)
        assertEquals(180.0, inclination(0.0, 0.0, -9.81)!!, .001)
        assertNull(inclination(10.0, 10.0, 0.0))
        assertNull(inclination(Double.NaN, 0.0, 9.8))
    }

    @Test fun graphAudioOrdersByMonthAndScalesByRainfall() {
        val tones = Series(Quantity.RAIN, listOf(Point(1.0, 80.0), Point(0.0, 45.0), Point(2.0, 65.0))
            .mapIndexed { i, point -> Mark(i, "Month", point) }).frequencies
        assertEquals(478.5, tones.first(), .001)
        assertEquals(594.0, tones[1], .001)
        assertEquals(544.5, tones.last(), .001)
        val samples = toneSamples(tones)
        assertEquals(36000, samples.size)
        assertTrue(samples.any { it > 0 })
        assertTrue(samples.takeLast(2400).all { it.toInt() == 0 })
    }

    @Test fun comparesValuesRelativeToFirstReading() {
        assertTrue(difference(80.0, 55.0, "lux").startsWith("25.00 lux lower"))
        assertTrue(difference(10.0, 12.0, "degrees").startsWith("2.00 degrees higher"))
        assertTrue(difference(10.0, 10.0, "lux").startsWith("No change"))
    }

    @Test fun rotationPaddingClippingAndAmbiguity() {
        val finder = TargetFinder()
        val frame = ByteBuffer.allocate(128 * 72)
        fun locate(rotation: Int) = finder.find(frame, 96, 72, 128, 1, rotation)
        fun square(x: Int) {
            for (row in 15..20) for (column in x..x + 5) frame.put(row * 128 + column, 0)
        }
        assertNull(locate(0).target)
        frame.array().fill(220.toByte())
        assertNull(locate(0).target)
        square(45)
        val target = locate(0).target!!
        assertEquals(.5, target.x, .001)
        assertEquals(.25, target.y, .001)
        assertEquals(.75, locate(90).target!!.x, .001)
        assertEquals(.25, locate(270).target!!.x, .001)
        assertEquals(.75, locate(180).target!!.y, .001)
        square(70)
        assertNull(locate(0).target)
        frame.array().fill(220.toByte())
        square(0)
        assertNull(locate(0).target)
    }

    private fun calibrated(goal: Int = 10): MotionTrial {
        val trial = MotionTrial(goal)
        repeat(40) { trial.frame(it * 20_000_000L, Detection(Target(.5, .5, 30))) }
        assertTrue(trial.start().running)
        return trial
    }

    @Test fun threeFullSwingsFromSamples() {
        val trial = calibrated(3)
        var result = Tracking()
        repeat(410) { index ->
            val x = .5 + .12 * sin(index * 2 * PI / 70)
            result = trial.frame((40 + index) * 20_000_000L, Detection(Target(x, .5, 30)))
        }
        assertEquals(3, result.periods.size)
        assertFalse(result.running)
        assertEquals(1.4, result.periods.average(), .001)
    }

    @Test fun frozenTargetAfterMotionStopsTiming() {
        val trial = calibrated()
        var result = Tracking()
        repeat(100) { index ->
            val x = .5 + .12 * sin(minOf(52, index) * 2 * PI / 70)
            result = trial.frame((40 + index) * 20_000_000L, Detection(Target(x, .5, 30)))
        }
        assertTrue(result.interrupted)
        assertTrue(result.periods.isEmpty())
    }

    @Test fun obstructedFourthSwingDoesNotEnterFreshTen() {
        fun frame(take: MotionTrial, i: Int) = take.frame((40+i) * 20_000_000L,
            Detection(Target(.5 + .12 * sin(i * 2 * PI / 70), .5, 30)))
        val first = calibrated()
        var i = 0
        while (i < 500 && frame(first, i++).periods.size < 4) Unit
        val interrupted = first.frame((40+i) * 20_000_000L, Detection(issue = "Blocked"))
        assertTrue(interrupted.interrupted)
        assertEquals(4, interrupted.periods.size)
        assertEquals(interrupted, frame(first, i + 1))
        val fresh = calibrated()
        var result = Tracking()
        repeat(900) { result = frame(fresh, it) }
        assertEquals(10, result.periods.size)
        assertEquals(14.0, result.periods.sum(), .001)
        assertFalse(result.running)
    }

    @Test fun lostViewAndTimestampGapsSealTheTake() {
        val trial = calibrated()
        assertTrue(trial.frame(800_000_000, Detection(issue = "Lost")).interrupted)
        assertFalse(trial.start().running)
        assertTrue(calibrated().frame(900_000_000, Detection(Target(.5, .5, 30))).interrupted)
        assertTrue(calibrated().frame(800_000_000, Detection(Target(.5, .5, 99))).interrupted)
    }

    @Test fun practiceCountsOnlyFullSwingsAfterObstructionAndTimestampGap() {
        val trial = MotionTrial(3, practice = true)
        var clock = 0L
        fun frame(x: Double = .5): Tracking {
            clock += 20_000_000
            return trial.frame(clock, Detection(Target(x, .5, 30)))
        }
        fun calibrate() {
            repeat(40) { frame() }
            assertTrue(trial.start().running)
        }
        fun swingUntil(count: Int, samplesPerSwing: Int = 70) {
            for (index in 0 until 410) {
                val x = .5 + .12 * sin(index * 2 * PI / samplesPerSwing)
                if (frame(x).periods.size == count) return
            }
            error("Failed to count $count confirmed swings.")
        }
        calibrate()
        swingUntil(1)
        val kept = trial.snapshot().periods
        clock += 20_000_000
        val blocked = trial.frame(clock, Detection(issue = "Blocked"))
        assertEquals(kept, blocked.periods)
        assertFalse(blocked.running)
        assertFalse(blocked.ready)
        assertFalse(trial.start().running)
        assertEquals(1, blocked.breaks.single().count)
        assertEquals(clock, blocked.breaks.single().timeNs)
        calibrate()
        assertEquals(kept, trial.snapshot().periods)
        swingUntil(2, 90)
        // Lose frame continuity between the second and third confirmed swings.
        clock += 200_000_000
        assertFalse(frame().running)
        assertEquals(listOf(1, 2), trial.snapshot().breaks.map { it.count })
        calibrate()
        swingUntil(3)
        val finished = trial.snapshot()
        assertFalse(finished.running)
        assertEquals(kept.single(), finished.periods[0], .001)
        assertEquals(1.8, finished.periods[1], .001)
        assertEquals(1.4, finished.periods[2], .001)
    }
}
