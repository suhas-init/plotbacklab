package org.plotback.lab.virtualstem

import androidx.compose.runtime.Composable
import kotlin.math.*
import org.plotback.lab.*
import org.plotback.lab.R

internal data class Experiment(
    val title: String,
    val goal: String,
    val principle: String,
    val labels: List<String>,
    val start: List<Int>,
    val increments: List<Int>,
)

internal fun Studio.labs() =
    listOf(
        Experiment(
            s(R.string.vstem_lever_and_balance),
            s(R.string.vstem_predict_the_tilt_try_matching_the_moments_with_differe),
            s(R.string.vstem_moment_mass_9_81_horizontal_distance_in_metres_equal_o),
            listOf(
                s(R.string.vstem_left_mass_in_kg),
                s(R.string.vstem_left_arm_in_decimetres),
                s(R.string.vstem_right_mass_in_kg),
                s(R.string.vstem_right_arm_in_decimetres),
            ),
            listOf(2, 6, 3, 4),
            listOf(1, 1, 1, 1),
        ),
        Experiment(
            s(R.string.vstem_wave_lab),
            s(R.string.vstem_predict_what_happens_to_wavelength_as_frequency_double),
            s(R.string.vstem_a_model_string_carries_waves_at_330_m_s_wavelength_equ),
            listOf(
                s(R.string.vstem_frequency_in_hertz),
                s(R.string.vstem_amplitude_in_millimetres),
            ),
            listOf(440, 5),
            listOf(55, 1),
        ),
        Experiment(
            s(R.string.vstem_light_reflection),
            s(R.string.vstem_predict_the_reflected_angle_inspect_the_rays_relative),
            s(R.string.vstem_at_a_plane_mirror_the_incident_and_reflected_angles_ar),
            listOf(s(R.string.vstem_incidence_in_degrees)),
            listOf(45),
            listOf(5),
        ),
        Experiment(
            s(R.string.vstem_density_and_buoyancy),
            s(R.string.vstem_will_the_object_rise_sink_or_remain_suspended_change_i),
            s(R.string.vstem_density_mass_volume_a_less_dense_object_rises_and_floa),
            listOf(
                s(R.string.vstem_mass_in_grams),
                s(R.string.vstem_volume_in_cubic_centimetres),
                s(R.string.vstem_fluid_density_in_kg_per_cubic_metre),
            ),
            listOf(60, 100, 1000),
            listOf(10, 10, 50),
        ),
        Experiment(
            s(R.string.vstem_spring_extension),
            s(R.string.vstem_predict_what_doubling_the_force_does_to_extension),
            s(R.string.vstem_for_this_ideal_spring_extension_force_stiffness_only_t),
            listOf(
                s(R.string.vstem_stiffness_in_newtons_per_metre),
                s(R.string.vstem_force_in_newtons),
            ),
            listOf(40, 4),
            listOf(10, 1),
        ),
        Experiment(
            s(R.string.vstem_straight_line_motion),
            s(R.string.vstem_predict_distance_travelled_as_time_increases),
            s(R.string.vstem_with_constant_acceleration_distance_here_is_initial_sp),
            listOf(
                s(R.string.vstem_initial_speed_in_m_s),
                s(R.string.vstem_acceleration_in_m_s),
                s(R.string.vstem_time_in_seconds),
            ),
            listOf(1, 2, 3),
            listOf(1, 1, 1),
        ),
    )

private fun Ink.apparatus(model: Practical, x: List<Int>, y: List<Double>) {
    when (model) {
        Practical.BALANCE -> {
            val tilt = y[0].compareTo(y[1])
            path(127, 157, 160, 112, 193, 157, 127, 157, c = blue)
            line(24, 112 + tilt * 36, 296, 112 - tilt * 36, fg, 5f)
            for (j in listOf(0, 2)) {
                val d = if (j == 0) -1 else 1
                val px = 160 + d * 12 * x[j + 1]
                val py = 112 - d * tilt * x[j + 1] * 3
                line(px, py, px, py - 19 + x[j] / 2, accent)
                oval(px, py - 33, 14 + x[j] / 2, c = accent)
                text(x[j].toString(), px, py - 33)
            }
        }
        Practical.WAVE -> wave(x[0] / 220.0, x[1] * 8.0)
        Practical.MIRROR -> reflect(y[0])
        Practical.FLOAT -> {
            path(48, 24, 48, 166, 272, 166, 272, 24)
            line(49, 74, 271, 74, blue, 3f)
            val cy =
                when {
                    y[0] < y[1] -> 54 + (40 * y[0] / y[1]).roundToInt()
                    y[0] == y[1] -> 115
                    else -> 145
                }
            path(140, cy - 20, 180, cy - 20, 180, cy + 20, 140, cy + 20, 140, cy - 20, c = accent)
            if (y[0] != y[1]) {
                val s = if (y[0] < y[1]) -1 else 1
                arrow(215, 104, 215, 104 + s * 46)
            }
        }
        Practical.SPRING -> {
            line(113, 17, 207, 17, fg, 5f)
            val gap = 5 + 14 * y[0]
            for (i in 0..9) line(
                if (i % 2 == 0) 140 else 180,
                17 + i * gap,
                if (i % 2 == 0) 180 else 140,
                17 + (i + 1) * gap,
                accent,
            )
            val end = (17 + 10 * gap).toInt()
            line(140, end, 160, end)
            if (x[1] > 0) arrow(160, end, 160, end + 26, blue)
        }
        Practical.MOTION -> {
            line(18, 126, 302, 126)
            for (i in 0..x[2]) {
                val pos = 24 + ((x[0] * i + 0.5 * x[1] * i * i) * 270 / max(1.0, y[0])).roundToInt()
                oval(pos, 108, if (i == x[2]) 16 else 4, c = if (i == x[2]) accent else blue)
            }
            text("0 m", 30, 151)
            text(number(y[0]) + " m", 260, 151)
        }
    }
}

