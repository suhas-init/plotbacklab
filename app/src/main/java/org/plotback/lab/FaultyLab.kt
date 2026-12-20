package org.plotback.lab

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.plotback.lab.domain.*

/**
 * Find the faulty trial. One primary action per screen, a stringResource(R.string.where_am_i) action that reads
 * progress, and no answer, hint or model solution before a record has been committed.
 */
@Composable
internal fun FaultyLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    val session = model.faulty
    var status by remember { mutableStateOf("") }
    when (session.stage) {
        FaultStage.WELCOME -> {
            Welcome(session)
            org.plotback.lab.science.ScienceEntry(model, audio)
        }
        FaultStage.SETUP -> Setup(session)
        FaultStage.PREDICT -> Predict(session)
        FaultStage.LENGTH -> Length(session)
        FaultStage.MEASURE -> Measure(model, session, audio, open)
        FaultStage.COUNT -> Count(session)
        FaultStage.WRITE -> Write(session)
        FaultStage.CASE -> CaseFlow(session, audio)
        FaultStage.TRANSFER -> TransferStep(session)
        FaultStage.GRAPH -> GraphStep(model, session, audio)
        FaultStage.EXPLAIN -> Explain(model, session, audio)
        FaultStage.DONE -> Done(model, session, audio)
        FaultStage.REVIEW -> Review(model, session, audio)
    }
    Notice(session.notice, session.notice.contains("not") || session.notice.contains("Use "))
    if (session.stage != FaultStage.WELCOME && session.stage != FaultStage.REVIEW) {
        PairActions(stringResource(R.string.where_am_i), stringResource(R.string.f_repeat_instruction), {
            status = session.whereAmI()
            if (!model.quiet) audio.read(status)
        }, { if (!model.quiet) audio.read(session.readback()) })
        if (status.isNotEmpty()) Notice(status)
        if (session.stage == FaultStage.CASE && session.caseStep != CaseStep.FEEDBACK) {
            LinkAction(stringResource(R.string.f_restart_record)) { session.restartStep() }
        }
    }
}

@Composable
private fun Entry(label: String, draft: Draft, integer: Boolean, unit: String) {
    NumericEntry(draft, label, integer, unit)
}

@Composable
private fun Welcome(session: FaultySession) {
    Display(stringResource(R.string.page_faulty_title))
    Body(stringResource(R.string.f_welcome))
    SourceLabel(stringResource(R.string.f_practice_only))
    Action(stringResource(R.string.f_time_real)) { session.begin(FaultMode.LIVE) }
    Action(stringResource(R.string.f_practise_supplied), false) { session.begin(FaultMode.PRACTICE) }
    Body(stringResource(R.string.f_welcome_note))
}

@Composable
private fun Setup(session: FaultySession) {
    Display(stringResource(R.string.f_setup_title))
    listOf(
        stringResource(R.string.f_setup_1),
        stringResource(R.string.f_setup_2),
        stringResource(R.string.f_setup_3),
        stringResource(R.string.f_setup_4),
        stringResource(R.string.f_setup_5)
    ).forEachIndexed { i, line -> Panel { Body("${i + 1}. $line") } }
    Action(stringResource(R.string.f_setup_continue)) { session.toPrediction() }
}

@Composable
private fun Predict(session: FaultySession) {
    Display(stringResource(R.string.act_your_prediction))
    Body(stringResource(R.string.f_predict_q))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(stringResource(R.string.f_predict_longer), stringResource(R.string.f_predict_shorter), stringResource(R.string.f_predict_same)).forEach { option ->
            Option(option, session.prediction == option) { session.predict(option) }
        }
    }
}

@Composable
private fun Length(session: FaultySession) {
    Display(stringResource(R.string.f_length_title))
    Body(stringResource(R.string.f_length_note))
    Entry(stringResource(R.string.f_length_label), session.lengthDraft, false, "m")
    Action(stringResource(R.string.f_length_use), enabled = Strict.decimal(session.lengthDraft.text) != null) {
        session.useLength(session.lengthDraft.text)
    }
}

