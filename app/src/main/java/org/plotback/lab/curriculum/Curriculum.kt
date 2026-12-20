package org.plotback.lab.curriculum

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Typed reader for the shared curriculum contract, version 1. Reads local JSON only. Every entry is
 * validated on its own: a bad entry is dropped and reported in [Bank.issues], and a file that is
 * missing, unreadable or empty leaves the reader with an empty list so the caller can fall back.
 * Answer keys, explanations and rubrics are kept in [Question] but must be shown only after submission.
 */
enum class Mode(val label: String) {
    PRACTICE("Practice with supplied data"), MANUAL("Safe hands-on activity"),
    PARTNER("Needs a teacher or partner"), SENSOR("Uses a phone sensor route");
    companion object { fun parse(s: String) = entries.firstOrNull { it.name.equals(s, ignoreCase = true) } }
}

val LEVELS = listOf("Primary", "Middle", "Secondary", "Senior secondary")

data class Source(val label: String, val url: String, val section: String)

data class Activity(
    val id: String, val title: String, val subject: String, val level: String, val mode: Mode,
    val objective: String, val materials: List<String>, val safety: String, val prediction: String,
    val steps: List<String>, val evidence: String, val reflection: String, val source: Source
)

enum class QType { CHOICE, SPOKEN }

data class Question(
    val id: String, val activityId: String, val type: QType, val prompt: String, val choices: List<String>,
    val correctIndex: Int?, val explanation: String, val rubric: List<String>
)

enum class Origin(val label: String) {
    SHIPPED(org.plotback.lab.domain.en("Curriculum assets")), FALLBACK(org.plotback.lab.domain.en("Built-in fallback practice bank")), FIXTURE("Test fixture"), NONE("No content")
}

data class Bank(
    val activities: List<Activity>, val questions: List<Question>, val issues: List<String>, val origin: Origin
) {
    val usable get() = questions.isNotEmpty()
    fun questionsFor(activityId: String) = questions.filter { it.activityId == activityId }
    fun activity(id: String) = activities.firstOrNull { it.id == id }
}

private val ID = Regex("[a-z][a-z0-9-]{2,63}")

object CurriculumReader {
    const val VERSION = 1

    class Parsed<T>(val items: List<T>, val issues: List<String>)

    private fun root(text: String?, key: String): Pair<JSONArray?, String?> {
        if (text.isNullOrBlank()) return null to "file missing or empty"
        return try {
            val o = JSONObject(text)
            if (o.optInt("version", -1) != VERSION) return null to "unsupported version ${o.opt("version")}"
            val a = o.optJSONArray(key) ?: return null to "missing '$key' list"
            a to null
        } catch (e: JSONException) { null to "not valid JSON" }
    }

    private fun strings(o: JSONObject, key: String, minSize: Int = 0, max: Int = 20): List<String>? {
        val a = o.optJSONArray(key) ?: return null
        if (a.length() < minSize || a.length() > max) return null
        return List(a.length()) { i -> (a.opt(i) as? String)?.trim()?.takeIf { it.isNotEmpty() && it.length <= 400 } ?: return null }
    }

    private fun text(o: JSONObject, key: String, max: Int = 400, allowEmpty: Boolean = false): String? {
        val v = o.opt(key) as? String ?: return null
        val t = v.trim()
        return if ((t.isEmpty() && !allowEmpty) || t.length > max) null else t
    }

