package org.plotback.lab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.*

private fun Resources.month(m: String) = when (m) {
    "June" -> getString(R.string.dl_june)
    "July" -> getString(R.string.dl_july)
    "August" -> getString(R.string.dl_august)
    else -> m
}
private fun Resources.answer(index: Int) = if (index == TIE) getString(R.string.dl_tie) else month(months[index])
private fun Resources.describe(source: RainSource) =
    getString(if (source.scanned) R.string.dl_src_scanned else R.string.dl_src_example)
@Composable private fun res(): Resources = androidx.compose.ui.platform.LocalResources.current

private fun RainLesson.table() = rows.joinToString(" ") { tx("%s, %s millimetres.", it.month, it.mm) }
private fun RainLesson.saved(r: Resources) = points.getOrNull(selected)?.let {
    r.getString(R.string.dl_saved_point, selected + 1, r.month(rows[selected].month), it)
}

fun RainLesson.instructions(draft: String): String = source.description + ". " + when (stage) {
    RainStage.TABLE -> table() + tx(" Plot one point for each month.")
    RainStage.PLOT -> tx("Source %s, %s millimetres. ", rows[selected].month, rows[selected].mm) +
        (if (draft.isBlank()) tx("Enter rainfall in millimetres.") else tx("Your draft %s millimetres.", draft))
    RainStage.GRAPH -> series().let { it.description(it.marks[selected]) + tx(" Your entry.") }
    RainStage.QUESTION -> "$rainQuestion " + table() + (choice?.let { tx(" Chosen %s.", answerName(it)) } ?: "")
    RainStage.LOCKED -> tx("You locked %s. Reveal the solution when ready.", answerName(requireNotNull(choice)))
    RainStage.RESULT -> tx("You chose %s. %s", answerName(requireNotNull(choice)), solution())
}

