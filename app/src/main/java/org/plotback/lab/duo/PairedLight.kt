package org.plotback.lab.duo

import androidx.compose.runtime.*
import java.util.UUID

/** A is the room reference, B is the treatment. No shared clock or common sensor gain assumed. */
data class LuxPair(val room: Double, val experimental: Double)
data class LightComparison(val baseline: LuxPair, val after: LuxPair) {
    val roomPercent = change(baseline.room, after.room)
    val experimentalPercent = change(baseline.experimental, after.experimental)
    private fun change(before: Double, now: Double) =
        if (before <= 0) null else (100 * (now / before - 1)).takeIf { it.isFinite() }
}

internal enum class LightPhase { OFF, BASE, SAMPLE, CHANGE, DONE, FAILED }

/** Optional line extension. Only B can invite, after local consent on an already confirmed socket.
 * Sensor event times and deadlines are local. The controller bounds the entire round trip.
 */
internal class PairedLight(
    private val station: Boolean, private val now: () -> Long, private val send: (String) -> Boolean
) {
    var phase by mutableStateOf(LightPhase.OFF)
        private set
    var result by mutableStateOf<LightComparison?>(null)
        private set
    private var token = ""
    private var started = 0L
    private var baseline: LuxPair? = null
    private var mine: Double? = null
    private var remote: Double? = null
    private var round = 0
    private val used = mutableSetOf<String>()
    val active get() = phase in setOf(LightPhase.BASE, LightPhase.CHANGE, LightPhase.SAMPLE)

    private fun emit(action: String): Boolean {
        if (send("L1 $token $action")) return true
        phase = LightPhase.FAILED
        return false
    }

    fun invite() {
        if (!station || active) return
        open(UUID.randomUUID().toString().take(12))
        emit("INVITE")
    }

    private fun open(id: String) {
        used += id
        token = id
        phase = LightPhase.BASE
        result = null
        baseline = null
        round = 0
    }

    fun cancel(notify: Boolean = true) {
        if (notify && active) emit("STOP")
        phase = LightPhase.OFF
        token = ""
        result = null
    }

    fun fail() {
        if (active) {
            phase = LightPhase.FAILED
            emit("STOP")
        }
    }

    fun capture() {
        if (phase != LightPhase.BASE && phase != LightPhase.CHANGE) return
        round++
        mine = null
        remote = null
        started = now()
        phase = LightPhase.SAMPLE
        if (!station) emit("TAKE $round")
    }

    fun tick() {
        if (phase == LightPhase.SAMPLE && now() - started !in 0..5000) fail()
    }

    fun sensor(lux: Double, eventMs: Long) {
        tick()
        if (phase != LightPhase.SAMPLE || mine != null || !valid(lux) ||
            eventMs < started || now() - eventMs !in 0..1000) return
        mine = lux
        if (station) {
            phase = if (round == 1) LightPhase.CHANGE else LightPhase.DONE
            emit("VALUE $round $lux")
        } else combine()
    }

    private fun valid(lux: Double) = lux in 0.0..1_000_000.0

    fun receive(line: String) {
        if (line.length > 90) return
        val p = line.split(" ")
        if (p.size !in 3..5 || p[0] != "L1") return
        val id = p[1]
        if (!station && p[2] == "INVITE" && p.size == 3 && !active && id !in used &&
            id.matches(Regex("[a-f0-9]{8}-[a-f0-9]{3}"))) {
            open(id)
            return
        }
        if (token.isEmpty() || id != token) return
        tick()
        when (p[2]) {
            "STOP" -> if (active) phase = LightPhase.FAILED
            "TAKE" -> if (station && p.size == 4 && p[3] == (round + 1).toString()) capture()
            "VALUE" -> if (!station && phase == LightPhase.SAMPLE && p.size == 5 && remote == null && p[3] == round.toString()) {
                remote = p[4].toDoubleOrNull()?.takeIf(::valid) ?: return
                combine()
            }
        }
    }

    private fun combine() {
        val pair = LuxPair(mine ?: return, remote ?: return)
        val before = baseline
        if (before == null) {
            baseline = pair
            phase = LightPhase.CHANGE
        } else {
            result = LightComparison(before, pair)
            phase = LightPhase.DONE
        }
    }
}
