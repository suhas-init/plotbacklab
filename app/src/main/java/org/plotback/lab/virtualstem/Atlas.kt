package org.plotback.lab.virtualstem

import kotlin.math.abs
import org.plotback.lab.R

internal data class Region(
    val x: Int,
    val y: Int,
    val label: String,
    val detail: String,
    val parent: Int? = null,
    val links: List<Int> = emptyList(),
)

internal enum class Direction(val dx: Int, val dy: Int) {
    LEFT(-1, 0),
    RIGHT(1, 0),
    UP(0, -1),
    DOWN(0, 1),
}

internal data class Figure(
    val title: String,
    val overview: String,
    val question: String,
    val answer: String,
    val source: String,
    val regions: List<Region>,
    val process: List<Int> = emptyList(),
) {
    // Stable region IDs are the append-only, one-based figure numbers in the legend.
    fun adjacent(i: Int) =
        (regions[i].links + regions.indices.filter { i in regions[it].links }).distinct()

    fun toward(i: Int, d: Direction): Int? {
        val origin = regions[i]
        fun along(r: Region) = (r.x - origin.x) * d.dx + (r.y - origin.y) * d.dy
        fun across(r: Region) = abs((r.x - origin.x) * d.dy - (r.y - origin.y) * d.dx)
        return regions.indices
            .filter { along(regions[it]) > 0 && across(regions[it]) <= along(regions[it]) }
            .minByOrNull { along(regions[it]) + 2 * across(regions[it]) }
    }
}

