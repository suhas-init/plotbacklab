package org.plotback.lab.tutor

import kotlin.math.ln

/** Outcome of one retrieval. Closest-match is never enough: callers must handle every case. */
sealed interface Retrieval {
    data class Answer(val passage: Passage, val score: Double, val coverage: Double, val runnerUp: Passage?) : Retrieval
    data class Clarify(val prompt: String, val options: List<Passage>) : Retrieval
    data class Abstain(val reason: Reason, val hint: String? = null) : Retrieval
    enum class Reason { EMPTY, UNSAFE, UNSUPPORTED_CLAIM, OFF_TOPIC, WRONG_UNIT, OTHER_LAB, LOW_CONFIDENCE }
}

/** Calibrated on the development set in test resources. See docs/review/TUTOR.md. */
data class Thresholds(
    val minCoverage: Double = 0.55,
    val minScore: Double = 1.0,
    val marginRatio: Double = 0.88,
    val clarifyCoverage: Double = 0.30,
    val minTermShare: Double = 0.5
)

/** Field-weighted BM25 with phrase boosts, conservative spelling tolerance and a stable ranking. */
class Retriever(val passages: List<Passage>, private val thresholds: Thresholds = Thresholds()) {
    private class Doc(val passage: Passage, val fields: List<List<String>>) {
        val bigrams = fields.map { f -> f.zipWithNext { a, b -> "$a $b" }.toSet() }
        val tf = fields.map { f -> f.groupingBy { it }.eachCount() }
    }

    private val weights = doubleArrayOf(3.0, 2.2, 1.5, 1.0) // question, aliases, topic and units, text
    private val k1 = 1.2
    private val b = 0.6
    private val docs = passages.map {
        Doc(it, listOf(
            Lexicon.indexTerms(it.question), Lexicon.indexTerms(it.aliases),
            Lexicon.indexTerms(it.topic + " " + it.units.joinToString(" ")), Lexicon.indexTerms(it.text)
        ))
    }
    private val avg = DoubleArray(4) { f -> docs.map { it.fields[f].size }.average().coerceAtLeast(1.0) }
    private val df: Map<String, Int> = HashMap<String, Int>().also { m ->
        for (d in docs) d.fields.flatten().toSet().forEach { m[it] = (m[it] ?: 0) + 1 }
    }
    private val vocabulary = df.keys.filter { it.length >= 6 && it[0].isLetter() }.sorted()
    private val surface: Set<String> = passages.flatMapTo(HashSet()) { p ->
        Lexicon.rawTokens(p.question + " " + p.aliases + " " + p.text)
    }.filter { it.length >= 6 && it[0].isLetter() }.toSortedSet()

    /** Repairs misspelled long words against words the corpus actually uses. Short words are never rewritten. */
    private fun repair(text: String): String = Lexicon.rawTokens(text).joinToString(" ") { w ->
        if (w.length < 6 || !w[0].isLetter() || Lexicon.isKnown(w) || w in surface) return@joinToString w
        val limit = if (w.length >= 9) 2 else 1
        var best: String? = null; var bestD = limit + 1; var tie = false
        for (v in surface) {
            if (v[0] != w[0]) continue
            val d = Lexicon.distance(w, v, limit)
            if (d < bestD) { best = v; bestD = d; tie = false } else if (d == bestD) tie = true
        }
        if (best != null && !tie) best else w
    }
    private fun idf(t: String) = ln(1.0 + (docs.size - (df[t] ?: 0) + 0.5) / ((df[t] ?: 0) + 0.5))

    /** Maps query terms onto the vocabulary. Spelling repair is limited to long words and a unique nearest term. */
    private fun resolve(term: String): Pair<String, Double>? {
        if (term in df) return term to 1.0
        if (term.length < 6 || !term[0].isLetter()) return null
        val limit = if (term.length >= 9) 2 else 1
        var best: String? = null
        var bestDistance = limit + 1
        var tie = false
        for (v in vocabulary) {
            if (v[0] != term[0]) continue
            val d = Lexicon.distance(term, v, limit)
            if (d < bestDistance) { best = v; bestDistance = d; tie = false } else if (d == bestDistance && best != null) tie = true
        }
        return if (best != null && !tie) best to 0.8 else null
    }

    private class Scored(val doc: Doc, val score: Double, val matched: Double, val hits: Int)

