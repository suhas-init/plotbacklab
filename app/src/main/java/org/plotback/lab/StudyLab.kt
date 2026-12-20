package org.plotback.lab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.plotback.lab.domain.*

/**
 * Shared guided structure for the studies: question, apparatus and safety, prediction,
 * capture, table, graph, inference, practice assessment and review of saved work.
 */
@Composable
internal fun GuidedStages(
    model: LabModel, audio: LabAudio, study: GuidedStudy,
    capture: @Composable () -> Unit
) {
    when (study.stage) {
        StudyStage.QUESTION -> {
            Display(study.name)
            Body(study.question)
            Body(stringResource(R.string.st_guided))
            Action(stringResource(R.string.st_begin), focusKey = "Begin investigation") { study.begin() }
        }
        StudyStage.SETUP -> {
            Display(stringResource(R.string.st_setup))
            study.safety.forEachIndexed { index, line ->
                Panel { Body("${index + 1}. $line") }
            }
            Action(stringResource(R.string.st_continue_pred), focusKey = "Continue to prediction") { study.advance() }
        }
        StudyStage.PREDICT -> {
            Display(stringResource(R.string.st_your_pred))
            Body(study.question)
            Body(stringResource(R.string.st_choose_pred))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                study.predictionOptions.forEach { option ->
                    Option(option, study.prediction == option) { study.predict(option) }
                }
            }
        }
        StudyStage.CAPTURE -> {
            Display(study.stage.title)
            capture()
        }
        StudyStage.TABLE -> {
            Display(stringResource(R.string.st_table))
            if (study.tableLines().all { it == "No runs yet." || it == "No trials yet." }) {
                Body(stringResource(R.string.st_no_records))
            }
            study.tableLines().forEach { line ->
                Panel { Body(line) }
            }
            PairActions(stringResource(R.string.st_back_measure), stringResource(R.string.st_continue_graph), {
                study.back()
            }, {
                study.advance()
            })
        }
        StudyStage.GRAPH -> {
            Display(stringResource(R.string.st_graph))
            val series = study.graphSeries()
            if (series == null) {
                Body(stringResource(R.string.st_no_plot))
                LinkAction(stringResource(R.string.st_back_measure)) { study.back() }
            } else {
                Body(stringResource(R.string.st_graph_help,
                    stringResource(if (study is PendulumStudy) R.string.st_lengths_word else R.string.st_trials_word)))
                Explorer(series, study.selected, study.view, model, audio, select = { study.selected = it }) {
                    Action(stringResource(R.string.st_continue_infer), focusKey = "Continue to inference") { study.advance() }
                }
            }
        }
        StudyStage.INFER -> {
            Display(stringResource(R.string.st_infer))
            study.inference().forEach { line -> Panel { Body(line) } }
            Body(stringResource(R.string.st_compare_note))
            Action(stringResource(R.string.st_continue_assess), focusKey = "Continue to assessment") { study.advance() }
        }
        StudyStage.VIVA -> AssessmentStages(model, audio, study)
        StudyStage.REVIEW -> SavedDocStages(model, audio, study)
    }
    Notice(study.notice, study.notice.contains("does not fit") || study.notice.contains("too "))
}

@Composable
internal fun StudyLab(model: LabModel, audio: LabAudio, study: PendulumStudy, open: (LabPage) -> Unit) {
    GuidedStages(model, audio, study) { PendulumCapture(model, audio, study) }
}

@Composable
internal fun DissolveLab(model: LabModel, audio: LabAudio, study: DissolveStudy, open: (LabPage) -> Unit) {
    GuidedStages(model, audio, study) { DissolveCapture(model, audio, study) }
}

