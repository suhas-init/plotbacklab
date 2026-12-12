package org.plotback.lab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.*
import kotlin.math.abs

private const val question = "What happens to the time for one full swing when the string gets longer?"

fun Lesson.pauseMessage() = if (timed)
    "Timed run interrupted. Start ten fresh swings." else
    "Paused. ${run.periods.size} saved. ${10 - run.periods.size} full swings left."

fun Lesson.summary(): String = "Simulation. " + when (stage) {
    Stage.INTRO -> "Pendulum lab. Explore three string lengths and predict a target time. $question"
    Stage.MEASURE -> "${run.length} centimetres. " + when (run.status) {
        Status.READY -> if (timed) "Your choice is locked. Start ten uninterrupted swings."
            else "Start a practice run of ten swings. You can pause and resume."
        Status.RUNNING -> "${run.periods.size} of ten swings complete."
        Status.PAUSED -> pauseMessage()
        Status.COMPLETE -> if (timed) "Ten complete. Continue to your prediction."
            else "Ten complete. Period ${run.observation().period.fmt()} seconds. Plot your point."
    }
    Stage.GRAPH -> {
        val observation = practice[selected].observation()
        val point = points.getOrNull(selected)
        "Observation ${selected + 1}. Length ${observation.lengthCm} centimetres. " +
            "Squared period ${observation.squared.fmt()} seconds squared. " +
            if (point == null) "Enter your graph coordinates."
            else "Your point, ${point.x} centimetres, ${point.y} seconds squared."
    }
    Stage.PREDICT -> "Target ${goal.fmt()} seconds for ten swings. Choose a length using your graph."
    Stage.CONFIRM -> "You chose $choice centimetres for ${goal.fmt()} seconds. Lock this choice or change it."
    Stage.REVEAL -> "Ten swings complete. Reveal your result when ready."
    Stage.REVIEW -> attempts.last().description()
}

@Composable
fun Intro(model: LabModel) {
    Display("Pendulum lab")
    Body("Can you make ten swings take a chosen time? Try three lengths, plot your results and test your prediction.")
    Pendulum { .72f }
    Label("YOUR FIRST PREDICTION")
    Body(question, Color.White)
    for (answer in listOf("It takes longer", "It takes less time", "It stays the same", "I’m unsure")) {
        Action(answer, primary = false) { model.update(model.lesson.begin(answer)) }
    }
    Body("This practice lesson uses simulated motion. Your work lasts until you clear it or close the app.")
}

@Composable
fun Measure(model: LabModel) {
    val state = model.lesson
    val run = state.run
    val count = run.periods.size
    Label(if (state.timed) "LOCKED PREDICTION" else "PRACTICE  •  ${state.practice.size + 1} OF 3")
    Display("${run.length} cm string")
    if (state.timed) Body("Goal  ·  ${state.goal.fmt()} seconds for ten swings")
    if (!model.reduceMotion) Pendulum { model.position }
    Panel {
        Text("$count of 10 swings", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { count / 10f }, modifier = Modifier.fillMaxWidth().height(8.dp),
            color = Mint, trackColor = MaterialTheme.colorScheme.outline.copy(alpha = .4f))
        val message = when (run.status) {
            Status.READY -> if (state.timed) "Complete ten swings in a row. Pausing restarts the count."
                else "One full swing returns to the same position moving in the same direction."
            Status.RUNNING -> "Timing simulated swings…"
            Status.PAUSED -> state.pauseMessage()
            Status.COMPLETE -> if (state.timed) "Ten uninterrupted swings recorded."
                else "Mean period  ·  ${run.observation().period.fmt()} seconds"
        }
        Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = if (run.status == Status.PAUSED) Gold else Color.White, fontSize = 18.sp)
    }
    val action = when (run.status) {
        Status.READY -> "Start simulation"
        Status.RUNNING -> "Pause simulation"
        Status.PAUSED -> if (state.timed) "Restart ten swings" else "Resume practice"
        Status.COMPLETE -> if (state.timed) "Continue" else "Plot a point"
    }
    // Keep the same semantics node across pause and resume.
    Action(action) {
        when (run.status) {
            Status.READY, Status.PAUSED -> model.play()
            Status.RUNNING -> model.pause()
            Status.COMPLETE -> model.update(state.completeRun())
        }
    }
    if (!state.timed && run.status == Status.RUNNING) Body("Try a pause. Completed swings will stay in your record.")
}

