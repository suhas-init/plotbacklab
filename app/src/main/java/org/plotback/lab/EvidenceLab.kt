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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import org.plotback.lab.domain.*

@Composable
internal fun EvidenceLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    val session = model.evidence
    val book = session.current
    if (book == null) {
        Display("Evidence Challenge")
        Body("Does the notebook match the instrument? Check a point, decide what to do and explain why.")
        Label("Your light lab")
        val readings = model.light.values
        session.live?.let { saved ->
            Action("Resume light notebook") { session.current = saved }
        }
        if (session.hasNewReadings(readings)) {
            var replacing by remember { mutableStateOf(false) }
            Action("Use ${model.light.countLabel()}") {
                if (session.live == null) session.startLive(readings) else replacing = true
            }
            if (replacing) ConfirmDialog("Replace the challenge notebook and its viva answers with a new copy?",
                "Replace", { replacing = false }) { session.startLive(readings) }
        }
        Action("Measure light", readings.isEmpty()) {
            model.light.exploring = false
            open(LabPage.LIGHT)
        }
        Label("Practice · example data")
        Body("Three notebooks show the same dip. Check reading 2 in each. The original cases cover Keep, Correct and Repeat in mixed order.")
        session.practice.forEach { item ->
            val status = item.answers.lastOrNull()?.let {
                if (it.justified) " · ${it.decision.label} supported" else " · Try again"
            }.orEmpty()
            Action(item.title + status, false) { session.current = item }
        }
        Label("Peer challenge · pass the phone")
        Body("Learner B hears the graph, checks one reading against the instrument snapshot, " +
            "decides and explains. B's answers stay hidden until submitted.")
        if (session.peer != null) {
            Action("Continue peer challenge") { session.current = null }
        } else {
            Action("Start peer challenge from my readings", enabled = model.light.values.size >= 3) {
                model.startPeerChallenge()
            }
            Action("Peer practice · example data", false) { model.startPeerPractice() }
        }
        Notice(model.storeNotice, model.storeNotice.isNotEmpty() && model.storeNotice.startsWith("Could"))
        return
    }
    SourceLabel(if (book.practice) "${book.title} · Example data" else "Light sensor · Saved snapshot")
    when (book.step) {
        EvidenceStep.GRAPH -> Notebook(book, model, audio)
        EvidenceStep.EDIT -> {
            Display("Edit reading ${book.selected + 1}")
            Body("Change the notebook copy. The original instrument record is preserved.")
            NumericEntry(book.draft, "Light in lux", false, "lux")
            if (book.draftLux == null) Notice("Enter zero or more lux with up to two decimal places.", true)
            Action("Save notebook entry", enabled = book.draftLux != null) { book.saveEdit() }
            LinkAction("Cancel edit") { book.review() }
        }
        EvidenceStep.VIVA -> Viva(book)
        EvidenceStep.RESULT -> Result(book)
        EvidenceStep.REPEAT -> RepeatMeasurement(book, model, audio)
    }
    if (!book.practice) {
        Label(if (book.savedId == null) "Save this investigation" else "Saved investigation")
        if (book.savedId == null) {
            Action("Save investigation") { model.saveInvestigation(book) }
        } else {
            Action("Update saved copy") { model.saveInvestigation(book) }
            model.lastSavedDoc?.let { doc ->
                if (doc.id == book.savedId) {
                    var exported by remember { mutableStateOf<String?>(null) }
                    ExportAction(doc) { ok ->
                        exported = if (ok) "Exported." else "Could not export. Try again."
                    }
                    exported?.let { Notice(it, it.startsWith("Could")) }
                }
            }
        }
        Notice(model.storeNotice, model.storeNotice.isNotEmpty() && model.storeNotice.startsWith("Could"))
        Body("Saving keeps the raw readings unchanged. Copies live in Saved investigations on Home.")
    }
    book.trail?.let { trail ->
        Label("Saved work · read-only history")
        Panel {
            Body("Prediction: ${trail.prediction ?: "not recorded"}")
            Body("Conclusion: ${trail.conclusionChoice ?: "not recorded"}" +
                (trail.conclusionReason?.let { ". $it" } ?: "") +
                if (trail.conclusionSubmitted) ". Submitted." else ". Not submitted.")
            Body("Explanation: ${trail.explanation.ifBlank { "not recorded" }}")
            if (trail.peer.isNotEmpty()) {
                Body("Peer review on file: ${trail.peer.size} completed review(s).")
            }
        }
        LinkAction("Clear this history from view") { book.trail = null }
    }
    LinkAction("Choose another notebook") { session.current = null }
}

