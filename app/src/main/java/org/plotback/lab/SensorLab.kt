package org.plotback.lab

import android.content.Context
import android.hardware.*
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import org.plotback.lab.domain.Point
import kotlin.math.*

class SensorNotebook {
    var values by mutableStateOf(emptyList<Double>())
    var prediction by mutableStateOf<String?>(null)

    fun clear() {
        values = emptyList()
        prediction = null
    }
}

internal fun inclination(x: Double, y: Double, z: Double): Double? {
    val magnitude = sqrt(x*x + y*y + z*z)
    if (magnitude !in 8.8..10.8) return null
    return Math.toDegrees(atan2(hypot(x, y), z))
}

internal fun difference(first: Double, last: Double, unit: String): String {
    val delta = last - first
    return when {
        abs(delta) < .005 -> "No change at this precision."
        else -> "${abs(delta).fmt()} $unit ${if (delta > 0) "higher" else "lower"} than the first reading."
    }
}

private data class Reading(val value: Double? = null, val status: String = "Waiting for a reading…")

@Composable
private fun liveReading(light: Boolean): Reading {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember(light) {
        if (light) manager.getDefaultSensor(Sensor.TYPE_LIGHT)
        else manager.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    var reading by remember(light) { mutableStateOf(Reading()) }
    var lastSample by remember { mutableLongStateOf(0L) }
    var active by remember { mutableStateOf(false) }
    LifecycleResumeEffect(sensor) {
        val recent = ArrayDeque<Double>()
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

            override fun onSensorChanged(event: SensorEvent) {
                if (!active) return
                val data = event.values
                val now = SystemClock.elapsedRealtimeNanos()
                if (!light && now - lastSample > 750_000_000L) recent.clear()
                lastSample = now
                if (light) {
                    val lux = data[0].toDouble()
                    reading = if (lux.isFinite() && lux >= 0) Reading(lux, "Ambient light")
                        else Reading(status = "Light reading unavailable.")
                } else {
                    val tilt = inclination(data[0].toDouble(), data[1].toDouble(), data[2].toDouble())
                    if (tilt == null) recent.clear() else recent.addLast(tilt)
                    if (recent.size > 5) recent.removeFirst()
                    reading = if (recent.size == 5 && recent.max() - recent.min() <= 2.0)
                        Reading(recent.average(), "Angle from face up")
                    else Reading(status = "Hold still for a moment.")
                }
            }
        }
        active = sensor != null && manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        lastSample = SystemClock.elapsedRealtimeNanos()
        reading = if (active) Reading() else Reading(status = "This sensor is unavailable. Try another lab.")
        onPauseOrDispose {
            active = false
            manager.unregisterListener(listener)
            reading = Reading()
        }
    }
    LaunchedEffect(active) {
        while (active) {
            delay(500)
            // Ambient light is an on-change sensor. A steady light level may produce no events.
            if ((!light || reading.value == null) && SystemClock.elapsedRealtimeNanos() - lastSample > 3_000_000_000L) {
                reading = Reading(status = "No signal yet. Reopen this lab to retry.")
            }
        }
    }
    return reading
}

internal fun sensorInstructions(page: LabPage) = if (page == LabPage.LIGHT)
    "Save a reading in room light. Then shade the top of the phone with your hand and compare."
else "Start with your screen face up. Save a reading, raise one edge and hold still. Upright is 90 degrees."

@Composable
fun SensorLab(page: LabPage, book: SensorNotebook, audio: Feedback, touch: Boolean, settings: Boolean) {
    val light = page == LabPage.LIGHT
    val unit = if (light) "lux" else "degrees"
    val reading = liveReading(light)
    val value = reading.value
    val haptic = LocalHapticFeedback.current
    val values = book.values
    val current = if (value == null) reading.status else "${value.fmt()} $unit"
    val latest by rememberUpdatedState(reading)
    var timing by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    fun save(sample: Double) {
        book.values = values + sample
        if (touch) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        notice = ""
    }
    LifecycleResumeEffect(Unit) {
        onPauseOrDispose { timing = false }
    }
    LaunchedEffect(timing, settings) {
        if (settings) timing = false
        if (timing) {
            delay(3000)
            if (timing) {
                val sample = latest.value
                if (sample == null) notice = "Nothing saved. ${latest.status}" else save(sample)
                timing = false
            }
        }
    }
    Display(page.title)
    Body(sensorInstructions(page))
    Panel {
        Label(if (light) "AMBIENT LIGHT" else "ANGLE FROM FACE UP", page.accent)
        if (!light) {
            Canvas(Modifier.fillMaxWidth().height(84.dp)) {
                drawLine(Lilac, Offset(0f, center.y), Offset(size.width, center.y), 1.dp.toPx())
                if (value != null) {
                    val angle = Math.toRadians(value)
                    val arm = Offset(cos(angle).toFloat(), -sin(angle).toFloat()) * (size.height * .44f)
                    drawLine(Mint, center - arm, center + arm, 8.dp.toPx(), StrokeCap.Round)
                    drawCircle(Gold, 6.dp.toPx(), center + arm)
                }
            }
        }
        Text(current, fontSize = 26.sp, lineHeight = 32.sp, color = page.accent)
        Action("Read current value", false) { audio.read(current) }
        val needsPrediction = values.size == 1 && book.prediction == null
        if (needsPrediction) {
            Body("How will the next reading compare?")
            listOf("Higher", "Lower", "About the same").forEach { answer ->
                Action(answer, false) { book.prediction = answer }
            }
        } else if (values.size < 12) {
            if (timing) {
                Text("Timer active. Position the phone now.",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Gold, fontSize = 16.sp)
                Action("Cancel timer", false) { timing = false }
            } else {
                Action("Save reading ${values.size + 1}", enabled = value != null) {
                    if (value != null) save(value)
                }
                Action("Save in 3 seconds", false, enabled = value != null) {
                    notice = ""
                    timing = true
                }
            }
            if (notice.isNotEmpty()) {
                Text(notice, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Gold)
            }
        } else Body("You have 12 readings. Clear them to begin another experiment.")
    }
    if (values.isEmpty()) return
    val summary = "Reading ${values.size}. ${values.last().fmt()} $unit. " +
        if (values.size > 1) difference(values.first(), values.last(), unit) else "Saved as your reference."
    Panel {
        Label("YOUR OBSERVATIONS")
        book.prediction?.let { Body("Prediction for reading 2 · $it") }
        Text(summary, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 18.sp)
        Action("Hear comparison", false) { audio.read(summary) }
        val points = values.mapIndexed { i, v -> Point(i + 1.0, v) }
        if (points.size > 1) {
            Graph(points, points.lastIndex, "Reading", unit, values.size.toDouble(), 1.0)
            Body("Higher tones represent larger values within this set.")
            Action("Play graph tones", false) { audio.playGraph(points) }
        }
        values.forEachIndexed { i, v -> Body("Reading ${i + 1}   ·   ${v.fmt()} $unit") }
        Action("Undo last reading", false, !timing) {
            audio.stop()
            book.values = values.dropLast(1)
            if (book.values.size <= 1) book.prediction = null
        }
    }
    var confirm by remember { mutableStateOf(false) }
    Action("Clear readings", false, !timing) { confirm = true }
    if (confirm) {
        AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Clear all readings in this lab?") },
            confirmButton = { TextButton({ audio.stop(); book.clear(); confirm = false }) { Text("Clear") } },
            dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } })
    }
}
