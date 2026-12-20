package org.plotback.lab

import androidx.compose.runtime.*
import org.plotback.lab.domain.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** One guided investigation stage, shared by every study. */
internal enum class StudyStage(private val english: String) {
    QUESTION(en("Question")), SETUP(en("Apparatus and safety")), PREDICT(en("Prediction")),
    CAPTURE(en("Measure")), TABLE(en("Table")), GRAPH(en("Graph")), INFER(en("Inference")),
    VIVA(en("Practice assessment")), REVIEW(en("Review"));
    val title: String get() = tx(english)
}

internal data class AssessmentQuestion(
    val prompt: String, val options: List<String>, val key: Int, val modelAnswer: String
)

internal data class RubricLine(val dimension: String, val met: Boolean, val feedback: String)

/**
 * One stepwise practice assessment. Answers can be revised until the explicit final
 * submission; model answers and rubric feedback stay hidden until then.
 */
internal class Assessment(private val supplier: () -> List<AssessmentQuestion>) {
    /** Re-read on each use so the wording follows the selected language. The count never changes. */
    private val items get() = supplier()
    val questions get() = items
    var choices by mutableStateOf(List(supplier().size) { null as Int? })
        private set
    var explanation by mutableStateOf("")
    var submitted by mutableStateOf(false)
        private set

    fun choose(question: Int, option: Int) {
        if (submitted || question !in items.indices || option !in items[question].options.indices) return
        choices = choices.toMutableList().apply { set(question, option) }
    }

    val complete get() = choices.all { it != null }

    fun submit() {
        if (submitted || !complete) return
        submitted = true
    }

    fun reset() {
        choices = List(items.size) { null }
        explanation = ""
        submitted = false
    }

    fun correctness(): List<Boolean> = items.mapIndexed { index, item -> choices[index] == item.key }
}

/**
 * Shared guided structure for question, apparatus, safe setup, prediction, capture,
 * table, graph, inference and viva. Each study supplies its own measurement logic.
 */
