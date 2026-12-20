package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

private val frequencies = listOf(220, 330, 440, 660, 880)

class PitchSession {
    var frequency by mutableIntStateOf(440)
    var second by mutableIntStateOf(0)
    var response by mutableStateOf<String?>(null)
    var correct by mutableIntStateOf(0)
    var total by mutableIntStateOf(0)
    fun clear() {
        frequency = 440
        second = 0
        response = null
        correct = 0
        total = 0
    }
    fun summary() = response ?: if (second != 0) "The first tone is 440 hertz. Compare the second or replay the pair."
        else "$frequency hertz. Play the tone or try a pair."
}

@Composable
fun PitchLab(audio: LabAudio, session: PitchSession) = with(session) {
    val c = androidx.compose.material3.MaterialTheme.colorScheme
    val res = androidx.compose.ui.platform.LocalResources.current
    Display(stringResource(R.string.pl_title))
    Body(stringResource(R.string.pl_intro))
    Panel {
        Label(stringResource(R.string.pl_wave), c.primary)
        Text(stringResource(R.string.pl_hertz, frequency), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 32.sp,
            lineHeight = 40.sp, fontWeight = FontWeight.Bold, color = c.tertiary)
        Canvas(Modifier.fillMaxWidth().height(90.dp).background(c.tertiaryContainer, controlShape)) {
            val curve = Path()
            drawLine(c.outline, Offset(0f, center.y), Offset(size.width, center.y))
            for (i in 0..400) {
                val x = size.width * i / 400f
                val y = center.y - sin(2 * PI * i * frequency / 40000).toFloat() * center.y * .8f
                if (i == 0) curve.moveTo(x, y) else curve.lineTo(x, y)
            }
            drawPath(curve, c.tertiary, style = Stroke(3.dp.toPx()))
        }
        Body(stringResource(R.string.pl_cycles, (frequency / 100.0).toString()))
        Action(stringResource(R.string.pl_play, frequency), focusKey = "Play $frequency Hz", icon = Glyph.Play) { audio.playTones(listOf(frequency.toDouble())) }
        Action(stringResource(R.string.pl_lower), false, frequency != frequencies.first(), focusKey = "Lower frequency") {
            if (frequency != frequencies.first()) frequency = frequencies[frequencies.indexOf(frequency) - 1]
        }
        Action(stringResource(R.string.pl_higher), false, frequency != frequencies.last(), focusKey = "Higher frequency") {
            if (frequency != frequencies.last()) frequency = frequencies[frequencies.indexOf(frequency) + 1]
        }
    }
    Panel {
        Label(stringResource(R.string.pl_listen), c.primary)
        Body(stringResource(R.string.pl_first))
        fun playPair() = audio.playTones(listOf(440.0, second.toDouble()))
        if (second != 0) {
            Action(stringResource(R.string.pl_replay), false, focusKey = "Replay pair") { playPair() }
        }
        if (second == 0 || response != null) {
            if (response != null) {
                val result = stringResource(R.string.pl_score, response.orEmpty(), correct, total)
                Text(result, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 18.sp,
                    lineHeight = 26.sp, fontWeight = FontWeight.Medium)
                Action(stringResource(R.string.pl_read_result), false, focusKey = "Read result") { audio.read(result) }
            }
            Action(stringResource(if (second == 0) R.string.pl_play_pair else R.string.pl_next_pair),
                focusKey = if (second == 0) "Play a pair" else "Next pair") {
                second = frequencies.random()
                response = null
                playPair()
            }
        } else {
            listOf("Higher" to R.string.pl_a_higher, "Lower" to R.string.pl_a_lower, "The same" to R.string.pl_a_same)
                .forEach { (answer, text) ->
                    Action(stringResource(text), false, focusKey = answer) {
                        if (response != null) return@Action
                        val expected = when {
                            second > 440 -> "Higher"
                            second < 440 -> "Lower"
                            else -> "The same"
                        }
                        total++
                        if (answer == expected) correct++
                        val expectedText = res.getString(when (expected) {
                            "Higher" -> R.string.pl_a_higher
                            "Lower" -> R.string.pl_a_lower
                            else -> R.string.pl_a_same
                        })
                        response = res.getString(R.string.pl_response, res.getString(text).lowercase(), second, expectedText.lowercase())
                    }
                }
        }
    }
}
