package org.plotback.lab.tutor

import org.plotback.lab.*
import org.plotback.lab.domain.Quantity

/**
 * Immutable snapshot of a sensor notebook. Copies every field it needs, so later edits, undo,
 * clearing or navigation cannot change an answer already built, and nothing here can write back.
 */
fun SensorNotebook.toFacts(lab: String, locked: Boolean = false): ExperimentFacts {
    val light = kind == Quantity.LIGHT
    return ExperimentFacts(
        lab = lab,
        quantity = if (light) "light" else "angle",
        unit = if (light) "lux" else "°",
        spokenUnit = if (light) "lux" else "degrees",
        origin = Origin.SENSOR,
        readings = values.mapIndexed { index, mark ->
            ReadingFact(index + 1, mark.point.y, if (light) (mark.capture?.warning ?: if (mark.capture == null) "Sensor time unavailable." else null) else null)
        },
        prediction = prediction,
        locked = locked
    )
}

/**
 * Read-only facts for the help panel. Evidence Challenge is locked because it is a decision exercise;
 * a future assessment or peer-answer page must return a locked snapshot too (or null) before it is shown help.
 */
internal fun tutorFacts(model: LabModel, page: LabPage): ExperimentFacts? = when (page) {
    LabPage.LIGHT -> model.light.toFacts("LIGHT")
    LabPage.TILT -> model.tilt.toFacts("TILT")
    LabPage.EVIDENCE -> ExperimentFacts("EVIDENCE", "light", "lux", "lux", Origin.SENSOR, emptyList(), locked = true)
    LabPage.STUDY -> ExperimentFacts("SIM", "period squared", "s²", "seconds squared", Origin.TIMED,
        model.study.measuredLengths.mapIndexed { i, record ->
            val origins = record.runs.map { it.origin }.distinct()
            val source = when {
                origins.size > 1 -> Origin.MIXED
                origins.singleOrNull() == StoredReading.SIMULATION -> Origin.SIMULATION
                else -> Origin.TIMED
            }
            ReadingFact(i + 1, record.squared, source = source)
        }, locked = !helpAllowed(model, page))
    LabPage.FAULTY -> ExperimentFacts("SIM", "period squared", "s²", "seconds squared", Origin.TIMED, emptyList(),
        locked = !helpAllowed(model, page))
    LabPage.DISSOLVE -> ExperimentFacts("DISSOLVE", "dissolving time", "s", "seconds", Origin.TIMED,
        model.dissolve.trials.mapIndexed { i, trial -> ReadingFact(i + 1, trial.seconds) },
        locked = !helpAllowed(model, page))
    else -> null
}

// Remove the entire panel during assessments, including suggestions and local generation.
internal fun helpAllowed(model: LabModel, page: LabPage): Boolean = if (model.exam.inProgress) false else when (page) {
    LabPage.EVIDENCE -> model.evidence.peer == null && model.evidence.current?.step != EvidenceStep.VIVA
    LabPage.STUDY -> model.study.stage !in setOf(StudyStage.VIVA, StudyStage.REVIEW)
    LabPage.FAULTY -> !model.faulty.locked
    LabPage.DISSOLVE -> model.dissolve.stage !in setOf(StudyStage.VIVA, StudyStage.REVIEW)
    else -> page in tutorPages
}
