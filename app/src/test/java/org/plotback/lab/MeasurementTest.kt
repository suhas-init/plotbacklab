package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*

class MeasurementTest {
    @Test fun sameDirectionOnlyAndNoBridgingGaps() {
        val values = listOf(-1.0, 0.0, 1.0, 2.0, 1.0, 0.0, -1.0, -2.0)
        val samples = (0..81).map { Sample(it * 50_000_000L, values[it % 8]) }
        fun cycles(input: List<Sample>): List<Double> {
            val detector = CycleDetector()
            return input.mapNotNull { (detector.add(it) as? Event.Cycle)?.seconds }
        }
        assertTrue(cycles(samples.take(9)).isEmpty())
        assertEquals(List(10) { 0.4 }, cycles(samples))
        val interrupted = cycles(samples.take(36) + samples.drop(47))
        assertTrue(interrupted.size in 1..9)
        assertTrue(interrupted.all { it == 0.4 })
    }

    @Test fun invalidFramesResetTheDetector() {
        val detector = CycleDetector()
        detector.add(Sample(100, -1.0))
        detector.add(Sample(101, 0.2))
        assertEquals(Event.Interrupted, detector.add(Sample(99, -1.0)))
        assertEquals(Event.Interrupted, detector.add(Sample(101, 1.0)))
        assertEquals(Event.Interrupted, detector.add(Sample(102, Double.NaN)))
        assertNull(detector.add(Sample(103, -1.0)))
        assertNull(detector.add(Sample(104, 1.0)))
    }

    @Test fun jitterDoesNotAddCycles() {
        val detector = CycleDetector()
        val events = listOf(-1.0, 0.01, -0.01, 0.03, -0.02, 0.01)
            .mapIndexedNotNull { i, x -> detector.add(Sample(i.toLong(), x)) }
        assertTrue(events.isEmpty())
    }

    @Test fun checkIndependentLengthAndTargetChoices() {
        val observations = lengths.map { length ->
            val source = SimulatedPendulum(length)
            val detector = CycleDetector()
            val periods = (0L..900L).mapNotNull { (detector.add(source.sample(it)) as? Event.Cycle)?.seconds }
            Observation(length, periods.take(10))
        }
        val (short, middle, long) = observations
        assertEquals(50.0, estimateLength(short, long, middle.period), 0.001)
        goals.forEach { goal -> assertEquals(1, observations.count { kotlin.math.abs(it.total - goal) <= tolerance }) }
        listOf(-1.0, Double.NaN, 3.0).forEach { time ->
            assertThrows(IllegalArgumentException::class.java) { estimateLength(short, long, time) }
        }
        assertThrows(IllegalArgumentException::class.java) { estimateLength(short, short, short.period) }
    }

    @Test fun timedRecoveryNeedsTenFreshCycles() {
        val running = Run(35, Status.RUNNING, List(4) { 1.2 })
        assertEquals(4, running.interrupt(false).periods.size)
        val paused = running.interrupt(true)
        assertEquals(listOf(4), paused.interruptedAt)
        assertTrue(paused.periods.isEmpty())
        assertThrows(IllegalArgumentException::class.java) { paused.observation() }
        assertEquals(paused, paused.interrupt(true))
    }

    @Test fun wrongPointsSurviveUntilExplicitRevision() {
        val run = Run(35, Status.COMPLETE, List(10) { 1.2 })
        val graph = Lesson(stage = Stage.MEASURE, run = run).completeRun()
        val original = graph.plot(Point(35.0, 9.0))
        val edited = original.plot(Point(35.0, 1.44))
        assertEquals(9.0, edited.undo().points.single().y, 0.0)
        assertEquals(listOf(9.0, 1.44, 9.0), edited.undo().history.map { it.point?.y })
        assertTrue(edited.undo().history.last().undone)
        assertEquals(1.44, edited.practice.single().observation().squared, 1e-6)
        assertThrows(IllegalArgumentException::class.java) { graph.advance() }
        assertThrows(IllegalArgumentException::class.java) { graph.reveal() }
    }
}
