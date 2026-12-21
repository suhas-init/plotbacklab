package org.plotback.lab.duo

import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.plotback.lab.domain.MonotonicClock

/** Two queues replace RFCOMM. All state transitions, wire parsing and resends run in the app classes. */
private class BenchLink : MonotonicClock, StationCamera {
    private var time = 0L
    override fun elapsedMs() = time
    private var starts = 0
    override fun begin(cycles: Int): String? { starts++; return null }
    override fun go() = true
    override fun cancel() {}
    private val outgoing = ArrayDeque<String>()
    private val incoming = ArrayDeque<String>()
    private fun controller(id: String) = DuoController(this, { outgoing.add(it) }, { id })
    var c = controller("abcdef01")
    val s = DuoStation(this, { incoming.add(it) }, this)
    val trace = JSONArray()
    private fun log(event: String, seq: Long = 0) {
        trace.put(JSONArray(listOf(time, event, seq, c.run, c.link.name, c.phase.name, s.link.name,
            s.phase, s.confirmed, s.hasUndelivered, c.results.lastOrNull()?.run ?: 0)))
    }

    private fun deliver(queue: ArrayDeque<String>, toStation: Boolean, drop: String?) {
        val line = queue.removeFirst()
        val frame = checkNotNull(Frame.parse(line))
        val event = when {
            drop == frame.t -> "DROP"
            toStation -> { s.onLine(line); "C" }
            else -> { c.onLine(line); "S" }
        }
        log("$event ${frame.t}", frame.seq)
    }

    fun pump(drop: String? = null) {
        var guard = 0
        while (incoming.isNotEmpty() || outgoing.isNotEmpty()) {
            check(++guard <= 40)
            if (outgoing.isNotEmpty()) deliver(outgoing, true, drop)
            if (incoming.isNotEmpty()) deliver(incoming, false, drop)
        }
    }
    fun connect() {
        s.linkUp(); c.linkUp(); pump()
        if (s.awaitingConfirm) {
            check(!c.startRun(10))
            s.confirmPeer(); pump()
        }
        check(c.link == Link.UP && s.link == Link.UP && s.confirmed)
    }
    fun down() {
        incoming.clear(); outgoing.clear()
        c.linkDown(); s.linkDown(); log("DOWN")
    }
    fun tick(ms: Long, drop: String? = null) {
        time += ms; c.tick(); s.tick(); pump(drop)
    }
    fun start(drop: String? = null) { check(c.startRun(10)); pump(drop) }
    fun measure() {
        start(); s.cameraReady(); pump()
        check(c.goRun()); pump(); s.cameraTiming(4); pump()
        check(c.phase == RunPhase.TIMING)
    }
    fun finish(drop: String? = null) {
        // Ten supplied intervals. No physical elapsed time is inferred from the event log.
        time += 19_100
        s.cameraComplete(List(10) { 1.91 })
        pump(drop)
    }
    fun recover() {
        check(c.results.isEmpty())
        measure(); finish()
        check(c.run == 2)
    }
    fun assertStored() {
        check(c.results == listOf(DuoResult(c.run, 10, 19_100)))
        check(c.phase == RunPhase.DONE && !s.hasUndelivered)
    }
    fun disruption(kind: String) {
        connect()
        when (kind) {
            "lostStart" -> {
                start("START"); tick(1_500)
                check(c.phase == RunPhase.ARMED && starts == 1)
            }
            "noReply" -> {
                start("START"); repeat(3) { tick(1_500, "START") }
                check(c.phase == RunPhase.FAILED && starts == 0)
            }
            "duplicateStart" -> {
                start("START_ACK"); tick(1_500)
                check(c.phase == RunPhase.ARMED && starts == 1)
            }
            "silence" -> {
                measure(); time += 8_000; c.tick(); check(c.message.contains("No news"))
                time += 13_000; c.tick(); check(c.phase == RunPhase.INTERRUPTED && c.link == Link.DOWN)
            }
            "restart" -> {
                measure(); finish(); assertStored(); down()
                c = controller("deadbeef")
                s.linkUp(); c.linkUp(); pump()
                check(s.awaitingConfirm && !s.confirmed && c.results.isEmpty())
                s.confirmPeer(); pump(); check(c.link == Link.UP)
            }
            "cancel" -> {
                measure(); c.cancelRun(); pump()
                check(c.phase == RunPhase.CANCELLED)
                c.onLine(Frame("RESULT","abcdef01",90,1,10,19_100).encode())
            }
            "lateSequence" -> {
                measure(); s.cameraTiming(5); s.cameraTiming(6)
                val earlier = incoming.removeFirst()
                incoming += earlier
                pump()
                check(c.cyclesSoFar == 6 && c.rejected == 1)
            }
            "duplicateSequence" -> {
                measure(); s.cameraTiming(6); incoming += incoming.first()
                pump(); check(c.cyclesSoFar == 6 && c.rejected == 1)
            }
            "delayed" -> {
                measure(); s.cameraComplete(List(10) { 1.91 })
                time += 1_850; c.tick(); check(c.results.isEmpty()); pump(); assertStored(); return
            }
            "version", "badJson", "partial", "wrongSession", "invalidTiming", "wrongCount" -> {
                measure()
                val result = Frame("RESULT","abcdef01",59,1,10,19_100)
                val line = when (kind) {
                    "version" -> JSONObject(result.encode()).put("v",2).toString()
                    "badJson" -> "??"
                    "partial" -> result.encode().take(14)
                    "wrongSession" -> result.copy(sid = "abcdef02").encode()
                    "invalidTiming" -> result.copy(ms = 940).encode()
                    else -> result.copy(n = 3).encode()
                }
                c.onLine(line); check(c.rejected == 1)
            }
            "handshakeTimeout" -> {
                down(); c = controller("00000001"); s.linkUp(); c.linkUp(); pump()
                time += 45_001; c.tick(); check(c.link == Link.DOWN && s.awaitingConfirm)
            }
            "cameraStopped" -> {
                measure(); s.cameraStopped(); pump(); check(c.phase == RunPhase.INTERRUPTED)
            }
            else -> error("Unknown fault")
        }
        check(c.results.isEmpty())
    }
}

class DuoTraceTest {
    @Test fun replayAndFaults() {
        val traces = JSONObject()
        fun replay(name: String, scenario: BenchLink.() -> Unit) {
            with(BenchLink()) {
                connect(); measure(); scenario(); assertStored()
                traces.put(name, trace)
            }
        }
        replay("normal") { finish() }
        replay("lostResult") {
            finish("RESULT"); check(c.results.isEmpty() && s.hasUndelivered)
            tick(2_000)
        }
        replay("lostAck") {
            finish("RESULT_ACK"); check(c.results.size == 1 && s.hasUndelivered)
            tick(2_000)
        }
        replay("interrupted") {
            down(); check(c.phase == RunPhase.INTERRUPTED)
            connect(); recover()
        }
        replay("stale") {
            finish("RESULT"); down(); connect()
            check(c.phase == RunPhase.INTERRUPTED && !s.hasUndelivered)
            recover()
        }
        val checks = listOf("lostStart", "noReply", "duplicateStart", "silence", "restart",
            "cancel", "lateSequence", "duplicateSequence", "delayed", "version", "badJson",
            "partial", "wrongSession", "invalidTiming", "wrongCount", "handshakeTimeout", "cameraStopped")
        for (name in checks) BenchLink().disruption(name)
        File(requireNotNull(System.getProperty("duoOutput"))).writeText(JSONObject()
            .put("replays", traces).put("asserted", JSONArray(checks)).toString() + "\n")
    }
}
