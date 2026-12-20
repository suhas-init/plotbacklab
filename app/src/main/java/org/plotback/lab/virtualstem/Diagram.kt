package org.plotback.lab.virtualstem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlin.math.*
import org.plotback.lab.*
import org.plotback.lab.R

internal fun Ink.wave(cycles: Double, amplitude: Double) {
    fun y(x: Int) = 94 - amplitude * sin((x - 20) * 2 * PI * cycles / 280)
    line(20, 94, 300, 94, blue, 1f)
    for (x in 20 until 300) line(x, y(x), x + 1, y(x + 1), accent, 3f)
}

internal fun Ink.reflect(angle: Double) {
    val dx = (134 * sin(angle * PI / 180)).roundToInt()
    val dy = (134 * cos(angle * PI / 180)).roundToInt()
    line(15, 154, 305, 154, fg, 4f)
    for (y in 20..148 step 10) line(160, y, 160, y + 5, fg, 1f)
    arrow(160 - dx, 154 - dy, 160, 154)
    arrow(160, 154, 160 + dx, 154 - dy, blue)
}

internal fun Ink.drawFigure(id: Int, figure: Figure, selected: Int) {
    when (id) {
        0 -> {
            path(44, 23, 276, 23, 276, 165, 44, 165, 44, 23)
            path(59, 38, 261, 38, 261, 150, 59, 150, 59, 38, c = accent)
            oval(149, 94, 57, 45, c = blue)
            oval(237, 63, 19)
            for (x in listOf(79, 231)) oval(x, 133, 21, 10, accent)
        }
        1 -> {
            oval(160, 94, 108, 74)
            oval(135, 86, 35, c = blue)
            oval(215, 111, 33, 17, accent)
            path(189, 111, 202, 99, 213, 122, 225, 100, 241, 115, c = accent)
        }
        2 -> {
            for (d in listOf(-1, 1)) {
                oval(160 + d * 70, 97, 37, 59, blue)
                line(160 + d * 61, 64, 160, 145)
                oval(160 + d * 61, 64, 16, 9)
            }
            line(160, 22, 160, 177, accent, 5f)
            oval(160, 30, 21, 7)
            oval(160, 135, 28, 22, c = accent)
        }
        3 -> {
            line(130, 49, 130, 155, accent, 5f)
            oval(183, 70, 52, 21, accent)
            oval(91, 53, 39, 20, accent)
            for (i in -2..2) line(130, 138, 130 + i * 23, 174)
            oval(258, 32, 19, c = blue)
            arrow(241, 45, 215, 60, blue)
            arrow(113, 137, 113, 80)
        }
        4 -> {
            for (x in listOf(103, 216)) {
                oval(x, 67, 38, 22)
                oval(x, 132, 39, 32)
                arrow(x, 82, x, 114)
            }
            oval(160, 23, 39, 14, c = blue)
            path(65, 132, 37, 132, 37, 23, 100, 23, c = blue)
            arrow(100, 23, 120, 23, blue)
            path(200, 23, 216, 23, 216, 40, c = blue)
            arrow(216, 28, 216, 47, blue)
            arrow(254, 132, 297, 132)
            arrow(30, 67, 63, 67)
        }
        5 -> {
            oval(135, 19, 21, 8)
            line(135, 26, 135, 78, blue, 6f)
            oval(178, 79, 43, 20)
            path(176, 99, 176, 123, 125, 123, 125, 144, 189, 144, 189, 133, 106, 133, c = accent)
            path(106, 150, 106, 110, 219, 110, 219, 161, 164, 161, 164, 178, c = blue)
        }
        6 -> {
            path(58, 80, 58, 38, 260, 38, 260, 77)
            path(260, 115, 260, 150, 58, 150, 58, 91)
            line(35, 80, 81, 80)
            line(47, 91, 69, 91, fg, 4f)
            text("+", 31, 68)
            oval(260, 96, 19)
            line(247, 83, 273, 109)
            line(247, 109, 273, 83)
            oval(135, 38, 4)
            oval(185, 38, 4)
            arrow(76, 38, 110, 38)
        }
        7 -> {
            line(89, 25, 191, 25, fg, 5f)
            line(140, 25, 194, 145, blue)
            oval(194, 145, 21, c = accent)
            line(140, 29, 140, 157, fg, 1f)
        }
        8 -> {
            path(130, 158, 160, 100, 190, 158, 130, 158, c = blue)
            line(31, 100, 289, 100, fg, 5f)
            for (x in listOf(64, 256)) {
                oval(x, 75, 23, c = accent)
                arrow(x, 15, x, 47)
            }
        }
        9 -> reflect(45.0)
        10 -> wave(1.75, 50.0)
        11 -> {
            for (x in listOf(81, 239)) {
                line(160, 64, x, 125, blue, 5f)
                oval(x, 125, 22, c = accent)
            }
            oval(160, 64, 36)
        }
        12 -> {
            oval(160, 94, 89, 68, blue)
            for (x in listOf(71, 249)) oval(x, 94, 7, c = accent, fill = true)
            for (x in listOf(146, 174)) for (y in listOf(80, 108)) oval(x, y, 14, c = accent)
        }
        13 ->
            for (i in 0..2) {
                val x = 58 + 102 * i
                path(x - 41, 52, x - 41, 169, x + 41, 169, x + 41, 52)
                for (j in 0..8) {
                    val a =
                        when (i) {
                            0 -> j % 3 * 22 - 22
                            1 -> j % 3 * 21 - 26 + (j / 3 % 2) * 9
                            else -> (j * 41) % 67 - 33
                        }
                    val b =
                        when (i) {
                            0 -> 151 - j / 3 * 22
                            1 -> 153 - j / 3 * 19 - j % 2 * 3
                            else -> 59 + j * 12
                        }
                    oval(x + a, b, 7, c = accent, fill = true)
                }
            }
        14 -> {
            oval(160, 155, 123, 16, c = blue)
            oval(159, 39, 76, 18)
            arrow(61, 136, 61, 38)
            arrow(61, 38, 82, 38)
            arrow(235, 38, 248, 38)
            arrow(248, 38, 248, 139, blue)
        }
        15 -> {
            path(18, 55, 56, 15, 95, 52)
            arrow(56, 34, 126, 75, blue)
            line(126, 75, 151, 89, blue)
            arrow(236, 37, 176, 74, blue)
            line(176, 74, 151, 89, blue)
            arrow(151, 89, 213, 131, blue)
            line(213, 131, 233, 145, blue)
            oval(249, 152, 50, 23, c = blue)
        }
        16 -> {
            arrow(62, 138, 171, 138)
            arrow(198, 138, 198, 78)
            for ((x, y) in listOf(62 to 138, 198 to 43)) path(
                x - 23,
                y + 20,
                x - 23,
                y - 12,
                x,
                y - 28,
                x + 23,
                y - 12,
                x + 23,
                y + 20,
                x - 23,
                y + 20,
            )
            oval(198, 138, 25, c = blue)
            arrow(276, 70, 276, 25)
            text("N", 276, 84)
        }
    }
    figure.regions.forEachIndexed { i, r ->
        if (i == selected) oval(r.x, r.y, 17, c = accent)
        oval(r.x, r.y, 12, c = if (i == selected) accent else fg, fill = true)
        text((i + 1).toString(), r.x, r.y, bg, 15)
    }
}

