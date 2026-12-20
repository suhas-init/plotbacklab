package org.plotback.lab

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.plotback.lab.curriculum.Mode
import org.plotback.lab.curriculum.Origin

/** Display words for curriculum codes. The codes themselves stay English so filtering and saved data never depend on the language. */
@Composable
internal fun modeText(m: Mode) = stringResource(when (m) {
    Mode.PRACTICE -> R.string.mode_practice; Mode.MANUAL -> R.string.mode_manual
    Mode.PARTNER -> R.string.mode_partner; Mode.SENSOR -> R.string.mode_sensor
})

@Composable
internal fun originText(o: Origin) = stringResource(when (o) {
    Origin.SHIPPED -> R.string.origin_shipped; Origin.FALLBACK -> R.string.origin_fallback
    Origin.FIXTURE -> R.string.origin_fixture; Origin.NONE -> R.string.origin_none
})

@Composable
internal fun levelText(l: String) = when (l) {
    "Primary" -> stringResource(R.string.level_primary); "Middle" -> stringResource(R.string.level_middle)
    "Secondary" -> stringResource(R.string.level_secondary); "Senior secondary" -> stringResource(R.string.level_senior)
    else -> l
}

@Composable
internal fun subjectText(s: String) = when (s) {
    "Physics" -> stringResource(R.string.subject_physics); "Chemistry" -> stringResource(R.string.subject_chemistry)
    "Biology" -> stringResource(R.string.subject_biology); "Maths" -> stringResource(R.string.subject_maths)
    "Geography" -> stringResource(R.string.subject_geography); "Science" -> stringResource(R.string.subject_science)
    else -> s
}

@Composable
internal fun pageTitle(p: LabPage): String = stringResource(pageRes(p).first)

@Composable
internal fun pageDescription(p: LabPage): String = stringResource(pageRes(p).second)

private fun pageRes(p: LabPage): Pair<Int, Int> = when (p) {
    LabPage.HOME -> R.string.page_home_title to R.string.page_home_desc
    LabPage.EXPERIMENTS -> R.string.page_experiments_title to R.string.page_experiments_desc
    LabPage.EVIDENCE -> R.string.page_evidence_title to R.string.page_evidence_desc
    LabPage.DATA -> R.string.page_data_title to R.string.page_data_desc
    LabPage.READER -> R.string.page_reader_title to R.string.page_reader_desc
    LabPage.LIGHT -> R.string.page_light_title to R.string.page_light_desc
    LabPage.TILT -> R.string.page_tilt_title to R.string.page_tilt_desc
    LabPage.SOUND -> R.string.page_sound_title to R.string.page_sound_desc
    LabPage.SIM -> R.string.page_sim_title to R.string.page_sim_desc
    LabPage.STUDY -> R.string.page_study_title to R.string.page_study_desc
    LabPage.DISSOLVE -> R.string.page_dissolve_title to R.string.page_dissolve_desc
    LabPage.CAMERA -> R.string.page_camera_title to R.string.page_camera_desc
    LabPage.DUO -> R.string.page_duo_title to R.string.page_duo_desc
    LabPage.FAULTY -> R.string.page_faulty_title to R.string.page_faulty_desc
    LabPage.EXAM -> R.string.page_exam_title to R.string.page_exam_desc
    LabPage.ACTIVITIES -> R.string.page_activities_title to R.string.page_activities_desc
}

@Composable
internal fun voiceStatusText(state: VoiceState, language: AppLanguage): String = stringResource(when (state) {
    VoiceState.LOADING -> R.string.voice_loading
    VoiceState.AVAILABLE -> if (language == AppLanguage.HINDI) R.string.voice_available_hi else R.string.voice_available_en
    VoiceState.UNAVAILABLE -> if (language == AppLanguage.HINDI) R.string.voice_missing_hi else R.string.voice_missing_en
    VoiceState.FAILED -> R.string.voice_failed
})
