package org.plotback.lab

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import org.plotback.lab.curriculum.Activity

internal const val ACTIVITY_DRAFT = "activities-v1"
internal const val ACTIVITY_KIND = "Activity sheet"

enum class AStage(val title: String) {
    OVERVIEW("Overview"), PREDICT("Prediction"), STEPS("Steps"), EVIDENCE("Evidence"), REFLECT("Reflection"), DONE("Done")
}

/** The student's own work on one activity. Only the student's words are stored; the sheet text stays in the bank. */
internal class ActivityProgress(var stage: AStage = AStage.OVERVIEW) {
    var prediction = ""
    var step = 0
    val notes = ArrayList<String>()
    var evidence = ""
    var reflection = ""
    var savedId: String? = null
    val started get() = stage != AStage.OVERVIEW || prediction.isNotBlank()
    val completed get() = stage == AStage.DONE
}

/** Progress for every activity, bookmarks and completion. Saved after each change as a small bounded draft. */
internal class ActivityBook {
    private val items = LinkedHashMap<String, ActivityProgress>()
    private val marks = LinkedHashSet<String>()
    var rev by mutableIntStateOf(0)
        private set
    var store: DraftStore? = null
    var onSaveFailed: () -> Unit = {}

    fun of(id: String): ActivityProgress { rev; return items.getOrPut(id) { ActivityProgress() } }
    fun peek(id: String): ActivityProgress? { rev; return items[id] }
    fun bookmarked(id: String): Boolean { rev; return id in marks }
    fun completed(id: String) = peek(id)?.completed == true
    val inProgress: String? get() { rev; return items.entries.firstOrNull { it.value.started && !it.value.completed }?.key }

    fun change(block: () -> Unit) { block(); rev++; persist() }
    fun toggleBookmark(id: String) = change { if (!marks.add(id)) marks.remove(id) }

    fun clear() { items.clear(); marks.clear(); rev++; store?.delete(ACTIVITY_DRAFT) }

    // ---- Moving through a sheet -------------------------------------------------------------

    fun begin(id: String) = change { of(id).let { if (it.stage == AStage.OVERVIEW) it.stage = AStage.PREDICT } }

    fun storePrediction(id: String, text: String, a: Activity) = change {
        val p = of(id); p.prediction = text.trim().take(300); p.stage = AStage.STEPS; p.step = p.step.coerceIn(0, a.steps.lastIndex)
    }

    /** Records the note for the current step, however short, and moves on. A blank note is allowed and stays blank. */
    fun finishStep(id: String, note: String, a: Activity) = change {
        val p = of(id)
        while (p.notes.size <= p.step) p.notes += ""
        p.notes[p.step] = note.trim().take(200)
        if (p.step >= a.steps.lastIndex) p.stage = AStage.EVIDENCE else p.step++
    }

    fun previousStep(id: String) = change {
        val p = of(id)
        if (p.step > 0) p.step-- else p.stage = AStage.PREDICT
    }

    fun storeEvidence(id: String, text: String) = change { of(id).let { it.evidence = text.trim().take(400); it.stage = AStage.REFLECT } }
    fun storeReflection(id: String, text: String) = change { of(id).let { it.reflection = text.trim().take(450); it.stage = AStage.DONE } }
    fun reopen(id: String, stage: AStage) = change { of(id).stage = stage }

    // ---- Document -----------------------------------------------------------------------------

    fun toDoc(a: Activity, origin: String): InvestigationDoc {
        val p = of(a.id)
        val rows = ArrayList<StudyRow>()
        rows += StudyRow("My prediction", 0.0, 0.0, p.prediction.ifBlank { "No prediction written." }, origin)
        a.steps.forEachIndexed { i, step ->
            rows += StudyRow("Step ${i + 1}", (i + 1).toDouble(), 0.0,
                "$step My note: ${p.notes.getOrNull(i)?.ifBlank { null } ?: "none"}", origin)
        }
        rows += StudyRow("My evidence", 0.0, 0.0, p.evidence.ifBlank { "No evidence written." }, origin)
        rows += StudyRow("Reflection question", 0.0, 0.0, a.reflection, origin)
        val doc = InvestigationDoc.fromStudy(p.savedId, "${a.title} · activity", ACTIVITY_KIND, a.id, "none",
            true, rows, p.prediction.ifBlank { null }, emptyList(), p.reflection,
            "${a.subject} · ${a.level} · ${a.mode.label} · $origin")
        return doc
    }

    // ---- Persistence ----------------------------------------------------------------------------

    private fun persist() {
        val s = store ?: return
        val json = snapshot()
        val ok = if (json.isEmpty()) { s.delete(ACTIVITY_DRAFT); true } else s.write(ACTIVITY_DRAFT, json)
        if (!ok) onSaveFailed()
    }

    fun snapshot(): String {
        if (items.values.none { it.started } && marks.isEmpty()) return ""
        return JSONObject().apply {
            put("schema", 1)
            put("marks", JSONArray(marks.toList()))
            put("items", JSONObject().also { o ->
                items.filterValues { it.started }.forEach { (id, p) ->
                    o.put(id, JSONObject().put("stage", p.stage.name).put("prediction", p.prediction).put("step", p.step)
                        .put("notes", JSONArray(p.notes)).put("evidence", p.evidence).put("reflection", p.reflection)
                        .put("saved", p.savedId ?: JSONObject.NULL))
                }
            })
        }.toString()
    }

    fun restore(known: Set<String>) {
        val json = store?.read(ACTIVITY_DRAFT) ?: return
        runCatching {
            val o = JSONObject(json)
            if (o.optInt("schema") != 1) return
            o.optJSONArray("marks")?.let { a -> repeat(a.length()) { if (a.getString(it) in known) marks += a.getString(it) } }
            val all = o.optJSONObject("items") ?: return
            all.keys().forEach { id ->
                if (id !in known) return@forEach
                val x = all.getJSONObject(id)
                val p = ActivityProgress(AStage.entries.firstOrNull { it.name == x.optString("stage") } ?: AStage.OVERVIEW)
                p.prediction = x.optString("prediction").take(300); p.step = x.optInt("step").coerceAtLeast(0)
                x.optJSONArray("notes")?.let { n -> repeat(n.length()) { p.notes += n.getString(it).take(200) } }
                p.evidence = x.optString("evidence").take(400); p.reflection = x.optString("reflection").take(450)
                p.savedId = x.optString("saved").takeIf { it.isNotBlank() && it != "null" }
                items[id] = p
            }
        }.onFailure { items.clear(); marks.clear(); store?.delete(ACTIVITY_DRAFT) }
        rev++
    }
}
