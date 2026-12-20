package org.plotback.lab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.plotback.lab.domain.*

internal enum class PeerStep(val title: String) {
    INTRO("Pass the phone"), INSPECT("Inspect a reading"), DECIDE("Decide"),
    JUSTIFY("Explain"), SUBMITTED("Review together")
}

/** One completed review by learner B. Prior attempts stay hidden while B is answering. */
internal data class PeerAttempt(
    val index: Int, val entry: Double, val decision: Decision, val reason: Reason,
    val mindChange: String, val supported: Boolean
)

internal data class PeerTrailLine(val label: String, val text: String)

/**
 * Pass-the-phone review. Learner A recorded the readings; learner B hears the graph,
 * inspects one point against the instrument snapshot, decides, gives a reason and
 * answers what would change their mind. B's answers are hidden from the interface
 * (and from accessibility semantics) until B submits. Practice copies are labelled
 * and may carry one labelled teaching edit; live reviews can be saved durably.
 */
internal class PeerBook(
    val notebook: EvidenceBook,
    val practice: Boolean,
    val teachingEdit: Pair<Int, Double>? = null
) {
    var step by mutableStateOf(PeerStep.INTRO)
        private set
    var selected by mutableIntStateOf(-1)
        private set
    var choice by mutableStateOf<Decision?>(null)
    var reason by mutableStateOf<Reason?>(null)
    var mindChange by mutableStateOf<String?>(null)
    val typedMind = Draft()
    var attempts by mutableStateOf(emptyList<PeerAttempt>())
        private set
    var notice by mutableStateOf("")
        internal set

    val title get() = if (practice) "Practice peer copy" else "Peer challenge"
    val entries get() = notebook.entries

    fun stored(): List<StoredPeer> = attempts.map {
        StoredPeer(it.index, it.decision.name, it.reason.name, it.mindChange, it.supported)
    }

    fun begin() {
        if (step == PeerStep.INTRO) {
            step = PeerStep.INSPECT
            notice = ""
        }
    }

    fun inspect(index: Int) {
        if (step != PeerStep.INSPECT || index !in notebook.entries.indices) return
        selected = index
        notice = ""
    }

    fun chooseAnother() {
        if (step == PeerStep.INSPECT) {
            selected = -1
            notice = ""
        }
    }

    fun continueToDecision() {
        if (step == PeerStep.INSPECT && selected >= 0) {
            step = PeerStep.DECIDE
            notice = ""
        }
    }

    fun continueToJustify() {
        if (step != PeerStep.DECIDE) return
        if (choice == null || reason == null) return
        step = PeerStep.JUSTIFY
        notice = ""
    }

    fun submit() {
        if (step != PeerStep.JUSTIFY) return
        val decision = choice ?: return
        val why = reason ?: return
        val entry = notebook.entries[selected]
        val answer = VivaAnswer(selected, entry, notebook.source[selected], decision, why)
        val mind = listOfNotNull(mindChange, typedMind.text.trim().takeIf { it.isNotEmpty() })
            .joinToString(" ")
        attempts = attempts + PeerAttempt(selected, entry, decision, why, mind, answer.justified)
        step = PeerStep.SUBMITTED
        notice = ""
    }

    /** A retry starts a fresh review; earlier attempts stay hidden until B submits again. */
    fun retry() {
        if (step != PeerStep.SUBMITTED) return
        selected = -1
        choice = null
        reason = null
        mindChange = null
        typedMind.reset()
        step = PeerStep.INSPECT
        notice = "New review. Your earlier answer stays hidden until you submit again."
    }

    fun reviewAnother() {
        if (step != PeerStep.SUBMITTED) return
        retry()
    }

    fun back(): Boolean {
        return when (step) {
            PeerStep.INTRO -> true
            PeerStep.INSPECT -> if (selected >= 0) {
                selected = -1
                notice = ""
                false
            } else true
            PeerStep.DECIDE -> {
                step = PeerStep.INSPECT
                notice = ""
                false
            }
            PeerStep.JUSTIFY -> {
                step = PeerStep.DECIDE
                notice = ""
                false
            }
            PeerStep.SUBMITTED -> false
        }
    }

    private val last get() = attempts.lastOrNull()

    /** One specific next step, based on the evidence rather than the chosen answer. */
    fun nextStep(): String {
        val attempt = last ?: return "Choose a reading to inspect."
        val expected = VivaAnswer(attempt.index, attempt.entry, notebook.source[attempt.index],
            attempt.decision, attempt.reason).expected
        return when (expected) {
            Decision.KEEP -> "Repeat reading ${attempt.index + 1} under the same conditions once more. " +
                "If the fresh capture stays close, the notebook value is worth keeping."
            Decision.CORRECT -> "Apply the correction to the notebook copy, then repeat the reading " +
                "to confirm the new value before using it in the graph."
            Decision.REPEAT -> "Repeat reading ${attempt.index + 1} now, under the same conditions, " +
                "and save the new observation as a separate reading."
        }
    }

    /** The evidence trail shown only after learner B submits. */
    fun trail(): List<PeerTrailLine> {
        val lines = ArrayList<PeerTrailLine>()
        if (practice) {
            lines.add(PeerTrailLine("Copy", "Practice copy · example data. One evidence slot is simulated."))
        } else {
            lines.add(PeerTrailLine("Copy", "Live light readings recorded by learner A."))
        }
        teachingEdit?.let { (index, value) ->
            lines.add(PeerTrailLine("Teaching edit",
                "Reading ${index + 1} was changed to ${value.measured()} lux by the teacher before the review. " +
                    "The original recorded value stays in the source."))
        }
        notebook.entries.forEachIndexed { index, entry ->
            val point = notebook.source[index]
            lines.add(PeerTrailLine("Reading ${index + 1}",
                "Notebook ${entry.measured()} lux. " +
                    (point.lux?.let { "Instrument ${it.measured()} lux." } ?: "Instrument value missing.") +
                    (point.warning?.let { " $it" } ?: "")))
        }
        attempts.forEachIndexed { number, attempt ->
            lines.add(PeerTrailLine("Review ${number + 1} · learner B",
                "Inspected reading ${attempt.index + 1}. ${attempt.decision.label}. ${attempt.reason.label} " +
                    (if (attempt.supported) "Supported by the evidence." else "Not supported by the evidence.") +
                    (if (attempt.mindChange.isEmpty()) "" else " Would change mind if: ${attempt.mindChange}")))
        }
        return lines
    }

    fun summary(): String {
        return "$title. " + when (step) {
            PeerStep.INTRO -> "Learner A recorded the readings. Hand the phone to learner B to start."
            PeerStep.INSPECT -> if (selected < 0) "Learner B. Play the graph, then choose a reading to inspect."
            else "Reading ${selected + 1}. " + notebook.comparison
            PeerStep.DECIDE -> "Reading ${selected + 1}. Keep, correct or repeat? Choose the reason."
            PeerStep.JUSTIFY -> "What observation would change your mind? Choose one, or type your own."
            PeerStep.SUBMITTED -> (last?.let { "Review submitted. " +
                (if (it.supported) "Supported by the evidence." else "Check the evidence again.") }
                ?: "") + " Evidence trail revealed."
        } + (if (notice.isEmpty()) "" else " $notice")
    }
}

