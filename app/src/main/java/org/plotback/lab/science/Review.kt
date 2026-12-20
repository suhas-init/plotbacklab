package org.plotback.lab.science

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.plotback.lab.*
import org.plotback.lab.domain.Scale
import kotlin.math.abs

/** One shared vertical and pitch scale. An X occupies a missing position. */
@Composable
internal fun ReadingPlot(c: Comparison, current: Int, single: Boolean) {
    val colors = MaterialTheme.colorScheme
    val desc = if (single) bi("Trial A. Use the point buttons for exact values.","माप ए। सटीक मान के लिए बिंदु बटन चुनें।")
        else bi("A left, B right. A cross marks a gap. Use point controls for values.",
            "ए बाएँ, बी दाएँ। क्रॉस खाली स्थान है। मान के लिए बिंदु चुनें।")
    Body(desc)
    Canvas(Modifier.fillMaxWidth().height(100.dp).semantics { contentDescription = desc }) {
        val stride = size.width / c.points.size
        val base = size.height - 10.dp.toPx()
        val bar = minOf(24.dp.toPx(), stride * .31f)
        drawLine(colors.outline,Offset(0f,base),Offset(size.width,base),1.dp.toPx())
        c.points.forEachIndexed { index, pair ->
            val center = (index + .5f)*stride
            if (index == current) drawRect(colors.onSurface,Offset(index*stride+2f,2f),
                Size((stride-4f).coerceAtLeast(1f),size.height-4f),style = Stroke(2.dp.toPx()))
            val pairValues = if (single) listOf(pair.a) else listOf(pair.a,pair.b)
            pairValues.forEachIndexed { n, value ->
                val x = if (single) center else center + (n-.5f)*bar*1.3f
                val ink = if (n==0) colors.primary else colors.tertiary
                if (value == null) {
                    val d = bar*.43f
                    val mid = Offset(x,base-14.dp.toPx())
                    for (sign in listOf(-1,1)) {
                        val delta = Offset(d,d*sign)
                        drawLine(colors.error,mid-delta,mid+delta,2.dp.toPx())
                    }
                } else {
                    val h = c.scale.fraction(value).toFloat()*(base-10.dp.toPx())
                    drawRect(ink,Offset(x-bar/2,base-h),Size(bar,h))
                    if (value == 0.0) drawCircle(ink,3.dp.toPx(),Offset(x,base))
                }
            }
        }
    }
}

internal val Journal.observed get() = Uncertainty.analyze(b.orEmpty()).mean

internal fun Journal.overview(): String = buildList {
    val question = this@overview["objective"].ifBlank { model.nameText }
    val prediction = predictionText
    val aText = this@overview["a"]
    val bText = this@overview["b"]
    val inspect = this@overview["inspect"]
    val why = this@overview["why"]
    val conclusion = this@overview["conclusion"]
    val next = this@overview["next"]
    val before = decision("initial")?.word().orEmpty()
    val after = decision("revised")?.word().orEmpty()
    add("$question · $sourceLabel")
    add(bi("Prediction · $prediction","अनुमान · $prediction"))
    add("A · $aText ${model.unit}")
    add("B · $bText ${model.unit}")
    add(bi("I questioned · $inspect", "मेरा सवाल · $inspect"))
    add(bi("Practice evidence · ", "अभ्यास प्रमाण · ") + puzzle.extra)
    add(bi("First · $before. Revised · $after. $why","पहले · $before। अब · $after। $why"))
    if (lostCount) add(bi("A3 retained, excluded from the mean due to a missing count.",
        "ए का तीसरा माप सुरक्षित है। गिनती छूटने से औसत में शामिल नहीं।"))
    if (!fair) add(bi("Controls need checking.","नियंत्रण जाँचें।"))
    add(bi("Conclusion · $conclusion","निष्कर्ष · $conclusion"))
    this@overview["uncertain"].takeIf { it.isNotBlank() }?.let { add(bi("Uncertainty · ","अनिश्चितता · ") + it) }
    add(if (next.isNotBlank()) bi("Next · $next","अगला · $next") else
        bi("Suggested next test · Repeat A with independent checks on each reading.",
           "अगला सुझाव · प्रत्येक माप की स्वतंत्र जाँच करते हुए ए दोहराएँ।"))
}.joinToString("\n")

internal fun Journal.differenceText(): String {
    val prediction = this["prediction"].reading()
    val observation = observed ?: return bi("B has no usable reading. Repeat B.","बी में उपयोगी माप नहीं। बी दोहराएँ।")
    val result = bi("Mean B","बी का औसत") + " ${observation.show()} ${model.unit}."
    if (prediction == null) return bi("Prediction · ","अनुमान · ") + predictionText + ". " + result +
        bi(" A numerical difference needs a numerical prediction."," संख्यात्मक अंतर के लिए संख्यात्मक अनुमान चाहिए।")
    return "$result " + Uncertainty.compare(observation,prediction,model.unit)
}

@Composable
internal fun Difference(j: Journal, audio: LabAudio, model: LabModel) {
    val haptic = LocalHapticFeedback.current
    val p = j["prediction"].reading()
    val b = j.observed
    val scale = Scale.covering(listOfNotNull(p,b), maxOf(p ?: 0.0,b ?: 0.0).takeIf { it > 0 } ?: 1.0)
    val predicted = bi("Prediction · ","अनुमान · ") + j.predictionText
    val observed = if (b != null) bi("Mean B · ","बी का औसत · ") + b.show() + " " + j.model.unit else j.differenceText()
    val comparison = j.differenceText()
    var note by remember { mutableStateOf("") }
    fun play(message: String, vararg values: Double?) {
        note = message
        val tones = values.filterNotNull().map(scale::hz)
        if (tones.size == values.size && tones.isNotEmpty()) {
            if (audio.voice == VoiceState.AVAILABLE) audio.readThen(message) { audio.playTones(tones) }
            else audio.playTones(tones)
        } else audio.read(message)
    }
    Panel {
        Label(bi("Hear the difference","अंतर सुनें"))
        Body(comparison)
        Action(bi("Compare both","दोनों की तुलना करें")) { play("$predicted. $observed",p,b) }
        Action(bi("Hear prediction","अनुमान सुनें"),false) { play(predicted,p) }
        Action(bi("Hear observation","माप सुनें"),false) { play(observed,b) }
        val far = j.b.orEmpty().filter { it.usable }.maxByOrNull { abs(it.value!! - (p ?: b ?: 0.0)) }
        Action(bi("Locate the difference","अंतर खोजें"),false,far != null) {
            val target = if (p == null) bi("B mean","बी का औसत") else bi("prediction","अनुमान")
            val point = requireNotNull(far)
            val value = requireNotNull(point.value)
            if (model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            play(bi("Largest distance from $target at B","$target से सबसे दूर बी") +
                " ${point.label}. ${value.show()} ${j.model.unit}. " +
                Uncertainty.compare(value,p ?: requireNotNull(b),j.model.unit),p ?: b,value)
        }
        Action(bi("Explain the difference","अंतर समझें"),false) {
            play(comparison + " " + j.model.law + " " +
                bi("Check the spread and controls before attributing a cause.","कारण तय करने से पहले फैलाव और नियंत्रण जाँचें।"))
        }
        Notice(note)
    }
}
