package org.plotback.lab

import org.plotback.lab.domain.tx
import org.plotback.lab.domain.Spoken

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

internal const val SHEET_DRAFT = "sheet-v1"
internal const val SHEET_KIND = "Lab sheet checklist"
internal const val SHEET_MAX_LINES = 60
internal const val SHEET_MAX_CHARS = 200
internal const val SHEET_MAX_STEPS = 25

enum class SheetStage { SOURCE, REVIEW, CHECKLIST, DONE }
enum class SheetOrigin(val label: String) {
    CAMERA("Camera text recognition"), TYPED("Typed by the student"), EXAMPLE("Built-in example sheet, not scanned")
}

/** One numbered instruction from the printed sheet. [warning] is set only from words printed in that instruction. */
internal data class SheetStep(val number: Int?, val text: String, val warning: Boolean)

/** What the parser found in the confirmed lines. Nothing here is invented: every word comes from a line. */
internal data class ParsedSheet(
    val title: String?, val steps: List<SheetStep>, val warnings: List<String>, val other: List<String>, val numbersIrregular: Boolean
)

internal object SheetParser {
    private val marker = Regex("""^\s*(?:(?:step|चरण)\s*)?\(?([0-9०-९]{1,2})\s*[.):\-]\s*(\S.*)$""", RegexOption.IGNORE_CASE)
    private val danger = Regex("""\b(caution|warning|danger|hot|boiling|sharp|glass|flame|goggles|acid|alkali|electric\w*|mains|careful|adult|teacher|safety|do not|never)\b""",
        RegexOption.IGNORE_CASE)
    private val terminal = charArrayOf('।', '.', '!', '?', ':', ';')

    private val hindiDanger = Regex("सावधान|चेतावनी|खतरा|ख़तरा|उबल|गरम|गर्म|आग|काँच|कांच|तेज़ धार|अम्ल|बिजली|मत छुएँ|सुरक्षा")
    fun looksLikeWarning(line: String) = danger.containsMatchIn(line) || hindiDanger.containsMatchIn(line)

    /**
     * Finds numbered instructions. A line that continues a wrapped instruction (the previous step did not end a sentence,
     * or this line starts in lower case) is joined to it. Lines before the first step become the title and any
     * printed safety words are listed separately so they can be read first.
     */
    fun parse(lines: List<String>, eachLineIsStep: Boolean = false): ParsedSheet {
        val clean = lines.map { it.trim() }.filter { it.isNotEmpty() }
        val steps = ArrayList<SheetStep>()
        val warnings = ArrayList<String>()
        val other = ArrayList<String>()
        var title: String? = null
        if (eachLineIsStep) {
            clean.take(SHEET_MAX_STEPS).forEachIndexed { i, l -> steps += SheetStep(i + 1, l, looksLikeWarning(l)) }
            return ParsedSheet(null, steps, emptyList(), clean.drop(SHEET_MAX_STEPS), false)
        }
        val text = ArrayList<String>()
        val numbers = ArrayList<Int?>()
        for (line in clean) {
            val m = marker.find(line)
            when {
                m != null -> { numbers += m.groupValues[1].toInt(); text += m.groupValues[2].trim() }
                text.isNotEmpty() && (!text.last().last().let { it in terminal } || line.first().isLowerCase()) && !looksLikeWarning(line) ->
                    text[text.lastIndex] = text.last() + " " + line
                text.isEmpty() && title == null && !looksLikeWarning(line) && steps.isEmpty() && line.length <= 80 -> title = line
                looksLikeWarning(line) -> warnings += line
                else -> other += line
            }
        }
        text.take(SHEET_MAX_STEPS).forEachIndexed { i, t -> steps += SheetStep(numbers[i], t.take(SHEET_MAX_CHARS * 2), looksLikeWarning(t)) }
        other += text.drop(SHEET_MAX_STEPS).map { "Not used: $it" }
        val printed = steps.mapNotNull { it.number }
        val irregular = printed.isNotEmpty() && printed != (printed.first()..printed.first() + printed.lastIndex).toList()
        return ParsedSheet(title, steps, warnings, other, irregular)
    }

