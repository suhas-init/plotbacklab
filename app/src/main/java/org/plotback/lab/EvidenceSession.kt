package org.plotback.lab

import androidx.compose.runtime.*
import org.plotback.lab.domain.*

internal enum class EvidenceStep(val title: String) {
    GRAPH("Notebook"), EDIT("Edit notebook"), VIVA("Short viva"), RESULT("Viva result"), REPEAT("Repeat measurement")
}

/** Everything needed to reopen an evidence notebook exactly as it was left. */
internal data class EvidenceSnapshot(
    val title: String, val practice: Boolean, val source: List<EvidencePoint>,
    val entries: List<Double>, val revisions: List<Pair<Int, Double>>,
    val selected: Int, val step: EvidenceStep, val answers: List<VivaAnswer>,
    val savedId: String?
)

/** Recorded parts of a saved investigation that are shown as read-only history. */
internal data class SavedTrail(
    val prediction: String?, val conclusionChoice: String?, val conclusionReason: String?,
    val conclusionSubmitted: Boolean, val explanation: String, val peer: List<StoredPeer>
)

internal class EvidenceBook private constructor(
    val title: String,
    val source: List<EvidencePoint>,
    initial: List<Double>,
    val practice: Boolean
) {
    companion object {
        fun fromLight(readings: List<Mark>): EvidenceBook {
            require(readings.isNotEmpty())
            val source = readings.map {
                EvidencePoint(it.point.y, if (it.capture == null) "Missing sensor time." else it.capture.warning)
            }
            return EvidenceBook("Saved light readings", source, source.map { requireNotNull(it.lux) }, false)
        }

        fun practiceSet() = listOf(12.0, 120.0, null).shuffled().mapIndexed { index, middle ->
            EvidenceBook("Practice ${index + 1} of 3",
                listOf(EvidencePoint(120.0), EvidencePoint(middle), EvidencePoint(120.0)),
                listOf(120.0, 12.0, 120.0), true)
        }

        fun restore(snapshot: EvidenceSnapshot): EvidenceBook {
            val book = EvidenceBook(snapshot.title, snapshot.source, snapshot.entries, snapshot.practice)
            book.revisions = snapshot.revisions
            book.selected = snapshot.selected
            book.step = snapshot.step
            book.answers = snapshot.answers
            book.savedId = snapshot.savedId
            return book
        }
    }

    val view = Exploration().apply { comparison = true }
    val draft = Draft()
    var step by mutableStateOf(EvidenceStep.GRAPH)
        private set
    var selected by mutableIntStateOf(if (practice) 1 else source.lastIndex)
        private set
    var entries by mutableStateOf(initial)
        private set
    private var revisions by mutableStateOf(emptyList<Pair<Int, Double>>())
    val canUndo get() = revisions.isNotEmpty()
    var answers by mutableStateOf(emptyList<VivaAnswer>())
        private set
    var choice by mutableStateOf<Decision?>(null)
    var reason by mutableStateOf<Reason?>(null)
    /** Identifier of the durable copy, once this notebook has been saved or reopened. */
    var savedId by mutableStateOf<String?>(null)
    /** Durable investigation title, shown in the saved list and renameable there. */
    var savedTitle by mutableStateOf<String?>(null)
    /** Original session parts attached when this notebook was reopened from storage. */
    var trail by mutableStateOf<SavedTrail?>(null)
    var notice by mutableStateOf("")
        private set

    val current get() = source[selected]
    val comparison get() = current.compare(entries[selected])
    val graph get() = Series(Quantity.LIGHT, entries.mapIndexed { index, value ->
        Mark(index, "Reading ${index + 1}", Point(index + 1.0, value))
    }, source.mapNotNull { it.lux?.let { lux -> Point(0.0, lux) } })

    fun select(index: Int) {
        if (step != EvidenceStep.GRAPH || index !in entries.indices) return
        selected = index
        notice = ""
    }

    fun edit() {
        draft.reset(entries[selected].number())
        step = EvidenceStep.EDIT
    }

    val draftLux get() = coordinate(draft.text)?.takeIf {
        it >= 0 && it == it.measured().toDouble()
    }

    private fun revise(value: Double) {
        if (value == entries[selected]) return
        revisions = revisions + (selected to entries[selected])
        entries = entries.toMutableList().apply { set(selected, value) }
    }

    fun saveEdit() {
        if (step != EvidenceStep.EDIT) return
        revise(draftLux ?: return)
        review()
        notice = "Saved reading ${selected + 1} in the notebook."
    }

    fun undo() {
        if (!canUndo || step != EvidenceStep.GRAPH) return
        val (index, value) = revisions.last()
        revisions = revisions.dropLast(1)
        selected = index
        entries = entries.toMutableList().apply { set(index, value) }
        notice = "Edit undone. Reading ${index + 1}. $comparison"
    }

    fun beginViva() {
        if (step != EvidenceStep.GRAPH || (practice && selected != 1)) return
        choice = null
        reason = null
        step = EvidenceStep.VIVA
    }

    fun submit() {
        if (step != EvidenceStep.VIVA) return
        val answer = VivaAnswer(selected, entries[selected], current, choice ?: return, reason ?: return)
        answers = answers + answer
        step = EvidenceStep.RESULT
    }

    fun correct() {
        if (step != EvidenceStep.RESULT) return
        val answer = answers.last()
        if (!answer.justified || answer.decision != Decision.CORRECT) return
        revise(requireNotNull(current.lux))
        review()
        notice = "Corrected reading ${selected + 1} in the notebook."
    }

    fun beginRepeat() {
        if (step != EvidenceStep.RESULT) return
        val answer = answers.last()
        if (!answer.justified || answer.decision != Decision.REPEAT || answer.repeatLux != null) return
        step = EvidenceStep.REPEAT
    }

    fun reviewResult() {
        if (step == EvidenceStep.REPEAT) step = EvidenceStep.RESULT
    }

    fun recordRepeat(lux: Double) {
        if (step != EvidenceStep.REPEAT || !lux.isFinite() || lux < 0) return
        answers = answers.dropLast(1) + answers.last().copy(repeatLux = lux)
        step = EvidenceStep.RESULT
    }

    fun review() {
        notice = ""
        step = EvidenceStep.GRAPH
    }

    fun snapshot() = EvidenceSnapshot(title, practice, source, entries, revisions,
        selected, step, answers, savedId)

    fun summary(): String {
        val point = "Reading ${selected + 1}. $comparison"
        return "$title. " + when (step) {
            EvidenceStep.GRAPH -> "$point Compare the notebook with the source and start the viva."
            EvidenceStep.EDIT -> "Edit reading ${selected + 1}. Draft ${draft.text} lux."
            EvidenceStep.VIVA -> "$point Keep, correct or repeat? Choose a reason."
            EvidenceStep.RESULT -> answers.last().summary()
            EvidenceStep.REPEAT -> "Repeat reading ${selected + 1} under the same conditions. Save a new observation."
        }
    }
}

