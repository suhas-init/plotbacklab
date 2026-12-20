package org.plotback.lab.tutor

import java.math.BigDecimal
import java.math.RoundingMode

/** Where a number came from. Shown with every data answer. */
enum class Origin(val spoken: String) {
    TIMED("from manual timing"), MIXED("combines simulation and manual timing"),
    SENSOR("saved from the phone sensor"), SIMULATION("from a simulation"), ENTERED("typed by the student")
}

/** One saved reading. [number] is the student-facing 1-based reading number. Immutable. */
data class ReadingFact(val number: Int, val value: Double, val flag: String? = null, val source: Origin? = null) {
    /** Values are compared at the two decimals the app shows and speaks. */
    val shown: BigDecimal get() = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)
}

/** Read-only snapshot of a lab. The tutor never receives the mutable notebook. */
data class ExperimentFacts(
    val lab: String,
    val quantity: String,
    val unit: String,
    val spokenUnit: String,
    val origin: Origin,
    val readings: List<ReadingFact>,
    val prediction: String? = null,
    /** True during an assessment or hidden peer answer. Data answers are refused. */
    val locked: Boolean = false,
    val notebook: List<NotebookPair> = emptyList()
) {
    /** Changes whenever any value, flag or order changes. Used to discard obsolete answers. */
    val revision: Int get() = listOf(lab, readings, locked, notebook, prediction).hashCode()
    val isLight get() = quantity == "light"
}

/** A notebook copy next to its frozen source. Null means missing. */
data class NotebookPair(val number: Int, val entry: Double?, val source: Double?)

/** A student's choice of two readings when the question was ambiguous. */
data class ReadingPair(val from: Int, val to: Int) {
    val label get() = "reading $from to reading $to"
    val question get() = "How much did it change from reading $from to reading $to?"
}

sealed interface FactAnswer {
    /** [spoken] is short. [detail] and [evidence] are optional extra lines. [source] is always shown. */
    data class Computed(
        val spoken: String,
        val detail: String,
        val evidence: List<String>,
        val source: String = "Calculated by PlotBack from your saved readings."
    ) : FactAnswer
    data class NeedReadings(val prompt: String, val options: List<ReadingPair>) : FactAnswer
    data class Unavailable(val message: String) : FactAnswer
}

/** Deterministic Kotlin answers about the student's own readings. No generated text is used here. */
object ExperimentAnswerer {
    private val high = Regex("\\b(highest|biggest|largest|greatest|maximum|max|brightest|most|top|peak)\\b")
    private val low = Regex("\\b(lowest|smallest|least|minimum|min|dimmest|darkest|bottom)\\b")
    private val changeWord = Regex("\\b(fall|fell|drop|dropped|dip|dipped|change|changed|rise|rose|risen|increase|increased|decrease|decreased|differ|difference|lower|higher|go up|go down|went up|went down|reduce|reduced|gain|lose|lost)\\b")
    private val howMuch = Regex("\\b(how much|how many|by how|what is the difference|what was the difference|difference|percent|percentage|by what)\\b")
    private val copyWord = Regex("\\b(copy|copied|copying|typed|transcribe|transcribed|entered|notebook|wrote|written)\\b")
    private val repeatWord = Regex("\\b(repeat|retake|redo|again|fresh|stale)\\b")
    private val causeWord = Regex("\\b(explain|explains|cause|caused|because|reason|responsible|due to|prove|proves)\\b")
    private val shadeWord = Regex("\\b(shade|shadow|shading|hand|cover|covered|block|blocked|palm)\\b")
    private val nextWord = Regex("\\b(next|now what|what else|what should i test|what can i try|what can i change|what could i change|what to change|what do i do)\\b")
    private val numbers = Regex("(?:reading|readings|point|points|no\\.?|number)\\s*#?\\s*(\\d+)(?:\\s*(?:and|to|,|&|with|vs|versus|through|-)\\s*(?:reading\\s*)?#?(\\d+))?")
    private val bare = Regex("(\\d+)\\s*(?:and|to|vs|versus|&)\\s*(\\d+)")

