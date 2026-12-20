package org.plotback.lab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.*
import kotlin.math.abs

@Composable
private fun pauseText(state: Lesson) = if (state.timed) stringResource(R.string.sm_m_paused_timed)
    else stringResource(R.string.sm_m_paused, state.run.periods.size, 10 - state.run.periods.size)

@Composable
private fun attemptText(attempt: Attempt): String {
    val error = attempt.error
    val difference = when {
        abs(error) < .005 -> stringResource(R.string.sm_on_target)
        error < 0 -> stringResource(R.string.sm_faster, abs(error).fmt())
        else -> stringResource(R.string.sm_slower, error.fmt())
    }
    return stringResource(R.string.sm_att_desc, attempt.run.length, attempt.goal.fmt(),
        attempt.run.observation().total.fmt(), difference,
        stringResource(if (attempt.success) R.string.sm_within else R.string.sm_outside))
}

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
    Display(stringResource(R.string.sm_title))
    SourceLabel(stringResource(R.string.sm_simulated))
    Body(stringResource(R.string.sm_intro))
    Pendulum { .72f }
    Label(stringResource(R.string.sm_first_pred))
    Body(stringResource(R.string.sm_question), MaterialTheme.colorScheme.onSurface)
    for ((answer, text) in listOf("It takes longer" to R.string.sm_a_longer, "It takes less time" to R.string.sm_a_less,
        "It stays the same" to R.string.sm_a_same, "I’m unsure" to R.string.sm_a_unsure)) {
        Action(stringResource(text), primary = false, focusKey = answer) { model.update(model.lesson.begin(answer)) }
    }
    Body(stringResource(R.string.sm_practice_note))
    LinkAction(stringResource(R.string.sm_tracker)) { model.navigate(LabPage.CAMERA) }
}

@Composable
fun Measure(model: LabModel) {
    val state = model.lesson
    val run = state.run
    val count = run.periods.size
    Label(if (state.timed) stringResource(R.string.sm_locked) else stringResource(R.string.sm_practice_n, state.practice.size + 1))
    Display(stringResource(R.string.sm_cm_string, run.length))
    if (state.timed) Body(stringResource(R.string.sm_goal, state.goal.fmt()))
    if (!model.reduceMotion) Pendulum { model.position }
    Panel {
        Text(stringResource(R.string.sm_of_10, count), fontSize = 28.sp, lineHeight = 36.sp,
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { count / 10f }, modifier = Modifier.fillMaxWidth().height(8.dp),
            color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.outline.copy(alpha = .26f))
        val message = when (run.status) {
            Status.READY -> stringResource(if (state.timed) R.string.sm_m_ready_timed else R.string.sm_m_ready)
            Status.RUNNING -> stringResource(R.string.sm_m_running)
            Status.PAUSED -> pauseText(state)
            Status.COMPLETE -> if (state.timed) stringResource(R.string.sm_m_done_timed)
                else stringResource(R.string.sm_m_mean, run.observation().period.fmt())
        }
        Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = if (run.status == Status.PAUSED) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp, lineHeight = 26.sp)
    }
    val action = when (run.status) {
        Status.READY -> stringResource(R.string.sm_start)
        Status.RUNNING -> stringResource(R.string.sm_pause)
        Status.PAUSED -> if (state.timed) stringResource(R.string.sm_restart) else stringResource(R.string.sm_resume)
        Status.COMPLETE -> if (state.timed) stringResource(R.string.sm_continue) else stringResource(R.string.sm_plot_point)
    }
    val actionKey = when (run.status) {
        Status.READY -> "Start simulation"
        Status.RUNNING -> "Pause simulation"
        Status.PAUSED -> if (state.timed) "Restart ten swings" else "Resume practice"
        Status.COMPLETE -> if (state.timed) "Continue" else "Plot a point"
    }
    // Keep the same semantics node across pause and resume.
    Action(action, focusKey = actionKey) {
        when (run.status) {
            Status.READY, Status.PAUSED -> model.play()
            Status.RUNNING -> model.pause()
            Status.COMPLETE -> model.update(state.completeRun())
        }
    }
    if (!state.timed && run.status == Status.RUNNING) Body(stringResource(R.string.sm_try_pause))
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
    Display(stringResource(R.string.sm_plot_data))
    Panel {
        Label(stringResource(R.string.sm_sim_obs, index + 1))
        Body(stringResource(R.string.sm_len_period, reading.lengthCm, reading.period.fmt()))
        Body(stringResource(R.string.sm_p2, reading.squared.fmt()))
    }
    NumericEntry(model.xDraft, stringResource(R.string.sm_x_label), false, stringResource(R.string.sm_unit_cm))
    NumericEntry(model.yDraft, stringResource(R.string.sm_y_label), false, stringResource(R.string.sm_unit_s2))
    if (point == null || dirty) {
        Action(stringResource(if (point == null) R.string.sm_save_point else R.string.sm_save_changes),
            enabled = x != null && y != null, focusKey = if (point == null) "Save point" else "Save changes") {
            if (model.lesson == state) {
                focus.clearFocus()
                audio.stop()
                model.update(state.plot(Point(requireNotNull(x), requireNotNull(y))))
            }
        }
        if (dirty) LinkAction(stringResource(R.string.dl_discard)) { model.loadCoordinates() }
    } else {
        Notice(stringResource(R.string.sm_point_saved))
        if (state.practice.size == state.points.size) {
            val next = lengths.getOrNull(state.practice.size)
            Action(if (next == null) stringResource(R.string.sm_take_challenge) else stringResource(R.string.sm_next_length, next),
                focusKey = if (next == null) "Take the challenge" else "Next length · $next cm") {
                model.update(state.advance())
            }
        }
    }
    if (state.points.size < state.practice.size) {
        val missing = state.points.size
        if (index != missing) Action(stringResource(R.string.sm_enter_obs, missing + 1), enabled = !dirty,
            focusKey = "Enter observation ${missing + 1}") {
            model.selectObservation(missing)
        }
        Body(stringResource(R.string.sm_enter_before, missing + 1))
    }
    if (state.points.isNotEmpty()) {
        Action(stringResource(R.string.dl_undo), false, !dirty, focusKey = "Undo last save") {
            if (model.lesson == state) {
                audio.stop()
                model.update(state.undo())
                model.loadCoordinates()
            }
        }
        if (!dirty && point != null) {
            Label(stringResource(R.string.sm_your_graph))
            Explorer(state.series(), index, model.simView, model, audio, model::selectObservation,
                edit = { model.focus.name = "coordinate-X" })
        }
    }
    Label(stringResource(R.string.sm_orig))
    state.practice.forEachIndexed { i, run ->
        val raw = run.observation()
        Panel {
            Body(stringResource(R.string.sm_obs_line, i + 1, run.length, raw.period.fmt(), raw.squared.fmt()))
        }
        if (i != index && i < state.points.size) {
            LinkAction(stringResource(R.string.sm_edit_obs, i + 1), !dirty) { audio.stop(); model.selectObservation(i) }
        }
    }
}

