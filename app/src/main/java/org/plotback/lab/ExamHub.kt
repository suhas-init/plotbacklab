package org.plotback.lab

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.plotback.lab.curriculum.Bank
import org.plotback.lab.curriculum.Origin
import org.plotback.lab.curriculum.QType
import org.plotback.lab.domain.tx
import org.plotback.lab.domain.DeviceClock
import org.plotback.lab.domain.MonotonicClock
import org.plotback.lab.examcorner.*

internal const val EXAM_DRAFT = "exam-v1"
internal const val EXAM_KIND = "Practice exam"
internal val EXAM_NOTICE get() = tx("Practice only. Official assessment use depends on institutional approval.")

/**
 * Model-side owner of one practice attempt: setup choices, restart-safe drafts, the recogniser, and
 * the saved result. Every change goes through [act], which keeps a version counter for the screen and
 * writes a bounded local snapshot. Nothing here shows keys or rubrics before submission.
 */
internal class ExamHub(private val clock: MonotonicClock = DeviceClock, private val boot: () -> Long = { 0L }) {
    var bank by mutableStateOf(Bank(emptyList(), emptyList(), emptyList(), Origin.NONE))
    var recognizer: Recognizer? = null
    var store: DraftStore? = null
    var onSaveFailed: () -> Unit = {}

    var rev by mutableIntStateOf(0)
        private set
    var attempt: ExamAttempt? = null
        private set
    var timed by mutableStateOf(false)
    var minutes by mutableIntStateOf(20)
    var extra by mutableIntStateOf(0)
    var activityId by mutableStateOf<String?>(null)
    var subject by mutableStateOf<String?>(null)
    var level by mutableStateOf<String?>(null)
    var voiceNote by mutableStateOf("")
    var warning by mutableStateOf("")
    var savedId: String? = null
    var viewing by mutableStateOf<InvestigationDoc?>(null)
    var discardAsked by mutableStateOf(false)

    val inProgress: Boolean get() { rev; return attempt?.stage.let { it != null && it != Stage.INTRO && it != Stage.SUBMITTED } }
    val stage: Stage? get() { rev; return attempt?.stage }

    val questionIds get() = bank.questions.filter { q ->
        val a = bank.activity(q.activityId)
        (activityId == null || q.activityId == activityId) && (subject == null || a?.subject == subject) && (level == null || a?.level == level)
    }.map { it.id }

    private fun bump() { rev++ }

    private fun persist() {
        val json = attempt?.snapshot().orEmpty()
        val s = store ?: return
        val ok = if (json.isEmpty()) { s.delete(EXAM_DRAFT); true } else s.write(EXAM_DRAFT, json)
        if (!ok) onSaveFailed()
    }

    /** Runs one change, then refreshes the screen and the saved draft. Cancels listening if it ended. */
    fun <T> act(block: (ExamAttempt) -> T): T? {
        val a = attempt ?: return null
        val result = block(a)
        if (a.stage != Stage.LISTENING) { recognizer?.cancel(); commandListening = false }
        bump(); persist()
        return result
    }

    /** Swaps the question text when the language changes. Answers are keyed by question id, so they carry over. */
    fun useBank(next: Bank) {
        val a = attempt
        val json = if (a != null && a.stage != Stage.SUBMITTED) { interrupt(); attempt?.snapshot().orEmpty() } else ""
        bank = next
        if (json.isNotEmpty()) ExamAttempt.restore(json, next, clock, boot)?.let { attempt = it; bump() }
    }

    fun begin(): Boolean {
        viewing = null
        val a = ExamAttempt.newAttempt(bank, ExamConfig(timed, minutes, if (timed) extra else 0), questionIds, clock, boot) ?: return false
        attempt = a
        savedId = null
        voiceNote = ""; warning = ""
        act { it.start() }
        return true
    }

    /** Throws the whole attempt away. Only reachable from an explicit, confirmed action. */
    fun discard() {
        recognizer?.cancel()
        attempt = null; viewing = null; savedId = null; discardAsked = false; voiceNote = ""; warning = ""
        store?.delete(EXAM_DRAFT)
        bump()
    }

    fun interrupt() {
        val a = attempt ?: return
        if (a.stage == Stage.INTRO || a.stage == Stage.SUBMITTED || a.stage == Stage.INTERRUPTED) return
        act { it.interrupt() }
    }

    /** Called once after the bank is known. Restores an unfinished attempt as paused. */
    fun restore() {
        if (attempt != null) return
        val json = store?.read(EXAM_DRAFT) ?: return
        val restored = ExamAttempt.restore(json, bank, clock, boot)
        if (restored == null) {
            warning = tr("Could not restore practice. Its file was kept.", "अभ्यास नहीं खुला। फ़ाइल सुरक्षित है।")
            return
        }
        attempt = restored
        bump()
    }

    /** Starts one listening turn. The caller has already stopped speech and checked permission. */
    fun dictate() {
        val engine = recognizer
        val a = attempt ?: return
        if (engine == null) { voiceNote = VoiceSupport.NO_ENGINE.say; bump(); return }
        val support = engine.support()
        if (support != VoiceSupport.READY) { voiceNote = support.say; bump(); return }
        val question = a.currentId
        val turn = act { it.startListening() } ?: run { voiceNote = tx("Listen to the question first, then answer."); bump(); return }
        voiceNote = ""
        engine.listen(
            { text, confidence -> act { it.onHeard(turn, question, text, confidence) } },
            { why -> act { it.onListenFailed(turn, question, why) } })
    }

