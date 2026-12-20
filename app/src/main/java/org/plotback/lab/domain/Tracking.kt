package org.plotback.lab.domain

import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.max

data class Target(val x: Double, val y: Double, val area: Int)
data class Detection(val target: Target? = null, val issue: String = "")

/** A single dark, compact object on a bright sheet. Coordinates follow display rotation. */
class TargetFinder {
    private val width = 96
    private val height = 72
    private val luminance = IntArray(width * height)
    private val dark = BooleanArray(width * height)
    private val queue = IntArray(dark.size)

    fun find(
        buffer: ByteBuffer, imageWidth: Int, imageHeight: Int,
        rowStride: Int, pixelStride: Int, rotation: Int
    ): Detection {
        var bright = 0
        var sum = 0
        for (y in 0 until height) {
            val row = buffer.position() + (y * imageHeight / height) * rowStride
            for (x in 0 until width) {
                val value = buffer.get(row + (x * imageWidth / width) * pixelStride).toInt() and 255
                luminance[y * width + x] = value
                sum += value
                if (value > 135) bright++
            }
        }
        if (bright < dark.size * .65) return Detection(issue = "Use a brighter, plain background.")
        // Adapt to exposure while requiring strong contrast against the plain sheet.
        val cutoff = (sum / dark.size - 76).coerceIn(65, 125)
        for (i in dark.indices) dark[i] = luminance[i] < cutoff
        var found: Target? = null
        for (seed in dark.indices) {
            if (!dark[seed]) continue
            var head = 0
            var tail = 0
            fun visit(i: Int) {
                if (dark[i]) {
                    queue[tail++] = i
                    dark[i] = false
                }
            }
            visit(seed)
            var sumX = 0
            var sumY = 0
            var left = width
            var right = 0
            var top = height
            var bottom = 0
            while (head < tail) {
                val i = queue[head++]
                val x = i % width
                val y = i / width
                sumX += x
                sumY += y
                left = minOf(left, x)
                right = maxOf(right, x)
                top = minOf(top, y)
                bottom = maxOf(bottom, y)
                if (x > 0) visit(i - 1)
                if (x + 1 < width) visit(i + 1)
                if (y > 0) visit(i - width)
                if (y + 1 < height) visit(i + width)
            }
            if (tail < 12) continue
            if (left < 2 || top < 2 || right >= width - 2 || bottom >= height - 2) {
                return Detection(issue = "Move back or clear dark objects at the edges.")
            }
            val w = right - left + 1
            val h = bottom - top + 1
            if (tail > 600 || w.toDouble() / h !in .35..2.8 || tail < .35 * w * h) {
                return Detection(issue = "Use a compact dark bob and a light thread.")
            }
            if (found != null) return Detection(issue = "Keep just one dark object in view.")
            val x = (sumX.toDouble() / tail + .5) / width
            val y = (sumY.toDouble() / tail + .5) / height
            found = when (rotation) {
                90 -> Target(1 - y, x, tail)
                180 -> Target(1 - x, 1 - y, tail)
                270 -> Target(y, 1 - x, tail)
                else -> Target(x, y, tail)
            }
        }
        return found?.let { Detection(it) } ?: Detection(issue = "Bring a dark object into view.")
    }
}

data class Tracking(
    val message: String = "Waiting for camera frames…",
    val ready: Boolean = false,
    val running: Boolean = false,
    val periods: List<Double> = emptyList(),
    val interrupted: Boolean = false,
    val breaks: List<TrackingBreak> = emptyList()
)

data class TrackingBreak(val timeNs: Long, val count: Int, val reason: String)

