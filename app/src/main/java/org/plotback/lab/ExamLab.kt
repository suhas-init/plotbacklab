package org.plotback.lab

import androidx.compose.ui.res.stringResource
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
import org.plotback.lab.curriculum.LEVELS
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
            // A warning is shown (and announced by the screen reader as a live region) at a quiet moment; app speech adds to it only when allowed.
            hub.tick(!audio.playing)?.let { if (!model.quiet && audio.voice == VoiceState.AVAILABLE && !audio.touchExploration) audio.read(it) }
        }
    }
    val shownMessage = examMessage(a.message)
    LaunchedEffect(a.stage) { if (a.stage == Stage.TIME_UP && !model.quiet && !audio.touchExploration) audio.read(shownMessage) }
    when (a.stage) {
        Stage.INTRO -> Unit
        Stage.QUESTION, Stage.CONFIRMING, Stage.LISTENING -> QuestionScreen(hub, a, model, audio)
        Stage.REVIEW, Stage.TIME_UP -> ReviewScreen(hub, a, audio)
        Stage.INTERRUPTED -> Paused(hub, a, audio)
        Stage.SUBMITTED -> Results(hub, a, model, audio, open)
    }
    // The paused screen says this itself; showing it twice would be read twice.
    if (a.message.isNotBlank() && a.stage != Stage.SUBMITTED && a.stage != Stage.INTERRUPTED) Notice(shownMessage, a.stage == Stage.TIME_UP)
    if (hub.warning.isNotBlank() && a.stage != Stage.SUBMITTED) Notice(examMessage(hub.warning), true)
    if (hub.discardAsked) ConfirmDialog(stringResource(R.string.exam_discard_ask), stringResource(R.string.exam_discard_confirm),
        { hub.discardAsked = false }) { audio.stop(); hub.discard() }
}

@Composable
private fun Intro(hub: ExamHub, model: LabModel) {
    Display(stringResource(R.string.exam_title))
    if (hub.warning.isNotBlank()) Notice(hub.warning, true)
    SourceLabel(stringResource(R.string.exam_notice))
    Body(stringResource(R.string.exam_intro))
    if (!hub.bank.usable) {
        Notice(stringResource(R.string.exam_none), true)
        return
    }
    Body(stringResource(R.string.exam_questions_count, hub.questionIds.size, originText(hub.bank.origin)))
    hub.activityId?.let { id ->
        Panel {
            Body(stringResource(R.string.exam_only_for, hub.bank.activity(id)?.title ?: id))
            LinkAction(stringResource(R.string.exam_all_questions)) { hub.activityId = null }
        }
    }
    if (hub.activityId == null) {
        Label(stringResource(R.string.exam_subject_title))
        ChoiceChips(listOf(Chip(stringResource(R.string.act_all_subjects), hub.subject == null) { hub.subject = null }) +
            hub.bank.activities.map { it.subject }.distinct().map { s -> Chip(subjectText(s), hub.subject == s) { hub.subject = s } })
        Label(stringResource(R.string.exam_level_title))
        ChoiceChips(listOf(Chip(stringResource(R.string.act_all_levels), hub.level == null) { hub.level = null }) +
            LEVELS.filter { l -> hub.bank.activities.any { it.level == l } }.map { l -> Chip(levelText(l), hub.level == l) { hub.level = l } })
        Body(stringResource(R.string.exam_count_note, hub.questionIds.size))
        if (hub.questionIds.isEmpty()) Notice(stringResource(R.string.exam_none), true)
    }
    Toggle(stringResource(R.string.exam_timed), hub.timed) { hub.timed = it }
    if (hub.timed) {
        Label(stringResource(R.string.exam_time_allowed))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 20, 30, 45).forEach { m -> Option(stringResource(R.string.exam_minutes, m), hub.minutes == m) { hub.minutes = m } }
        }
        Label(stringResource(R.string.exam_extra_title))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to stringResource(R.string.exam_extra_0), 25 to stringResource(R.string.exam_extra_25), 50 to stringResource(R.string.exam_extra_50), 100 to stringResource(R.string.exam_extra_100)).forEach { (p, t) ->
                Option(t, hub.extra == p) { hub.extra = p }
            }
        }
        Body(stringResource(R.string.exam_clock_note))
    } else Body(stringResource(R.string.exam_untimed))
    Action(stringResource(R.string.exam_begin), enabled = hub.questionIds.isNotEmpty()) { hub.begin() }
    if (hub.hasSpoken) Body(stringResource(R.string.exam_spoken_note))
}

