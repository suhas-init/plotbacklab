package org.plotback.lab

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import org.plotback.lab.domain.*
import kotlin.math.*

internal fun inclination(x: Double, y: Double, z: Double): Double? {
    val magnitude = sqrt(x*x + y*y + z*z)
    if (magnitude !in 8.8..10.8) return null
    return Math.toDegrees(atan2(hypot(x, y), z))
}

class SensorNotebook(val kind: Quantity) {
    var values by mutableStateOf(emptyList<Mark>())
        private set
    internal var conclusion by mutableStateOf(Conclusion())
    var prediction by mutableStateOf<String?>(null)
    var active by mutableStateOf(false)
    var exploring by mutableStateOf(false)
    var selected by mutableIntStateOf(0)
    var view by mutableStateOf(Exploration())
    var notice by mutableStateOf("")
    var deviceStatus = ""
    var missing = false
    var timer by mutableStateOf<Long?>(null)
        private set
    private var sequence = 0L
    private var identity = 0
    private var lastSave: Long? = null
    val series get() = Series(kind, values)
    val needsPrediction get() = values.size == 1 && prediction == null
    fun countLabel() = if (values.size == 1) tx("1 reading") else tx("%s readings", values.size)

    fun summary(): String {
        if (exploring) return series.let { graph ->
            val point = graph.marks.first { it.id == selected }
            graph.description(point) + " " + graph.compare(point)
        }
        val last = values.lastOrNull() ?: return if (active) {
            when {
                missing -> deviceStatus
                timer != null || notice.startsWith(tx("Could not")) -> notice
                else -> tx("%s. Hold steady to save a first reading.", deviceStatus)
            }
        }
            else tx("Start measuring to take your first reading.")
        return tx("Reading %s. %s %s. ", values.size, last.point.y.fmt(), kind.spoken) +
            (last.capture?.warning?.let { "$it " } ?: "") +
            if (values.size == 1) prediction?.let { tx("Prediction for reading 2, %s. Save another reading.", it) }
                ?: tx("Saved as your reference. Predict the next reading.")
            else difference(values.first().point.y, last.point.y, kind.spoken)
    }

    fun alreadySaved(eventNs: Long) = values.any { (it.capture?.eventNs ?: -1) >= eventNs }

    fun save(value: Double, now: Long, eventNs: Long = now * 1_000_000): Boolean {
        if (!active || timer != null || needsPrediction || values.size >= 12 ||
            !value.isFinite() || value < 0 || (kind == Quantity.ANGLE && value > 180) ||
            lastSave?.let { now - it < 350 } == true) return false
        lastSave = now
        val count = values.size + 1
        selected = ++identity
        val capture = if (kind == Quantity.LIGHT) LightCapture(eventNs, now * 1_000_000,
            alreadySaved(eventNs)) else null
        values = values + Mark(selected, tx("Reading %s", count), Point(count.toDouble(), value), capture = capture)
        notice = tx("Saved reading %s.", count) + (capture?.warning?.let { " $it" } ?: "")
        return true
    }

    fun startTimer() {
        if (!active || timer != null || needsPrediction || values.size >= 12) return
        timer = ++sequence
        notice = tx("Timer active. Position the phone now.")
    }

    fun finishTimer(token: Long, value: Double?, now: Long, eventNs: Long = now * 1_000_000): Boolean {
        if (!active || token != timer) return false
        timer = null
        if (value != null && save(value, now, eventNs)) return true
        notice = tx("Could not save. Wait for a stable reading and try again.")
        return false
    }

    fun cancelTimer() {
        if (timer != null) notice = tx("Timer cancelled. Start again when ready.")
        timer = null
    }

    fun deactivate() {
        cancelTimer()
        active = false
    }

    fun undo() {
        if (timer != null || values.isEmpty()) return
        values = values.dropLast(1)
        selected = values.lastOrNull()?.id ?: 0
        if (values.size <= 1) {
            prediction = null
            conclusion = Conclusion()
        }
        notice = tx("Last reading removed.")
    }

    fun clear() {
        cancelTimer()
        conclusion = Conclusion()
        values = emptyList()
        prediction = null
        selected = 0
        lastSave = null
        view = Exploration()
        notice = tx("Readings cleared.")
    }
}

internal data class Reading(val value: Double? = null, val status: String = tx("Waiting for a reading…"),
                           val time: Long = 0, val unavailable: Boolean = false, val eventNs: Long = 0,
                           val stale: Boolean = false) {
    fun current(light: Boolean) = value?.takeIf { light || SystemClock.elapsedRealtime() - time <= 750 }
}

