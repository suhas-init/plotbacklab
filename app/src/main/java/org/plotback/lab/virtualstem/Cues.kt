package org.plotback.lab.virtualstem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlin.math.*
import org.plotback.lab.*
import org.plotback.lab.R

/** Keep the same mono output path as the host. First note encodes origin, second destination. */
internal fun horizontal(x: Int) =
    when {
        x < 120 -> 330.0
        x > 200 -> 660.0
        else -> 440.0
    }

internal fun distance(a: Region, b: Region) = hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble())

internal fun Studio.transition(a: Region?, b: Region) {
    if (a == null) {
        cue(horizontal(b.x))
        return
    }
    val d = distance(a, b)
    val side =
        if (abs(b.x - a.x) > abs(b.y - a.y)) {
            if (b.x > a.x) s(R.string.vstem_right) else s(R.string.vstem_left)
        } else if (b.y > a.y) s(R.string.vstem_down) else s(R.string.vstem_up)
    if (d > 0)
        message = side + " · " + if (d < 100) s(R.string.vstem_near) else s(R.string.vstem_far)
    if (horizontal(a.x) != horizontal(b.x)) cue(horizontal(a.x), horizontal(b.x))
    else cue(440.0, if (d >= 100) 880.0 else 550.0)
}

@Composable
internal fun Studio.CueLab() {
    Body(s(R.string.vstem_labels_and_numbers_always_remain_available_use_device))
    val modes =
        listOf(
            s(R.string.vstem_read_on_request_no_automatic_sounds),
            s(R.string.vstem_speech_and_short_mono_tones),
            s(R.string.vstem_speech_and_touch_cues_enable_touch_in_settings),
            s(R.string.vstem_text_only_app_sounds_off),
        )
    Column(Modifier.selectableGroup()) {
        modes.forEachIndexed { i, label -> Option(label, mode == i) { setFeedback(i) } }
    }
    Label(s(R.string.vstem_rehearse_the_cues))
    Body(s(R.string.vstem_low_middle_and_high_mark_left_centre_and_right_rising))
    val sounds =
        listOf(
            s(R.string.vstem_left_to_right) to listOf(330.0, 660.0),
            s(R.string.vstem_right_to_left) to listOf(660.0, 330.0),
            s(R.string.vstem_short_move) to listOf(440.0, 550.0),
            s(R.string.vstem_long_move) to listOf(440.0, 880.0),
            s(R.string.vstem_boundary) to listOf(220.0, 220.0),
        )
    for ((label, notes) in sounds) Action(
        label,
        false,
        mode != 3 && !audio.quiet && !audio.playing,
    ) {
        if (mode == 2) haptic() else audio.playTones(notes)
    }
    if (mode == 3 || audio.quiet)
        Notice(s(R.string.vstem_playback_off_check_studio_mode_and_quiet_mode))
}

/** Callable host adapter. No microphone, recognizer, automatic answer or exam command. */
internal fun Studio.commands(): Map<String, () -> Unit> = buildMap {
    for (destination in
        listOf("hub", "circuit", "diagram", "lab", "math", "saved", "cues", "teacher")) put(
        "virtualstem.open." + destination
    ) {
        go(destination)
    }
    put("virtualstem.back") { back() }
    put("virtualstem.stop") { audio.stop() }
    if (page == "diagram" && ':' in route) {
        for (delta in listOf(-1, 1)) {
            val target = int("region", -1) + delta
            if (target in atlas()[id].regions.indices)
                put(if (delta < 0) "virtualstem.previous" else "virtualstem.next") {
                    write("region" to target, "step" to -1)
                }
        }
        put("virtualstem.overview") { write("region" to -1, "step" to -1) }
    }
}