@Composable
private fun Notebook(book: EvidenceBook, model: LabModel, audio: LabAudio) {
    Display("Check the notebook")
    Body(if (book.practice) "Investigate reading 2. The tones play your notebook entries."
        else "Choose a reading to check. Edit its copy to test a different value.")
    Notice(book.notice)
    val graph = book.graph
    Explorer(graph, book.selected, book.view, model, audio, book::select, edit = book::edit,
        evidenceComparison = book.comparison) {
        if (book.current.usable) Action("Play notebook then source", false, !model.quiet) {
            audio.playTones(listOf(graph.scale.hz(book.entries[book.selected]),
                graph.scale.hz(requireNotNull(book.current.lux))))
        }
        if (book.canUndo) Action("Undo notebook edit", false, icon = Glyph.Undo) {
            audio.stop()
            book.undo()
        }
        if (book.practice && book.selected != 1) Action("Return to reading 2") {
            audio.stop()
            book.select(1)
        } else Action("Start viva") { book.beginViva() }
    }
    if (book.answers.isNotEmpty()) {
        Label("Viva record")
        book.answers.forEachIndexed { index, answer -> Panel { Body("Attempt ${index + 1}. ${answer.summary()}") } }
    }
}

@Composable
private fun Viva(book: EvidenceBook) {
    Display("Short viva")
    Panel {
        Label("Reading ${book.selected + 1}")
        Body(book.comparison)
    }
    Label("What should you do with this entry?")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Decision.entries.forEach { decision ->
            Option(decision.label, book.choice == decision) { book.choice = decision }
        }
    }
    Label("What evidence supports your choice?")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Reason.entries.forEach { reason ->
            Option(reason.label, book.reason == reason) { book.reason = reason }
        }
    }
    Action("Submit answer", enabled = book.choice != null && book.reason != null) { book.submit() }
    LinkAction("Review notebook") { book.review() }
}

@Composable
private fun Result(book: EvidenceBook) {
    val answer = book.answers.last()
    Display(if (answer.justified) "Evidence supports your choice" else "Check the evidence again")
    Panel {
        Label("Reading ${answer.index + 1}")
        Body(answer.source.compare(answer.entry))
        Body("You chose ${answer.decision.label}. ${answer.reason.label}")
    }
    Notice(answer.explanation, !answer.justified)
    if (answer.justified && answer.decision == Decision.CORRECT) {
        Action("Apply correction") { book.correct() }
    }
    if (answer.repeatLux != null) {
        Label("New observation · ${answer.repeatLux.measured()} lux")
        Body("Saved separately. The earlier source stays as recorded.")
    } else if (answer.justified && answer.decision == Decision.REPEAT) {
        Action(if (book.practice) "Simulate a repeat" else "Repeat measurement") { book.beginRepeat() }
    }
    Action("Review notebook", false) { book.review() }
}

@Composable
private fun RepeatMeasurement(book: EvidenceBook, model: LabModel, audio: LabAudio) {
    Display("Repeat reading ${book.selected + 1}")
    if (book.practice) {
        Body("Simulated repeat · 14 lux. Record this separately from the missing value.")
        Action("Save simulated repeat") { book.recordRepeat(14.0) }
        return
    }
    Body("Recreate the earlier conditions. Wait for a fresh reading, then save it as a separate observation.")
    val sensor = remember { SensorNotebook(Quantity.LIGHT).apply { active = true } }
    val start = remember { SystemClock.elapsedRealtimeNanos() }
    val reading = liveReading(true, sensor)
    fun fresh() = reading.eventNs >= start &&
        LightCapture(reading.eventNs, SystemClock.elapsedRealtimeNanos(), false).warning == null
    val lux = reading.value
    if (lux == null) {
        Notice(reading.status, reading.unavailable)
    } else {
        val haptic = LocalHapticFeedback.current
        if (reading.stale || !fresh()) {
            Notice("Stale signal. Change the light and restore the test conditions.", true)
        } else {
            ReadingValue("${lux.measured()} lux", MaterialTheme.colorScheme.primary)
            Action("Save repeat") {
                if (fresh()) {
                    book.recordRepeat(lux)
                    if (model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
            LinkAction("Read current value", !model.quiet) { audio.read("${lux.measured()} lux") }
        }
    }
    LinkAction("Cancel repeat") { book.reviewResult() }
}