@Composable
private fun QuestionScreen(hub: ExamHub, a: ExamAttempt, model: LabModel, audio: LabAudio) {
    // Attempt fields are plain Kotlin values. Observe the hub revision here as well as
    // in the parent so strong skipping cannot hide a finished prompt or a new draft.
    hub.rev
    val view = a.view
    val questionOf = stringResource(R.string.exam_q_of, view.number, view.total)
    val heardText = if (a.stage == Stage.CONFIRMING) a.answerText(a.index, forDraft = true).orEmpty() else ""
    val heardLine = stringResource(R.string.exam_heard, heardText) + ". " + stringResource(R.string.exam_heard_hint)
    val spokenQuestion = view.type == QType.SPOKEN
    // With TalkBack touch exploration on, the screen reader reads the screen; app speech would talk over it.
    val canSpeak = !model.quiet && audio.voice == VoiceState.AVAILABLE && !audio.touchExploration
    // Read the question and each option, then allow an answer. Without speech, the screen text is enough.
    LaunchedEffect(a.index, a.generation, a.promptDone, a.stage == Stage.LISTENING) {
        if (!a.promptDone && a.stage != Stage.LISTENING) {
            val turn = a.generation
            if (canSpeak) audio.readThen("$questionOf. " +
                view.utterances.joinToString(". ") { it.trim().trimEnd('.', '?', '!') }) { hub.act { it.promptFinished(turn) } }
            else hub.act { it.promptFinished(turn) }
        }
    }
    LaunchedEffect(a.stage, heardText) {
        if (a.stage == Stage.CONFIRMING && canSpeak && heardText.isNotBlank()) audio.read(heardLine)
    }
    var wantCommand by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) hub.permissionDenied() else if (wantCommand) hub.listenForCommand() else hub.dictate()
        wantCommand = false
    }
    var typed by androidx.compose.runtime.saveable.rememberSaveable(a.index) { mutableStateOf("") }

    Display(questionOf)
    if (a.isFlagged(a.index)) SourceLabel(stringResource(R.string.exam_flagged))
    Body(view.prompt, androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
    val draft = a.answerText(a.index, forDraft = true)
    val saved = a.answerText(a.index)

    if (!spokenQuestion) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            view.choices.forEachIndexed { i, text ->
                val picked = a.selectedChoice() == i
                Option("${'A' + i}. $text", picked, stringResource(R.string.exam_option_desc, "${'A' + i}", org.plotback.lab.examcorner.MathSpeech.say(text))) {
                    audio.stop(); hub.act { it.chooseOption(i) }
                }
            }
        }
    }
    if (saved != null && draft == null) Notice(stringResource(R.string.exam_saved_answer, saved))
    if (a.stage == Stage.LISTENING) {
        Notice(stringResource(R.string.exam_listening))
        Action(stringResource(R.string.exam_stop_listening)) { hub.act { it.cancelListening() } }
        return
    }
    if (a.stage == Stage.CONFIRMING && draft != null) {
        Panel {
            Label(stringResource(R.string.exam_draft))
            Body(if (spokenQuestion) stringResource(R.string.exam_heard, draft) else stringResource(R.string.exam_chose, draft))
            if (saved != null) Body(stringResource(R.string.exam_replaces, saved))
        }
        Action(stringResource(R.string.exam_confirm)) { audio.stop(); hub.act { it.confirm() } }
        if (spokenQuestion) PairActions(stringResource(R.string.exam_say_again), stringResource(R.string.exam_type_instead), {
            audio.stop(); hub.act { it.cancelDraft() }; askToDictate(hub) { permission.launch(it) }
        }, { audio.stop(); hub.act { it.cancelDraft() } })
        Action(stringResource(R.string.exam_cancel_draft), false) { audio.stop(); hub.act { it.cancelDraft() } }
    } else if (spokenQuestion) {
        val desc1 = stringResource(R.string.exam_type_answer)
        OutlinedTextField(typed, { typed = it.take(600) }, Modifier.fillMaxWidth().semantics { contentDescription = desc1 },
            label = { Text(stringResource(R.string.exam_type_answer)) }, minLines = 3, maxLines = 8)
        Action(stringResource(R.string.exam_check_typed), enabled = typed.isNotBlank()) { hub.act { it.typeAnswer(typed) } }
        if (!a.promptDone) Body(stringResource(R.string.exam_reading_first))
        Action(stringResource(R.string.exam_by_voice), false, enabled = a.promptDone) { audio.stop(); askToDictate(hub) { permission.launch(it) } }
        if (hub.voiceNote.isNotBlank()) Notice(examMessage(hub.voiceNote), true)
    }
    // Spoken commands are English only and move between questions; they never answer, confirm or submit.
    if (model.language == AppLanguage.ENGLISH && a.promptDone && a.stage == Stage.QUESTION && hub.recognizer != null) {
        if (hub.commandListening) {
            Notice(stringResource(R.string.exam_cmd_listening))
            Action(stringResource(R.string.exam_cmd_stop), false) { hub.stopCommand() }
        } else Action(stringResource(R.string.exam_cmd), false) {
            audio.stop()
            val support = hub.recognizer?.support() ?: VoiceSupport.NO_ENGINE
            if (support == VoiceSupport.NEEDS_PERMISSION) { wantCommand = true; permission.launch(Manifest.permission.RECORD_AUDIO) } else hub.listenForCommand()
        }
        if (hub.commandNote.isNotBlank()) Notice(hub.commandNote)
        Body(stringResource(R.string.exam_cmd_note))
    }
    if (!a.promptDone) LinkAction(stringResource(R.string.exam_skip_reading)) { audio.stop(); hub.act { it.promptFinished() } }
    PairActions(stringResource(R.string.exam_repeat), if (a.isFlagged(a.index)) stringResource(R.string.exam_unflag) else stringResource(R.string.exam_flag),
        { audio.stop(); hub.act { it.repeat() } }, { hub.act { it.toggleFlag() } })
    PairActions(stringResource(R.string.nav_previous), stringResource(R.string.nav_next), { audio.stop(); hub.act { it.previous() } }, { audio.stop(); hub.act { it.next() } },
        firstEnabled = a.index > 0)
    PairActions(stringResource(R.string.exam_skip), stringResource(R.string.exam_review_all), { audio.stop(); hub.act { it.skip() } }, { audio.stop(); hub.act { it.review() } })
    val timeSay = timeLeftText(a.remainingMs())
    val whereText = stringResource(R.string.exam_where, questionOf, a.total - a.unansweredCount(), a.total)
    var where by remember(a.index) { mutableStateOf("") }
    LinkAction(stringResource(R.string.where_am_i)) { where = whereText; if (canSpeak) audio.read(whereText) }
    if (where.isNotEmpty()) Notice(where)
    if (a.config.timed) LinkAction(stringResource(R.string.exam_time_left)) {
        val say = timeSay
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
    Display(if (a.stage == Stage.TIME_UP) stringResource(R.string.exam_time_up) else stringResource(R.string.exam_review_title))
    Body(stringResource(R.string.exam_review_count, a.total - a.unansweredCount(), a.total))
    for (i in 0 until a.total) {
        val state = when (a.status(i)) {
            Status.ANSWERED -> stringResource(R.string.exam_st_answered); Status.DRAFT -> stringResource(R.string.exam_st_draft)
            Status.SKIPPED -> stringResource(R.string.exam_st_skipped); Status.UNANSWERED -> stringResource(R.string.exam_st_none)
        }
        val flag = if (a.isFlagged(i)) stringResource(R.string.exam_st_flag) else ""
        val rowText = stringResource(R.string.exam_review_q, i + 1, state, flag)
        if (a.stage == Stage.TIME_UP) Body(rowText)
        else {
            val revisit = { audio.stop(); hub.act { it.goTo(i) }; Unit }
            RegisterVoice(rowText, choice = true, run = revisit)
            CompositionLocalProvider(LocalActions provides null) { LinkAction(rowText, onClick = revisit) }
        }
    }
    val voice = LocalActions.current?.session
    val count = stringResource(R.string.exam_review_count, a.total - a.unansweredCount(), a.total)
    if (voice?.active == true) {
        LaunchedEffect(a.attemptId, a.stage) {
            if (a.stage == Stage.REVIEW && !audio.touchExploration && !audio.quiet) audio.read(count + tr(
                ". Say an option number to revisit, or submit exam to start submission.",
                "। फिर देखने के लिए विकल्प संख्या बोलें। जमा करने के लिए परीक्षा जमा करें बोलें।"))
        }
        Body(tr("Say submit exam, then confirm submission. Say cancel to keep reviewing.",
            "परीक्षा जमा करें बोलें, फिर जमा करने की पुष्टि करें। समीक्षा जारी रखने के लिए रद्द करें बोलें।"))
    }
    // Neither submission step belongs to the command registry, even by option number.
    CompositionLocalProvider(LocalActions provides null) {
        Action(stringResource(R.string.exam_submit)) {
            audio.stop()
            if (a.submit(false) == Outcome.NEEDS_CONFIRMATION) asked = true
        }
    }
    if (a.stage == Stage.REVIEW) Action(stringResource(R.string.exam_keep), false) { hub.act { it.goTo(a.index) } }
    LinkAction(stringResource(R.string.exam_discard)) { hub.discardAsked = true }
    if (asked) ConfirmDialog(
        stringResource(R.string.exam_submit_ask, a.unansweredCount()),
        stringResource(R.string.exam_submit_confirm), { asked = false }) { asked = false; hub.act { it.submit(true) } }
}

