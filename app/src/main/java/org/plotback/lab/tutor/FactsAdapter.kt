package org.plotback.lab.tutor

import org.plotback.lab.SensorNotebook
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
