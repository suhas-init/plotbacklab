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
    LabPage.SHEET -> R.string.page_sheet_title to R.string.page_sheet_desc
}

@Composable
internal fun voiceStatusText(state: VoiceState, language: AppLanguage): String = stringResource(when (state) {
    VoiceState.LOADING -> R.string.voice_loading
    VoiceState.AVAILABLE -> if (language == AppLanguage.HINDI) R.string.voice_available_hi else R.string.voice_available_en
    VoiceState.UNAVAILABLE -> if (language == AppLanguage.HINDI) R.string.voice_missing_hi else R.string.voice_missing_en
    VoiceState.FAILED -> R.string.voice_failed
})

/** Maps the exam's fixed English notices to the current language. Unknown text, such as a question, is shown unchanged. */
@Composable
internal fun examMessage(text: String): String {
    val known = mapOf(
        "Answer saved." to R.string.exam_msg_saved, "Draft cancelled." to R.string.exam_msg_cancelled,
        "Submitted." to R.string.exam_msg_submitted,
        org.plotback.lab.examcorner.Outcome.IGNORED.say to R.string.exam_out_ignored,
        org.plotback.lab.examcorner.Outcome.NOT_ALLOWED.say to R.string.exam_out_not_allowed,
        org.plotback.lab.examcorner.Outcome.NEEDS_CONFIRMATION.say to R.string.exam_out_confirm,
        org.plotback.lab.examcorner.Outcome.BLANK.say to R.string.exam_out_blank,
        org.plotback.lab.examcorner.Outcome.LOW_CONFIDENCE.say to R.string.exam_out_low,
        org.plotback.lab.examcorner.Outcome.TOO_LONG.say to R.string.exam_out_long,
        "I did not hear anything. Try again, or type your answer." to R.string.exam_fail_silence,
        "I could not make out an answer. Try again, or type your answer." to R.string.exam_fail_nomatch,
        "Speech recognition is not installed for this language on this phone. Type your answer instead." to R.string.exam_fail_language,
        "Speech recognition is busy. Try again in a moment, or type your answer." to R.string.exam_fail_busy,
        "The microphone is not allowed. Type your answer instead." to R.string.exam_fail_permission,
        "Speech recognition stopped. Try again, or type your answer." to R.string.exam_fail_error,
        "Time is up. Your confirmed answers are kept. Unconfirmed drafts are not counted. Review and submit." to R.string.exam_msg_time_up,
        "Five minutes left." to R.string.exam_warn_five, "One minute left." to R.string.exam_warn_one,
        org.plotback.lab.examcorner.VoiceSupport.NEEDS_PERMISSION.say to R.string.exam_vs_permission,
        org.plotback.lab.examcorner.VoiceSupport.TOO_OLD.say to R.string.exam_vs_old,
        org.plotback.lab.examcorner.VoiceSupport.NO_ENGINE.say to R.string.exam_vs_engine,
        "Listen to the question first, then answer." to R.string.exam_wait_prompt
    )
    return known[text]?.let { stringResource(it) } ?: text
}

@Composable
internal fun timeLeftText(remainingMs: Long?): String = when {
    remainingMs == null -> stringResource(R.string.exam_untimed_say)
    remainingMs < 60_000 -> stringResource(R.string.exam_time_less)
    else -> stringResource(R.string.exam_time_about, ((remainingMs + 59_999) / 60_000).toInt())
}

/** Home "continue" line in the student's language for the routes with localized wording. */
@Composable
internal fun resumeText(model: LabModel): String? {
    val english = model.resumeLabel() ?: return null
    if (model.language == AppLanguage.ENGLISH) return english
    return when (model.lastTask) {
        LabPage.EXAM -> stringResource(R.string.resume_exam)
        LabPage.FAULTY -> stringResource(R.string.resume_faulty)
        LabPage.ACTIVITIES -> stringResource(R.string.resume_activity,
            model.book.inProgress?.let { model.exam.bank.activity(it)?.title } ?: "")
        else -> english
    }
}