@Composable
private fun PendulumCapture(model: LabModel, audio: LabAudio, study: PendulumStudy) {
    val haptic = LocalHapticFeedback.current
    val res = androidx.compose.ui.platform.LocalResources.current
    Body(stringResource(R.string.st_measure_length, study.cycles))
    NumericEntry(study.lengthDraft, stringResource(R.string.st_length_label), false, stringResource(R.string.st_unit_m))
    if (study.lengthDraft.text.isNotEmpty() &&
        (coordinate(study.lengthDraft.text)?.let { study.acceptableLength(it) } == false)) {
        Notice(stringResource(R.string.st_len_range), true)
    }
    Action(stringResource(R.string.st_use_length), enabled = coordinate(study.lengthDraft.text)?.let {
        study.acceptableLength(it)
    } == true, focusKey = "Use this length") {
        if (!study.enterLength()) study.notice = res.getString(R.string.st_could_not_use)
    }
    study.currentLength?.let { metres ->
        Label(stringResource(R.string.st_timing_runs, metres.number()))
        Body(stringResource(R.string.st_timer_help, study.cycles))
        PairActions(stringResource(R.string.st_count5), stringResource(R.string.st_count10),
            { study.updateCycles(5) }, { study.updateCycles(10) })
        if (!study.timing) {
            Action(stringResource(R.string.st_start_timing), focusKey = "Start timing") {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!model.quiet && !audio.touchExploration) audio.read(res.getString(R.string.st_timing_started))
                study.startTiming()
            }
            Action(stringResource(R.string.st_sim_swing), false, focusKey = "Time a simulated swing · labelled simulation") {
                study.timeSimulated()
            }
        } else {
            Action(stringResource(R.string.st_stop_timing, study.cycles), focusKey = "Stop timing after ${study.cycles} complete swings") {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val ok = study.stopTiming()
                if (!model.quiet && !audio.touchExploration) audio.read(study.notice)
                if (ok && model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
        Body(stringResource(R.string.st_sim_note))
        study.lastRun?.let { run ->
            Panel {
                Body(stringResource(R.string.st_last_run, run.period.measured(), run.seconds.measured(), run.cycles, run.origin))
            }
        }
        LinkAction(stringResource(R.string.st_undo_run)) { study.undoLast() }
        Label(stringResource(R.string.st_add_second))
    }
    if (study.lengths.isNotEmpty()) {
        Panel {
            Label(stringResource(R.string.st_lengths_so_far))
            study.tableLines().forEach { line -> Body(line) }
        }
        Action(stringResource(R.string.st_continue_table), enabled = study.lengths.any { it.runs.isNotEmpty() }, focusKey = "Continue to table") { study.goTable() }
    }
}

@Composable
private fun DissolveCapture(model: LabModel, audio: LabAudio, study: DissolveStudy) {
    val haptic = LocalHapticFeedback.current
    val res = androidx.compose.ui.platform.LocalResources.current
    Body(stringResource(R.string.st_dis_help))
    Label(stringResource(R.string.st_condition))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Option(stringResource(R.string.st_stirred), study.stirred) { study.stirred = true }
        Option(stringResource(R.string.st_not_stirred), !study.stirred) { study.stirred = false }
    }
    Label(stringResource(R.string.st_who))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            "Partner observed the endpoint" to R.string.st_obs_partner,
            "I observed, partner agreed" to R.string.st_obs_me,
            "Both of us observed it together" to R.string.st_obs_both
        ).forEach { (option, text) ->
            Option(stringResource(text), study.observer == option) { study.observer = option }
        }
    }
    if (!study.timing) {
        Action(stringResource(R.string.st_start_trial), focusKey = "Start trial when the sugar goes in") {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (!model.quiet && !audio.touchExploration) audio.read(res.getString(R.string.st_trial_started))
            study.startTrial()
        }
    } else {
        Action(stringResource(R.string.st_dissolved), focusKey = "Fully dissolved · stop the trial") {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val ok = study.stopTrial()
            if (!model.quiet && !audio.touchExploration) audio.read(study.notice)
            if (ok && model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    if (study.trials.isNotEmpty()) {
        Panel {
            Label(stringResource(R.string.st_trials_so_far))
            study.tableLines().forEach { line -> Body(line) }
        }
        LinkAction(stringResource(R.string.st_undo_trial)) { study.undoLast() }
        Action(stringResource(R.string.st_continue_table), focusKey = "Continue to table") { study.goTable() }
    }
}

@Composable
private fun AssessmentStages(model: LabModel, audio: LabAudio, study: GuidedStudy) {
    val assessment = study.assessment
    val res = androidx.compose.ui.platform.LocalResources.current
    if (!assessment.submitted) {
        Display(stringResource(R.string.st_practice_assess))
        Body(stringResource(R.string.st_answer_every))
        assessment.questions.forEachIndexed { index, question ->
            Panel {
                Label(stringResource(R.string.st_question_n, index + 1, assessment.questions.size))
                Body(question.prompt)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.options.forEachIndexed { option, text ->
                        Option(text, assessment.choices[index] == option) { assessment.choose(index, option) }
                    }
                }
            }
        }
        Panel {
            Label(stringResource(R.string.st_your_expl))
            val why = stringResource(R.string.st_why)
            OutlinedTextField(assessment.explanation, {
                assessment.explanation = it.take(600)
                audio.stop()
            }, label = { Text(why) }, maxLines = 4)
        }
        Action(stringResource(R.string.st_submit), enabled = assessment.complete, focusKey = "Submit assessment") { audio.stop(); assessment.submit() }
    } else {
        Display(stringResource(R.string.st_review))
        study.rubric().forEach { line ->
            Panel {
                Label(stringResource(if (line.met) R.string.st_met else R.string.st_not_yet, line.dimension))
                Body(line.feedback)
            }
        }
        Label(stringResource(R.string.st_model_answers))
        assessment.questions.forEachIndexed { index, question ->
            Panel {
                Body(stringResource(R.string.st_question_prompt, index + 1, question.prompt))
                Body(stringResource(R.string.st_model_answer, question.modelAnswer), MaterialTheme.colorScheme.onSurface)
            }
        }
        if (assessment.explanation.isNotEmpty()) {
            Panel {
                Label(stringResource(R.string.st_your_expl))
                Body(assessment.explanation)
            }
        }
        Action(stringResource(R.string.st_save), focusKey = "Save investigation") {
            if (study.saveModel(model)) study.notice = res.getString(R.string.st_saved_note)
            else study.notice = res.getString(R.string.st_save_fail)
        }
        study.lastSaved?.let { doc ->
            var exported by remember { mutableStateOf<Boolean?>(null) }
            ExportAction(doc) { ok -> exported = ok }
            exported?.let { Notice(stringResource(if (it) R.string.st_exported else R.string.st_export_fail), !it) }
        }
        LinkAction(stringResource(R.string.st_try_again)) { study.assessment.reset() }
    }
}

@Composable
private fun SavedDocStages(model: LabModel, audio: LabAudio, study: GuidedStudy) {
    val doc = study.savedDoc ?: run {
        Body(stringResource(R.string.st_no_saved))
        LinkAction(stringResource(R.string.st_fresh)) { study.clear() }
        return
    }
    Display(doc.title)
    SourceLabel(stringResource(R.string.st_saved_label))
    Body(stringResource(R.string.st_exp_units, doc.experiment, doc.units))
    doc.prediction?.let { Panel { Label(stringResource(R.string.st_pred_rec)); Body(it) } }
    Label(stringResource(R.string.st_records))
    doc.readings.forEach { item ->
        Panel {
            Label(item.name)
            Body(stringResource(R.string.st_value, item.entry?.measured() ?: stringResource(R.string.st_missing), doc.units, item.origin))
            item.warning?.let { Body(stringResource(R.string.st_quality, it), MaterialTheme.colorScheme.error) }
        }
    }
    if (doc.rows.isNotEmpty()) {
        Label(stringResource(R.string.st_study_rows))
        doc.rows.forEach { item -> Panel { Body(item.detail) } }
    }
    if (doc.answers.isNotEmpty()) {
        Label(stringResource(R.string.st_assess_answers))
        doc.answers.forEachIndexed { index, answer ->
            Panel { Body(stringResource(R.string.st_attempt, index + 1, answer.index + 1, answer.decision)) }
        }
    }
    if (doc.peer.isNotEmpty()) {
        Label(stringResource(R.string.st_peer_reviews))
        doc.peer.forEach { item ->
            Panel {
                Body(stringResource(R.string.st_peer_line, item.index + 1, item.decision, item.reason, item.mindChange,
                    stringResource(if (item.supported) R.string.st_supported else R.string.st_not_supported)))
            }
        }
    }
    if (doc.explanation.isNotEmpty()) {
        Label(stringResource(R.string.st_student_expl))
        Panel { Body(doc.explanation) }
    }
    var exported by remember { mutableStateOf<Boolean?>(null) }
    ExportAction(doc) { ok -> exported = ok }
    exported?.let { Notice(stringResource(if (it) R.string.st_exported else R.string.st_export_fail), !it) }
    LinkAction(stringResource(R.string.st_fresh)) { study.clear() }
}