internal fun Studio.atlas(): List<Figure> {
    val bio = "OpenStax • Biology 2e"
    val physics = "OpenStax • College Physics 2e"
    val chem = "OpenStax • Chemistry 2e"
    val earth = "NOAA • The Water Cycle"
    return listOf(
        Figure(
            s(R.string.vstem_plant_cell),
            s(R.string.vstem_a_leaf_cell_inside_a_rigid_wall),
            s(R.string.vstem_which_structure_captures_light),
            s(R.string.vstem_chloroplasts_contain_chlorophyll),
            bio,
            listOf(
                Region(
                    44,
                    45,
                    s(R.string.vstem_cell_wall),
                    s(R.string.vstem_cellulose_provides_support_outside_the_membrane),
                    links = listOf(1),
                ),
                Region(
                    80,
                    38,
                    s(R.string.vstem_cell_membrane),
                    s(R.string.vstem_controls_movement_into_and_out_of_the_cell),
                    0,
                ),
                Region(
                    153,
                    96,
                    s(R.string.vstem_central_vacuole),
                    s(R.string.vstem_stores_cell_sap_and_helps_maintain_pressure),
                    1,
                ),
                Region(
                    237,
                    63,
                    s(R.string.vstem_nucleus),
                    s(R.string.vstem_contains_most_of_the_genetic_material),
                    1,
                ),
                Region(
                    231,
                    133,
                    s(R.string.vstem_chloroplast),
                    s(R.string.vstem_light_energy_helps_make_sugars),
                    1,
                ),
            ),
        ),
        Figure(
            s(R.string.vstem_animal_cell),
            s(R.string.vstem_an_animal_cell_has_no_rigid_cell_wall),
            s(R.string.vstem_where_is_most_dna_found_here),
            s(R.string.vstem_most_is_in_the_nucleus_mitochondria_also_have_dna),
            bio,
            listOf(
                Region(
                    52,
                    88,
                    s(R.string.vstem_cell_membrane),
                    s(R.string.vstem_a_selective_boundary_surrounds_the_contents),
                    links = listOf(1, 2, 3),
                ),
                Region(
                    135,
                    86,
                    s(R.string.vstem_nucleus),
                    s(R.string.vstem_contains_chromosomes),
                    0,
                ),
                Region(
                    216,
                    111,
                    s(R.string.vstem_mitochondrion),
                    s(R.string.vstem_aerobic_respiration_produces_atp_here),
                    0,
                ),
                Region(
                    190,
                    49,
                    s(R.string.vstem_cytoplasm),
                    s(R.string.vstem_includes_fluid_and_structures_outside_the_nucleus_with),
                    0,
                ),
            ),
        ),
        Figure(
            s(R.string.vstem_parts_of_a_flower),
            s(R.string.vstem_follow_pollen_transfer_and_tube_growth_in_a_flower),
            s(R.string.vstem_where_does_pollen_land),
            s(R.string.vstem_pollen_lands_on_the_stigma),
            bio,
            listOf(
                Region(
                    99,
                    64,
                    s(R.string.vstem_anther),
                    s(R.string.vstem_produces_pollen_grains),
                    links = listOf(1),
                ),
                Region(
                    160,
                    30,
                    s(R.string.vstem_stigma),
                    s(R.string.vstem_receives_pollen),
                    links = listOf(2),
                ),
                Region(
                    160,
                    84,
                    s(R.string.vstem_style),
                    s(R.string.vstem_a_pollen_tube_can_grow_through_the_style),
                    links = listOf(3),
                ),
                Region(160, 135, s(R.string.vstem_ovary), s(R.string.vstem_contains_ovules)),
                Region(232, 97, s(R.string.vstem_petal), s(R.string.vstem_may_attract_pollinators)),
            ),
            listOf(0, 1, 2, 3),
        ),
        Figure(
            s(R.string.vstem_photosynthesis),
            s(R.string.vstem_trace_the_water_supply_to_a_sunlit_leaf),
            s(R.string.vstem_what_gas_supplies_carbon_for_sugars),
            s(R.string.vstem_carbon_dioxide_enters_through_stomata),
            bio,
            listOf(
                Region(
                    130,
                    159,
                    s(R.string.vstem_roots),
                    s(R.string.vstem_take_up_water_from_the_soil),
                    links = listOf(1),
                ),
                Region(
                    130,
                    106,
                    s(R.string.vstem_stem),
                    s(R.string.vstem_xylem_carries_water_towards_leaves),
                    links = listOf(2),
                ),
                Region(
                    184,
                    70,
                    s(R.string.vstem_leaf),
                    s(R.string.vstem_chloroplasts_use_light_to_help_turn_water_and_carbon_d),
                ),
                Region(
                    258,
                    32,
                    s(R.string.vstem_sun),
                    s(R.string.vstem_provides_light_energy),
                    links = listOf(2),
                ),
            ),
            listOf(0, 1, 2),
        ),
        Figure(
            s(R.string.vstem_human_heart),
            s(R.string.vstem_flow_schematic_viewed_from_the_front_body_right_is_on),
            s(R.string.vstem_which_chamber_pumps_to_the_body),
            s(R.string.vstem_the_left_ventricle_pumps_into_the_aorta),
            bio,
            listOf(
                Region(
                    103,
                    67,
                    s(R.string.vstem_right_atrium),
                    s(R.string.vstem_receives_blood_returning_from_the_body),
                    links = listOf(1),
                ),
                Region(
                    103,
                    132,
                    s(R.string.vstem_right_ventricle),
                    s(R.string.vstem_pumps_blood_to_the_lungs),
                    links = listOf(2),
                ),
                Region(
                    160,
                    23,
                    s(R.string.vstem_lungs),
                    s(R.string.vstem_blood_takes_up_oxygen_here_outside_the_heart),
                    links = listOf(3),
                ),
                Region(
                    216,
                    67,
                    s(R.string.vstem_left_atrium),
                    s(R.string.vstem_receives_blood_from_the_lungs),
                    links = listOf(4),
                ),
                Region(
                    216,
                    132,
                    s(R.string.vstem_left_ventricle),
                    s(R.string.vstem_pumps_blood_to_the_body),
                ),
            ),
            listOf(0, 1, 2, 3, 4),
        ),
        Figure(
            s(R.string.vstem_digestive_system),
            s(R.string.vstem_trace_a_simplified_food_pathway),
            s(R.string.vstem_where_are_most_nutrients_absorbed),
            s(R.string.vstem_most_are_absorbed_in_the_small_intestine),
            bio,
            listOf(
                Region(
                    135,
                    19,
                    s(R.string.vstem_mouth),
                    s(R.string.vstem_chewing_breaks_food_into_pieces),
                    links = listOf(1),
                ),
                Region(
                    135,
                    51,
                    s(R.string.vstem_oesophagus),
                    s(R.string.vstem_muscular_waves_move_food),
                    links = listOf(2),
                ),
                Region(
                    178,
                    79,
                    s(R.string.vstem_stomach),
                    s(R.string.vstem_mixes_food_with_acid_and_enzymes),
                    links = listOf(3),
                ),
                Region(
                    156,
                    133,
                    s(R.string.vstem_small_intestine),
                    s(R.string.vstem_absorbs_most_nutrients),
                    links = listOf(4),
                ),
                Region(
                    219,
                    115,
                    s(R.string.vstem_large_intestine),
                    s(R.string.vstem_absorbs_remaining_water_and_salts),
                ),
            ),
            listOf(0, 1, 2, 3, 4),
        ),
        Figure(
            s(R.string.vstem_simple_circuit),
            s(R.string.vstem_a_closed_path_for_conventional_current),
            s(R.string.vstem_what_if_the_switch_opens),
            s(R.string.vstem_the_path_breaks_and_the_lamp_goes_out),
            physics,
            listOf(
                Region(
                    33,
                    102,
                    s(R.string.vstem_battery),
                    s(R.string.vstem_maintains_a_potential_difference),
                    links = listOf(1, 2),
                ),
                Region(
                    160,
                    38,
                    s(R.string.vstem_switch),
                    s(R.string.vstem_closed_contacts_conduct),
                    links = listOf(2),
                ),
                Region(
                    222,
                    96,
                    s(R.string.vstem_lamp),
                    s(R.string.vstem_transfers_electrical_energy_into_heat_and_light),
                ),
            ),
            listOf(0, 1, 2, 0),
        ),
        Figure(
            s(R.string.vstem_pendulum_apparatus),
            s(R.string.vstem_a_bob_hangs_from_a_fixed_pivot),
            s(R.string.vstem_where_does_length_end),
            s(R.string.vstem_measure_from_pivot_to_bob_centre),
            physics,
            listOf(
                Region(
                    140,
                    25,
                    s(R.string.vstem_pivot),
                    s(R.string.vstem_fixed_point_of_suspension),
                    links = listOf(1),
                ),
                Region(
                    167,
                    84,
                    s(R.string.vstem_string),
                    s(R.string.vstem_ideal_string_has_constant_length),
                    links = listOf(2),
                ),
                Region(194, 145, s(R.string.vstem_bob), s(R.string.vstem_mass_moves_along_an_arc)),
            ),
        ),
        Figure(
            s(R.string.vstem_lever_and_fulcrum),
            s(R.string.vstem_forces_act_either_side_of_a_pivot),
            s(R.string.vstem_how_can_a_smaller_force_balance_a_larger_one),
            s(R.string.vstem_increase_its_perpendicular_distance_from_the_pivot),
            physics,
            listOf(
                Region(
                    64,
                    75,
                    s(R.string.vstem_left_load),
                    s(R.string.vstem_turns_the_beam_anticlockwise),
                    links = listOf(1),
                ),
                Region(
                    160,
                    118,
                    s(R.string.vstem_fulcrum),
                    s(R.string.vstem_supports_the_rotating_beam),
                    links = listOf(2),
                ),
                Region(
                    256,
                    75,
                    s(R.string.vstem_right_load),
                    s(R.string.vstem_turns_the_beam_clockwise),
                ),
            ),
        ),
        Figure(
            s(R.string.vstem_light_reflection),
            s(R.string.vstem_a_ray_meets_a_plane_mirror),
            s(R.string.vstem_which_line_defines_both_angles),
            s(R.string.vstem_use_the_normal_perpendicular_to_the_mirror),
            physics,
            listOf(
                Region(
                    95,
                    88,
                    s(R.string.vstem_incident_ray),
                    s(R.string.vstem_travels_toward_the_mirror),
                    links = listOf(1, 3),
                ),
                Region(
                    160,
                    154,
                    s(R.string.vstem_mirror),
                    s(R.string.vstem_reflects_the_ray_at_the_point_of_incidence),
                    links = listOf(2, 3),
                ),
                Region(
                    225,
                    88,
                    s(R.string.vstem_reflected_ray),
                    s(R.string.vstem_leaves_at_the_same_angle_to_the_normal),
                ),
                Region(
                    160,
                    51,
                    s(R.string.vstem_normal),
                    s(R.string.vstem_an_imaginary_perpendicular_at_the_point_of_incidence),
                ),
            ),
            listOf(0, 1, 2),
        ),
        Figure(
            s(R.string.vstem_mechanical_wave),
            s(R.string.vstem_snapshot_of_a_transverse_wave),
            s(R.string.vstem_what_separates_consecutive_crests),
            s(R.string.vstem_one_wavelength),
            physics,
            listOf(
                Region(
                    60,
                    44,
                    s(R.string.vstem_crest),
                    s(R.string.vstem_maximum_positive_displacement),
                    links = listOf(1),
                ),
                Region(
                    100,
                    94,
                    s(R.string.vstem_equilibrium),
                    s(R.string.vstem_displacement_is_zero),
                    links = listOf(2),
                ),
                Region(
                    140,
                    144,
                    s(R.string.vstem_trough),
                    s(R.string.vstem_maximum_negative_displacement),
                    links = listOf(3),
                ),
                Region(220, 44, s(R.string.vstem_next_crest), s(R.string.vstem_the_pattern_repeats)),
            ),
        ),
        Figure(
            s(R.string.vstem_water_molecule),
            s(R.string.vstem_two_hydrogen_atoms_bond_to_oxygen_at_about_104_5_degre),
            s(R.string.vstem_is_the_molecule_straight_or_bent),
            s(R.string.vstem_two_lone_pairs_on_oxygen_help_explain_the_bent_shape),
            chem,
            listOf(
                Region(
                    160,
                    64,
                    s(R.string.vstem_oxygen),
                    s(R.string.vstem_forms_two_covalent_bonds),
                    links = listOf(1, 2),
                ),
                Region(
                    81,
                    125,
                    s(R.string.vstem_left_hydrogen),
                    s(R.string.vstem_shares_an_electron_pair_with_oxygen),
                ),
                Region(
                    239,
                    125,
                    s(R.string.vstem_right_hydrogen),
                    s(R.string.vstem_equivalent_to_the_other_hydrogen),
                ),
            ),
        ),
        Figure(
            s(R.string.vstem_atomic_model),
            s(R.string.vstem_neutral_helium_4_a_shell_represents_energy_not_a_fixed),
            s(R.string.vstem_why_is_the_atom_neutral),
            s(R.string.vstem_two_protons_and_two_electrons_have_opposite_total_char),
            chem,
            listOf(
                Region(
                    160,
                    94,
                    s(R.string.vstem_nucleus),
                    s(R.string.vstem_two_protons_and_two_neutrons),
                    links = listOf(1),
                ),
                Region(
                    160,
                    26,
                    s(R.string.vstem_first_shell),
                    s(R.string.vstem_contains_two_electrons_in_helium),
                ),
                Region(
                    71,
                    94,
                    s(R.string.vstem_electron),
                    s(R.string.vstem_carries_negative_charge),
                    1,
                ),
            ),
        ),
        Figure(
            s(R.string.vstem_particle_arrangements),
            s(R.string.vstem_compare_spacing_in_three_states_of_matter),
            s(R.string.vstem_which_is_easily_compressed),
            s(R.string.vstem_gas_particles_have_large_gaps_between_them),
            chem,
            listOf(
                Region(
                    58,
                    35,
                    s(R.string.vstem_solid),
                    s(R.string.vstem_particles_vibrate_around_stable_positions),
                    links = listOf(1),
                ),
                Region(
                    160,
                    35,
                    s(R.string.vstem_liquid),
                    s(R.string.vstem_close_particles_can_move_past_one_another),
                    links = listOf(2),
                ),
                Region(
                    262,
                    35,
                    s(R.string.vstem_gas),
                    s(R.string.vstem_widely_separated_particles_move_freely_between_collisi),
                ),
            ),
        ),
        Figure(
            s(R.string.vstem_water_cycle),
            s(R.string.vstem_one_possible_route_through_the_water_cycle),
            s(R.string.vstem_what_forms_cloud_droplets),
            s(R.string.vstem_water_vapour_condenses_into_droplets),
            earth,
            listOf(
                Region(
                    102,
                    155,
                    s(R.string.vstem_collection),
                    s(R.string.vstem_water_gathers_in_lakes_and_seas),
                    links = listOf(1),
                ),
                Region(
                    61,
                    92,
                    s(R.string.vstem_evaporation),
                    s(R.string.vstem_liquid_changes_into_vapour),
                    links = listOf(2),
                ),
                Region(
                    159,
                    39,
                    s(R.string.vstem_condensation),
                    s(R.string.vstem_cooling_can_produce_droplets),
                    links = listOf(3),
                ),
                Region(
                    248,
                    98,
                    s(R.string.vstem_precipitation),
                    s(R.string.vstem_water_falls_as_rain_or_snow),
                    links = listOf(0),
                ),
            ),
            listOf(0, 1, 2, 3, 0),
        ),
        Figure(
            s(R.string.vstem_river_system),
            s(R.string.vstem_trace_water_downhill_into_a_lake),
            s(R.string.vstem_where_do_streams_meet),
            s(R.string.vstem_they_meet_at_a_confluence),
            earth,
            listOf(
                Region(
                    56,
                    34,
                    s(R.string.vstem_source),
                    s(R.string.vstem_the_main_channel_begins_here),
                    links = listOf(2),
                ),
                Region(
                    236,
                    37,
                    s(R.string.vstem_tributary),
                    s(R.string.vstem_this_stream_feeds_the_main_river),
                    links = listOf(2),
                ),
                Region(
                    151,
                    89,
                    s(R.string.vstem_confluence),
                    s(R.string.vstem_the_two_streams_join),
                    links = listOf(3),
                ),
                Region(
                    233,
                    145,
                    s(R.string.vstem_mouth_alt),
                    s(R.string.vstem_the_river_enters_the_lake),
                ),
            ),
            listOf(0, 2, 3),
        ),
        Figure(
            s(R.string.vstem_directional_map),
            s(R.string.vstem_north_is_up_follow_the_street_from_school_to_library),
            s(R.string.vstem_which_stop_connects_the_school_and_library),
            s(R.string.vstem_go_east_to_the_park_then_north_to_the_library),
            s(R.string.vstem_practice_map),
            listOf(
                Region(
                    62,
                    138,
                    s(R.string.vstem_school),
                    s(R.string.vstem_start_at_the_western_end),
                    links = listOf(1),
                ),
                Region(
                    198,
                    138,
                    s(R.string.vstem_park),
                    s(R.string.vstem_turn_north_here),
                    links = listOf(2),
                ),
                Region(198, 43, s(R.string.vstem_library), s(R.string.vstem_the_northern_stop)),
            ),
            listOf(0, 1, 2),
        ),
    )
}
