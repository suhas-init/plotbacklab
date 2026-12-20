package org.plotback.lab

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.plotback.lab.curriculum.*

/** Existing tools that fit an activity's measurements. Opening one never changes the activity's own record. */
internal val relatedTool: Map<String, LabPage> = mapOf(
    "pendulum-count" to LabPage.FAULTY, "pendulum-length-square" to LabPage.STUDY, "light-control" to LabPage.LIGHT,
    "ramp-zero" to LabPage.TILT, "rainfall-table" to LabPage.DATA, "quiet-pitch" to LabPage.SOUND,
    "dissolve-fair" to LabPage.DISSOLVE, "graph-authoring" to LabPage.DATA, "cooling-data" to LabPage.DATA
)

@Composable
private fun Activity.dataLabel() = when (mode) {
    Mode.PRACTICE -> stringResource(R.string.act_mode_practice)
    Mode.MANUAL -> stringResource(R.string.act_mode_manual)
    Mode.PARTNER -> stringResource(R.string.act_mode_partner)
    Mode.SENSOR -> stringResource(R.string.act_mode_sensor)
}

@Composable
internal fun ActivitiesLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    model.activityDoc?.let { doc ->
        Display(doc.title)
        SourceLabel(stringResource(R.string.act_saved_note, doc.summaryLine.substringAfterLast(" · ")))
        Body(doc.summaryLine)
        doc.rows.forEach { Panel { Label(it.label); Body(it.detail) } }
        if (doc.explanation.isNotBlank()) Panel { Label(stringResource(R.string.act_my_reflection)); Body(doc.explanation) }
        ExportAction(doc) { }
        Action(stringResource(R.string.act_back_to_activities), false) { model.activityDoc = null }
        return
    }
    val bank = model.exam.bank
    val id = model.activity
    val activity = id?.let { bank.activity(it) }
    if (activity == null) Library(model, bank, open) else Sheet(model, audio, activity, bank, open)
}

@Composable
private fun Library(model: LabModel, bank: Bank, open: (LabPage) -> Unit) {
    val book = model.book
    var subject by rememberSaveable { mutableStateOf<String?>(null) }
    var level by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var marked by rememberSaveable { mutableStateOf(false) }
    Display(stringResource(R.string.act_title))
    SourceLabel(originText(bank.origin))
    if (bank.activities.isEmpty()) { Notice(stringResource(R.string.act_none), true); return }
    Body(stringResource(R.string.act_intro, bank.activities.size))
    OutlinedTextField(query, { query = it.take(60) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.act_search)) }, singleLine = true)
    Label(stringResource(R.string.act_subject))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Option(stringResource(R.string.act_all_subjects), subject == null) { subject = null }
        bank.activities.map { it.subject }.distinct().forEach { s -> Option(subjectText(s), subject == s) { subject = s } }
    }
    Label(stringResource(R.string.act_level))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Option(stringResource(R.string.act_all_levels), level == null) { level = null }
        LEVELS.filter { l -> bank.activities.any { it.level == l } }.forEach { l -> Option(levelText(l), level == l) { level = l } }
    }
    Toggle(stringResource(R.string.act_only_marks), marked) { marked = it }
    val shown = bank.activities.filter { a ->
        (subject == null || a.subject == subject) && (level == null || a.level == level) &&
            (!marked || book.bookmarked(a.id)) &&
            (query.isBlank() || listOf(a.title, a.objective, a.subject).any { it.contains(query.trim(), ignoreCase = true) })
    }
    Body(stringResource(R.string.act_shown, shown.size))
    shown.forEach { a ->
        val p = book.peek(a.id)
        val status = when { p?.completed == true -> stringResource(R.string.act_st_done); p?.started == true -> stringResource(R.string.act_st_progress); else -> stringResource(R.string.act_st_new) }
        val mark = if (book.bookmarked(a.id)) stringResource(R.string.act_st_mark) else ""
        LinkAction(stringResource(R.string.act_row, a.title, subjectText(a.subject), levelText(a.level), modeText(a.mode), status, mark), card = null) {
            model.activity = a.id; model.focus.name = LabPage.ACTIVITIES.name
        }
    }
    if (shown.isEmpty()) Body(stringResource(R.string.act_nomatch))
}