@Composable
private fun SourceTable(lesson: RainLesson, audio: LabAudio) {
    val r = res()
    Column(Modifier.fillMaxWidth().labCard().padding(horizontal = 16.dp)) {
        lesson.rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val described = r.getString(R.string.dl_row_desc, r.month(row.month), row.mm)
            FlowRow(Modifier.fillMaxWidth().padding(vertical = 12.dp).clearAndSetSemantics {
                contentDescription = described
            }, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(r.month(row.month), Modifier.padding(end = 12.dp), fontSize = 19.sp, lineHeight = 25.sp)
                Text(stringResource(R.string.dl_mm, row.mm), color = MaterialTheme.colorScheme.secondary, fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    LinkAction(stringResource(R.string.dl_read_table)) { audio.read(lesson.table()) }
}

@Composable
fun DataLab(model: LabModel, audio: LabAudio) {
    val r = res()
    if (!model.dataStarted) {
        Display(stringResource(R.string.dl_title))
        Body(stringResource(R.string.dl_intro))
        Action(stringResource(R.string.dl_use_example)) { model.startData(RainSource.example) }
        Action(stringResource(R.string.dl_scan), false) { audio.stop(); model.scanTable() }
        Body(stringResource(R.string.dl_scan_note))
        return
    }
    val lesson = model.rain
    val sourceText = r.describe(lesson.source)
    LaunchedEffect(model.pendingRainSpeech, model.pendingRainTones) {
        val phrase = model.pendingRainSpeech
        val playGraph = model.pendingRainTones
        model.pendingRainSpeech = null
        model.pendingRainTones = false
        if (!model.quiet && playGraph && !audio.touchExploration && lesson.stage == RainStage.GRAPH) {
            audio.playTones(lesson.series().frequencies, highlight = true)
        } else if (phrase != null && !model.quiet && !audio.touchExploration && audio.voice == VoiceState.AVAILABLE) {
            audio.read(phrase)
        }
    }
    var clearing by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    fun update(next: RainLesson) {
        audio.stop()
        model.notice = ""
        if (model.touchCues && next.revisions != lesson.revisions) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        model.rain = next
    }
    fun undo() {
        if (lesson != model.rain || lesson.revisions.isEmpty()) return
        val previous = lesson.undo()
        update(previous)
        val restored = previous.points.getOrNull(previous.selected)
        model.rainDraft.reset(restored?.toString().orEmpty())
        val month = r.month(previous.rows[previous.selected].month)
        model.notice = if (restored == null) r.getString(R.string.dl_n_removed, month)
            else r.getString(R.string.dl_n_restored, month, restored)
        if (previous.stage == RainStage.GRAPH) model.focus.name = "edit"
        else model.editingGraph = false
    }
    when (lesson.stage) {
        RainStage.TABLE -> {
            Display(stringResource(R.string.dl_rain_table))
            Body(sourceText)
            SourceTable(lesson, audio)
            Action(stringResource(R.string.dl_start_plot), focusKey = tx("Start plotting")) { model.editRain(lesson.points.size.coerceAtMost(2), false) }
        }
        RainStage.PLOT -> {
            val index = lesson.selected
            val item = lesson.rows[index]
            val draft = model.rainDraft
            val number = millimetres(draft.text)
            val saved = lesson.points.getOrNull(index)
            val focus = LocalFocusManager.current
            val monthName = r.month(item.month)
            Display(stringResource(R.string.dl_plot_month, monthName))
            Body(sourceText)
            Panel {
                Label(stringResource(R.string.dl_source_line, monthName, item.mm), MaterialTheme.colorScheme.secondary)
            }
            NumericEntry(draft, stringResource(R.string.dl_entry_label), true, stringResource(R.string.dl_unit_mm))
            val changed = model.dirtyRain
            if (changed || saved == null) {
                Action(stringResource(R.string.dl_save_month, monthName), enabled = number != null, focusKey = tx("Save %s", item.month)) {
                    if (lesson == model.rain && millimetres(draft.text) == number) {
                        focus.clearFocus()
                        val next = lesson.save(requireNotNull(number))
                        update(next)
                        draft.text = number.toString()
                        if (model.editingGraph) {
                            model.pendingRainSpeech = tx("%s is now %s millimetres. Graph updated.", item.month, number)
                        }
                        if (next.series().scale != lesson.series().scale) {
                            model.notice = r.getString(R.string.dl_n_scale, next.series().scale.label())
                        }
                    }
                }
            } else {
                Notice(requireNotNull(lesson.saved(r)))
                if (lesson.points.size < lesson.rows.size) {
                    val nextMonth = lesson.rows[lesson.points.size].month
                    Action(stringResource(R.string.dl_plot_month, r.month(nextMonth)), focusKey = tx("Plot %s", nextMonth)) { model.editRain(lesson.points.size, false) }
                } else {
                    Action(stringResource(R.string.dl_review_graph), focusKey = tx("Review graph")) {
                        val scaleChange = model.notice
                        update(lesson.copy(stage = RainStage.GRAPH))
                        model.notice = scaleChange
                        if (!model.rainGraphReviewed) {
                            model.rainGraphReviewed = true
                            model.pendingRainTones = model.autoPlayRain
                        }
                        if (model.editingGraph) model.focus.name = "edit"
                    }
                }
            }
            Notice(model.notice)
            if (changed) LinkAction(stringResource(R.string.dl_discard)) {
                draft.reset(saved?.toString().orEmpty())
                if (model.editingGraph) model.back()
            }
            if (lesson.points.isNotEmpty()) Action(stringResource(R.string.dl_undo), false, !changed, focusKey = tx("Undo last save"), icon = Glyph.Undo, onClick = ::undo)
            LinkAction(stringResource(R.string.dl_read_table)) { audio.read(lesson.table()) }
        }
        RainStage.GRAPH -> {
            Display(stringResource(R.string.dl_your_graph))
            Body(sourceText)
            Notice(model.notice)
            Explorer(lesson.series(), lesson.selected, model.rainView, model, audio,
                select = { update(lesson.copy(selected = it)) },
                edit = { model.editRain(lesson.selected, true) }, previous = lesson.previous) {
                Action(stringResource(R.string.dl_undo), false, focusKey = tx("Undo last save"), icon = Glyph.Undo, onClick = ::undo)
                Action(stringResource(R.string.dl_answer_q), false, focusKey = tx("Answer question")) { update(lesson.copy(stage = RainStage.QUESTION)) }
            }
        }
        RainStage.QUESTION -> {
            Display(stringResource(R.string.dl_question))
            Body(sourceText)
            SourceTable(lesson, audio)
            Column(Modifier.selectableGroup()) {
                for (i in 0..TIE) Option(r.answer(i), lesson.choice == i) { update(lesson.copy(choice = i)) }
            }
            Action(stringResource(R.string.dl_lock), enabled = lesson.choice != null, focusKey = tx("Lock answer")) {
                if (model.rain == lesson) {
                    update(lesson.lock())
                    model.pendingRainSpeech = tx("Answer locked. Reveal the solution when ready.")
                }
            }
            Action(stringResource(R.string.dl_review_graph), false, focusKey = tx("Review graph")) { model.back() }
        }
        RainStage.LOCKED -> {
            Display(stringResource(R.string.dl_answer_locked))
            Body(sourceText)
            Label(stringResource(R.string.dl_you_chose, r.answer(requireNotNull(lesson.choice))))
            Action(stringResource(R.string.dl_reveal), focusKey = tx("Reveal solution")) { if (lesson == model.rain) update(lesson.reveal()) }
        }
        RainStage.RESULT -> {
            Display(stringResource(R.string.dl_check))
            Body(sourceText)
            Panel {
                Label(stringResource(R.string.dl_you_chose, r.answer(requireNotNull(lesson.choice))), MaterialTheme.colorScheme.tertiary)
                Body(lesson.solution())
            }
            Action(stringResource(R.string.dl_read_solution), false, focusKey = tx("Read solution")) { audio.read(lesson.instructions("")) }
            Label(stringResource(R.string.dl_compare))
            Panel {
                lesson.rows.forEachIndexed { i, item ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Body(stringResource(R.string.dl_row_compare, r.month(item.month), item.mm, lesson.points[i]))
                }
            }
            Action(stringResource(R.string.dl_revisit), focusKey = tx("Revisit graph")) { update(lesson.copy(stage = RainStage.GRAPH, choice = null)) }
            if (lesson.attempts.size > 1) {
                Label(stringResource(R.string.dl_prev))
                lesson.attempts.dropLast(1).forEach {
                    Body(stringResource(R.string.dl_prev_attempt, r.answer(it.answer), it.entries.joinToString(), it.explanation()))
                }
            }
        }
    }
    LinkAction(stringResource(R.string.dl_scan)) { audio.stop(); model.scanTable() }
    LinkAction(stringResource(R.string.dl_clear_lesson)) { audio.stop(); clearing = true }
    if (clearing) ConfirmDialog(stringResource(R.string.dl_clear_ask), stringResource(R.string.dl_clear), { clearing = false }) {
        model.startData(RainSource.example)
        model.dataStarted = false
        model.lastTask = null
        clearing = false
    }
}
