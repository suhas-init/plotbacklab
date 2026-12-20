package org.plotback.lab

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.plotback.lab.curriculum.QType
import org.plotback.lab.examcorner.*

/**
 * Practise an exam. One question at a time, untimed unless the student chooses otherwise. Anything
 * heard or typed is a draft until the student confirms it. Submission always asks first.
 * No help, key, explanation or rubric is shown before submission.
 */
@Composable
internal fun ExamLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    val hub = model.exam
    hub.rev
    hub.viewing?.let { SavedExam(it, hub); return }
    val a = hub.attempt
    if (a == null || a.stage == Stage.INTRO) { Intro(hub, model); return }

    LaunchedEffect(a.attemptId, a.stage == Stage.SUBMITTED) {
        while (a.stage != Stage.SUBMITTED) {
            delay(1000)
            hub.tick(!audio.playing && !model.quiet && audio.voice == VoiceState.AVAILABLE)?.let { audio.read(it) }
        }
    }
    LaunchedEffect(a.stage) { if (a.stage == Stage.TIME_UP && !model.quiet) audio.read(a.message) }
    when (a.stage) {
        Stage.INTRO -> Unit
        Stage.QUESTION, Stage.CONFIRMING, Stage.LISTENING -> QuestionScreen(hub, a, model, audio)
        Stage.REVIEW, Stage.TIME_UP -> ReviewScreen(hub, a, audio)
        Stage.INTERRUPTED -> Paused(hub, a, audio)
        Stage.SUBMITTED -> Results(hub, a, model, audio)
    }
    if (a.message.isNotBlank() && a.stage != Stage.SUBMITTED) Notice(a.message, a.stage == Stage.TIME_UP)
    if (hub.warning.isNotBlank() && a.stage != Stage.SUBMITTED) Notice(hub.warning, true)
    if (hub.discardAsked) ConfirmDialog("Discard this practice and every answer in it? This cannot be undone.", "Discard practice",
        { hub.discardAsked = false }) { audio.stop(); hub.discard() }
}

@Composable
private fun Intro(hub: ExamHub, model: LabModel) {
    Display("Practise an exam")
    SourceLabel(EXAM_NOTICE)
    Body("One question at a time, at your own pace. Nothing is timed unless you choose it. Help and the tutor are switched off " +
        "until you submit. Questions and answers stay on this phone.")
    if (!hub.bank.usable) {
        Notice("No practice questions were found on this phone.", true)
        return
    }
    Body("${hub.questionIds.size} questions · ${hub.bank.origin.label}.")
    hub.activityId?.let { id ->
        Panel {
            Body("Only questions for: ${hub.bank.activity(id)?.title ?: id}")
            LinkAction("Use all questions") { hub.activityId = null }
        }
    }
    Toggle("Timed practice", hub.timed) { hub.timed = it }
    if (hub.timed) {
        Label("Time allowed")
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 20, 30, 45).forEach { m -> Option("$m minutes", hub.minutes == m) { hub.minutes = m } }
        }
        Label("Extra time, if you need it")
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "No extra time", 25 to "25 percent extra", 50 to "50 percent extra", 100 to "Double time").forEach { (p, t) ->
                Option(t, hub.extra == p) { hub.extra = p }
            }
        }
        Body("The clock stops while you are away from this screen. You will hear when five minutes and one minute are left, " +
            "never while you are answering.")
    } else Body("Untimed. Take as long as you need.")
    Action("Begin practice", enabled = hub.questionIds.isNotEmpty()) { hub.begin() }
    if (hub.hasSpoken) Body("Some questions are answered in words. You can type them, or dictate them if this phone has offline speech " +
        "recognition. Whatever is heard is shown to you first, and you confirm it.")
}

