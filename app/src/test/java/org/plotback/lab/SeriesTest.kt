package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*

class SeriesTest {
    private val original = RainLesson(stage = RainStage.PLOT, selected = 1,
        revisions = listOf(listOf(45, 80, 65)))

    @Test fun droppedZeroChangesOnlyJulyAndUndoIsExact() {
        val changed = original.save(8)
        assertEquals(listOf(478.5, 594.0, 544.5), original.series().frequencies)
        assertEquals(listOf(478.5, 356.4, 544.5), changed.series().frequencies)
        assertEquals(changed.series().scale.hz(8.0), changed.series().frequencies[1], 0.0)
        assertEquals(original.series().frequencies, changed.undo().series().frequencies)
        assertSame(changed, changed.save(8))
        assertTrue(changed.series().compare(changed.series().marks[1]).contains("72 millimetres lower"))
    }

    @Test fun sharedRangeCoversExtremesAndNearlyFlatSeries() {
        val high = original.save(9999)
        assertEquals(10000.0, high.series().scale.hi, .0)
        assertEquals(high.series().scale, high.save(1).series().scale)
        assertEquals(original.series().scale, high.undo().series().scale)
        val scale = Scale.covering(listOf(999.0, 1000.0, 999.0), 100.0)
        assertTrue(scale.hz(1000.0) - scale.hz(999.0) < 1)
        val equal = Series(Quantity.LIGHT, (0..2).map { Mark(it, "A", Point(it.toDouble(), 15.0)) })
        assertEquals(1, equal.frequencies.distinct().size)
        assertTrue(Series(Quantity.RAIN, emptyList()).frequencies.isEmpty())
        assertThrows(IllegalArgumentException::class.java) { scale.hz(Double.NaN) }
        assertThrows(IllegalArgumentException::class.java) { Scale(10.0, 10.0) }
        assertThrows(IllegalArgumentException::class.java) { scale.hz(2000.0) }
        assertEquals(495.0, Scale(-Double.MAX_VALUE, Double.MAX_VALUE).hz(0.0), .0)
    }

    @Test fun editedLengthsWithTiesRetainIdentity() {
        val runs = lengths.map { Run(it, Status.COMPLETE, List(10) { 1.3 }) }
        val points = listOf(Point(60.0, 1.0), Point(50.0, -1.0), Point(65.0, 3.0))
        val graph = Lesson(Stage.GRAPH, practice = runs, revisions = listOf(points), selected = 2)
        val tie = graph.plot(Point(50.0, 0.0))
        val series = tie.series()
        assertEquals(listOf(1, 2, 0), series.marks.map { it.id })
        assertTrue(series.description(series.marks[1]).contains("Observation 3"))
        assertTrue(series.compare(series.marks[1]).contains("65 centimetres"))
        assertEquals(2, tie.undo().selected)
        assertEquals(listOf(1, 0, 2), tie.undo().series().marks.map { it.id })
    }

    @Test fun freezeAttemptAndExplainDiscrepancyOnlyAfterReveal() {
        val locked = original.save(8).copy(stage = RainStage.QUESTION, choice = 2).lock()
        assertThrows(IllegalArgumentException::class.java) { locked.solution() }
        val result = locked.reveal()
        assertTrue(result.solution().contains("July has the highest"))
        assertTrue(result.solution().contains("8 mm on your graph"))
        val next = result.copy(stage = RainStage.PLOT, choice = null).save(80)
        assertEquals(8, next.attempts.single().entries[1])
        assertEquals(2, next.attempts.single().answer)
    }
}
