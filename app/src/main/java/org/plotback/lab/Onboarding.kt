package org.plotback.lab

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private val sample = listOf("0.25" to "1.00", "0.5625" to "2.25", "1.00" to "4.00")
private const val STEPS = 4

/**
 * Short, skippable first-launch introduction. It asks for nothing that needs a permission, an account or
 * the internet, and it can be run again from Accessibility settings.
 */
@Composable
internal fun Onboarding(model: LabModel, audio: LabAudio) {
    val activity = androidx.activity.compose.LocalActivity.current
    val haptic = LocalHapticFeedback.current
    val step = model.intro.coerceIn(0, STEPS - 1)
    var point by remember { mutableIntStateOf(0) }
    val titles = listOf(R.string.intro_title_1, R.string.intro_title_2, R.string.intro_title_3, R.string.intro_title_4)
    val bodies = listOf(R.string.intro_body_1, R.string.intro_body_2, R.string.intro_body_3, R.string.intro_body_4)
    Label(stringResource(R.string.intro_step, step + 1, STEPS))
    Display(stringResource(titles[step]))
    Body(stringResource(bodies[step]))
    when (step) {
        0 -> Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { l ->
                Option(l.nativeName, model.language == l) {
                    model.intro = 1                    // the next step opens in the chosen language
                    (activity as? MainActivity)?.switchLanguage(l)
                }
            }
        }
        1 -> {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Option(stringResource(R.string.text_standard), model.textScale == TextScale.STANDARD) { model.textScale = TextScale.STANDARD }
                Option(stringResource(R.string.text_large), model.textScale == TextScale.LARGE) { model.textScale = TextScale.LARGE }
                Option(stringResource(R.string.text_xlarge), model.textScale == TextScale.EXTRA) { model.textScale = TextScale.EXTRA }
            }
            Toggle(stringResource(R.string.set_contrast), model.highContrast) { model.highContrast = it }
            Toggle(stringResource(R.string.intro_slow), model.slowSpeech) { model.slowSpeech = it; audio.slow = it }
            val line = stringResource(R.string.intro_sample)
            Action(stringResource(R.string.intro_play_sample), false, enabled = !model.quiet) { audio.read(line) }
            Notice(voiceStatusText(audio.voice, model.language), audio.voice != VoiceState.AVAILABLE && audio.voice != VoiceState.LOADING)
        }
        2 -> {
            Action(stringResource(R.string.intro_buzz), false) { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
            val (length, t2) = sample[point]
            val text = stringResource(R.string.intro_point, point + 1, sample.size, length, t2)
            Body(text)
            PairActions(stringResource(R.string.intro_prev_point), stringResource(R.string.intro_next_point),
                { point = (point - 1).coerceAtLeast(0); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                { point = (point + 1).coerceAtMost(sample.lastIndex); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                firstEnabled = point > 0, secondEnabled = point < sample.lastIndex)
            Action(stringResource(R.string.intro_read_point), false, enabled = !model.quiet) { audio.read(text) }
        }
    }
    if (step < STEPS - 1) {
        if (step != 0) Action(stringResource(R.string.intro_next)) { model.intro = step + 1 }
        else Action(stringResource(R.string.intro_next)) { model.intro = 1 }
    } else Action(stringResource(R.string.intro_start)) { audio.stop(); model.intro = -1; model.onIntroDone() }
    LinkAction(stringResource(R.string.intro_skip)) { audio.stop(); model.intro = -1; model.onIntroDone() }
}
