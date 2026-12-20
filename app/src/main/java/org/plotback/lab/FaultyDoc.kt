package org.plotback.lab

import org.plotback.lab.domain.*

internal const val FAULTY_KIND = "Faulty-trial investigation"
private const val CHECK = "Check · "

private fun recordFor(session: FaultySession, id: String): TrialRecord? =
    TrialBank.byId(id) ?: session.liveRecords.lastOrNull { it.id == id }

/** One plain sentence for an attempt. Contains only what the student chose or wrote. */
internal fun FaultySession.describe(a: TrialAttempt): String {
    val r = a.response
    val own = if (r.ownWords.isBlank()) "" else " In my words: ${r.ownWords}."
    return "Attempt ${a.number}. I said the number means: ${r.meaning?.label?.lowercase()}. " +
        (if (r.cannotDerive) "I could not work out a period." else "My period: ${r.derivedPeriod?.twoDp()} seconds.") +
        " Decision: ${r.decision?.label}. Reason: ${r.reason?.label ?: "my own words"}.$own " +
        "Confidence: ${r.confidence?.label}." +
        (a.corrected?.let { " Corrected copy: period ${it.twoDp()} seconds; original kept." } ?: "") +
        (a.newTrial?.let { " $it" } ?: "")
}

/**
 * Builds the durable document. Original timer readings are the stored values; nothing is
 * derived into a stored number. Model feedback goes into rows labelled "Check" so a reviewer
 * can hear the student's reasoning before the checks.
 */
internal fun FaultySession.toDoc(existingId: String?, existingTitle: String?): InvestigationDoc? {
    if (attempts.isEmpty() && observations.isEmpty()) return null
    val rows = ArrayList<StudyRow>()
    observations.forEach { o ->
        rows += StudyRow("Timing ${o.id}", o.metres ?: 0.0, o.totalSeconds,
            "${o.provenance.label}. ${o.metres?.let { "Length ${it.number()} metres. " } ?: "Length unknown. "}" +
                "${o.totalSeconds.oneDp()} seconds, " +
                (if (o.usable) "${o.cycles} confirmed cycles, period ${o.period!!.twoDp()} seconds."
                else "count not confirmed; excluded from the graph."), o.provenance.label)
    }
    attempts.forEach { a ->
        val record = recordFor(this, a.recordId) ?: return@forEach
        rows += StudyRow("${record.title} · attempt ${a.number}", a.order.toDouble(), record.timerSeconds,
            describe(a) + " Written in notebook: ${record.writtenText}.", record.provenance.label)
        rows += StudyRow("$CHECK${record.title} · attempt ${a.number}", a.order.toDouble(), record.timerSeconds,
            a.grade.feedback.joinToString(" "), record.provenance.label)
    }
    if (rows.isEmpty()) return null
    val answers = attempts.map { a ->
        val r = recordFor(this, a.recordId)
        StoredAnswer(a.order - 1, r?.written ?: 0.0, a.response.decision?.name.orEmpty(),
            a.response.reason?.name.orEmpty(), r?.timerSeconds, null, null)
    }
    val own = buildString {
        append(explanation.trim().take(450))
        if (repeatNote.isNotBlank()) append("\nWhat I would repeat: ").append(repeatNote.trim().take(150))
    }
    val title = existingTitle ?: "Faulty trial · ${attempts.count { it.number == 1 }} records"
    return InvestigationDoc.fromStudy(existingId, title, FAULTY_KIND, "Find the faulty trial", "seconds",
        mode == FaultMode.PRACTICE && observations.isEmpty(), rows, prediction, answers, own,
        "${observations.size} timing(s), ${attempts.size} answer(s), ${if (spoken) "dictated" else "typed"} explanation")
}

internal val InvestigationDoc.checkRows get() = rows.filter { it.label.contains(CHECK) }
internal val InvestigationDoc.studentRows get() = rows.filter { !it.label.contains(CHECK) }
