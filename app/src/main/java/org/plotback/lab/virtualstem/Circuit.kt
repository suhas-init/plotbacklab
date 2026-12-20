package org.plotback.lab.virtualstem

import java.util.Locale
import kotlin.math.abs

internal fun number(n: Double): String =
    when {
        n == 0.0 -> "0"
        abs(n) < 0.0001 || abs(n) >= 1e8 -> "%.5e".format(Locale.ROOT, n)
        else -> "%.8f".format(Locale.ROOT, n).trimEnd('0').trimEnd('.')
    }

internal enum class Kind {
    CELL,
    SWITCH,
    R,
    LAMP,
    WIRE,
    AMPS,
    VOLTS,
}

internal data class Part(
    val kind: Kind,
    val value: Double =
        when (kind) {
            Kind.CELL -> 6.0
            Kind.R -> 200.0
            Kind.LAMP -> 60.0
            else -> 0.0
        },
) {
    val ideal
        get() = kind == Kind.WIRE || kind == Kind.AMPS || kind == Kind.SWITCH && value == 1.0

    val load
        get() = kind == Kind.R || kind == Kind.LAMP
}

internal data class Link(val a: Int, val b: Int) {
    fun other(pin: Int) =
        when (pin) {
            a -> b
            b -> a
            else -> null
        }
}

internal enum class Fault {
    SOURCE,
    WIRING,
    RANGE,
    SHORT,
    UNSTABLE,
}

internal data class Meter(val volts: Double?, val amps: Double?) {
    val watts
        get() = if (volts == null || amps == null) null else volts * amps
}

internal data class Solution(
    val fault: Fault? = null,
    val current: Double = 0.0,
    val readings: List<Meter> = emptyList(),
    val pins: List<Double?> = emptyList(),
)

/** Terminal 2i is the positive/first pin of part i. The single source's negative pin is 0 V. */
internal data class Board(val parts: List<Part>, val links: List<Link>) {
    fun encode() =
        parts.joinToString(",") { "${it.kind}:${it.value}" } +
            "|" +
            links.joinToString(",") { "${it.a}:${it.b}" }

    companion object {
        fun decode(raw: String): Board {
            val (left, right) = raw.split('|')
            fun fields(s: String) = s.split(',').filter { it.isNotEmpty() }.map { it.split(':') }
            return Board(
                fields(left).map { (k, v) -> Part(Kind.valueOf(k), v.toDouble()) },
                fields(right).map { (a, b) -> Link(a.toInt(), b.toInt()) },
            )
        }
    }

    fun remove(i: Int): Board {
        fun shift(x: Int) = if (x / 2 > i) x - 2 else x
        return Board(
            parts.filterIndexed { j, _ -> j != i },
            links.filter { it.a / 2 != i && it.b / 2 != i }.map { Link(shift(it.a), shift(it.b)) },
        )
    }

    // Breadth-first physical path. An open contact or ideal voltmeter never carries current.
    fun trace(): List<Int> {
        val source = parts.indexOfFirst { it.kind == Kind.CELL } * 2
        if (source < 0) return emptyList()
        val paths = mutableMapOf(source to listOf(source))
        val q = ArrayDeque(listOf(source))
        while (q.isNotEmpty()) {
            val p = q.removeFirst()
            if (p == source + 1) return paths.getValue(p)
            val k = parts[p / 2]
            val next =
                links.mapNotNull { it.other(p) } +
                    if (k.ideal || k.load) listOf(p xor 1) else emptyList()
            for (n in next) if (n !in paths) {
                paths[n] = paths.getValue(p) + n
                q.addLast(n)
            }
        }
        return emptyList()
    }

