package org.plotback.lab.tutor

/** What the student sees. Every branch has a safe, speakable fallback. */
sealed interface Response {
    /** A sourced passage. [alternative] is a second candidate only for display, never merged. */
    data class Concept(val passage: Passage, val coverage: Double) : Response
    data class Data(val answer: FactAnswer.Computed) : Response
    data class ChooseReadings(val prompt: String, val options: List<ReadingPair>) : Response
    data class Clarify(val prompt: String, val options: List<Passage>) : Response
    data class Unavailable(val message: String) : Response
    data class NoAnswer(val message: String, val reason: Retrieval.Reason) : Response
}

/** Routes numeric questions to Kotlin and concept questions to retrieval. */
class TutorEngine(private val retriever: Retriever) {
    fun respond(question: String, lab: String, facts: ExperimentFacts?): Response {
        val trimmed = question.trim().take(240)
        if (facts != null && ExperimentAnswerer.isDataQuestion(trimmed)) {
            return when (val a = ExperimentAnswerer.answer(trimmed, facts)) {
                is FactAnswer.Computed -> Response.Data(a)
                is FactAnswer.NeedReadings -> Response.ChooseReadings(a.prompt, a.options)
                is FactAnswer.Unavailable -> Response.Unavailable(a.message)
                null -> Response.NoAnswer(NOT_COVERED, Retrieval.Reason.LOW_CONFIDENCE)
            }
        }
        return when (val r = retriever.retrieve(trimmed, lab)) {
            is Retrieval.Answer -> Response.Concept(r.passage, r.coverage)
            is Retrieval.Clarify -> Response.Clarify("That could mean two things. Which do you mean?", r.options)
            is Retrieval.Abstain -> Response.NoAnswer(when (r.reason) {
                Retrieval.Reason.UNSAFE -> "I can only answer lab questions from the offline notes and your readings."
                Retrieval.Reason.UNSUPPORTED_CLAIM -> "I cannot confirm that. Ask a question and I will answer from the notes."
                Retrieval.Reason.WRONG_UNIT -> r.hint?.let { "$it Check the unit and ask again." } ?: "Check the unit and ask again."
                Retrieval.Reason.OTHER_LAB -> "That is covered in another lab. Open that lab and ask there."
                else -> NOT_COVERED
            }, r.reason)
        }
    }

    companion object {
        const val NOT_COVERED = "The offline notes do not cover that question. Try a suggested question."
    }
}
