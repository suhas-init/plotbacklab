package org.plotback.lab.domain

import kotlin.math.abs

val lengths = listOf(35, 50, 65)
val goals = listOf(12.0, 14.0, 16.0)
const val tolerance = 0.30

enum class Stage { INTRO, MEASURE, GRAPH, PREDICT, CONFIRM, REVEAL, REVIEW }
enum class Status { READY, RUNNING, PAUSED, COMPLETE }

data class Point(val x: Double, val y: Double) {
    init { require(x.isFinite() && y.isFinite()) }
}

data class Run(
    val length: Int,
    val status: Status = Status.READY,
    val periods: List<Double> = emptyList(),
    val interruptedAt: List<Int> = emptyList()
) {
    fun interrupt(timed: Boolean): Run {
        if (status != Status.RUNNING) return this
        return copy(
            status = Status.PAUSED,
            interruptedAt = interruptedAt + periods.size,
            periods = if (timed) emptyList() else periods
        )
    }

    fun cycle(seconds: Double): Run {
        require(status == Status.RUNNING && seconds.isFinite() && seconds > 0)
        return copy(
            periods = periods + seconds,
            status = if (periods.size == 9) Status.COMPLETE else status
        )
    }

    fun observation() = Observation(length, periods)
}

data class Edit(val index: Int, val point: Point?, val undone: Boolean = false)

data class Attempt(val goal: Double, val run: Run, val points: List<Point>) {
    val error = run.observation().total - goal
    val success = abs(error) <= tolerance
}

data class Lesson(
    val stage: Stage = Stage.INTRO,
    val hypothesis: String = "",
    val run: Run = Run(lengths.first()),
    val practice: List<Run> = emptyList(),
    val revisions: List<List<Point>> = emptyList(),
    val history: List<Edit> = emptyList(),
    val selected: Int = 0,
    val goal: Double = goals[1],
    val choice: Int? = null,
    val attempts: List<Attempt> = emptyList()
) {
    val timed get() = stage == Stage.MEASURE && choice != null
    val points get() = revisions.lastOrNull().orEmpty()

    fun begin(answer: String) = copy(stage = Stage.MEASURE, hypothesis = answer)

    fun completeRun(): Lesson {
        require(stage == Stage.MEASURE && run.status == Status.COMPLETE)
        if (timed) return copy(stage = Stage.REVEAL)
        return copy(stage = Stage.GRAPH, practice = practice + run, selected = practice.size)
    }

    fun plot(point: Point): Lesson {
        if (stage != Stage.GRAPH || practice.isEmpty()) return this
        if (selected !in practice.indices || selected > points.size) {
            return copy(selected = minOf(points.size, practice.lastIndex))
        }
        val updated = points.toMutableList()
        if (selected == points.size) updated.add(point) else updated[selected] = point
        if (updated == points) return this
        return copy(
            revisions = revisions + listOf(updated.toList()),
            history = history + Edit(selected, point)
        )
    }

    fun undo(): Lesson {
        if (revisions.isEmpty()) return this
        val prior = revisions.dropLast(1)
        val previous = prior.lastOrNull().orEmpty()
        val changed = points.indices.first { previous.getOrNull(it) != points[it] }
        return copy(
            revisions = prior,
            selected = changed,
            history = history + Edit(changed, previous.getOrNull(changed), undone = true)
        )
    }

    fun advance(): Lesson {
        require(stage == Stage.GRAPH && points.size == practice.size)
        return if (practice.size < lengths.size) {
            copy(stage = Stage.MEASURE, run = Run(lengths[practice.size]))
        } else {
            copy(stage = Stage.PREDICT)
        }
    }

    fun commit(): Lesson {
        require(stage == Stage.CONFIRM && choice in lengths && goal in goals)
        return copy(stage = Stage.MEASURE, run = Run(requireNotNull(choice)))
    }

    fun reveal(): Lesson {
        require(stage == Stage.REVEAL)
        return copy(stage = Stage.REVIEW, attempts = attempts + Attempt(goal, run, points))
    }
}