    fun solve(): Solution {
        val cell =
            parts.indices.singleOrNull { parts[it].kind == Kind.CELL }
                ?: return Solution(Fault.SOURCE)
        val n = parts.size * 2
        if (
            n > 24 ||
                links.any { it.a !in 0 until n || it.b !in 0 until n || it.a == it.b } ||
                links.distinctBy { setOf(it.a, it.b) }.size != links.size
        )
            return Solution(Fault.WIRING)
        val supply = parts[cell].value
        if (
            supply !in 0.1..24.0 ||
                parts.any {
                    it.load && it.value !in 0.1..1e6 ||
                        it.kind == Kind.SWITCH && it.value !in listOf(0.0, 1.0)
                }
        )
            return Solution(Fault.RANGE)

        // Collapse ideal connections first. No fictitious leakage to ground on floating islands.
        val conductors =
            parts.indices.filter { parts[it].ideal }.associateWith { Link(2 * it, 2 * it + 1) }
        val joins = links + conductors.values
        val net = IntArray(n) { it }
        for ((a, b) in joins) {
            val old = net[b]
            for (i in net.indices) if (net[i] == old) net[i] = net[a]
        }
        val hi = net[2 * cell]
        val lo = net[2 * cell + 1]
        if (hi == lo) return Solution(Fault.SHORT)
        val loads = parts.indices.filter { parts[it].load }
        val tied = mutableSetOf(hi, lo)
        do {
            val before = tied.size
            for (i in loads) {
                val a = net[2 * i]
                val b = net[2 * i + 1]
                if (a in tied || b in tied) tied.addAll(listOf(a, b))
            }
        } while (before != tied.size)
        val unknown = tied.drop(2)
        val m = unknown.size
        val rows = Array(m) { DoubleArray(m + 1) }
        for (i in loads) for (p in 2 * i..2 * i + 1) {
            val a = unknown.indexOf(net[p])
            val b = unknown.indexOf(net[p xor 1])
            if (a < 0 || a == b) continue
            val g = 1.0 / parts[i].value
            rows[a][a] += g
            if (b >= 0) rows[a][b] -= g
            if (net[p xor 1] == hi) rows[a][m] += g * supply
        }
        // Nodal conductance equations with partial pivoting.
        for (j in 0 until m) {
            val k = (j until m).maxBy { abs(rows[it][j]) }
            val pivot = rows[k]
            rows[k] = rows[j]
            rows[j] = pivot
            val d = pivot[j]
            if (abs(d) < 1e-14) return Solution(Fault.UNSTABLE)
            for (c in j..m) pivot[c] /= d
            for (r in rows.indices) if (r != j) {
                val scale = rows[r][j]
                for (c in j..m) rows[r][c] -= scale * pivot[c]
            }
        }
        val volts = mutableMapOf(hi to supply, lo to 0.0)
        unknown.forEachIndexed { i, id -> volts[id] = rows[i][m] }
        val pins = net.map { volts[it] }
        val outgoing = DoubleArray(n)
        fun clean(x: Double) = if (abs(x) < 1e-11) 0.0 else x
        for (i in loads) {
            val a = pins[2 * i] ?: continue
            val b = pins[2 * i + 1] ?: continue
            outgoing[2 * i] = clean((a - b) / parts[i].value)
            outgoing[2 * i + 1] = -outgoing[2 * i]
        }
        val current = clean(net.indices.filter { net[it] == lo }.sumOf { -outgoing[it] })
        outgoing[2 * cell] = -current
        outgoing[2 * cell + 1] = current
        if (
            tied.any { id ->
                abs(net.indices.filter { net[it] == id }.sumOf { outgoing[it] }) > 1e-7
            }
        )
            return Solution(Fault.UNSTABLE)

        // Remove one ideal branch and sum currents across its cut. A parallel ideal bypass
        // makes the division indeterminate, so no invented ammeter reading is shown.
        fun branch(edge: Link): Double? {
            val side = mutableSetOf(edge.a)
            do {
                val count = side.size
                for (e in joins) if (e !== edge && (e.a in side || e.b in side))
                    side.addAll(listOf(e.a, e.b))
            } while (side.size != count)
            return if (edge.b in side) null else clean(-side.sumOf { outgoing[it] })
        }
        return Solution(
            current = current,
            pins = pins,
            readings =
                parts.indices.map { i ->
                    val a = pins[2 * i]
                    val b = pins[2 * i + 1]
                    val drop =
                        when {
                            net[2 * i] == net[2 * i + 1] -> 0.0
                            a == null || b == null -> null
                            else -> clean(a - b)
                        }
                    Meter(
                        drop,
                        if (i in conductors) branch(conductors.getValue(i)) else outgoing[2 * i],
                    )
                },
        )
    }
}

internal fun setup(task: Int): Board {
    val cell = Part(Kind.CELL)
    val r = Part(Kind.R)
    val switch = Part(Kind.SWITCH)
    val first = Link(0, 2)
    val end = Link(3, 1)
    val series = listOf(first, Link(3, 4), Link(5, 1))
    return when (task) {
        1 -> Board(listOf(cell, r), listOf(first))
        2 -> Board(listOf(cell, r, switch.copy(value = 1.0)), series - Link(3, 4))
        3 -> Board(listOf(cell, Part(Kind.LAMP), switch), series)
        4 -> Board(listOf(cell, r.copy(value = 100.0), r), series)
        5 ->
            Board(
                listOf(cell, r.copy(value = 100.0), r.copy(value = 100.0)),
                listOf(first, end, Link(0, 4), Link(5, 1)),
            )
        6 -> Board(listOf(cell, r, switch), series)
        7 -> Board(listOf(cell, r, Part(Kind.VOLTS)), series)
        8 -> Board(listOf(cell, r.copy(value = 150.0), Part(Kind.AMPS)), series)
        else -> Board(listOf(cell, r), listOf(first, end))
    }
}

/**
 * Check the apparatus as well as the measured target. Changing a challenge into an unrelated
 * working loop must never unlock its model explanation.
 */
internal fun Board.meets(task: Int, s: Solution = solve()): Boolean {
    if (s.fault != null) return false
    if (task == 0) return true
    if (s.current <= 0 || parts.single { it.kind == Kind.CELL }.value != 6.0) return false
    fun near(a: Double?, b: Double) = a != null && abs(abs(a) - b) < 1e-8
    fun carrying(k: Kind, i: Double) =
        parts.indices.any { parts[it].kind == k && near(s.readings[it].amps, i) }
    val resistors = parts.indices.filter { parts[it].kind == Kind.R }
    fun resistor(r: Double, i: Double) =
        resistors.any { parts[it].value == r && near(s.readings[it].amps, i) }
    return when (task) {
        1 -> near(s.current, .03) && resistor(200.0, .03)
        2,
        6 -> near(s.current, .03) && resistor(200.0, .03) && carrying(Kind.SWITCH, .03)
        3 -> carrying(Kind.LAMP, .1) && carrying(Kind.SWITCH, .1)
        4 -> near(s.current, .02) && resistor(100.0, .02) && resistor(200.0, .02)
        5 ->
            near(s.current, .12) &&
                resistors.count { parts[it].value == 100.0 && near(s.readings[it].amps, .06) } == 2
        7 ->
            resistor(200.0, .03) &&
                parts.indices.any {
                    parts[it].kind == Kind.VOLTS && near(s.readings[it].volts, 6.0)
                }
        8 -> near(s.current, .04) && resistor(150.0, .04) && carrying(Kind.AMPS, .04)
        else -> false
    }
}