@Composable
internal fun PeerLab(model: LabModel, audio: LabAudio) {
    val peer = model.evidence.peer ?: return
    val book = peer.notebook
    SourceLabel(if (peer.practice) stringResource(R.string.pe_src_practice, stringResource(R.string.pe_title_practice))
        else stringResource(R.string.pe_src_live))
    when (peer.step) {
        PeerStep.INTRO -> {
            Display(stringResource(R.string.pe_pass))
            Body(stringResource(R.string.pe_intro_a))
            Body(stringResource(R.string.pe_intro_b))
            Body(stringResource(R.string.pe_intro_c))
            if (peer.practice) {
                Label(stringResource(R.string.pe_practice_copy))
                Body(stringResource(R.string.pe_practice_note))
            }
            Notice(peer.notice)
            Action(stringResource(R.string.pe_start), focusKey = "Start learner B review") {
                audio.stop()
                peer.begin()
            }
        }
        PeerStep.INSPECT -> {
            Display(stringResource(R.string.pe_inspect))
            if (peer.selected < 0) {
                Body(stringResource(R.string.pe_hear_first))
                Action(stringResource(R.string.pe_play_graph), false, !model.quiet, focusKey = "Play notebook graph") {
                    audio.playTones(book.graph.frequencies)
                }
                Label(stringResource(R.string.pe_which))
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    book.entries.forEachIndexed { index, _ ->
                        Option(stringResource(R.string.ev_reading, index + 1), peer.selected == index) { peer.inspect(index) }
                    }
                }
            } else {
                Body(stringResource(R.string.pe_reading_cmp, peer.selected + 1, book.comparison))
                Action(stringResource(R.string.pe_play_point), false,
                    book.current.usable && !model.quiet, focusKey = "Play this point, then the source") {
                    val graph = book.graph
                    audio.playTones(listOf(graph.scale.hz(book.entries[peer.selected]),
                        graph.scale.hz(requireNotNull(book.current.lux))))
                }
                PairActions(stringResource(R.string.pe_choose_another), stringResource(R.string.pe_continue_decision),
                    { peer.chooseAnother() }, { peer.continueToDecision() })
            }
            Notice(peer.notice)
        }
        PeerStep.DECIDE -> {
            Display(stringResource(R.string.pe_decide, peer.selected + 1))
            Panel {
                Label(stringResource(R.string.ev_reading, peer.selected + 1))
                Body(book.comparison)
            }
            Label(stringResource(R.string.pe_what_a))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Decision.entries.forEach { decision ->
                    Option(decisionText(decision), peer.choice == decision) { peer.choice = decision }
                }
            }
            Label(stringResource(R.string.ev_what_evidence))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Reason.entries.forEach { reason ->
                    Option(reasonText(reason), peer.reason == reason) { peer.reason = reason }
                }
            }
            Notice(peer.notice)
            Action(stringResource(R.string.pe_continue), enabled = peer.choice != null && peer.reason != null, focusKey = "Continue") {
                peer.continueToJustify()
            }
        }
        PeerStep.JUSTIFY -> {
            Display(stringResource(R.string.pe_mind))
            Body(stringResource(R.string.pe_mind_help))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "A fresh capture under the same conditions that keeps giving the other value." to R.string.pe_m1,
                    "A second person measuring the same spot with another instrument." to R.string.pe_m2,
                    "Nothing here would change my mind." to R.string.pe_m3
                ).forEach { (option, text) ->
                    Option(stringResource(text), peer.mindChange == option) { peer.mindChange = option }
                }
            }
            val optional = stringResource(R.string.pe_optional)
            OutlinedTextField(peer.typedMind.text, {
                peer.typedMind.text = it.take(240)
                audio.stop()
            }, label = { Text(optional) }, maxLines = 3)
            Notice(peer.notice)
            Action(stringResource(R.string.pe_submit), focusKey = "Submit review", enabled = peer.mindChange != null || peer.typedMind.text.isNotBlank()) {
                audio.stop()
                peer.submit()
            }
        }
        PeerStep.SUBMITTED -> {
            val last = peer.attempts.last()
            Display(stringResource(if (last.supported) R.string.pe_ok else R.string.ev_res_bad))
            Notice(stringResource(if (last.supported) R.string.pe_supported_next else R.string.pe_review_next, peer.nextStep()), !last.supported)
            Label(stringResource(R.string.pe_trail))
            peer.trail().forEach { line ->
                Panel {
                    Label(line.label)
                    Body(line.text)
                }
            }
            Action(stringResource(R.string.pe_try_another), focusKey = "Try another review") { audio.stop(); peer.retry() }
            if (!peer.practice) {
                Action(stringResource(if (peer.notebook.savedId == null) R.string.ev_save else R.string.ev_update),
                    focusKey = if (peer.notebook.savedId == null) "Save investigation" else "Update saved copy") {
                    model.savePeerChallenge(peer)
                }
                if (peer.notebook.savedId != null) {
                    Notice(stringResource(R.string.st_saved_note), false)
                    model.lastSavedDoc?.let { doc ->
                        if (doc.id == peer.notebook.savedId) {
                            var exported by remember { mutableStateOf<Boolean?>(null) }
                            ExportAction(doc) { ok -> exported = ok }
                            exported?.let { Notice(stringResource(if (it) R.string.st_exported else R.string.st_export_fail), !it) }
                        }
                    }
                }
                Notice(model.storeNotice, model.storeNotice.isNotEmpty() && model.storeNotice.startsWith("Could"))
            }
        }
    }
    LinkAction(stringResource(R.string.pe_exit)) {
        audio.stop()
        model.evidence.peer = null
        model.focus.name = "Evidence Challenge"
    }
}