@Composable
fun Predict(model: LabModel, audio: LabAudio) {
    val state = model.lesson
    Display(stringResource(R.string.sm_target))
    Body(stringResource(R.string.sm_choose_target, tolerance.fmt()))
    Column(Modifier.selectableGroup()) {
        goals.forEach { goal ->
            Option(stringResource(R.string.sm_seconds, goal.fmt()), state.goal == goal) {
                model.update(state.copy(goal = goal, choice = null))
            }
        }
    }
    Label(stringResource(R.string.sm_your_graph))
    Explorer(state.series(), state.selected, model.simView, model, audio, model::selectObservation)
    Body(stringResource(R.string.sm_divide))
    Action(stringResource(R.string.sm_review_edit), false, focusKey = "Review or edit points") { model.back() }
    Label(stringResource(R.string.sm_choose_string))
    lengths.forEach { cm ->
        Action(stringResource(R.string.sm_cm, cm), primary = false, focusKey = "$cm cm") { model.update(state.copy(stage = Stage.CONFIRM, choice = cm)) }
    }
}

@Composable
fun Confirm(model: LabModel) {
    val state = model.lesson
    Display(stringResource(R.string.sm_lock_q))
    Panel {
        ReadingValue(state.choice?.let { stringResource(R.string.sm_cm, it) } ?: "${state.choice} cm")
        Body(stringResource(R.string.sm_ten_in, state.goal.fmt(), tolerance.fmt()))
    }
    Body(stringResource(R.string.sm_try_again_note))
    Action(stringResource(R.string.sm_lock), focusKey = "Lock prediction") { model.update(state.commit()) }
    Action(stringResource(R.string.sm_change), false, focusKey = "Change my choice") { model.back() }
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
    Label(stringResource(R.string.sm_sim_result))
    Display(stringResource(if (latest.success) R.string.sm_reached else R.string.sm_try_length))
    Panel {
        Display(stringResource(R.string.sm_s, latest.run.observation().total.fmt()))
        Body(attemptText(latest))
        Body(stringResource(R.string.sm_longer))
    }
    Action(stringResource(R.string.sm_try_another), focusKey = "Try another prediction") { model.update(state.copy(stage = Stage.PREDICT, choice = null)) }
    Label(stringResource(R.string.sm_session_review), MaterialTheme.colorScheme.primary)
    Body(stringResource(R.string.sm_first_about, when (state.hypothesis) {
        "It takes longer" -> stringResource(R.string.sm_a_longer)
        "It takes less time" -> stringResource(R.string.sm_a_less)
        "It stays the same" -> stringResource(R.string.sm_a_same)
        "I’m unsure" -> stringResource(R.string.sm_a_unsure)
        else -> state.hypothesis
    }))
    state.practice.forEachIndexed { i, run ->
        val observation = run.observation()
        Panel {
            Label(stringResource(R.string.sm_observation_n, i + 1))
            Body(stringResource(R.string.sm_cm_sq, run.length, observation.squared.fmt()))
            state.history.filter { it.index == i }.forEach { edit ->
                val label = stringResource(if (edit.undone) R.string.sm_undo_word else R.string.sm_saved_word)
                val point = edit.point
                Body(if (point == null) stringResource(R.string.sm_undo_removed) else stringResource(R.string.sm_hist, label, point.x, point.y))
            }
            run.interruptedAt.forEach { Body(stringResource(R.string.sm_paused_after, it), MaterialTheme.colorScheme.tertiary) }
        }
    }
    state.attempts.forEachIndexed { i, attempt ->
        Panel {
            Label(stringResource(R.string.sm_attempt, i + 1))
            Body(attemptText(attempt))
            attempt.run.interruptedAt.forEach { Body(stringResource(R.string.sm_restarted, it), MaterialTheme.colorScheme.tertiary) }
            Body(stringResource(R.string.sm_points_lock))
            attempt.points.forEach { Body(stringResource(R.string.sm_pt_line, it.x, it.y)) }
        }
    }
}
