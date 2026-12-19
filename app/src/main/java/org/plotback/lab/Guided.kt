package org.plotback.lab

import androidx.compose.runtime.*
import org.plotback.lab.domain.*

internal val SensorNotebook.experiment get() =
    if (kind == Quantity.LIGHT) "Room light versus shade" else "Ramp angle"

internal fun SensorNotebook.instruction(): String {
    val light = kind == Quantity.LIGHT
    return when {
        values.isEmpty() -> if (light)
            "Keep the phone face up in steady room light. Save reading 1 with the sensor uncovered."
        else "Use a firm board as a ramp. Lay it flat. Hold the phone face up against it so it cannot slide. Save reading 1."
        needsPrediction -> if (light) "Predict what shading the sensor will do to the lux reading."
            else "Predict what raising one end of the board will do to the angle."
        values.size == 1 -> if (light)
            "Keep the phone still. Shade the top sensor with your hand. Wait for a new value and save reading 2."
        else "Raise one end slightly onto a stable support. Keep the phone flat against the board. Hold still and save reading 2."
        else -> "Choose Explore readings. Play the graph or step through points, then defend your conclusion about readings 1 and 2."
    }
}

internal enum class Trend(val label: String) {
    UP("Higher"), DOWN("Lower"), SAME("About the same"), RETRY("Need fresh readings")
}

internal class Conclusion {
    var choice by mutableStateOf<Trend?>(null)
    var reason by mutableStateOf<String?>(null)
    var submitted by mutableStateOf(false)
}

internal fun SensorNotebook.observed(): Trend {
    if (values.take(2).any { it.capture?.warning != null }) return Trend.RETRY
    val first = values[0].point.y.measured().toDouble()
    val second = values[1].point.y.measured().toDouble()
    return when {
        second > first -> Trend.UP
        second < first -> Trend.DOWN
        else -> Trend.SAME
    }
}

@Composable
internal fun Defend(book: SensorNotebook) {
    val answer = book.conclusion
    val pair = book.values.take(2).joinToString(" ") {
        "${it.name}. ${it.point.y.measured()} ${book.kind.spoken}. ${it.capture?.warning.orEmpty()}"
    }
    Label("Defend your conclusion")
    Body("${book.experiment}. Prediction for reading 2 was ${book.prediction}. $pair")
    val numbers = "I compared the two recorded values at the displayed precision."
    val stale = "At least one reading has a sensor warning."
    if (!answer.submitted) {
        Body("How does reading 2 compare with reading 1?")
        Trend.entries.forEach { Option(it.label, answer.choice == it) { answer.choice = it } }
        Label("What supports your conclusion?")
        listOf(numbers, stale, "My prediction must be right.").forEach {
            Option(it, answer.reason == it) { answer.reason = it }
        }
        Action("Check conclusion", enabled = answer.choice != null && answer.reason != null) {
            answer.submitted = true
        }
    } else {
        val expected = book.observed()
        val supported = answer.choice == expected && answer.reason == (if (expected == Trend.RETRY) stale else numbers)
        val feedback = when {
            expected == Trend.RETRY -> "Repeat the flagged measurement. Check the source in Evidence Challenge."
            else -> "Reading 2. ${expected.label}. " + difference(book.values[0].point.y, book.values[1].point.y, book.kind.spoken)
        }
        Body("Your conclusion. ${answer.choice?.label}. ${answer.reason}")
        Notice((if (supported) "Supported. " else "Review the evidence. ") + feedback, !supported)
        LinkAction("Try conclusion again") { book.conclusion = Conclusion() }
    }
}
