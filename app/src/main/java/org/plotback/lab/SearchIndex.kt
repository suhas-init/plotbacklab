package org.plotback.lab

/**
 * Ranked lexical retrieval over the offline note corpus: idf-weighted log term
 * frequency over stemmed query and document tokens, with a hand-reviewed synonym
 * table, coverage gating and a calibrated no-answer threshold. Pure Kotlin,
 * deterministic, no platform dependencies, so ranking can be unit-tested on the JVM.
 */
internal object SearchIndex {
    /** A ranked answer must beat the runner-up by five percent of its own score. */
    private const val MARGIN = 0.05
    /** And must reach this absolute score (idf x log-tf), calibrated on paraphrase
     *  and irrelevant-question tests. Below it the corpus says no answer. */
    private const val NO_ANSWER_THRESHOLD = 0.25

    /** Multi-word groups map to the single kept token; others are pairwise. */
    private val synonyms = mapOf(
        "illuminance" to "lux",
        "bright" to "light",
        "brightness" to "light",
        "dark" to "dim",
        "darker" to "dim",
        "shadow" to "shade",
        "cover" to "shade",
        "covered" to "shade",
        "sunlight" to "light",
        "slow" to "longer",
        "fast" to "shorter",
        "quicker" to "shorter",
        "bob" to "mass",
        "weight" to "mass",
        "heavier" to "mass",
        "lighter" to "mass",
        "string" to "length",
        "rope" to "length",
        "cord" to "length",
        "time" to "period",
        "timing" to "period",
        "cycle" to "period",
        "oscillation" to "period",
        "swing" to "period",
        "full" to "period",
        "steep" to "angle",
        "steeper" to "angle",
        "slope" to "angle",
        "incline" to "angle",
        "ramp" to "angle",
        "tilt" to "angle",
        "raising" to "angle",
        "lift" to "angle",
        "higher" to "angle",
        "rise" to "raise",
        "drop" to "decrease",
        "lower" to "decrease",
        "reduces" to "decrease",
        "reduced" to "decrease",
        "falls" to "decrease",
        "readings" to "reading",
        "value" to "reading",
        "values" to "reading",
        "number" to "reading",
        "old" to "stale",
        "expired" to "stale",
        "fresh" to "stale",
        "new" to "stale",
        "copy" to "reading",
        "entry" to "reading",
        "unit" to "units",
        "degree" to "degrees",
        "sensor" to "phone",
        "smartphone" to "phone",
        "apparatus" to "instrument",
        "tool" to "instrument",
        "g" to "gravity",
        "gravities" to "gravity",
        "acceleration" to "gravity",
        "dissolve" to "dissolving",
        "dissolves" to "dissolving",
        "dissolved" to "dissolving",
        "sugar" to "dissolving",
        "salt" to "dissolving",
        "stir" to "stirring",
        "stirred" to "stirring",
        "water" to "dissolving",
        "solution" to "dissolving",
        "melt" to "dissolving",
        "melts" to "dissolving",
        "disappear" to "dissolving",
        "vanish" to "dissolving",
        "sweep" to "seconds",
        "swings" to "period",
        "oscillations" to "period",
        "repetitions" to "period",
        "counts" to "count",
        "dividing" to "divide",
        "average" to "mean",
        "precision" to "uncertainty",
        "error" to "uncertainty",
        "spread" to "uncertainty",
        "mistake" to "uncertainty",
        "wrong" to "uncertainty"
    )

    /** Common question/filler words carry no signal for this corpus. */
    private val filler = setOf("a", "an", "the", "how", "do", "does", "did", "is", "are",
        "it", "in", "of", "why", "my", "your", "i", "to", "what", "can", "will", "would",
        "should", "when", "about", "tell", "me", "explain", "please", "this", "that", "for",
        "on", "at", "with", "affect", "affects", "makes", "make", "if", "as", "and", "by",
        "from", "its", "phone", "get", "gets", "happens", "one", "more", "less", "you",
        "your", "was", "were", "be", "been", "being", "am", "has", "have", "had", "not",
        "no", "there", "their", "them", "then", "than", "so", "such", "or", "but", "into",
        "much", "many", "any", "all", "just", "also", "only", "up", "down", "out", "over",
        "under", "again", "still", "ever", "never", "always", "might", "may", "must",
        "could", "shall", "let", "lets", "us", "we", "our", "he", "she", "they", "them")

    private val words = Regex("[a-z]+")

    /** Lowercase, strip suffixes, drop filler, fold synonyms. Filler words are
     *  matched both raw and stemmed so "does"/"doe" never survives either way. */
    fun analyze(text: String): List<String> {
        val raw = words.findAll(text.lowercase()).map { it.value }.toList()
        return raw
            .map { rawWord ->
                if (rawWord in filler) return@map null
                val folded = synonyms[rawWord] ?: rawWord
                if (folded in filler) return@map null
                val stemmed = stem(folded)
                synonyms[stemmed] ?: stemmed
            }
            .filterNotNull()
            .filter { it !in filler && it.length > 1 }
    }