internal fun Studio.position(r: Region) =
    listOf(
            when {
                r.x < 120 -> s(R.string.vstem_left_alt)
                r.x > 200 -> s(R.string.vstem_right_alt)
                else -> s(R.string.vstem_centre)
            },
            when {
                r.y < 63 -> s(R.string.vstem_upper)
                r.y > 125 -> s(R.string.vstem_lower)
                else -> s(R.string.vstem_middle)
            },
        )
        .joinToString(", ")

@Composable
internal fun Studio.Diagram() {
    val fig = atlas()[id]
    val i = int("region", -1)
    val r = fig.regions.getOrNull(i)
    fun label(j: Int) = "${j+1}. " + fig.regions[j].label
    fun description(j: Int) =
        label(j) + ", " + position(fig.regions[j]) + ". " + fig.regions[j].detail
    val current = if (r == null) fig.overview else description(i)
    fun move(j: Int?, step: Int = -1) {
        if (j == null || j !in -1..fig.regions.lastIndex) {
            message = s(R.string.vstem_boundary_try_a_different_direction)
            cue(220.0, 220.0)
            return
        }
        message = ""
        write("region" to j, "step" to step)
        if (j >= 0) transition(r, fig.regions[j])
    }
    Body(fig.overview + " · " + s(R.string.vstem_schematic_not_to_scale))
    Plate(current) { drawFigure(id, fig, i) }
    Notice(current)
    PairActions(
        s(R.string.vstem_previous_region),
        s(R.string.vstem_next_region),
        { move(i - 1) },
        { move(i + 1) },
        i >= 0,
        i < fig.regions.lastIndex,
    )
    PairActions(
        s(R.string.vstem_overview),
        s(R.string.vstem_repeat_description),
        { move(-1) },
        { repeat(current) },
        r != null,
        !audio.quiet && mode != 3,
    )
    if (fig.process.isNotEmpty()) {
        val next = int("step", -1) + 1
        Action(
            if (next in fig.process.indices)
                s(R.string.vstem_follow_process) + " · ${next+1} / ${fig.process.size}"
            else s(R.string.vstem_repeat_process)
        ) {
            val j = next % fig.process.size
            move(fig.process[j], j)
        }
    }
    if (r != null) {
        PairActions(
            s(R.string.vstem_left),
            s(R.string.vstem_right),
            { move(fig.toward(i, Direction.LEFT)) },
            { move(fig.toward(i, Direction.RIGHT)) },
        )
        PairActions(
            s(R.string.vstem_up),
            s(R.string.vstem_down),
            { move(fig.toward(i, Direction.UP)) },
            { move(fig.toward(i, Direction.DOWN)) },
        )
        r.parent?.let { LinkAction(s(R.string.vstem_inside) + " · " + label(it)) { move(it) } }
        for (j in fig.regions.indices.filter { fig.regions[it].parent == i }) LinkAction(
            s(R.string.vstem_contains) + " · " + label(j)
        ) {
            move(j)
        }
        for (j in fig.adjacent(i)) LinkAction(s(R.string.vstem_connected) + " · " + label(j)) {
            move(j)
        }
        Action(s(R.string.vstem_bookmark_region) + " · " + label(i), false) {
            write("bookmark" to i)
        }
    }
    if (int("bookmark", -1) >= 0)
        Action(s(R.string.vstem_go_to_bookmark) + " · " + label(int("bookmark")), false) {
            move(int("bookmark"))
        }
    Label(s(R.string.vstem_numbered_key))
    Field("search", s(R.string.vstem_find_a_region))
    val matches =
        fig.regions.indices.filter { fig.regions[it].label.contains(get("search").trim(), true) }
    if (matches.isEmpty()) Body(s(R.string.vstem_no_match_clear_the_search_field))
    Column(Modifier.selectableGroup()) {
        for (j in matches) Option(label(j), i == j, description(j)) { move(j) }
    }
    Body(fig.source)
    PrintOptions()
    Label(s(R.string.vstem_independent_practice))
    Body(fig.question)
    Field("answer", s(R.string.vstem_my_answer))
    Action(s(R.string.vstem_check_reasoning), enabled = get("answer").isNotBlank()) {
        write("done" to 1, "review" to get("answer"))
        save()
    }
    if (int("done") == 1) Notice(get("review") + " • " + fig.answer)
    Footer()
}
