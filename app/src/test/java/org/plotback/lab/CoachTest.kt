package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*
import java.nio.ByteBuffer

class CoachTest {
    @Test fun sizeDirectionAndOcclusionRequireEvidence() {
        val trial = MotionTrial()
        var t = 0L
        fun sample(x: Double, area: Int) = trial.frame(t.also { t += 20_000_000 }, Detection(Target(x, .5, area)))
        assertFalse(sample(.2, 30).message.contains("left"))
        repeat(15) { sample(.2, 30) }
        assertTrue(sample(.2, 30).message.contains("left"))
        repeat(20) { sample(.5, 13) }
        assertTrue(sample(.5, 13).message.contains("closer"))
        repeat(40) { sample(.5, 50) }
        assertTrue(trial.start().running)
        assertTrue(sample(.5, 30).interrupted)
        assertTrue(trial.snapshot().periods.isEmpty())
    }

    @Test fun exposureAdaptationDoesNotChooseBetweenTargets() {
        for ((bg, ink) in listOf(155 to 45, 232 to 110)) {
            val buffer = ByteBuffer.wrap(ByteArray(96 * 72) { bg.toByte() })
            fun add(x: Int) {
                for (i in 30..36) for (j in x..x+5) buffer.put(i*96+j, ink.toByte())
            }
            val finder = TargetFinder()
            add(31)
            assertNotNull(finder.find(buffer,96,72,96,1,90).target)
            add(57)
            assertNull(finder.find(buffer,96,72,96,1,90).target)
        }
    }
}
