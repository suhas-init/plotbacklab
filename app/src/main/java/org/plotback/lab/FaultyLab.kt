package org.plotback.lab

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
 * Find the faulty trial. One primary action per screen, a "Where am I?" action that reads
 * progress, and no answer, hint or model solution before a record has been committed.
 */
@Composable
internal fun FaultyLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    val session = model.faulty
    var status by remember { mutableStateOf("") }
    when (session.stage) {
        FaultStage.WELCOME -> Welcome(session)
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
        PairActions("Where am I?", "Repeat instruction", {
            status = session.whereAmI()
            if (!model.quiet) audio.read(status)
        }, { if (!model.quiet) audio.read(session.readback()) })
        if (status.isNotEmpty()) Notice(status)
        if (session.stage == FaultStage.CASE && session.caseStep != CaseStep.FEEDBACK) {
            LinkAction("Start this record again") { session.restartStep() }
        }
    }
}

@Composable
private fun Entry(label: String, draft: Draft, integer: Boolean, unit: String) {
    NumericEntry(draft, label, integer, unit)
}

@Composable
private fun Welcome(session: FaultySession) {
    Display("Find the faulty trial")
    Body("Time a pendulum, find out whether a recorded number is the period, and decide whether to keep it, " +
        "correct it or repeat the timing. Then explain your decision in your own words.")
    SourceLabel("Practice only. Not an official assessment.")
    Action("Time a real pendulum") { session.begin(FaultMode.LIVE) }
    Action("Practise with supplied readings", false) { session.begin(FaultMode.PRACTICE) }
    Body("A safe setup needs a string, a light bob and a helper or teacher. The supplied practice needs no apparatus. " +
        "Practice readings are labelled and are never mixed with your own timings.")
}

@Composable
private fun Setup(session: FaultySession) {
    Display("Set up safely")
    listOf(
        "Tie the string to a firm anchor such as a door frame or table edge, with a tight knot.",
        "Use a light bob that cannot hurt anyone. Check that the knot holds.",
        "Put the phone still on a table, well outside the swing. Nothing should strike it.",
        "Swing the bob only a small angle, about a hand width to each side. Ask your teacher or helper to supervise.",
        "Measure the length from the pivot to the centre of the bob. One complete cycle is out and back to the start."
    ).forEachIndexed { i, line -> Panel { Body("${i + 1}. $line") } }
    Action("Set up is safe, continue") { session.toPrediction() }
}

@Composable
private fun Predict(session: FaultySession) {
    Display("Your prediction")
    Body("If the string is longer, what will happen to the time of one complete cycle?")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("It will be longer.", "It will be shorter.", "It will stay the same.").forEach { option ->
            Option(option, session.prediction == option) { session.predict(option) }
        }
    }
}

@Composable
private fun Length(session: FaultySession) {
    Display("String length")
    Body("Measure from the pivot to the centre of the bob, in metres.")
    Entry("Length in metres", session.lengthDraft, false, "m")
    Action("Use this length", enabled = Strict.decimal(session.lengthDraft.text) != null) {
        session.useLength(session.lengthDraft.text)
    }
}

@Composable
private fun Measure(model: LabModel, session: FaultySession, audio: LabAudio, open: (LabPage) -> Unit) {
    val haptic = LocalHapticFeedback.current
    var counting by remember { mutableStateOf("") }
    LaunchedEffect(session.phase) {
        if (session.phase == MeasurePhase.COUNTDOWN) {
            for (word in listOf("Three", "Two", "One")) {
                counting = word
                if (!model.quiet) audio.read(word)
                delay(1000)
            }
            counting = "Go"
            if (!model.quiet) audio.read("Go")
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            session.go()
        }
    }
    when (session.phase) {
        MeasurePhase.READY -> {
            Display("Time ten complete cycles")
            Body("Length ${session.metres?.number()} metres. Hold the bob at a small angle. I will count down three, two, one, go, " +
                "then stay quiet. Count the complete cycles yourself, then press Stop after ten.")
            Action("Start countdown") { session.beginCountdown() }
            LinkAction("Use a second phone as the camera station") {
                model.duo.returnToFaulty = true
                open(LabPage.DUO)
            }
            LinkAction("Camera timing is experimental. Open the motion tracker") { open(LabPage.CAMERA) }
        }
        MeasurePhase.COUNTDOWN -> {
            Display(counting.ifEmpty { "Get ready" })
            Body("Release the bob at go and start counting.")
            LinkAction("Cancel") { session.cancelTiming() }
        }
        MeasurePhase.TIMING -> {
            Display("Timing")
            Body("Count complete cycles. Press Stop at the end of the tenth.")
            Action("Stop timing") { audio.stop(); session.stopTiming() }
            LinkAction("Cancel this timing") { session.cancelTiming() }
        }
    }
}