@Composable
private fun Measure(model: LabModel, session: FaultySession, audio: LabAudio, open: (LabPage) -> Unit) {
    val haptic = LocalHapticFeedback.current
    var counting by remember { mutableStateOf("") }
    val countWords = listOf(stringResource(R.string.f_three), stringResource(R.string.f_two), stringResource(R.string.f_one))
    val goWord = stringResource(R.string.f_go)
    LaunchedEffect(session.phase) {
        if (session.phase == MeasurePhase.COUNTDOWN) {
            for (word in countWords) {
                counting = word
                if (!model.quiet) audio.read(word)
                delay(1000)
            }
            counting = goWord
            if (!model.quiet) audio.read(goWord)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            session.go()
        }
    }
    when (session.phase) {
        MeasurePhase.READY -> {
            Display(stringResource(R.string.f_time_ten))
            Body(stringResource(R.string.f_ready_note, session.metres?.number().orEmpty()))
            Action(stringResource(R.string.f_start_countdown)) { session.beginCountdown() }
            LinkAction(stringResource(R.string.f_use_second_phone)) {
                model.duo.returnToFaulty = true
                open(LabPage.DUO)
            }
            LinkAction(stringResource(R.string.f_camera_experimental)) { open(LabPage.CAMERA) }
        }
        MeasurePhase.COUNTDOWN -> {
            Display(counting.ifEmpty { stringResource(R.string.f_get_ready) })
            Body(stringResource(R.string.f_release))
            LinkAction(stringResource(R.string.f_cancel)) { session.cancelTiming() }
        }
        MeasurePhase.TIMING -> {
            Display(stringResource(R.string.f_timing))
            Body(stringResource(R.string.f_count_note))
            Action(stringResource(R.string.f_stop_timing)) { audio.stop(); session.stopTiming() }
            LinkAction(stringResource(R.string.f_cancel_timing)) { session.cancelTiming() }
        }
    }
}

@Composable
private fun Count(session: FaultySession) {
    Display(stringResource(R.string.f_how_many))
    Body(stringResource(R.string.f_timer_stopped, session.pendingSeconds?.oneDp().orEmpty()))
    Entry(stringResource(R.string.f_cycles_counted), session.countDraft, true, stringResource(R.string.f_cycles_unit))
    Action(stringResource(R.string.f_confirm_count), enabled = Strict.count(session.countDraft.text) != null) {
        session.confirmCount(session.countDraft.text)
    }
    LinkAction(stringResource(R.string.f_lost_count)) { session.confirmCount(null) }
}

@Composable
private fun Write(session: FaultySession) {
    val last = session.observations.lastOrNull()
    Display(stringResource(R.string.f_write_title))
    Body(stringResource(R.string.f_timer_showed, last?.totalSeconds?.oneDp().orEmpty()))
    Entry(stringResource(R.string.f_period_label), session.writtenDraft, false, "s")
    Action(stringResource(R.string.f_write_it), enabled = Strict.decimal(session.writtenDraft.text) != null) {
        session.writeEntry(session.writtenDraft.text)
    }
}

@Composable
private fun CaseFlow(session: FaultySession, audio: LabAudio) {
    val record = session.currentRecord ?: return
    val total = session.queue.size
    Label(if (session.caseIndex < 0) stringResource(R.string.f_own_timing) else stringResource(R.string.f_record_of, session.caseIndex + 1, total))
    SourceLabel(if (record.provenance.live) stringResource(R.string.f_own_timing_prov, provenanceText(record.provenance)) else stringResource(R.string.f_supplied_case))
    Panel { Body(tx(record.setting), MaterialTheme.colorScheme.onSurface) }
    if (session.caseStep != CaseStep.FEEDBACK) {
        Panel {
            Label(stringResource(R.string.f_show_parts))
            var open by remember(record.id, session.caseStep) { mutableStateOf(false) }
            if (!open) LinkAction(stringResource(R.string.f_show_total)) { open = true }
            else {
                Body(stringResource(R.string.f_orig_total, record.timerSeconds.oneDp()))
                Body(stringResource(R.string.f_count_of_cycles) + (if (record.usableCount) "${record.cycles}." else stringResource(R.string.f_not_reliable)))
                Body(stringResource(R.string.f_unit_note, record.writtenText))
            }
        }
    }
    when (session.caseStep) {
        CaseStep.MEANING -> {
            Display(stringResource(R.string.f_what_mean, record.written.oneDp()))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Meaning.entries.forEach { option -> Option(option.text(), session.meaning == option) { session.chooseMeaning(option) } }
            }
        }
        CaseStep.DERIVE -> {
            Display(stringResource(R.string.f_one_period))
            Body(stringResource(R.string.f_derive_q))
            Entry(stringResource(R.string.f_period_label), session.derivedDraft, false, "s")
            Action(stringResource(R.string.f_use_period), enabled = Strict.decimal(session.derivedDraft.text) != null) {
                session.enterDerived(session.derivedDraft.text)
            }
            Action(stringResource(R.string.f_cannot_period), false) { session.cannotDeriveYet() }
        }
        CaseStep.DECIDE -> {
            Display(stringResource(R.string.f_what_do))
            TrialDecision.entries.forEach { choice -> Action(choice.text(), false) { session.decide(choice) } }
        }
        CaseStep.REASON -> {
            Display(stringResource(R.string.f_why))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Fault.entries.forEach { option -> Option(option.text(), session.reason == option) { session.reason = option } }
            }
            OutlinedTextField(session.ownWords, { session.ownWords = it.take(300) },
                Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.f_or_own)) }, maxLines = 3)
            Action(stringResource(R.string.f_continue), enabled = session.reason != null || session.ownWords.isNotBlank()) {
                audio.stop(); session.giveReason(session.reason, session.ownWords)
            }
        }
        CaseStep.CONFIDENCE -> {
            Display(stringResource(R.string.f_how_sure))
            Confidence.entries.forEach { level -> Action(level.text(), false) { session.commit(level) } }
        }
        CaseStep.FEEDBACK -> Feedback(session, audio, record)
    }
}

