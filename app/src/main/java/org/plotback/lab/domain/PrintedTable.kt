package org.plotback.lab.domain

import kotlin.math.abs

/** Pixel coordinates in the upright image seen by the recognizer. Never written to disk. */
data class PrintedLine(
    val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int,
    val angle: Float = 0f, val largestGap: Int = 0
)

data class PrintedPage(val width: Int, val height: Int, val rotation: Int, val lines: List<PrintedLine>) {
    val text get() = lines.map { it.text }
}

data class TableCheck(val candidate: RainSource?, val guidance: String)
data class TableRead(val source: RainSource, val originals: List<String>)

private val rowSyntax = Regex("""(June|July|August) +([0-9]{1,4}) +mm""", RegexOption.IGNORE_CASE)
private val whitespace = Regex("""[\s\p{Zs}]+""")

fun checkTable(page: PrintedPage): TableCheck {
    fun reject(reason: String) = TableCheck(null, reason)
    val retry = "Couldn’t read all three rows. Reframe and try again."
    if (page.width <= 0 || page.height <= 0 || page.rotation !in listOf(0, 90, 180, 270)) return reject(retry)
    val rows = page.lines.sortedBy { it.top }
    if (rows.any { it.left >= it.right || it.top >= it.bottom }) return reject(retry)
    val marginX = page.width / 50
    val marginY = page.height / 50
    for (line in rows) {
        val edge = when {
            line.top <= marginY -> "top"
            line.bottom >= page.height - marginY -> "bottom"
            line.left <= marginX -> "left"
            line.right >= page.width - marginX -> "right"
            else -> null
        }
        if (edge != null) return reject("Text near the $edge edge. Move farther back and centre the table.")
    }
    if (rows.size != 3) return reject(retry)
    if (rows.zipWithNext().any { (a, b) -> a.bottom >= b.top } ||
        rows.maxOf { it.left } - rows.minOf { it.left } > page.width / 8 ||
        rows.maxOf { it.left } >= rows.minOf { it.right }) return reject("Use one column with space between rows.")
    val readings = mutableMapOf<String, Int>()
    for (line in rows) {
        if (!line.angle.isFinite() || abs(line.angle) > 12f) return reject("Keep the rows upright and level.")
        val height = line.bottom - line.top
        if (height < 16) return reject("Text is small in this image. Move closer and hold steady.")
        if (line.largestGap > 3 * height) return reject("Keep each number beside its month and unit.")
        val text = line.text.trim()
        if (text.length > 64 || text.any { it == '\n' || it == '\r' }) return reject(retry)
        val match = rowSyntax.matchEntire(text.replace(whitespace, " "))
            ?: return reject("Use a month, one whole number and mm on each line. No heading or other text.")
        val month = match.groupValues[1].lowercase()
        if (month in readings) return reject("A month was repeated. Show June, July and August once each.")
        readings[month] = match.groupValues[2].toInt()
    }
    val amounts = months.map { readings[it.lowercase()] ?: return reject(retry) }
    return TableCheck(RainSource(amounts[0], amounts[1], amounts[2], true), "Three rows recognized.")
}
