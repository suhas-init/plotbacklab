package org.plotback.lab.domain

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs

/** Where a timing came from. Different sources are never fitted together. */
enum class Provenance(private val english: String, val live: Boolean) {
    MANUAL(en("Manual timing"), true),
    CAMERA(en("Camera timing, experimental"), true),
    DUO(en("Two-phone camera station"), true),
    SUPPLIED(en("Supplied practice data"), false),
    SIMULATED(en("Simulation"), false);
    val label: String get() = tx(english)

    companion object {
        fun parse(name: String?) = entries.firstOrNull { it.name == name }
    }
}

fun Double.oneDp(): String = String.format(Locale.US, "%.1f", this)
fun Double.twoDp(): String = String.format(Locale.US, "%.2f", this)

/**
 * One finished timed interval. [cycles] is null when unknown; a count that was never
 * confirmed makes the timing unusable. A measured zero is not the same as unknown.
 */
data class TimedObservation(
    val id: String, val metres: Double?, val totalSeconds: Double, val cycles: Int?,
    val countConfirmed: Boolean, val provenance: Provenance
) {
    val usable: Boolean
        get() = countConfirmed && cycles != null && cycles > 0 && totalSeconds.isFinite() && totalSeconds > 0
    val period: Double? get() = if (usable) totalSeconds / cycles!! else null
    val periodSquared: Double? get() = period?.let { it * it }
}

enum class TrialDecision(private val english: String) {
    KEEP(en("Keep the entry")), CORRECT(en("Correct the entry")), REPEAT(en("Repeat the timing"));
    val label: String get() = tx(english)
}

enum class Fault(private val english: String) {
    NONE(en("Nothing is wrong with this record")),
    TOTAL_AS_PERIOD(en("A total time was written as one period")),
    MISTYPED(en("The total was typed or copied wrongly")),
    LOST_COUNT(en("The number of complete cycles is not known"));
    val label: String get() = tx(english)
}

enum class Meaning(private val english: String) {
    ONE_CYCLE(en("The time for one complete cycle")),
    TOTAL(en("The total time for all the cycles")),
    DOES_NOT_MATCH(en("A number that does not match the timer")),
    CANNOT_TELL(en("I cannot tell without the count"));
    val label: String get() = tx(english)
}

enum class Confidence(private val english: String) {
    LOW(en("Not sure")), MEDIUM(en("Fairly sure")), HIGH(en("Very sure"));
    val label: String get() = tx(english)
}

enum class Column(private val english: String) {
    PERIOD(en("Period")), TOTAL(en("Total time for the cycles"));
    val label: String get() = tx(english)
}

/** What the student has written, set beside what the original timer showed. Never edited. */
data class TrialRecord(
    val id: String, val title: String, val setting: String, val column: Column, val written: Double,
    val timerSeconds: Double, val cycles: Int?, val countReliable: Boolean,
    val provenance: Provenance, val repeatSeconds: Double? = null
) {
    val usableCount get() = countReliable && cycles != null && cycles > 0

    val fault: Fault get() = when {
        !usableCount -> Fault.LOST_COUNT
        column == Column.PERIOD && abs(written - timerSeconds) <= TOLERANCE -> Fault.TOTAL_AS_PERIOD
        column == Column.PERIOD && abs(written - timerSeconds / cycles!!) <= TOLERANCE -> Fault.NONE
        column == Column.TOTAL && abs(written - timerSeconds) <= TOLERANCE -> Fault.NONE
        else -> Fault.MISTYPED
    }

    val expectedDecision: TrialDecision get() = when (fault) {
        Fault.NONE -> TrialDecision.KEEP
        Fault.LOST_COUNT -> TrialDecision.REPEAT
        else -> TrialDecision.CORRECT
    }

    val expectedMeaning: Meaning get() = when (fault) {
        Fault.NONE -> if (column == Column.PERIOD) Meaning.ONE_CYCLE else Meaning.TOTAL
        Fault.TOTAL_AS_PERIOD -> Meaning.TOTAL
        Fault.MISTYPED -> Meaning.DOES_NOT_MATCH
        Fault.LOST_COUNT -> Meaning.CANNOT_TELL
    }

    /** Period from the original timer and a reliable count. Null otherwise: never guessed. */
    val truePeriod: Double? get() = if (usableCount) timerSeconds / cycles!! else null

    val writtenText get() = tx("%s %s seconds", column.label, written.oneDp())

    companion object {
        /** Stated resolution of a hand-read timer display, in seconds. */
        const val TOLERANCE = 0.05
    }
}

