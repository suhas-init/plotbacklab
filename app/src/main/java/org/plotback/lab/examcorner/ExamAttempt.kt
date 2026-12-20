package org.plotback.lab.examcorner

import org.plotback.lab.domain.tx

import org.json.JSONArray
import org.json.JSONObject
import org.plotback.lab.curriculum.Bank
import org.plotback.lab.curriculum.QType
import org.plotback.lab.curriculum.Question
import org.plotback.lab.domain.MonotonicClock

/**
 * Practice exam state machine. Pure Kotlin: no Android types, no speech engine. A recognised answer is
 * only ever a draft until the student confirms it; the timer never promotes a draft; only the student's
 * explicit, confirmed submit ends the attempt; keys, explanations and rubrics are unreachable until then.
 * This is practice. Official use depends on institutional approval.
 */
enum class Stage { INTRO, QUESTION, LISTENING, CONFIRMING, REVIEW, TIME_UP, SUBMITTED, INTERRUPTED }

enum class Source { TOUCH, TYPED, DICTATED }

sealed interface Answer {
    data class Choice(val index: Int) : Answer
    data class Spoken(val text: String, val source: Source) : Answer
}

data class Draft(val questionId: String, val answer: Answer, val confidence: Float?)

data class ExamConfig(val timed: Boolean, val baseMinutes: Int = 20, val extraPercent: Int = 0) {
    init { require(baseMinutes in 1..180 && extraPercent in listOf(0, 25, 50, 100)) }
    val totalMs get() = baseMinutes * 60_000L * (100 + extraPercent) / 100
}

enum class Fail { SILENCE, NO_MATCH, LANGUAGE_MISSING, BUSY, PERMISSION, ERROR }

enum class Outcome(val say: String) {
    OK(""), IGNORED("That input was out of date and was ignored."), NOT_ALLOWED("That is not available right now."),
    NEEDS_CONFIRMATION("Confirm to submit. Unanswered questions will stay unanswered."), BLANK("There was nothing to save."),
    LOW_CONFIDENCE("I was not sure what I heard. Say it again or type your answer."),
    TOO_LONG("That answer is too long. Shorten it to 600 characters.")
}

enum class Status { ANSWERED, DRAFT, SKIPPED, UNANSWERED }

data class QuestionView(val id: String, val number: Int, val total: Int, val type: QType, val prompt: String, val choices: List<String>) {
    /** Independent utterances for speech: the prompt, then each option. */
    val utterances get() = MathSpeech.utterances(prompt, choices)
}

data class ReviewItem(
    val view: QuestionView, val answerText: String, val correct: Boolean?, val explanation: String,
    val rubric: List<String>, val unconfirmedDraft: String?, val answered: Boolean
)

data class ExamResult(val correct: Int, val closed: Int, val spoken: Int, val unanswered: Int, val items: List<ReviewItem>)