@Composable
private fun Feedback(session: FaultySession, audio: LabAudio, record: TrialRecord) {
    val attempt = session.lastAttempt ?: return
    val last = session.caseIndex >= 0 && session.caseIndex == session.queue.lastIndex
    Display(if (attempt.grade.allOk) stringResource(R.string.f_matches) else stringResource(R.string.f_check_evidence))
    Panel {
        Label(stringResource(R.string.f_what_answered))
        Body(session.describe(attempt))
    }
    Panel {
        Label(stringResource(R.string.f_the_evidence))
        attempt.grade.feedback.forEach { Body(it) }
    }
    Action(if (session.caseIndex < 0 && session.transferDone) stringResource(R.string.f_back_graph)
    else if (last) stringResource(R.string.f_new_reading_go) else stringResource(R.string.f_next_record)) { audio.stop(); session.nextRecord() }
    LinkAction(stringResource(R.string.f_try_again)) { audio.stop(); session.tryAgain() }
    LinkAction(stringResource(R.string.f_read_check)) { audio.read(attempt.grade.feedback.joinToString(" ")) }
}

@Composable
private fun TransferStep(session: FaultySession) {
    Display(stringResource(R.string.f_new_reading))
    Body(tx(Transfer.PROMPT))
    Entry(stringResource(R.string.f_one_period_sec), session.transferDraft, false, "s")
    Action(stringResource(R.string.f_check_answer), enabled = Strict.decimal(session.transferDraft.text) != null && !session.transferDone) {
        session.submitTransfer()
    }
    Notice(session.transferNote, !session.transferDone && session.transferNote.isNotEmpty())
    if (session.transferDone) Action(stringResource(R.string.f_continue_graph)) { session.toGraph() }
}

@Composable
private fun GraphStep(model: LabModel, session: FaultySession, audio: LabAudio) {
    val (observations, example) = session.graphObservations()
    val fit = fitPeriodSquared(observations)
    val live = session.liveObservations
    Display(stringResource(R.string.f_graph_title))
    SourceLabel(if (example) tx(ExampleGraph.LABEL) else stringResource(R.string.f_own_timings_prov, provenanceText(observations.first().provenance)))
    if (example && session.mode == FaultMode.LIVE && !session.exampleGraph) {
        Notice(stringResource(R.string.f_one_length, live.filter { it.usable }.map { it.metres }.distinct().size))
    }
    observations.forEach {
        Body(stringResource(R.string.f_obs_line, it.metres?.number().orEmpty(), it.totalSeconds.oneDp(),
            it.cycles?.toString() ?: stringResource(R.string.f_unknown_count)) +
            if (it.usable) stringResource(R.string.f_t2_line, it.periodSquared!!.twoDp()) else stringResource(R.string.f_excluded_obs))
    }
    val lengthPattern = stringResource(R.string.f_length_m, "\u0000")
    val marks = observations.filter { it.usable }.mapIndexed { i, o ->
        Mark(i, lengthPattern.replace("\u0000", o.metres!!.number()), Point(o.metres, o.periodSquared!!))
    }
    if (marks.isNotEmpty()) {
        var selected by remember { mutableIntStateOf(0) }
        Explorer(Series(Quantity.TIME2, marks), selected, remember { Exploration() }, model, audio, select = { selected = it })
    }
    when (fit) {
        is Fit.Ok -> {
            Panel {
                Label(stringResource(R.string.f_line_says))
                Body(stringResource(R.string.f_slope_line, fit.slope.twoDp(), EXPECTED_SLOPE.twoDp()))
                Body(stringResource(R.string.f_g_line, fit.g.twoDp()))
                val cycles = observations.firstOrNull { it.usable }?.cycles ?: 10
                Body(stringResource(R.string.f_uncertainty, cycles, periodUncertainty(cycles).twoDp()))
                if (fit.excluded > 0) Body(stringResource(R.string.f_excluded, fit.excluded))
            }
        }
        is Fit.Rejected -> Notice(tx(fit.reason), true)
    }
    Body(stringResource(R.string.f_graph_note))
    if (session.mode == FaultMode.LIVE) Action(stringResource(R.string.f_need_obs), false) { session.needAnotherObservation() }
    if (session.mode == FaultMode.LIVE && live.isNotEmpty()) {
        LinkAction(if (session.exampleGraph) stringResource(R.string.f_show_own) else stringResource(R.string.f_compare_ideal)) {
            session.exampleGraph = !session.exampleGraph
        }
    }
    Action(stringResource(R.string.f_continue_explain)) { audio.stop(); session.toExplanation() }
}

