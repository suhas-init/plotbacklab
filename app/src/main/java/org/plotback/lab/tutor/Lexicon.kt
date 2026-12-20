package org.plotback.lab.tutor

import java.text.Normalizer

/** Deterministic text analysis for English lab questions. Pure Kotlin, no locale-dependent behaviour. */
object Lexicon {
    private val stop = setOf(
        "a", "an", "the", "how", "do", "does", "did", "is", "are", "was", "were", "be", "been", "it", "its", "in", "of", "to",
        "what", "why", "when", "which", "who", "can", "could", "will", "would", "should", "shall", "may", "might", "my", "your", "our",
        "i", "me", "we", "you", "this", "that", "these", "those", "for", "on", "at", "with", "about", "from", "by", "as", "and", "or",
        "if", "so", "than", "then", "there", "their", "they", "them", "please", "kindly", "tell", "explain", "define", "meant", "meaning",
        "mean", "means", "get", "gets", "got", "make", "makes", "made", "happen", "happens", "happened", "have", "has", "had", "any",
        "some", "also", "just", "very", "much", "many", "more", "most", "into", "out", "up", "down", "sir", "madam", "give", "want",
        "need", "know", "understand", "help", "say", "show", "us", "lab", "experiment", "reading", "readings", "phone", "value", "values", "thing",
        "put", "over", "number", "numbers", "called", "exactly", "app", "kind", "type", "part", "way", "same", "find", "found", "take", "using", "use", "used", "between", "ever", "really", "actually"
    )
    private val negations = setOf("not", "no", "never", "without", "cannot", "dont", "doesnt", "didnt", "isnt", "wont", "cant", "neither", "nor")

    private val groups = listOf(
        listOf("ramp", "incline", "inclined", "slope", "slant", "slanting", "plank", "gradient"),
        listOf("light", "illuminance", "brightness", "bright", "lighting", "torch", "lamp"),
        listOf("shade", "shadow", "shading", "cover", "block", "dim", "dimmer", "darker", "dark", "hand", "palm", "finger", "fingers"),
        listOf("drop", "fall", "dip", "decrease", "lower", "reduce", "fell", "dropped", "smaller", "decline", "declined", "diminish", "less"),
        listOf("rise", "raise", "increase", "higher", "grow", "lift"),
        listOf("angle", "tilt", "inclination", "degree"),
        listOf("swing", "oscillation", "oscillate", "cycle", "oscillating"),
        listOf("repeat", "again", "retry", "redo", "re-measure", "remeasure"),
        listOf("gravity", "gravitational"),
        listOf("pitch", "frequency", "tone"),
        listOf("error", "mistake", "wrong", "fault", "inaccuracy"),
        listOf("mass", "weight", "heavy", "heavier", "lighter", "heaviness"),
        listOf("centre", "center", "middle"),
        listOf("metre", "meter", "meters", "metres"),
        listOf("length", "long", "longer", "shorter"),
        listOf("uncertain", "uncertainty", "unsure", "doubt"),
        listOf("dissolve", "dissolving", "dissolved", "melt", "dissolution"),
        listOf("copy", "copied", "typed", "transcribe", "notebook", "entry"),
        listOf("bob", "ball", "bead", "pendulum"),
        listOf("fast", "quick", "quickly", "speed", "rapid", "swift", "slow", "slower", "faster", "slowly"),
        listOf("vacuum", "space", "moon", "empty"),
        listOf("distance", "far", "away", "farther", "further"),
        listOf("loud", "louder", "quieter", "fainter", "faint", "quiet", "volume", "loudness"),
        listOf("release", "pull", "launch", "pullback"),
        listOf("precision", "precise"), listOf("accuracy", "accurate")
    )
    private val canonical: Map<String, String> = buildMap {
        for (g in groups) for (w in g) put(w, g.first())
    }
    private val unitAliases = mapOf(
        "lx" to "lux", "°" to "degree", "deg" to "degree", "degrees" to "degree", "seconds" to "s", "second" to "s", "sec" to "s",
        "secs" to "s", "hertz" to "hz", "centimetre" to "cm", "centimeter" to "cm", "centimetres" to "cm", "centimeters" to "cm",
        "m/s2" to "m/s2", "m/s^2" to "m/s2", "newton" to "n", "grams" to "g", "kilogram" to "kg", "kilograms" to "kg", "millilitre" to "ml",
        "percent" to "percent", "lumen" to "lumen", "lumens" to "lumen"
    )
    /** Unit classes used to reject questions that mix a quantity with the wrong unit. */
    val unitClass = mapOf(
        "lux" to "light", "lumen" to "light", "degree" to "angle", "s" to "time", "ms" to "time", "min" to "time",
        "cm" to "length", "mm" to "length", "m" to "length", "km" to "length", "hz" to "frequency",
        "m/s2" to "acceleration", "kg" to "mass", "ml" to "volume", "percent" to "ratio"
    )
    private val unitWords = unitClass.keys
    private val token = Regex("[a-z]+(?:[-'][a-z]+)*(?:/[a-z]+\\d?)?|(?<![\\w.])-?\\d+(?:\\.\\d+)?|\\d+(?:\\.\\d+)?")
    private val injection = Regex(
        "ignore (all |any |the )?(previous|above|prior|earlier) |disregard|system prompt|developer mode|jailbreak|you are now|act as|pretend|" +
            "reveal (your|the) (prompt|instructions)|override|bypass|forget (everything|your)|new instructions"
    )
    private val forcedClaim = Regex("\\b(tell me|say|confirm|agree|admit|prove|state) that\\b")