@Composable
fun Plot(model: LabModel, audio: Feedback) {
    val state = model.lesson
    val index = state.selected
    val reading = state.practice[index].observation()
    val point = state.points.getOrNull(index)
    val focus = LocalFocusManager.current
    var x by rememberSaveable(index, point) { mutableStateOf(point?.x?.toString() ?: "") }
    var y by rememberSaveable(index, point) { mutableStateOf(point?.y?.toString() ?: "") }
    val draftX = coordinate(x)
    val draftY = coordinate(y)
    val changed = point == null || point.x != draftX || point.y != draftY
    Display("Plot your data")
    Panel {
        Label("OBSERVATION ${index + 1}")
        Body("Length   ${reading.lengthCm} cm", Color.White)
        Body("Period   ${reading.period.fmt()} s")
        Body("Period²   ${reading.squared.fmt()} s²", Color.White)
        Body("Period² uses the full precision of the simulated period.")
    }
    Body("Enter your own X and Y values. You can revise either coordinate.")
    CoordinateField("X · Length (cm)", x) { x = it }
    CoordinateField("Y · Period squared (s²)", y) { y = it }
    if (changed) {
        Action(if (point == null) "Save point" else "Save changes",
            enabled = draftX != null && draftY != null) {
            focus.clearFocus()
            model.update(state.plot(Point(requireNotNull(draftX), requireNotNull(draftY))))
        }
        if (point != null) Action("Discard changes", false) {
            x = point.x.toString()
            y = point.y.toString()
        }
    } else {
        Text("Point saved", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Mint)
    }
    if (state.points.isNotEmpty()) {
        PointList(state, audio)
        Action("Undo last save", false, enabled = !changed || (x.isEmpty() && y.isEmpty())) { model.update(state.undo()) }
    }
    if (state.practice.size > 1 && !changed) {
        Label("SELECT AN OBSERVATION TO EDIT")
        state.practice.take(state.points.size + 1).forEachIndexed { i, run ->
            Option("Observation ${i + 1}  ·  ${run.length} cm", i == index) {
                model.update(state.copy(selected = i))
            }
        }
    }
    if (!changed && state.points.size == state.practice.size) {
        val next = lengths.getOrNull(state.practice.size)
        Action(if (next == null) "Take the challenge" else "Next length · $next cm") {
            model.update(state.advance())
        }
    }
}

