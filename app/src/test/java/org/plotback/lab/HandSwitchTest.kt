package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.duo.*

class HandSwitchTest {
    @Test fun calibrationReleaseAndCooldown() {
        val detector = CoverDetector()
        var time = 0L
        val actions = mutableListOf<PageMove>()
        fun frames(count: Int, covered: Boolean) {
            repeat(count) {
                time += 50
                detector.frame(time, if (covered) 20 else 120, if (covered) 95 else 2)?.let { actions += it }
            }
        }
        frames(20, true)
        assertFalse(detector.ready)
        frames(12, false)
        assertTrue(detector.ready)
        frames(2, true)
        frames(25, false)
        assertTrue(actions.isEmpty())
        frames(10, true)
        assertTrue(actions.isEmpty())
        frames(3, false)
        frames(6, true)
        frames(26, false)
        frames(30, true)
        frames(24, false)
        frames(60, true)
        frames(4, false)
        assertEquals(listOf(PageMove.NEXT, PageMove.PREVIOUS), actions)
        time += 1000
        frames(1, true)
        assertFalse(detector.ready)
    }

    @Test fun remoteRequiresConsentAndFreshOrderedSession() {
        val received = mutableListOf<PageMove>()
        var last = ""
        lateinit var learner: HandLink
        val camera = HandLink(true) { last = it; learner.receive(it); true }
        learner = HandLink(false) { camera.receive(it); true }
        learner.move = { received += it }
        learner.invite()
        assertTrue(camera.invited)
        camera.emit(PageMove.NEXT)
        assertTrue(received.isEmpty())
        camera.allow()
        camera.emit(PageMove.NEXT)
        val stale = last
        learner.receive(last)
        learner.receive(last.replace("1 NEXT", "2 DELETE"))
        camera.emit(PageMove.PREVIOUS)
        learner.stop()
        assertFalse(camera.active)
        learner.invite()
        camera.allow()
        learner.receive(stale)
        camera.emit(PageMove.PREVIOUS)
        assertEquals(listOf(PageMove.NEXT, PageMove.PREVIOUS, PageMove.PREVIOUS), received)
    }
}
