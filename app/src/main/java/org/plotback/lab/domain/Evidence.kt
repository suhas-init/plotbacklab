package org.plotback.lab.domain

/** Both timestamps use Android's elapsed realtime clock, including device sleep. */
data class LightCapture(val eventNs: Long, val savedNs: Long, val reused: Boolean) {
    val warning: String? get() = when {
        eventNs <= 0 || eventNs / 1_000_000 > savedNs / 1_000_000 -> "Sensor time unavailable."
        reused -> "Stale evidence. This sensor event was already saved."
        savedNs - eventNs > 5_000_000_000L -> "Stale evidence. The sample was over five seconds old at capture."
        else -> null
    }
}

internal enum class Decision(val label: String) {
    KEEP("Keep"), CORRECT("Correct"), REPEAT("Repeat")
}

internal enum class Reason(val label: String) {
    DIFFERENT("The notebook differs from a reliable source."),
    UNCERTAIN("The source is missing or stale."),
    MATCH("The notebook matches a reliable source."),
    SHAPE("The shape of the graph proves the value.")
}

internal data class EvidencePoint(val original: Double?, val warning: String? = null) {
    // Assess the same precision available in the spoken and visible light lab.
    val lux = original?.measured()?.toDouble()
    val usable = lux != null && warning == null

    fun compare(entry: Double): String {
        val source = lux?.let { "Source ${it.measured()} lux." } ?: "Source missing."
        return "Notebook ${entry.measured()} lux. $source" + (warning?.let { " $it" } ?: "")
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
        Decision.KEEP -> "Keep the entry. Both values agree. You still need a controlled test to explain why."
        Decision.CORRECT -> "Correct the copy to ${source.lux!!.measured()} lux. The instrument record stays intact."
        Decision.REPEAT -> "Repeat under the same conditions. A new reading cannot prove the old value."
    }
}