data class TrialResponse(
    val meaning: Meaning?, val derivedPeriod: Double?, val cannotDerive: Boolean,
    val decision: TrialDecision?, val reason: Fault?, val ownWords: String, val confidence: Confidence?
) {
    val explained get() = reason != null || ownWords.isNotBlank()
    val complete get() = meaning != null && (derivedPeriod != null || cannotDerive) && decision != null &&
        explained && confidence != null
}

data class TrialGrade(
    val meaningOk: Boolean, val derivationOk: Boolean, val decisionOk: Boolean, val reasonOk: Boolean,
    val feedback: List<String>
) {
    val allOk get() = meaningOk && derivationOk && decisionOk && reasonOk
}

/** Grades the observed quantity and the explanation. Closeness to a theory value earns nothing. */
fun grade(record: TrialRecord, response: TrialResponse): TrialGrade {
    val fault = record.fault
    val meaningOk = response.meaning == record.expectedMeaning
    val truth = record.truePeriod
    val derivationOk = when {
        truth == null -> response.cannotDerive && response.derivedPeriod == null
        else -> !response.cannotDerive && response.derivedPeriod?.let { abs(it - truth) <= 0.005 } == true
    }
    val decisionOk = response.decision == record.expectedDecision
    val reasonOk = response.reason == fault
    val lines = ArrayList<String>()
    lines += when (fault) {
        Fault.TOTAL_AS_PERIOD ->
            tx("The %s seconds is the total for %s complete cycles. One period is %s divided by %s, which is %s seconds. Period squared is %s seconds squared. The original timer reading stays; the corrected copy is a new entry.",
                record.timerSeconds.oneDp(), record.cycles, record.timerSeconds.oneDp(), record.cycles, truth!!.oneDp(), (truth * truth).oneDp())
        Fault.LOST_COUNT ->
            tx("Without a reliable count of complete cycles, the period cannot be worked out, even if some value would look sensible. A value from a formula is not a measurement. Repeat the timing.")
        Fault.MISTYPED ->
            tx("The timer showed %s seconds but the notebook has %s. Copy the original reading into a corrected entry and keep the first one.",
                record.timerSeconds.oneDp(), record.written.oneDp())
        Fault.NONE ->
            tx("The entry matches the timer, the label and the count. Keep it. ") +
                (truth?.let { tx("One period is %s seconds.", it.oneDp()) } ?: "")
    }
    if (!derivationOk) lines += if (truth == null) {
        tx("You gave a period, but with no reliable count there is nothing to divide by.")
    } else tx("Your period was not the total divided by the count. Expected %s seconds.", truth.oneDp())
    if (!decisionOk) lines += tx("Your decision was '%s'. The evidence supports '%s'.", response.decision?.label, record.expectedDecision.label)
    if (!reasonOk && response.reason != null) lines += tx("Your reason was '%s'. This record shows: %s.", response.reason.label, fault.label)
    return TrialGrade(meaningOk, derivationOk, decisionOk, reasonOk, lines)
}

/** An unseen item for transfer: eight complete cycles in twelve seconds. */
object Transfer {
    const val TOTAL = 12.0
    const val CYCLES = 8
    const val PERIOD = 1.5
    val PROMPT = en("A new timer reads 12.0 seconds for eight complete cycles. What is one period, in seconds?")

    fun check(answer: Double?): String = when {
        answer == null -> tx("Enter a number of seconds.")
        abs(answer - PERIOD) <= 0.005 -> tx("Correct. 12.0 divided by 8 is 1.5 seconds. Period squared is 2.25 seconds squared.")
        abs(answer - TOTAL) <= 0.005 -> tx("That is the total for eight cycles, not one period. Divide by 8.")
        abs(answer - TOTAL * CYCLES) <= 0.005 -> tx("That multiplied the total by the count. Divide instead.")
        else -> tx("Not yet. One period is the total time divided by the number of complete cycles.")
    }

    fun correct(answer: Double?) = answer != null && abs(answer - PERIOD) <= 0.005
}