/** Only practice carries confirmed periods into a fresh segment. No period crosses a break. */
class MotionTrial(
    private val goal: Int = 10,
    private val practice: Boolean = false,
    previousPractice: Tracking = Tracking()
) {
    init { require(goal == 3 || goal == 10) }

    private var rest: Target? = null
    private var stableSince = 0L
    private var previous: Target? = null
    private var lastTime = -1L
    private val detector = CycleDetector()
    private var primed = false
    private var leftSeen = false
    private var rightSeen = false
    private var lastMotion = 0L
    private var stationarySince = 0L
    private var anchorX = Double.NaN
    private var state = if (practice) Tracking(periods = previousPractice.periods, breaks = previousPractice.breaks)
        else Tracking()
    private var previousPeriod: Double? = null

    @Synchronized
    fun snapshot() = state

    @Synchronized
    fun start(): Tracking {
        if (state.ready && state.periods.size < goal) {
            state = state.copy(message = "Release gently. Keep both ends of the swing in view.",
                ready = false, running = true)
            lastMotion = lastTime
        }
        return state
    }

    @Synchronized
    fun frame(time: Long, detection: Detection): Tracking {
        if (state.interrupted || state.periods.size == goal) return state
        val target = detection.target?.takeIf { it.x.isFinite() && it.y.isFinite() && it.area > 0 }
        val gap = time < 0 || lastTime >= 0 && (time <= lastTime || time - lastTime > 100_000_000L)
        lastTime = time
        val prior = previous
        previous = target
        if (target == null || gap) {
            rest = null
            val issue = if (gap) "Frame timing interrupted." else detection.issue.ifBlank { "Could not see the bob." }
            if (state.running) return interrupt(issue)
            state = state.copy(message = issue, ready = false)
            return state
        }
        val center = rest
        if (!state.running) {
            if (center == null || abs(center.x - target.x) > .022 || abs(center.y - target.y) > .022 ||
                target.area.toDouble() !in center.area * .75..center.area * 1.25) {
                rest = target
                stableSince = time
            }
            val margin = if (state.ready) .02 else 0.0
            val aligned = abs(target.x - .5) <= .20 + margin && abs(target.y - .5) <= .35 + margin &&
                target.area in (if (state.ready) 16..460 else 20..420)
            val ready = aligned && time - stableSince >= 600_000_000L
            val message = when {
                ready -> "Target centered and steady. Calibration complete. Ready to time $goal swings."
                time - stableSince < 240_000_000L -> "Bob detected. Hold still."
                target.area < 20 -> "Bob too small. Move closer."
                target.area > 420 -> "Bob too large. Move farther away."
                target.x < .3 -> "Object on the left. Aim the camera farther left."
                target.x > .7 -> "Object on the right. Aim the camera farther right."
                target.y < .15 -> "Object near the top. Aim higher."
                target.y > .85 -> "Object near the bottom. Aim lower."
                else -> "Hold the object still at its resting position."
            }
            state = state.copy(message = message, ready = ready)
            return state
        }
        requireNotNull(center)
        val offset = target.x - center.x
        if (target.area.toDouble() !in center.area * .65..center.area * 1.45 || abs(target.y - center.y) > .15 ||
            prior == null || abs(target.x - prior.x) > .18 || time - lastMotion > 8_000_000_000L) {
            return interrupt("Motion unclear. Check the support, object and lighting.")
        }
        if (offset < -.055) leftSeen = true
        if (offset > .055) rightSeen = true
        if (!primed) {
            if (!leftSeen || !rightSeen) return state
            primed = true
            lastMotion = time
            state = state.copy(message = "Both sides seen. Waiting for a full swing.")
        }
        if (!anchorX.isFinite() || abs(target.x - anchorX) > .004) {
            stationarySince = time
            anchorX = target.x
        } else if (time - stationarySince >= 500_000_000L) {
            return interrupt("Movement stopped. Check the camera and let the bob rest.")
        }
        when (val event = detector.add(Sample(time, offset / .25))) {
            Event.Interrupted -> return interrupt("Frame timing interrupted.")
            is Event.Cycle -> {
                val priorPeriod = previousPeriod
                if (!leftSeen || !rightSeen || event.seconds !in .45..3.0 ||
                    (priorPeriod != null && abs(event.seconds - priorPeriod) > max(.12, priorPeriod * .15))) {
                    return interrupt("Timing changed too much. Try a steady swing.")
                }
                lastMotion = time
                previousPeriod = event.seconds
                val periods = state.periods + event.seconds
                val complete = periods.size == goal
                state = state.copy(message = if (complete) "$goal swings complete." else "Tracking…",
                    running = !complete, periods = periods)
                leftSeen = false
                rightSeen = false
            }
            null -> Unit
        }
        return state
    }

    private fun interrupt(reason: String): Tracking {
        detector.interrupt()
        previousPeriod = null
        rest = null
        previous = null
        primed = false
        leftSeen = false
        rightSeen = false
        anchorX = Double.NaN
        state = state.copy(message = reason, ready = false, interrupted = !practice, running = false,
            breaks = if (practice) (state.breaks + TrackingBreak(lastTime, state.periods.size, reason)).takeLast(20)
                else state.breaks)
        return state
    }
}
