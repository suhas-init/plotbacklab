package org.plotback.lab

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay

/** Printed lab sheet to a speakable checklist: source, check the text, work through the steps, review and save. */
@Composable
internal fun SheetLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    model.graph?.let { GraphPanel(model, audio, it); return }
    model.sheetDoc?.let { doc ->
        Display(doc.title)
        SourceLabel(stringResource(R.string.sh_saved_note))
        Body(doc.summaryLine)
        doc.rows.forEach { Panel { Label(it.label); Body(it.detail); Body(it.origin) } }
        ExportAction(doc) { }
        Action(stringResource(R.string.sh_back_new), false) { model.sheetDoc = null }
        return
    }
    val s = model.sheet
    Display(stringResource(R.string.page_sheet_title))
    if (s.stage != SheetStage.SOURCE) SourceLabel(sheetOriginText(s.origin))
    when (s.stage) {
        SheetStage.SOURCE -> Source(model, open)
        SheetStage.REVIEW -> Review(model, audio)
        SheetStage.CHECKLIST -> Checklist(model, audio)
        SheetStage.DONE -> Done(model, audio)
    }
}

@Composable
private fun sheetOriginText(o: SheetOrigin) = stringResource(when (o) {
    SheetOrigin.CAMERA -> R.string.sh_origin_camera; SheetOrigin.TYPED -> R.string.sh_origin_typed; SheetOrigin.EXAMPLE -> R.string.sh_origin_example
})

@Composable
private fun Source(model: LabModel, open: (LabPage) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    Body(stringResource(R.string.sh_intro))
    Body(tr("Create a graph here. Enter column names with units, then values on separate lines.",
        "यहाँ ग्राफ़ बनाएँ। इकाई सहित स्तंभों के नाम और फिर अलग पंक्तियों में मान लिखें।"))
    TableBuilder(model)
    LinkAction(tr("Try a practice table", "अभ्यास तालिका आज़माएँ")) {
        model.sheet.load(listOf(tr("Time(s),Height(cm)", "समय(s),ऊँचाई(cm)"), "0,0", "2,4", "5,4"), SheetOrigin.EXAMPLE)
    }
    Action(stringResource(R.string.sh_scan)) { open(LabPage.READER) }
    Body(stringResource(R.string.sh_scan_note))
    val desc = stringResource(R.string.sh_type_label)
    OutlinedTextField(text, { text = it.take(4000) }, Modifier.fillMaxWidth().semantics { contentDescription = desc },
        label = { Text(stringResource(R.string.sh_type_label)) }, minLines = 4, maxLines = 10)
    Action(stringResource(R.string.sh_use_typed), false, enabled = text.isNotBlank()) { model.sheet.load(text.lines(), SheetOrigin.TYPED) }
    Action(stringResource(R.string.sh_use_example), false) { model.sheet.load(SheetParser.example, SheetOrigin.EXAMPLE) }
}

@Composable
private fun Review(model: LabModel, audio: LabAudio) {
    val s = model.sheet
    val n = s.original.size
    Body(stringResource(R.string.sh_review_note))
    if (s.trimmed) Notice(stringResource(R.string.sh_trimmed, SHEET_MAX_LINES, SHEET_MAX_CHARS), true)
    s.original.indices.forEach { i ->
        key(i) {
            var line by remember(i) { mutableStateOf(s.corrected[i]) }
            Panel {
                Label(stringResource(R.string.sh_line_of, i + 1, n))
                val d = stringResource(R.string.sh_line_desc, i + 1)
                OutlinedTextField(line, { line = it.take(SHEET_MAX_CHARS); s.correct(i, line) },
                    Modifier.fillMaxWidth().semantics { contentDescription = d }, label = { Text(stringResource(R.string.sh_line_label)) })
                if (s.lineChanged(i)) {
                    Body(stringResource(R.string.sh_original, s.original[i]))
                    LinkAction(stringResource(R.string.sh_restore, i + 1)) { s.restoreLine(i); line = s.original[i] }
                }
                if (!model.quiet) LinkAction(stringResource(R.string.sh_read_line, i + 1), icon = Glyph.Read) { audio.read(s.corrected[i]) }
            }
        }
    }
    ChooseTable(model, audio)
    val preview = s.preview()
    preview.title?.let { Label(tr("Heading · ", "शीर्षक · ") + it) }
    if (preview.other.isNotEmpty()) {
        Notice(tr("Outside the checklist. Check these lines before continuing.", "चेकलिस्ट के बाहर। आगे बढ़ने से पहले ये पंक्तियाँ जाँचें।"), true)
        preview.other.forEach { Body(it) }
    }
    if (!model.quiet) LinkAction(tr("Read checked lines", "जाँची पंक्तियाँ पढ़ें")) {
        audio.read(s.corrected.joinToString(". "))
    }
    if (preview.steps.isEmpty()) {
        Notice(stringResource(R.string.sh_no_steps), true)
        Action(stringResource(R.string.sh_each_line)) { audio.stop(); s.confirm(each = true) }
    } else {
        Body(stringResource(R.string.sh_found, preview.steps.size, preview.warnings.size))
        if (preview.numbersIrregular) Notice(stringResource(R.string.sh_irregular), true)
        Action(stringResource(R.string.sh_confirm)) { audio.stop(); s.confirm() }
    }
    LinkAction(stringResource(R.string.sh_start_over)) { audio.stop(); s.clear() }
}

