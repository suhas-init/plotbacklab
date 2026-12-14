package org.plotback.lab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.*

private fun RainLesson.table() = rows.joinToString(" ") { "${it.month}, ${it.mm} millimetres." }
private fun RainLesson.saved() = points.getOrNull(selected)?.let {
    "Saved. Point ${selected + 1} of 3. ${rows[selected].month}, $it millimetres."
}

fun RainLesson.instructions(draft: String): String = source.description + ". " + when (stage) {
    RainStage.TABLE -> table() + " Plot one point for each month."
    RainStage.PLOT -> "Source ${rows[selected].month}, ${rows[selected].mm} millimetres. " +
        (if (draft.isBlank()) "Enter rainfall in millimetres." else "Your draft $draft millimetres.")
    RainStage.GRAPH -> series().let { it.description(it.marks[selected]) + " Your entry." }
    RainStage.QUESTION -> "$rainQuestion " + table() + (choice?.let { " Chosen ${answerName(it)}." } ?: "")
    RainStage.LOCKED -> "You locked ${answerName(requireNotNull(choice))}. Reveal the solution when ready."
    RainStage.RESULT -> "You chose ${answerName(requireNotNull(choice))}. ${solution()}"
}

@Composable
private fun SourceTable(lesson: RainLesson, audio: LabAudio) {
    Column(Modifier.fillMaxWidth().labCard().padding(horizontal = 16.dp)) {
        lesson.rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FlowRow(Modifier.fillMaxWidth().padding(vertical = 12.dp).clearAndSetSemantics {
                contentDescription = "${row.month}, ${row.mm} millimetres."
            }, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(row.month, Modifier.padding(end = 12.dp), fontSize = 19.sp, lineHeight = 25.sp)
                Text("${row.mm} mm", color = MaterialTheme.colorScheme.secondary, fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    LinkAction("Read table") { audio.read(lesson.table()) }
}

@Composable
fun DataLab(model: LabModel, audio: LabAudio) {
    if (!model.dataStarted) {
        Display("Data Lab")
        Body("Fictional rainfall. Plot three months, listen and check your entries.")
        Action("Use example table") { model.startData(RainSource.example) }
        Action("Scan a table", false) { audio.stop(); model.scanTable() }
        Body("Experimental. Read a teacher’s printed table offline, then check both views.")
        return
    }
    val lesson = model.rain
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
        model.notice = if (restored == null) "Last point removed. Enter ${previous.rows[previous.selected].month}."
            else "Restored ${previous.rows[previous.selected].month}, $restored millimetres."
        if (previous.stage == RainStage.GRAPH) model.focus.name = "edit"
        else model.editingGraph = false
    }
    when (lesson.stage) {
        RainStage.TABLE -> {
            Display("Rainfall table")
            Body(lesson.source.description)
            SourceTable(lesson, audio)
            Action("Start plotting") { model.editRain(lesson.points.size.coerceAtMost(2), false) }
        }
        RainStage.PLOT -> {
            val index = lesson.selected
            val item = lesson.rows[index]
            val draft = model.rainDraft
            val number = millimetres(draft.text)
            val saved = lesson.points.getOrNull(index)
            val focus = LocalFocusManager.current
            Display("Plot ${item.month}")
            Body(lesson.source.description)
            Panel {
                Label("Source · ${item.month}, ${item.mm} mm", MaterialTheme.colorScheme.secondary)
            }
            NumericEntry(draft, "Your entry in millimetres", true, "millimetres")
            val changed = model.dirtyRain
            if (changed || saved == null) {
                Action("Save ${item.month}", enabled = number != null) {
                    if (lesson == model.rain && millimetres(draft.text) == number) {
                        focus.clearFocus()
                        val next = lesson.save(requireNotNull(number))
                        update(next)
                        draft.text = number.toString()
                        if (model.editingGraph) {
                            model.pendingRainSpeech = "${item.month} is now $number millimetres. Graph updated."
                        }
                        if (next.series().scale != lesson.series().scale) {
                            model.notice = "Graph and tones now use ${next.series().scale.label()} millimetres."
                        }
                    }
                }
            } else {
                Notice(requireNotNull(lesson.saved()))
                if (lesson.points.size < lesson.rows.size) {
                    Action("Plot ${lesson.rows[lesson.points.size].month}") { model.editRain(lesson.points.size, false) }
                } else {
                    Action("Review graph") {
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
            if (changed) LinkAction("Discard changes") {
                draft.reset(saved?.toString().orEmpty())
                if (model.editingGraph) model.back()
            }
            if (lesson.points.isNotEmpty()) Action("Undo last save", false, !changed, icon = Glyph.Undo, onClick = ::undo)
            LinkAction("Read table") { audio.read(lesson.table()) }
        }
        RainStage.GRAPH -> {
            Display("Your rainfall graph")
            Body(lesson.source.description)
            Notice(model.notice)
            Explorer(lesson.series(), lesson.selected, model.rainView, model, audio,
                select = { update(lesson.copy(selected = it)) },
                edit = { model.editRain(lesson.selected, true) }, previous = lesson.previous) {
                Action("Undo last save", false, icon = Glyph.Undo, onClick = ::undo)
                Action("Answer question", false) { update(lesson.copy(stage = RainStage.QUESTION)) }
            }
        }
        RainStage.QUESTION -> {
            Display(rainQuestion)
            Body(lesson.source.description)
            SourceTable(lesson, audio)
            Column(Modifier.selectableGroup()) {
                for (i in 0..TIE) Option(answerName(i), lesson.choice == i) { update(lesson.copy(choice = i)) }
            }
            Action("Lock answer", enabled = lesson.choice != null) {
                if (model.rain == lesson) {
                    update(lesson.lock())
                    model.pendingRainSpeech = "Answer locked. Reveal the solution when ready."
                }
            }
            Action("Review graph", false) { model.back() }
        }
        RainStage.LOCKED -> {
            Display("Answer locked")
            Body(lesson.source.description)
            Label("You chose ${answerName(requireNotNull(lesson.choice))}.")
            Action("Reveal solution") { if (lesson == model.rain) update(lesson.reveal()) }
        }
        RainStage.RESULT -> {
            Display("Check your answer")
            Body(lesson.source.description)
            Panel {
                Label("You chose ${answerName(requireNotNull(lesson.choice))}.", MaterialTheme.colorScheme.tertiary)
                Body(lesson.solution())
            }
            Action("Read solution", false) { audio.read(lesson.instructions("")) }
            Label("Compare with the source")
            Panel {
                lesson.rows.forEachIndexed { i, item ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Body("${item.month}. Table ${item.mm} mm. Your point ${lesson.points[i]} mm.")
                }
            }
            Action("Revisit graph") { update(lesson.copy(stage = RainStage.GRAPH, choice = null)) }
            if (lesson.attempts.size > 1) {
                Label("Previous attempts")
                lesson.attempts.dropLast(1).forEach {
                    Body("You chose ${answerName(it.answer)}. June to August, ${it.entries.joinToString()} mm. ${it.explanation()}")
                }
            }
        }
    }
    LinkAction("Scan a table") { audio.stop(); model.scanTable() }
    LinkAction("Clear lesson") { audio.stop(); clearing = true }
    if (clearing) ConfirmDialog("Clear rainfall points and answers?", "Clear", { clearing = false }) {
        model.startData(RainSource.example)
        model.dataStarted = false
        model.lastTask = null
        clearing = false
    }
}
