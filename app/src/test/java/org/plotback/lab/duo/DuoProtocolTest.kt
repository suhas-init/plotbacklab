package org.plotback.lab.duo

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.domain.MonotonicClock
import org.robolectric.RobolectricTestRunner

private class FakeCamera : StationCamera {
    var reason: String? = null
    var begun = 0
    var went = 0
    var cancelled = 0
    override fun begin(cycles: Int): String? { begun++; return reason }
    override fun go(): Boolean { went++; return true }
    override fun cancel() { cancelled++ }
}

/** Replay transport for protocol tests. Everything here is a fixture, not a Bluetooth observation. */
private class Wire(val clock: Clock = Clock()) {
    class Clock(var now: Long = 10_000) : MonotonicClock { override fun elapsedMs() = now }
    val toStation = ArrayDeque<String>()
    val toController = ArrayDeque<String>()
    var dropToStation = 0
    var dropToController = 0
    var connected = true
    val camera = FakeCamera()
    var lastStationSeq = 0L
    val controller = DuoController(clock, { line ->
        if (!connected) false else { if (dropToStation > 0) dropToStation-- else toStation += line; true }
    }, { "abcdef01" })
    val station = DuoStation(clock, { line ->
        if (!connected) false else { Frame.parse(line)?.let { lastStationSeq = it.seq }; if (dropToController > 0) dropToController-- else toController += line; true }
    }, camera)

    fun pump() {
        var guard = 0
        while ((toStation.isNotEmpty() || toController.isNotEmpty()) && guard++ < 200) {
            toStation.removeFirstOrNull()?.let { station.onLine(it) }
            toController.removeFirstOrNull()?.let { controller.onLine(it) }
        }
    }

    fun connect(confirm: Boolean = true) {
        connected = true
        station.linkUp(); controller.linkUp(); pump()
        if (confirm && station.awaitingConfirm) { station.confirmPeer(); pump() }
    }

    fun disconnect() { connected = false; toStation.clear(); toController.clear(); controller.linkDown(); station.linkDown() }

    fun advance(ms: Long) { clock.now += ms; controller.tick(); station.tick(); pump() }
}

@RunWith(RobolectricTestRunner::class)
class DuoProtocolTest {
    private val periods = List(10) { 2.04 }

    private fun runToReady(w: Wire, cycles: Int = 10) {
        w.connect()
        assertTrue(w.controller.startRun(cycles)); w.pump()
        w.station.cameraReady(); w.pump()
    }

    @Test fun pairingNeedsExplicitConfirmationOnTheStation() {
        val w = Wire()
        w.connect(confirm = false)
        assertEquals(Link.HANDSHAKE, w.controller.link)
        assertTrue(w.station.awaitingConfirm)
        assertFalse(w.controller.startRun(10))
        w.toStation += Frame("START", "abcdef01", 5, 1, 10).encode(); w.pump()
        assertEquals(0, w.camera.begun)
        w.station.confirmPeer(); w.pump()
        assertEquals(Link.UP, w.controller.link)
        assertEquals(Link.UP, w.station.link)
    }

    @Test fun acknowledgedStartReadinessAndOneSavedResult() {
        val w = Wire()
        runToReady(w)
        assertEquals(RunPhase.READY, w.controller.phase)
        assertEquals(1, w.camera.begun)
        assertTrue(w.controller.goRun()); w.pump()
        assertEquals(1, w.camera.went)
        assertEquals(RunPhase.TIMING, w.controller.phase)
        assertFalse(w.controller.goRun())
        w.station.cameraTiming(4); w.pump()
        assertEquals(RunPhase.TIMING, w.controller.phase)
        assertEquals(4, w.controller.cyclesSoFar)
        w.station.cameraComplete(periods); w.pump()
        assertEquals(RunPhase.DONE, w.controller.phase)
        assertEquals(listOf(DuoResult(1, 10, 20_400)), w.controller.results)
        assertFalse(w.station.hasUndelivered)
    }

    @Test fun duplicateAndResentResultsNeverCreateASecondRun() {
        val w = Wire()
        runToReady(w)
        w.dropToStation = 1                       // the first acknowledgement is lost
        w.station.cameraComplete(periods)
        val first = w.toController.first()
        w.toController += first                   // exact duplicate delivery
        w.pump()
        assertEquals(1, w.controller.results.size)
        assertTrue(w.station.hasUndelivered)
        w.advance(2_100)                          // station resends with a new sequence number
        assertEquals(1, w.controller.results.size)
        assertFalse(w.station.hasUndelivered)
        assertTrue(w.controller.rejected >= 1)
    }

