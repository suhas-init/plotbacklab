package org.plotback.lab.virtualstem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.plotback.lab.*
import org.plotback.lab.R

internal data class Formula(
    val title: String,
    val symbol: String,
    val body: String,
    val unit: String,
    val help: String,
    val samples: Map<String, String> = emptyMap(),
)

internal fun Studio.formulas() =
    listOf(
        Formula(
            s(R.string.vstem_expression_explorer),
            "",
            "(6+2)/4",
            "",
            s(R.string.vstem_use_sqrt_pi_and_single_letters_write_2_x_one_equals_si),
        ),
        Formula(
            s(R.string.vstem_ohm_s_law),
            "V",
            "I*R",
            s(R.string.vstem_volts),
            s(R.string.vstem_use_the_measured_current_i_in_amperes_and_resistance_r),
            mapOf("I" to "0.03", "R" to "200"),
        ),
        Formula(
            s(R.string.vstem_speed),
            "v",
            "d/t",
            s(R.string.vstem_metres_per_second),
            s(R.string.vstem_divide_total_distance_d_in_metres_by_elapsed_time_t_in),
            mapOf("d" to "80", "t" to "10"),
        ),
        Formula(
            s(R.string.vstem_density),
            "ρ",
            "m/V",
            s(R.string.vstem_kilograms_per_cubic_metre),
            s(R.string.vstem_use_mass_m_in_kilograms_from_a_balance_and_volume_v_in),
            mapOf("m" to "1", "V" to "0.001"),
        ),
        Formula(
            s(R.string.vstem_pendulum_period),
            "T",
            "2*pi*sqrt(L/g)",
            s(R.string.vstem_seconds),
            s(R.string.vstem_small_swings_only_l_is_pivot_to_bob_centre_in_metres_g),
            mapOf("L" to "1", "g" to "9.81"),
        ),
        Formula(
            s(R.string.vstem_area_of_a_circle),
            "A",
            "pi*r^2",
            s(R.string.vstem_square_metres),
            s(R.string.vstem_measure_radius_r_from_centre_to_edge_in_metres),
            mapOf("r" to "2"),
        ),
        Formula(
            s(R.string.vstem_pythagorean_theorem),
            "c",
            "sqrt(a^2+b^2)",
            s(R.string.vstem_metres),
            s(R.string.vstem_measure_perpendicular_sides_a_and_b_of_a_right_triangl),
            mapOf("a" to "3", "b" to "4"),
        ),
        Formula(
            s(R.string.vstem_arithmetic_mean),
            "M",
            "(a+b+c)/3",
            s(R.string.vstem_same_unit),
            s(R.string.vstem_use_three_readings_a_b_and_c_in_the_same_unit),
            mapOf("a" to "3", "b" to "5", "c" to "7"),
        ),
        Formula(
            s(R.string.vstem_percentage_change),
            "P",
            "(b-a)/a*100",
            s(R.string.vstem_percent),
            s(R.string.vstem_enter_a_positive_starting_value_a_and_a_final_value_b),
            mapOf("a" to "20", "b" to "25"),
        ),
    )

private fun Studio.say(e: Expr): String {
    val args = e.children.map { say(it) }
    fun wrap(a: String, b: String) = listOf(a, args.first(), b).joinToString(", ")
    return when (e.token) {
        "group" -> wrap(s(R.string.vstem_start_group), s(R.string.vstem_end_group))
        "sqrt" -> wrap(s(R.string.vstem_square_root_of), s(R.string.vstem_end_root))
        "neg" -> s(R.string.vstem_negative) + " " + args.first()
        "pi" -> s(R.string.vstem_pi)
        "%" -> args.first() + " " + s(R.string.vstem_percent)
        "/" ->
            listOf(
                    s(R.string.vstem_numerator),
                    args.first(),
                    s(R.string.vstem_denominator),
                    args.last(),
                    s(R.string.vstem_end_fraction),
                )
                .joinToString(", ")
        "^" ->
            listOf(
                    s(R.string.vstem_base),
                    args.first(),
                    s(R.string.vstem_exponent),
                    args.last(),
                    s(R.string.vstem_end_power),
                )
                .joinToString(", ")
        else ->
            if (args.isEmpty()) e.token
            else
                args.joinToString(
                    " " +
                        when (e.token) {
                            "+" -> s(R.string.vstem_plus)
                            "-" -> s(R.string.vstem_minus)
                            "*" -> s(R.string.vstem_times)
                            else -> s(R.string.vstem_equals)
                        } +
                        " "
                )
    }
}