    private fun plain(question: String) = Lexicon.normalize(question).replace(Regex("[?!.]+"), " ").replace(Regex("\\s+"), " ").trim()

    /** True when the question is about the student's own readings and must be computed. */
    fun isDataQuestion(question: String): Boolean = intent(plain(question)) != null

    private enum class Intent { HIGHEST, LOWEST, CHANGE, COPY, REPEAT, CAUSE, NEXT }

    private fun intent(q: String): Intent? {
        val personal = Regex("\\b(my|mine|i|me|this|these|those|it|reading|readings|point)\\b").containsMatchIn(q)
        return when {
            copyWord.containsMatchIn(q) && Regex("\\b(correct|correctly|right|match|matches|wrong|mistake|copy|copied)\\b").containsMatchIn(q) &&
                Regex("\\b(did|do|does|is|was|are|have|has|check)\\b").containsMatchIn(q) && personal -> Intent.COPY
            shadeWord.containsMatchIn(q) && causeWord.containsMatchIn(q) && Regex("\\b(dip|drop|fall|fell|change|lower|decrease|reduction|difference)\\b").containsMatchIn(q) -> Intent.CAUSE
            nextWord.containsMatchIn(q) -> Intent.NEXT
            high.containsMatchIn(q) && Regex("\\b(reading|readings|value|point|number|one)\\b").containsMatchIn(q) -> Intent.HIGHEST
            low.containsMatchIn(q) && Regex("\\b(reading|readings|value|point|number|one)\\b").containsMatchIn(q) -> Intent.LOWEST
            changeWord.containsMatchIn(q) && (howMuch.containsMatchIn(q) || q.contains("how much")) && personal -> Intent.CHANGE
            howMuch.containsMatchIn(q) && numbers.containsMatchIn(q) -> Intent.CHANGE
            repeatWord.containsMatchIn(q) && !Regex("\\b(stale|measurement|measurements|experiment)\\b").containsMatchIn(q) &&
                (q.split(' ').size <= 5 || Regex("\\b(my|mine|these|those)\\b").containsMatchIn(q)) -> Intent.REPEAT
            else -> null
        }
    }

    private fun chosen(q: String): List<Int> {
        val ids = LinkedHashSet<Int>()
        numbers.findAll(q).forEach { m -> m.groupValues.drop(1).filter { it.isNotEmpty() }.forEach { ids += it.toIntOrNull() ?: Int.MAX_VALUE } }
        if (ids.isEmpty()) bare.findAll(q).forEach { m -> m.groupValues.drop(1).forEach { ids += it.toIntOrNull() ?: Int.MAX_VALUE } }
        return ids.toList()
    }

    fun answer(question: String, facts: ExperimentFacts): FactAnswer? {
        val q = plain(question)
        val intent = intent(q) ?: return null
        if (facts.locked) return FactAnswer.Unavailable("Help with your readings is off during an assessment. Finish and submit first.")
        val asked = when { q.contains("lux") -> "light"; q.contains("degree") -> "angle"; else -> null }
        if (asked != null && asked != facts.quantity) {
            return FactAnswer.Unavailable("This lab records ${facts.spokenUnit}, so it cannot report that unit. Ask about ${facts.spokenUnit} instead.")
        }
        if (intent == Intent.COPY) return copyCheck(facts)
        if (facts.readings.isEmpty()) return FactAnswer.Unavailable("You have no saved readings yet. Save a reading first, then ask again.")
        val picked = chosen(q)
        val missing = picked.firstOrNull { id -> facts.readings.none { it.number == id } }
        if (missing != null) {
            return FactAnswer.Unavailable("There is no reading $missing. You have ${count(facts.readings.size)}, numbered 1 to ${facts.readings.size}.")
        }
        val pool = if (picked.isEmpty()) facts.readings else facts.readings.filter { it.number in picked }
        return when (intent) {
            Intent.HIGHEST -> extreme(facts, pool, highest = true, subset = picked.isNotEmpty())
            Intent.LOWEST -> extreme(facts, pool, highest = false, subset = picked.isNotEmpty())
            Intent.CHANGE -> change(facts, picked)
            Intent.REPEAT -> repeatAdvice(facts)
            Intent.CAUSE -> cause(facts, picked)
            Intent.NEXT -> next(facts)
            Intent.COPY -> null
        }
    }

