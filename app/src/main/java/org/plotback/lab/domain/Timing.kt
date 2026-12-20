package org.plotback.lab.domain

/** Monotonic milliseconds. Live intervals use this, never the wall clock. */
fun interface MonotonicClock {
    fun elapsedMs(): Long
}

/** Android elapsed realtime: keeps counting in sleep, resets only on reboot. */
object DeviceClock : MonotonicClock {
    override fun elapsedMs(): Long = android.os.SystemClock.elapsedRealtime()
}

sealed interface Interval {
    data class Completed(val ms: Long) : Interval {
        val seconds get() = ms / 1000.0
    }
    /** Not running, clock moved backwards, or the device restarted since the start. */
    data object Invalid : Interval
}

/**
 * One live interval at a time. A cancelled interval is counted apart from completed ones and
 * never becomes a partial result. [boot] identifies the current boot so a restored session
 * cannot finish an interval that began before a restart.
 */
class IntervalTimer(private val clock: MonotonicClock, private val boot: () -> Long = { 0L }) {
    private var startMs: Long? = null
    private var startBoot = 0L
    val running get() = startMs != null
    var cancelled = 0
        private set

    fun start(): Boolean {
        if (startMs != null) return false
        startMs = clock.elapsedMs()
        startBoot = boot()
        return true
    }

    fun elapsedMs(): Long? = startMs?.let { clock.elapsedMs() - it }

    fun stop(): Interval {
        val begin = startMs ?: return Interval.Invalid
        startMs = null
        if (boot() != startBoot) return Interval.Invalid
        val length = clock.elapsedMs() - begin
        return if (length < 0) Interval.Invalid else Interval.Completed(length)
    }

    fun cancel() {
        if (startMs != null) {
            startMs = null
            cancelled++
        }
    }
}

/** Strict reading of typed numbers. Rejects what a person could mean in two ways. */
object Strict {
    private val integer = Regex("""[0-9]{1,6}""")
    private val decimal = Regex("""[0-9]{1,7}(?:[.,][0-9]{1,6})?|[.,][0-9]{1,6}""")

    /** A whole number from 1 to [max], digits only. "10.0", "1e1", "+3" and "" are refused. */
    fun count(text: String, max: Int = 999): Int? {
        val t = text.trim()
        if (!integer.matches(t)) return null
        return t.toInt().takeIf { it in 1..max }
    }

    /**
     * A non-negative decimal with one separator. "1,500" is refused because it could be
     * one and a half or one thousand five hundred. Values above 1,000,000 are refused.
     */
    fun decimal(text: String): Double? {
        val t = text.trim()
        if (!decimal.matches(t)) return null
        val separator = t.indexOfFirst { it == '.' || it == ',' }
        if (separator >= 0 && t[separator] == ',' && t.length - separator - 1 == 3) return null
        return t.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it < 1_000_000 }
    }
}
