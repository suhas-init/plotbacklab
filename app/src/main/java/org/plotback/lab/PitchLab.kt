package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

private val frequencies = listOf(220, 330, 440, 660, 880)

@Composable
fun PitchLab(audio: Feedback) {
    var frequency by rememberSaveable { mutableIntStateOf(440) }
    var second by rememberSaveable { mutableIntStateOf(0) }
    var response by rememberSaveable { mutableStateOf<String?>(null) }
    var correct by rememberSaveable { mutableIntStateOf(0) }
    var total by rememberSaveable { mutableIntStateOf(0) }
    Display("Pitch lab")
    Body("Frequency counts vibrations per second. Double it to hear one octave higher. Start at low media volume.")
    Panel {
        Label("WAVE EXPLORER", LabPage.SOUND.accent)
        Text("$frequency hertz", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 26.sp)
        Canvas(Modifier.fillMaxWidth().height(90.dp)) {
            val curve = Path()
            drawLine(Lilac, Offset(0f, center.y), Offset(size.width, center.y))
            for (i in 0..400) {
                val x = size.width * i / 400f
                val y = center.y - sin(2 * PI * i * frequency / 40000).toFloat() * center.y * .8f
                if (i == 0) curve.moveTo(x, y) else curve.lineTo(x, y)
            }
            drawPath(curve, LabPage.SOUND.accent, style = Stroke(3.dp.toPx()))
        }
        Body("${frequency / 100.0} cycles in 10 milliseconds")
        Action("Play $frequency Hz") { audio.playTones(listOf(frequency.toDouble())) }
        Action("Lower frequency", false, frequency != frequencies.first()) {
            frequency = frequencies[frequencies.indexOf(frequency) - 1]
        }
        Action("Higher frequency", false, frequency != frequencies.last()) {
            frequency = frequencies[frequencies.indexOf(frequency) + 1]
        }
    }
    Panel {
        Label("LISTEN AND COMPARE", Lilac)
        Body("The first tone is 440 hertz. Is the second higher, lower or the same?")
        fun playPair() = audio.playTones(listOf(440.0, second.toDouble()))
        if (second != 0) {
            Action("Replay pair", false) { playPair() }
        }
        if (second == 0 || response != null) {
            if (response != null) {
                val result = "$response Score $correct out of $total."
                Text(result, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 18.sp)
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