    fun retrieve(question: String, lab: String?, otherLabs: Boolean = true): Retrieval {
        val a = Lexicon.analyze(question).let { first ->
            if (first.injection || first.forcedClaim) first else Lexicon.analyze(repair(question)).copy(raw = question)
        }
        if (a.injection) return Retrieval.Abstain(Retrieval.Reason.UNSAFE)
        if (a.forcedClaim) return Retrieval.Abstain(Retrieval.Reason.UNSUPPORTED_CLAIM)
        val terms = a.content.mapNotNull { t -> resolve(t)?.let { (v, w) -> Triple(t, v, w) } }
        val unknown = a.content.count { t -> resolve(t) == null }
        if (a.content.isEmpty() && a.numbers.isEmpty()) return Retrieval.Abstain(Retrieval.Reason.EMPTY)
        if (terms.isEmpty()) return Retrieval.Abstain(Retrieval.Reason.OFF_TOPIC)
        val pool = if (lab == null) docs else docs.filter { lab in it.passage.labs }
        val ranked = rank(terms, a, pool)
        val top = ranked.firstOrNull()
        val queryMass = terms.sumOf { idf(it.second) * it.third } + unknown * AVERAGE_UNKNOWN_IDF
        val distinct = terms.map { it.second }.toSet()
        if (top == null || top.score <= 0.0 || queryMass <= 0.0) return other(terms, a, lab, otherLabs, distinct.size + unknown)
        val coverage = top.matched / queryMass
        val share = top.hits.toDouble() / (distinct.size + unknown)
        if (share <= thresholds.minTermShare) return other(terms, a, lab, otherLabs, distinct.size + unknown)
        if (top.score < thresholds.minScore || coverage < thresholds.clarifyCoverage) return other(terms, a, lab, otherLabs, distinct.size + unknown)
        val bad = unitConflict(a, top.doc.passage)
        if (bad != null) return Retrieval.Abstain(Retrieval.Reason.WRONG_UNIT, bad)
        val second = ranked.getOrNull(1)
        if (second != null && second.score >= top.score * thresholds.marginRatio && second.doc.passage.id != top.doc.passage.id) {
            return Retrieval.Clarify("Which do you mean?", listOf(top.doc.passage, second.doc.passage))
        }
        if (coverage < thresholds.minCoverage) return other(terms, a, lab, otherLabs, distinct.size + unknown).let {
            if (it is Retrieval.Abstain && it.reason == Retrieval.Reason.OTHER_LAB) it else Retrieval.Abstain(Retrieval.Reason.LOW_CONFIDENCE)
        }
        return Retrieval.Answer(top.doc.passage, top.score, coverage, second?.doc?.passage)
    }

    private fun other(terms: List<Triple<String, String, Double>>, a: Lexicon.Analysis, lab: String?, otherLabs: Boolean, denominator: Int): Retrieval {
        if (lab != null && otherLabs) {
            val all = rank(terms, a, docs.filter { lab !in it.passage.labs })
            val t = all.firstOrNull()
            val mass = terms.sumOf { idf(it.second) * it.third }
            if (t != null && t.hits.toDouble() / denominator > thresholds.minTermShare && t.score >= thresholds.minScore && t.matched / mass >= thresholds.clarifyCoverage + 0.05) {
                return Retrieval.Abstain(Retrieval.Reason.OTHER_LAB, t.doc.passage.topic)
            }
        }
        return Retrieval.Abstain(Retrieval.Reason.OFF_TOPIC)
    }

    private fun unitConflict(a: Lexicon.Analysis, p: Passage): String? {
        if (p.units.isEmpty() || a.units.isEmpty()) return null
        val passageClasses = p.units.mapNotNull { Lexicon.unitClass[unitKey(it)] }.toSet()
        if (passageClasses.isEmpty()) return null
        val stray = a.units.filter { Lexicon.unitClass[it] != null && Lexicon.unitClass[it] !in passageClasses }
        return stray.firstOrNull()?.let { "That passage uses ${p.units.first()}, not $it." }
    }

    private fun unitKey(u: String) = when (u) { "lx" -> "lux"; "degrees" -> "degree"; "seconds" -> "s"; "m/s2" -> "m/s2"; "s2" -> "s"; else -> u }

    private fun rank(terms: List<Triple<String, String, Double>>, a: Lexicon.Analysis, pool: List<Doc>): List<Scored> {
        val query = terms.groupBy { it.second }.mapValues { (_, v) -> v.maxOf { it.third } }
        val scored = pool.map { d ->
            var s = 0.0
            var matched = 0.0
            var hits = 0
            for ((term, w) in query) {
                var tfw = 0.0
                for (f in 0..3) {
                    val tf = d.tf[f][term] ?: 0
                    if (tf > 0) tfw += weights[f] * tf / (1 - b + b * d.fields[f].size / avg[f])
                }
                if (tfw > 0) {
                    s += idf(term) * w * tfw / (k1 + tfw)
                    matched += idf(term) * w
                    hits++
                }
            }
            val q = terms.map { it.second }
            for ((x, y) in q.zipWithNext()) {
                val key = "$x $y"
                if (key in d.bigrams[0] || key in d.bigrams[1]) s += 0.8 else if (key in d.bigrams[3]) s += 0.3
            }
            val asked = query.keys
            val questionTerms = d.fields[0].toSet()
            if (asked.size >= 2 && questionTerms.containsAll(asked) && asked.size >= 0.6 * questionTerms.size) s += 1.5
            Scored(d, s, matched, hits)
        }
        return scored.filter { it.score > 0 }.sortedWith(compareByDescending<Scored> { it.score }.thenBy { it.doc.passage.id })
    }

    private companion object { const val AVERAGE_UNKNOWN_IDF = 0.6 }
}