@Composable
private fun Count(session: FaultySession) {
    Display("How many complete cycles?")
    Body("The timer stopped at ${session.pendingSeconds?.oneDp()} seconds. Enter the number of complete cycles you counted. " +
        "If you lost count, say so. That timing is then kept out of the graph.")
    Entry("Complete cycles counted", session.countDraft, true, "cycles")
    Action("Confirm this count", enabled = Strict.count(session.countDraft.text) != null) {
        session.confirmCount(session.countDraft.text)
    }
    LinkAction("I lost count") { session.confirmCount(null) }
}

@Composable
private fun Write(session: FaultySession) {
    val last = session.observations.lastOrNull()
    Display("Write your notebook entry")
    Body("Your timer showed ${last?.totalSeconds?.oneDp()} seconds. In your notebook, what period would you write, in seconds?")
    Entry("Period in seconds", session.writtenDraft, false, "s")
    Action("Write it in my notebook", enabled = Strict.decimal(session.writtenDraft.text) != null) {
        session.writeEntry(session.writtenDraft.text)
    }
}

@Composable
private fun CaseFlow(session: FaultySession, audio: LabAudio) {
    val record = session.currentRecord ?: return
    val total = session.queue.size
    Label(if (session.caseIndex < 0) "Your own timing" else "Record ${session.caseIndex + 1} of $total")
    SourceLabel(if (record.provenance.live) "Your own timing · ${record.provenance.label}" else "Supplied practice case · not a measurement")
    Panel { Body(record.setting, MaterialTheme.colorScheme.onSurface) }
    if (session.caseStep != CaseStep.FEEDBACK) {
        Panel {
            Label("Show the parts")
            var open by remember(record.id, session.caseStep) { mutableStateOf(false) }
            if (!open) LinkAction("Show total, count and unit separately") { open = true }
            else {
                Body("Original timer total: ${record.timerSeconds.oneDp()} seconds.")
                Body("Count of complete cycles: " + (if (record.usableCount) "${record.cycles}." else "not reliable."))
                Body("Unit: seconds. Notebook entry: ${record.writtenText}.")
            }
        }
    }
    when (session.caseStep) {
        CaseStep.MEANING -> {
            Display("What does ${record.written.oneDp()} mean?")
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Meaning.entries.forEach { option -> Option(option.label, session.meaning == option) { session.chooseMeaning(option) } }
            }
        }
        CaseStep.DERIVE -> {
            Display("One period")
            Body("From the original timer reading and the count, what is one period, in seconds? If it cannot be worked out, say so.")
            Entry("Period in seconds", session.derivedDraft, false, "s")
            Action("Use this period", enabled = Strict.decimal(session.derivedDraft.text) != null) {
                session.enterDerived(session.derivedDraft.text)
            }
            Action("I cannot work out a period", false) { session.cannotDeriveYet() }
        }
        CaseStep.DECIDE -> {
            Display("What will you do?")
            TrialDecision.entries.forEach { choice -> Action(choice.label, false) { session.decide(choice) } }
        }
        CaseStep.REASON -> {
            Display("Why?")
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Fault.entries.forEach { option -> Option(option.label, session.reason == option) { session.reason = option } }
            }
            OutlinedTextField(session.ownWords, { session.ownWords = it.take(300) },
                Modifier.fillMaxWidth(), label = { Text("Or your own words") }, maxLines = 3)
            Action("Continue", enabled = session.reason != null || session.ownWords.isNotBlank()) {
                audio.stop(); session.giveReason(session.reason, session.ownWords)
            }
        }
        CaseStep.CONFIDENCE -> {
            Display("How sure are you?")
            Confidence.entries.forEach { level -> Action(level.label, false) { session.commit(level) } }
        }
        CaseStep.FEEDBACK -> Feedback(session, audio, record)
    }
}