    @Test fun droppedStartIsRetriedThenFailsHonestly() {
        val w = Wire()
        w.connect()
        w.dropToStation = 1
        w.controller.startRun(10); w.pump()
        assertEquals(RunPhase.STARTING, w.controller.phase)
        w.advance(1_600)
        assertEquals(RunPhase.ARMED, w.controller.phase)
        // Three silent attempts in a row.
        w.controller.cancelRun(); w.pump()
        assertEquals(RunPhase.CANCELLED, w.controller.phase)
        w.dropToStation = 10
        w.controller.startRun(3)
        repeat(4) { w.advance(1_600) }
        assertEquals(RunPhase.FAILED, w.controller.phase)
        assertTrue(w.controller.results.isEmpty())
        assertEquals(1, w.camera.begun)
    }

    @Test fun aLinkDropInvalidatesTheRunAndALateResultIsNotUsed() {
        val w = Wire()
        runToReady(w)
        w.controller.goRun(); w.pump()
        w.station.cameraTiming(5); w.pump()
        w.dropToController = 1                       // the finished result never reaches the learner
        w.station.cameraComplete(periods); w.pump()
        assertTrue(w.station.hasUndelivered)
        w.disconnect()
        assertEquals(RunPhase.INTERRUPTED, w.controller.phase)
        assertTrue(w.controller.message.contains("not used"))
        w.dropToController = 0
        w.connect()                                   // same session id: the station resends its result
        assertEquals(Link.UP, w.controller.link)
        assertTrue(w.controller.results.isEmpty())
        assertEquals(RunPhase.INTERRUPTED, w.controller.phase)
        assertTrue(w.controller.message.contains("not used"))
        assertFalse(w.station.hasUndelivered)         // acknowledged, so it stops resending
        assertTrue(w.controller.startRun(10)); w.pump()
        assertEquals(2, w.controller.run)
        w.station.cameraComplete(periods); w.pump()
        assertEquals(listOf(2), w.controller.results.map { it.run })
    }

    @Test fun aRunInterruptedMidFlightIsAbortedByTheStation() {
        val w = Wire()
        runToReady(w)
        w.controller.goRun(); w.pump()
        w.station.cameraTiming(5); w.pump()
        w.disconnect()
        assertEquals(1, w.camera.cancelled)
        assertFalse(w.station.hasUndelivered)
    }

    @Test fun aCompletedResultIsSavedOnceEvenWhenTheAcknowledgementIsLostAndTheLinkReconnects() {
        val w = Wire()
        runToReady(w)
        w.dropToStation = 5
        w.station.cameraComplete(periods); w.pump()
        assertEquals(RunPhase.DONE, w.controller.phase)
        assertEquals(1, w.controller.results.size)
        assertTrue(w.station.hasUndelivered)
        w.dropToStation = 0
        w.disconnect(); w.connect()
        assertEquals(1, w.controller.results.size)
        assertFalse(w.station.hasUndelivered)
    }

    @Test fun malformedStaleAndOutOfRangeFramesAreRejected() {
        val w = Wire()
        runToReady(w)
        val before = w.controller.rejected
        val bad = listOf(
            "not json", "", "{}", "x".repeat(700),
            """{"v":2,"t":"RESULT","sid":"abcdef01","seq":50,"run":1,"n":10,"ms":20400,"text":""}""",
            """{"v":1,"t":"EXPLODE","sid":"abcdef01","seq":51,"run":1,"n":10,"ms":20400,"text":""}""",
            """{"v":1,"t":"RESULT","sid":"abcdef01","seq":52,"run":1,"n":7,"ms":14000,"text":""}""",
            """{"v":1,"t":"RESULT","sid":"abcdef01","seq":53,"run":1,"n":10,"ms":100,"text":""}""",
            """{"v":1,"t":"RESULT","sid":"abcdef01","seq":54,"run":1,"n":10,"ms":9999999,"text":""}""",
            """{"v":1,"t":"RESULT","sid":"zzzzzzzz","seq":55,"run":1,"n":10,"ms":20400,"text":""}""",
            """{"v":1,"t":"RESULT","sid":"abcdef01","seq":-4,"run":1,"n":10,"ms":20400,"text":""}""",
            """{"v":1,"t":"RESULT","sid":"abcdef01","seq":56,"run":1,"n":10,"ms":20400,"text":"<script>"}""",
            Frame("RESULT", "11111111", 60, 1, 10, 20_400).encode()      // another session
        )
        bad.forEach { w.controller.onLine(it) }
        assertEquals(before + bad.size, w.controller.rejected)
        assertTrue(w.controller.results.isEmpty())
        assertNull(Frame.parse(Frame("START", "abcdef01", 1, 1, 7).encode()))
        assertNotNull(Frame.parse(Frame("START", "abcdef01", 1, 1, 3).encode()))
    }