internal abstract class GuidedStudy(
    private val nameEn: String, private val questionEn: String, private val safetyEn: List<String>, val units: String
) {
    val name: String get() = tx(nameEn)
    val question: String get() = tx(questionEn)
    val safety: List<String> get() = safetyEn.map { tx(it) }
    var stage by mutableStateOf(StudyStage.QUESTION)
        protected set
    var prediction by mutableStateOf<String?>(null)
    var notice by mutableStateOf("")
    val assessment: Assessment
    var savedDoc by mutableStateOf<InvestigationDoc?>(null)
    var savedId by mutableStateOf<String?>(null)
    var lastSaved by mutableStateOf<InvestigationDoc?>(null)
        private set
    /** Graph selection for the Explorer. */
    var selected by mutableIntStateOf(0)
    val view = Exploration()

    init {
        assessment = Assessment { assessmentQuestions() }
    }

    abstract val predictionOptions: List<String>
    abstract fun assessmentQuestions(): List<AssessmentQuestion>
    abstract fun tableLines(): List<String>
    abstract fun graphSeries(): Series?
    abstract fun inference(): List<String>
    abstract fun rubric(): List<RubricLine>
    abstract fun rows(): List<StudyRow>
    abstract fun saveModel(model: LabModel): Boolean

    protected fun markSaved(doc: InvestigationDoc) {
        lastSaved = doc
    }

    val inProgress get() = stage != StudyStage.QUESTION || assessment.submitted

    open fun begin() {
        if (stage == StudyStage.QUESTION) stage = StudyStage.SETUP
    }

    fun predict(answer: String) {
        if (stage != StudyStage.PREDICT || answer !in predictionOptions) return
        prediction = answer
        stage = StudyStage.CAPTURE
    }

    fun goTable() {
        if (stage == StudyStage.CAPTURE) stage = StudyStage.TABLE
    }

    fun next(): Boolean {
        return when (stage) {
            StudyStage.QUESTION -> true
            StudyStage.SETUP -> true
            StudyStage.PREDICT -> prediction != null
            StudyStage.CAPTURE -> true
            StudyStage.TABLE -> true
            StudyStage.GRAPH -> true
            StudyStage.INFER -> true
            StudyStage.VIVA -> false
            StudyStage.REVIEW -> false
        }
    }

    fun advance() {
        val order = StudyStage.entries
        val index = order.indexOf(stage)
        if (index < order.lastIndex && next()) stage = order[index + 1]
        notice = ""
    }

    fun back(): Boolean {
        val order = StudyStage.entries
        val index = order.indexOf(stage)
        if (index <= 0 || stage == StudyStage.REVIEW) return true
        if (stage == StudyStage.VIVA && !assessment.submitted && assessment.choices.any { it != null }) {
            notice = tx("Answers stay as they are. Submit when you are sure.")
            return false
        }
        stage = order[index - 1]
        notice = ""
        return false
    }

    fun openSaved(doc: InvestigationDoc) {
        savedDoc = doc
        savedId = doc.id
        stage = StudyStage.REVIEW
        notice = ""
    }

    fun restart() {
        stage = StudyStage.QUESTION
        notice = ""
    }

    open fun clear() {
        selected = 0
        lastSaved = null
        view.large = false
        view.list = false
        view.comparison = false
        view.scale = false
        stage = StudyStage.QUESTION
        notice = ""
        prediction = null
        assessment.reset()
        savedDoc = null
        savedId = null
    }

    fun summary(): String = "$name. " + when (stage) {
        StudyStage.QUESTION -> question
        StudyStage.SETUP -> tx("Apparatus and safety. %s", safety.firstOrNull().orEmpty())
        StudyStage.PREDICT -> tx("Prediction. %s", prediction ?: tx("Choose your prediction."))
        StudyStage.TABLE -> "Table. " + tableLines().firstOrNull().orEmpty()
        StudyStage.GRAPH -> tx("Graph. Play or step through the points.")
        StudyStage.INFER -> "Inference. " + inference().firstOrNull().orEmpty()
        StudyStage.VIVA -> if (assessment.submitted) tx("Assessment submitted. Read the rubric feedback.")
            else tx("Practice assessment. Answer every question, then submit.")
        StudyStage.CAPTURE -> "Measurement."
        StudyStage.REVIEW -> savedDoc?.let { tx("Saved investigation %s reopened.", it.title) } ?: tx("Review.")
    }

    protected fun number(value: Double) = value.number()
}

/** One timed run of the pendulum at one string length. */
internal data class SwingRun(val seconds: Double, val cycles: Int, val origin: String) {
    init { require(seconds.isFinite() && seconds > 0 && cycles > 0) }
    val period get() = seconds / cycles
}

internal data class LengthRecord(
    val metres: Double, val runs: List<SwingRun>
) {
    init { require(metres > 0) }
    val period = if (runs.isEmpty()) 0.0 else runs.map { it.period }.average()
    val spread = if (runs.isEmpty()) 0.0 else runs.maxOf { it.period } - runs.minOf { it.period }
    val squared = period * period
}