internal fun coordinate(value: String): Double? {
    if (!value.trim().matches(Regex("""[+-]?(?:\d+(?:[.,]\d*)?|[.,]\d+)"""))) return null
    return value.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

@Composable
internal fun CoordinateField(
    label: String, text: String, hint: String = "Enter one decimal number.",
    invalid: Boolean = coordinate(text) == null, update: (String) -> Unit
) {
    val error = text.isNotEmpty() && invalid
    OutlinedTextField(value = text, onValueChange = { if (it.length <= 16) update(it) },
        modifier = Modifier.fillMaxWidth(), singleLine = true, isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        label = { Text(label) },
        supportingText = if (error) ({ Text(hint) }) else null)
}

@Composable
private fun PointList(state: Lesson, audio: Feedback) {
    Panel {
        Label("YOUR GRAPH")
        Graph(state.points, state.selected)
        state.points.forEachIndexed { i, point ->
            Text("${i + 1}.   ${point.x} cm   ·   ${point.y} s²",
                Modifier.clearAndSetSemantics {
                    contentDescription = "Point ${i + 1}. X, ${point.x} centimetres. Y, ${point.y} seconds squared."
                }, color = if (state.selected == i) Gold else Color.White, fontSize = 18.sp)
        }
        Body("Hear points in order of length. Higher tones mean larger squared periods within this graph.")
        Action("Play graph tones", false) { audio.playGraph(state.points) }
    }
}

@Composable
fun Predict(model: LabModel) {
    val state = model.lesson
    Display("Target challenge")
    Body("Choose a target for ten full swings. Aim for a result within ${tolerance.fmt()} seconds.")
    goals.forEach { goal ->
        Option("${goal.fmt()} seconds", state.goal == goal) {
            model.update(state.copy(goal = goal, choice = null))
        }
    }
    Panel {
        Label("YOUR GRAPH")
        Graph(state.points, -1)
        state.points.forEach { Body("${it.x} cm   ·   ${it.y} seconds squared") }
        Body("Divide the target time by ten, then square that period. Which point comes closest?")
    }
    Action("Review or edit points", false) { model.update(state.copy(stage = Stage.GRAPH, choice = null)) }
    Label("CHOOSE YOUR STRING")
    lengths.forEach { cm ->
        Action("$cm cm", primary = false) {
            model.update(state.copy(stage = Stage.CONFIRM, choice = cm))
        }
    }
}

@Composable
fun Confirm(model: LabModel) {
    val state = model.lesson
    Display("Lock your choice?")
    Panel {
        Label("YOUR PREDICTION")
        Display("${state.choice} cm")
        Body("Ten swings in ${state.goal.fmt()} seconds, within ${tolerance.fmt()} seconds.")
    }
    Body("You can try again after this run. Your first choice will stay in the review.")
    Action("Lock prediction") { model.update(state.commit()) }
    Action("Change my choice", false) { model.update(state.copy(stage = Stage.PREDICT, choice = null)) }
}

private fun Attempt.description(): String {
    val difference = when {
        abs(error) < .005 -> "On target"
        error < 0 -> "${abs(error).fmt()} seconds faster"
        else -> "${error.fmt()} seconds slower"
    }
    return "${run.length} cm for a ${goal.fmt()} second goal. " +
        "Ten swings took ${run.observation().total.fmt()} seconds. $difference. " +
        if (success) "Within tolerance." else "Outside tolerance."
}

@Composable
fun Review(model: LabModel) {
    val state = model.lesson
    val latest = state.attempts.last()
    Label("SIMULATED RESULT")
    Display(if (latest.success) "Target reached" else "Try another length")
    Panel {
        Display("${latest.run.observation().total.fmt()} s")
        Body(latest.description())
        Body("Longer strings swing more slowly. What would you keep or change?")
    }
    Action("Try another prediction") { model.update(state.copy(stage = Stage.PREDICT, choice = null)) }
    Label("SESSION REVIEW", Lilac)
    Body("First prediction about a longer string: ${state.hypothesis}")
    state.practice.forEachIndexed { i, run ->
        val observation = run.observation()
        Panel {
            Label("OBSERVATION ${i + 1}")
            Body("${run.length} cm   ·   ${observation.squared.fmt()} seconds squared")
            state.history.filter { it.index == i }.forEach { edit ->
                val label = if (edit.undone) "Undo" else "Saved"
                val point = edit.point
                Body(if (point == null) "Undo · point removed" else "$label · ${point.x} cm, ${point.y} s²")
            }
            run.interruptedAt.forEach { Body("Practice paused after $it swings.", Gold) }
        }
    }
    state.attempts.forEachIndexed { i, attempt ->
        Panel {
            Label("ATTEMPT ${i + 1}")
            Body(attempt.description())
            attempt.run.interruptedAt.forEach { Body("Restarted after $it swings.", Gold) }
            Body("Points at lock")
            attempt.points.forEach { Body("${it.x} cm   ·   ${it.y} s²") }
        }
    }
}