internal fun VivaAnswer.summary() = "Reading ${index + 1}. ${source.compare(entry)} " +
    "You chose ${decision.label}. ${reason.label} " +
    (if (justified) "Supported. " else "Review your answer. ") + explanation +
    (repeatLux?.let { " New observation ${it.measured()} lux." } ?: "")

internal class EvidenceSession {
    var practice = EvidenceBook.practiceSet()
        private set
    var live by mutableStateOf<EvidenceBook?>(null)
        internal set
    var current by mutableStateOf<EvidenceBook?>(null)
    var peer by mutableStateOf<PeerBook?>(null)
    private var snapshot = emptyList<Mark>()

    val location get() = peer?.let { "${it.title} · ${it.step.title}" }
        ?: current?.let { "${it.title} · ${it.step.title}" } ?: LabPage.EVIDENCE.title
    fun summary() = peer?.summary()
        ?: current?.summary() ?: "Evidence Challenge. Use saved light readings or choose a practice notebook."
    fun hasNewReadings(values: List<Mark>) = values.isNotEmpty() && values != snapshot

    fun startLive(values: List<Mark>) {
        snapshot = values.toList()
        live = EvidenceBook.fromLight(snapshot)
        current = live
    }

    fun back() {
        peer?.let { flow ->
            if (flow.back()) peer = null
            return
        }
        val book = current ?: return
        when (book.step) {
            EvidenceStep.GRAPH -> current = null
            EvidenceStep.REPEAT -> book.reviewResult()
            else -> book.review()
        }
    }

    fun clear() {
        current = null
        live = null
        peer = null
        snapshot = emptyList()
        practice = EvidenceBook.practiceSet()
    }
}