@Composable
internal fun liveReading(light: Boolean, book: SensorNotebook): Reading {
    val manager = LocalContext.current.getSystemService(SensorManager::class.java)
    val sensor = remember(light) {
        if (light) manager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        else manager?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    var reading by remember { mutableStateOf(Reading()) }
    LifecycleResumeEffect(sensor, book) {
        var listening = true
        val recent = ArrayDeque<Double>()
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            override fun onSensorChanged(event: SensorEvent) {
                if (!listening || !book.active) return
                val data = event.values
                val now = SystemClock.elapsedRealtime()
                if (light) {
                    val lux = data.firstOrNull()?.toDouble()
                    reading = if (lux != null && lux.isFinite() && lux >= 0) Reading(
                        lux, tx("Ambient light"), now, eventNs = event.timestamp,
                        stale = LightCapture(event.timestamp, now * 1_000_000, false).warning != null
                    )
                        else Reading(status = tx("Light reading unavailable."), time = now)
                } else {
                    if (now - reading.time > 750) recent.clear()
                    val tilt = if (data.size >= 3) inclination(data[0].toDouble(), data[1].toDouble(), data[2].toDouble()) else null
                    if (tilt == null) recent.clear() else recent.addLast(tilt)
                    if (recent.size > 5) recent.removeFirst()
                    reading = if (recent.size == 5 && recent.max() - recent.min() <= 2.0)
                        Reading(recent.average(), tx("Angle from face up"), now)
                    else Reading(status = tx("Hold still for a moment."), time = now)
                }
            }
        }
        val registered = sensor != null && runCatching {
            manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI) == true
        }.getOrDefault(false)
        reading = if (registered) Reading(time = SystemClock.elapsedRealtime())
            else Reading(status = tx("This sensor is unavailable. Try another lab."), unavailable = true)
        onPauseOrDispose {
            listening = false
            manager?.unregisterListener(listener)
            book.cancelTimer()
            reading = Reading()
        }
    }
    LaunchedEffect(book) {
        while (book.active) {
            delay(250)
            val age = SystemClock.elapsedRealtime() - reading.time
            if (light && reading.value != null && !reading.stale &&
                LightCapture(reading.eventNs, SystemClock.elapsedRealtimeNanos(), false).warning != null) {
                reading = reading.copy(stale = true)
            }
            if (!reading.unavailable && ((!light && age > 750 && reading.value != null) ||
                    (reading.value == null && age > 3000))) {
                reading = Reading(status = tx("No recent signal. Hold steady or restart measuring."), time = reading.time)
            }
        }
    }
    return reading
}

/** Display text for the fixed English status lines the sensor listeners produce. */
@Composable
internal fun sensorStatusText(status: String): String = when (status) {
    tx("Waiting for a reading…") -> stringResource(R.string.sn_st_waiting)
    tx("Ambient light") -> stringResource(R.string.sn_st_ambient)
    tx("Light reading unavailable.") -> stringResource(R.string.sn_st_light_unavail)
    tx("Angle from face up") -> stringResource(R.string.sn_st_angle)
    tx("Hold still for a moment.") -> stringResource(R.string.sn_st_hold)
    tx("This sensor is unavailable. Try another lab.") -> stringResource(R.string.sn_st_sensor_unavail)
    tx("No recent signal. Hold steady or restart measuring.") -> stringResource(R.string.sn_st_nosignal)
    tx("Measurement paused.") -> stringResource(R.string.sn_st_paused)
    else -> status
}

@Composable
private fun noticeText(notice: String): String = when {
    notice == tx("Timer active. Position the phone now.") -> stringResource(R.string.sn_n_timer_active)
    notice == tx("Could not save. Wait for a stable reading and try again.") -> stringResource(R.string.sn_n_could_not)
    notice == tx("Timer cancelled. Start again when ready.") -> stringResource(R.string.sn_n_timer_cancel)
    notice == tx("Last reading removed.") -> stringResource(R.string.sn_n_removed)
    notice == tx("Readings cleared.") -> stringResource(R.string.sn_n_cleared)
    else -> Regex("Saved reading (\\d+)\\.").matchEntire(notice)?.let {
        stringResource(R.string.sn_n_saved, it.groupValues[1].toInt())
    } ?: notice
}

