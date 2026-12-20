package org.plotback.lab.science

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.plotback.lab.domain.tx
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt

/**
 * Scientific uncertainty engine, pure Kotlin, fully deterministic. It describes measurement
 * quality without ever deleting or inventing an observation: flagged values stay in the
 * notebook and every recommendation explains itself in English and Hindi.
 */
object Uncertainty {

    /** One observation as the notebook recorded it. A null [value] is missing, not zero. */
    data class Entry(
        val label: String, val value: Double?, val unit: String,
        /** Capture-quality note at the moment of saving, e.g. a staleness warning. Null is fresh. */
        val quality: String? = null,
        /** True when the measurement was started and interrupted before it completed. */
        val interrupted: Boolean = false
    ) {
        val missing: Boolean get() = value == null
        val stale: Boolean get() = quality != null
        val usable: Boolean get() = value != null && !stale && !interrupted && value!!.isFinite()
    }

    /** Everything the engine can state about one sample of repeated observations. */
    data class Analysis(
        val total: Int, val usableCount: Int, val missingCount: Int, val staleCount: Int,
        val interruptedCount: Int, val negativeCount: Int, val duplicateCount: Int,
        val mixedUnits: Boolean, val units: List<String>,
        val usable: List<Double>, val mean: Double?, val range: Double?,
        val sampleSd: Double?, val resolution: Double?, val outliers: List<Double>,
        val sufficient: Boolean, val missingValues: Boolean, val staleValues: Boolean,
        val interruptedValues: Boolean
    ) {
        val adequate get() = sufficient && !staleValues && !interruptedValues &&
            !mixedUnits && usableCount >= 3
    }

    /** A recommendation to repeat, with the reason a scientist would give. */
    data class Advice(val repeat: Boolean, val reason: String)

    /** Mean of the usable observations. Null when there is nothing usable. */
    fun mean(values: List<Double>): Double? =
        values.takeIf { it.isNotEmpty() }?.let { vals -> round2(vals.sum() / vals.size) }

    /** Range (max minus min). Null for an empty sample. */
    fun range(values: List<Double>): Double? =
        values.takeIf { it.isNotEmpty() }?.let { round2(it.max() - it.min()) }

    /**
     * Sample standard deviation with the n-1 denominator, the honest choice for a small
     * number of repeat readings. Null when fewer than two usable values: one reading has
     * no spread to describe and inventing one would be unjustified precision.
     */
    fun sampleSd(values: List<Double>): Double? {
        if (values.size < 2) return null
        val m = values.sum() / values.size
        val ss = values.sumOf { (it - m) * (it - m) }
        return round2(sqrt(ss / (values.size - 1)))
    }

    /**
     * Measurement resolution: the smallest step the instrument actually separated. With
     * fewer than two distinct values the resolution cannot be observed, so it stays unknown.
     */
    fun resolution(values: List<Double>): Double? {
        val distinct = values.distinct().sorted()
        if (distinct.size < 2) return null
        return distinct.zipWithNext { a, b -> b - a }.filter { it > 0 }.minOrNull()?.let(::round2)
    }

    /**
     * Percentage difference relative to a baseline. Zero protection: a zero baseline has no
     * percentage, and inventing one would be a scientific error, so the result is null and the
     * caller must state an absolute difference instead.
     */
    fun percentageDifference(value: Double, baseline: Double): Double? {
        if (baseline == 0.0) return null
        if (!value.isFinite() || !baseline.isFinite()) return null
        return round2(abs(value - baseline) / abs(baseline) * 100.0)
    }

    /** Absolute difference with no percentage claim. Always available, never fabricates a ratio. */
    fun absoluteDifference(value: Double, baseline: Double): Double = round2(abs(value - baseline))