@Composable
private fun Paused(hub: ExamHub, a: ExamAttempt, audio: LabAudio) {
    Display(stringResource(R.string.exam_paused))
    Body(if (a.config.timed) stringResource(R.string.exam_paused_timed, timeLeftText(a.remainingMs())) else stringResource(R.string.exam_paused_untimed))
    Action(stringResource(R.string.exam_resume)) { hub.act { it.resume() } }
    LinkAction(stringResource(R.string.exam_discard)) { hub.discardAsked = true }
}

@Composable
private fun Results(hub: ExamHub, a: ExamAttempt, model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    val r = a.result() ?: return
    Display(stringResource(R.string.exam_results))
    SourceLabel(stringResource(R.string.exam_notice))
    Body(stringResource(R.string.exam_results_summary, r.correct, r.closed, r.spoken, r.unanswered))
    // A transparent local rule: an activity is listed when any of its closed questions was wrong or left unanswered.
    val weak = r.items.filter { it.correct != true && hub.bank.questions.firstOrNull { q -> q.id == it.view.id }?.type == QType.CHOICE }
        .mapNotNull { item -> hub.bank.questions.firstOrNull { it.id == item.view.id }?.activityId }.distinct()
        .mapNotNull { hub.bank.activity(it) }
    val summary = stringResource(R.string.exam_results_summary, r.correct, r.closed, r.spoken, r.unanswered) +
        if (weak.isEmpty()) "" else ". " + stringResource(R.string.exam_revise) + ". " + weak.joinToString { it.title }
    val voice = LocalActions.current?.session
    LaunchedEffect(a.attemptId) {
        if (voice?.active == true && !audio.touchExploration) audio.read(summary)
    }
    if (weak.isNotEmpty()) {
        Label(stringResource(R.string.exam_revise))
        Body(stringResource(R.string.exam_revise_note))
        weak.forEach { act -> LinkAction(act.title) { hub.discard(); model.activity = act.id; open(LabPage.ACTIVITIES) } }
    }
    r.items.forEach { item ->
        Panel {
            Label(stringResource(R.string.exam_result_q, item.view.number))
            Body(item.view.prompt)
            Body(stringResource(R.string.exam_result_answer, item.answerText))
            item.unconfirmedDraft?.let { Body(stringResource(R.string.exam_result_nocount, it)) }
            when (item.correct) {
                true -> Body(stringResource(R.string.exam_correct))
                false -> Body(stringResource(R.string.exam_incorrect))
                null -> if (item.rubric.isNotEmpty()) { Label(stringResource(R.string.exam_rubric)); item.rubric.forEach { Body("• $it") } }
            }
            if (item.explanation.isNotBlank()) Body(item.explanation)
        }
    }
    var saved by remember { mutableStateOf(hub.savedId != null) }
    Action(if (saved) stringResource(R.string.saved_on_phone) else stringResource(R.string.exam_save), enabled = !saved) {
        val doc = hub.toDoc()
        if (doc != null && model.persistStudy(doc)) { hub.savedId = doc.id; saved = true }
    }
    val readLines = r.items.map { stringResource(R.string.exam_read_item, it.view.number, it.answerText) }
    LinkAction(stringResource(R.string.exam_read_results)) { audio.read(summary + ". " + readLines.joinToString(" ")) }
    Action(stringResource(R.string.exam_again), false) { hub.discard() }
}

@Composable
private fun SavedExam(doc: InvestigationDoc, hub: ExamHub) {
    Display(doc.title)
    SourceLabel(stringResource(R.string.exam_notice))
    Body(doc.summaryLine)
    doc.rows.forEach { Panel { Label(it.label); Body(it.detail) } }
    Action(stringResource(R.string.exam_again), false) { hub.discard() }
}
