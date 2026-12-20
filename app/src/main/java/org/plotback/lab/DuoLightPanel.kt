package org.plotback.lab

import android.hardware.*
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.plotback.lab.domain.number
import org.plotback.lab.duo.*

internal const val DUO_LIGHT = "Duo light comparison"

@Composable
internal fun DuoLightPanel(model: LabModel, audio: LabAudio) {
    val hub = model.duo
    val light = hub.light ?: return
    val station = hub.role == DuoRole.STATION
    val manager = LocalContext.current.getSystemService(SensorManager::class.java)
    val sensor = manager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    val phase = light.phase
    DisposableEffect(light) { onDispose { light.cancel() } }
    LifecycleResumeEffect(light) {
        onPauseOrDispose { if (light.active) light.fail() }
    }
    if (phase == LightPhase.SAMPLE) {
        DisposableEffect(light) {
            val listener = object : SensorEventListener {
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.accuracy != SensorManager.SENSOR_STATUS_UNRELIABLE)
                        light.sensor(event.values[0].toDouble(), event.timestamp / 1_000_000)
                }
            }
            if (sensor == null || manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL) != true) light.fail()
            onDispose { manager?.unregisterListener(listener) }
        }
    }
    Panel {
        Label(tr("Duo · controlled light", "डुओ · नियंत्रित प्रकाश"))
        if (sensor == null) {
            Notice(tr("No light sensor on this phone.", "इस फ़ोन में प्रकाश सेंसर नहीं है।"), true)
            LaunchedEffect(phase) { light.fail() }
        } else when (phase) {
            LightPhase.OFF -> if (station) {
                Body(tr("Share two lux readings with the controller. Keep this phone still. Shade it only after baseline.",
                    "नियंत्रक को दो लक्स माप भेजें। फ़ोन स्थिर रखें। पहले माप के बाद ही छाया दें।"))
                Action(tr("Share light readings", "प्रकाश माप साझा करें")) { light.invite() }
            } else Body(tr("Ask station B to share light readings. Keep A in unchanged room light.",
                "स्टेशन B से प्रकाश माप साझा कराएँ। A कमरे की उसी रोशनी में रखें।"))
            LightPhase.BASE, LightPhase.CHANGE -> {
                val first = phase == LightPhase.BASE
                Body(if (first) tr("Keep both sensors uncovered.", "दोनों सेंसर खुले रखें।")
                    else tr("Now shade only B. Leave A unchanged.", "अब केवल B को छाया दें। A को न बदलें।"))
                if (!station) Action(if (first) tr("Capture both baselines", "दोनों आधार माप लें")
                    else tr("Capture changed condition", "बदलाव का माप लें")) { light.capture() }
            }
            LightPhase.SAMPLE -> Notice(tr("Waiting for fresh readings…", "नए माप की प्रतीक्षा…"))
            LightPhase.FAILED -> Notice(tr("Inconclusive. Missing, late or cancelled sample. Start both phases again.",
                "निष्कर्ष नहीं। माप छूटा, देरी हुई या रद्द हुआ। दोनों चरण फिर करें।"), true)
            LightPhase.DONE -> if (station) Body(tr("Sent both samples. Check A for receipt.", "दोनों माप भेजे। A पर जाँचें।"))
                else light.result?.let { result ->
                    val doc = remember(result) { result.document() }
                    Body(doc.summaryLine)
                    Action(tr("Read comparison", "तुलना पढ़ें"), false) { audio.read(doc.summaryLine) }
                    Action(tr("Save comparison", "तुलना सहेजें")) {
                        if (model.persistStudy(doc)) hub.notice = tr("Saved on this phone", "इस फ़ोन पर सहेजा")
                        else hub.notice = model.storeNotice
                    }
                }
        }
        if (phase != LightPhase.OFF) LinkAction(tr("End light comparison", "प्रकाश तुलना बंद करें")) { light.cancel() }
    }
}

internal fun LightComparison.document(): InvestigationDoc {
    fun pct(value: Double?) = value?.let { java.lang.String.format(java.util.Locale.ROOT, "%.2f%%", it) }
        ?: tr("inconclusive, zero baseline", "निष्कर्ष नहीं, आधार शून्य")
    val room = tr("A room", "A कमरा")
    val test = tr("B test", "B परीक्षण")
    val summary = "$room ${baseline.room.number()} → ${after.room.number()} lux, ${pct(roomPercent)}. " +
        "$test ${baseline.experimental.number()} → ${after.experimental.number()} lux, ${pct(experimentalPercent)}. " +
        tr("Compare each phone to its own baseline. Samples are not simultaneous. Room changes or sensor differences can explain a change. This cannot prove cause.",
            "हर फ़ोन को उसके अपने आधार से मिलाएँ। माप एक ही क्षण के नहीं हैं। कमरे या सेंसर का अंतर भी असर डाल सकता है। इससे कारण सिद्ध नहीं होता।")
    return InvestigationDoc.fromStudy(null, DUO_LIGHT, DUO_LIGHT, "Baseline vs changed light", "lux", false,
        listOf(StudyRow(room, baseline.room, after.room, pct(roomPercent), "A sensor"),
            StudyRow(test, baseline.experimental, after.experimental, pct(experimentalPercent), "B sensor")),
        null, emptyList(), "", summary)
}
