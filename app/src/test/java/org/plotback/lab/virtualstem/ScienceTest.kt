package org.plotback.lab.virtualstem

import org.junit.Assert.*
import org.junit.Test

class ScienceTest {
    @Test
    fun equilibriumAndFloating() {
        val moments = Practical.BALANCE.calculate(listOf(4, 2, 2, 4))
        assertEquals(7.848, moments[0], 1e-8)
        assertEquals(moments[0], moments[1], 0.0)
        assertEquals(listOf(500.0, 1000.0), Practical.FLOAT.calculate(listOf(50, 100, 1000)))
    }

    @Test
    fun waveAndGeometry() {
        assertEquals(listOf(0.75, 4.0), Practical.WAVE.calculate(listOf(440, 4)))
        assertEquals(listOf(40.0, 80.0), Practical.MIRROR.calculate(listOf(40)))
    }

    @Test
    fun elasticRangeAndMotion() {
        assertEquals(.05, Practical.SPRING.calculate(listOf(40, 2)).first(), 1e-12)
        assertThrows(IllegalArgumentException::class.java) {
            Practical.SPRING.calculate(listOf(0, 1))
        }
        assertEquals(listOf(12.0, 7.0), Practical.MOTION.calculate(listOf(1, 2, 3)))
    }
}