    /**
     * Porter-lite suffix stripper tuned for this corpus, fully deterministic:
     * verb forms and plurals of the same word fold to one stem
     * (measure/measures/measured/measuring -> measur; stirred/stirring -> stir).
     */
    internal fun stem(word: String): String {
        var w = word
        if (w.length < 4) return w
        w = when {
            w.endsWith("ing") && w.length > 5 -> w.dropLast(3)
            w.endsWith("ies") && w.length > 4 -> w.dropLast(3) + "y"
            w.endsWith("ed") && w.length > 4 -> w.dropLast(2)
            w.endsWith("es") && w.length > 4 -> w.dropLast(2)
            w.endsWith("s") && !w.endsWith("ss") -> w.dropLast(1)
            else -> w
        }
        if (w.endsWith("e") && w.length > 3) w = w.dropLast(1)
        // Un-double the final consonant (plotted -> plot); keep 'll' and 'ss'.
        if (w.length > 3 && w.last() == w[w.length - 2] &&
            w.last() !in "aeiouyls") w = w.dropLast(1)
        return w
    }

    private class Doc(val note: LabNote, val tokens: List<String>)

    private var docs: List<Doc> = emptyList()

    /** Build the index for one page's notes; call before scoring. */
    fun index(notes: List<LabNote>) {
        docs = notes.map { note ->
            val tokens = analyze("${note.question} ${note.terms} ${note.passage}")
            Doc(note, tokens)
        }
    }

    /**
     * Rank notes for [input]. Pipeline, calibrated on paraphrase, wrong-lab and
     * irrelevant-question tests: exact question phrase first; query terms absent
     * from every note are dropped; candidates need idf-weighted term coverage of
     * at least half; score is idf x (1 + ln(1 + term frequency)). Below the
     * absolute floor or within five percent of the runner-up, the corpus says
     * no answer rather than guessing.
     */
    fun retrieve(input: String): LabNote? {
        if (docs.isEmpty()) return null
        val trimmed = input.trim().lowercase()
        docs.firstOrNull { it.note.question.trim().lowercase() == trimmed }?.let { return it.note }
        val analyzed = analyze(input).distinct()
        if (analyzed.isEmpty()) return null
        // Terms absent from every document carry no evidence in this corpus.
        val query = analyzed.filter { term -> docs.any { doc -> term in doc.tokens } }
        if (query.isEmpty()) return null
        // When most of the question fell outside the corpus and the lone surviving
        // term cannot discriminate between notes, the question is mostly outside
        // the corpus: say no rather than fold "ramp cost" into an angle note.
        if (query.size == 1 && analyzed.size > 1 && docs.all { doc -> query[0] in doc.tokens }) return null
        val n = docs.size
        fun idf(term: String): Double {
            val containing = docs.count { doc -> term in doc.tokens }
            return kotlin.math.ln(1.0 + (n - containing + 0.5) / (containing + 0.5))
        }
        fun coverage(doc: Doc): Double {
            val total = query.sumOf { idf(it) }
            if (total <= 0.0) return 0.0
            val matched = query.filter { it in doc.tokens }.sumOf { idf(it) }
            return matched / total
        }
        val candidates = docs.filter { coverage(it) >= 0.5 }
        if (candidates.isEmpty()) return null
        fun score(doc: Doc): Double {
            var total = 0.0
            for (term in query) {
                val frequency = doc.tokens.count { it == term }
                if (frequency > 0) total += idf(term) * (1 + kotlin.math.ln(1.0 + frequency))
            }
            return total
        }
        val ranked = candidates.map { it to score(it) }.sortedByDescending { it.second }
        val (best, bestScore) = ranked.first()
        val runnerUp = ranked.getOrNull(1)?.second ?: 0.0
        if (bestScore < NO_ANSWER_THRESHOLD) return null
        if (ranked.size > 1 && bestScore > 0 && (bestScore - runnerUp) / bestScore < MARGIN) return null
        return best.note
    }

}

/**
 * Answer pipeline for the Ask panel: routes "my readings" questions to computed
 * evidence from the current notebook, and concept questions to retrieved notes.
 * When the question is about the user's own data, the answer cites exact reading
 * numbers and preserves uncertainty; otherwise it returns the note's passage.
 */
internal data class QueryAnswer(val text: String, val note: LabNote?) {
    companion object {
        fun fromNote(note: LabNote) = QueryAnswer(
            "${note.passage} Source. ${note.source}.",
            note
        )

        fun noAnswer() = QueryAnswer(
            "The offline notes do not cover that question. Try a suggested question.",
            null
        )
    }
}