@Composable
private fun Sheet(model: LabModel, audio: LabAudio, a: Activity, bank: Bank, open: (LabPage) -> Unit) {
    val book = model.book
    val p = book.of(a.id)
    val origin = bank.origin.label
    var text by remember(a.id, p.stage, p.step) { mutableStateOf(
        when (p.stage) {
            AStage.PREDICT -> p.prediction; AStage.STEPS -> p.notes.getOrNull(p.step).orEmpty()
            AStage.EVIDENCE -> p.evidence; AStage.REFLECT -> p.reflection; else -> "" }) }
    val speak = !model.quiet
    Display(a.title)
    SourceLabel(stringResource(R.string.act_meta, subjectText(a.subject), levelText(a.level), originText(bank.origin)))
    Body(a.dataLabel())
    when (p.stage) {
        AStage.OVERVIEW -> {
            Panel { Label(stringResource(R.string.act_what)); Body(a.objective) }
            Panel { Label(stringResource(R.string.act_materials)); a.materials.forEach { Body("• $it") } }
            Panel { Label(stringResource(R.string.act_safety)); Body(a.safety) }
            if (a.source.url.isNotEmpty()) Body(stringResource(R.string.act_source, a.source.label, a.source.section))
            Action(stringResource(R.string.act_begin)) { book.begin(a.id) }
            PairActions(if (book.bookmarked(a.id)) stringResource(R.string.act_unmark) else stringResource(R.string.act_mark), stringResource(R.string.act_back_list),
                { book.toggleBookmark(a.id) }, { model.activity = null })
            relatedTool[a.id]?.let { page -> LinkAction(stringResource(R.string.act_open_tool, pageTitle(page))) { open(page) } }
        }
        AStage.PREDICT -> {
            Label(stringResource(R.string.act_your_prediction))
            Body(a.prediction)
            val desc1 = stringResource(R.string.act_my_prediction)
            OutlinedTextField(text, { text = it.take(300) }, Modifier.fillMaxWidth().semantics { contentDescription = desc1 },
                label = { Text(stringResource(R.string.act_my_prediction)) }, minLines = 2, maxLines = 6)
            Action(stringResource(R.string.act_save_prediction), enabled = text.isNotBlank()) { book.storePrediction(a.id, text, a) }
            Body(stringResource(R.string.act_prediction_note))
        }
        AStage.STEPS -> {
            val i = p.step.coerceIn(0, a.steps.lastIndex)
            val stepOf = stringResource(R.string.act_step_of, i + 1, a.steps.size)
            val whereText = stringResource(R.string.act_where, i + 1, a.steps.size, p.prediction)
            var where by remember(a.id, i) { mutableStateOf("") }
            Label(stepOf)
            Panel { Body(a.steps[i], MaterialTheme.colorScheme.onSurface) }
            val desc2 = stringResource(R.string.act_step_note)
            OutlinedTextField(text, { text = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = desc2 },
                label = { Text(stringResource(R.string.act_noticed)) }, minLines = 2, maxLines = 5)
            Action(if (i == a.steps.lastIndex) stringResource(R.string.act_finish_steps) else stringResource(R.string.act_next_step)) { book.finishStep(a.id, text, a) }
            PairActions(stringResource(R.string.nav_previous), stringResource(R.string.where_am_i), { book.previousStep(a.id) }, {
                where = whereText
            })
            if (where.isNotEmpty()) Notice(where)
            if (a.mode == Mode.PARTNER) Body(stringResource(R.string.act_partner_note))
            relatedTool[a.id]?.let { page -> LinkAction(stringResource(R.string.act_open_tool, pageTitle(page))) { open(page) } }
        }
        AStage.EVIDENCE -> {
            Label(stringResource(R.string.act_your_evidence))
            Body(a.evidence)
            p.notes.forEachIndexed { i, n -> if (n.isNotBlank()) Body(stringResource(R.string.act_step_note_line, i + 1, n)) }
            val desc3 = stringResource(R.string.act_my_evidence)
            OutlinedTextField(text, { text = it.take(400) }, Modifier.fillMaxWidth().semantics { contentDescription = desc3 },
                label = { Text(stringResource(R.string.act_my_evidence)) }, minLines = 3, maxLines = 8)
            Action(stringResource(R.string.act_save_evidence), enabled = text.isNotBlank()) { book.storeEvidence(a.id, text) }
            LinkAction(stringResource(R.string.act_back_steps)) { book.reopen(a.id, AStage.STEPS) }
        }
        AStage.REFLECT -> {
            Label(stringResource(R.string.act_reflection))
            Body(a.reflection)
            val desc4 = stringResource(R.string.act_my_reflection)
            OutlinedTextField(text, { text = it.take(450) }, Modifier.fillMaxWidth().semantics { contentDescription = desc4 },
                label = { Text(stringResource(R.string.act_own_words)) }, minLines = 3, maxLines = 8)
            Action(stringResource(R.string.act_finish), enabled = text.isNotBlank()) { book.storeReflection(a.id, text) }
            LinkAction(stringResource(R.string.act_back_evidence)) { book.reopen(a.id, AStage.EVIDENCE) }
        }
        AStage.DONE -> {
            Display(stringResource(R.string.act_complete))
            Panel { Label(stringResource(R.string.act_my_prediction)); Body(p.prediction) }
            Panel { Label(stringResource(R.string.act_my_evidence)); Body(p.evidence) }
            Panel { Label(stringResource(R.string.act_my_reflection)); Body(p.reflection) }
            var saved by remember { mutableStateOf(p.savedId != null) }
            Action(if (saved) stringResource(R.string.saved_on_phone) else stringResource(R.string.act_save), enabled = !saved) {
                val doc = book.toDoc(a, origin)
                if (model.persistStudy(doc)) { book.change { p.savedId = doc.id }; saved = true }
            }
            Action(stringResource(R.string.act_practise), false) { model.exam.activityId = a.id; open(LabPage.EXAM) }
            LinkAction(stringResource(R.string.act_again)) { book.change { p.stage = AStage.OVERVIEW; p.step = 0; p.notes.clear(); p.savedId = null } }
            LinkAction(stringResource(R.string.act_back_list)) { model.activity = null }
        }
    }
    if (speak && p.stage != AStage.OVERVIEW && p.stage != AStage.DONE) LinkAction(stringResource(R.string.act_read_step), icon = Glyph.Read) {
        audio.read(when (p.stage) {
            AStage.PREDICT -> a.prediction
            AStage.STEPS -> a.steps[p.step.coerceIn(0, a.steps.lastIndex)]
            AStage.EVIDENCE -> a.evidence
            AStage.REFLECT -> a.reflection
            else -> a.objective
        })
    }
}
