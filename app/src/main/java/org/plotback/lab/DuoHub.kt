package org.plotback.lab

import androidx.compose.runtime.*
import org.plotback.lab.domain.*
import org.plotback.lab.duo.*

internal enum class DuoRole { NONE, LEARNER, STATION }

/**
 * Screen-level state for PlotBack Duo. All protocol rules live in [DuoController] and [DuoStation];
 * this class only connects them to one link at a time, applies camera events, and turns an accepted
 * run into one immutable observation. It never touches camera frames.
 */
internal class DuoHub(private val clock: MonotonicClock = DeviceClock) {
    var hand by mutableStateOf<HandLink?>(null)
        private set
    var light by mutableStateOf<PairedLight?>(null)
        private set
    var savedLight by mutableStateOf<InvestigationDoc?>(null)
    var role by mutableStateOf(DuoRole.NONE)
        private set
    var notice by mutableStateOf("")
    var peerName by mutableStateOf("")
        private set
    var screenOpen by mutableStateOf(false)
    var cameraAllowed: () -> Boolean = { false }
    val lengthDraft = Draft()
    var metres by mutableStateOf<Double?>(null)
    var cycles by mutableIntStateOf(10)
    /** Set while the learner came here from the faulty-trial measure step. */
    var returnToFaulty by mutableStateOf(false)
    val accepted = mutableStateListOf<TimedObservation>()
    private val acceptedRuns = mutableSetOf<Int>()
    private var link by mutableStateOf<DuoLink?>(null)
    private var camera: CameraSession? = null
    private var lastCompleted: List<Double>? = null

    private val cameraBridge = object : StationCamera {
        override fun begin(cycles: Int): String? {
            val c = camera ?: return "camera_unavailable"
            if (hand?.active == true || hand?.invited == true) return "camera_unavailable"
            if (light?.active == true) return "light_in_progress"
            if (!screenOpen) return "station_screen_closed"
            if (!cameraAllowed()) return "camera_permission"
            c.chooseMotionMode(false)
            c.goal = cycles
            lastCompleted = c.completed
            c.trackerInterrupted = false; c.trackerReady = false; c.trackerRunning = false
            if (c.active) c.suspendCapture()
            c.start()
            return null
        }
        override fun go(): Boolean {
            val c = camera ?: return false
            if (!c.trackerReady) return false
            c.remoteStart++
            return true
        }
        override fun cancel() { camera?.suspendCapture() }
    }

    private val sender: (String) -> Boolean = { line -> link?.send(line) ?: false }
    var controller by mutableStateOf<DuoController?>(null)
        private set
    var station by mutableStateOf<DuoStation?>(null)
        private set

    fun chooseLearner() {
        if (role != DuoRole.NONE) return
        role = DuoRole.LEARNER
        controller = DuoController(clock, sender)
    }

    fun chooseStation(session: CameraSession) {
        if (role != DuoRole.NONE) return
        role = DuoRole.STATION
        camera = session
        session.prepare(LabPage.CAMERA)
        session.chooseMotionMode(false)
        station = DuoStation(clock, sender, cameraBridge)
    }

    fun changeRole() {
        disconnect()
        role = DuoRole.NONE; controller = null; station = null; camera = null; notice = ""
    }

    fun attach(next: DuoLink, name: String = next.peerName) {
        link?.close()
        link = next
        peerName = name
        hand = HandLink(role == DuoRole.STATION, sender)
        light = PairedLight(role == DuoRole.STATION, clock::elapsedMs, sender)
        next.onLine = { line ->
            if (link === next) {
                if (line.startsWith("L1 ") || line.startsWith("G1 ")) {
                    val allowed = controller?.let { it.link == Link.UP && !it.busy && !returnToFaulty } == true ||
                        station?.let { it.link == Link.UP && it.confirmed && it.phase == "IDLE" } == true
                    if (allowed && screenOpen) {
                        if (line.startsWith("G1 ")) {
                            if (light?.active != true && camera?.active != true) hand?.receive(line)
                        } else if (hand?.active != true && hand?.invited != true) light?.receive(line)
                    }
                } else {
                    controller?.onLine(line)
                    station?.onLine(line)
                }
            }
        }
        next.onDown = { if (link === next) { link = null; hand?.stop(false); hand = null; light = null; controller?.linkDown(); station?.linkDown() } }
        controller?.linkUp()
        station?.linkUp()
    }

    fun disconnect() {
        hand?.stop(false)
        hand = null
        light = null
        val l = link
        link = null
        l?.close()
        controller?.linkDown("Disconnected.")
        station?.linkDown()
    }

    val connected get() = link != null

    fun tick() {
        light?.tick()
        controller?.tick()
        station?.tick()
        station?.let { observeCamera(it) }
    }

    /** Applies the tracker's published state to the station machine. Safe to call repeatedly. */
    fun observeCamera(machine: DuoStation) {
        val c = camera ?: return
        val done = c.completed
        when {
            done.isNotEmpty() && done !== lastCompleted -> { lastCompleted = done; machine.cameraComplete(done) }
            c.trackerInterrupted -> machine.cameraStopped("tracking_interrupted")
            c.trackerRunning -> machine.cameraTiming(c.trackerCount)
            c.trackerReady -> machine.cameraReady()
            !c.active && machine.phase != "IDLE" && done === lastCompleted -> machine.cameraStopped("camera_stopped")
        }
    }

    /** Accepts one finished run, once, as a DUO observation. Repeating the call returns the same observation. */
    fun accept(result: DuoResult, length: Double?): TimedObservation? {
        val value = length ?: metres ?: return null
        if (!acceptedRuns.add(result.run)) return accepted.firstOrNull { it.id == "duo-${result.run}" }
        val observation = TimedObservation("duo-${result.run}", value, result.seconds, result.cycles, true, Provenance.DUO)
        accepted += observation
        return observation
    }

    fun clear() {
        savedLight = null
        changeRole()
        accepted.clear(); acceptedRuns.clear(); lengthDraft.reset(); metres = null; returnToFaulty = false
    }

    fun statusSummary(): String = when (role) {
        DuoRole.NONE -> "Two-phone pendulum. Choose whether this phone is the learner's phone or the camera station."
        DuoRole.LEARNER -> controller?.statusLine ?: ""
        DuoRole.STATION -> station?.message ?: ""
    }
}
