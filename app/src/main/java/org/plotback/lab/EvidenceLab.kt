package org.plotback.lab

import android.os.SystemClock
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

@Composable
internal fun decisionText(decision: Decision): String = stringResource(when (decision) {
    Decision.KEEP -> R.string.ev_d_keep
    Decision.CORRECT -> R.string.ev_d_correct
    Decision.REPEAT -> R.string.ev_d_repeat
})

@Composable
internal fun reasonText(reason: Reason): String = stringResource(when (reason) {
    Reason.DIFFERENT -> R.string.ev_r_different
    Reason.UNCERTAIN -> R.string.ev_r_uncertain
    Reason.MATCH -> R.string.ev_r_match
    Reason.SHAPE -> R.string.ev_r_shape
})

@Composable
internal fun EvidenceLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    val session = model.evidence
    val book = session.current
    if (book == null) {
        Display(stringResource(R.string.sn_evidence))
        Body(stringResource(R.string.ev_intro))
        org.plotback.lab.science.ScienceEntry(model, audio)
        Label(stringResource(R.string.ev_your_light))
        val readings = model.light.values
        session.live?.let { saved ->
            Action(stringResource(R.string.ev_resume), focusKey = "Resume light notebook") { session.current = saved }
        }
        if (session.hasNewReadings(readings)) {
            var replacing by remember { mutableStateOf(false) }
            Action(if (readings.size == 1) stringResource(R.string.ev_use_one) else stringResource(R.string.ev_use_many, readings.size),
                focusKey = "Use ${model.light.countLabel()}") {
                if (session.live == null) session.startLive(readings) else replacing = true
            }
            if (replacing) ConfirmDialog(stringResource(R.string.ev_replace_ask),
                stringResource(R.string.ev_replace), { replacing = false }) { session.startLive(readings) }
        }
        Action(stringResource(R.string.sn_measure_light), readings.isEmpty(), focusKey = "Measure light") {
            model.light.exploring = false
            open(LabPage.LIGHT)
        }
        Label(stringResource(R.string.ev_practice))
        Body(stringResource(R.string.ev_practice_note))
        session.practice.forEach { item ->
            val status = item.answers.lastOrNull()?.let {
                " · " + if (it.justified) stringResource(R.string.ev_supported, decisionText(it.decision))
                    else stringResource(R.string.ev_try_again)
            }.orEmpty()
            Action(item.title + status, false) { session.current = item }
        }
        Label(stringResource(R.string.ev_peer_title))
        Body(stringResource(R.string.ev_peer_note))
        if (session.peer != null) {
            Action(stringResource(R.string.ev_continue_peer), focusKey = "Continue peer challenge") { session.current = null }
        } else {
            Action(stringResource(R.string.ev_start_peer), enabled = model.light.values.size >= 3,
                focusKey = "Start peer challenge from my readings") {
                model.startPeerChallenge()
            }
            Action(stringResource(R.string.ev_peer_practice), false, focusKey = "Peer practice · example data") { model.startPeerPractice() }
        }
        Notice(model.storeNotice, model.storeNotice.isNotEmpty() && model.storeNotice.startsWith("Could"))
        return
    }
    SourceLabel(if (book.practice) stringResource(R.string.ev_src_practice, book.title) else stringResource(R.string.ev_src_light))
    when (book.step) {
        EvidenceStep.GRAPH -> Notebook(book, model, audio)
        EvidenceStep.EDIT -> {
            Display(stringResource(R.string.ev_edit, book.selected + 1))
            Body(stringResource(R.string.ev_edit_note))
            NumericEntry(book.draft, stringResource(R.string.ev_lux_label), false, stringResource(R.string.ev_unit_lux))
            if (book.draftLux == null) Notice(stringResource(R.string.ev_enter_lux), true)
            Action(stringResource(R.string.ev_save_entry), enabled = book.draftLux != null, focusKey = "Save notebook entry") { book.saveEdit() }
            LinkAction(stringResource(R.string.ev_cancel_edit)) { book.review() }
        }
        EvidenceStep.VIVA -> Viva(book)
        EvidenceStep.RESULT -> Result(book)
        EvidenceStep.REPEAT -> RepeatMeasurement(book, model, audio)
    }
    if (!book.practice) {
        Label(stringResource(if (book.savedId == null) R.string.ev_save_title else R.string.ev_saved_title))
        if (book.savedId == null) {
            Action(stringResource(R.string.ev_save), focusKey = "Save investigation") { model.saveInvestigation(book) }
        } else {
            Action(stringResource(R.string.ev_update), focusKey = "Update saved copy") { model.saveInvestigation(book) }
            model.lastSavedDoc?.let { doc ->
                if (doc.id == book.savedId) {
                    var exported by remember { mutableStateOf<Boolean?>(null) }
                    ExportAction(doc) { ok -> exported = ok }
                    exported?.let { Notice(stringResource(if (it) R.string.st_exported else R.string.st_export_fail), !it) }
                }
            }
        }
        Notice(model.storeNotice, model.storeNotice.isNotEmpty() && model.storeNotice.startsWith("Could"))
        Body(stringResource(R.string.ev_saving_note))
    }
    book.trail?.let { trail ->
        val notRecorded = stringResource(R.string.ev_not_recorded)
        Label(stringResource(R.string.ev_history))
        Panel {
            Body(stringResource(R.string.ev_pred_line, trail.prediction ?: notRecorded))
            Body(stringResource(R.string.ev_concl, trail.conclusionChoice ?: notRecorded) +
                (trail.conclusionReason?.let { stringResource(R.string.ev_concl_reason, it) } ?: "") +
                stringResource(if (trail.conclusionSubmitted) R.string.ev_submitted_yes else R.string.ev_submitted_no))
            Body(stringResource(R.string.ev_expl_line, trail.explanation.ifBlank { notRecorded }))
            if (trail.peer.isNotEmpty()) {
                Body(stringResource(R.string.ev_peer_on_file, trail.peer.size))
            }
        }
        LinkAction(stringResource(R.string.ev_clear_history)) { book.trail = null }
    }
    LinkAction(stringResource(R.string.ev_choose_another)) { session.current = null }
}

