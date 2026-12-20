package org.plotback.lab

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

private fun Activity.dataLabel() = when (mode) {
    Mode.PRACTICE -> "Supplied practice data. No measuring needed."
    Mode.MANUAL -> "Hands-on. You observe and record yourself."
    Mode.PARTNER -> "Needs a teacher or partner for the physical part. Supplied data works without one."
    Mode.SENSOR -> "Uses a phone sensor."
}

@Composable
internal fun ActivitiesLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    model.activityDoc?.let { doc ->
        Display(doc.title)
        SourceLabel("Student's own words. The activity text is from ${doc.summaryLine.substringAfterLast(" · ")}.")
        Body(doc.summaryLine)
        doc.rows.forEach { Panel { Label(it.label); Body(it.detail) } }
        if (doc.explanation.isNotBlank()) Panel { Label("My reflection"); Body(doc.explanation) }
        ExportAction(doc) { }
        Action("Back to activities", false) { model.activityDoc = null }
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
    Display("Activity sheets")
    SourceLabel(bank.origin.label)
    if (bank.activities.isEmpty()) { Notice("No activity sheets were found on this phone.", true); return }
    Body("${bank.activities.size} activities. Each has a safety note, a prediction, spoken steps, your own evidence and a reflection. " +
        "Practice questions for each are in Practise an exam.")
    OutlinedTextField(query, { query = it.take(60) }, Modifier.fillMaxWidth(), label = { Text("Search activities") }, singleLine = true)
    Label("Subject")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Option("All subjects", subject == null) { subject = null }
        bank.activities.map { it.subject }.distinct().forEach { s -> Option(s, subject == s) { subject = s } }
    }
    Label("Level")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Option("All levels", level == null) { level = null }
        LEVELS.filter { l -> bank.activities.any { it.level == l } }.forEach { l -> Option(l, level == l) { level = l } }
    }
    Toggle("Only my bookmarks", marked) { marked = it }
    val shown = bank.activities.filter { a ->
        (subject == null || a.subject == subject) && (level == null || a.level == level) &&
            (!marked || book.bookmarked(a.id)) &&
            (query.isBlank() || listOf(a.title, a.objective, a.subject).any { it.contains(query.trim(), ignoreCase = true) })
    }
    Body("${shown.size} shown.")
    shown.forEach { a ->
        val p = book.peek(a.id)
        val status = when { p?.completed == true -> "completed"; p?.started == true -> "in progress"; else -> "not started" }
        val mark = if (book.bookmarked(a.id)) ", bookmarked" else ""
        LinkAction("${a.title}. ${a.subject}, ${a.level}, ${a.mode.label}, $status$mark", card = null) {
            model.activity = a.id; model.focus.name = "Activity sheets"
        }
    }
    if (shown.isEmpty()) Body("Nothing matches. Clear a filter or the search.")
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
    SourceLabel("${a.subject} · ${a.level} · $origin")
    Body(a.dataLabel())
    when (p.stage) {
        AStage.OVERVIEW -> {
            Panel { Label("What you will do"); Body(a.objective) }
            Panel { Label("Materials"); a.materials.forEach { Body("• $it") } }
            Panel { Label("Safety"); Body(a.safety) }
            if (a.source.url.isNotEmpty()) Body("Source: ${a.source.label}, ${a.source.section}.")
            Action("Begin") { book.begin(a.id) }
            PairActions(if (book.bookmarked(a.id)) "Remove bookmark" else "Bookmark", "Back to list",
                { book.toggleBookmark(a.id) }, { model.activity = null })
            relatedTool[a.id]?.let { page -> LinkAction("Open the ${page.title} tool for real readings") { open(page) } }
        }
        AStage.PREDICT -> {
            Label("Your prediction")
            Body(a.prediction)
            OutlinedTextField(text, { text = it.take(300) }, Modifier.fillMaxWidth().semantics { contentDescription = "My prediction" },
                label = { Text("My prediction") }, minLines = 2, maxLines = 6)
            Action("Save prediction and start steps", enabled = text.isNotBlank()) { book.storePrediction(a.id, text, a) }
            Body("Write it before you do the steps. It is kept exactly as you wrote it.")
        }
        AStage.STEPS -> {
            val i = p.step.coerceIn(0, a.steps.lastIndex)
            Label("Step ${i + 1} of ${a.steps.size}")
            Panel { Body(a.steps[i], MaterialTheme.colorScheme.onSurface) }
            OutlinedTextField(text, { text = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = "Note for this step" },
                label = { Text("What I noticed (optional)") }, minLines = 2, maxLines = 5)
            Action(if (i == a.steps.lastIndex) "Finish steps" else "Done, next step") { book.finishStep(a.id, text, a) }
            PairActions("Previous", "Where am I?", { book.previousStep(a.id) }, {
                p.let { model.notice = "Step ${i + 1} of ${a.steps.size}. Prediction: ${p.prediction}" }
            })
            if (model.notice.startsWith("Step ")) Notice(model.notice)
            if (a.mode == Mode.PARTNER) Body("A partner or teacher does the physical part. Record what they tell you.")
            relatedTool[a.id]?.let { page -> LinkAction("Open the ${page.title} tool for real readings") { open(page) } }
        }
        AStage.EVIDENCE -> {
            Label("Your evidence")
            Body(a.evidence)
            p.notes.forEachIndexed { i, n -> if (n.isNotBlank()) Body("Step ${i + 1}: $n") }
            OutlinedTextField(text, { text = it.take(400) }, Modifier.fillMaxWidth().semantics { contentDescription = "My evidence" },
                label = { Text("My evidence") }, minLines = 3, maxLines = 8)
            Action("Save evidence", enabled = text.isNotBlank()) { book.storeEvidence(a.id, text) }
            LinkAction("Back to the steps") { book.reopen(a.id, AStage.STEPS) }
        }
        AStage.REFLECT -> {
            Label("Reflection")
            Body(a.reflection)
            OutlinedTextField(text, { text = it.take(450) }, Modifier.fillMaxWidth().semantics { contentDescription = "My reflection" },
                label = { Text("In my own words") }, minLines = 3, maxLines = 8)
            Action("Finish activity", enabled = text.isNotBlank()) { book.storeReflection(a.id, text) }
            LinkAction("Back to my evidence") { book.reopen(a.id, AStage.EVIDENCE) }
        }
        AStage.DONE -> {
            Display("Activity complete")
            Panel { Label("My prediction"); Body(p.prediction) }
            Panel { Label("My evidence"); Body(p.evidence) }
            Panel { Label("My reflection"); Body(p.reflection) }
            var saved by remember { mutableStateOf(p.savedId != null) }
            Action(if (saved) "Saved on this phone" else "Save this activity", enabled = !saved) {
                val doc = book.toDoc(a, origin)
                if (model.persistStudy(doc)) { book.change { p.savedId = doc.id }; saved = true }
            }
            Action("Practise questions on this activity", false) { model.exam.activityId = a.id; open(LabPage.EXAM) }
            LinkAction("Do it again") { book.change { p.stage = AStage.OVERVIEW; p.step = 0; p.notes.clear(); p.savedId = null } }
            LinkAction("Back to list") { model.activity = null }
        }
    }
    if (speak && p.stage != AStage.OVERVIEW && p.stage != AStage.DONE) LinkAction("Read this step aloud", icon = Glyph.Read) {
        audio.read(when (p.stage) {
            AStage.PREDICT -> a.prediction
            AStage.STEPS -> a.steps[p.step.coerceIn(0, a.steps.lastIndex)]
            AStage.EVIDENCE -> a.evidence
            AStage.REFLECT -> a.reflection
            else -> a.objective
        })
    }
}
