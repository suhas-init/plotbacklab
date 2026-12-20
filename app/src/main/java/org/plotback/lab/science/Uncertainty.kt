package org.plotback.lab.science

import org.plotback.lab.domain.Spoken
import kotlin.math.abs
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.sqrt

/**
 * Scientific uncertainty engine, pure Kotlin, fully deterministic. It describes measurement
 * quality without ever deleting or inventing an observation: flagged values stay in the
 * notebook and every recommendation explains itself in English and Hindi.
 */
internal fun bi(english: String, hindi: String) = if (Spoken.hindi) hindi else english
internal fun Double.show(): String = if (isFinite())
    BigDecimal.valueOf(this).round(MathContext(5)).stripTrailingZeros().toPlainString() else "—"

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
        val usable: Boolean get() = value != null && !stale && !interrupted && value.isFinite() && value >= 0 && unit.isNotBlank()
    }

    /** Everything the engine can state about one sample of repeated observations. */
    data class Analysis(
        val total: Int, val usableCount: Int, val missingCount: Int, val staleCount: Int,
        val interruptedCount: Int, val negativeCount: Int, val duplicateCount: Int,
        val mixedUnits: Boolean, val units: List<String>,
        val usable: List<Double>, val mean: Double?, val range: Double?,
        val sampleSd: Double?, val resolution: Double?, val outliers: List<Double>,
        val instrumentStep: Double?, val sufficient: Boolean, val missingValues: Boolean, val staleValues: Boolean,
        val interruptedValues: Boolean
    ) {
        val minimum get() = usable.minOrNull()
        val maximum get() = usable.maxOrNull()
        val adequate get() = sufficient && !staleValues && !interruptedValues &&
            !mixedUnits && usableCount == total && outliers.isEmpty()
    }

    /** A recommendation to repeat, with the reason a scientist would give. */
    data class Advice(val repeat: Boolean, val reason: String)

    /** Mean of the usable observations. Null when there is nothing usable. */
    fun mean(values: List<Double>): Double? =
        values.takeIf { it.isNotEmpty() }?.let { vals -> vals.sumOf { it / vals.size }.takeIf(Double::isFinite) }

    /** Range (max minus min). Null for an empty sample. */
    fun range(values: List<Double>): Double? =
        values.takeIf { it.isNotEmpty() }?.let { (it.max() - it.min()).takeIf(Double::isFinite) }

    /**
     * Sample standard deviation with the n-1 denominator, the honest choice for a small
     * number of repeat readings. Null when fewer than two usable values: one reading has
     * no spread to describe and inventing one would be unjustified precision.
     */
    fun sampleSd(values: List<Double>): Double? {
        if (values.size < 2) return null
        val m = mean(values) ?: return null
        val norm = values.fold(0.0) { n, v -> Math.hypot(n, v - m) }
        return (norm / sqrt(values.size - 1.0)).takeIf(Double::isFinite)
    }

    /** Smallest observed gap only. Instrument resolution must come from the device. */
    fun resolution(values: List<Double>): Double? {
        val distinct = values.distinct().sorted()
        if (distinct.size < 2) return null
        return distinct.zipWithNext { a, b -> b - a }.filter { it > 0 }.minOrNull()?.takeIf(Double::isFinite)
    }

    /**
     * Percentage difference relative to a baseline. Zero protection: a zero baseline has no
     * percentage, and inventing one would be a scientific error, so the result is null and the
     * caller must state an absolute difference instead.
     */
    fun percentageDifference(value: Double, baseline: Double): Double? {
        if (baseline == 0.0) return null
        if (!value.isFinite() || !baseline.isFinite()) return null
        return (abs(value - baseline) / abs(baseline) * 100.0).takeIf(Double::isFinite)
    }

    /** Absolute difference with no percentage claim. Always available, never fabricates a ratio. */
    fun absoluteDifference(value: Double, baseline: Double): Double = abs(value - baseline)

    /**
     * Outlier candidates. A robust median rule (modified z-score with the median absolute
     * deviation) comes first, so one wild value cannot hide itself by inflating the spread;
     * when the cluster is perfectly tight (deviation zero) a conservative non-median review flag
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
        return values.filter { it != median }.distinct().sorted()
    }

    /** For repeat measurements of a nonnegative quantity under one condition. */
    fun analyze(entries: List<Entry>, instrumentStep: Double? = null): Analysis {
        val units = entries.map { it.unit }.distinct()
        val incompatible = units.size > 1 || units.any { it.isBlank() }
        val usableValues = if (incompatible) emptyList() else entries.filter { it.usable }.mapNotNull { it.value }
        val duplicated = entries.filter { !it.missing }.groupBy { it.value }.count { (_, group) -> group.size > 1 }
        return Analysis(
            total = entries.size,
            usableCount = usableValues.size,
            missingCount = entries.count { it.missing },
            staleCount = entries.count { it.stale },
            interruptedCount = entries.count { it.interrupted },
            negativeCount = entries.count { it.value != null && it.value < 0 },
            duplicateCount = duplicated,
            mixedUnits = incompatible,
            units = units,
            usable = usableValues,
            mean = mean(usableValues),
            range = range(usableValues),
            sampleSd = sampleSd(usableValues),
            resolution = resolution(usableValues),
            outliers = outlierCandidates(usableValues),
            instrumentStep = instrumentStep?.takeIf { it.isFinite() && it > 0 },
            sufficient = usableValues.size >= 3,
            missingValues = entries.any { it.missing },
            staleValues = entries.any { it.stale },
            interruptedValues = entries.any { it.interrupted }
        )
    }

    fun recommendation(a: Analysis, unit: String = ""): Advice {
        val reason = when {
            a.mixedUnits -> bi("Check units before comparing.", "तुलना से पहले इकाइयाँ जाँचें।")
            a.interruptedValues -> bi("Repeat interrupted runs.", "अधूरे माप दोहराएँ।")
            a.staleValues -> bi("Replace stale or flagged evidence with a fresh repeat.", "पुराने या संदिग्ध माप की जगह नया माप लें।")
            a.total != a.usableCount -> bi("Check missing or invalid readings.", "छूटे या अमान्य माप जाँचें।")
            !a.sufficient -> bi("Try three repeats with the same controls.", "समान परिस्थितियों में तीन माप आज़माएँ।")
            a.outliers.isNotEmpty() -> bi("Inspect unusual values and repeat before deciding.", "असामान्य मान जाँचें और निर्णय से पहले दोहराएँ।")
            else -> bi("Compare spread with the change of interest.", "फैलाव की तुलना अपेक्षित बदलाव से करें।")
        }
        return Advice(!a.adequate, reason)
    }

    fun explain(a: Analysis, unit: String): String = buildList {
        add(bi("Used ${a.usableCount} of ${a.total}. Missing ${a.missingCount}, flagged ${a.staleCount}, interrupted ${a.interruptedCount}, negative ${a.negativeCount}.",
            "${a.total} में से ${a.usableCount} लिए। छूटे ${a.missingCount}, संदिग्ध ${a.staleCount}, अधूरे ${a.interruptedCount}, ऋणात्मक ${a.negativeCount}।"))
        if (a.duplicateCount > 0) add(bi("Repeated values retained.", "दोहराए मान भी रखे हैं।"))
        fun stat(name: String, v: Double?) { if (v != null) add("$name ${v.show()} $unit.") }
        stat(bi("Minimum","न्यूनतम"), a.minimum)
        stat(bi("Maximum","अधिकतम"), a.maximum)
        stat(bi("Mean","औसत"), a.mean)
        stat(bi("Range","परास"), a.range)
        stat(bi("Sample standard deviation","नमूना मानक विचलन"), a.sampleSd)
        stat(bi("Smallest observed gap","सबसे छोटा देखा गया अंतर"), a.resolution)
        stat(bi("Reported instrument step","बताया उपकरण विभाजन"), a.instrumentStep)
        add(bi("Spread describes repeatability, not instrument accuracy.", "फैलाव दोहराव बताता है, उपकरण की शुद्धता नहीं।"))
        a.outliers.forEach { stat(bi("Unusual value retained","असामान्य मान सुरक्षित"), it) }
        add(recommendation(a).reason)
    }.joinToString(" ")

    fun compare(value: Double, baseline: Double, unit: String): String {
        val gap = absoluteDifference(value, baseline)
        if (!gap.isFinite()) return bi("Invalid difference", "अमान्य अंतर")
        val percent = percentageDifference(value, baseline)
        val suffix = if (percent == null) bi("Percentage undefined.", "प्रतिशत अपरिभाषित।")
            else bi("${percent.show()} percent.", "${percent.show()} प्रतिशत।")
        return bi("The absolute difference is", "निरपेक्ष अंतर") + " ${gap.show()} $unit. $suffix"
    }
}
