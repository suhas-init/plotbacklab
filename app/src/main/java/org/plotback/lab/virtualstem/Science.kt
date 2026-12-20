package org.plotback.lab.virtualstem

import kotlin.math.*

/** Bounds are part of the educational model. All results are theoretical. */
internal enum class Practical(vararg val limits: IntRange) {
    BALANCE(1..10, 1..10, 1..10, 1..10), // kg, decimetres, kg, decimetres
    WAVE(220..880, 1..8), // hertz, millimetres
    MIRROR(0..80), // degrees from normal
    FLOAT(10..1000, 10..1000, 800..1200), // grams, cubic centimetres, kg/m³
    SPRING(20..100, 0..10), // N/m and N
    MOTION(0..20, 0..5, 1..10); // m/s, m/s², seconds

    fun calculate(x: List<Int>): List<Double> {
        require(x.size == limits.size && x.indices.all { x[it] in limits[it] })
        val a = x.first().toDouble()
        val b = x.getOrNull(1)?.toDouble() ?: 0.0
        return when (this) {
            BALANCE -> listOf(a * b * 0.981, x[2] * x[3] * 0.981)
            WAVE -> listOf(330.0 / a, b) // a model string with fixed wave speed
            MIRROR -> listOf(a, 2 * a)
            FLOAT -> listOf(1000.0 * a / b, x[2].toDouble())
            SPRING -> listOf(b / a)
            MOTION -> listOf(a * x[2] + 0.5 * b * x[2] * x[2], a + b * x[2])
        }
    }
}
