package org.plotback.lab.domain

data class RainRow(val month: String, val mm: Int)

val rainfall = listOf(RainRow("June", 45), RainRow("July", 80), RainRow("August", 65))

enum class RainStage { TABLE, PLOT, GRAPH, QUESTION, LOCKED, RESULT }

data class RainLesson(
    val stage: RainStage = RainStage.TABLE,
    val selected: Int = 0,
    val revisions: List<List<Int>> = emptyList(),
    val choice: Int? = null
) {
    val points get() = revisions.lastOrNull().orEmpty()

    fun save(mm: Int): RainLesson {
        require(stage == RainStage.PLOT && mm in 0..9999)
        val next = points.toMutableList()
        if (selected == next.size) next.add(mm) else next[selected] = mm
        if (points == next) return this
        return copy(revisions = revisions + listOf(next.toList()))
    }

    fun undo(): RainLesson {
        require(stage in listOf(RainStage.PLOT, RainStage.GRAPH) && revisions.isNotEmpty())
        val prior = revisions.dropLast(1)
        val changed = points.indices.first { points[it] != prior.lastOrNull()?.getOrNull(it) }
        val nextStage = if (stage == RainStage.GRAPH && prior.lastOrNull()?.size != rainfall.size) RainStage.PLOT else stage
        return copy(stage = nextStage, selected = changed, revisions = prior)
    }

    fun lock(): RainLesson {
        require(stage == RainStage.QUESTION && points.size == rainfall.size && choice in rainfall.indices)
        return copy(stage = RainStage.LOCKED)
    }

    fun reveal(): RainLesson {
        require(stage == RainStage.LOCKED)
        return copy(stage = RainStage.RESULT)
    }

    fun solution(): String {
        require(stage == RainStage.RESULT)
        val highest = rainfall.maxBy { it.mm }
        val other = rainfall.filter { it != highest }.joinToString(" and ") { "${it.mm} in ${it.month}" }
        return "${highest.month} has the highest rainfall. ${highest.mm} millimetres is more than $other."
    }
}
