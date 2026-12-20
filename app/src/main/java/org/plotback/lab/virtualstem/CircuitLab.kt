package org.plotback.lab.virtualstem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.plotback.lab.*
import org.plotback.lab.R

internal fun Studio.circuits() =
    listOf(
        s(R.string.vstem_free_build),
        s(R.string.vstem_complete_the_loop),
        s(R.string.vstem_find_the_broken_link),
        s(R.string.vstem_light_the_lamp),
        s(R.string.vstem_series_comparison),
        s(R.string.vstem_parallel_comparison),
        s(R.string.vstem_predict_the_current),
        s(R.string.vstem_repair_the_meter),
        s(R.string.vstem_mystery_resistance),
    )

private fun Studio.task() =
    when (id) {
        1 -> s(R.string.vstem_join_the_free_ends_what_will_6_volts_do_across_200_ohm)
        2 -> s(R.string.vstem_the_switch_is_closed_which_missing_connection_stops_th)
        3 -> s(R.string.vstem_which_switch_state_will_light_a_60_ohm_lamp)
        4 -> s(R.string.vstem_compare_the_drops_across_100_and_200_ohms_in_series)
        5 -> s(R.string.vstem_compare_branch_currents_through_two_parallel_100_ohm_r)
        6 -> s(R.string.vstem_estimate_current_through_200_ohms_at_6_volts_before_cl)
        7 -> s(R.string.vstem_the_voltmeter_blocks_current_rewire_it_across_the_resi)
        8 -> s(R.string.vstem_a_6_volt_supply_gives_0_04_amperes_infer_the_resistanc)
        else -> s(R.string.vstem_start_with_a_working_loop_change_one_value_or_remove_a)
    }

private fun Studio.insight() =
    when (id) {
        4 -> s(R.string.vstem_series_resistances_add_at_0_02_a_the_drops_are_2_and_4)
        5 -> s(R.string.vstem_each_branch_gets_6_v_the_two_0_06_a_currents_add_to_0)
        7 -> s(R.string.vstem_an_ideal_voltmeter_draws_no_current_place_it_in_parall)
        8 -> s(R.string.vstem_resistance_is_voltage_divided_by_current_6_divided_by)
        else -> s(R.string.vstem_a_closed_conducting_path_is_needed_in_a_single_resisti)
    }

private fun Studio.kind(k: Kind) =
    when (k) {
        Kind.CELL -> s(R.string.vstem_battery)
        Kind.R -> s(R.string.vstem_resistor)
        Kind.SWITCH -> s(R.string.vstem_switch)
        Kind.LAMP -> s(R.string.vstem_lamp)
        Kind.AMPS -> s(R.string.vstem_ammeter)
        Kind.VOLTS -> s(R.string.vstem_voltmeter)
        Kind.WIRE -> s(R.string.vstem_wire)
    }