@Composable
private fun QuestionScreen(hub: ExamHub, a: ExamAttempt, model: LabModel, audio: LabAudio) {
    val view = a.view
    val spokenQuestion = view.type == QType.SPOKEN
    val canSpeak = !model.quiet && audio.voice == VoiceState.AVAILABLE
    // Read the question and each option, then allow an answer. Without speech, the screen text is enough.
    LaunchedEffect(a.index, a.generation, a.promptDone, a.stage == Stage.LISTENING) {
        if (!a.promptDone && a.stage != Stage.LISTENING) {
            val turn = a.generation
            if (canSpeak) audio.readThen("Question ${view.number} of ${view.total}. " +
                view.utterances.joinToString(". ") { it.trim().trimEnd('.', '?', '!') }) { hub.act { it.promptFinished(turn) } }
            else hub.act { it.promptFinished(turn) }
        }
    }
    LaunchedEffect(a.stage, hub.rev) {
        if (a.stage == Stage.CONFIRMING && canSpeak) a.draftSpoken()?.let { audio.read(it) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) hub.dictate() else hub.permissionDenied()
    }
    var typed by remember(a.index) { mutableStateOf("") }

    Display("Question ${view.number} of ${view.total}")
    if (a.isFlagged(a.index)) SourceLabel("Flagged for review")
    Body(view.prompt, androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
    val draft = a.answerText(a.index, forDraft = true)
    val saved = a.answerText(a.index)

    if (!spokenQuestion) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            view.choices.forEachIndexed { i, text ->
                val picked = draft?.startsWith("Option ${'A' + i}.") == true || (draft == null && saved?.startsWith("Option ${'A' + i}.") == true)
                Option("${'A' + i}. $text", picked, "Option ${'A' + i}. ${org.plotback.lab.examcorner.MathSpeech.say(text)}") {
                    audio.stop(); hub.act { it.chooseOption(i) }
                }
            }
        }
    }
    if (saved != null && draft == null) Notice("Saved answer: $saved")
    if (a.stage == Stage.LISTENING) {
        Notice("Listening. Say your answer now. It will be shown to you before it is kept.")
        Action("Stop listening") { hub.act { it.cancelListening() } }
        return
    }
    if (a.stage == Stage.CONFIRMING && draft != null) {
        Panel {
            Label("Draft, not saved yet")
            Body(if (spokenQuestion) "I heard: $draft" else "You chose: $draft")
            if (saved != null) Body("Confirming replaces your saved answer: $saved")
        }
        Action("Confirm this answer") { audio.stop(); hub.act { it.confirm() } }
        if (spokenQuestion) PairActions("Say it again", "Type instead", {
            audio.stop(); hub.act { it.cancelDraft() }; askToDictate(hub) { permission.launch(it) }
        }, { audio.stop(); hub.act { it.cancelDraft() } })
        Action("Cancel this draft", false) { audio.stop(); hub.act { it.cancelDraft() } }
    } else if (spokenQuestion) {
        OutlinedTextField(typed, { typed = it.take(600) }, Modifier.fillMaxWidth().semantics { contentDescription = "Type your answer" },
            label = { Text("Type your answer") }, minLines = 3, maxLines = 8)
        Action("Check my typed answer", enabled = typed.isNotBlank()) { hub.act { it.typeAnswer(typed) } }
        if (!a.promptDone) Body("Reading the question first. You can type now, or dictate when the reading ends.")
        Action("Answer by voice", false, enabled = a.promptDone) { audio.stop(); askToDictate(hub) { permission.launch(it) } }
        if (hub.voiceNote.isNotBlank()) Notice(hub.voiceNote, true)
    }
    if (!a.promptDone) LinkAction("Skip the reading") { audio.stop(); hub.act { it.promptFinished() } }
    PairActions("Repeat question", if (a.isFlagged(a.index)) "Remove flag" else "Flag for review",
        { audio.stop(); hub.act { it.repeat() } }, { hub.act { it.toggleFlag() } })
    PairActions("Previous", "Next", { audio.stop(); hub.act { it.previous() } }, { audio.stop(); hub.act { it.next() } },
        firstEnabled = a.index > 0)
    PairActions("Skip", "Review all answers", { audio.stop(); hub.act { it.skip() } }, { audio.stop(); hub.act { it.review() } })
    if (a.config.timed) LinkAction("How much time is left?") {
        val say = a.timeLeftSpoken()
        hub.warning = say
        if (canSpeak) audio.read(say)
    }
}