@Composable
private fun Notebook(book: EvidenceBook, model: LabModel, audio: LabAudio) {
    Display(stringResource(R.string.ev_check_nb))
    Body(stringResource(if (book.practice) R.string.ev_nb_practice else R.string.ev_nb_live))
    Notice(book.notice)
    val graph = book.graph
    Explorer(graph, book.selected, book.view, model, audio, book::select, edit = book::edit,
        evidenceComparison = book.comparison) {
        if (book.current.usable) Action(stringResource(R.string.ev_play_nb), false, !model.quiet, focusKey = "Play notebook then source") {
            audio.playTones(listOf(graph.scale.hz(book.entries[book.selected]),
                graph.scale.hz(requireNotNull(book.current.lux))))
        }
        if (book.canUndo) Action(stringResource(R.string.ev_undo_edit), false, focusKey = "Undo notebook edit", icon = Glyph.Undo) {
            audio.stop()
            book.undo()
        }
        if (book.practice && book.selected != 1) Action(stringResource(R.string.ev_return_2), focusKey = "Return to reading 2") {
            audio.stop()
            book.select(1)
        } else Action(stringResource(R.string.ev_start_viva), focusKey = "Start viva") { book.beginViva() }
    }
    if (book.answers.isNotEmpty()) {
        Label(stringResource(R.string.ev_viva_record))
        book.answers.forEachIndexed { index, answer -> Panel { Body(stringResource(R.string.ev_attempt, index + 1, answer.summary())) } }
    }
}

@Composable
private fun Viva(book: EvidenceBook) {
    Display(stringResource(R.string.ev_short_viva))
    Panel {
        Label(stringResource(R.string.ev_reading, book.selected + 1))
        Body(book.comparison)
    }
    Label(stringResource(R.string.ev_what_do))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Decision.entries.forEach { decision ->
            Option(decisionText(decision), book.choice == decision) { book.choice = decision }
        }
    }
    Label(stringResource(R.string.ev_what_evidence))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Reason.entries.forEach { reason ->
            Option(reasonText(reason), book.reason == reason) { book.reason = reason }
        }
    }
    Action(stringResource(R.string.ev_submit), enabled = book.choice != null && book.reason != null, focusKey = "Submit answer") { book.submit() }
    LinkAction(stringResource(R.string.ev_review)) { book.review() }
}

@Composable
private fun Result(book: EvidenceBook) {
    val answer = book.answers.last()
    Display(stringResource(if (answer.justified) R.string.ev_res_ok else R.string.ev_res_bad))
    Panel {
        Label(stringResource(R.string.ev_reading, answer.index + 1))
        Body(answer.source.compare(answer.entry))
        Body(stringResource(R.string.ev_you_chose, decisionText(answer.decision), reasonText(answer.reason)))
    }
    Notice(answer.explanation, !answer.justified)
    if (answer.justified && answer.decision == Decision.CORRECT) {
        Action(stringResource(R.string.ev_apply), focusKey = "Apply correction") { book.correct() }
    }
    if (answer.repeatLux != null) {
        Label(stringResource(R.string.ev_new_obs, answer.repeatLux.measured()))
        Body(stringResource(R.string.ev_saved_sep))
    } else if (answer.justified && answer.decision == Decision.REPEAT) {
        Action(stringResource(if (book.practice) R.string.ev_sim_repeat else R.string.ev_repeat),
            focusKey = if (book.practice) "Simulate a repeat" else "Repeat measurement") { book.beginRepeat() }
    }
    Action(stringResource(R.string.ev_review), false, focusKey = "Review notebook") { book.review() }
}

@Composable
private fun RepeatMeasurement(book: EvidenceBook, model: LabModel, audio: LabAudio) {
    val res = androidx.compose.ui.platform.LocalResources.current
    Display(stringResource(R.string.ev_repeat_n, book.selected + 1))
    if (book.practice) {
        Body(stringResource(R.string.ev_sim_14))
        Action(stringResource(R.string.ev_save_sim), focusKey = "Save simulated repeat") { book.recordRepeat(14.0) }
        return
    }
    Body(stringResource(R.string.ev_recreate))
    val sensor = remember { SensorNotebook(Quantity.LIGHT).apply { active = true } }
    val start = remember { SystemClock.elapsedRealtimeNanos() }
    val reading = liveReading(true, sensor)
    fun fresh() = reading.eventNs >= start &&
        LightCapture(reading.eventNs, SystemClock.elapsedRealtimeNanos(), false).warning == null
    val lux = reading.value
    if (lux == null) {
        Notice(sensorStatusText(reading.status), reading.unavailable)
    } else {
        val haptic = LocalHapticFeedback.current
        if (reading.stale || !fresh()) {
            Notice(stringResource(R.string.ev_stale), true)
        } else {
            ReadingValue(stringResource(R.string.ev_lux_val, lux.measured()), MaterialTheme.colorScheme.primary)
            Action(stringResource(R.string.ev_save_repeat), focusKey = "Save repeat") {
                if (fresh()) {
                    book.recordRepeat(lux)
                    if (model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
            LinkAction(stringResource(R.string.sn_read_value), !model.quiet) { audio.read(res.getString(R.string.ev_lux_val, lux.measured())) }
        }
    }
    LinkAction(stringResource(R.string.ev_cancel_repeat)) { book.reviewResult() }
}
