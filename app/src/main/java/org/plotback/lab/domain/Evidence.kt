package org.plotback.lab.domain

/** Both timestamps use Android's elapsed realtime clock, including device sleep. */
data class LightCapture(val eventNs: Long, val savedNs: Long, val reused: Boolean) {
    val warning: String? get() = when {
        eventNs <= 0 || eventNs / 1_000_000 > savedNs / 1_000_000 -> tx("Sensor time unavailable.")
        reused -> tx("Stale evidence. This sensor event was already saved.")
        savedNs - eventNs > 5_000_000_000L -> tx("Stale evidence. The sample was over five seconds old at capture.")
        else -> null
    }
}

internal enum class Decision(val label: String) {
    KEEP("Keep"), CORRECT("Correct"), REPEAT("Repeat")
}

internal enum class Reason(val label: String) {
    DIFFERENT(tx("The notebook differs from a reliable source.")),
    UNCERTAIN(tx("The source is missing or stale.")),
    MATCH(tx("The notebook matches a reliable source.")),
    SHAPE(tx("The shape of the graph proves the value."))
}

internal data class EvidencePoint(val original: Double?, val warning: String? = null) {
    // Assess the same precision available in the spoken and visible light lab.
    val lux = original?.measured()?.toDouble()
    val usable = lux != null && warning == null

    fun compare(entry: Double): String {
        val source = lux?.let { tx("Source %s lux.", it.measured()) } ?: tx("Source missing.")
        return tx("Notebook %s lux. %s", entry.measured(), source) + (warning?.let { " $it" } ?: "")
    }

    fun expected(entry: Double) = when {
        !usable -> Decision.REPEAT
        lux == entry -> Decision.KEEP
        else -> Decision.CORRECT
    }
}

internal data class VivaAnswer(
    val index: Int, val entry: Double, val source: EvidencePoint,
    val decision: Decision, val reason: Reason, val repeatLux: Double? = null
) {
    val expected = source.expected(entry)
    val justified = decision == expected && reason == when (expected) {
        Decision.KEEP -> Reason.MATCH
        Decision.CORRECT -> Reason.DIFFERENT
        Decision.REPEAT -> Reason.UNCERTAIN
    }
    val explanation get() = when (expected) {
        Decision.KEEP -> tx("Keep the entry. Both values agree. You still need a controlled test to explain why.")
        Decision.CORRECT -> tx("Correct the copy to %s lux. The instrument record stays intact.", source.lux!!.measured())
        Decision.REPEAT -> tx("Repeat under the same conditions. A new reading cannot prove the old value.")
    }
}