@Composable
fun SensorLab(page: LabPage, book: SensorNotebook, model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    val light = page == LabPage.LIGHT
    val unit = book.kind.say
    val haptic = LocalHapticFeedback.current
    val values = book.values
    val c = MaterialTheme.colorScheme
    if (book.exploring && values.isNotEmpty()) {
        Display(stringResource(if (light) R.string.sn_light_readings else R.string.sn_angle_readings))
        Body(stringResource(R.string.sn_which_changed))
        Explorer(book.series, book.selected, book.view, model, audio, select = { book.selected = it }) {
            if (values.size >= 2) Defend(book)
            if (light) Action(stringResource(R.string.sn_evidence), false, focusKey = tx("Evidence Challenge")) { open(LabPage.EVIDENCE) }
            Action(stringResource(R.string.sn_return), false, focusKey = tx("Return to readings")) { model.back() }
        }
        return
    }
    Display(book.experimentName)
    Body(book.instruction())
    val reading = if (book.active) liveReading(light, book) else Reading(status = tx("Measurement paused."))
    val statusLine = sensorStatusText(reading.status)
    val value = reading.current(light)
    val current = if (value == null) statusLine else "${value.fmt()} $unit"
    val signalNote = when {
        reading.stale -> stringResource(R.string.sn_stale)
        light && value != null && book.alreadySaved(reading.eventNs) -> stringResource(R.string.sn_already)
        else -> null
    }
    val reported = if (signalNote != null) "$current. $signalNote" else current
    val latest by rememberUpdatedState(reading)
    SideEffect {
        book.deviceStatus = reported
        book.missing = reading.unavailable
    }
    val timer = book.timer
    fun confirm(ok: Boolean) {
        if (ok && model.touchCues && light) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    LaunchedEffect(timer) {
        if (timer != null) {
            delay(3000)
            confirm(book.finishTimer(timer, latest.current(light), SystemClock.elapsedRealtime(), latest.eventNs))
        }
    }
    if (value != null) {
        Panel { ReadingValue(current) }
        if (!light) Canvas(Modifier.fillMaxWidth().height(72.dp)) {
            drawLine(c.outline, Offset(0f, center.y), Offset(size.width, center.y), 2.dp.toPx())
            val angle = Math.toRadians(value)
            val arm = Offset(cos(angle).toFloat(), -sin(angle).toFloat()) * (size.height * .42f)
            drawLine(c.primary, center - arm, center + arm, 6.dp.toPx(), StrokeCap.Round)
            drawCircle(c.tertiary, 5.dp.toPx(), center + arm)
        }
        if (signalNote != null) Body(stringResource(R.string.sn_last_reported, signalNote), c.error)
        else SourceLabel(stringResource(R.string.sn_live, statusLine))
    } else Panel { Body(current, if (reading.unavailable) c.error else c.onSurfaceVariant) }
    when {
        !book.active -> Action(stringResource(R.string.sn_start), focusKey = tx("Start measuring")) { book.active = true }
        reading.unavailable -> Action(stringResource(if (light) R.string.sn_measure_angle else R.string.sn_measure_light),
            focusKey = if (light) tx("Measure an angle") else tx("Measure light")) {
            open(if (light) LabPage.TILT else LabPage.LIGHT)
        }
        book.needsPrediction -> {
            Label(stringResource(R.string.sn_how_compare))
            listOf("Higher" to R.string.sn_higher, "Lower" to R.string.sn_lower, "About the same" to R.string.sn_same)
                .forEach { (answer, text) ->
                    Action(stringResource(text), false, focusKey = answer) { if (book.needsPrediction) book.prediction = answer }
                }
        }
        values.size == 12 -> Body(stringResource(R.string.sn_twelve))
        timer != null -> Action(stringResource(R.string.sn_cancel_timer), focusKey = tx("Cancel timer")) { book.cancelTimer() }
        else -> {
            Action(stringResource(R.string.sn_save_reading), enabled = value != null, focusKey = tx("Save reading")) {
                if (values === book.values) confirm(latest.current(light)?.let { book.save(it, SystemClock.elapsedRealtime(), latest.eventNs) } == true)
            }
            Action(stringResource(R.string.sn_save_3s), false, value != null, focusKey = tx("Save in 3 seconds")) { book.startTimer() }
        }
    }
    Notice(noticeText(book.notice), book.notice.startsWith(tx("Could not")))
    if (light && values.isNotEmpty() && timer == null) {
        Action(stringResource(R.string.sn_evidence), false, focusKey = tx("Evidence Challenge")) { open(LabPage.EVIDENCE) }
    }
    if (book.active) {
        LinkAction(stringResource(R.string.sn_read_value)) { audio.read(reported) }
    }
    if (values.isNotEmpty()) {
        Panel {
            Label(stringResource(R.string.sn_saved_readings), c.secondary)
            Body(book.summary())
            if (values.size > 1) book.prediction?.let {
                Body(stringResource(R.string.sn_prediction, stringResource(when (it) {
                    "Higher" -> R.string.sn_higher
                    "Lower" -> R.string.sn_lower
                    else -> R.string.sn_same
                })))
            }
        }
        if (values.size > 1) {
            Action(stringResource(R.string.sn_explore), primary = !book.active, enabled = timer == null, focusKey = tx("Explore readings")) {
                book.deactivate()
                book.exploring = true
            }
            LinkAction(stringResource(R.string.sn_hear)) { audio.read(book.summary()) }
        }
        Action(stringResource(R.string.sn_undo), false, timer == null, focusKey = tx("Undo last reading")) { audio.stop(); if (book.values === values) book.undo() }
        var confirmClear by remember { mutableStateOf(false) }
        LinkAction(stringResource(R.string.sn_clear), timer == null) { confirmClear = true }
        val clearPrompt = if (light && model.evidence.live != null)
            stringResource(R.string.sn_clear_ev)
        else stringResource(R.string.sn_clear_all)
        if (confirmClear) ConfirmDialog(clearPrompt, stringResource(R.string.sn_clear_confirm), { confirmClear = false }) {
            audio.stop()
            book.clear()
            confirmClear = false
        }
    }
    if (book.active && timer == null && !reading.unavailable) LinkAction(stringResource(R.string.sn_pause)) { book.deactivate() }
    LinkAction(stringResource(R.string.sn_practise)) { open(LabPage.SIM) }
}
