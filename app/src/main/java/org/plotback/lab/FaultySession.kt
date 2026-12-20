package org.plotback.lab

import androidx.compose.runtime.*
import org.json.JSONArray
import org.json.JSONObject
import org.plotback.lab.domain.*

internal enum class FaultMode { LIVE, PRACTICE }

internal enum class FaultStage(private val english: String) {
    WELCOME(en("Start")), SETUP(en("Safe setup")), PREDICT(en("Prediction")), LENGTH(en("Length")), MEASURE(en("Measure")),
    COUNT(en("Count")), WRITE(en("Notebook entry")), CASE(en("Check the record")), TRANSFER(en("New timer reading")),
    GRAPH(en("Graph")), EXPLAIN(en("Your explanation")), DONE(en("Saved")), REVIEW(en("Review"));
    val title: String get() = tx(english)
}

internal enum class CaseStep(private val english: String) {
    MEANING(en("What the number means")), DERIVE(en("Work out one period")), DECIDE(en("Your decision")),
    REASON(en("Your reason")), CONFIDENCE(en("How sure are you")), FEEDBACK(en("Check against the evidence"));
    val title: String get() = tx(english)
}

internal enum class MeasurePhase { READY, COUNTDOWN, TIMING }

/** One committed answer. The first attempt at a record is never overwritten. */
internal data class TrialAttempt(
    val recordId: String, val number: Int, val response: TrialResponse, val grade: TrialGrade,
    val corrected: Double?, val newTrial: String?, val order: Int
)

/**
 * The flagship single-phone investigation: measure, discover a recording error, decide whether
 * to retime, justify, transfer, graph and explain. All state is plain data so it can be saved
 * as a bounded versioned snapshot and restored after process death. Timers are not restored: an
 * interval that was running becomes an interrupted one the learner must repeat.
 */