@Composable
private fun Feedback(session: FaultySession, audio: LabAudio, record: TrialRecord) {
    val attempt = session.lastAttempt ?: return
    val last = session.caseIndex >= 0 && session.caseIndex == session.queue.lastIndex
    Display(if (attempt.grade.allOk) "This matches the evidence" else "Check this against the evidence")
    Panel {
        Label("What you answered")
        Body(session.describe(attempt))
    }
    Panel {
        Label("The evidence")
        attempt.grade.feedback.forEach { Body(it) }
    }
    Action(if (session.caseIndex < 0 && session.transferDone) "Back to the graph"
    else if (last) "Go to a new timer reading" else "Next record") { audio.stop(); session.nextRecord() }
    LinkAction("Try this record again") { audio.stop(); session.tryAgain() }
    LinkAction("Read the check aloud") { audio.read(attempt.grade.feedback.joinToString(" ")) }
}

@Composable
private fun TransferStep(session: FaultySession) {
    Display("A new timer reading")
    Body(Transfer.PROMPT)
    Entry("One period in seconds", session.transferDraft, false, "s")
    Action("Check my answer", enabled = Strict.decimal(session.transferDraft.text) != null && !session.transferDone) {
        session.submitTransfer()
    }
    Notice(session.transferNote, !session.transferDone && session.transferNote.isNotEmpty())
    if (session.transferDone) Action("Continue to the graph") { session.toGraph() }
}

@Composable
private fun GraphStep(model: LabModel, session: FaultySession, audio: LabAudio) {
    val (observations, example) = session.graphObservations()
    val fit = fitPeriodSquared(observations)
    val live = session.liveObservations
    Display("Graph of T squared against length")
    SourceLabel(if (example) ExampleGraph.LABEL else "Your own timings · ${observations.first().provenance.label}")
    if (example && session.mode == FaultMode.LIVE && !session.exampleGraph) {
        Notice("Your confirmed timings cover ${live.filter { it.usable }.map { it.metres }.distinct().size} length. " +
            "I need another observation to draw a line of your own.")
    }
    observations.forEach {
        Body("Length ${it.metres?.number()} metres. ${it.totalSeconds.oneDp()} seconds for ${it.cycles ?: "an unknown number of"} cycles. " +
            if (it.usable) "T squared ${it.periodSquared!!.twoDp()} seconds squared." else "Excluded: count not confirmed.")
    }
    val marks = observations.filter { it.usable }.mapIndexed { i, o ->
        Mark(i, "Length ${o.metres!!.number()} m", Point(o.metres, o.periodSquared!!))
    }
    if (marks.isNotEmpty()) {
        var selected by remember { mutableIntStateOf(0) }
        Explorer(Series(Quantity.TIME2, marks), selected, remember { Exploration() }, model, audio, select = { selected = it })
    }
    when (fit) {
        is Fit.Ok -> {
            Panel {
                Label("What the line says")
                Body("Line of best fit: T squared rises by ${fit.slope.twoDp()} seconds squared for every metre. " +
                    "The ideal pendulum slope is about ${EXPECTED_SLOPE.twoDp()} seconds squared per metre, which is four pi squared divided by 9.81.")
                Body("Practice estimate of g from this slope: ${fit.g.twoDp()} metres per second squared. " +
                    "Compare with 9.81, but treat it as a practice figure.")
                val cycles = observations.firstOrNull { it.usable }?.cycles ?: 10
                Body("Uncertainty: starting and stopping by hand can be wrong by about 0.2 seconds. Over $cycles cycles that is " +
                    "${periodUncertainty(cycles).twoDp()} seconds in one period. Repeat a length to see your own spread.")
                if (fit.excluded > 0) Body("${fit.excluded} timing(s) were left out because the count was not confirmed.")
            }
        }
        is Fit.Rejected -> Notice(fit.reason, true)
    }
    Body("The picture spaces points by the real length. The audio plays equal steps in length order.")
    if (session.mode == FaultMode.LIVE) Action("I need another observation", false) { session.needAnotherObservation() }
    if (session.mode == FaultMode.LIVE && live.isNotEmpty()) {
        LinkAction(if (session.exampleGraph) "Show my own timings" else "Compare with the idealised example") {
            session.exampleGraph = !session.exampleGraph
        }
    }
    Action("Continue to my explanation") { audio.stop(); session.toExplanation() }
}