    /** A synthetic sheet shown only when the student chooses the example. It is labelled as not scanned. */
    val example get() = if (Spoken.hindi) listOf(
        "तैरना और डूबना",
        "सावधान। गिरा हुआ पानी तुरंत पोंछें।",
        "1. कटोरे में आधा",
        "पानी भरें।",
        "2. अनुमान लगाएँ कि तीन वस्तुओं में से कौन तैरेगी। अपना अनुमान लिखें।",
        "3. एक वस्तु को धीरे से पानी पर रखें।",
        "4. पाँच सेकंड बाद साथी से पुष्टि करें कि वस्तु तैर रही है या डूब गई। इसे लिखें।",
        "5. वस्तु को सुखाएँ और बाकी दो वस्तुओं के साथ दोहराएँ।"
    ) else listOf(
        "Floating and sinking",
        "Caution: wipe up spilled water at once.",
        "1. Fill the bowl with water to about",
        "half full.",
        "2. Predict which of your three objects will float. Write it down.",
        "3. Place one object gently on the water.",
        "4. Watch for five seconds and note whether it floats or sinks.",
        "5. Dry the object and repeat for the other two."
    )
}

/** The student's work on one printed sheet. [original] is never edited; corrections live in [corrected]. */
internal class SheetSession {
    var rev by mutableIntStateOf(0)
        private set
    var stage by mutableStateOf(SheetStage.SOURCE)
        private set
    var origin by mutableStateOf(SheetOrigin.TYPED)
        private set
    val original = ArrayList<String>()
    val corrected = ArrayList<String>()
    var parsed by mutableStateOf(ParsedSheet(null, emptyList(), emptyList(), emptyList(), false))
        private set
    var eachLine by mutableStateOf(false)
        private set
    private val done = ArrayList<Boolean>()
    private val notes = ArrayList<String>()
    var current by mutableIntStateOf(0)
        private set
    var savedId: String? by mutableStateOf(null)
    var store: DraftStore? = null
    var onSaveFailed: () -> Unit = {}
    /** Set when the student typed or edited text that was cut to the allowed length. */
    var trimmed by mutableStateOf(false)
        private set

    val inProgress get() = stage == SheetStage.REVIEW || stage == SheetStage.CHECKLIST
    val steps get() = parsed.steps
    fun isDone(i: Int): Boolean { rev; return done.getOrElse(i) { false } }
    fun noteOf(i: Int): String { rev; return notes.getOrElse(i) { "" } }
    val doneCount get() = steps.indices.count { isDone(it) }
    fun lineChanged(i: Int): Boolean { rev; return corrected.getOrNull(i) != original.getOrNull(i) }
    val changedCount get() = original.indices.count { lineChanged(it) }

    private fun change(block: () -> Unit) { block(); rev++; persist() }

    fun load(lines: List<String>, from: SheetOrigin) = change {
        val cut = lines.map { it.trim() }.filter { it.isNotEmpty() }
        trimmed = cut.size > SHEET_MAX_LINES || cut.any { it.length > SHEET_MAX_CHARS }
        original.clear(); corrected.clear()
        cut.take(SHEET_MAX_LINES).map { it.take(SHEET_MAX_CHARS) }.forEach { original += it; corrected += it }
        origin = from
        stage = if (original.isEmpty()) SheetStage.SOURCE else SheetStage.REVIEW
        parsed = ParsedSheet(null, emptyList(), emptyList(), emptyList(), false)
        eachLine = false
        done.clear(); notes.clear(); current = 0; savedId = null
    }