internal class FaultySession(
    private val clock: MonotonicClock = DeviceClock, boot: () -> Long = { 0L }
) {
    private val timer = IntervalTimer(clock, boot)
    var onChange: (String) -> Unit = {}

    var stage by mutableStateOf(FaultStage.WELCOME)
        private set
    var mode by mutableStateOf<FaultMode?>(null)
        private set
    var seed by mutableLongStateOf(System.nanoTime() and 0xffffff)
        private set
    var prediction by mutableStateOf<String?>(null)
        private set
    var metres by mutableStateOf<Double?>(null)
        private set
    var phase by mutableStateOf(MeasurePhase.READY)
        private set
    var pendingSeconds by mutableStateOf<Double?>(null)
        private set
    var notice by mutableStateOf("")
    var interrupted by mutableStateOf(false)
        private set
    val observations = mutableStateListOf<TimedObservation>()
    val liveRecords = mutableStateListOf<TrialRecord>()
    val liveRecord: TrialRecord? get() = liveRecords.lastOrNull()
    var caseIndex by mutableIntStateOf(0)
        private set
    var caseStep by mutableStateOf(CaseStep.MEANING)
        private set
    val attempts = mutableStateListOf<TrialAttempt>()
    val lengthDraft = Draft()
    val countDraft = Draft()
    val writtenDraft = Draft()
    val derivedDraft = Draft()
    val transferDraft = Draft()
    var transferText: String
        get() = transferDraft.text
        set(value) { transferDraft.text = value }
    var transferNote by mutableStateOf("")
    var transferTries by mutableIntStateOf(0)
        private set
    var transferDone by mutableStateOf(false)
        private set
    var explanation by mutableStateOf("")
    var repeatNote by mutableStateOf("")
    var includeData by mutableStateOf(true)
    var includeDecisions by mutableStateOf(true)
    var spoken by mutableStateOf(false)
    var savedId by mutableStateOf<String?>(null)
    var savedDoc by mutableStateOf<InvestigationDoc?>(null)
        private set
    var teacherView by mutableStateOf(false)
    /** Draft of the answer being built for the current record. */
    var meaning by mutableStateOf<Meaning?>(null)
    var derivedText by mutableStateOf("")
    var cannotDerive by mutableStateOf(false)
    var decision by mutableStateOf<TrialDecision?>(null)
    var reason by mutableStateOf<Fault?>(null)
    var ownWords by mutableStateOf("")
    var confidence by mutableStateOf<Confidence?>(null)
    var showParts by mutableStateOf(false)
    var exampleGraph by mutableStateOf(false)

    /** Timings finished in this session that carry a length, used by the graph. */
    val queue: List<TrialRecord> get() = TrialBank.ordered(seed)
    val currentRecord: TrialRecord? get() = when {
        stage != FaultStage.CASE -> null
        caseIndex < 0 -> liveRecord
        else -> queue.getOrNull(caseIndex)
    }

    /** True while any answer, hint or model solution could reveal an unfinished assessment. */
    val locked: Boolean get() = stage in setOf(FaultStage.WRITE, FaultStage.CASE, FaultStage.TRANSFER,
        FaultStage.EXPLAIN) || stage == FaultStage.REVIEW && !teacherView

    val inProgress get() = stage != FaultStage.WELCOME && stage != FaultStage.DONE

    val liveObservations get() = observations.filter { it.provenance.live }

    private fun changed() = onChange(snapshot())

    // ---- Flow ------------------------------------------------------------------

    fun begin(chosen: FaultMode) {
        if (stage != FaultStage.WELCOME) return
        mode = chosen
        seed = System.nanoTime() and 0xffffff
        stage = if (chosen == FaultMode.LIVE) FaultStage.SETUP else FaultStage.CASE
        caseIndex = 0
        resetDraft()
        notice = ""
        changed()
    }

    fun toPrediction() {
        if (stage == FaultStage.SETUP) { stage = FaultStage.PREDICT; changed() }
    }

    fun predict(text: String) {
        if (stage != FaultStage.PREDICT) return
        prediction = text
        stage = FaultStage.LENGTH
        changed()
    }

    fun useLength(text: String): Boolean {
        if (stage != FaultStage.LENGTH) return false
        val value = Strict.decimal(text)
        if (value == null || value < 0.05 || value > 2.5) {
            notice = tx("Use a length from 0.05 to 2.5 metres, with one decimal point or comma.")
            return false
        }
        metres = value
        phase = MeasurePhase.READY
        stage = FaultStage.MEASURE
        notice = ""
        changed()
        return true
    }

    fun beginCountdown() {
        if (stage == FaultStage.MEASURE && phase == MeasurePhase.READY) phase = MeasurePhase.COUNTDOWN
    }

    /** Called when the countdown reaches go. The clock starts here, nowhere else. */
    fun go(): Boolean {
        if (stage != FaultStage.MEASURE || phase != MeasurePhase.COUNTDOWN) return false
        if (!timer.start()) return false
        phase = MeasurePhase.TIMING
        return true
    }

    fun cancelTiming() {
        if (stage != FaultStage.MEASURE) return
        timer.cancel()
        phase = MeasurePhase.READY
        notice = tx("That timing was cancelled and not saved. %s cancelled so far.", timer.cancelled)
    }

    fun stopTiming(): Boolean {
        if (stage != FaultStage.MEASURE || phase != MeasurePhase.TIMING) return false
        phase = MeasurePhase.READY
        return when (val result = timer.stop()) {
            is Interval.Completed -> {
                if (result.seconds < 1.0 || result.seconds > 600.0) {
                    notice = tx("That timing was %s seconds. Too short or too long to use. Try again.", result.seconds.oneDp())
                    false
                } else {
                    pendingSeconds = result.seconds
                    stage = FaultStage.COUNT
                    notice = ""
                    changed()
                    true
                }
            }
            Interval.Invalid -> {
                notice = tx("That timing could not be trusted, so it was not saved. Time again.")
                false
            }
        }
    }

    /** A completed interval from another source, such as the Duo camera station. */
    fun acceptExternal(seconds: Double, cycles: Int, provenance: Provenance): Boolean {
        if (stage != FaultStage.MEASURE || !seconds.isFinite() || seconds <= 0 || cycles !in 1..999) return false
        val length = metres ?: return false
        val observation = TimedObservation("live-${observations.size + 1}", length, seconds, cycles, true, provenance)
        observations += observation
        pendingSeconds = null
        writtenDraft.reset()
        stage = FaultStage.WRITE
        changed()
        return true
    }

    /** The learner confirms the count, or says they lost it. A lost count keeps the timing out of the graph. */
    fun confirmCount(text: String?): Boolean {
        if (stage != FaultStage.COUNT) return false
        val seconds = pendingSeconds ?: return false
        val length = metres
        val id = "live-${observations.size + 1}"
        val count = text?.let { Strict.count(it) }
        if (text != null && count == null) {
            notice = tx("Enter the count as a whole number, for example 10.")
            return false
        }
        observations += TimedObservation(id, length, seconds, count, count != null, Provenance.MANUAL)
        pendingSeconds = null
        writtenDraft.reset()
        countDraft.reset()
        stage = FaultStage.WRITE
        notice = ""
        changed()
        return true
    }

    /** The learner writes what they would put in their notebook as the period. */
    fun writeEntry(text: String): Boolean {
        if (stage != FaultStage.WRITE) return false
        val value = Strict.decimal(text)
        if (value == null || value <= 0) {
            notice = tx("Enter the period you would write, in seconds.")
            return false
        }
        val last = observations.lastOrNull() ?: return false
        val total = last.totalSeconds
        liveRecords += TrialRecord(last.id, tx("Your own timing"),
            tx("You timed %s seconds at %s metres and wrote period %s seconds.", last.totalSeconds.oneDp(), last.metres?.number(), value.oneDp()),
            Column.PERIOD, value, total, last.cycles, last.countConfirmed, last.provenance, repeatSeconds = null)
        caseIndex = -1
        stage = FaultStage.CASE
        resetDraft()
        notice = ""
        changed()
        return true
    }

    // ---- One record at a time --------------------------------------------------

    private fun resetDraft() {
        meaning = null; derivedText = ""; derivedDraft.reset(); cannotDerive = false; decision = null
        reason = null; ownWords = ""; confidence = null; caseStep = CaseStep.MEANING
        showParts = false
    }

    fun chooseMeaning(value: Meaning) {
        if (stage == FaultStage.CASE && caseStep == CaseStep.MEANING) { meaning = value; caseStep = CaseStep.DERIVE; changed() }
    }

    fun enterDerived(text: String): Boolean {
        if (stage != FaultStage.CASE || caseStep != CaseStep.DERIVE) return false
        val value = Strict.decimal(text)
        if (value == null || value <= 0) { notice = tx("Enter one period in seconds, or choose that you cannot tell."); return false }
        derivedText = text; cannotDerive = false; caseStep = CaseStep.DECIDE; notice = ""; changed()
        return true
    }

    fun cannotDeriveYet() {
        if (stage == FaultStage.CASE && caseStep == CaseStep.DERIVE) {
            cannotDerive = true; derivedText = ""; caseStep = CaseStep.DECIDE; changed()
        }
    }

    fun decide(value: TrialDecision) {
        if (stage == FaultStage.CASE && caseStep == CaseStep.DECIDE) { decision = value; caseStep = CaseStep.REASON; changed() }
    }

    fun giveReason(value: Fault?, words: String) {
        if (stage != FaultStage.CASE || caseStep != CaseStep.REASON) return
        if (value == null && words.isBlank()) { notice = tx("Choose a reason or write your own."); return }
        reason = value; ownWords = words.trim().take(300); caseStep = CaseStep.CONFIDENCE; notice = ""; changed()
    }

    /** Commits the answer once. Repeating the same call changes nothing. */
    fun commit(value: Confidence): Boolean {
        if (stage != FaultStage.CASE || caseStep != CaseStep.CONFIDENCE) return false
        val record = currentRecord ?: return false
        confidence = value
        val response = TrialResponse(meaning, Strict.decimal(derivedText), cannotDerive, decision, reason, ownWords, value)
        if (!response.complete) return false
        val number = attempts.count { it.recordId == record.id } + 1
        val graded = grade(record, response)
        val corrected = if (response.decision == TrialDecision.CORRECT) record.truePeriod else null
        val newTrial = if (response.decision == TrialDecision.REPEAT) {
            record.repeatSeconds?.let { tx("Supplied practice retime: %s seconds for ten confirmed cycles, one period %s seconds.", it.oneDp(), (it / 10).twoDp()) }
                ?: tx("Time again, then enter the new timing.")
        } else null
        attempts += TrialAttempt(record.id, number, response, graded, corrected, newTrial, attempts.size + 1)
        caseStep = CaseStep.FEEDBACK
        changed()
        return true
    }

    val lastAttempt get() = attempts.lastOrNull()

    /** Another try at the same record. The earlier attempt stays in the log. */
    /** Recovery: discard the unfinished answer for this record and start it again. Committed attempts stay. */
    fun restartStep() {
        if (stage == FaultStage.CASE && caseStep != CaseStep.FEEDBACK) { resetDraft(); notice = tx("This record was reset."); changed() }
    }

    fun tryAgain() {
        if (stage == FaultStage.CASE && caseStep == CaseStep.FEEDBACK) { resetDraft(); changed() }
    }

    fun nextRecord() {
        if (stage != FaultStage.CASE || caseStep != CaseStep.FEEDBACK) return
        resetDraft()
        if (caseIndex < 0) {
            if (transferDone) stage = FaultStage.GRAPH else caseIndex = 0
            changed()
            return
        }
        if (caseIndex < queue.lastIndex) caseIndex++ else stage = FaultStage.TRANSFER
        changed()
    }

    fun submitTransfer(): Boolean {
        if (stage != FaultStage.TRANSFER) return false
        val answer = Strict.decimal(transferText)
        transferTries++
        transferNote = Transfer.check(answer)
        if (Transfer.correct(answer)) { transferDone = true; changed(); return true }
        changed()
        return false
    }

    fun toGraph() {
        if (stage == FaultStage.TRANSFER && transferDone) { stage = FaultStage.GRAPH; changed() }
    }

    /** "I need another observation": back to a new length, keeping everything so far. */
    fun needAnotherObservation() {
        if (stage != FaultStage.GRAPH) return
        stage = FaultStage.LENGTH
        mode = mode ?: FaultMode.LIVE
        notice = tx("Choose a different length and time again.")
        changed()
    }

    fun toExplanation() {
        if (stage == FaultStage.GRAPH) { stage = FaultStage.EXPLAIN; changed() }
    }

    fun draftChanged() = changed()

    val canSave get() = stage == FaultStage.EXPLAIN && explanation.isNotBlank() && attempts.isNotEmpty()

    // ---- Evidence summary: the student's own words plus recorded facts ---------------

    fun graphObservations(): Pair<List<TimedObservation>, Boolean> {
        val live = liveObservations
        return if (!exampleGraph && live.map { it.metres }.distinct().size >= 2) live to false
        else ExampleGraph.observations to true
    }

    fun summaryLines(): List<String> {
        val lines = ArrayList<String>()
        lines += tx("Prediction: %s.", prediction ?: tx("none recorded"))
        if (includeData) {
            observations.forEach {
                lines += tx("%s: %s metres, %s seconds, ", it.provenance.label, it.metres?.number() ?: "unknown", it.totalSeconds.oneDp()) +
                    (if (it.usable) tx("%s confirmed cycles, period %s seconds.", it.cycles, it.period!!.twoDp()) else tx("count not confirmed, excluded from the graph."))
            }
        }
        if (includeDecisions) {
            attempts.filter { it.number == 1 }.forEach {
                lines += tx("First decision on %s: %s. ", it.recordId, it.response.decision?.label) +
                    (it.response.reason?.label ?: it.response.ownWords) + "."
            }
        }
        if (repeatNote.isNotBlank()) lines += tx("What I would repeat: %s", repeatNote.trim())
        lines += tx("My explanation: %s", explanation.trim())
        return lines
    }

    fun whereAmI(): String {
        val flow = if (mode == FaultMode.PRACTICE) practiceSteps else liveSteps
        val index = flow.indexOf(stage).let { if (it < 0) 0 else it }
        val detail = when (stage) {
            FaultStage.CASE -> tx(" Record %s, %s.", if (caseIndex < 0) "from your own timing" else "${caseIndex + 1} of ${queue.size}", caseStep.title.lowercase())
            FaultStage.MEASURE -> when (phase) {
                MeasurePhase.READY -> tx(" Ready to start.")
                MeasurePhase.COUNTDOWN -> tx(" Countdown running.")
                MeasurePhase.TIMING -> tx(" Timing is running.")
            }
            else -> ""
        }
        return tx("Step %s of %s: %s.%s %s answers logged. Progress is saved on this phone.", index + 1, flow.size, stage.title, detail, attempts.size) + if (interrupted) tx(" An earlier timing was interrupted and must be repeated.") else ""
    }

    private val liveSteps = listOf(FaultStage.WELCOME, FaultStage.SETUP, FaultStage.PREDICT, FaultStage.LENGTH,
        FaultStage.MEASURE, FaultStage.COUNT, FaultStage.WRITE, FaultStage.CASE, FaultStage.TRANSFER,
        FaultStage.GRAPH, FaultStage.EXPLAIN, FaultStage.DONE)
    private val practiceSteps = listOf(FaultStage.WELCOME, FaultStage.CASE, FaultStage.TRANSFER,
        FaultStage.GRAPH, FaultStage.EXPLAIN, FaultStage.DONE)

    fun readback(): String = tx("Find the faulty trial. ") + whereAmI() + " " + when (stage) {
        FaultStage.CASE -> if (caseStep == CaseStep.FEEDBACK) tx("Read the check below.") else currentRecord?.let { tx(it.setting) }.orEmpty()
        FaultStage.TRANSFER -> tx(Transfer.PROMPT)
        else -> ""
    }

    // ---- Save, restore --------------------------------------------------------------

    fun saved(doc: InvestigationDoc) {
        savedDoc = doc
        savedId = doc.id
        stage = FaultStage.DONE
        changed()
    }

    fun openSaved(doc: InvestigationDoc) {
        clear()
        savedDoc = doc
        savedId = doc.id
        stage = FaultStage.REVIEW
        teacherView = false
    }

    fun revealTeacherView() { if (stage == FaultStage.REVIEW) teacherView = true }

    fun clear() {
        timer.cancel()
        stage = FaultStage.WELCOME; mode = null; prediction = null; metres = null
        phase = MeasurePhase.READY; pendingSeconds = null; notice = ""; interrupted = false
        observations.clear(); liveRecords.clear(); caseIndex = 0; attempts.clear()
        transferText = ""; transferNote = ""; transferTries = 0; transferDone = false
        explanation = ""; repeatNote = ""; includeData = true; includeDecisions = true; spoken = false
        savedId = null; savedDoc = null; teacherView = false; exampleGraph = false
        lengthDraft.reset(); countDraft.reset(); writtenDraft.reset(); derivedDraft.reset(); transferDraft.reset()
        resetDraft()
        onChange("")
    }

    /** The app left the foreground. A running or counting-down interval is dropped, never resumed. */
    fun interrupt() {
        if (stage == FaultStage.MEASURE && phase != MeasurePhase.READY) {
            timer.cancel()
            phase = MeasurePhase.READY
            interrupted = true
            notice = tx("The timing was interrupted and not saved. Start the countdown again.")
        }
    }

    fun snapshot(): String {
        if (stage == FaultStage.WELCOME || stage == FaultStage.DONE || stage == FaultStage.REVIEW) return ""
        return JSONObject().apply {
            put("schema", SCHEMA)
            put("stage", stage.name)
            put("mode", mode?.name)
            put("seed", seed)
            put("prediction", prediction)
            put("metres", metres)
            put("pending", pendingSeconds)
            put("interrupted", interrupted || phase != MeasurePhase.READY)
            put("caseIndex", caseIndex)
            put("caseStep", caseStep.name)
            put("transferDone", transferDone)
            put("transferTries", transferTries)
            put("transferText", transferText.take(20))
            put("explanation", explanation.take(600))
            put("repeatNote", repeatNote.take(300))
            put("spoken", spoken)
            put("meaning", meaning?.name)
            put("derived", derivedText.take(20))
            put("cannot", cannotDerive)
            put("decision", decision?.name)
            put("reason", reason?.name)
            put("words", ownWords.take(300))
            put("confidence", confidence?.name)
            put("observations", JSONArray().also { array ->
                observations.take(MAX_OBS).forEach { o ->
                    array.put(JSONObject().put("id", o.id).put("m", o.metres).put("t", o.totalSeconds)
                        .put("n", o.cycles).put("ok", o.countConfirmed).put("p", o.provenance.name))
                }
            })
            put("records", JSONArray().also { array ->
                liveRecords.take(MAX_OBS).forEach { r ->
                    array.put(JSONObject().put("id", r.id).put("w", r.written).put("t", r.timerSeconds)
                        .put("n", r.cycles).put("ok", r.countReliable).put("p", r.provenance.name).put("s", r.setting))
                }
            })
            put("attempts", JSONArray().also { array ->
                attempts.take(MAX_ATTEMPTS).forEach { a -> array.put(attemptJson(a)) }
            })
        }.toString()
    }

    private fun attemptJson(a: TrialAttempt) = JSONObject().put("r", a.recordId).put("n", a.number)
        .put("meaning", a.response.meaning?.name).put("d", a.response.derivedPeriod).put("c", a.response.cannotDerive)
        .put("dec", a.response.decision?.name).put("why", a.response.reason?.name)
        .put("w", a.response.ownWords).put("conf", a.response.confidence?.name)
        .put("cor", a.corrected).put("new", a.newTrial).put("o", a.order)

    /** Restores a snapshot. Anything unreadable or from a newer schema is ignored. Returns success. */
    fun restore(json: String): Boolean {
        if (json.isBlank() || json.length > 60_000) return false
        return runCatching {
            val o = JSONObject(json)
            if (o.optInt("schema", -1) != SCHEMA) return false
            val restoredStage = FaultStage.valueOf(o.getString("stage"))
            val restoredObs = o.getJSONArray("observations").let { a ->
                (0 until minOf(a.length(), MAX_OBS)).map {
                    val x = a.getJSONObject(it)
                    TimedObservation(x.getString("id"), if (x.isNull("m")) null else x.getDouble("m"), x.getDouble("t"),
                        if (x.isNull("n")) null else x.getInt("n"), x.getBoolean("ok"), Provenance.valueOf(x.getString("p")))
                }
            }
            val recs = o.getJSONArray("records").let { a ->
                (0 until minOf(a.length(), MAX_OBS)).map {
                    val r = a.getJSONObject(it)
                    TrialRecord(r.getString("id"), tx("Your own timing"), r.getString("s"), Column.PERIOD, r.getDouble("w"),
                        r.getDouble("t"), if (r.isNull("n")) null else r.getInt("n"), r.getBoolean("ok"),
                        Provenance.valueOf(r.getString("p")))
                }
            }
            val restoredAttempts = o.getJSONArray("attempts").let { a ->
                (0 until minOf(a.length(), MAX_ATTEMPTS)).map { attemptFrom(a.getJSONObject(it), recs) }
            }
            val hook = onChange
            onChange = {}
            clear()
            onChange = hook
            stage = restoredStage
            mode = o.optString("mode").let { m -> FaultMode.entries.firstOrNull { it.name == m } }
            seed = o.getLong("seed")
            prediction = o.optString("prediction").takeIf { it.isNotEmpty() && !o.isNull("prediction") }
            metres = if (o.isNull("metres")) null else o.getDouble("metres")
            pendingSeconds = if (o.isNull("pending")) null else o.getDouble("pending")
            interrupted = o.optBoolean("interrupted")
            caseIndex = o.getInt("caseIndex")
            caseStep = CaseStep.valueOf(o.getString("caseStep"))
            transferDone = o.optBoolean("transferDone"); transferTries = o.optInt("transferTries")
            transferDraft.text = o.optString("transferText")
            explanation = o.optString("explanation"); repeatNote = o.optString("repeatNote")
            spoken = o.optBoolean("spoken")
            meaning = Meaning.entries.firstOrNull { it.name == o.optString("meaning") }
            derivedText = o.optString("derived"); cannotDerive = o.optBoolean("cannot")
            decision = TrialDecision.entries.firstOrNull { it.name == o.optString("decision") }
            reason = Fault.entries.firstOrNull { it.name == o.optString("reason") }
            ownWords = o.optString("words")
            confidence = Confidence.entries.firstOrNull { it.name == o.optString("confidence") }
            observations.addAll(restoredObs)
            liveRecords.addAll(recs)
            attempts.addAll(restoredAttempts)
            phase = MeasurePhase.READY
            if (stage == FaultStage.MEASURE && interrupted) {
                notice = tx("The timing in progress when the app closed was not saved. Start the countdown again.")
            }
            if (stage == FaultStage.CASE && caseIndex < 0 && recs.isEmpty()) {
                // Cannot rebuild the learner's own record: return to the notebook entry.
                stage = FaultStage.WRITE
            }
            true
        }.getOrElse { false }.also { ok -> if (!ok) clear() }
    }

    private fun attemptFrom(x: JSONObject, recs: List<TrialRecord>): TrialAttempt {
        val meaning = Meaning.entries.firstOrNull { it.name == x.optString("meaning") }
        val reason = Fault.entries.firstOrNull { it.name == x.optString("why") }
        val derived = if (x.isNull("d")) null else x.getDouble("d")
        val response = TrialResponse(meaning, derived, x.getBoolean("c"),
            TrialDecision.entries.firstOrNull { it.name == x.optString("dec") }, reason, x.optString("w"),
            Confidence.entries.firstOrNull { it.name == x.optString("conf") })
        val record = TrialBank.byId(x.getString("r")) ?: recs.lastOrNull { it.id == x.getString("r") }
        val graded = record?.let { grade(it, response) } ?: TrialGrade(false, false, false, false, emptyList())
        return TrialAttempt(x.getString("r"), x.getInt("n"), response, graded,
            if (x.isNull("cor")) null else x.getDouble("cor"), x.optString("new").takeIf { it.isNotEmpty() && !x.isNull("new") },
            x.getInt("o"))
    }

    companion object {
        const val SCHEMA = 1
        const val MAX_OBS = 12
        const val MAX_ATTEMPTS = 40
    }
}