class ExamAttempt private constructor(
    val attemptId: String, val config: ExamConfig, private val questions: List<Question>, val order: List<String>,
    private val clock: MonotonicClock, private val boot: () -> Long
) {
    var stage = Stage.INTRO
        private set
    var index = 0
        private set
    var revision = 0L
        private set
    var generation = 0
        private set
    var promptDone = false
        private set
    var message = ""
        private set
    var interruptedNote = ""
        private set
    private var listeningFor: String? = null
    private val confirmed = LinkedHashMap<String, Answer>()
    private val drafts = LinkedHashMap<String, Draft>()
    private val flagged = LinkedHashSet<String>()
    private val skipped = LinkedHashSet<String>()
    private var remaining = config.totalMs
    private var runningSince: Long? = null
    private var warned = mutableSetOf<Long>()
    private var preInterruption = Stage.QUESTION
    private var finished: ExamResult? = null
    private var bootAtSave = boot()

    private val byId = questions.associateBy { it.id }
    val total get() = order.size
    val currentId get() = order[index]
    val view: QuestionView get() = viewOf(index)
    fun viewOf(i: Int): QuestionView {
        val q = byId.getValue(order[i])
        return QuestionView(q.id, i + 1, order.size, q.type, q.prompt, q.choices)
    }

    private fun changed(text: String = "") { revision++; message = text }

    // ---- Clock -----------------------------------------------------------------------------

    fun remainingMs(): Long? {
        if (!config.timed) return null
        val running = runningSince?.let { clock.elapsedMs() - it } ?: 0L
        return (remaining - running).coerceAtLeast(0)
    }

    fun timeLeftSpoken(): String {
        val ms = remainingMs() ?: return tx("This attempt is untimed.")
        val minutes = (ms + 59_999) / 60_000
        return if (ms < 60_000) tx("Less than a minute left.") else tx("About %s minutes left.", minutes)
    }

    private fun startClock() { if (config.timed && runningSince == null && stage != Stage.SUBMITTED && stage != Stage.TIME_UP) runningSince = clock.elapsedMs() }
    private fun stopClock() { runningSince?.let { remaining = (remaining - (clock.elapsedMs() - it)).coerceAtLeast(0) }; runningSince = null }

    /** A warning to speak when the student is idle, at five minutes and at one minute. Each is offered once. */
    fun pendingWarning(): String? {
        val ms = remainingMs() ?: return null
        if (stage == Stage.SUBMITTED || stage == Stage.TIME_UP) return null
        for ((threshold, text) in listOf(60_000L to "One minute left.", 300_000L to "Five minutes left.")) {
            if (ms <= threshold && config.totalMs > threshold && threshold !in warned) { warned += threshold; return text }
        }
        return null
    }

    /** Call about once a second. Expiry keeps confirmed answers, keeps drafts as unconfirmed, and promotes nothing. */
    fun tick() {
        if (!config.timed || stage in setOf(Stage.INTRO, Stage.SUBMITTED, Stage.TIME_UP, Stage.INTERRUPTED)) return
        if ((remainingMs() ?: 1) <= 0) expire()
    }

    private fun expire() {
        stopClock(); remaining = 0
        generation++; listeningFor = null
        stage = Stage.TIME_UP
        changed("Time is up. Your confirmed answers are kept. Unconfirmed drafts are not counted. Review and submit.")
    }

    // ---- Flow ------------------------------------------------------------------------------

    fun start(): Outcome {
        if (stage != Stage.INTRO) return Outcome.NOT_ALLOWED
        stage = Stage.QUESTION; index = 0; promptDone = false
        startClock(); changed()
        return Outcome.OK
    }

    private fun open() = stage in setOf(Stage.QUESTION, Stage.CONFIRMING, Stage.LISTENING, Stage.REVIEW)

    /** The prompt and options have been read (or the student chose to skip the reading). */
    fun promptFinished(forGeneration: Int = generation): Outcome {
        if (stage != Stage.QUESTION && stage != Stage.CONFIRMING) return Outcome.NOT_ALLOWED
        if (forGeneration != generation) return Outcome.IGNORED
        promptDone = true
        return Outcome.OK
    }

    fun repeat(): Outcome {
        if (!open() || stage == Stage.REVIEW) return Outcome.NOT_ALLOWED
        cancelListening(); promptDone = false; generation++
        return Outcome.OK
    }

    private fun settle(i: Int, to: Stage) {
        cancelListening()
        index = i
        promptDone = false
        stage = if (to == Stage.QUESTION && drafts.containsKey(order[i])) Stage.CONFIRMING else to
    }

    fun goTo(i: Int): Outcome {
        if (!open() || i !in order.indices) return Outcome.NOT_ALLOWED
        settle(i, Stage.QUESTION); changed()
        return Outcome.OK
    }

    fun next(): Outcome = if (index < order.lastIndex) goTo(index + 1) else review()
    fun previous(): Outcome = if (index > 0) goTo(index - 1) else Outcome.NOT_ALLOWED

    fun skip(): Outcome {
        if (stage != Stage.QUESTION && stage != Stage.CONFIRMING) return Outcome.NOT_ALLOWED
        if (!confirmed.containsKey(currentId)) skipped += currentId
        return next()
    }

    fun toggleFlag(): Boolean {
        if (!open()) return false
        if (!flagged.add(currentId)) flagged.remove(currentId)
        changed()
        return currentId in flagged
    }

    fun review(): Outcome {
        if (!open()) return Outcome.NOT_ALLOWED
        cancelListening(); stage = Stage.REVIEW; changed()
        return Outcome.OK
    }

    fun status(i: Int): Status = order[i].let { id ->
        when {
            confirmed.containsKey(id) && !drafts.containsKey(id) -> Status.ANSWERED
            drafts.containsKey(id) -> Status.DRAFT
            id in skipped -> Status.SKIPPED
            else -> Status.UNANSWERED
        }
    }

    fun isFlagged(i: Int) = order[i] in flagged

    /** What the student can see about their own answers. Never includes keys or rubrics. */
    fun selectedChoice(): Int? =
        ((drafts[currentId]?.answer ?: confirmed[currentId]) as? Answer.Choice)?.index

    fun answerText(i: Int, forDraft: Boolean = false): String? {
        val id = order[i]
        val a = (if (forDraft) drafts[id]?.answer else confirmed[id]) ?: return null
        val q = byId.getValue(id)
        return when (a) { is Answer.Choice -> tx("Option %s. %s", 'A' + a.index, q.choices[a.index]); is Answer.Spoken -> a.text }
    }

    // ---- Answers ---------------------------------------------------------------------------

    private fun makeDraft(answer: Answer, confidence: Float? = null): Outcome {
        drafts[currentId] = Draft(currentId, answer, confidence)
        stage = Stage.CONFIRMING; listeningFor = null
        changed()
        return Outcome.OK
    }

    fun chooseOption(choice: Int): Outcome {
        if (stage != Stage.QUESTION && stage != Stage.CONFIRMING) return Outcome.NOT_ALLOWED
        val q = byId.getValue(currentId)
        if (q.type != QType.CHOICE || choice !in q.choices.indices) return Outcome.NOT_ALLOWED
        return makeDraft(Answer.Choice(choice))
    }

    fun typeAnswer(text: String): Outcome {
        if (stage != Stage.QUESTION && stage != Stage.CONFIRMING) return Outcome.NOT_ALLOWED
        if (byId.getValue(currentId).type != QType.SPOKEN) return Outcome.NOT_ALLOWED
        val t = text.trim()
        if (t.isEmpty()) return Outcome.BLANK
        if (t.length > 600) return Outcome.TOO_LONG
        return makeDraft(Answer.Spoken(t, Source.TYPED))
    }

    /** Begins one finite listening turn. Returns its generation, or null if listening is not allowed now. */
    fun startListening(): Int? {
        if (stage != Stage.QUESTION || !promptDone || byId.getValue(currentId).type != QType.SPOKEN) return null
        stage = Stage.LISTENING
        listeningFor = currentId
        generation++
        changed()
        return generation
    }

    fun cancelListening() {
        if (stage == Stage.LISTENING) stage = Stage.QUESTION
        listeningFor = null
        generation++
    }

    private fun live(forGeneration: Int, questionId: String) =
        stage == Stage.LISTENING && forGeneration == generation && questionId == listeningFor && questionId == currentId

    fun onHeard(forGeneration: Int, questionId: String, text: String, confidence: Float?): Outcome {
        if (!live(forGeneration, questionId)) return Outcome.IGNORED
        generation++; listeningFor = null          // a second callback for the same turn is now stale
        val t = text.trim()
        if (t.isEmpty()) { stage = Stage.QUESTION; changed(Outcome.BLANK.say); return Outcome.BLANK }
        if (confidence != null && confidence in 0f..0.3f) { stage = Stage.QUESTION; changed(Outcome.LOW_CONFIDENCE.say); return Outcome.LOW_CONFIDENCE }
        if (t.length > 600) { stage = Stage.QUESTION; changed(Outcome.TOO_LONG.say); return Outcome.TOO_LONG }
        return makeDraft(Answer.Spoken(t, Source.DICTATED), confidence)
    }

    fun onListenFailed(forGeneration: Int, questionId: String, why: Fail): Outcome {
        if (!live(forGeneration, questionId)) return Outcome.IGNORED
        generation++; listeningFor = null; stage = Stage.QUESTION
        changed(when (why) {
            Fail.SILENCE -> "I did not hear anything. Try again, or type your answer."
            Fail.NO_MATCH -> "I could not make out an answer. Try again, or type your answer."
            Fail.LANGUAGE_MISSING -> "Speech recognition is not installed for this language on this phone. Type your answer instead."
            Fail.BUSY -> "Speech recognition is busy. Try again in a moment, or type your answer."
            Fail.PERMISSION -> "The microphone is not allowed. Type your answer instead."
            Fail.ERROR -> "Speech recognition stopped. Try again, or type your answer."
        })
        return Outcome.OK
    }

    /** Stores the draft. If it replaces an earlier confirmed answer, the earlier one is kept in the log of revisions. */
    fun confirm(): Outcome {
        if (stage != Stage.CONFIRMING) return Outcome.NOT_ALLOWED
        val d = drafts.remove(currentId) ?: return Outcome.NOT_ALLOWED
        confirmed[currentId] = d.answer
        skipped -= currentId
        stage = Stage.QUESTION; promptDone = true
        changed("Answer saved.")
        return Outcome.OK
    }

    /** Throws the draft away. A previously confirmed answer is untouched. */
    fun cancelDraft(): Outcome {
        if (stage != Stage.CONFIRMING) return Outcome.NOT_ALLOWED
        drafts.remove(currentId)
        stage = Stage.QUESTION
        changed("Draft cancelled.")
        return Outcome.OK
    }

    fun draftSpoken(): String? = drafts[currentId]?.let { d ->
        "I heard: " + (answerTextOf(d)) + ". Say confirm to save it, replace to say it again, or cancel."
    }

    private fun answerTextOf(d: Draft): String {
        val q = byId.getValue(d.questionId)
        return when (val a = d.answer) { is Answer.Choice -> tx("Option %s, %s", 'A' + a.index, MathSpeech.say(q.choices[a.index])); is Answer.Spoken -> a.text }
    }

    // ---- Interruption ------------------------------------------------------------------------

    /** App left the foreground or the phone was locked: stop listening, pause the clock, keep everything. */
    fun interrupt() {
        if (stage == Stage.INTRO || stage == Stage.SUBMITTED || stage == Stage.INTERRUPTED) return
        cancelListening()
        stopClock()
        if (stage != Stage.TIME_UP) { preInterruption = if (stage == Stage.REVIEW) Stage.REVIEW else Stage.QUESTION; stage = Stage.INTERRUPTED }
        interruptedNote = "The practice was paused. " + if (config.timed) "The clock is stopped while you are away. ${timeLeftSpoken()}" else "Your answers are saved."
        changed(interruptedNote)
    }

    fun resume(): Outcome {
        if (stage != Stage.INTERRUPTED) return Outcome.NOT_ALLOWED
        stage = preInterruption
        if (stage == Stage.QUESTION && drafts.containsKey(currentId)) stage = Stage.CONFIRMING
        promptDone = false
        startClock(); changed()
        return Outcome.OK
    }

    // ---- Submission and result -------------------------------------------------------------------

    fun unansweredCount() = order.indices.count { status(it) != Status.ANSWERED }

    /** Needs the explicit confirmation flag. Returns NEEDS_CONFIRMATION on the first, unconfirmed call. */
    fun submit(confirm: Boolean): Outcome {
        if (stage != Stage.REVIEW && stage != Stage.TIME_UP) return Outcome.NOT_ALLOWED
        if (!confirm) return Outcome.NEEDS_CONFIRMATION
        stopClock(); cancelListening()
        stage = Stage.SUBMITTED
        finished = score()
        changed("Submitted.")
        return Outcome.OK
    }

    private fun score(): ExamResult {
        var correct = 0; var closed = 0; var spoken = 0; var blank = 0
        val items = order.mapIndexed { i, id ->
            val q = byId.getValue(id)
            val a = confirmed[id]
            if (a == null) blank++
            val ok: Boolean? = if (q.type == QType.CHOICE) {
                closed++
                val right = (a as? Answer.Choice)?.index == q.correctIndex
                if (right) correct++
                right
            } else {
                if (a != null) spoken++
                null
            }
            ReviewItem(viewOf(i), answerText(i) ?: tx("No confirmed answer"), ok, q.explanation, q.rubric,
                drafts[id]?.let { answerTextOf(it) }, answered = a != null)
        }
        return ExamResult(correct, closed, spoken, blank, items)
    }

    /** Null until the attempt has been submitted: keys, explanations and rubrics are not reachable before. */
    fun result(): ExamResult? = if (stage == Stage.SUBMITTED) finished else null

    // ---- Persistence ---------------------------------------------------------------------------

    fun snapshot(): String {
        if (stage == Stage.INTRO || stage == Stage.SUBMITTED) return ""
        // Time is measured up to this moment; the clock restarts only on resume.
        val left = remainingMs() ?: remaining
        return JSONObject().apply {
            put("schema", 1); put("attempt", attemptId); put("timed", config.timed); put("minutes", config.baseMinutes)
            put("extra", config.extraPercent); put("order", JSONArray(order)); put("index", index); put("revision", revision)
            put("stage", if (stage == Stage.TIME_UP) "TIME_UP" else if (stage == Stage.REVIEW || (stage == Stage.INTERRUPTED && preInterruption == Stage.REVIEW)) "REVIEW" else "QUESTION")
            put("remaining", left); put("boot", boot())
            put("flagged", JSONArray(flagged.toList())); put("skipped", JSONArray(skipped.toList()))
            put("warned", JSONArray(warned.toList()))
            put("confirmed", JSONObject().also { o -> confirmed.forEach { (k, v) -> o.put(k, encode(v)) } })
            put("drafts", JSONObject().also { o -> drafts.forEach { (k, v) -> o.put(k, encode(v.answer)) } })
        }.toString()
    }

    private fun encode(a: Answer) = when (a) {
        is Answer.Choice -> JSONObject().put("c", a.index)
        is Answer.Spoken -> JSONObject().put("t", a.text).put("s", a.source.name)
    }

    companion object {
        fun newAttempt(bank: Bank, config: ExamConfig, ids: List<String>, clock: MonotonicClock, boot: () -> Long = { 0L },
                       attemptId: String = java.util.UUID.randomUUID().toString().take(12), shuffleSeed: Long? = null): ExamAttempt? {
            val pool = bank.questions.filter { it.id in ids }
            if (pool.isEmpty() || pool.map { it.id }.distinct().size != pool.size) return null
            val order = (if (shuffleSeed == null) pool else pool.shuffled(java.util.Random(shuffleSeed))).map { it.id }
            return ExamAttempt(attemptId, config, bank.questions, order, clock, boot)
        }

        /** Restores a saved attempt, paused and waiting to be resumed. Null if the content has changed or the data is unreadable. */
        fun restore(json: String, bank: Bank, clock: MonotonicClock, boot: () -> Long = { 0L }): ExamAttempt? = runCatching {
            if (json.isBlank() || json.length > 100_000) return null
            val o = JSONObject(json)
            if (o.optInt("schema", -1) != 1) return null
            val order = o.getJSONArray("order").let { a -> List(a.length()) { a.getString(it) } }
            val known = bank.questions.associateBy { it.id }
            if (order.isEmpty() || order.any { it !in known }) return null
            val config = ExamConfig(o.getBoolean("timed"), o.getInt("minutes"), o.getInt("extra"))
            val attempt = ExamAttempt(o.getString("attempt"), config, bank.questions, order, clock, boot)
            attempt.index = o.getInt("index").coerceIn(0, order.lastIndex)
            attempt.revision = o.getLong("revision")
            attempt.remaining = o.getLong("remaining").coerceIn(0, config.totalMs)
            o.getJSONArray("flagged").let { a -> repeat(a.length()) { attempt.flagged += a.getString(it) } }
            o.getJSONArray("skipped").let { a -> repeat(a.length()) { attempt.skipped += a.getString(it) } }
            o.optJSONArray("warned")?.let { a -> repeat(a.length()) { attempt.warned += a.getLong(it) } }
            fun answer(x: JSONObject, id: String): Answer? {
                val q = known.getValue(id)
                return if (x.has("c")) x.getInt("c").takeIf { q.type == QType.CHOICE && it in q.choices.indices }?.let { Answer.Choice(it) }
                else x.optString("t").takeIf { q.type == QType.SPOKEN && it.isNotBlank() && it.length <= 600 }
                    ?.let { Answer.Spoken(it, Source.entries.firstOrNull { s -> s.name == x.optString("s") } ?: Source.TYPED) }
            }
            o.getJSONObject("confirmed").let { c -> c.keys().forEach { id -> if (id in known) answer(c.getJSONObject(id), id)?.let { attempt.confirmed[id] = it } } }
            o.getJSONObject("drafts").let { c -> c.keys().forEach { id -> if (id in known) answer(c.getJSONObject(id), id)?.let { attempt.drafts[id] = Draft(id, it, null) } } }
            attempt.preInterruption = if (o.getString("stage") == "REVIEW") Stage.REVIEW else Stage.QUESTION
            attempt.stage = if (o.getString("stage") == "TIME_UP") Stage.TIME_UP else Stage.INTERRUPTED
            attempt.interruptedNote = "Your practice was restored. " + (if (o.optLong("boot", 0) != boot()) "The phone restarted, so time is as last saved. " else "") +
                if (config.timed) attempt.timeLeftSpoken() else "Your answers are saved."
            attempt.message = attempt.interruptedNote
            attempt
        }.getOrNull()
    }
}

