package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*

class GraphToolsTest {
    private fun light(vararg v: Double) = Series(Quantity.LIGHT, v.mapIndexed { i, y ->
        Mark(i, "Reading ${i + 1}", Point(i + 1.0, y))
    })

    @Test fun extremesJumpWithoutWalkingAndTiesCycle() {
        val s = light(120.0, 12.0, 120.004, 12.0)
        assertEquals(listOf(0, 2), GraphTools.extremeIds(s, true))     // 120.00 and 120.00 at shown precision
        assertEquals(listOf(1, 3), GraphTools.extremeIds(s, false))
        val first = GraphTools.jumpToExtreme(s, true, null)!!
        assertEquals(0, first.first.id)
        assertTrue(first.second.contains("Tie 1 of 2"))
        val second = GraphTools.jumpToExtreme(s, true, first.first.id)!!
        assertEquals(2, second.first.id)
        assertEquals(0, GraphTools.jumpToExtreme(s, true, second.first.id)!!.first.id)
    }

    @Test fun differenceIsExactSignedAndUsesUnits() {
        val s = light(120.0, 12.0)
        val text = GraphTools.compare(s, s.marks[0], s.marks[1])
        assertTrue(text, text.contains("108.00 lux lower"))
        assertTrue(text.contains("minus 108.00"))
        assertTrue(GraphTools.compare(s, s.marks[0], s.marks[0]).startsWith("No difference"))
        assertFalse(text.contains("%"))
    }

    @Test fun largestChangeFindsTheJumpAndPrefersTheFirstTie() {
        val s = light(10.0, 12.0, 112.0, 12.0, 112.0)
        val (mark, speech) = GraphTools.largestChange(s)!!
        assertEquals(2, mark.id)
        assertTrue(speech.contains("100.00 lux higher"))
        assertNull(GraphTools.largestChange(light(5.0)))
    }

    @Test fun overviewNamesExtremesAndOverallChange() {
        val o = GraphTools.overview(light(120.0, 12.0, 60.0))
        assertTrue(o, o.contains("3 points"))
        assertTrue(o.contains("Highest 120.00 lux at Reading 1"))
        assertTrue(o.contains("Lowest 12.00 lux at Reading 2"))
        assertTrue(o.contains("minus 60.00 lux"))
    }

    @Test fun aPinFollowsItsObservationAndClearsWhenTheSourceDisappears() {
        val before = light(1.0, 2.0, 3.0)
        assertEquals(1, GraphTools.resolvePin(before, 1)!!.id)
        val after = Series(Quantity.LIGHT, listOf(before.marks[0], before.marks[2]))
        assertNull(GraphTools.resolvePin(after, 1))
        assertEquals(2, GraphTools.resolvePin(after, 2)!!.id)
    }

    @Test fun gapsAreAnnouncedAndNeverBecomeLowTonesOrZeros() {
        val slots = listOf(Slot("Monday", 5.0), Slot("Tuesday", null), Slot("Wednesday", 0.0))
        val spoken = Gaps.describe(slots, "millimetres")
        assertTrue(spoken[1].contains("This is a gap"))
        assertTrue(spoken[2].contains("0 millimetres"))
        val tones = Gaps.tones(slots)
        assertNull(tones[1])
        assertNotNull(tones[2])
        assertTrue(tones[2]!! < tones[0]!!)
        assertTrue(Gaps.tones(listOf(Slot("a", null))).all { it == null })
    }

    @Test fun ratingsOnZeroBaselineNeverProducePercent() {
        val s = light(0.0, 50.0)
        assertFalse(GraphTools.compare(s, s.marks[0], s.marks[1]).contains("percent"))
    }
}
