package org.plotback.lab.domain

import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

fun Double.number(): String = BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()
fun Double.measured(): String = String.format(Locale.US, "%.2f", this)

data class Scale(val lo: Double, val hi: Double) {
    init { require(lo.isFinite() && hi.isFinite() && hi > lo) }
    fun fraction(value: Double): Double {
        require(value in lo..hi)
        // Halve opposite extremes before subtraction if the span overflows.
        return if ((hi - lo).isFinite()) (value - lo) / (hi - lo)
            else (value / 2 - lo / 2) / (hi / 2 - lo / 2)
    }
    fun hz(value: Double) = 330.0 + 330.0 * fraction(value)
    fun label() = "${lo.number()} to ${hi.number()}"

    companion object {
        fun covering(values: List<Double>, minimumTop: Double): Scale {
            require(minimumTop.isFinite() && minimumTop > 0 && values.all(Double::isFinite))
            fun tick(value: Double): Double {
                if (value == 0.0) return 0.0
                val step = 10.0.pow(floor(log10(value))) / 2
                if (step == 0.0) return value
                val rounded = ceil(value / step) * step
                return if (rounded.isFinite()) maxOf(value, rounded) else value
            }
            return Scale(-tick(-minOf(0.0, values.minOrNull() ?: 0.0)),
                (values.maxOrNull()?.takeIf { it > minimumTop }?.let(::tick) ?: minimumTop))
        }
    }
}

enum class Quantity(val horizontal: String, val unit: String, val spoken: String, val minimumTop: Double) {
    RAIN("Month", "mm", "millimetres", 100.0),
    LIGHT("Reading", "lux", "lux", 100.0),
    ANGLE("Reading", "°", "degrees", 180.0),
    PERIOD("Length in cm", "s²", "seconds squared", 3.0),
    TIME2("Length in m", "s²", "seconds squared", 5.0),
    DISSOLVING("Trial", "s", "seconds", 60.0)
}

data class Mark(val id: Int, val name: String, val point: Point, val reference: Point? = null,
                val capture: LightCapture? = null)

class Series(val kind: Quantity, records: List<Mark>, comparison: List<Point> = emptyList()) {
    val marks = records.sortedBy { it.point.x }
    private val extent = marks.map { it.point } + marks.mapNotNull { it.reference } + comparison
    val scale = Scale.covering(extent.map { it.y }, kind.minimumTop)
    val horizontal = Scale.covering(extent.map { it.x }, if (kind == Quantity.PERIOD) 70.0 else 1.0)
    val frequencies get() = marks.map { scale.hz(it.point.y) }

    init { require(records.distinctBy { it.id }.size == records.size) }

    fun value(mark: Mark) = when (kind) {
        Quantity.ANGLE, Quantity.LIGHT -> mark.point.y.measured()
        else -> mark.point.y.number()
    }

    fun description(mark: Mark): String {
        val x = when (kind) {
            Quantity.PERIOD -> " ${mark.point.x.number()} centimetres."
            Quantity.TIME2 -> " ${mark.point.x.number()} metres."
            else -> ""
        }
        return "Point ${marks.indexOf(mark) + 1} of ${marks.size}. ${mark.name}.$x ${value(mark)} ${kind.spoken}." +
            (mark.capture?.warning?.let { " $it" } ?: "")
    }

    fun compare(mark: Mark): String {
        val reference = mark.reference
        if (reference != null) {
            if (kind == Quantity.PERIOD) return "Observation ${reference.x.number()} centimetres, " +
                "${reference.y.measured()} seconds squared. Your entry ${mark.point.x.number()} centimetres, " +
                "${value(mark)} seconds squared."
            val delta = mark.point.y - reference.y
            val difference = if (delta == 0.0) "Same value." else
                "${abs(delta).number()} ${kind.spoken} ${if (delta > 0) "higher" else "lower"}."
            return "Table ${reference.y.number()} ${kind.spoken}. Your entry ${value(mark)} ${kind.spoken}. $difference"
        }
        val other = if (marks.first() == mark) marks.getOrNull(1) else marks.first()
        return if (other == null) "First reading. Save another to compare."
            else difference(other.point.y, mark.point.y, kind.spoken, other.name.lowercase())
    }
}

fun difference(first: Double, last: Double, unit: String, label: String = "the first reading"): String {
    val delta = last.measured().toBigDecimal() - first.measured().toBigDecimal()
    return when (delta.signum()) {
        0 -> "No change at this precision compared with $label."
        else -> "${delta.abs().toPlainString()} $unit ${if (delta.signum() > 0) "higher" else "lower"} than $label."
    }
}

fun Lesson.series() = Series(Quantity.PERIOD, points.mapIndexed { index, point ->
    val raw = practice[index].observation()
    Mark(index, "Observation ${index + 1}", point, Point(raw.lengthCm.toDouble(), raw.squared))
}, revisions.dropLast(1).lastOrNull().orEmpty())