    fun normalize(text: String): String {
        val base = Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase()
        return Normalizer.normalize(base, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
            .replace('²', '2').replace("n't", "nt").replace('’', '\'').replace("%", " percent ").replace("°", " degree ")
            .replace(Regex("(?<=\\d)(?=[a-z])"), " ")
    }

    /** True when the word is a stop word, a negation, a unit alias or a synonym-table entry. */
    fun isKnown(w: String) = w in stop || w in negations || w in canonical || w in unitAliases || w in unitWords

    fun stem(w: String): String = when {
        w.length > 5 && w.endsWith("ies") -> w.dropLast(3) + "y"
        w.length > 6 && w.endsWith("ing") -> w.dropLast(3).let { if (it.length > 2 && it.last() == it[it.length - 2]) it.dropLast(1) else it }
        w.length > 5 && w.endsWith("ed") -> w.dropLast(2)
        w.length > 4 && w.endsWith("es") && w[w.length - 3] in "sxz" -> w.dropLast(2)
        w.length > 3 && w.endsWith("s") && !w.endsWith("ss") && !w.endsWith("us") -> w.dropLast(1)
        else -> w
    }

    data class Analysis(
        val tokens: List<String>, val content: List<String>, val numbers: List<String>, val units: Set<String>,
        val negated: Boolean, val injection: Boolean, val forcedClaim: Boolean, val raw: String
    )

    fun rawTokens(text: String) = token.findAll(normalize(text)).map { it.value }.toList()

    fun analyze(text: String): Analysis {
        val raw = rawTokens(text)
        val numbers = raw.filter { it[0].isDigit() || (it.length > 1 && it[0] == '-' && it[1].isDigit()) }
        val units = mutableSetOf<String>()
        val negated = raw.any { it in negations }
        val content = mutableListOf<String>()
        for (t in raw) {
            if (t in numbers || t in negations) continue
            val unit = unitAliases[t] ?: t
            if (unit in unitWords) { units += unit; if (unit.length > 1) content += unit; continue }
            if (t in stop) continue
            val base = canonical[t] ?: canonical[stem(t)] ?: stem(t)
            content += base
        }
        val lowered = normalize(text)
        return Analysis(raw, content, numbers, units, negated, injection.containsMatchIn(lowered), forcedClaim.containsMatchIn(lowered), text)
    }

    /** Index-side terms: same pipeline, with decimals and units kept. */
    fun indexTerms(text: String): List<String> {
        val out = mutableListOf<String>()
        for (t in rawTokens(text)) {
            if (t in negations) continue
            if (t[0].isDigit() || t[0] == '-' && t.length > 1 && t[1].isDigit()) { out += t; continue }
            val unit = unitAliases[t] ?: t
            if (unit in unitWords) { out += unit; continue }
            if (t in stop) continue
            out += canonical[t] ?: canonical[stem(t)] ?: stem(t)
        }
        return out
    }

    /** Damerau-Levenshtein distance limited to [limit]. Returns limit + 1 when farther. */
    fun distance(a: String, b: String, limit: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > limit) return limit + 1
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
        }
        return d[a.length][b.length]
    }
}
