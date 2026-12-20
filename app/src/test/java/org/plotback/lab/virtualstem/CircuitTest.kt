package org.plotback.lab.virtualstem

import org.junit.Assert.*
import org.junit.Test

class CircuitTest {
    @Test
    fun challengeChecksUseMeasurements() {
        for (i in listOf(1, 2, 3, 6, 7)) assertFalse(setup(i).meets(i))
        for (i in listOf(4, 5, 8)) assertTrue(setup(i).meets(i))
        for (i in 2..8) assertFalse(setup(0).meets(i))
        val volts =
            Board(
                listOf(Part(Kind.CELL), Part(Kind.R), Part(Kind.VOLTS)),
                listOf(Link(0, 2), Link(3, 1), Link(2, 4), Link(3, 5)),
            )
        assertTrue(volts.meets(7))
        assertTrue(setup(0).meets(1))
        val closed = setup(6).copy(parts = setup(6).parts.take(2) + Part(Kind.SWITCH, 1.0))
        assertTrue(closed.meets(6))
        assertTrue(closed.meets(2))
        assertFalse(closed.meets(3))
    }

    private fun near(a: Double, b: Double?) = assertEquals(a, requireNotNull(b), 1e-9)

    @Test
    fun baselineAndRoundTrip() {
        for (task in 0..8) assertEquals(setup(task), Board.decode(setup(task).encode()))
        val s = setup(0).solve()
        near(.03, s.current)
        near(.18, s.readings[1].watts)
        near(-.18, s.readings[0].watts)
    }

    @Test
    fun series() {
        val s = setup(4).solve()
        near(300.0, 6 / s.current)
        near(2.0, s.readings[1].volts)
        near(4.0, s.readings[2].volts)
        near(.02, s.readings[2].amps)
    }

    @Test
    fun parallelAndBranch() {
        val b = setup(5)
        val s = b.solve()
        near(50.0, 6 / s.current)
        near(.06, s.readings[1].amps)
        near(.06, s.readings[2].amps)
        val extra =
            b.copy(
                parts = b.parts + Part(Kind.R),
                links = b.links.dropLast(1) + listOf(Link(5, 6), Link(7, 1)),
            )
        near(.08, extra.solve().current)
    }

    @Test
    fun openAndClosed() {
        val b = setup(6)
        near(0.0, b.solve().current)
        near(6.0, b.solve().readings.last().volts)
        assertTrue(b.trace().isEmpty())
        val closed = b.copy(parts = b.parts.take(2) + Part(Kind.SWITCH, 1.0))
        near(.03, closed.solve().readings.last().amps)
        assertEquals(listOf(0, 2, 3, 4, 5, 1), closed.trace())
        near(0.0, setup(7).solve().current)
        near(.04, setup(8).solve().readings.last().amps)
    }

    @Test
    fun floatsAndBypasses() {
        val b = setup(8)
        val s = b.copy(parts = b.parts + Part(Kind.R), links = b.links + Link(4, 5)).solve()
        assertNull(s.readings[2].amps)
        assertNull(s.pins.last())
        near(.04, s.current)
        near(0.0, s.readings.last().amps)
    }

    @Test
    fun rejectInvalid() {
        val b = setup(0)
        assertEquals(Fault.SHORT, b.copy(links = b.links + Link(0, 1)).solve().fault)
        assertEquals(Fault.SOURCE, b.remove(0).solve().fault)
        assertEquals(Fault.WIRING, b.copy(links = b.links + Link(0, 9)).solve().fault)
        for (v in listOf(0.0, 1e-10, Double.NaN, -1.0, Double.POSITIVE_INFINITY)) {
            assertEquals(Fault.RANGE, b.copy(parts = b.parts + Part(Kind.R, v)).solve().fault)
        }
    }
}