    /** True while one spoken command is being listened for. Never true while an answer is being dictated. */
    var commandListening by mutableStateOf(false)
        private set
    var commandNote by mutableStateOf("")
        private set

    /**
     * Listens once for a navigation command (English only). A command is only accepted while the same question is still
     * open, and submitting is never a command. Anything else that is heard is reported and ignored, never stored as an answer.
     */
    fun listenForCommand() {
        val engine = recognizer
        val a = attempt ?: return
        if (a.stage != Stage.QUESTION || commandListening) return
        if (engine == null) { commandNote = VoiceSupport.NO_ENGINE.say; bump(); return }
        val support = engine.support()
        if (support != VoiceSupport.READY) { commandNote = support.say; bump(); return }
        val question = a.currentId
        commandNote = ""; commandListening = true; bump()
        engine.listen({ text, _ ->
            commandListening = false
            val now = attempt
            if (now == null || now.stage != Stage.QUESTION || now.currentId != question) { bump(); return@listen }
            when (VoiceCommands.parse(text, now.stage)) {
                VoiceCommands.Command.REPEAT -> { commandNote = tx("Command: repeat."); act { it.repeat() } }
                VoiceCommands.Command.SKIP -> { commandNote = tx("Command: skip."); act { it.skip() } }
                VoiceCommands.Command.BACK -> { commandNote = tx("Command: previous."); act { it.previous() } }
                VoiceCommands.Command.NEXT -> { commandNote = tx("Command: next."); act { it.next() } }
                VoiceCommands.Command.REVIEW -> { commandNote = tx("Command: review."); act { it.review() } }
                VoiceCommands.Command.TIME_LEFT -> { warning = now.timeLeftSpoken(); bump() }
                else -> { commandNote = tx("I heard \"%s\". That is not a command. Nothing was changed.", text.take(60)); bump() }
            }
        }, { _ ->
            commandListening = false
            commandNote = tx("I could not hear a command. Use the buttons, or try again.")
            bump()
        })
    }

    fun stopCommand() { recognizer?.cancel(); commandListening = false; bump() }

    fun permissionDenied() { voiceNote = tx("The microphone is not allowed. Type your answer instead."); bump() }

    /** About once a second. Returns a time warning only when it is safe to speak one. */
    fun tick(safeToSpeak: Boolean): String? {
        val a = attempt ?: return null
        val before = a.stage
        a.tick()
        if (a.stage != before) { act { } }
        if (safeToSpeak && a.stage in setOf(Stage.QUESTION, Stage.CONFIRMING, Stage.REVIEW)) {
            a.pendingWarning()?.let { warning = it; return it }
        }
        return null
    }

    // ---- Result document ----------------------------------------------------------------------

    fun toDoc(): InvestigationDoc? {
        val result = attempt?.result() ?: return null
        val rows = result.items.map { item ->
            val v = item.view
            val verdict = when {
                !item.answered -> tx("Not answered.")
                item.correct == true -> tx("Correct.")
                item.correct == false -> tx("Not correct.")
                else -> tx("Written answer for teacher review.")
            }
            val rubric = if (item.rubric.isEmpty()) "" else tx(" Teacher rubric: %s", item.rubric.joinToString(" "))
            StudyRow(tx("Question %s", v.number), v.number.toDouble(), if (item.correct == true) 1.0 else 0.0,
                tx("%s My answer: %s. %s %s%s", v.prompt, item.answerText, verdict, item.explanation, rubric).take(900),
                tx(bank.origin.label))
        }
        val title = tx("Practice exam · %s of %s correct", result.correct, result.closed)
        return InvestigationDoc.fromStudy(savedId, title, EXAM_KIND, tx("Practice exam"), "marks", true, rows, null, emptyList(),
            EXAM_NOTICE, tx("%s of %s closed correct, %s written, %s unanswered · %s", result.correct, result.closed, result.spoken, result.unanswered, tx(bank.origin.label)))
    }

    fun readback(): String {
        viewing?.let { return "${it.title}. ${it.summaryLine}. $EXAM_NOTICE" }
        val a = attempt ?: return tx("Practise an exam. %s Choose untimed or timed practice, then begin.", EXAM_NOTICE)
        return when (a.stage) {
            Stage.INTRO -> tx("Practice is ready to begin.")
            Stage.QUESTION, Stage.CONFIRMING, Stage.LISTENING ->
                tx("Question %s of %s. %s", a.view.number, a.total, a.view.utterances.joinToString(" "))
            Stage.REVIEW -> tx("Review. %s of %s answered.", a.total - a.unansweredCount(), a.total)
            Stage.TIME_UP -> tx("Time is up. Review and submit.")
            Stage.INTERRUPTED -> tx("Practice paused. Choose resume.")
            Stage.SUBMITTED -> tx("Practice submitted.")
        }
    }

    fun location(): String = when {
        viewing != null -> tx("Saved practice exam")
        else -> when (val s = attempt?.stage) {
            null, Stage.INTRO -> tx("Practise an exam")
            Stage.REVIEW -> tx("Practice exam · review")
            Stage.SUBMITTED -> tx("Practice exam · results")
            Stage.INTERRUPTED -> tx("Practice exam · paused")
            Stage.TIME_UP -> tx("Practice exam · time up")
            else -> tx("Practice exam · question %s", attempt?.view?.number)
        }
    }

    val hasSpoken get() = bank.questions.any { it.type == QType.SPOKEN }
}