@Composable
internal fun Studio.CircuitLab() {
    val initial = setup(id).encode()
    val board = Board.decode(get("board", initial))
    val parts = board.parts
    val sol = board.solve()
    val selected = int("selected").coerceIn(0, parts.lastIndex.coerceAtLeast(0))
    val pin = int("pin", -1)
    val closed = sol.current > 0.0
    val open = s(R.string.vstem_open)
    val shut = s(R.string.vstem_closed)
    val amp = s(R.string.vstem_amperes)
    val volt = s(R.string.vstem_volts)
    val ohm = s(R.string.vstem_ohms)
    val watt = s(R.string.vstem_watts)
    fun name(i: Int) = kind(parts[i].kind) + " ${i+1}"
    fun terminal(p: Int): String {
        val pos =
            if (parts[p / 2].kind == Kind.CELL)
                if (p % 2 == 0) s(R.string.vstem_positive)
                else s(R.string.vstem_negative_zero_volts)
            else if (p % 2 == 0) s(R.string.vstem_first) else s(R.string.vstem_second)
        return name(p / 2) + " · " + pos
    }
    fun reading(n: Double?, unit: String) =
        n?.let { number(it) + " " + unit } ?: s(R.string.vstem_undetermined)
    fun detail(i: Int): String {
        val part = parts[i]
        val meter = sol.readings.getOrNull(i)
        val value =
            when {
                part.load -> reading(part.value, ohm)
                part.kind == Kind.SWITCH -> if (part.ideal) shut else open
                part.kind == Kind.CELL && meter == null -> reading(part.value, volt)
                else -> ""
            }
        return listOfNotNull(
                name(i),
                value.takeIf { it.isNotEmpty() },
                meter?.let {
                    listOf(reading(it.volts, volt), reading(it.amps, amp), reading(it.watts, watt))
                        .joinToString(", ")
                },
            )
            .joinToString(" · ")
    }
    fun edit(next: Board, index: Int = selected) {
        undoable("board", initial, next.encode())
        write("pin" to null, "selected" to index, "amount" to null)
        message =
            s(R.string.vstem_circuit_updated) +
                " · " +
                (next.solve().let {
                    if (it.fault == null) reading(it.current, amp)
                    else s(R.string.vstem_check_wiring)
                })
        cue(330.0, if (next.solve().current > 0) 660.0 else 220.0)
    }
    val status =
        when (sol.fault) {
            Fault.SOURCE -> s(R.string.vstem_add_one_battery)
            Fault.WIRING -> s(R.string.vstem_remove_duplicate_or_invalid_links)
            Fault.SHORT -> s(R.string.vstem_short_circuit_remove_the_direct_path_across_the_batter)
            Fault.RANGE,
            Fault.UNSTABLE -> s(R.string.vstem_invalid_values_undo_or_restart)
            null ->
                when {
                    closed ->
                        s(R.string.vstem_conducting_loop) +
                            " · " +
                            reading(parts.first { it.kind == Kind.CELL }.value / sol.current, ohm)
                    parts.any { it.kind == Kind.SWITCH && !it.ideal } ->
                        s(R.string.vstem_switch_open_close_it_and_check_the_return_path)
                    parts.any { it.kind == Kind.VOLTS } ->
                        s(R.string.vstem_no_conducting_loop_a_voltmeter_cannot_complete_it)
                    else -> s(R.string.vstem_incomplete_path_connect_both_ends_of_a_load_back_to_th)
                }
        }
    SourceLabel(s(R.string.vstem_dc_simulation_never_wire_real_equipment))
    if (id != 0 && !predictionStep(task())) return
    if (id == 0) Body(task())
    if (sol.fault == null) ReadingValue(number(sol.current) + " A")
    Notice(status, sol.fault != null)
    Schematic(board, selected, pin)
    if (id == 4 || id == 5)
        Body(s(R.string.vstem_select_each_resistor_and_compare_its_voltage_and_curre))
    val trace = if (sol.fault == null) board.trace().joinToString(" → ") { terminal(it) } else ""
    val loose =
        parts.indices
            .flatMap { listOf(2 * it, 2 * it + 1) }
            .filter { p -> board.links.none { it.other(p) != null } }
    val warning =
        if (loose.isEmpty()) null
        else s(R.string.vstem_disconnected) + " · " + loose.joinToString { terminal(it) }
    if (warning != null) Body(warning)
    val summary =
        listOfNotNull(
                status,
                warning,
                if (sol.fault == null) reading(sol.current, amp) else null,
                trace,
            )
            .joinToString(". ")
    PairActions(
        s(R.string.vstem_read_circuit),
        s(R.string.vstem_trace_path),
        { repeat(summary) },
        {
            write("trace" to 1 - int("trace"))
            cue(330.0, 550.0)
        },
        !audio.quiet && mode != 3,
    )
    if (int("trace") == 1) Body(trace.ifBlank { status })
    History("board", initial)
    Label(s(R.string.vstem_inspect_or_select_a_part))
    Body(s(R.string.vstem_arrows_show_conventional_current_a_negative_value_mean))
    if (pin >= 0) {
        Notice(s(R.string.vstem_connecting_from) + " " + terminal(pin))
        Action(s(R.string.vstem_cancel_connection), false) { write("pin" to null) }
    }
    Column(Modifier.selectableGroup()) {
        parts.indices.forEach { i ->
            Option(detail(i), i == selected) { write("selected" to i, "amount" to null) }
        }
    }
    parts.getOrNull(selected)?.let { k ->
        Panel {
            Label(name(selected))
            if (k.kind == Kind.SWITCH)
                Action(
                    if (k.ideal) s(R.string.vstem_open_switch) else s(R.string.vstem_close_switch)
                ) {
                    edit(
                        board.copy(
                            parts =
                                parts.toMutableList().apply {
                                    set(selected, k.copy(value = 1.0 - k.value))
                                }
                        )
                    )
                }
            if (k.kind == Kind.LAMP)
                Notice(
                    if ((sol.readings.getOrNull(selected)?.watts ?: 0.0) > 0)
                        s(R.string.vstem_lamp_lit)
                    else s(R.string.vstem_lamp_off)
                )
            for (p in 2 * selected..2 * selected + 1) {
                val links = board.links.filter { it.other(p) != null }
                val label = terminal(p)
                Body(
                    label +
                        " · " +
                        reading(sol.pins.getOrNull(p), volt) +
                        " · " +
                        if (links.isEmpty()) s(R.string.vstem_disconnected)
                        else links.joinToString { terminal(it.other(p)!!) }
                )
                Action(
                    (if (pin < 0) s(R.string.vstem_connect_from)
                    else s(R.string.vstem_connect_to)) + " " + label,
                    enabled =
                        pin != p &&
                            board.links.size < 18 &&
                            (pin < 0 || links.none { it.other(p) == pin }),
                ) {
                    if (pin < 0) write("pin" to p)
                    else {
                        edit(board.copy(links = board.links + Link(pin, p)))
                        message =
                            s(R.string.vstem_connected) +
                                " · " +
                                terminal(pin) +
                                " ↔ " +
                                terminal(p) +
                                ". " +
                                message
                    }
                }
                for (e in links) LinkAction(
                    s(R.string.vstem_disconnect) + " " + label + " ↔ " + terminal(e.other(p)!!)
                ) {
                    edit(board.copy(links = board.links - e))
                }
            }
            if (k.load || k.kind == Kind.CELL) {
                val range = if (k.load) 0.1..1e6 else 0.1..24.0
                val v = get("amount", number(k.value)).trim().toDoubleOrNull()
                Field(
                    "amount",
                    (if (k.load) ohm else volt) + " · 0.1 – " + number(range.endInclusive),
                    number(k.value),
                    16,
                )
                val valid = v != null && v in range
                if (!valid) Notice(s(R.string.vstem_use_a_number_inside_the_stated_range), true)
                Action(s(R.string.vstem_apply_value), false, valid) {
                    edit(
                        board.copy(
                            parts =
                                parts.toMutableList().apply { set(selected, k.copy(value = v!!)) }
                        )
                    )
                }
            }
            LinkAction(s(R.string.vstem_remove) + " " + name(selected)) {
                edit(board.remove(selected), 0)
            }
        }
    }
    Action(s(R.string.vstem_add_component), false, parts.size < 12) {
        write("add" to 1 - int("add"))
    }
    if (int("add") == 1)
        for (kind in Kind.entries) {
            Action(
                s(R.string.vstem_add) + " " + kind(kind),
                false,
                parts.size < 12 && (kind != Kind.CELL || parts.none { it.kind == kind }),
            ) {
                edit(board.copy(parts = parts + Part(kind)), parts.size)
                write("add" to 0)
            }
        }
    Body(s(R.string.vstem_one_ideal_battery_up_to_12_parts_and_18_links_lamps_us))
    val correct = board.meets(id, sol)
    if (id != 0 && !correct)
        Body(s(R.string.vstem_keep_the_original_values_and_fix_the_loop_to_record_un))
    Review(summary + "\n" + parts.indices.joinToString("\n") { detail(it) }, insight(), correct)
}
