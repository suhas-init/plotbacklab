package org.plotback.lab.tutor

import org.plotback.lab.domain.tx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.focusable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import org.plotback.lab.*

/** Pages where help is allowed. Assessments and peer-answer pages must be added here only after a lock is wired. */
internal val tutorPages = setOf(LabPage.LIGHT, LabPage.EVIDENCE, LabPage.TILT, LabPage.SIM, LabPage.CAMERA, LabPage.SOUND, LabPage.STUDY, LabPage.DISSOLVE, LabPage.FAULTY)

internal fun labId(page: LabPage) = if (page == LabPage.STUDY || page == LabPage.FAULTY) "SIM" else page.name

internal fun suggestedQuestions(page: LabPage, facts: ExperimentFacts?): List<String> {
    val concept = if (page == LabPage.SOUND) listOf("What is a sound wave?", "What is the difference between pitch and loudness?", "How fast does sound travel in air?")
    else if (page == LabPage.STUDY) listOf("Why time ten swings instead of one?", "Where do I measure the pendulum length?", "Why plot period squared against length?")
    else if (page == LabPage.DISSOLVE) listOf("What do solute and solvent mean?", "Does stirring make sugar dissolve faster?", "How do I set up a fair dissolving test?")
    else notesFor(page).map { it.question }
    val data = when {
        facts == null || facts.locked || facts.readings.isEmpty() -> emptyList()
        facts.readings.size < 2 -> listOf("What can I change next?")
        facts.isLight -> listOf("Which reading was highest?", "How much did it change?", "Does shade explain the dip?")
        else -> listOf("Which reading was highest?", "How much did it change?", "What can I change next?")
    }
    return concept + data
}

private val personal = Regex("\\b(my|mine|these|this reading|the dip|i got)\\b")

@Composable
internal fun TutorPanel(
    page: LabPage, audio: LabAudio, quiet: Boolean, facts: ExperimentFacts?, model: LocalModel,
    engineOverride: TutorEngine?, onClose: () -> Unit
) {
    val context = LocalContext.current
    val lab = labId(page)
    LaunchedEffect(Unit) { TutorRuntime.prewarm(context) }
    var input by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    val revision = facts?.revision ?: 0
    // Computed from the current facts, so edits, undo, clearing or a different lab always replace an old answer.
    val response = remember(query, revision, lab, engineOverride) {
        if (query.isEmpty()) null else (engineOverride ?: TutorRuntime.load(context)).respond(query, lab, facts)
    }
    val focus = remember { FocusRequester() }
    val hindiNote = (response as? Response.Concept)?.passage?.let { Bilingual.notes[it.id] }
        ?.takeIf { org.plotback.lab.domain.Spoken.hindi }
    val spoken = if (hindiNote != null && response is Response.Concept)
        hindiNote.second + " स्रोत। " + response.passage.citation else response?.let { spokenText(it) }
    LaunchedEffect(response) {
        if (response != null) {
            focus.requestFocus()
            if (!quiet && !audio.touchExploration && spoken != null) audio.read(spoken)
        }
    }
    fun ask(question: String) {
        audio.stop()
        query = question.trim()
        input = query
    }
    Panel {
        Label(tx("Offline lab help"))
        if (org.plotback.lab.domain.Spoken.hindi) {
            Body("हिन्दी या अंग्रेज़ी में पूछें। मूल स्रोत अंग्रेज़ी में हैं।")
        }
        var glossary by remember { mutableStateOf(false) }
        Toggle(tr("Science glossary", "विज्ञान शब्दावली"), glossary) { glossary = it }
        if (glossary) {
            val terms = (engineOverride ?: TutorRuntime.load(context)).glossary(lab)
            if (terms.isEmpty()) Body(tr("No terms here. Try a question below.", "यहाँ शब्द नहीं हैं। नीचे प्रश्न चुनें।"))
            terms.forEach { passage ->
                val word = Bilingual.notes.getValue(passage.id).first
                LinkAction("$word · ${passage.question}") { ask(passage.question) }
            }
        }
        suggestedQuestions(page, facts).forEach { Action(it, false) { ask(it) } }
        OutlinedTextField(input, {
            input = it.take(240)
            query = ""
            audio.stop()
        }, label = { Text(tx("Your question")) }, maxLines = 3, modifier = Modifier.fillMaxWidth())
        Action(tx("Search notes"), enabled = input.isNotBlank()) { ask(input) }
        if (response != null) {
            Column(Modifier.fillMaxWidth().focusRequester(focus).focusable(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (response) {
                    is Response.Concept -> {
                        if (hindiNote != null) Notice(hindiNote.second)
                        Notice(response.passage.text + " Source. " + response.passage.citation + ".")
                        Disclosure(response.passage)
                    }
                    is Response.Data -> {
                        Notice(response.answer.spoken)
                        Text(tx("Evidence"), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                        response.answer.evidence.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        Text("Source. " + response.answer.source, style = MaterialTheme.typography.bodySmall)
                    }
                    is Response.ChooseReadings -> {
                        Notice(response.prompt)
                        response.options.forEach { Action(it.label.replaceFirstChar(Char::uppercase), false) { ask(it.question) } }
                    }
                    is Response.Clarify -> {
                        Notice(response.prompt)
                        response.options.forEach { Action(it.question, false) { ask(it.question) } }
                    }
                    is Response.Unavailable -> Notice(response.message, true)
                    is Response.NoAnswer -> Notice(response.message, true)
                }
            }
            if (spoken != null) Action(tx("Read answer"), false, !quiet) { audio.read(spoken) }
            if (response is Response.Concept) {
                val related = (engineOverride ?: TutorRuntime.load(context)).related(lab, response.passage)
                if (related.isNotEmpty()) Label(tr("Explore next", "आगे जानें"))
                related.forEach { next -> LinkAction(tr("Related · ", "संबंधित · ") + next.question) { ask(next.question) } }
                val observations = if (facts != null && !facts.locked && personal.containsMatchIn(query.lowercase()))
                    facts.readings.take(3).map { "Reading ${it.number}: ${it.shown.toPlainString()} ${facts.spokenUnit}." } else emptyList()
                key(query, revision, lab) {
                    ExplainControl(GroundedContext(query, listOf(response.passage), observations), model, audio, quiet)
                }
            }
        }
        Action(tr("Close help", "सहायता बंद करें"), false) { onClose() }
    }
}

@Composable
private fun Disclosure(p: Passage) {
    val kind = when (p.provenance) {
        Provenance.CURRICULAR -> "Reference fact"
        Provenance.APP -> "How PlotBack works"
        Provenance.ORIGINAL -> "Original teaching example, not from a textbook"
    }
    Text("$kind. ${p.locator}".trim().trimEnd('.') + ".", style = MaterialTheme.typography.bodySmall)
    if (p.url.isNotBlank()) Text("Web address: ${p.url}", style = MaterialTheme.typography.bodySmall)
}

internal fun spokenText(r: Response): String? = when (r) {
    is Response.Concept -> r.passage.text + " Source. " + r.passage.citation + "."
    is Response.Data -> r.answer.spoken + " " + r.answer.source
    is Response.ChooseReadings -> r.prompt
    is Response.Clarify -> r.prompt
    is Response.Unavailable -> r.message
    is Response.NoAnswer -> r.message
}
