package org.plotback.lab.virtualstem

import org.junit.Assert.*
import org.junit.Test

class AtlasTest {
    @Test
    fun directionalConeAndBoundary() {
        val f =
            Figure(
                "",
                "",
                "",
                "",
                "",
                listOf(
                    Region(10, 50, "", "", links = listOf(1)),
                    Region(160, 50, "", ""),
                    Region(160, 5, "", ""),
                ),
            )
        assertEquals(1, f.toward(0, Direction.RIGHT))
        assertEquals(2, f.toward(1, Direction.UP))
        assertNull(f.toward(1, Direction.DOWN))
        assertEquals(listOf(0), f.adjacent(1))
    }
}