    private fun count(n: Int) = if (n == 1) "1 reading" else "$n readings"
    private fun value(f: ExperimentFacts, r: ReadingFact) = "${r.shown.toPlainString()} ${f.spokenUnit}"
    private fun line(f: ExperimentFacts, r: ReadingFact) =
        "Reading ${r.number}: ${value(f, r)}, ${(r.source ?: f.origin).spoken}, shown to two decimals." + (r.flag?.let { " Flag: $it" } ?: "")

    private fun extreme(f: ExperimentFacts, pool: List<ReadingFact>, highest: Boolean, subset: Boolean): FactAnswer {
        if (pool.size == 1 && !subset) return FactAnswer.Unavailable("You have only one reading so far, reading 1 at ${value(f, pool[0])}. Save another to compare.")
        val best = if (highest) pool.maxOf { it.shown } else pool.minOf { it.shown }
        val winners = pool.filter { it.shown.compareTo(best) == 0 }
        val word = if (highest) "highest" else "lowest"
        val head = if (winners.size == 1) "Reading ${winners[0].number} was the $word, at ${value(f, winners[0])}."
        else "Readings ${winners.joinToString(", ") { it.number.toString() }} tie for the $word, each at ${value(f, winners[0])}."
        val flagged = winners.filter { it.flag != null }
        val extra = if (flagged.isNotEmpty()) " Reading ${flagged.first().number} is flagged, so repeat it with fresh evidence before relying on it." else ""
        val scope = if (subset) " among the readings you chose" else ""
        return FactAnswer.Computed(head + extra, "This is the $word of ${count(pool.size)}$scope. Equal values at two decimals count as a tie.",
            pool.map { line(f, it) })
    }

    private fun percent(from: BigDecimal, change: BigDecimal): String? {
        if (from.signum() == 0) return null
        val p = change.abs().multiply(BigDecimal(100)).divide(from.abs(), 1, RoundingMode.HALF_UP).stripTrailingZeros()
        return p.toPlainString()
    }

    private fun change(f: ExperimentFacts, picked: List<Int>): FactAnswer {
        val n = f.readings.size
        if (n < 2) return FactAnswer.Unavailable("You have only one reading so far. Save a second reading to see a change.")
        val pair: Pair<ReadingFact, ReadingFact> = when {
            picked.size >= 2 -> f.readings.first { it.number == picked[0] } to f.readings.first { it.number == picked[1] }
            picked.size == 1 -> return FactAnswer.NeedReadings("Compare reading ${picked[0]} with which reading?",
                f.readings.filter { it.number != picked[0] }.take(6).map { ReadingPair(picked[0], it.number) })
            n == 2 -> f.readings[0] to f.readings[1]
            else -> return FactAnswer.NeedReadings("You have ${count(n)}. Which two do you want to compare?",
                (1 until n).map { ReadingPair(it, it + 1) }.takeLast(5) + ReadingPair(1, n))
        }
        val (a, b) = pair
        if (a.number == b.number) return FactAnswer.Unavailable("Choose two different readings to compare.")
        val delta = b.shown - a.shown
        val flagged = listOf(a, b).filter { it.flag != null }
        val warn = flagged.joinToString(" ") { "Reading ${it.number} is flagged: ${it.flag} A repeated or stale event calls for fresh evidence." }
        val head: String
        val pct: String
        if (delta.signum() == 0) {
            head = "No change at two decimals between reading ${a.number} and reading ${b.number}, both ${value(f, a)}."
            pct = ""
        } else {
            val dir = if (delta.signum() < 0) "fell" else "rose"
            head = "From reading ${a.number} to reading ${b.number} it $dir by ${delta.abs().toPlainString()} ${f.spokenUnit}, from ${a.shown.toPlainString()} to ${b.shown.toPlainString()}."
            pct = when {
                f.quantity == "angle" -> " Percentage change is not used for angles."
                percent(a.shown, delta) == null -> " The percentage change is undefined because reading ${a.number} is zero."
                else -> " That is ${percent(a.shown, delta)} percent of reading ${a.number}."
            }
        }
        val spoken = (head + pct + " This shows what changed, not why." + (if (warn.isNotEmpty()) " $warn" else "")).trim()
        return FactAnswer.Computed(spoken, "Change is the later reading minus the earlier one, at two decimals.",
            listOf(line(f, a), line(f, b)))
    }

