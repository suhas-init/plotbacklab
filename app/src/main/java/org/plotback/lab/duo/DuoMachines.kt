package org.plotback.lab.duo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.plotback.lab.domain.MonotonicClock
import org.plotback.lab.domain.en
import org.plotback.lab.domain.tx

internal enum class Link { DOWN, HANDSHAKE, UP }

internal enum class RunPhase(val terminal: Boolean, private val english: String) {
    NONE(true, en("No run")), STARTING(false, en("Waiting for the camera station to accept")), ARMED(false, en("Camera starting")),
    READY(false, en("Camera ready. Press Go, then release the bob")),
    GOING(false, en("Starting the timing")), TIMING(false, en("Timing on the camera station")),
    CANCELLING(false, en("Cancelling")), CANCELLED(true, en("Cancelled")), DONE(true, en("Timing received")),
    INTERRUPTED(true, en("Interrupted. This run is not used")), FAILED(true, en("No answer from the camera station"));
    val text: String get() = tx(english)
}

/**
 * The learner's phone. It never measures: it asks the station for a run, hears readiness, and
 * accepts one completed timing per run id. A run that was in flight when the link dropped is
 * invalid for good, even if the station finishes it later.
 */
internal class DuoController(
    private val clock: MonotonicClock, private val send: (String) -> Boolean,
    private val newSid: () -> String = { java.util.UUID.randomUUID().toString().take(8).replace("-", "a") }
) {
    var link by mutableStateOf(Link.DOWN)
        private set
    var phase by mutableStateOf(RunPhase.NONE)
        private set
    var message by mutableStateOf(tx("Not connected."))
        private set
    var results by mutableStateOf(emptyList<DuoResult>())
        private set
    var cyclesSoFar by mutableIntStateOf(0)
        private set
    var rejected by mutableIntStateOf(0)
        private set
    var run = 0
        private set
    var requestedCycles = 10
        private set
    /** Last status the station confirmed, kept visible with its age. */
    var lastConfirmed by mutableStateOf("")
        private set
    private var lastConfirmedAt = -1L
    private var sid: String? = null
    private var seq = 0L
    private var remoteSeq = 0L
    private var lastRx = 0L
    private var handshakeAt = 0L
    private var sentAt = 0L
    private var attempts = 0
    private var stale = false
    /** Runs invalidated by a dropped link. A late result for these is acknowledged and ignored. */
    private val invalid = mutableSetOf<Int>()

    val ageSeconds: Long? get() = if (lastConfirmedAt < 0) null else (clock.elapsedMs() - lastConfirmedAt) / 1000
    val statusLine: String get() = buildString {
        append(message)
        if (lastConfirmed.isNotEmpty()) append(tx(" Last confirmed: %s, %s seconds ago.", lastConfirmed, ageSeconds ?: 0))
    }
    val busy get() = !phase.terminal

    private fun emit(type: String, run: Int = 0, n: Int = 0, ms: Long = 0, text: String = ""): Boolean {
        val id = sid ?: return false
        return send(Frame(type, id, ++seq, run, n, ms, text).encode())
    }

    fun linkUp() {
        if (sid == null) sid = newSid()
        seq = 0; remoteSeq = 0
        link = Link.HANDSHAKE
        handshakeAt = clock.elapsedMs(); lastRx = handshakeAt
        message = tx("Connected. Waiting for the camera station to confirm.")
        emit("HELLO")
    }

    fun linkDown(reason: String = tx("The connection was lost.")) {
        link = Link.DOWN
        if (busy) {
            invalid += run
            phase = RunPhase.INTERRUPTED
            message = tx("%s The run in progress is not used. Reconnect and start a new run.", reason)
        } else message = reason
    }

    fun startRun(cycles: Int): Boolean {
        if (link != Link.UP || busy || cycles !in Frame.CYCLES) return false
        run++
        requestedCycles = cycles
        phase = RunPhase.STARTING
        attempts = 1; sentAt = clock.elapsedMs(); cyclesSoFar = 0
        message = tx("Asking the camera station to start a %s swing run.", cycles)
        return emit("START", run, cycles)
    }

    /** The camera is steady. Ask the station to start timing, then the learner releases the bob. */
    fun goRun(): Boolean {
        if (link != Link.UP || phase != RunPhase.READY) return false
        phase = RunPhase.GOING
        attempts = 1; sentAt = clock.elapsedMs()
        message = tx("Starting the timing. Release the bob.")
        return emit("GO", run)
    }

    fun cancelRun() {
        if (!busy || link != Link.UP || phase == RunPhase.CANCELLING) return
        phase = RunPhase.CANCELLING
        attempts = 1; sentAt = clock.elapsedMs()
        message = tx("Cancelling this run.")
        emit("CANCEL", run)
    }

    /** Called about once a second by the owner. Retries unanswered requests and flags a silent station. */
    fun tick() {
        val now = clock.elapsedMs()
        when {
            link == Link.HANDSHAKE && now - handshakeAt > 45_000 -> {
                link = Link.DOWN; message = tx("The camera station did not confirm in time.")
            }
            link == Link.UP && now - lastRx > 7_000 && !stale -> {
                stale = true
                message = tx("No news from the camera station.")
            }
            link == Link.UP && now - lastRx > 20_000 -> linkDown(tx("The camera station stopped answering."))
        }
        if (link != Link.UP) return
        if ((phase == RunPhase.STARTING || phase == RunPhase.GOING || phase == RunPhase.CANCELLING) && now - sentAt >= RETRY_MS) {
            if (attempts >= MAX_ATTEMPTS) {
                invalid += run
                phase = RunPhase.FAILED
                message = tx("The camera station did not answer. This run is not used.")
            } else {
                attempts++; sentAt = now
                when (phase) {
                    RunPhase.STARTING -> emit("START", run, requestedCycles)
                    RunPhase.GOING -> emit("GO", run)
                    else -> emit("CANCEL", run)
                }
            }
        }
    }

    fun onLine(line: String) {
        val f = Frame.parse(line)
        if (f == null) { rejected++; return }
        if (f.sid != sid || f.seq <= remoteSeq) { rejected++; return }
        remoteSeq = f.seq
        lastRx = clock.elapsedMs()
        stale = false
        when (f.t) {
            "HELLO_ACK" -> if (link == Link.HANDSHAKE) { link = Link.UP; message = tx("Camera station connected.") }
            "START_ACK" -> if (f.run == run && phase == RunPhase.STARTING) {
                phase = RunPhase.ARMED; message = tx("Camera station accepted. Camera starting.")
                confirmed("accepted")
            }
            "GO_ACK" -> if (f.run == run && phase == RunPhase.GOING) {
                phase = RunPhase.TIMING; message = tx("Timing. Release the bob.")
                confirmed(tx("timing started"))
            }
            "START_REJECT" -> if (f.run == run && (phase == RunPhase.STARTING || phase == RunPhase.GOING)) {
                phase = RunPhase.FAILED
                message = tx("The camera station could not continue: %s.", f.text.replace('_', ' '))
            }
            "STATE" -> if (f.run == run && busy && f.text in setOf("READY", "TIMING")) {
                val next = RunPhase.valueOf(f.text)
                if (next.ordinal > phase.ordinal) phase = next
                cyclesSoFar = f.n
                message = phase.text + "."
                confirmed(phase.text.lowercase())
            }
            "INTERRUPTED" -> if (f.run == run && busy) {
                invalid += run
                phase = RunPhase.INTERRUPTED
                message = tx("The camera station was interrupted (%s). This run is not used.", f.text.replace('_', ' '))
            }
            "CANCEL_ACK" -> if (f.run == run && phase == RunPhase.CANCELLING) {
                phase = RunPhase.CANCELLED; message = tx("Run cancelled.")
            }
            "RESULT" -> onResult(f)
        }
    }

    private fun onResult(f: Frame) {
        // Always acknowledge so the station stops resending. Only a live, unsaved run is kept.
        emit("RESULT_ACK", f.run)
        when {
            results.any { it.run == f.run } -> Unit
            f.run in invalid || phase == RunPhase.CANCELLING || phase == RunPhase.CANCELLED && f.run == run -> {
                message = tx("A timing arrived for a run that was already cancelled or interrupted. It was not used.")
            }
            f.run == run && busy && f.n == requestedCycles -> {
                results = results + DuoResult(f.run, f.n, f.ms)
                phase = RunPhase.DONE
                message = tx("Timing received: %s swings in %s seconds.", f.n, "%.2f".format(java.util.Locale.US, f.ms / 1000.0))
                confirmed(tx("timing received"))
            }
            else -> rejected++
        }
    }

    private fun confirmed(text: String) {
        lastConfirmed = text
        lastConfirmedAt = clock.elapsedMs()
    }

    companion object {
        const val RETRY_MS = 1_500L
        const val MAX_ATTEMPTS = 3
    }
}

