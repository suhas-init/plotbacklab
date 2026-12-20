package org.plotback.lab

import org.json.JSONArray
import org.json.JSONObject
import org.plotback.lab.domain.number

internal const val GRAPH_KIND = "Worksheet graph"
internal data class Observation(val x: Double, val y: Double?)
internal data class SheetGraph(
    val source: List<String>, val corrected: List<String>, val origin: String,
    val xName: String, val yName: String, val reference: List<Observation>,
    val points: List<Observation> = reference, val line: Boolean = false
) {
    fun describe(i: Int): String {
        val p = points[i]
        return "${i+1}. $xName ${p.x.number()}, $yName ${p.y?.number() ?: tr("missing", "अनुपलब्ध")}"
    }

    fun extremes(high: Boolean): List<Int> {
        val values = points.mapNotNull { it.y }
        val best = (if (high) values.maxOrNull() else values.minOrNull()) ?: return emptyList()
        return points.indices.filter { points[it].y == best }
    }

    fun encode(): String {
        fun pack(list: List<Observation>) = JSONArray().apply {
            list.forEach { put(JSONArray().put(it.x).put(it.y ?: JSONObject.NULL)) }
        }
        return JSONObject().put("source", JSONArray(source)).put("corrected", JSONArray(corrected))
            .put("origin", origin).put("x", xName).put("y", yName).put("line", line)
            .put("reference", pack(reference)).put("points", pack(points)).toString()
    }

    companion object {
        fun decode(raw: String): SheetGraph? = runCatching {
            val data = JSONObject(raw)
            fun strings(key: String) = data.getJSONArray(key).let { a -> List(a.length()) { a.getString(it) } }
            fun rows(key: String) = data.getJSONArray(key).let { a ->
                require(a.length() in 2..SHEET_MAX_LINES)
                List(a.length()) { i ->
                    val pair = a.getJSONArray(i)
                    Observation(pair.getDouble(0), if (pair.isNull(1)) null else pair.getDouble(1))
                }
            }
            SheetGraph(strings("source"), strings("corrected"), data.getString("origin"), data.getString("x"),
                data.getString("y"), rows("reference"), rows("points"), data.getBoolean("line"))
                .also { require(it.points.size == it.reference.size && it.points.any { p -> p.y != null }) }
        }.getOrNull()
    }
}

internal data class CandidateTable(val start: Int, val headings: List<String>, val rows: List<List<String>>) {
    fun select(x: Int, y: Int): List<Observation>? {
        if (x == y || x !in headings.indices || y !in headings.indices || rows.size < 2) return null
        return rows.map { row ->
            if (row.size != headings.size) return null
            val value = row[y]
            Observation(coordinate(row[x]) ?: return null,
                if (missing(value)) null else coordinate(value) ?: return null)
        }.takeIf { list -> list.any { it.y != null } }
    }
}

private fun missing(cell: String) = cell.lowercase() in setOf("", "-", "—", "na", "?", "missing")

// A named header starts a block. Retain malformed rows for explicit correction.
// A comma always separates fields. Decimal points must be explicit.
internal fun tables(lines: List<String>): List<CandidateTable> {
    fun split(line: String) = if (',' in line) line.split(',').map { it.trim() }
        else line.trim().replace(Regex("\\s+(?=\\()"), "").split(Regex("\\s+"))
    val cells = lines.map(::split)
    val headers = cells.indices.filter { i ->
        val row = cells[i]
        row.size in 2..8 && row.all { it.any(Char::isLetter) && !missing(it) } &&
            cells.getOrNull(i+1)?.any { coordinate(it) != null } == true
    }
    return headers.mapIndexed { k, i ->
        CandidateTable(i, cells[i], cells.subList(i+1, headers.getOrElse(k+1) { cells.size }))
    }
}
