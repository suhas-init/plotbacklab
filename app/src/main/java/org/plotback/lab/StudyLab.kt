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
            Body("A guided study: question, apparatus, prediction, measurement, table, " +
                "graph, inference and a practice assessment.")
            Action("Begin investigation") { study.begin() }
        }
        StudyStage.SETUP -> {
            Display("Apparatus and safety")
            study.safety.forEachIndexed { index, line ->
                Panel { Body("${index + 1}. $line") }
            }
            Action("Continue to prediction") { study.advance() }
        }
        StudyStage.PREDICT -> {
            Display("Your prediction")
            Body(study.question)
            Body("Choose your prediction before measuring. You will test it against your own records.")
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
            Display("Table of records")
            if (study.tableLines().all { it == "No runs yet." || it == "No trials yet." }) {
                Body("No records yet. Go back and take a measurement first.")
            }
            study.tableLines().forEach { line ->
                Panel { Body(line) }
            }
            PairActions("Back to measurement", "Continue to graph", {
                study.back()
            }, {
                study.advance()
            })
        }
        StudyStage.GRAPH -> {
            Display("Graph")
            val series = study.graphSeries()
            if (series == null) {
                Body("No records to plot yet.")
                LinkAction("Back to measurement") { study.back() }
            } else {
                Body("Play the graph or step through the points. Each point names its record " +
                    "and plays its value, so unequal ${if (study is PendulumStudy) "lengths" else "trials"} " +
                    "stay distinguishable by ear.")
                Explorer(series, study.selected, study.view, model, audio, select = { study.selected = it }) {
                    Action("Continue to inference") { study.advance() }
                }
            }
        }
        StudyStage.INFER -> {
            Display("Inference")
            study.inference().forEach { line -> Panel { Body(line) } }
            Body("Compare repeated records before you trust any single number. This is practice, " +
                "not a graded assessment.")
            Action("Continue to assessment") { study.advance() }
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
    Body("Measure from the pivot to the centre of the bob, in metres. Then time " +
        "${study.cycles} complete swings at that length.")
    NumericEntry(study.lengthDraft, "Length in metres", false, "m")
    if (study.lengthDraft.text.isNotEmpty() &&
        (coordinate(study.lengthDraft.text)?.let { study.acceptableLength(it) } == false)) {
        Notice("Use a length between 0.05 and 2.50 metres.", true)
    }
    Action("Use this length", enabled = coordinate(study.lengthDraft.text)?.let {
        study.acceptableLength(it)
    } == true) { if (!study.enterLength()) study.notice = "Could not use that length. Try again." }
    study.currentLength?.let { metres ->
        Label("Timing runs at ${metres.number()} metres")
        Body("Start the timer as the bob leaves the top of a swing. Count ${study.cycles} complete " +
            "back and forth swings, then stop. T is the total time divided by ${study.cycles}.")
        PairActions("Count 5 swings", "Count 10 swings",
            { study.updateCycles(5) }, { study.updateCycles(10) })
        if (!study.timing) {
            Action("Start timing") {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!model.quiet && !audio.touchExploration) audio.read("Timing started")
                study.startTiming()
            }
            Action("Time a simulated swing · labelled simulation", false) {
                study.timeSimulated()
            }
        } else {
            Action("Stop timing after ${study.cycles} complete swings") {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val ok = study.stopTiming()
                if (!model.quiet && !audio.touchExploration) audio.read(study.notice)
                if (ok && model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
        Body("Simulation uses the same cycle detector with an ideal pendulum. It is clearly " +
            "labelled and is never presented as a measurement.")
        study.lastRun?.let { run ->
            Panel {
                Body("Last run. T ${run.period.measured()} seconds, from ${run.seconds.measured()} seconds " +
                    "over ${run.cycles} swings. ${run.origin}.")
            }
        }
        LinkAction("Undo last run") { study.undoLast() }
        Label("Add a second run at this length to show your timing spread, or change the length.")
    }
    if (study.lengths.isNotEmpty()) {
        Panel {
            Label("Lengths so far")
            study.tableLines().forEach { line -> Body(line) }
        }
        Action("Continue to table", enabled = study.lengths.any { it.runs.isNotEmpty() }) { study.goTable() }
    }
}

@Composable
private fun DissolveCapture(model: LabModel, audio: LabAudio, study: DissolveStudy) {
    val haptic = LocalHapticFeedback.current
    Body("Use equal portions of sugar in equal volumes of room-temperature water. " +
        "Change only the stirring between trials.")
    Label("Condition for this trial")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Option("Stirred gently and steadily", study.stirred) { study.stirred = true }
        Option("Not stirred", !study.stirred) { study.stirred = false }
    }
    Label("Who confirms the endpoint?")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            "Partner observed the endpoint",
            "I observed, partner agreed",
            "Both of us observed it together"
        ).forEach { option ->
            Option(option, study.observer == option) { study.observer = option }
        }
    }
    if (!study.timing) {
        Action("Start trial when the sugar goes in") {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (!model.quiet && !audio.touchExploration) audio.read("Trial started")
            study.startTrial()
        }
    } else {
        Action("Fully dissolved · stop the trial") {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val ok = study.stopTrial()
            if (!model.quiet && !audio.touchExploration) audio.read(study.notice)
            if (ok && model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    if (study.trials.isNotEmpty()) {
        Panel {
            Label("Trials so far")
            study.tableLines().forEach { line -> Body(line) }
        }
        LinkAction("Undo last trial") { study.undoLast() }
        Action("Continue to table") { study.goTable() }
    }
}

@Composable
private fun AssessmentStages(model: LabModel, audio: LabAudio, study: GuidedStudy) {
    val assessment = study.assessment
    if (!assessment.submitted) {
        Display("Practice assessment")
        Body("Answer every question. You can change your answers until you submit. " +
            "Model answers and rubric feedback appear only after you submit.")
        assessment.questions.forEachIndexed { index, question ->
            Panel {
                Label("Question ${index + 1} of ${assessment.questions.size}")
                Body(question.prompt)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.options.forEachIndexed { option, text ->
                        Option(text, assessment.choices[index] == option) { assessment.choose(index, option) }
                    }
                }
            }
        }
        Panel {
            Label("Your explanation")
            OutlinedTextField(assessment.explanation, {
                assessment.explanation = it.take(600)
                audio.stop()
            }, label = { Text("Why did your records lead to this conclusion?") }, maxLines = 4)
        }
        Action("Submit assessment", enabled = assessment.complete) { audio.stop(); assessment.submit() }
    } else {
        Display("Assessment review")
        study.rubric().forEach { line ->
            Panel {
                Label(line.dimension + " · " + if (line.met) "Met" else "Not yet")
                Body(line.feedback)
            }
        }
        Label("Model answers")
        assessment.questions.forEachIndexed { index, question ->
            Panel {
                Body("Question ${index + 1}. ${question.prompt}")
                Body("Model answer. ${question.modelAnswer}", MaterialTheme.colorScheme.onSurface)
            }
        }
        if (assessment.explanation.isNotEmpty()) {
            Panel {
                Label("Your explanation")
                Body(assessment.explanation)
            }
        }
        Action("Save investigation") {
            if (study.saveModel(model)) study.notice = "Saved. Find it under Saved investigations on Home."
            else study.notice = "Could not save. Try again."
        }
        study.lastSaved?.let { doc ->
            var exported by remember { mutableStateOf<String?>(null) }
            ExportAction(doc) { ok -> exported = if (ok) "Exported." else "Could not export. Try again." }
            exported?.let { Notice(it, it.startsWith("Could")) }
        }
        LinkAction("Try the assessment again") { study.assessment.reset() }
    }
}

@Composable
private fun SavedDocStages(model: LabModel, audio: LabAudio, study: GuidedStudy) {
    val doc = study.savedDoc ?: run {
        Body("No saved investigation is open.")
        LinkAction("Start a fresh study") { study.clear() }
        return
    }
    Display(doc.title)
    SourceLabel("Saved investigation · Teacher review")
    Body("Experiment. ${doc.experiment}. Units. ${doc.units}.")
    doc.prediction?.let { Panel { Label("Prediction recorded"); Body(it) } }
    Label("Records")
    doc.readings.forEach { item ->
        Panel {
            Label(item.name)
            Body("Value ${item.entry?.measured() ?: "missing"} ${doc.units}. Origin ${item.origin}.")
            item.warning?.let { Body("Quality at capture. $it", MaterialTheme.colorScheme.error) }
        }
    }
    if (doc.rows.isNotEmpty()) {
        Label("Study rows")
        doc.rows.forEach { item -> Panel { Body(item.detail) } }
    }
    if (doc.answers.isNotEmpty()) {
        Label("Assessment answers")
        doc.answers.forEachIndexed { index, answer ->
            Panel { Body("Attempt ${index + 1}. Inspected record ${answer.index + 1}. ${answer.decision}") }
        }
    }
    if (doc.peer.isNotEmpty()) {
        Label("Peer reviews")
        doc.peer.forEach { item ->
            Panel {
                Body("Learner B inspected reading ${item.index + 1}. ${item.decision}. ${item.reason}. " +
                    "Would change mind if: ${item.mindChange}. " +
                    if (item.supported) "Supported by the evidence." else "Not supported by the evidence.")
            }
        }
    }
    if (doc.explanation.isNotEmpty()) {
        Label("Student explanation")
        Panel { Body(doc.explanation) }
    }
    var exported by remember { mutableStateOf<String?>(null) }
    ExportAction(doc) { ok -> exported = if (ok) "Exported." else "Could not export. Try again." }
    exported?.let { Notice(it, it.startsWith("Could")) }
    LinkAction("Start a fresh study") { study.clear() }
}