/** The practice records. The notebook value 20.0 is the same in all four. */
object TrialBank {
    val all: List<TrialRecord> = listOf(
        TrialRecord("total-as-period", en("Timer note, case A"),
            en("At about one metre, a timer recorded 20.0 seconds for ten complete cycles. The notebook says period 20.0 seconds."),
            Column.PERIOD, 20.0, 20.0, 10, true, Provenance.SUPPLIED),
        TrialRecord("lost-count", en("Timer note, case B"),
            en("A timer recorded 20.0 seconds. The student lost count of the swings. The notebook says period 20.0 seconds."),
            Column.PERIOD, 20.0, 20.0, null, false, Provenance.SUPPLIED, repeatSeconds = 20.4),
        TrialRecord("labelled-total", en("Timer note, case C"),
            en("A timer recorded 20.0 seconds for ten complete cycles. The notebook column is total time for the cycles and says 20.0 seconds."),
            Column.TOTAL, 20.0, 20.0, 10, true, Provenance.SUPPLIED),
        TrialRecord("mistyped-total", en("Timer note, case D"),
            en("The timer display showed 20.0 seconds for ten complete cycles. The notebook column is total time and says 200.0 seconds."),
            Column.TOTAL, 200.0, 20.0, 10, true, Provenance.SUPPLIED)
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    /** A stable, session-specific order. The same seed always gives the same order. */
    fun ordered(seed: Long): List<TrialRecord> = all.shuffled(java.util.Random(seed))
}

sealed interface Fit {
    data class Ok(
        val slope: Double, val intercept: Double, val points: Int, val lengths: Int,
        val excluded: Int, val provenance: Provenance
    ) : Fit {
        /** g = 4π² / slope, in metres per second squared. */
        val g get() = 4 * PI * PI / slope
    }
    data class Rejected(val reason: String) : Fit
}

const val EXPECTED_SLOPE = 4 * PI * PI / 9.81

/** Least squares for T² against L. Refuses anything that would give a misleading line. */
fun fitPeriodSquared(all: List<TimedObservation>): Fit {
    val withLength = all.filter { it.metres != null }
    val usable = withLength.filter { it.usable && it.metres!! in 0.05..2.5 }
    val excluded = all.size - usable.size
    if (usable.isEmpty()) return Fit.Rejected(en("There are no confirmed timings with a length yet. I need another observation."))
    if (usable.map { it.provenance }.distinct().size > 1) {
        return Fit.Rejected(en("These timings come from different sources. Do not combine supplied, simulated and live timings. Keep one source."))
    }
    val lengths = usable.map { Math.round(it.metres!! * 1000) }.distinct()
    if (lengths.size < 2) return Fit.Rejected(en("All timings are at the same length. A line needs at least two different lengths. I need another observation."))
    val xs = usable.map { it.metres!! }
    val ys = usable.map { it.periodSquared!! }
    val mx = xs.average()
    val my = ys.average()
    val sxx = xs.sumOf { (it - mx) * (it - mx) }
    if (sxx < 1e-9) return Fit.Rejected(en("The lengths are too close together to fit a line."))
    val slope = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) } / sxx
    if (!slope.isFinite() || slope <= 0) {
        return Fit.Rejected(en("T squared does not rise with length in these timings. Check the counts and repeat a timing."))
    }
    return Fit.Ok(slope, my - slope * mx, usable.size, lengths.size, excluded, usable.first().provenance)
}

/** Hand timing uncertainty, assumed 0.2 s for start and stop together unless the learner measures their own. */
fun periodUncertainty(cycles: Int, handSeconds: Double = 0.2): Double =
    if (cycles <= 0) Double.NaN else handSeconds / cycles

fun squaredUncertainty(period: Double, periodUncertainty: Double) = 2 * period * periodUncertainty

/** The idealised example: lengths 0.25, 0.5625 and 1.0 m, ten complete cycles. Labelled supplied. */
object ExampleGraph {
    val observations: List<TimedObservation> = listOf(
        TimedObservation("example-1", 0.25, 10.0, 10, true, Provenance.SUPPLIED),
        TimedObservation("example-2", 0.5625, 15.0, 10, true, Provenance.SUPPLIED),
        TimedObservation("example-3", 1.0, 20.0, 10, true, Provenance.SUPPLIED)
    )
    val LABEL = en("Idealised example, supplied data. Not your measurement.")
}