    /**
     * Outlier candidates. A robust median rule (modified z-score with the median absolute
     * deviation) comes first, so one wild value cannot hide itself by inflating the spread;
     * when the cluster is perfectly tight (deviation zero) the ordinary three-sigma rule
     * applies. Candidates are flagged for the student to look at; the engine never discards.
     */
    fun outlierCandidates(values: List<Double>): List<Double> {
        if (values.size < 3) return emptyList()
        val sorted = values.sorted()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2]
        else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2
        val deviations = values.map { abs(it - median) }.sorted()
        val mad = if (deviations.size % 2 == 1) deviations[deviations.size / 2]
        else (deviations[deviations.size / 2 - 1] + deviations[deviations.size / 2]) / 2
        if (mad > 0) {
            // 0.6745 scales MAD to a standard-deviation equivalent; 3.5 is the standard flag.
            return values.filter { 0.6745 * abs(it - median) / mad > 3.5 }.distinct().sorted()
        }
        val sd = sampleSd(values) ?: return emptyList()
        if (sd <= 0.0) return emptyList()
        val m = values.sum() / values.size
        return values.filter { abs(it - m) > 3 * sd }.distinct().sorted()
    }

    /** Full analysis of one recorded sample. */
    fun analyze(entries: List<Entry>): Analysis {
        val usableValues = entries.filter { it.usable }.map { it.value!! }
        val units = entries.map { it.unit }.distinct()
        val duplicated = entries.filter { !it.missing }.groupBy { it.value }.count { (_, group) -> group.size > 1 }
        return Analysis(
            total = entries.size,
            usableCount = usableValues.size,
            missingCount = entries.count { it.missing },
            staleCount = entries.count { it.stale },
            interruptedCount = entries.count { it.interrupted },
            negativeCount = entries.count { it.value != null && it.value < 0 },
            duplicateCount = duplicated,
            mixedUnits = units.size > 1,
            units = units,
            usable = usableValues,
            mean = mean(usableValues),
            range = range(usableValues),
            sampleSd = sampleSd(usableValues),
            resolution = resolution(usableValues),
            outliers = outlierCandidates(usableValues),
            // Two usable readings can be compared but not trusted: a spread needs three.
            sufficient = usableValues.size >= 3,
            missingValues = entries.any { it.missing },
            staleValues = entries.any { it.stale },
            interruptedValues = entries.any { it.interrupted }
        )
    }

    /**
     * Controlled-repeat recommendation, deterministic priority order. Returns the scientist's
     * reason in English and Hindi; explains that a repeat adds evidence, it never erases one.
     */
    fun recommendation(a: Analysis, unit: String = ""): Advice {
        val u = if (unit.isBlank()) "" else " $unit"
        return when {
            a.usableCount == 0 ->
                Advice(true, tx("No usable reading remains. Take fresh measurements under the same conditions before using this set."))
            a.interruptedValues ->
                Advice(true, tx("At least one measurement was interrupted. An interrupted run never counts as an observation. Repeat it under the same conditions."))
            a.staleValues ->
                Advice(true, tx("At least one reading is marked stale. A new reading under the same conditions is needed; the stale one stays recorded as it was."))
            a.mixedUnits ->
                Advice(true, tx("The entries mix units (%s). Write each value with its unit and repeat with matching units before comparing.", a.units.joinToString(tx(" and "))))
            a.usableCount < 2 ->
                Advice(true, tx("Only one usable reading exists. Repeat the measurement under the same conditions so the value can be checked."))
            a.usableCount < 3 ->
                Advice(true, tx("Two readings can be compared but not trusted: with two values the spread cannot be told apart from a mistake. A third controlled repeat would allow that."))
            a.outliers.isNotEmpty() ->
                Advice(true, tx("One value lies far from the others%s. Do not delete it: repeat the measurement and let the new evidence decide.", u))
            a.negativeCount > 0 ->
                Advice(true, tx("A negative value appears in a quantity that cannot be negative. Repeat the measurement and keep the original recorded as it was."))
            else ->
                Advice(false, tx("No repeat is needed. The %s usable readings agree closely enough for this experiment.", a.usableCount))
        }
    }

    /**
     * A spoken, readable summary of the sample. Avoids unjustified precision (values keep the
     * precision the student entered; means get two decimals at most) and never states a
     * cause. Available in English and Hindi.
     */
    fun explain(a: Analysis, unit: String): String {
        val u = if (unit.isBlank()) "" else " $unit"
        val parts = ArrayList<String>()
        if (a.total == 0) return tx("No observations recorded yet.")
        parts += tx("Observations: %s recorded, %s usable.", a.total, a.usableCount)
        if (a.missingCount > 0) parts += tx("%s observation(s) are missing.", a.missingCount)
        if (a.staleCount > 0) parts += tx("%s observation(s) are marked stale.", a.staleCount)
        if (a.interruptedCount > 0) parts += tx("%s measurement(s) were interrupted.", a.interruptedCount)
        if (a.duplicateCount > 0) parts += tx("%s value(s) appear more than once. A repeat under the same conditions shows whether they agree by chance.", a.duplicateCount)
        a.mean?.let { parts += tx("Mean of the usable readings: %s%s.", it, u) }
        a.range?.let { parts += tx("Range from lowest to highest: %s%s.", it, u) }
        a.sampleSd?.let { parts += tx("Sample spread (standard deviation): %s%s. With %s readings this is an estimate, not a certainty.", it, u, a.usableCount) }
        a.resolution?.let { parts += tx("Smallest step the instrument separated: %s%s.", it, u) }
        a.outliers.takeIf { it.isNotEmpty() }?.let {
            parts += tx("Value(s) far from the rest: %s. They stay recorded; a repeat decides.", it.joinToString(", "))
        }
        if (a.mixedUnits) parts += tx("The entries mix units: %s.", a.units.joinToString(tx(" and ")))
        parts += recommendation(a, unit).reason
        return parts.joinToString(" ")
    }

    /** Compares one value with a baseline with zero protection. */
    fun compare(value: Double, baseline: Double, unit: String): String {
        val u = if (unit.isBlank()) "" else " $unit"
        val absolute = absoluteDifference(value, baseline)
        val percent = percentageDifference(value, baseline)
        return when {
            baseline == 0.0 -> tx("Baseline is zero. A percentage difference against zero has no meaning, so state the absolute difference: %s%s.", absolute, u)
            percent == null -> tx("The difference cannot be stated as a percentage. Absolute difference: %s%s.", absolute, u)
            else -> tx("Difference from the baseline: %s%s, which is %s percent.", absolute, u, percent)
        }
    }

    /** Rounds to two decimals to avoid unjustified precision in spoken numbers. */
    internal fun round2(value: Double): Double = round(value * 100.0) / 100.0
}