/** Manual timing and clearly labelled simulation for a multi-length pendulum study. */
internal class PendulumStudy : GuidedStudy(
    nameEn = en("Pendulum length study"),
    questionEn = en("How does the length of the string change the time of one swing?"),
    safetyEn = listOf(
        en("Use a stable support such as a table edge or doorway. Keep the knot tight and the bob light."),
        en("Keep every swing small, about a hand width to each side."),
        en("Keep the phone stationary and outside the swing. Nothing should strike the phone."),
        en("Measure from the pivot to the centre of the bob.")
    ),
    units = "seconds"
) {
    val lengths = mutableStateListOf<LengthRecord>()
    val lengthDraft = Draft()
    var cycles by mutableIntStateOf(10)
    private var timingStartMs: Long? = null
    var timing by mutableStateOf(false)
        private set
    var lastRun by mutableStateOf<SwingRun?>(null)
    /** The length the next run will be added to. */
    var activeMetres by mutableStateOf<Double?>(null)
        private set

    override val predictionOptions get() = listOf(
        tx("A longer string takes more time per swing."),
        tx("A longer string takes less time per swing."),
        tx("The length does not change the time per swing.")
    )

    override fun assessmentQuestions() = listOf(
        AssessmentQuestion(
            tx("When the string is longer, the time for one complete swing…"),
            listOf(tx("Gets longer"), tx("Gets shorter"), tx("Stays about the same")), 0,
            tx("The timings should take longer for longer strings, because the period grows with the square root of length.")
        ),
        AssessmentQuestion(
            tx("The graph of time squared against length should be…"),
            listOf(tx("A straight line rising with length"), tx("A flat line"), tx("Random scatter")), 0,
            tx("Time squared rises in a straight line with length for small swings, so T squared equals about 4.03 seconds squared per metre.")
        ),
        AssessmentQuestion(
            tx("How do you judge the uncertainty of one length?"),
            listOf(tx("Compare repeated runs at the same length"),
                tx("Compare runs at different lengths"), tx("Use the fastest run only")), 0,
            tx("Repeated runs at the same length show how much your timing itself moves.")
        )
    )

    override fun clear() {
        super.clear()
        lengths.clear()
        lengthDraft.reset()
        cycles = 10
        timingStartMs = null
        timing = false
        lastRun = null
        activeMetres = null
    }

    // Entering a length only prepares a trial. No measurement exists until timing finishes.
    val measuredLengths get() = lengths.filter { it.runs.isNotEmpty() }
    val enough get() = measuredLengths.size >= 2
    val repeated get() = lengths.any { it.runs.size >= 2 }

    fun acceptableLength(metres: Double) = metres in 0.05..2.50
    fun plausiblePeriod(period: Double, metres: Double) =
        period in 0.2..10.0 && abs(period * period - 4.03 * metres) < 0.75 * 4.03 * metres + 4.03

    fun enterLength(): Boolean {
        val metres = coordinate(lengthDraft.text) ?: return false
        if (!acceptableLength(metres)) return false
        if (lengths.none { it.metres == metres }) {
            if (lengths.size >= 6) return false
            lengths.add(LengthRecord(metres, emptyList()))
            lengths.sortBy { it.metres }
        }
        activeMetres = metres
        lengthDraft.reset()
        notice = tx("Timing runs at %s m. Count %s complete swings.", metres.number(), cycles)
        return true
    }

    fun startTiming() {
        if (stage != StudyStage.CAPTURE || timing || activeMetres == null) return
        timingStartMs = System.currentTimeMillis()
        timing = true
        notice = tx("Timing. Count %s complete swings.", cycles)
    }

    fun stopTiming(): Boolean {
        val start = timingStartMs ?: return false
        timingStartMs = null
        timing = false
        val target = lengths.firstOrNull { it.metres == activeMetres } ?: return false
        val seconds = (System.currentTimeMillis() - start) / 1000.0
        if (seconds < 0.2 || seconds > 600) {
            notice = tx("That timing was too long or too short. Try again.")
            return false
        }
        val run = SwingRun(seconds, cycles, StoredReading.MANUAL)
        if (!plausiblePeriod(run.period, target.metres)) {
            notice = tx("That time does not fit this length. Check the swing count and try again.")
            return false
        }
        val record = LengthRecord(target.metres, target.runs + run)
        lengths[lengths.indexOfFirst { it.metres == target.metres }] = record
        lastRun = run
        notice = tx("Saved. T = %s seconds.", run.period.measured())
        return true
    }

    /** Clearly labelled simulation. Same length, same detector, no physical apparatus needed. */
    fun timeSimulated(): Boolean {
        val target = lengths.firstOrNull { it.metres == activeMetres } ?: return false
        val simulator = SimulatedSwing(target.metres)
        val detector = CycleDetector()
        var index = 0L
        val periods = ArrayList<Double>(cycles)
        while (periods.size < cycles) {
            val event = detector.add(simulator.sample(index++))
            when (event) {
                is org.plotback.lab.domain.Event.Cycle -> periods.add(event.seconds)
                org.plotback.lab.domain.Event.Interrupted -> return false
                null -> Unit
            }
        }
        val run = SwingRun(periods.average(), 1, StoredReading.SIMULATION)
        val record = LengthRecord(target.metres, target.runs + run)
        lengths[lengths.indexOfFirst { it.metres == target.metres }] = record
        lastRun = run
        notice = tx("Simulated. T = %s seconds. Clearly labelled simulation, not a measurement.", run.period.measured())
        return true
    }

    fun undoLast() {
        val target = lengths.firstOrNull { it.metres == activeMetres } ?: lengths.lastOrNull() ?: return
        if (target.runs.isEmpty()) {
            lengths.remove(target)
            if (activeMetres == target.metres) activeMetres = lengths.lastOrNull()?.metres
        } else {
            lengths[lengths.indexOfFirst { it.metres == target.metres }] =
                LengthRecord(target.metres, target.runs.dropLast(1))
        }
        lastRun = null
        notice = tx("Last run removed.")
    }

    val currentLength get() = activeMetres ?: lengths.lastOrNull()?.metres
    private val expectedSlope = 4 * PI * PI / 9.81

    override fun tableLines(): List<String> {
        val lines = ArrayList<String>()
        lengths.forEach { record ->
            if (record.runs.isEmpty()) {
                lines.add(tx("Length %s m. No timing yet.", record.metres.number()))
                return@forEach
            }
            val runs = record.runs.joinToString(", ") { it.period.measured() }
            lines.add(tx("Length %s m. Runs: %s. Mean T %s s. T squared %s s². Spread %s s. %s run(s).", record.metres.number(), runs.take(200), record.period.measured(), record.squared.measured(), record.spread.measured(), record.runs.size))
        }
        if (lengths.isEmpty()) lines.add(tx("No runs yet."))
        return lines
    }

    override fun graphSeries(): Series? = studyMarks()?.let { Series(Quantity.TIME2, it) }

    override fun inference(): List<String> {
        val lines = ArrayList<String>()
        if (!enough) {
            lines.add(tx("Add timings at a second length before drawing an inference."))
            return lines
        }
        val first = measuredLengths.first()
        val last = measuredLengths.last()
        val slope = (last.squared - first.squared) / (last.metres - first.metres)
        lines.add(tx("From %s m to %s m, T squared changed by %s s² per %s m.", first.metres.number(), last.metres.number(), (last.squared - first.squared).measured(), (last.metres - first.metres).number()))
        if (slope <= 0) {
            lines.add(tx("Your timings do not rise with length, so there is no meaningful slope. Repeat runs at each length and check the swing count."))
            return lines
        }
        lines.add(tx("Your slope is %s s² per metre. The expected slope for small swings is about %s s² per metre.", slope.measured(), expectedSlope.measured()))
        val gEstimate = 4 * PI * PI / slope
        lines.add(tx("As practice, this slope would give g = %s m/s². The accepted value is about 9.81 m/s². This is a practice estimate, not a calibrated measurement.", gEstimate.measured()))
        val within = abs(slope - expectedSlope) <= 0.45 * expectedSlope
        val rising = last.period > first.period
        lines.add(when {
            within && rising -> tx("Your timings support the expected pattern: longer strings, longer swings, and a straight line within your spread.")
            !rising -> tx("Your timings do not rise with length. Repeat runs at the same length and check the count.")
            else -> tx("Your slope is far from the expected line. Repeat each length and compare the spread.")
        })
        val spreadLine = lengths.filter { it.runs.size >= 2 }
            .maxByOrNull { it.spread }
        spreadLine?.let { record ->
            lines.add(tx("Timing uncertainty: repeated runs at %s m differ by %s s. Judge conclusions against this spread.", record.metres.number(), record.spread.measured()))
        }
        return lines
    }

    override fun rubric(): List<RubricLine> {
        val correct = assessment.correctness()
        val process = prediction != null
        val evidence = enough && repeated
        return listOf(
            RubricLine("Process", process, if (process)
                tx("Prediction made before measuring. Good practice.")
            else tx("Make a prediction before the next capture so you can test it.")),
            RubricLine("Evidence", evidence, if (evidence)
                tx("Two or more lengths measured, with a repeated run to show timing spread.")
            else tx("Add another length and repeat one length to show the timing spread.")),
            RubricLine("Reasoning", correct.all { it }, tx("Assessment answers: %s of %s supported by the data. ", correct.count { it }, correct.size) +
                if (correct.all { it }) tx("Model answers are shown with each question.")
                else tx("Read the model answers with each question and try the assessment again."))
        )
    }

    /** Readings as Marks so "my readings" questions can compute from them. */
    fun studyMarks(): List<Mark>? = measuredLengths.takeIf { it.isNotEmpty() }?.mapIndexed { index, record ->
        Mark(index, tx("Length %s m", record.metres.number()),
            Point(record.metres, record.squared))
    }

    override fun rows(): List<StudyRow> = lengths.flatMap { record ->
        record.runs.map { run ->
            StudyRow(
                tx("Length %s m, %s swings", record.metres.number(), run.cycles),
                record.metres, run.period,
                "T = ${run.period.measured()} s, T² = ${(run.period * run.period).measured()} s², " +
                    if (run.origin == StoredReading.SIMULATION) tx("simulation") else tx("manual timing"),
                run.origin
            )
        }
    }

    override fun saveModel(model: LabModel): Boolean {
        val lastPeriod = measuredLengths.lastOrNull()?.period ?: return false
        val answers = assessment.questions.mapIndexed { index, question ->
            StoredAnswer(index, lastPeriod,
                assessment.choices[index]?.let { question.options[it] } ?: "",
                "", null, null, null)
        }
        val doc = InvestigationDoc.fromStudy(savedId, titleFor(), InvestigationDoc.PENDULUM,
            name, units, false, rows(), prediction, answers, assessment.explanation,
            tx("%s lengths, %s runs", measuredLengths.size, lengths.sumOf { it.runs.size }))
        if (model.persistStudy(doc)) {
            savedId = doc.id
            markSaved(doc)
            return true
        }
        return false
    }

    private fun titleFor() = savedDoc?.title ?: tx("Pendulum lengths · %s lengths", measuredLengths.size)

    fun updateCycles(count: Int) {
        if (!timing && count in listOf(5, 10)) cycles = count
    }
}