/** The title a screen reader announces when the screen changes, in the student's language where it is translated. */
@Composable
internal fun paneTitleText(model: LabModel, location: String): String {
    if (model.settings) return stringResource(R.string.chrome_accessibility)
    return when (model.page) {
        LabPage.EXAM -> {
            val a = model.exam.attempt
            when {
                model.exam.viewing != null -> stringResource(R.string.pane_exam_saved)
                a == null || a.stage == org.plotback.lab.examcorner.Stage.INTRO -> stringResource(R.string.exam_title)
                a.stage == org.plotback.lab.examcorner.Stage.REVIEW -> stringResource(R.string.pane_exam_review)
                a.stage == org.plotback.lab.examcorner.Stage.SUBMITTED -> stringResource(R.string.pane_exam_results)
                a.stage == org.plotback.lab.examcorner.Stage.INTERRUPTED -> stringResource(R.string.pane_exam_paused)
                a.stage == org.plotback.lab.examcorner.Stage.TIME_UP -> stringResource(R.string.pane_exam_timeup)
                else -> stringResource(R.string.pane_exam_question, a.view.number)
            }
        }
        LabPage.ACTIVITIES -> {
            val doc = model.activityDoc
            val a = model.activity?.let { model.exam.bank.activity(it) }
            when {
                doc != null -> stringResource(R.string.pane_activity_saved, doc.title)
                a == null -> stringResource(R.string.act_title)
                else -> {
                    val p = model.book.of(a.id)
                    val stage = when (p.stage) {
                        AStage.OVERVIEW -> stringResource(R.string.stage_overview); AStage.PREDICT -> stringResource(R.string.stage_prediction)
                        AStage.STEPS -> stringResource(R.string.stage_steps, p.step.coerceIn(0, a.steps.lastIndex) + 1, a.steps.size)
                        AStage.EVIDENCE -> stringResource(R.string.stage_evidence); AStage.REFLECT -> stringResource(R.string.stage_reflection)
                        AStage.DONE -> stringResource(R.string.stage_done)
                    }
                    stringResource(R.string.pane_activity, a.title, stage)
                }
            }
        }
        LabPage.FAULTY -> stringResource(R.string.pane_faulty, model.faulty.stage.text())
        else -> if (location == model.page.title) pageTitle(model.page) else location
    }
}

@Composable
internal fun provenanceText(p: org.plotback.lab.domain.Provenance) = stringResource(when (p) {
    org.plotback.lab.domain.Provenance.MANUAL -> R.string.prov_manual; org.plotback.lab.domain.Provenance.CAMERA -> R.string.prov_camera
    org.plotback.lab.domain.Provenance.DUO -> R.string.prov_duo; org.plotback.lab.domain.Provenance.SUPPLIED -> R.string.prov_supplied
    org.plotback.lab.domain.Provenance.SIMULATED -> R.string.prov_simulated
})

@Composable
internal fun org.plotback.lab.domain.Meaning.text() = stringResource(when (this) {
    org.plotback.lab.domain.Meaning.ONE_CYCLE -> R.string.mean_one_cycle; org.plotback.lab.domain.Meaning.TOTAL -> R.string.mean_total
    org.plotback.lab.domain.Meaning.DOES_NOT_MATCH -> R.string.mean_does_not_match; org.plotback.lab.domain.Meaning.CANNOT_TELL -> R.string.mean_cannot_tell
})

@Composable
internal fun org.plotback.lab.domain.TrialDecision.text() = stringResource(when (this) {
    org.plotback.lab.domain.TrialDecision.KEEP -> R.string.dec_keep; org.plotback.lab.domain.TrialDecision.CORRECT -> R.string.dec_correct
    org.plotback.lab.domain.TrialDecision.REPEAT -> R.string.dec_repeat
})

@Composable
internal fun org.plotback.lab.domain.Fault.text() = stringResource(when (this) {
    org.plotback.lab.domain.Fault.NONE -> R.string.fault_none; org.plotback.lab.domain.Fault.TOTAL_AS_PERIOD -> R.string.fault_total_as_period
    org.plotback.lab.domain.Fault.MISTYPED -> R.string.fault_mistyped; org.plotback.lab.domain.Fault.LOST_COUNT -> R.string.fault_lost_count
})

@Composable
internal fun org.plotback.lab.domain.Confidence.text() = stringResource(when (this) {
    org.plotback.lab.domain.Confidence.LOW -> R.string.conf_low; org.plotback.lab.domain.Confidence.MEDIUM -> R.string.conf_medium
    org.plotback.lab.domain.Confidence.HIGH -> R.string.conf_high
})

@Composable
internal fun FaultStage.text() = stringResource(when (this) {
    FaultStage.WELCOME -> R.string.fs_welcome; FaultStage.SETUP -> R.string.fs_setup; FaultStage.PREDICT -> R.string.fs_predict
    FaultStage.LENGTH -> R.string.fs_length; FaultStage.MEASURE -> R.string.fs_measure; FaultStage.COUNT -> R.string.fs_count
    FaultStage.WRITE -> R.string.fs_write; FaultStage.CASE -> R.string.fs_case; FaultStage.TRANSFER -> R.string.fs_transfer
    FaultStage.GRAPH -> R.string.fs_graph; FaultStage.EXPLAIN -> R.string.fs_explain; FaultStage.DONE -> R.string.fs_done
    FaultStage.REVIEW -> R.string.fs_review
})
