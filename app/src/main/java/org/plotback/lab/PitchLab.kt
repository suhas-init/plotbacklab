package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
    Display("Pitch lab")
    Body("Frequency counts vibrations per second. Double it to hear one octave higher. Start at low media volume.")
    Panel {
        Label("Wave explorer", c.primary)
        Text("$frequency hertz", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 32.sp,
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
        Body("${frequency / 100.0} cycles in 10 milliseconds")
        Action("Play $frequency Hz", icon = Glyph.Play) { audio.playTones(listOf(frequency.toDouble())) }
        Action("Lower frequency", false, frequency != frequencies.first()) {
            if (frequency != frequencies.first()) frequency = frequencies[frequencies.indexOf(frequency) - 1]
        }
        Action("Higher frequency", false, frequency != frequencies.last()) {
            if (frequency != frequencies.last()) frequency = frequencies[frequencies.indexOf(frequency) + 1]
        }
    }
    Panel {
        Label("Listen and compare", c.primary)
        Body("The first tone is 440 hertz. Is the second higher, lower or the same?")
        fun playPair() = audio.playTones(listOf(440.0, second.toDouble()))
        if (second != 0) {
            Action("Replay pair", false) { playPair() }
        }
        if (second == 0 || response != null) {
            if (response != null) {
                val result = "$response Score $correct out of $total."
                Text(result, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 18.sp,
                    lineHeight = 26.sp, fontWeight = FontWeight.Medium)
                Action("Read result", false) { audio.read(result) }
            }
            Action(if (second == 0) "Play a pair" else "Next pair") {
                second = frequencies.random()
                response = null
                playPair()
            }
        } else {
            listOf("Higher", "Lower", "The same").forEach { answer ->
                Action(answer, false) {
                    if (response != null) return@Action
                    val expected = when {
                        second > 440 -> "Higher"
                        second < 440 -> "Lower"
                        else -> "The same"
                    }
                    total++
                    if (answer == expected) correct++
                    response = "You chose ${answer.lowercase()}. The second tone was $second hertz, ${expected.lowercase()}."
                }
            }
        }
    }
}