    fun correct(i: Int, text: String) = change {
        if (i in corrected.indices && stage == SheetStage.REVIEW) corrected[i] = text.replace('\n', ' ').trim().take(SHEET_MAX_CHARS)
    }
    fun restoreLine(i: Int) = correct(i, original.getOrElse(i) { "" })
    fun removeLine(i: Int) = change { if (i in corrected.indices && stage == SheetStage.REVIEW) corrected[i] = "" }

    /** Preview of the checklist the confirmed lines would give. Does not change the session. */
    fun preview(each: Boolean = eachLine): ParsedSheet { rev; return SheetParser.parse(corrected, each) }

    /** The student has checked the text. Progress on unchanged steps is kept; otherwise the checklist starts again. */
    fun confirm(each: Boolean = false): Boolean {
        val next = SheetParser.parse(corrected, each)
        if (next.steps.isEmpty()) return false
        change {
            val oldTexts = steps.map { it.text }
            val oldDone = done.toList(); val oldNotes = notes.toList()
            parsed = next; eachLine = each
            done.clear(); notes.clear()
            next.steps.forEachIndexed { i, s ->
                val same = oldTexts.getOrNull(i) == s.text
                done += same && oldDone.getOrElse(i) { false }
                notes += if (same) oldNotes.getOrElse(i) { "" } else ""
            }
            current = current.coerceIn(0, next.steps.lastIndex)
            stage = SheetStage.CHECKLIST
        }
        return true
    }

    fun backToReview() = change { if (stage == SheetStage.CHECKLIST || stage == SheetStage.DONE) stage = SheetStage.REVIEW }
    fun go(i: Int) = change { if (steps.isNotEmpty()) current = i.coerceIn(0, steps.lastIndex) }
    fun mark(i: Int, value: Boolean) = change { if (i in done.indices) done[i] = value }
    fun note(i: Int, text: String) = change { if (i in notes.indices) notes[i] = text.trim().take(200) }
    fun finish() = change { if (stage == SheetStage.CHECKLIST) stage = SheetStage.DONE }
    fun markSaved(id: String) = change { savedId = id }
    fun resume() = change { if (stage == SheetStage.DONE) stage = SheetStage.CHECKLIST }

    fun clear() {
        stage = SheetStage.SOURCE; original.clear(); corrected.clear(); done.clear(); notes.clear()
        parsed = ParsedSheet(null, emptyList(), emptyList(), emptyList(), false)
        current = 0; savedId = null; eachLine = false; trimmed = false
        rev++; store?.delete(SHEET_DRAFT)
    }

    /** Speakable text for one step, with its printed warning first. */
    fun speak(i: Int): String {
        val s = steps.getOrNull(i) ?: return ""
        val warning = if (s.warning) tx("Printed warning in this step. ") else ""
        return tx("Step %s of %s. ", i + 1, steps.size) + warning + s.text
    }

    fun summary(): String = when (stage) {
        SheetStage.SOURCE -> tx("Lab sheet checklist. Choose where the sheet text comes from.")
        SheetStage.REVIEW -> tx("Check the recognised lines. %s lines, %s corrected.", original.size, changedCount)
        SheetStage.CHECKLIST -> speak(current) + (if (isDone(current)) tx(" Marked done.") else tx(" Not done yet.")) +
            tx(" %s of %s done.", doneCount, steps.size)
        SheetStage.DONE -> tx("Checklist finished. %s of %s steps marked done.", doneCount, steps.size)
    }

    fun readSteps() = steps.indices.joinToString(". ") { i ->
        val status = if (isDone(i)) tr("Done", "पूरा") else tr("Open", "बाकी")
        speak(i) + ". " + status + noteOf(i).takeIf { it.isNotBlank() }?.let {
            tr(". My observation. ", "। मेरा अवलोकन। ") + it
        }.orEmpty()
    }

