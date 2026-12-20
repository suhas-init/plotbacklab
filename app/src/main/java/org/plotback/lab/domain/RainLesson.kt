package org.plotback.lab.domain

data class RainRow(val month: String, val mm: Int)

val months = listOf("June", "July", "August")
const val TIE = 3
val rainQuestion: String get() = tx("According to the source table, which month had the most rain?")
fun answerName(index: Int) = if (index == TIE) tx("Tie for highest") else months[index]

data class RainSource(val june: Int, val july: Int, val august: Int, val scanned: Boolean) {
    val rows = months.zip(listOf(june, july, august), ::RainRow)
    val description get() = if (scanned) tx("Teacher table · scanned and confirmed") else tx("Example · fictional rainfall")
    init { require(rows.all { it.mm in 0..9999 }) }
    companion object {
        val example = RainSource(45, 80, 65, false)
    }
}

enum class RainStage { TABLE, PLOT, GRAPH, QUESTION, LOCKED, RESULT }

data class RainAttempt(val source: RainSource, val entries: List<Int>, val answer: Int) {
    fun explanation(): String {
        val maximum = source.rows.maxOf { it.mm }
        val leaders = source.rows.filter { it.mm == maximum }
        val best = leaders.singleOrNull()?.let { source.rows.indexOf(it) } ?: TIE
        val result = if (best == TIE) tx("Tie for highest. %s each had %s millimetres.", leaders.joinToString(" and ") { it.month }, maximum)
            else tx("%s has the highest rainfall in the source table at %s millimetres.", answerName(best), maximum)
        val differences = source.rows.mapIndexedNotNull { i, row ->
            if (row.mm == entries[i]) null else tx("%s was %s mm in the table and %s mm on your graph.", row.month, row.mm, entries[i])
        }
        val recording = if (differences.isEmpty()) tx("All three entries match the source.")
            else tx("Check your entry. %s", differences.joinToString(" "))
        return (if (answer == best) tx("Your choice matches the table. ") else tx("Compare your choice with the source. ")) +
            result + " " + recording
    }
}

data class RainLesson(
    val source: RainSource = RainSource.example,
    val stage: RainStage = RainStage.TABLE,
    val selected: Int = 0,
    val revisions: List<List<Int>> = emptyList(),
    val choice: Int? = null,
    val attempts: List<RainAttempt> = emptyList()
) {
    val points get() = revisions.lastOrNull().orEmpty()
    val rows get() = source.rows
    val previous get() = revisions.getOrNull(revisions.size - 2)
    fun series() = Series(Quantity.RAIN, points.mapIndexed { i, value ->
        Mark(i, rows[i].month, Point(i.toDouble(), value.toDouble()), Point(i.toDouble(), rows[i].mm.toDouble()))
    }, previous.orEmpty().mapIndexed { i, v -> Point(i.toDouble(), v.toDouble()) })

    fun save(mm: Int): RainLesson {
        require(stage == RainStage.PLOT && mm in 0..9999)
        if (selected !in rows.indices || selected > points.size) return copy(selected = points.size.coerceAtMost(rows.lastIndex))
        val next = points.toMutableList()
        if (selected == next.size) next.add(mm) else next[selected] = mm
        if (points == next) return this
        return copy(revisions = revisions + listOf(next.toList()), choice = null)
    }

    fun undo(): RainLesson {
        if (stage !in listOf(RainStage.PLOT, RainStage.GRAPH) || revisions.isEmpty()) return this
        val changed = points.indices.first { points[it] != previous?.getOrNull(it) }
        val nextStage = if (previous?.size != rows.size) RainStage.PLOT else stage
        return copy(stage = nextStage, selected = changed, revisions = revisions.dropLast(1), choice = null)
    }

    fun lock(): RainLesson {
        require(stage == RainStage.QUESTION && points.size == rows.size && choice in 0..TIE)
        val frozen = RainAttempt(source, points.toList(), requireNotNull(choice))
        return copy(stage = RainStage.LOCKED, attempts = attempts + frozen)
    }

    fun reveal(): RainLesson {
        require(stage == RainStage.LOCKED)
        return copy(stage = RainStage.RESULT)
    }

    fun solution(): String {
        require(stage == RainStage.RESULT)
        return attempts.last().explanation()
    }
}