    fun activities(text: String?): Parsed<Activity> {
        val (array, problem) = root(text, "activities")
        if (array == null) return Parsed(emptyList(), listOf("activities: $problem"))
        val issues = ArrayList<String>()
        val out = ArrayList<Activity>()
        val seen = mutableSetOf<String>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i)
            val id = o?.let { text(it, "id", 64) }
            fun bad(why: String) { issues += "activity ${id ?: "#$i"}: $why" }
            if (o == null || id == null || !ID.matches(id)) { bad("invalid id"); continue }
            if (!seen.add(id)) { bad("duplicate id"); continue }
            val source = o.optJSONObject("source")
            val url = source?.let { text(it, "url", 300, allowEmpty = true) }
            val label = source?.let { text(it, "label") }
            val section = source?.let { text(it, "section") }
            if (url == null || label == null || section == null) { bad("source incomplete"); continue }
            if (url.isNotEmpty() && !(url.startsWith("https://") && !url.contains(' '))) { bad("source URL must be HTTPS or empty"); continue }
            val mode = text(o, "mode")?.let(Mode::parse) ?: run { bad("unknown mode"); null } ?: continue
            val level = text(o, "level")?.takeIf { it in LEVELS } ?: run { bad("unknown level"); null } ?: continue
            val materials = strings(o, "materials", 1, 12) ?: run { bad("materials"); null } ?: continue
            val steps = strings(o, "steps", 1, 20) ?: run { bad("steps"); null } ?: continue
            val title = text(o, "title", 120); val subject = text(o, "subject", 60); val objective = text(o, "objective")
            val safety = text(o, "safety"); val prediction = text(o, "prediction"); val evidence = text(o, "evidence")
            val reflection = text(o, "reflection")
            if (listOf(title, subject, objective, safety, prediction, evidence, reflection).any { it == null }) { bad("a required text field is missing or too long"); continue }
            out += Activity(id, title!!, subject!!, level, mode, objective!!, materials, safety!!, prediction!!, steps, evidence!!,
                reflection!!, Source(label, url, section))
        }
        return Parsed(out, issues)
    }

    fun questions(text: String?, activityIds: Set<String>): Parsed<Question> {
        val (array, problem) = root(text, "questions")
        if (array == null) return Parsed(emptyList(), listOf("questions: $problem"))
        val issues = ArrayList<String>()
        val out = ArrayList<Question>()
        val seen = mutableSetOf<String>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i)
            val id = o?.let { text(it, "id", 64) }
            fun bad(why: String) { issues += "question ${id ?: "#$i"}: $why" }
            if (o == null || id == null || !ID.matches(id)) { bad("invalid id"); continue }
            if (!seen.add(id)) { bad("duplicate id"); continue }
            val activity = text(o, "activityId", 64)
            if (activity == null || activity !in activityIds) { bad("unknown activityId"); continue }
            val prompt = text(o, "prompt", 500); val explanation = text(o, "explanation", 600)
            val rubric = strings(o, "rubric", 0, 10)
            if (prompt == null || explanation == null || rubric == null) { bad("a required field is missing"); continue }
            val choices = strings(o, "choices", 0, 5)
            if (choices == null) { bad("choices"); continue }
            when (text(o, "type")) {
                "choice" -> {
                    val index = if (o.has("correctIndex") && !o.isNull("correctIndex")) o.optInt("correctIndex", -1) else -1
                    if (choices.size !in 2..5 || choices.map { it.lowercase() }.distinct().size != choices.size) { bad("a choice item needs 2 to 5 distinct options"); continue }
                    if (index !in choices.indices) { bad("correctIndex out of range"); continue }
                    out += Question(id, activity, QType.CHOICE, prompt, choices, index, explanation, rubric)
                }
                "spoken" -> {
                    if (choices.isNotEmpty() || !o.isNull("correctIndex") || rubric.isEmpty()) { bad("a spoken item has no choices, a null correctIndex and a rubric"); continue }
                    out += Question(id, activity, QType.SPOKEN, prompt, emptyList(), null, explanation, rubric)
                }
                else -> bad("unknown type")
            }
        }
        return Parsed(out, issues)
    }

    /** Both files together. Questions whose activity was dropped are dropped too. */
    fun read(activitiesJson: String?, questionsJson: String?, origin: Origin): Bank {
        val a = activities(activitiesJson)
        val q = questions(questionsJson, a.items.map { it.id }.toSet())
        return Bank(a.items, q.items, a.issues + q.issues, if (a.items.isEmpty() && q.items.isEmpty()) Origin.NONE else origin)
    }

    /**
     * Shipped assets first, then the built-in fallback. Never throws. Reads [open] for a path like
     * "curriculum/v1/questions.json" and returns its text or null.
     */
    fun load(open: (String) -> String?): Bank {
        val shipped = read(open("curriculum/v1/activities.json"), open("curriculum/v1/questions.json"), Origin.SHIPPED)
        if (shipped.usable) return shipped
        val fallback = read(open("curriculum-fallback/v1/activities.json"), open("curriculum-fallback/v1/questions.json"), Origin.FALLBACK)
        return fallback.copy(issues = shipped.issues.map { "shipped: $it" } + fallback.issues)
    }
}