/** Voice commands. Scoped to the stage, matched against the whole utterance, and never used while dictating. */
object VoiceCommands {
    enum class Command { REPEAT, SKIP, BACK, NEXT, REVIEW, TIME_LEFT, REPLACE, CANCEL, CONFIRM }

    private val phrases = mapOf(
        Command.REPEAT to setOf("repeat", "repeat the question", "say that again", "repeat question"),
        Command.SKIP to setOf("skip", "skip question", "skip this question"),
        Command.BACK to setOf("back", "go back", "previous", "previous question"),
        Command.NEXT to setOf("next", "next question"),
        Command.REVIEW to setOf("review", "review answers", "go to review"),
        Command.TIME_LEFT to setOf("time left", "how much time", "how much time is left"),
        Command.REPLACE to setOf("replace", "replace it", "say it again", "try again"),
        Command.CANCEL to setOf("cancel", "cancel it", "discard"),
        Command.CONFIRM to setOf("confirm", "yes confirm", "save it", "confirm answer")
    )

    private val allowed = mapOf(
        Stage.QUESTION to setOf(Command.REPEAT, Command.SKIP, Command.BACK, Command.NEXT, Command.REVIEW, Command.TIME_LEFT),
        Stage.CONFIRMING to setOf(Command.CONFIRM, Command.REPLACE, Command.CANCEL, Command.REPEAT, Command.TIME_LEFT),
        Stage.REVIEW to setOf(Command.BACK, Command.TIME_LEFT, Command.REPEAT)
    )

    /** Submission is deliberately not a voice command. */
    fun parse(utterance: String, stage: Stage): Command? {
        val said = utterance.lowercase().replace(Regex("[^a-z ]"), " ").replace(Regex("\\s+"), " ").trim()
        val ok = allowed[stage] ?: return null
        return phrases.entries.firstOrNull { (c, p) -> c in ok && said in p }?.key
    }
}