    fun toDoc(): InvestigationDoc {
        val rows = ArrayList<StudyRow>()
        val src = origin.label
        steps.forEachIndexed { i, s ->
            rows += StudyRow("Step ${i + 1}", (i + 1).toDouble(), if (isDone(i)) 1.0 else 0.0,
                "${s.text} Done: ${if (isDone(i)) "yes" else "no"}. My observation: ${noteOf(i).ifBlank { "none" }}", "$src, checked by the student")
        }
        parsed.warnings.forEachIndexed { i, w -> rows += StudyRow("Printed warning ${i + 1}", 0.0, 0.0, w, "$src, checked by the student") }
        original.forEachIndexed { i, l ->
            rows += StudyRow("Original line ${i + 1}", (i + 1).toDouble(), 0.0, l, "$src, as captured, not edited")
        }
        return InvestigationDoc.fromStudy(savedId, "Lab sheet · ${parsed.title ?: steps.firstOrNull()?.text?.take(40) ?: "checklist"}",
            SHEET_KIND, "lab-sheet", "none", origin == SheetOrigin.EXAMPLE,
            rows, null, emptyList(), "",
            "$doneCount of ${steps.size} steps done · $changedCount lines corrected · $src")
    }

    // ---- Persistence ----------------------------------------------------------------------------

    private fun persist() {
        val s = store ?: return
        val json = snapshot()
        val ok = if (json.isEmpty()) { s.delete(SHEET_DRAFT); true } else s.write(SHEET_DRAFT, json)
        if (!ok) onSaveFailed()
    }

    fun snapshot(): String {
        if (stage == SheetStage.SOURCE || original.isEmpty()) return ""
        return JSONObject().put("schema", 1).put("stage", stage.name).put("origin", origin.name)
            .put("trimmed", trimmed)
            .put("confirmedSteps", JSONArray(steps.map { it.text }))
            .put("original", JSONArray(original)).put("corrected", JSONArray(corrected))
            .put("each", eachLine).put("current", current)
            .put("done", JSONArray(done)).put("notes", JSONArray(notes))
            .put("saved", savedId ?: JSONObject.NULL).toString()
    }

    fun restore(): Boolean {
        val json = store?.read(SHEET_DRAFT) ?: return false
        return runCatching {
            val o = JSONObject(json)
            require(o.optInt("schema") == 1)
            val orig = o.getJSONArray("original"); val corr = o.getJSONArray("corrected")
            require(orig.length() in 1..SHEET_MAX_LINES && corr.length() == orig.length())
            original.clear(); corrected.clear()
            repeat(orig.length()) { original += orig.getString(it).take(SHEET_MAX_CHARS); corrected += corr.getString(it).take(SHEET_MAX_CHARS) }
            origin = SheetOrigin.entries.first { it.name == o.getString("origin") }
            val saved = SheetStage.valueOf(o.getString("stage"))
            eachLine = o.optBoolean("each")
            trimmed = o.optBoolean("trimmed")
            parsed = SheetParser.parse(corrected, eachLine)
            done.clear(); notes.clear()
            val d = o.optJSONArray("done"); val n = o.optJSONArray("notes")
            val prior = o.optJSONArray("confirmedSteps")
            parsed.steps.indices.forEach { i ->
                // A changed line awaiting confirmation must not inherit a different step's notes.
                val same = prior == null || prior.optString(i) == steps[i].text
                done += same && d?.optBoolean(i) == true
                notes += if (same) n?.optString(i).orEmpty().take(200) else ""
            }
            stage = if (saved == SheetStage.REVIEW || parsed.steps.isEmpty()) SheetStage.REVIEW else saved
            current = o.optInt("current").coerceIn(0, (parsed.steps.size - 1).coerceAtLeast(0))
            savedId = o.optString("saved").takeIf { it.isNotBlank() && it != "null" }
            rev++
            true
        }.getOrElse { original.clear(); corrected.clear(); done.clear(); notes.clear(); stage = SheetStage.SOURCE; false }
    }
}
