package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test

class SheetGraphTest {
    @Test fun multipleTablesSwapUnitsAndGaps() {
        val tables = tables(listOf("Time (s),Distance (m)", "1,-2.5", "2,", "4,0", "A B", "2 5", "3 6"))
        assertEquals(2, tables.size)
        assertEquals("Time (s)", tables[0].headings[0])
        assertEquals(listOf(-2.5, null, 0.0), tables[0].select(0,1)!!.map { it.y })
        assertNull(tables[0].select(1,0))
        assertEquals(Observation(5.0, 2.0), tables[1].select(1,0)!!.first())
    }

    @Test fun refuseMixedUnitsBrokenRowsAndOcrLetters() {
        for (row in listOf("2,3cm","2,3,4","2,1O","2","2,1.2.3")) {
            assertNull(row, tables(listOf("X,Y","1,2",row)).first().select(0,1))
        }
    }

    @Test fun neverRepairMissingDecimalOrHideTies() {
        val lines = listOf("X,Y", "1,25", "3,25")
        val points = tables(lines).single().select(0,1)!!
        val graph = SheetGraph(lines, lines, "manual","X","Y",points)
        assertEquals(listOf(0,1),graph.extremes(true))
        val edited = graph.copy(points = listOf(Observation(1.0,2.5), points.last()))
        assertEquals(25.0, edited.reference.first().y!!,0.0)
        assertEquals(listOf(0), edited.extremes(false))
    }
}