private fun askToDictate(hub: ExamHub, request: (String) -> Unit) {
    val support = hub.recognizer?.support() ?: VoiceSupport.NO_ENGINE
    if (support == VoiceSupport.NEEDS_PERMISSION) request(Manifest.permission.RECORD_AUDIO) else hub.dictate()
}

@Composable
private fun ReviewScreen(hub: ExamHub, a: ExamAttempt, audio: LabAudio) {
    var asked by remember { mutableStateOf(false) }
    Display(if (a.stage == Stage.TIME_UP) "Time is up" else "Review your answers")
    Body("${a.total - a.unansweredCount()} of ${a.total} answered. Only confirmed answers count. " +
        "You have not been shown any marks or answers yet.")
    for (i in 0 until a.total) {
        val state = when (a.status(i)) {
            Status.ANSWERED -> "answered"; Status.DRAFT -> "draft, not confirmed, will not count"
            Status.SKIPPED -> "skipped"; Status.UNANSWERED -> "not answered"
        }
        val flag = if (a.isFlagged(i)) ", flagged" else ""
        if (a.stage == Stage.TIME_UP) Body("Question ${i + 1}: $state$flag")
        else LinkAction("Question ${i + 1}: $state$flag") { audio.stop(); hub.act { it.goTo(i) } }
    }
    Action("Submit and see results") {
        audio.stop()
        if (a.submit(false) == Outcome.NEEDS_CONFIRMATION) asked = true
    }
    if (a.stage == Stage.REVIEW) Action("Keep working", false) { hub.act { it.goTo(a.index) } }
    LinkAction("Discard this practice") { hub.discardAsked = true }
    if (asked) ConfirmDialog(
        "Submit now? ${a.unansweredCount()} question(s) are not answered and will stay that way. You cannot change answers after this.",
        "Submit", { asked = false }) { asked = false; hub.act { it.submit(true) } }
}

@Composable
private fun Paused(hub: ExamHub, a: ExamAttempt, audio: LabAudio) {
    Display("Practice paused")
    Body(a.interruptedNote)
    Action("Resume practice") { hub.act { it.resume() } }
    LinkAction("Discard this practice") { hub.discardAsked = true }
}

@Composable
private fun Results(hub: ExamHub, a: ExamAttempt, model: LabModel, audio: LabAudio) {
    val r = a.result() ?: return
    Display("Results")
    SourceLabel(EXAM_NOTICE)
    Body("${r.correct} of ${r.closed} multiple-choice questions correct. ${r.spoken} written answer(s) for a teacher or you to " +
        "check against the rubric. ${r.unanswered} not answered.")
    r.items.forEach { item ->
        Panel {
            Label("Question ${item.view.number}")
            Body(item.view.prompt)
            Body("Your answer: ${item.answerText}")
            item.unconfirmedDraft?.let { Body("Not counted, you did not confirm: $it") }
            when (item.correct) {
                true -> Body("Correct.")
                false -> Body("Not correct.")
                null -> if (item.rubric.isNotEmpty()) { Label("Teacher rubric"); item.rubric.forEach { Body("• $it") } }
            }
            if (item.explanation.isNotBlank()) Body(item.explanation)
        }
    }
    var saved by remember { mutableStateOf(hub.savedId != null) }
    Action(if (saved) "Saved on this phone" else "Save this result", enabled = !saved) {
        val doc = hub.toDoc()
        if (doc != null && model.persistStudy(doc)) { hub.savedId = doc.id; saved = true }
    }
    LinkAction("Read my results aloud") { audio.read(r.items.joinToString(" ") { "Question ${it.view.number}. ${it.answerText}." }) }
    Action("Practise again", false) { hub.discard() }
}

@Composable
private fun SavedExam(doc: InvestigationDoc, hub: ExamHub) {
    Display(doc.title)
    SourceLabel(EXAM_NOTICE)
    Body(doc.summaryLine)
    doc.rows.forEach { Panel { Label(it.label); Body(it.detail) } }
    Action("Practise again", false) { hub.discard() }
}
