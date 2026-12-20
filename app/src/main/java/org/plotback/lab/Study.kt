package org.plotback.lab

import androidx.compose.runtime.*
import org.plotback.lab.domain.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** One guided investigation stage, shared by every study. */
internal enum class StudyStage(val title: String) {
    QUESTION("Question"), SETUP("Apparatus and safety"), PREDICT("Prediction"),
    CAPTURE("Measure"), TABLE("Table"), GRAPH("Graph"), INFER("Inference"),
    VIVA("Practice assessment"), REVIEW("Review")
}

internal data class AssessmentQuestion(
    val prompt: String, val options: List<String>, val key: Int, val modelAnswer: String
)

internal data class RubricLine(val dimension: String, val met: Boolean, val feedback: String)

/**
 * One stepwise practice assessment. Answers can be revised until the explicit final
 * submission; model answers and rubric feedback stay hidden until then.
 */
internal class Assessment(questions: List<AssessmentQuestion>) {
    private val items = questions.toList()
    val questions get() = items
    var choices by mutableStateOf(List(items.size) { null as Int? })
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
    val name: String, val question: String, val safety: List<String>, val units: String
) {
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
        assessment = Assessment(assessmentQuestions())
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
            notice = "Answers stay as they are. Submit when you are sure."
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
        StudyStage.SETUP -> "Apparatus and safety. ${safety.firstOrNull().orEmpty()}"
        StudyStage.PREDICT -> "Prediction. ${prediction ?: "Choose your prediction."}"
        StudyStage.TABLE -> "Table. " + tableLines().firstOrNull().orEmpty()
        StudyStage.GRAPH -> "Graph. Play or step through the points."
        StudyStage.INFER -> "Inference. " + inference().firstOrNull().orEmpty()
        StudyStage.VIVA -> if (assessment.submitted) "Assessment submitted. Read the rubric feedback."
            else "Practice assessment. Answer every question, then submit."
        StudyStage.CAPTURE -> "Measurement."
        StudyStage.REVIEW -> savedDoc?.let { "Saved investigation ${it.title} reopened." } ?: "Review."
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
    name = "Pendulum length study",
    question = "How does the length of the string change the time of one swing?",
    safety = listOf(
        "Use a stable support such as a table edge or doorway. Keep the knot tight and the bob light.",
        "Keep every swing small, about a hand width to each side.",
        "Keep the phone stationary and outside the swing. Nothing should strike the phone.",
        "Measure from the pivot to the centre of the bob."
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

    override val predictionOptions = listOf(
        "A longer string takes more time per swing.",
        "A longer string takes less time per swing.",
        "The length does not change the time per swing."
    )

    override fun assessmentQuestions() = listOf(
        AssessmentQuestion(
            "When the string is longer, the time for one complete swing…",
            listOf("Gets longer", "Gets shorter", "Stays about the same"), 0,
            "The timings should take longer for longer strings, because the period grows with the square root of length."
        ),
        AssessmentQuestion(
            "The graph of time squared against length should be…",
            listOf("A straight line rising with length", "A flat line", "Random scatter"), 0,
            "Time squared rises in a straight line with length for small swings, so T squared equals about 4.03 seconds squared per metre."
        ),
        AssessmentQuestion(
            "How do you judge the uncertainty of one length?",
            listOf("Compare repeated runs at the same length",
                "Compare runs at different lengths", "Use the fastest run only"), 0,
            "Repeated runs at the same length show how much your timing itself moves."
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
        notice = "Timing runs at ${metres.number()} m. Count ${cycles} complete swings."
        return true
    }

    fun startTiming() {
        if (stage != StudyStage.CAPTURE || timing || activeMetres == null) return
        timingStartMs = System.currentTimeMillis()
        timing = true
        notice = "Timing. Count ${cycles} complete swings."
    }

    fun stopTiming(): Boolean {
        val start = timingStartMs ?: return false
        timingStartMs = null
        timing = false
        val target = lengths.firstOrNull { it.metres == activeMetres } ?: return false
        val seconds = (System.currentTimeMillis() - start) / 1000.0
        if (seconds < 0.2 || seconds > 600) {
            notice = "That timing was too long or too short. Try again."
            return false
        }
        val run = SwingRun(seconds, cycles, StoredReading.MANUAL)
        if (!plausiblePeriod(run.period, target.metres)) {
            notice = "That time does not fit this length. Check the swing count and try again."
            return false
        }
        val record = LengthRecord(target.metres, target.runs + run)
        lengths[lengths.indexOfFirst { it.metres == target.metres }] = record
        lastRun = run
        notice = "Saved. T = ${run.period.measured()} seconds."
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
        notice = "Simulated. T = ${run.period.measured()} seconds. Clearly labelled simulation, not a measurement."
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
        notice = "Last run removed."
    }

    val currentLength get() = activeMetres ?: lengths.lastOrNull()?.metres
    private val expectedSlope = 4 * PI * PI / 9.81

    override fun tableLines(): List<String> {
        val lines = ArrayList<String>()
        lengths.forEach { record ->
            if (record.runs.isEmpty()) {
                lines.add("Length ${record.metres.number()} m. No timing yet.")
                return@forEach
            }
            val runs = record.runs.joinToString(", ") { it.period.measured() }
            lines.add("Length ${record.metres.number()} m. Runs: ${runs.take(200)}. " +
                "Mean T ${record.period.measured()} s. T squared ${record.squared.measured()} s². " +
                "Spread ${record.spread.measured()} s. ${record.runs.size} run(s).")
        }
        if (lengths.isEmpty()) lines.add("No runs yet.")
        return lines
    }

    override fun graphSeries(): Series? = studyMarks()?.let { Series(Quantity.TIME2, it) }

    override fun inference(): List<String> {
        val lines = ArrayList<String>()
        if (!enough) {
            lines.add("Add timings at a second length before drawing an inference.")
            return lines
        }
        val first = measuredLengths.first()
        val last = measuredLengths.last()
        val slope = (last.squared - first.squared) / (last.metres - first.metres)
        lines.add("From ${first.metres.number()} m to ${last.metres.number()} m, " +
            "T squared changed by ${(last.squared - first.squared).measured()} s² per " +
            "${(last.metres - first.metres).number()} m.")
        if (slope <= 0) {
            lines.add("Your timings do not rise with length, so there is no meaningful slope. " +
                "Repeat runs at each length and check the swing count.")
            return lines
        }
        lines.add("Your slope is ${slope.measured()} s² per metre. " +
            "The expected slope for small swings is about ${expectedSlope.measured()} s² per metre.")
        val gEstimate = 4 * PI * PI / slope
        lines.add("As practice, this slope would give g = ${gEstimate.measured()} m/s². " +
            "The accepted value is about 9.81 m/s². This is a practice estimate, not a calibrated measurement.")
        val within = abs(slope - expectedSlope) <= 0.45 * expectedSlope
        val rising = last.period > first.period
        lines.add(when {
            within && rising -> "Your timings support the expected pattern: longer strings, longer swings, " +
                "and a straight line within your spread."
            !rising -> "Your timings do not rise with length. Repeat runs at the same length and check the count."
            else -> "Your slope is far from the expected line. Repeat each length and compare the spread."
        })
        val spreadLine = lengths.filter { it.runs.size >= 2 }
            .maxByOrNull { it.spread }
        spreadLine?.let { record ->
            lines.add("Timing uncertainty: repeated runs at ${record.metres.number()} m differ by " +
                "${record.spread.measured()} s. Judge conclusions against this spread.")
        }
        return lines
    }

    override fun rubric(): List<RubricLine> {
        val correct = assessment.correctness()
        val process = prediction != null
        val evidence = enough && repeated
        return listOf(
            RubricLine("Process", process, if (process)
                "Prediction made before measuring. Good practice."
            else "Make a prediction before the next capture so you can test it."),
            RubricLine("Evidence", evidence, if (evidence)
                "Two or more lengths measured, with a repeated run to show timing spread."
            else "Add another length and repeat one length to show the timing spread."),
            RubricLine("Reasoning", correct.all { it }, buildString {
                append("Assessment answers: ")
                append(correct.count { it })
                append(" of ")
                append(correct.size)
                append(" supported by the data. ")
                if (correct.all { it }) append("Model answers are shown with each question.")
                else append("Read the model answers with each question and try the assessment again.")
            })
        )
    }

    /** Readings as Marks so "my readings" questions can compute from them. */
    fun studyMarks(): List<Mark>? = measuredLengths.takeIf { it.isNotEmpty() }?.mapIndexed { index, record ->
        Mark(index, "Length ${record.metres.number()} m",
            Point(record.metres, record.squared))
    }

    override fun rows(): List<StudyRow> = lengths.flatMap { record ->
        record.runs.map { run ->
            StudyRow(
                "Length ${record.metres.number()} m, ${run.cycles} swings",
                record.metres, run.period,
                "T = ${run.period.measured()} s, T² = ${(run.period * run.period).measured()} s², " +
                    if (run.origin == StoredReading.SIMULATION) "simulation" else "manual timing",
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
            "${measuredLengths.size} lengths, ${lengths.sumOf { it.runs.size }} runs")
        if (model.persistStudy(doc)) {
            savedId = doc.id
            markSaved(doc)
            return true
        }
        return false
    }

    private fun titleFor() = savedDoc?.title ?: "Pendulum lengths · ${measuredLengths.size} lengths"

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
    name = "Dissolving study",
    question = "Does stirring change how long equal portions of sugar take to dissolve in equal volumes of room-temperature water?",
    safety = listOf(
        "Use room-temperature water only. Never use hot water near the phone.",
        "Keep water and the phone apart. The phone stays on the table, away from the glasses.",
        "Use the same volume of water and the same portion of sugar in every trial.",
        "Stir gently and at a steady rate for the whole stirred trial."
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

    override val predictionOptions = listOf(
        "Stirring dissolves the sugar faster.",
        "Stirring dissolves the sugar slower.",
        "Stirring makes no difference."
    )

    override fun assessmentQuestions() = listOf(
        AssessmentQuestion(
            "What must stay the same between trials for a fair comparison?",
            listOf("Water volume, sugar portion and temperature",
                "The person who stirs", "Nothing, any trial is fair"), 0,
            "Equal volumes, equal portions and the same water temperature let only the stirring differ."
        ),
        AssessmentQuestion(
            "How should the endpoint be recorded?",
            listOf("When a partner confirms no grains are visible",
                "When the first grain disappears", "After a fixed time"), 0,
            "A partner-confirmed endpoint, with who observed it recorded, avoids one person's guess."
        ),
        AssessmentQuestion(
            "Your two stirred trials took 40 and 48 seconds. The best statement is…",
            listOf("The spread suggests timing uncertainty of several seconds",
                "The first trial was wrong", "The sugar was different"), 0,
            "The difference between repeated trials under the same conditions shows the uncertainty."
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
        notice = if (stirred) "Timing. Start the gentle stirring now and keep it steady."
        else "Timing. Do not stir. Watch for the last grain."
    }

    fun stopTrial(): Boolean {
        val start = timingStartMs ?: return false
        timingStartMs = null
        timing = false
        val seconds = (System.currentTimeMillis() - start) / 1000.0
        if (seconds < 1 || seconds > 1800) {
            notice = "That trial was too short or too long. Try again."
            return false
        }
        val who = observer ?: "Partner"
        trials.add(DissolveTrial(stirred, seconds, who, StoredReading.MANUAL))
        notice = "Saved. ${if (stirred) "Stirred" else "Unstirred"} trial, ${seconds.measured()} seconds. " +
            "Endpoint recorded by $who."
        return true
    }

    fun undoLast() {
        if (trials.isNotEmpty()) {
            trials.removeAt(trials.lastIndex)
            notice = "Last trial removed."
        }
    }

    private fun mean(list: List<DissolveTrial>) =
        if (list.isEmpty()) 0.0 else list.map { it.seconds }.average()
    private fun spread(list: List<DissolveTrial>) =
        if (list.size < 2) 0.0 else list.maxOf { it.seconds } - list.minOf { it.seconds }

    override fun tableLines(): List<String> {
        val lines = ArrayList<String>()
        trials.forEachIndexed { index, trial ->
            lines.add("Trial ${index + 1}. ${if (trial.stirred) "Stirred" else "Unstirred"}. " +
                "${trial.seconds.measured()} seconds. Endpoint observed by ${trial.observer}.")
        }
        if (trials.isEmpty()) lines.add("No trials yet.")
        return lines
    }

    override fun graphSeries(): Series? {
        if (trials.isEmpty()) return null
        return Series(Quantity.DISSOLVING, trials.mapIndexed { index, trial ->
            Mark(index, "${if (trial.stirred) "Stirred" else "Unstirred"} trial ${index + 1}",
                Point(index + 1.0, trial.seconds))
        })
    }

    override fun inference(): List<String> {
        val lines = ArrayList<String>()
        if (!enough) {
            lines.add("Record at least one stirred and one unstirred trial before an inference.")
            return lines
        }
        val stirredMean = mean(stirredTrials)
        val unstirredMean = mean(unstirredTrials)
        lines.add("Stirred mean ${stirredMean.measured()} seconds over ${stirredTrials.size} trial(s). " +
            "Unstirred mean ${unstirredMean.measured()} seconds over ${unstirredTrials.size} trial(s).")
        val delta = stirredMean - unstirredMean
        val largestSpread = max(spread(stirredTrials), spread(unstirredTrials))
        lines.add("Stirred trials were ${abs(delta).measured()} seconds " +
            (if (delta < 0) "faster" else "slower") + " than unstirred trials.")
        lines.add("Trial spread: ${largestSpread.measured()} seconds. " +
            "If the difference is smaller than the spread, treat the result as uncertain and repeat.")
        return lines
    }

    override fun rubric(): List<RubricLine> {
        val correct = assessment.correctness()
        val process = prediction != null
        val evidence = enough && repeated
        return listOf(
            RubricLine("Process", process, if (process)
                "Prediction made before measuring. Good practice."
            else "Make a prediction before the next trial so you can test it."),
            RubricLine("Evidence", evidence, if (evidence)
                "Both conditions measured, with a repeated trial and recorded observer."
            else "Measure both conditions, repeat one of them and record who observed the endpoint."),
            RubricLine("Reasoning", correct.all { it }, buildString {
                append("Assessment answers: ")
                append(correct.count { it })
                append(" of ")
                append(correct.size)
                append(" supported by the data. ")
                if (correct.all { it }) append("Model answers are shown with each question.")
                else append("Read the model answers with each question and try the assessment again.")
            })
        )
    }

    /** Trials as Marks so "my readings" questions can compute from them. */
    fun dissolveMarks(): List<Mark>? = if (trials.isEmpty()) null else trials.mapIndexed { index, trial ->
        Mark(index, "Trial ${index + 1}", Point(index + 1.0, trial.seconds))
    }

    override fun rows(): List<StudyRow> = trials.mapIndexed { index, trial ->
        StudyRow("Trial ${index + 1} · ${if (trial.stirred) "stirred" else "unstirred"}",
            index + 1.0, trial.seconds, "Endpoint observed by ${trial.observer}", trial.origin)
    }

    override fun saveModel(model: LabModel): Boolean {
        val answers = assessment.questions.mapIndexed { index, question ->
            StoredAnswer(index, trials.lastOrNull()?.seconds ?: 0.0,
                assessment.choices[index]?.let { question.options[it] } ?: "",
                "", null, null, null)
        }
        val doc = InvestigationDoc.fromStudy(savedId, titleFor(), InvestigationDoc.DISSOLVE,
            name, units, false, rows(), prediction, answers, assessment.explanation,
            "${trials.size} trials")
        if (model.persistStudy(doc)) {
            savedId = doc.id
            markSaved(doc)
            return true
        }
        return false
    }

    private fun titleFor() = savedDoc?.title ?: "Dissolving · ${trials.size} trials"
}
