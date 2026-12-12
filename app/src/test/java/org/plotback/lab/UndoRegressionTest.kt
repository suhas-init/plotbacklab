package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*

class UndoRegressionTest {
    @Test fun threeObservationsUndoToZeroThenStaleThirdSelection() {
        val runs = lengths.map { length ->
            val sim = SimulatedPendulum(length)
            val detector = CycleDetector()
            val periods = (0L..900L).mapNotNull { (detector.add(sim.sample(it)) as? Event.Cycle)?.seconds }
            Run(length, Status.COMPLETE, periods.take(10))
        }
        val points = runs.map { Point(it.length.toDouble(), it.observation().squared) }
        var lesson = Lesson(stage = Stage.GRAPH, practice = runs)
        for (i in runs.indices) lesson = lesson.copy(selected = i).plot(points[i])
        repeat(3) { lesson = lesson.undo() }
        assertTrue(lesson.points.isEmpty())
        lesson = lesson.plot(points[0])
        val stale = lesson.copy(selected = 2).plot(points[2])
        assertEquals(lesson.points, stale.points)
        assertEquals(1, stale.selected)
        assertEquals(lesson.history, stale.history)
        assertEquals(runs, stale.practice)
        lesson = stale.plot(points[1]).copy(selected = 2).plot(points[2])
        val edit = lesson.copy(selected = 0).plot(Point(99.0, 0.0))
        assertEquals(points, edit.undo().points)
        assertEquals(Stage.PREDICT, edit.undo().advance().stage)
    }
}