    @Test fun aReplayedSequenceNumberIsStale() {
        val w = Wire()
        runToReady(w)
        val replay = Frame("STATE", "abcdef01", 1, 1, 0, 0, "TIMING").encode()
        w.controller.onLine(replay)
        assertEquals(RunPhase.READY, w.controller.phase)
    }

    @Test fun stationRefusalAndCancelAreExplicit() {
        val w = Wire()
        w.connect()
        w.camera.reason = "camera_off"
        w.controller.startRun(10); w.pump()
        assertEquals(RunPhase.FAILED, w.controller.phase)
        assertTrue(w.controller.message.contains("camera off"))
        w.camera.reason = null
        w.controller.startRun(10); w.pump()
        w.controller.cancelRun(); w.pump()
        assertEquals(RunPhase.CANCELLED, w.controller.phase)
        assertEquals(1, w.camera.cancelled)
        // A result that was already on its way is not used.
        w.toController += Frame("RESULT", "abcdef01", 90, w.controller.run, 10, 20_400).encode(); w.pump()
        assertTrue(w.controller.results.isEmpty())
    }

    @Test fun anInterruptedCameraAbortsTheRunOnBothSides() {
        val w = Wire()
        runToReady(w)
        w.station.cameraStopped("camera_stopped"); w.pump()
        assertEquals(RunPhase.INTERRUPTED, w.controller.phase)
        assertTrue(w.controller.results.isEmpty())
        // The station will not deliver anything for that run later.
        w.station.cameraComplete(periods); w.pump()
        assertTrue(w.controller.results.isEmpty())
    }

    @Test fun implausibleCameraTimingIsDiscardedAtTheStation() {
        val w = Wire()
        runToReady(w)
        w.station.cameraComplete(List(10) { 0.01 }); w.pump()
        assertTrue(w.controller.results.isEmpty())
        assertEquals(RunPhase.INTERRUPTED, w.controller.phase)
    }

    @Test fun aNewLearnerSessionResetsTheStationAndNeedsConfirmation() {
        val w = Wire()
        runToReady(w)
        val other = DuoController(w.clock, { w.toStation += it; true }, { "deadbeef" })
        w.station.linkUp(); other.linkUp(); w.pump()
        assertTrue(w.station.awaitingConfirm)
        assertFalse(w.station.confirmed)
        assertEquals(1, w.camera.cancelled)
    }

    @Test fun lastConfirmedStatusStaysVisibleWithItsAge() {
        val w = Wire()
        runToReady(w)
        w.station.cameraTiming(3); w.pump()
        w.clock.now += 5_000
        w.disconnect()
        assertTrue(w.controller.statusLine, w.controller.statusLine.contains("Last confirmed: timing on the camera station, 5 seconds ago"))
    }

    @Test fun aSilentStationIsFlaggedThenDropped() {
        val w = Wire()
        w.connect()
        w.clock.now += 8_000; w.controller.tick()
        assertTrue(w.controller.message.contains("No news"))
        w.clock.now += 13_000; w.controller.tick()
        assertEquals(Link.DOWN, w.controller.link)
    }

    @Test fun goNeedsAReadyCameraAndIsIdempotentOnDuplicateDelivery() {
        val w = Wire()
        w.connect()
        w.controller.startRun(10); w.pump()
        assertFalse(w.controller.goRun())                      // not ready yet
        w.station.cameraReady(); w.pump()
        w.dropToController = 1                                  // the GO acknowledgement is lost
        w.controller.goRun(); w.pump()
        assertEquals(RunPhase.GOING, w.controller.phase)
        w.advance(1_600)                                        // GO is repeated, station acknowledges again
        assertEquals(RunPhase.TIMING, w.controller.phase)
        assertEquals(1, w.camera.went + 0)                      // timing started once on the camera
    }

    @Test fun threeSwingPracticeIsSupportedAndOtherCountsAreNot() {
        val w = Wire()
        w.connect()
        assertFalse(w.controller.startRun(5))
        assertTrue(w.controller.startRun(3)); w.pump()
        w.station.cameraComplete(List(3) { 1.0 }); w.pump()
        assertEquals(3_000L, w.controller.results.single().ms)
    }

    @Test fun cannotStartTwoRunsAtOnce() {
        val w = Wire()
        w.connect()
        assertTrue(w.controller.startRun(10))
        assertFalse(w.controller.startRun(10))
        w.pump()
        assertEquals(1, w.camera.begun)
    }
}