@Composable
private fun Explain(model: LabModel, session: FaultySession, audio: LabAudio) {
    val explanationLabel = stringResource(R.string.f_my_explanation)
    val saveFailed = stringResource(R.string.f_save_failed)
    LaunchedEffect(session.explanation, session.repeatNote) {
        delay(800)
        session.draftChanged()
    }
    Display(stringResource(R.string.f_in_own_words))
    Body(stringResource(R.string.f_explain_note))
    OutlinedTextField(session.explanation, { session.explanation = it.take(450) }, Modifier.fillMaxWidth()
        .semantics { contentDescription = explanationLabel }, label = { Text(stringResource(R.string.f_my_explanation)) }, minLines = 3, maxLines = 8)
    OutlinedTextField(session.repeatNote, { session.repeatNote = it.take(150) }, Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.f_what_repeat)) }, maxLines = 3)
    Toggle(stringResource(R.string.f_dictated), session.spoken) { session.spoken = it }
    Label(stringResource(R.string.f_choose_summary))
    Toggle(stringResource(R.string.f_include_timings), session.includeData) { session.includeData = it }
    Toggle(stringResource(R.string.f_include_decisions), session.includeDecisions) { session.includeDecisions = it }
    Panel {
        Label(stringResource(R.string.f_preview))
        session.summaryLines().forEach { Body(it) }
    }
    LinkAction(stringResource(R.string.f_read_summary)) { audio.read(session.summaryLines().joinToString(" ")) }
    Action(stringResource(R.string.f_save_investigation), enabled = session.canSave) {
        audio.stop()
        if (!model.saveFaulty()) session.notice = saveFailed
    }
    if (!session.canSave) Body(stringResource(R.string.f_write_sentence))
}

@Composable
private fun Done(model: LabModel, session: FaultySession, audio: LabAudio) {
    Display(stringResource(R.string.f_saved))
    Body(stringResource(R.string.f_saved_note))
    session.savedDoc?.let { doc ->
        var exported by remember { mutableStateOf<String?>(null) }
        ExportAction(doc) { ok -> exported = if (ok) "ok" else "fail" }
        exported?.let { Notice(stringResource(if (it == "ok") R.string.f_exported else R.string.f_export_failed), it == "fail") }
    }
    Action(stringResource(R.string.f_start_another)) { session.clear() }
}

@Composable
private fun Review(model: LabModel, session: FaultySession, audio: LabAudio) {
    val doc = session.savedDoc ?: run {
        Body(stringResource(R.string.f_none_open))
        LinkAction(stringResource(R.string.f_start_fresh)) { session.clear() }
        return
    }
    Display(doc.title)
    SourceLabel(stringResource(R.string.f_review_title))
    Panel {
        Label(stringResource(R.string.f_in_student_words))
        Body(doc.explanation.ifBlank { stringResource(R.string.f_no_explanation) }, MaterialTheme.colorScheme.onSurface)
    }
    doc.prediction?.let { Panel { Label(stringResource(R.string.f_prediction_recorded)); Body(it) } }
    doc.studentRows.forEach { row -> Panel { Label(row.label); Body(row.detail); SourceLabel(row.origin) } }
    Action(stringResource(R.string.f_read_reasoning)) {
        audio.read(doc.explanation + " " + doc.studentRows.joinToString(" ") { it.detail })
    }
    if (!session.teacherView) {
        Action(stringResource(R.string.f_show_checks), false) { session.revealTeacherView() }
    } else {
        Label(stringResource(R.string.f_checks))
        doc.checkRows.forEach { row -> Panel { Label(row.label.removePrefix("Check · ")); Body(row.detail) } }
    }
    var exported by remember { mutableStateOf<String?>(null) }
    ExportAction(doc) { ok -> exported = if (ok) "ok" else "fail" }
    exported?.let { Notice(stringResource(if (it == "ok") R.string.f_exported else R.string.f_export_failed), it == "fail") }
    LinkAction(stringResource(R.string.f_start_fresh)) { session.clear() }
}