@Composable
internal fun Studio.PracticalLab() {
    val lab = labs()[id]
    val model = Practical.entries[id]
    SourceLabel(s(R.string.vstem_simulation_no_sensor_data))
    if (!predictionStep(lab.goal)) return
    val x = lab.start.mapIndexed { i, default -> int("input$i", default) }
    val y = model.calculate(x)
    val a = number(y[0])
    val b = number(y.last())
    val (result, caption) =
        when (model) {
            Practical.BALANCE ->
                when {
                    y[0] == y[1] -> s(R.string.vstem_balanced)
                    y[0] > y[1] -> s(R.string.vstem_left_side_down)
                    else -> s(R.string.vstem_right_side_down)
                } to (s(R.string.vstem_left_and_right_moments_in_newton_metres) + " · $a / $b")
            Practical.WAVE -> "$a m" to s(R.string.vstem_wavelength_1_5_metre_span_at_330_m_s)
            Practical.MIRROR ->
                "$a°" to
                    (s(R.string.vstem_reflection_from_normal_angle_between_arms_in_degrees) +
                        " · $b")
            Practical.FLOAT ->
                when {
                    y[0] < y[1] -> s(R.string.vstem_floats)
                    y[0] > y[1] -> s(R.string.vstem_sinks)
                    else -> s(R.string.vstem_neutral_buoyancy)
                } to (s(R.string.vstem_object_and_fluid_in_kg_per_cubic_metre) + " · $a / $b")
            Practical.SPRING ->
                "$a m" to s(R.string.vstem_extension_within_the_modelled_elastic_range)
            Practical.MOTION ->
                "$a m" to
                    (s(R.string.vstem_distance_final_speed_in_m_s_dots_one_second_apart) + " · $b")
        }
    val observation =
        listOf(lab.title, result, caption)
            .plus(x.mapIndexed { i, n -> lab.labels[i] + " = " + n })
            .joinToString(". ")
    ReadingValue(result)
    Notice(caption)
    Plate(observation) { apparatus(model, x, y) }
    Action(s(R.string.vstem_read_result), false, !audio.quiet && mode != 3) { repeat(observation) }
    if (model == Practical.FLOAT) {
        PairActions(
            s(R.string.vstem_wood_block),
            s(R.string.vstem_stone),
            { write("input0" to 60, "input1" to 100) },
            { write("input0" to 260, "input1" to 100) },
        )
    }
    if (model == Practical.MIRROR) {
        val ray = int("ray")
        val labels =
            listOf(
                s(R.string.vstem_incident_from_above_left),
                s(R.string.vstem_normal_perpendicular_to_mirror),
                s(R.string.vstem_reflected_towards_upper_right),
            )
        Notice(
            if (x.first() == 0)
                s(R.string.vstem_rays_coincide_with_the_normal_and_travel_in_opposite_d)
            else labels[ray] + if (ray == 1) "" else " · $a°"
        )
        Action(s(R.string.vstem_next_line), false) { write("ray" to (ray + 1) % 3) }
    }
    if (model == Practical.WAVE) {
        Body(s(R.string.vstem_start_at_low_device_volume_one_short_tone_fixed_level))
        Action(
            s(R.string.vstem_play_frequency) + " · ${x.first()} Hz",
            false,
            !audio.quiet && mode != 3 && !audio.playing,
        ) {
            audio.playTones(listOf(x.first().toDouble()))
        }
    }
    x.forEachIndexed { i, n ->
        val range = model.limits[i]
        val step = lab.increments[i]
        fun change(delta: Int) {
            write("input$i" to n + delta)
            cue(440.0, if (delta > 0) 660.0 else 330.0)
        }
        Label(lab.labels[i] + " · " + n)
        PairActions(
            s(R.string.vstem_decrease) + " · " + lab.labels[i],
            s(R.string.vstem_increase) + " · " + lab.labels[i],
            { change(-step) },
            { change(step) },
            n - step in range,
            n + step in range,
        )
    }
    Action(s(R.string.vstem_keep_for_comparison), false) { write("compare" to observation) }
    if (get("compare").isNotBlank())
        Panel {
            Label(s(R.string.vstem_earlier_result))
            Body(get("compare"))
            Body(observation)
        }
    Review(observation, lab.principle)
}
