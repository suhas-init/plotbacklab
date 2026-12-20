package org.plotback.lab.domain

import java.math.BigDecimal
import kotlin.math.abs

/**
 * Pure helpers for finding and comparing graph readings without walking every point.
 * Ties are decided at the precision the app shows and speaks, so what the learner hears
 * is what is compared. Percentages are never computed here.
 */
object GraphTools {
    private fun shown(series: Series, mark: Mark): BigDecimal = BigDecimal(series.value(mark))

    /** Ids of the highest or lowest points, in graph order. More than one means a tie at shown precision. */
    fun extremeIds(series: Series, highest: Boolean): List<Int> {
        val marks = series.marks
        if (marks.isEmpty()) return emptyList()
        val values = marks.map { shown(series, it) }
        val best = if (highest) values.max() else values.min()
        return marks.filterIndexed { i, _ -> values[i].compareTo(best) == 0 }.map { it.id }
    }

    /** The next tied extreme after [currentId], wrapping. Returns the mark and a spoken announcement. */
    fun jumpToExtreme(series: Series, highest: Boolean, currentId: Int?): Pair<Mark, String>? {
        val ids = extremeIds(series, highest)
        if (ids.isEmpty()) return null
        val position = ids.indexOf(currentId).let { if (it < 0) 0 else (it + 1) % ids.size }
        val mark = series.marks.first { it.id == ids[position] }
        val word = if (highest) "Highest" else "Lowest"
        val tie = if (ids.size > 1) " Tie ${position + 1} of ${ids.size} at the same shown value." else ""
        return mark to "$word. ${series.description(mark)}$tie"
    }

    /** The later point of the largest step between neighbours. The first one wins a tie. */
    fun largestChange(series: Series): Pair<Mark, String>? {
        val marks = series.marks
        if (marks.size < 2) return null
        var best = 1
        var size = BigDecimal.valueOf(-1)
        for (i in 1 until marks.size) {
            val step = (shown(series, marks[i]) - shown(series, marks[i - 1])).abs()
            if (step > size) { size = step; best = i }
        }
        val from = marks[best - 1]
        val to = marks[best]
        return to to "Largest change. ${compare(series, from, to)} Now at ${series.description(to)}"
    }

    /** Exact signed difference from [a] to [b] in the shown precision, with units and names. */
    fun compare(series: Series, a: Mark, b: Mark): String {
        val delta = shown(series, b) - shown(series, a)
        val unit = series.kind.spoken
        val tail = "${a.name} is ${series.value(a)} $unit. ${b.name} is ${series.value(b)} $unit."
        return when (delta.signum()) {
            0 -> "No difference at the shown precision. $tail"
            else -> "${b.name} is ${delta.abs().toPlainString()} $unit ${if (delta.signum() > 0) "higher" else "lower"} " +
                "than ${a.name}, a signed change of ${if (delta.signum() > 0) "plus" else "minus"} ${delta.abs().toPlainString()}. $tail"
        }
    }

    fun overview(series: Series): String {
        val marks = series.marks
        if (marks.isEmpty()) return "No readings."
        val unit = series.kind.spoken
        val high = extremeIds(series, true)
        val low = extremeIds(series, false)
        fun names(ids: List<Int>) = ids.joinToString(" and ") { id -> series.marks.first { it.id == id }.name }
        val change = shown(series, marks.last()) - shown(series, marks.first())
        return "${marks.size} points. Highest ${series.value(series.marks.first { it.id == high.first() })} $unit at ${names(high)}. " +
            "Lowest ${series.value(series.marks.first { it.id == low.first() })} $unit at ${names(low)}. " +
            "From ${marks.first().name} to ${marks.last().name} the change is " +
            (if (change.signum() == 0) "none at this precision." else
                "${if (change.signum() > 0) "plus" else "minus"} ${change.abs().toPlainString()} $unit.")
    }

    /** Index of the mark whose pin id is still present, or null once its source disappears. */
    fun resolvePin(series: Series, pinId: Int?): Mark? = series.marks.firstOrNull { it.id == pinId }
}

/** A sequence in which a missing value is a gap, never a zero and never a low tone. */
data class Slot(val label: String, val value: Double?)

object Gaps {
    fun describe(slots: List<Slot>, unit: String): List<String> = slots.mapIndexed { i, slot ->
        "Point ${i + 1} of ${slots.size}. ${slot.label}. " + (slot.value?.let { "${it.number()} $unit." } ?: "No value. This is a gap.")
    }

    /** Tone frequencies; null for a gap so the sound layer plays silence, not a low note. */
    fun tones(slots: List<Slot>, low: Double = 330.0, high: Double = 660.0): List<Double?> {
        val values = slots.mapNotNull { it.value }
        if (values.isEmpty()) return slots.map { null }
        val lo = minOf(0.0, values.min())
        val hi = values.max().let { if (it > lo) it else lo + 1 }
        return slots.map { s -> s.value?.let { low + (high - low) * abs(it - lo) / (hi - lo) } }
    }
}