@Composable
private fun Explain(model: LabModel, session: FaultySession, audio: LabAudio) {
    LaunchedEffect(session.explanation, session.repeatNote) {
        delay(800)
        session.draftChanged()
    }
    Display("In your own words")
    Body("Explain what was faulty, what you decided and why. You can type, or use your keyboard's voice typing and then " +
        "read the text before you save it.")
    OutlinedTextField(session.explanation, { session.explanation = it.take(450) }, Modifier.fillMaxWidth()
        .semantics { contentDescription = "My explanation" }, label = { Text("My explanation") }, minLines = 3, maxLines = 8)
    OutlinedTextField(session.repeatNote, { session.repeatNote = it.take(150) }, Modifier.fillMaxWidth(),
        label = { Text("What I would repeat") }, maxLines = 3)
    Toggle("I dictated this with voice typing", session.spoken) { session.spoken = it }
    Label("Choose what goes in my summary")
    Toggle("Include my timings", session.includeData) { session.includeData = it }
    Toggle("Include my first decisions", session.includeDecisions) { session.includeDecisions = it }
    Panel {
        Label("Preview. These are your words and recorded facts.")
        session.summaryLines().forEach { Body(it) }
    }
    LinkAction("Read my summary aloud") { audio.read(session.summaryLines().joinToString(" ")) }
    Action("Save my investigation", enabled = session.canSave) {
        audio.stop()
        if (!model.saveFaulty()) session.notice = "Could not save. Your work is kept. Try again."
    }
    if (!session.canSave) Body("Write at least a sentence of explanation to save.")
}

@Composable
private fun Done(model: LabModel, session: FaultySession, audio: LabAudio) {
    Display("Saved")
    Body("Your investigation is saved on this phone. Open it later from Saved work on Home. " +
        "You will hear your own reasoning before any checks.")
    session.savedDoc?.let { doc ->
        var exported by remember { mutableStateOf<String?>(null) }
        ExportAction(doc) { ok -> exported = if (ok) "Exported." else "Could not export. Try again." }
        exported?.let { Notice(it, it.startsWith("Could")) }
    }
    Action("Start another investigation") { session.clear() }
}

@Composable
private fun Review(model: LabModel, session: FaultySession, audio: LabAudio) {
    val doc = session.savedDoc ?: run {
        Body("No saved investigation is open.")
        LinkAction("Start a fresh investigation") { session.clear() }
        return
    }
    Display(doc.title)
    SourceLabel("Saved work · the student's reasoning comes first")
    Panel {
        Label("In the student's words")
        Body(doc.explanation.ifBlank { "No explanation was saved." }, MaterialTheme.colorScheme.onSurface)
    }
    doc.prediction?.let { Panel { Label("Prediction recorded"); Body(it) } }
    doc.studentRows.forEach { row -> Panel { Label(row.label); Body(row.detail); SourceLabel(row.origin) } }
    Action("Read the student's reasoning aloud") {
        audio.read(doc.explanation + " " + doc.studentRows.joinToString(" ") { it.detail })
    }
    if (!session.teacherView) {
        Action("Show the checks against the evidence", false) { session.revealTeacherView() }
    } else {
        Label("Checks against the evidence")
        doc.checkRows.forEach { row -> Panel { Label(row.label.removePrefix("Check · ")); Body(row.detail) } }
    }
    var exported by remember { mutableStateOf<String?>(null) }
    ExportAction(doc) { ok -> exported = if (ok) "Exported." else "Could not export. Try again." }
    exported?.let { Notice(it, it.startsWith("Could")) }
    LinkAction("Start a fresh investigation") { session.clear() }
}