/** What the station needs from the camera route. Implemented by the Compose host. */
internal interface StationCamera {
    /** Starts a run if possible. Returns null on success or a short reason such as camera_off. */
    fun begin(cycles: Int): String?
    /** Starts timing once the target is steady. False if the camera is not ready. */
    fun go(): Boolean
    fun cancel()
}

/**
 * The fixed camera phone. It owns timing: results come from its own monotonic frame times. It
 * resends an unacknowledged result, and drops an in-flight run on any disconnect.
 */
internal class DuoStation(
    private val clock: MonotonicClock, private val send: (String) -> Boolean, private val camera: StationCamera
) {
    var link by mutableStateOf(Link.DOWN)
        private set
    var awaitingConfirm by mutableStateOf(false)
        private set
    var confirmed by mutableStateOf(false)
        private set
    var phase by mutableStateOf("IDLE")
        private set
    var message by mutableStateOf(tx("Waiting for the learner's phone."))
        private set
    var run = 0
        private set
    var rejected by mutableIntStateOf(0)
        private set
    private var peerSid: String? = null
    private var seq = 0L
    private var remoteSeq = 0L
    private var cycles = 0
    private var pending: Frame? = null
    private var pendingSentAt = 0L
    private var lastState = 0L
    private var lastRun = 0
    private var went = 0

    private fun emit(type: String, run: Int = 0, n: Int = 0, ms: Long = 0, text: String = ""): Boolean {
        val id = peerSid ?: return false
        return send(Frame(type, id, ++seq, run, n, ms, text).encode())
    }

    private val inFlight get() = phase != "IDLE"

    fun linkUp() {
        link = Link.HANDSHAKE
        seq = 0; remoteSeq = 0
        message = tx("Connected. Waiting for the learner's phone.")
    }

    fun linkDown() {
        link = Link.DOWN
        if (inFlight) abort("link_lost")
        message = tx("The learner's phone disconnected.")
    }

    private fun abort(why: String) {
        camera.cancel()
        phase = "IDLE"
        cycles = 0
        if (link == Link.UP) emit("INTERRUPTED", run, text = why)
    }

    fun confirmPeer() {
        if (!awaitingConfirm) return
        awaitingConfirm = false; confirmed = true; link = Link.UP
        message = tx("Learner's phone allowed.")
        emit("HELLO_ACK"); announce()
    }

    fun rejectPeer() {
        awaitingConfirm = false; confirmed = false; peerSid = null; link = Link.DOWN
        message = tx("Learner's phone was not allowed.")
    }

    private fun announce() { emit("STATE", run, cycles, text = phase); lastState = clock.elapsedMs() }

    fun onLine(line: String) {
        val f = Frame.parse(line)
        if (f == null) { rejected++; return }
        if (f.t == "HELLO") { onHello(f); return }
        if (!confirmed || f.sid != peerSid || f.seq <= remoteSeq) { rejected++; return }
        remoteSeq = f.seq
        when (f.t) {
            "START" -> onStart(f)
            "GO" -> when {
                f.run == run && (phase == "TIMING" || went == run) -> emit("GO_ACK", run)
                f.run == run && phase == "READY" ->
                    if (camera.go()) { went = run; emit("GO_ACK", run); message = tx("Timing run %s.", run) }
                    else emit("START_REJECT", run, text = "not_ready")
                else -> rejected++
            }
            "CANCEL" -> if (f.run == run) {
                if (inFlight) { camera.cancel(); phase = "IDLE"; cycles = 0 }
                pending = null
                emit("CANCEL_ACK", run); message = tx("Run cancelled.")
            } else rejected++
            "RESULT_ACK" -> if (pending?.run == f.run) { pending = null; message = tx("Timing delivered.") }
            else -> rejected++
        }
    }

    private fun onHello(f: Frame) {
        remoteSeq = f.seq
        if (f.sid != peerSid) {
            // A different learner session: nothing from the old one carries over.
            if (inFlight) { camera.cancel(); phase = "IDLE" }
            peerSid = f.sid; confirmed = false; pending = null; run = 0; lastRun = 0
        }
        if (confirmed) {
            link = Link.UP
            emit("HELLO_ACK"); announce()
            pending?.let { emit("RESULT", it.run, it.n, it.ms); pendingSentAt = clock.elapsedMs() }
        } else {
            awaitingConfirm = true
            message = tx("A learner's phone wants to use this camera. Allow it?")
        }
    }

    private fun onStart(f: Frame) {
        when {
            f.run == run && inFlight -> emit("START_ACK", run)                 // duplicate delivery: idempotent
            f.run <= lastRun -> rejected++                                      // stale
            inFlight -> emit("START_REJECT", f.run, text = "already_running")
            else -> {
                val why = camera.begin(f.n)
                if (why != null) { emit("START_REJECT", f.run, text = why); lastRun = f.run; return }
                run = f.run; lastRun = f.run; cycles = 0; phase = "ARMED"; pending = null
                emit("START_ACK", run)
                message = tx("Run %s started. Waiting for the bob.", run)
            }
        }
    }

    // ---- Camera events, from the host ----------------------------------------------------------

    fun cameraReady() {
        if (phase == "ARMED") { phase = "READY"; announce() }
    }

    fun cameraTiming(count: Int) {
        if (phase == "TIMING" && count == cycles) return
        if (phase == "READY" || phase == "ARMED" || phase == "TIMING") { phase = "TIMING"; cycles = count; announce() }
    }

    /** [periods] are single-cycle durations in seconds taken from camera frame times. */
    fun cameraComplete(periods: List<Double>) {
        if (!inFlight) return
        val total = periods.sum()
        val ms = Math.round(total * 1000)
        val n = periods.size
        phase = "IDLE"
        if (!total.isFinite() || n !in Frame.CYCLES || ms / n !in 300..10_000) {
            if (link == Link.UP) emit("INTERRUPTED", run, text = "implausible_timing")
            message = tx("The timing was not plausible and was discarded.")
            return
        }
        pending = Frame("RESULT", peerSid ?: return, 0, run, n, ms)
        message = tx("Run %s complete. Sending the timing.", run)
        if (link == Link.UP) { emit("RESULT", run, n, ms); pendingSentAt = clock.elapsedMs() }
    }

    fun cameraStopped(why: String = "camera_stopped") {
        if (inFlight) { phase = "IDLE"; if (link == Link.UP) emit("INTERRUPTED", run, text = why); message = tx("The camera stopped. The run was not used.") }
    }

    fun tick() {
        if (link != Link.UP) return
        val now = clock.elapsedMs()
        pending?.let { if (now - pendingSentAt >= RESEND_MS) { emit("RESULT", it.run, it.n, it.ms); pendingSentAt = now } }
        if (now - lastState >= 2_000) announce()
    }

    val hasUndelivered get() = pending != null

    companion object { const val RESEND_MS = 2_000L }
}