@Composable
internal fun Studio.MathLab() {
    val f = formulas()[id]
    Body(f.help)
    val source = get("expr", f.body)
    if (id == 0) {
        OutlinedTextField(
            source,
            {
                if (it.length <= 128 && '\n' !in it) {
                    undoable("expr", f.body, it)
                    write("node" to 0)
                }
            },
            Modifier.fillMaxWidth(),
            label = { Text(s(R.string.vstem_expression_or_equation)) },
            singleLine = true,
        )
        History("expr", f.body)
    } else Label(f.symbol + " = " + f.body)
    var error: Invalid? = null
    val tree =
        try {
            Parser(source).parse()
        } catch (e: Invalid) {
            error = e
            null
        }
    if (tree != null) {
        val nodes = tree.walk()
        val at = int("node").coerceIn(nodes.indices)
        val node = nodes[at]
        fun select(n: Expr) = write("node" to nodes.indexOfFirst { it === n })
        val words = say(tree)
        Panel {
            Body(words)
            Action(s(R.string.vstem_read_expression), false, !audio.quiet && mode != 3) {
                repeat(words)
            }
            Label("${at+1} / ${nodes.size}   " + node.render())
            Notice(say(node))
            PairActions(
                s(R.string.vstem_previous_term),
                s(R.string.vstem_next_term),
                { select(nodes[at - 1]) },
                { select(nodes[at + 1]) },
                at > 0,
                at < nodes.lastIndex,
            )
            node.children.forEachIndexed { j, child ->
                val label =
                    when (node.token) {
                        "/" ->
                            if (j == 0) s(R.string.vstem_numerator_alt)
                            else s(R.string.vstem_denominator_alt)
                        "^" ->
                            if (j == 0) s(R.string.vstem_base_alt)
                            else s(R.string.vstem_exponent_alt)
                        else -> s(R.string.vstem_enter_part) + " ${j+1}"
                    }
                Action(label, false) { select(child) }
            }
            nodes
                .firstOrNull { it.children.any { child -> child === node } }
                ?.let { parent -> Action(s(R.string.vstem_exit_part), false) { select(parent) } }
        }
        val values = linkedMapOf<String, Double>()
        var bad = false
        tree.variables().forEach { name ->
            val default = f.samples[name].orEmpty()
            val key = "var/$name"
            Field(key, s(R.string.vstem_value_of) + " " + name, default, 24)
            val n = get(key, default).trim().toDoubleOrNull()
            val positive =
                id in 2..6 && !(id == 2 && name == "d") ||
                    id == 8 && name == "a" ||
                    id == 1 && name == "R"
            if (
                n == null || !n.isFinite() || positive && n <= 0 || id == 2 && name == "d" && n < 0
            ) {
                bad = true
                Notice(
                    if (positive) s(R.string.vstem_enter_a_positive_number)
                    else if (id == 2) s(R.string.vstem_distance_cannot_be_negative)
                    else s(R.string.vstem_enter_a_finite_number),
                    true,
                )
            } else values[name] = n
        }
        if (!bad) {
            val steps = linkedMapOf<String, Double>()
            for ((name, n) in values) {
                steps[name] = n
                Body("$name = " + number(n) + "  →  " + tree.render(steps))
            }
            val result =
                try {
                    tree.eval(values)
                } catch (e: Invalid) {
                    error = e
                    null
                }
            if (result != null) {
                val answer =
                    if (tree.token == "=") {
                        if (result == 1.0) s(R.string.vstem_equal_within_tolerance)
                        else s(R.string.vstem_unequal)
                    } else number(result) + " " + f.unit
                ReadingValue(answer)
                Action(s(R.string.vstem_keep_in_history), false) {
                    val line = source + " → " + tree.render(values) + " = " + answer
                    write(
                        "log" to
                            (listOf(line) + get("log").lines())
                                .filter { it.isNotBlank() }
                                .take(12)
                                .joinToString("\n")
                    )
                }
            }
        }
    }
    error?.let { e ->
        Notice(
            when (e.issue) {
                MathProblem.ZERO -> s(R.string.vstem_cannot_divide_by_zero_change_the_denominator)
                MathProblem.DOMAIN ->
                    s(R.string.vstem_undefined_in_this_real_number_model_check_roots_and_po)
                MathProblem.LIMIT -> s(R.string.vstem_use_smaller_values_or_a_shorter_expression)
                else -> s(R.string.vstem_check_parentheses_numbers_and_operators_use_explicit_m)
            },
            true,
        )
    }
    if (get("log").isNotBlank()) {
        Label(s(R.string.vstem_history))
        Body(get("log"))
    }
    Footer()
}
