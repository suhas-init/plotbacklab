package org.plotback.lab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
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
    SourceLabel("Simulated motion")
    Body("Can you make ten swings take a chosen time? Try three lengths, plot your results and test your prediction.")
    Pendulum { .72f }
    Label("Your first prediction")
    Body(question, MaterialTheme.colorScheme.onSurface)
    for (answer in listOf("It takes longer", "It takes less time", "It stays the same", "I’m unsure")) {
        Action(answer, primary = false) { model.update(model.lesson.begin(answer)) }
    }
    Body("This practice lesson uses simulated motion. Your work lasts until you clear it or close the app.")
    LinkAction("Try the live motion tracker") { model.navigate(LabPage.CAMERA) }
}

@Composable
fun Measure(model: LabModel) {
    val state = model.lesson
    val run = state.run
    val count = run.periods.size
    Label(if (state.timed) "Simulation · locked prediction" else "Simulation · practice ${state.practice.size + 1} of 3")
    Display("${run.length} cm string")
    if (state.timed) Body("Goal  ·  ${state.goal.fmt()} seconds for ten swings")
    if (!model.reduceMotion) Pendulum { model.position }
    Panel {
        Text("$count of 10 swings", fontSize = 28.sp, lineHeight = 36.sp,
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { count / 10f }, modifier = Modifier.fillMaxWidth().height(8.dp),
            color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.outline.copy(alpha = .26f))
        val message = when (run.status) {
            Status.READY -> if (state.timed) "Complete ten swings in a row. Pausing restarts the count."
                else "One full swing returns to the same position moving in the same direction."
            Status.RUNNING -> "Timing simulated swings…"
            Status.PAUSED -> state.pauseMessage()
            Status.COMPLETE -> if (state.timed) "Ten uninterrupted swings recorded."
                else "Mean period  ·  ${run.observation().period.fmt()} seconds"
        }
        Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = if (run.status == Status.PAUSED) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp, lineHeight = 26.sp)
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
fun Plot(model: LabModel, audio: LabAudio) {
    val state = model.lesson
    val index = state.selected
    val reading = state.practice[index].observation()
    val point = state.points.getOrNull(index)
    val focus = LocalFocusManager.current
    val x = coordinate(model.xDraft.text)
    val y = coordinate(model.yDraft.text)
    val dirty = if (point == null) model.xDraft.text.isNotEmpty() || model.yDraft.text.isNotEmpty()
        else point.x != x || point.y != y
    Display("Plot your data")
    Panel {
        Label("Simulated observation ${index + 1}")
        Body("Length ${reading.lengthCm} cm · Period ${reading.period.fmt()} seconds")
        Body("Period squared ${reading.squared.fmt()} seconds squared, calculated before rounding.")
    }
    NumericEntry(model.xDraft, "X · Length in centimetres", false, "centimetres")
    NumericEntry(model.yDraft, "Y · Period squared in seconds squared", false, "seconds squared")
    if (point == null || dirty) {
        Action(if (point == null) "Save point" else "Save changes", enabled = x != null && y != null) {
            if (model.lesson == state) {
                focus.clearFocus()
                audio.stop()
                model.update(state.plot(Point(requireNotNull(x), requireNotNull(y))))
            }
        }
        if (dirty) LinkAction("Discard changes") { model.loadCoordinates() }
    } else {
        Notice("Point saved")
        if (state.practice.size == state.points.size) {
            val next = lengths.getOrNull(state.practice.size)
            Action(if (next == null) "Take the challenge" else "Next length · $next cm") {
                model.update(state.advance())
            }
        }
    }
    if (state.points.size < state.practice.size) {
        val missing = state.points.size
        if (index != missing) Action("Enter observation ${missing + 1}", enabled = !dirty) {
            model.selectObservation(missing)
        }
        Body("Enter observation ${missing + 1} before adding later points.")
    }
    if (state.points.isNotEmpty()) {
        Action("Undo last save", false, !dirty) {
            if (model.lesson == state) {
                audio.stop()
                model.update(state.undo())
                model.loadCoordinates()
            }
        }
        if (!dirty && point != null) {
            Label("Your graph")
            Explorer(state.series(), index, model.simView, model, audio, model::selectObservation,
                edit = { model.focus.name = "coordinate-X" })
        }
    }
    Label("Original observations")
    state.practice.forEachIndexed { i, run ->
        val raw = run.observation()
        Panel {
            Body("Observation ${i + 1} · ${run.length} cm · ${raw.period.fmt()} seconds · ${raw.squared.fmt()} seconds squared")
        }
        if (i != index && i < state.points.size) {
            LinkAction("Edit observation ${i + 1}", !dirty) { audio.stop(); model.selectObservation(i) }
        }
    }
}

@Composable
fun Predict(model: LabModel, audio: LabAudio) {
    val state = model.lesson
    Display("Target challenge")
    Body("Choose a target for ten full simulated swings. Aim for a result within ${tolerance.fmt()} seconds.")
    Column(Modifier.selectableGroup()) {
        goals.forEach { goal ->
            Option("${goal.fmt()} seconds", state.goal == goal) {
                model.update(state.copy(goal = goal, choice = null))
            }
        }
    }
    Label("Your graph")
    Explorer(state.series(), state.selected, model.simView, model, audio, model::selectObservation)
    Body("Divide the target time by ten, then square that period. Which point comes closest?")
    Action("Review or edit points", false) { model.back() }
    Label("Choose your string")
    lengths.forEach { cm ->
        Action("$cm cm", primary = false) { model.update(state.copy(stage = Stage.CONFIRM, choice = cm)) }
    }
}

@Composable
fun Confirm(model: LabModel) {
    val state = model.lesson
    Display("Lock your choice?")
    Panel {
        ReadingValue("${state.choice} cm")
        Body("Ten swings in ${state.goal.fmt()} seconds, within ${tolerance.fmt()} seconds.")
    }
    Body("You can try again after this run. Your first choice will stay in the review.")
    Action("Lock prediction") { model.update(state.commit()) }
    Action("Change my choice", false) { model.back() }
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
    Label("Simulated result")
    Display(if (latest.success) "Target reached" else "Try another length")
    Panel {
        Display("${latest.run.observation().total.fmt()} s")
        Body(latest.description())
        Body("Longer strings swing more slowly. What would you keep or change?")
    }
    Action("Try another prediction") { model.update(state.copy(stage = Stage.PREDICT, choice = null)) }
    Label("Session review", MaterialTheme.colorScheme.primary)
    Body("First prediction about a longer string: ${state.hypothesis}")
    state.practice.forEachIndexed { i, run ->
        val observation = run.observation()
        Panel {
            Label("Observation ${i + 1}")
            Body("${run.length} cm   ·   ${observation.squared.fmt()} seconds squared")
            state.history.filter { it.index == i }.forEach { edit ->
                val label = if (edit.undone) "Undo" else "Saved"
                val point = edit.point
                Body(if (point == null) "Undo · point removed" else "$label · ${point.x} cm, ${point.y} s²")
            }
            run.interruptedAt.forEach { Body("Practice paused after $it swings.", MaterialTheme.colorScheme.tertiary) }
        }
    }
    state.attempts.forEachIndexed { i, attempt ->
        Panel {
            Label("Attempt ${i + 1}")
            Body(attempt.description())
            attempt.run.interruptedAt.forEach { Body("Restarted after $it swings.", MaterialTheme.colorScheme.tertiary) }
            Body("Points at lock")
            attempt.points.forEach { Body("${it.x} cm   ·   ${it.y} s²") }
        }
    }
}
