package org.plotback.lab.domain

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

data class Sample(val timeNs: Long, val position: Double)

sealed interface Event {
    data object Interrupted : Event
    data class Cycle(val seconds: Double) : Event
}

/** An accepted period always lies between two rising crossings in one clean segment. */
class CycleDetector(private val maxGapNs: Long = 100_000_000L) {
    private var previous: Sample? = null
    private var crossingNs: Long? = null
    private var latestNs: Long? = null
    private var armed = false

    fun interrupt() {
        previous = null
        crossingNs = null
        armed = false
    }

    fun add(sample: Sample): Event? {
        val latest = latestNs
        if (sample.timeNs < 0 || (latest != null && sample.timeNs <= latest)) {
            interrupt()
            return Event.Interrupted
        }
        latestNs = sample.timeNs
        if (!sample.position.isFinite()) {
            interrupt()
            return Event.Interrupted
        }
        val last = previous
        if (last != null && sample.timeNs - last.timeNs > maxGapNs) {
            interrupt()
            return Event.Interrupted
        }
        previous = sample
        // Inputs use normalized displacement. Require a return excursion before rearming.
        if (sample.position < -0.1) armed = true
        if (!armed || last == null || last.position >= 0 || sample.position < 0) return null

        armed = false
        val fraction = -last.position / (sample.position - last.position)
        val now = last.timeNs + ((sample.timeNs - last.timeNs) * fraction).toLong()
        val start = crossingNs
        crossingNs = now
        return start?.let { Event.Cycle((now - it) / 1e9) }
    }
}

data class Observation(val lengthCm: Int, val periods: List<Double>) {
    init {
        require(lengthCm > 0 && periods.size == 10 && periods.all { it.isFinite() && it > 0 })
    }
    val total = periods.sum()
    val period = total / periods.size
    val squared = period * period
}

/** Ideal small-angle pendulum sampled at 50 Hz. Only the simulator knows this model. */
class SimulatedPendulum(lengthCm: Int) {
    init { require(lengthCm > 0) }
    private val period = 2 * PI * sqrt(lengthCm / 100.0 / 9.81)

    fun sample(index: Long): Sample {
        val time = index * 20_000_000L
        return Sample(time, sin(2 * PI * time / 1e9 / period - PI / 2))
    }
}

fun estimateLength(short: Observation, long: Observation, seconds: Double): Double {
    require(short.lengthCm < long.lengthCm && short.period < long.period)
    require(seconds.isFinite() && seconds in short.period..long.period)
    val fraction = (seconds * seconds - short.squared) / (long.squared - short.squared)
    return short.lengthCm + fraction * (long.lengthCm - short.lengthCm)
}
