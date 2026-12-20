package org.plotback.lab.domain

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs

/** Where a timing came from. Different sources are never fitted together. */
enum class Provenance(val label: String, val live: Boolean) {
    MANUAL("Manual timing", true),
    CAMERA("Camera timing, experimental", true),
    DUO("Two-phone camera station", true),
    SUPPLIED("Supplied practice data", false),
    SIMULATED("Simulation", false);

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

enum class TrialDecision(val label: String) {
    KEEP("Keep the entry"), CORRECT("Correct the entry"), REPEAT("Repeat the timing")
}

enum class Fault(val label: String) {
    NONE("Nothing is wrong with this record"),
    TOTAL_AS_PERIOD("A total time was written as one period"),
    MISTYPED("The total was typed or copied wrongly"),
    LOST_COUNT("The number of complete cycles is not known")
}

enum class Meaning(val label: String) {
    ONE_CYCLE("The time for one complete cycle"),
    TOTAL("The total time for all the cycles"),
    DOES_NOT_MATCH("A number that does not match the timer"),
    CANNOT_TELL("I cannot tell without the count")
}

enum class Confidence(val label: String) { LOW("Not sure"), MEDIUM("Fairly sure"), HIGH("Very sure") }

enum class Column(val label: String) { PERIOD("Period"), TOTAL("Total time for the cycles") }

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

    val writtenText get() = "${column.label} ${written.oneDp()} seconds"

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
        Fault.TOTAL_AS_PERIOD -> "The ${record.timerSeconds.oneDp()} seconds is the total for ${record.cycles} complete " +
            "cycles. One period is ${record.timerSeconds.oneDp()} divided by ${record.cycles}, which is " +
            "${truth!!.oneDp()} seconds. Period squared is ${(truth * truth).oneDp()} seconds squared. " +
            "The original timer reading stays; the corrected copy is a new entry."
        Fault.LOST_COUNT -> "Without a reliable count of complete cycles, the period cannot be worked out, " +
            "even if some value would look sensible. A value from a formula is not a measurement. Repeat the timing."
        Fault.MISTYPED -> "The timer showed ${record.timerSeconds.oneDp()} seconds but the notebook has " +
            "${record.written.oneDp()}. Copy the original reading into a corrected entry and keep the first one."
        Fault.NONE -> "The entry matches the timer, the label and the count. Keep it. " +
            (truth?.let { "One period is ${it.oneDp()} seconds." } ?: "")
    }
    if (!derivationOk) lines += if (truth == null) {
        "You gave a period, but with no reliable count there is nothing to divide by."
    } else "Your period was not the total divided by the count. Expected ${truth.oneDp()} seconds."
    if (!decisionOk) lines += "Your decision was '${response.decision?.label}'. The evidence supports " +
        "'${record.expectedDecision.label}'."
    if (!reasonOk && response.reason != null) lines += "Your reason was '${response.reason.label}'. " +
        "This record shows: ${fault.label}."
    return TrialGrade(meaningOk, derivationOk, decisionOk, reasonOk, lines)
}

/** An unseen item for transfer: eight complete cycles in twelve seconds. */
object Transfer {
    const val TOTAL = 12.0
    const val CYCLES = 8
    const val PERIOD = 1.5
    const val PROMPT = "A new timer reads 12.0 seconds for eight complete cycles. What is one period, in seconds?"

    fun check(answer: Double?): String = when {
        answer == null -> "Enter a number of seconds."
        abs(answer - PERIOD) <= 0.005 -> "Correct. 12.0 divided by 8 is 1.5 seconds. Period squared is 2.25 seconds squared."
        abs(answer - TOTAL) <= 0.005 -> "That is the total for eight cycles, not one period. Divide by 8."
        abs(answer - TOTAL * CYCLES) <= 0.005 -> "That multiplied the total by the count. Divide instead."
        else -> "Not yet. One period is the total time divided by the number of complete cycles."
    }

    fun correct(answer: Double?) = answer != null && abs(answer - PERIOD) <= 0.005
}

/** The practice records. The notebook value 20.0 is the same in all four. */
object TrialBank {
    val all: List<TrialRecord> = listOf(
        TrialRecord("total-as-period", "Timer note, case A",
            "At about one metre, a timer recorded 20.0 seconds for ten complete cycles. The notebook says period 20.0 seconds.",
            Column.PERIOD, 20.0, 20.0, 10, true, Provenance.SUPPLIED),
        TrialRecord("lost-count", "Timer note, case B",
            "A timer recorded 20.0 seconds. The student lost count of the swings. The notebook says period 20.0 seconds.",
            Column.PERIOD, 20.0, 20.0, null, false, Provenance.SUPPLIED, repeatSeconds = 20.4),
        TrialRecord("labelled-total", "Timer note, case C",
            "A timer recorded 20.0 seconds for ten complete cycles. The notebook column is total time for the cycles and says 20.0 seconds.",
            Column.TOTAL, 20.0, 20.0, 10, true, Provenance.SUPPLIED),
        TrialRecord("mistyped-total", "Timer note, case D",
            "The timer display showed 20.0 seconds for ten complete cycles. The notebook column is total time and says 200.0 seconds.",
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
    if (usable.isEmpty()) return Fit.Rejected("There are no confirmed timings with a length yet. I need another observation.")
    if (usable.map { it.provenance }.distinct().size > 1) {
        return Fit.Rejected("These timings come from different sources. Do not combine supplied, simulated and live timings. " +
            "Keep one source.")
    }
    val lengths = usable.map { Math.round(it.metres!! * 1000) }.distinct()
    if (lengths.size < 2) return Fit.Rejected("All timings are at the same length. A line needs at least two different lengths. " +
        "I need another observation.")
    val xs = usable.map { it.metres!! }
    val ys = usable.map { it.periodSquared!! }
    val mx = xs.average()
    val my = ys.average()
    val sxx = xs.sumOf { (it - mx) * (it - mx) }
    if (sxx < 1e-9) return Fit.Rejected("The lengths are too close together to fit a line.")
    val slope = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) } / sxx
    if (!slope.isFinite() || slope <= 0) {
        return Fit.Rejected("T squared does not rise with length in these timings. Check the counts and repeat a timing.")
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
    const val LABEL = "Idealised example, supplied data. Not your measurement."
}