    private fun repeatAdvice(f: ExperimentFacts): FactAnswer {
        val flagged = f.readings.filter { it.flag != null }
        if (flagged.isEmpty()) {
            return FactAnswer.Computed("None of your ${count(f.readings.size)} is flagged. A repeat is still useful to see whether the result agrees.",
                "Repeat one condition with the same setup and compare it with your earlier reading.", f.readings.map { line(f, it) })
        }
        val first = flagged.first()
        return FactAnswer.Computed("${flagged.size} of your ${f.readings.size} readings need fresh evidence. Start with reading ${first.number}: ${first.flag}",
            "Restore the same conditions and wait for a new sensor event before you save again.", flagged.map { line(f, it) })
    }

    private fun cause(f: ExperimentFacts, picked: List<Int>): FactAnswer {
        if (f.readings.size < 2) return FactAnswer.Unavailable("You need at least two readings before asking what explains a change. Save a second reading.")
        if (!f.isLight) return FactAnswer.Unavailable("A difference alone cannot establish the cause. Repeat the trial with one controlled change.")
        val base = change(f, picked)
        if (base !is FactAnswer.Computed) return base
        return FactAnswer.Computed(
            base.spoken.replace(" This shows what changed, not why.", "") +
                " The dip alone cannot show that shade is the cause. Shade is one possible explanation. To test it, keep the phone position and room light the same, shade only the sensor, then remove the shade and take a fresh reading. If it returns near the earlier reading, shade is supported.",
            "A reading change records what happened. A controlled repeat tests why.", base.evidence)
    }

    private fun next(f: ExperimentFacts): FactAnswer {
        val flagged = f.readings.firstOrNull { it.flag != null }
        val text = when {
            f.readings.size < 2 -> "Save a reference reading, predict, change one thing, then save a second reading."
            flagged != null -> "Repeat reading ${flagged.number} with a fresh sensor event before you draw a conclusion."
            f.quantity == "period squared" -> "Change the string length, keeping the release angle small and the bob the same. Time the same number of cycles."
            f.quantity == "dissolving time" -> "Change only stirring. Keep water temperature, water volume and sugar quantity constant."
            f.isLight -> "Choose one possible cause, change only that, and repeat. For example restore the original light and check that the reading returns near your first one."
            else -> "Change the ramp by one measured step, hold the phone flush and still, and save another reading. Compare each with reading 1."
        }
        return FactAnswer.Computed(text, "Change one thing at a time and keep everything else the same.", f.readings.takeLast(3).map { line(f, it) })
    }

    private fun copyCheck(f: ExperimentFacts): FactAnswer {
        if (f.notebook.isEmpty()) return FactAnswer.Unavailable("This lab reads straight from the sensor, so there is no notebook copy to check. Open Evidence Challenge to compare a copy with the sensor record.")
        val lines = f.notebook.map { p ->
            val e = p.entry?.let { BigDecimal.valueOf(it).setScale(2, RoundingMode.HALF_UP) }
            val s = p.source?.let { BigDecimal.valueOf(it).setScale(2, RoundingMode.HALF_UP) }
            val verdict = when {
                s == null -> "no source value, so repeat the measurement"
                e == null -> "no entry yet"
                e.compareTo(s) == 0 -> "matches the source"
                else -> "differs from the source ${s.toPlainString()}"
            }
            "Reading ${p.number}: entry ${e?.toPlainString() ?: "missing"}, $verdict."
        }
        val bad = lines.filter { !it.endsWith("matches the source.") }
        return FactAnswer.Computed(
            if (bad.isEmpty()) "All ${f.notebook.size} notebook entries match their sources at two decimals."
            else "${bad.size} of ${f.notebook.size} entries need a look. ${bad.first()}",
            "Entries are compared with the frozen source at two decimals. The source is never edited.", lines)
    }
}