/** Ideal small-angle pendulum sampled at 50 Hz for the labelled simulation path. */
internal class SimulatedSwing(private val metres: Double) {
    init { require(metres > 0) }
    private val period = 2 * PI * kotlin.math.sqrt(metres / 9.81)

    fun sample(index: Long) = Sample(index * 20_000_000L,
        kotlin.math.sin(2 * PI * index * 0.02 / period - PI / 2))
}

/** One dissolving trial in room-temperature water. */
internal data class DissolveTrial(
    val stirred: Boolean, val seconds: Double, val observer: String, val origin: String
)

internal class DissolveStudy : GuidedStudy(
    nameEn = en("Dissolving study"),
    questionEn = en("Does stirring change how long equal portions of sugar take to dissolve in equal volumes of room-temperature water?"),
    safetyEn = listOf(
        en("Use room-temperature water only. Never use hot water near the phone."),
        en("Keep water and the phone apart. The phone stays on the table, away from the glasses."),
        en("Use the same volume of water and the same portion of sugar in every trial."),
        en("Stir gently and at a steady rate for the whole stirred trial.")
    ),
    units = "seconds"
) {
    val trials = mutableStateListOf<DissolveTrial>()
    var stirred by mutableStateOf(true)
    private var timingStartMs: Long? = null
    var timing by mutableStateOf(false)
        private set
    var observer by mutableStateOf<String?>(null)
    var observerDraft by mutableStateOf("")

    override val predictionOptions get() = listOf(
        tx("Stirring dissolves the sugar faster."),
        tx("Stirring dissolves the sugar slower."),
        tx("Stirring makes no difference.")
    )

    override fun assessmentQuestions() = listOf(
        AssessmentQuestion(
            tx("What must stay the same between trials for a fair comparison?"),
            listOf(tx("Water volume, sugar portion and temperature"),
                tx("The person who stirs"), tx("Nothing, any trial is fair")), 0,
            tx("Equal volumes, equal portions and the same water temperature let only the stirring differ.")
        ),
        AssessmentQuestion(
            tx("How should the endpoint be recorded?"),
            listOf(tx("When a partner confirms no grains are visible"),
                tx("When the first grain disappears"), tx("After a fixed time")), 0,
            tx("A partner-confirmed endpoint, with who observed it recorded, avoids one person's guess.")
        ),
        AssessmentQuestion(
            tx("Your two stirred trials took 40 and 48 seconds. The best statement is…"),
            listOf(tx("The spread suggests timing uncertainty of several seconds"),
                tx("The first trial was wrong"), tx("The sugar was different")), 0,
            tx("The difference between repeated trials under the same conditions shows the uncertainty.")
        )
    )

    override fun clear() {
        super.clear()
        trials.clear()
        stirred = true
        timingStartMs = null
        timing = false
        observer = null
        observerDraft = ""
    }

    val stirredTrials get() = trials.filter { it.stirred }
    val unstirredTrials get() = trials.filter { !it.stirred }
    val enough get() = stirredTrials.isNotEmpty() && unstirredTrials.isNotEmpty()
    val repeated get() = stirredTrials.size >= 2 || unstirredTrials.size >= 2

    fun startTrial() {
        if (stage != StudyStage.CAPTURE || timing) return
        timingStartMs = System.currentTimeMillis()
        timing = true
        notice = if (stirred) tx("Timing. Start the gentle stirring now and keep it steady.")
        else tx("Timing. Do not stir. Watch for the last grain.")
    }

    fun stopTrial(): Boolean {
        val start = timingStartMs ?: return false
        timingStartMs = null
        timing = false
        val seconds = (System.currentTimeMillis() - start) / 1000.0
        if (seconds < 1 || seconds > 1800) {
            notice = tx("That trial was too short or too long. Try again.")
            return false
        }
        val who = observer ?: "Partner"
        trials.add(DissolveTrial(stirred, seconds, who, StoredReading.MANUAL))
        notice = tx("Saved. %s trial, %s seconds. Endpoint recorded by %s.", if (stirred) tx("Stirred") else tx("Unstirred"), seconds.measured(), who)
        return true
    }

    fun undoLast() {
        if (trials.isNotEmpty()) {
            trials.removeAt(trials.lastIndex)
            notice = tx("Last trial removed.")
        }
    }

    private fun mean(list: List<DissolveTrial>) =
        if (list.isEmpty()) 0.0 else list.map { it.seconds }.average()
    private fun spread(list: List<DissolveTrial>) =
        if (list.size < 2) 0.0 else list.maxOf { it.seconds } - list.minOf { it.seconds }

    override fun tableLines(): List<String> {
        val lines = ArrayList<String>()
        trials.forEachIndexed { index, trial ->
            lines.add(tx("Trial %s. %s. %s seconds. Endpoint observed by %s.", index + 1, if (trial.stirred) tx("Stirred") else tx("Unstirred"), trial.seconds.measured(), trial.observer))
        }
        if (trials.isEmpty()) lines.add(tx("No trials yet."))
        return lines
    }

    override fun graphSeries(): Series? {
        if (trials.isEmpty()) return null
        return Series(Quantity.DISSOLVING, trials.mapIndexed { index, trial ->
            Mark(index, tx("%s trial %s", if (trial.stirred) tx("Stirred") else tx("Unstirred"), index + 1),
                Point(index + 1.0, trial.seconds))
        })
    }

    override fun inference(): List<String> {
        val lines = ArrayList<String>()
        if (!enough) {
            lines.add(tx("Record at least one stirred and one unstirred trial before an inference."))
            return lines
        }
        val stirredMean = mean(stirredTrials)
        val unstirredMean = mean(unstirredTrials)
        lines.add(tx("Stirred mean %s seconds over %s trial(s). Unstirred mean %s seconds over %s trial(s).", stirredMean.measured(), stirredTrials.size, unstirredMean.measured(), unstirredTrials.size))
        val delta = stirredMean - unstirredMean
        val largestSpread = max(spread(stirredTrials), spread(unstirredTrials))
        lines.add(if (delta < 0) tx("Stirred trials were %s seconds faster than unstirred trials.", abs(delta).measured())
            else tx("Stirred trials were %s seconds slower than unstirred trials.", abs(delta).measured()))
        lines.add(tx("Trial spread: %s seconds. If the difference is smaller than the spread, treat the result as uncertain and repeat.", largestSpread.measured()))
        return lines
    }

    override fun rubric(): List<RubricLine> {
        val correct = assessment.correctness()
        val process = prediction != null
        val evidence = enough && repeated
        return listOf(
            RubricLine("Process", process, if (process)
                tx("Prediction made before measuring. Good practice.")
            else tx("Make a prediction before the next trial so you can test it.")),
            RubricLine("Evidence", evidence, if (evidence)
                tx("Both conditions measured, with a repeated trial and recorded observer.")
            else tx("Measure both conditions, repeat one of them and record who observed the endpoint.")),
            RubricLine("Reasoning", correct.all { it }, tx("Assessment answers: %s of %s supported by the data. ", correct.count { it }, correct.size) +
                if (correct.all { it }) tx("Model answers are shown with each question.")
                else tx("Read the model answers with each question and try the assessment again."))
        )
    }

    /** Trials as Marks so "my readings" questions can compute from them. */
    fun dissolveMarks(): List<Mark>? = if (trials.isEmpty()) null else trials.mapIndexed { index, trial ->
        Mark(index, tx("Trial %s", index + 1), Point(index + 1.0, trial.seconds))
    }

    override fun rows(): List<StudyRow> = trials.mapIndexed { index, trial ->
        StudyRow(tx("Trial %s · %s", index + 1, if (trial.stirred) tx("stirred") else tx("unstirred")),
            index + 1.0, trial.seconds, tx("Endpoint observed by %s", trial.observer), trial.origin)
    }

    override fun saveModel(model: LabModel): Boolean {
        val answers = assessment.questions.mapIndexed { index, question ->
            StoredAnswer(index, trials.lastOrNull()?.seconds ?: 0.0,
                assessment.choices[index]?.let { question.options[it] } ?: "",
                "", null, null, null)
        }
        val doc = InvestigationDoc.fromStudy(savedId, titleFor(), InvestigationDoc.DISSOLVE,
            name, units, false, rows(), prediction, answers, assessment.explanation,
            tx("%s trials", trials.size))
        if (model.persistStudy(doc)) {
            savedId = doc.id
            markSaved(doc)
            return true
        }
        return false
    }

    private fun titleFor() = savedDoc?.title ?: tx("Dissolving · %s trials", trials.size)
}
