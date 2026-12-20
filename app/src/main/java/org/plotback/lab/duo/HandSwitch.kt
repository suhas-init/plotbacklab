package org.plotback.lab.duo

import androidx.compose.runtime.*
import java.util.UUID

/** Optical switch, not pose detection. Require bright calibration, a sustained cover and release. */
internal enum class PageMove { NEXT, PREVIOUS }

internal class CoverDetector {
    private var bright = 0
    private var baseline = 0
    private var last = -1L
    private var start = 0L
    private var covered = 0
    private var released = 0
    private var cooldown = 0L
    var ready = false
        private set

    // Sample the fraction of the field in darkness, not just its centre.
    fun frame(ms: Long, mean: Int, darkPercent: Int): PageMove? {
        if (last >= 0 && ms <= last) return null
        if (ms - last > 350) {
            bright = 0
            covered = 0
            released = 0
            ready = false
        }
        last = ms
        if (ms < cooldown) return null
        if (!ready) {
            if (mean >= 75 && darkPercent <= 10) {
                baseline = if (bright == 0) mean else (baseline * 3 + mean) / 4
                ready = ++bright >= 10
            } else bright = 0
            return null
        }
        if (mean <= baseline / 3 && darkPercent >= 90) {
            if (covered++ == 0) start = ms
            released = 0
            return null
        }
        if (covered == 0) return null
        if (mean < baseline * 2 / 3 || darkPercent > 10) {
            if (ms - start > 2500) { ready = false; bright = 0; covered = 0 }
            return null
        }
        if (++released < 3) return null
        val duration = ms - start
        val valid = covered >= 4
        covered = 0
        released = 0
        cooldown = ms + 900
        if (!valid) return null
        return when (duration) {
            in 300..950 -> PageMove.NEXT
            in 1200..2500 -> PageMove.PREVIOUS
            else -> null
        }
    }
}

/** One invitation per confirmed connection turn. Only worksheet navigation crosses this channel. */
internal class HandLink(private val station: Boolean, private val send: (String) -> Boolean) {
    private var token = ""
    private var sequence = 0
    private val seen = mutableSetOf<String>()
    var invited by mutableStateOf(false)
        private set
    var active by mutableStateOf(false)
        private set
    var move: ((PageMove) -> Unit)? = null

    fun invite() {
        if (station || active || invited) return
        token = UUID.randomUUID().toString()
        sequence = 0
        invited = true
        if (!send("G1 $token ASK")) stop(false)
    }

    fun allow() {
        if (!station || !invited) return
        active = true
        invited = false
        if (!send("G1 $token OK")) stop(false)
    }

    fun emit(action: PageMove) {
        if (active && station && !send("G1 $token ${++sequence} $action")) stop(false)
    }

    fun stop(notify: Boolean = true) {
        val old = token
        token = ""
        invited = false
        active = false
        if (notify && old.isNotEmpty()) send("G1 $old END")
    }

    fun receive(line: String) {
        if (line.length !in 39..64) return
        val fields = line.split(' ')
        if (fields.size !in 3..4 || fields[0] != "G1") return
        val id = fields[1]
        if (id.length != 36 || runCatching { UUID.fromString(id).toString() }.getOrNull() != id) return
        if (station && !active && !invited && fields.size == 3 && fields[2] == "ASK" && seen.size < 128 && seen.add(id)) {
            token = id
            sequence = 0
            invited = true
        } else if (id == token) {
            when {
                fields.size == 3 && fields[2] == "END" -> stop(false)
                !station && invited && fields.size == 3 && fields[2] == "OK" -> { invited = false; active = true }
                !station && active && fields.size == 4 && fields[2].toIntOrNull() == sequence + 1 -> {
                    val event = PageMove.entries.find { it.name == fields[3] } ?: return
                    sequence++
                    move?.invoke(event)
                }
            }
        }
    }
}