@Composable
private fun Checklist(model: LabModel, audio: LabAudio) {
    val s = model.sheet
    val i = s.current.coerceIn(0, s.steps.lastIndex)
    val step = s.steps[i]
    var where by remember(i) { mutableStateOf("") }
    var note by remember(i) { mutableStateOf(s.noteOf(i)) }
    val saveNote = rememberUpdatedState { if (s.noteOf(i) != note.trim().take(200)) s.note(i, note) }
    LaunchedEffect(note) { delay(500); saveNote.value() }
    DisposableEffect(i) { onDispose { saveNote.value() } }
    if (s.parsed.warnings.isNotEmpty() && i == 0) {
        Label(stringResource(R.string.sh_warnings))
        s.parsed.warnings.forEach { Notice(it, true) }
        Body(stringResource(R.string.sh_warning_note))
    }
    s.parsed.title?.let { Body(it) }
    Label(stringResource(R.string.sh_step_of, i + 1, s.steps.size))
    Panel {
        Body(step.text, androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
        if (step.warning) Notice(stringResource(R.string.sh_step_warning), true)
    }
    val d = stringResource(R.string.sh_note_label)
    OutlinedTextField(note, { note = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = d },
        label = { Text(stringResource(R.string.sh_note_label)) }, minLines = 2, maxLines = 5)
    Action(if (s.isDone(i)) stringResource(R.string.sh_mark_undone) else stringResource(R.string.sh_mark_done), primary = !s.isDone(i)) {
        saveNote.value(); s.mark(i, !s.isDone(i))
    }
    PairActions(stringResource(R.string.nav_previous), stringResource(R.string.sh_next), { saveNote.value(); s.go(i - 1) },
        { saveNote.value(); s.go(i + 1) }, i > 0, i < s.steps.lastIndex)
    if (!model.quiet) Action(stringResource(R.string.sh_read_step), false, icon = Glyph.Read) { audio.read(s.speak(i)) }
    val whereText = stringResource(R.string.sh_where, i + 1, s.steps.size, s.doneCount)
    LinkAction(stringResource(R.string.where_am_i)) { where = whereText }
    if (where.isNotEmpty()) Notice(where)
    Body(stringResource(R.string.sh_summary, s.doneCount, s.steps.size, s.changedCount))
    if (!model.quiet) LinkAction(tr("Review steps", "चरणों की समीक्षा")) {
        saveNote.value()
        audio.read(s.readSteps())
    }
    if (!model.exam.inProgress) {
        var showSwitch by remember { mutableStateOf(false) }
        Toggle(tr("Camera hand switch", "हाथ से कैमरा नियंत्रण"), showSwitch) { showSwitch = it }
        if (showSwitch) HandPanel(audio) { saveNote.value(); moveSheet(s, it, audio) }
    }
    Label(stringResource(R.string.sh_all_steps))
    s.steps.forEachIndexed { k, st ->
        val mark = if (s.isDone(k)) stringResource(R.string.sh_state_done) else stringResource(R.string.sh_state_open)
        LinkAction(stringResource(R.string.sh_step_row, k + 1, st.text.take(40), mark)) { saveNote.value(); s.go(k) }
    }
    Action(stringResource(R.string.sh_finish, s.doneCount, s.steps.size), s.doneCount == s.steps.size, focusKey = "finish checklist") { saveNote.value(); audio.stop(); s.finish() }
    LinkAction(stringResource(R.string.sh_back_check)) { saveNote.value(); audio.stop(); s.backToReview() }
}

@Composable
private fun Done(model: LabModel, audio: LabAudio) {
    val s = model.sheet
    Display(stringResource(R.string.sh_complete))
    Body(stringResource(R.string.sh_summary, s.doneCount, s.steps.size, s.changedCount))
    s.steps.forEachIndexed { i, st ->
        Panel {
            Label(stringResource(R.string.sh_step_row, i + 1, st.text.take(60), if (s.isDone(i)) stringResource(R.string.sh_state_done) else stringResource(R.string.sh_state_open)))
            Body(s.noteOf(i).ifBlank { stringResource(R.string.sh_no_note) })
        }
    }
    val saved = s.savedId != null
    Action(if (saved) stringResource(R.string.saved_on_phone) else stringResource(R.string.sh_save), enabled = !saved) {
        val doc = s.toDoc()
        if (model.persistStudy(doc)) { s.markSaved(doc.id); model.sheetSaved(doc) }
    }
    model.lastSavedDoc?.takeIf { it.id == s.savedId }?.let { ExportAction(it) { } }
    Action(stringResource(R.string.sh_back_checklist), false) { s.resume() }
    LinkAction(stringResource(R.string.sh_another)) { audio.stop(); s.clear() }
}
