package org.plotback.lab

import org.plotback.lab.domain.number
import org.json.JSONArray
import org.json.JSONObject
import org.plotback.lab.domain.Decision
import org.plotback.lab.domain.EvidencePoint
import org.plotback.lab.domain.Reason
import org.plotback.lab.domain.VivaAnswer
import java.util.UUID

/**
 * One reading as it entered the investigation. Instrument captures keep the elapsed
 * timestamps of their original boot; they are stored verbatim and never regraded
 * against the current clock. [origin] records where the number came from.
 */
internal data class StoredReading(
    val name: String, val entry: Double?, val original: Double?, val warning: String?,
    val eventNs: Long, val savedNs: Long, val reused: Boolean, val origin: String
) {
    companion object {
        const val INSTRUMENT = "Instrument capture"
        const val MANUAL = "Manual timing"
        const val SIMULATION = "Simulation"
    }
}

/** A viva attempt by the student who owns the notebook. */
internal data class StoredAnswer(
    val index: Int, val entry: Double, val decision: String, val reason: String,
    val sourceOriginal: Double?, val sourceWarning: String?, val repeatLux: Double?
)

/** A pass-the-phone review by a second learner. Hidden until that learner submits. */
internal data class StoredPeer(
    val index: Int, val decision: String, val reason: String, val mindChange: String,
    val supported: Boolean
)

internal data class StoredConclusion(
    val choice: String, val reason: String?, val submitted: Boolean
)

internal data class StudyRow(
    val label: String, val x: Double, val y: Double, val detail: String, val origin: String
)

/**
 * The durable document saved for one student investigation. Serialised as a versioned
 * JSON object so later schema changes can migrate old documents without losing them.
 */
internal class InvestigationDoc private constructor(
    val id: String, var title: String, val kind: String, val experiment: String,
    val units: String, val createdMs: Long, var updatedMs: Long, val practice: Boolean,
    val readings: List<StoredReading>, val prediction: String?,
    val conclusion: StoredConclusion?, val answers: List<StoredAnswer>,
    val peer: List<StoredPeer>, val explanation: String, val rows: List<StudyRow>,
    val summaryLine: String, val graphData: String? = null
) {
    companion object {
        const val LIGHT = "Light investigation"
        const val PEER = "Peer challenge"
        const val PENDULUM = "Pendulum length study"
        const val DISSOLVE = "Dissolving study"
        private const val SCHEMA = 1

        fun newId() = UUID.randomUUID().toString()

        fun fromLight(
            id: String?, title: String, book: EvidenceBook, light: SensorNotebook,
            peerReviews: List<StoredPeer>, explanation: String
        ): InvestigationDoc {
            val now = System.currentTimeMillis()
            val source = book.source
            val marks = light.values
            return InvestigationDoc(
                id = id ?: newId(), title = title, kind = LIGHT,
                experiment = light.experiment, units = "lux",
                createdMs = now, updatedMs = now, practice = false,
                readings = book.entries.mapIndexed { index, entry ->
                    val mark = marks.getOrNull(index)
                    val capture = mark?.capture
                    StoredReading(
                        "Reading ${index + 1}", entry, source.getOrNull(index)?.original,
                        source.getOrNull(index)?.warning,
                        capture?.eventNs ?: 0, capture?.savedNs ?: 0, capture?.reused ?: false,
                        if (capture == null) StoredReading.INSTRUMENT else StoredReading.INSTRUMENT
                    )
                },
                prediction = light.prediction,
                conclusion = light.conclusion.choice?.let { choice ->
                    StoredConclusion(choice.label, light.conclusion.reason, light.conclusion.submitted)
                },
                answers = book.answers.map { answer ->
                    StoredAnswer(answer.index, answer.entry, answer.decision.name, answer.reason.name,
                        answer.source.original, answer.source.warning, answer.repeatLux)
                },
                peer = peerReviews, explanation = explanation.trim().take(600), rows = emptyList(),
                summaryLine = "${book.entries.size} readings, ${book.answers.size} viva attempt(s)"
            )
        }

        fun fromPeer(
            id: String?, title: String, peer: PeerBook, light: SensorNotebook, explanation: String
        ): InvestigationDoc {
            val doc = fromLight(id, title, peer.notebook, light, peer.stored(),
                explanation)
            return InvestigationDoc(doc.id, title, PEER, light.experiment, doc.units, doc.createdMs,
                System.currentTimeMillis(), peer.practice, doc.readings, doc.prediction, doc.conclusion,
                doc.answers, doc.peer, doc.explanation, doc.rows,
                if (peer.practice) "Practice copy · ${peer.attempts.size} review(s)" else "${peer.attempts.size} peer review(s)")
        }

        fun fromGraph(graph: SheetGraph, summary: String): InvestigationDoc {
            val now = System.currentTimeMillis()
            val readings = graph.points.mapIndexed { i, point ->
                StoredReading(graph.xName + " " + point.x.number(),
                    point.y, graph.reference[i].y, "Student checked table", 0, 0, false, graph.origin)
            }
            return InvestigationDoc(newId(), "${graph.yName} / ${graph.xName}", GRAPH_KIND,
                graph.xName, graph.yName, now, now, true, readings, null, null, emptyList(),
                emptyList(), "", emptyList(), summary, graph.encode())
        }

        fun fromStudy(
            id: String?, title: String, kind: String, experiment: String, units: String,
            practice: Boolean, rows: List<StudyRow>, prediction: String?,
            answers: List<StoredAnswer>, explanation: String, summaryLine: String
        ): InvestigationDoc {
            val now = System.currentTimeMillis()
            return InvestigationDoc(
                id = id ?: newId(), title = title, kind = kind, experiment = experiment, units = units,
                createdMs = now, updatedMs = now, practice = practice,
                readings = rows.map { StoredReading(it.label, it.y, it.y, null, 0, 0, false, it.origin) },
                prediction = prediction, conclusion = null, answers = answers, peer = emptyList(),
                explanation = explanation.trim().take(600), rows = rows, summaryLine = summaryLine
            )
        }

        /** Returns null when the stored text is not a readable investigation document. */
        fun fromJson(text: String?): InvestigationDoc? = runCatching {
            val root = JSONObject(text ?: return null)
            if (root.optInt("schema", 0) != SCHEMA) return null
            fun doubles(key: String): List<Double> {
                val array = root.optJSONArray(key) ?: return emptyList()
                return List(array.length()) { array.optDouble(it, Double.NaN) }.filter { it.isFinite() }
            }
            fun readings(): List<StoredReading> {
                val array = root.optJSONArray("readings") ?: return emptyList()
                return List(array.length()) { i ->
                    val item = array.optJSONObject(i) ?: return@readings emptyList<StoredReading>()
                    val entry = item.optDouble("entry", Double.NaN)
                    val original = item.optDouble("original", Double.NaN)
                    listOf(StoredReading(
                        item.optString("name", "Reading"), entry.takeIf { it.isFinite() },
                        original.takeIf { it.isFinite() }, item.optString("quality", "").ifBlank { null },
                        item.optLong("eventNs", 0), item.optLong("savedNs", 0),
                        item.optBoolean("reused", false), item.optString("origin", StoredReading.INSTRUMENT)
                    ))
                }.flatten()
            }
            fun answers(): List<StoredAnswer> {
                val array = root.optJSONArray("answers") ?: return emptyList()
                return List(array.length()) { i ->
                    val item = array.optJSONObject(i) ?: return@answers emptyList<StoredAnswer>()
                    val entry = item.optDouble("entry", Double.NaN)
                    val repeat = item.optDouble("repeat", Double.NaN)
                    listOf(StoredAnswer(
                        item.optInt("index", 0), entry.takeIf { it.isFinite() } ?: 0.0,
                        item.optString("decision"), item.optString("reason"),
                        item.optDouble("source", Double.NaN).takeIf { it.isFinite() },
                        item.optString("warning", "").ifBlank { null },
                        repeat.takeIf { it.isFinite() }
                    ))
                }.flatten()
            }
            fun peers(): List<StoredPeer> {
                val array = root.optJSONArray("peer") ?: return emptyList()
                return List(array.length()) { i ->
                    val item = array.optJSONObject(i) ?: return@peers emptyList<StoredPeer>()
                    listOf(StoredPeer(item.optInt("index", 0), item.optString("decision"),
                        item.optString("reason"), item.optString("mindChange"),
                        item.optBoolean("supported", false)))
                }.flatten()
            }
            fun rows(): List<StudyRow> {
                val array = root.optJSONArray("rows") ?: return emptyList()
                return List(array.length()) { i ->
                    val item = array.optJSONObject(i) ?: return@rows emptyList<StudyRow>()
                    val x = item.optDouble("x", Double.NaN)
                    val y = item.optDouble("y", Double.NaN)
                    if (!x.isFinite() || !y.isFinite()) return@rows emptyList()
                    listOf(StudyRow(item.optString("label"), x, y, item.optString("detail"),
                        item.optString("origin", StoredReading.MANUAL)))
                }.flatten()
            }
            val conclusion = root.optJSONObject("conclusion")?.let {
                StoredConclusion(it.optString("choice"), it.optString("reason").ifBlank { null },
                    it.optBoolean("submitted", false))
            }
            InvestigationDoc(
                id = root.optString("id"), title = root.optString("title"), kind = root.optString("kind"),
                experiment = root.optString("experiment"), units = root.optString("units"),
                createdMs = root.optLong("createdMs", 0), updatedMs = root.optLong("updatedMs", 0),
                practice = root.optBoolean("practice", false), readings = readings(),
                prediction = root.optString("prediction", "").ifBlank { null },
                conclusion = conclusion, answers = answers(), peer = peers(),
                explanation = root.optString("explanation", ""),
                rows = rows(), summaryLine = root.optString("summary"), graphData = root.optString("graphData").ifBlank { null }
            ).takeIf { it.id.isNotBlank() && it.readings.isNotEmpty() }
        }.getOrNull()
    }

    fun toJson(): String {
        val root = JSONObject()
        root.put("schema", SCHEMA)
        root.put("id", id)
        root.put("title", title)
        root.put("kind", kind)
        root.put("experiment", experiment)
        root.put("units", units)
        root.put("createdMs", createdMs)
        root.put("updatedMs", System.currentTimeMillis())
        root.put("practice", practice)
        root.put("prediction", prediction ?: "")
        root.put("explanation", explanation)
        root.put("summary", summaryLine)
        graphData?.let { root.put("graphData", it) }
        root.put("readings", JSONArray().apply {
            readings.forEach { item ->
                put(JSONObject().put("name", item.name)
                    .put("entry", item.entry ?: JSONObject.NULL)
                    .put("original", item.original ?: JSONObject.NULL)
                    .put("quality", item.warning ?: "")
                    .put("eventNs", item.eventNs)
                    .put("savedNs", item.savedNs)
                    .put("reused", item.reused)
                    .put("origin", item.origin))
            }
        })
        conclusion?.let {
            root.put("conclusion", JSONObject().put("choice", it.choice).put("reason", it.reason ?: "")
                .put("submitted", it.submitted))
        }
        root.put("answers", JSONArray().apply {
            answers.forEach { item ->
                put(JSONObject().put("index", item.index).put("entry", item.entry)
                    .put("decision", item.decision).put("reason", item.reason)
                    .put("source", item.sourceOriginal ?: JSONObject.NULL)
                    .put("warning", item.sourceWarning ?: "")
                    .put("repeat", item.repeatLux ?: JSONObject.NULL))
            }
        })
        root.put("peer", JSONArray().apply {
            peer.forEach { item ->
                put(JSONObject().put("index", item.index).put("decision", item.decision)
                    .put("reason", item.reason).put("mindChange", item.mindChange)
                    .put("supported", item.supported))
            }
        })
        root.put("rows", JSONArray().apply {
            rows.forEach { item ->
                put(JSONObject().put("label", item.label).put("x", item.x).put("y", item.y)
                    .put("detail", item.detail).put("origin", item.origin))
            }
        })
        return root.toString()
    }

    /** Rebuild the evidence notebook part, or null when the document is not a light notebook. */
    fun restoreBook(): EvidenceBook? {
        if (kind != LIGHT && kind != PEER) return null
        val source = readings.map { EvidencePoint(it.original, it.warning) }
        val entries = readings.map { it.entry }
        if (entries.any { it == null }) return null
        val restoredAnswers = answers.mapNotNull { answer ->
            val decision = Decision.entries.firstOrNull { it.name == answer.decision } ?: return@mapNotNull null
            val reason = Reason.entries.firstOrNull { it.name == answer.reason } ?: return@mapNotNull null
            VivaAnswer(answer.index, answer.entry,
                EvidencePoint(answer.sourceOriginal, answer.sourceWarning),
                decision, reason, answer.repeatLux)
        }
        val book = EvidenceBook.restore(EvidenceSnapshot(
            title.ifBlank { "Saved investigation" }, false, source,
            entries.map { requireNotNull(it) }, emptyList(),
            source.lastIndex.coerceAtLeast(0), EvidenceStep.GRAPH,
            restoredAnswers,
            id
        ))
        book.trail = SavedTrail(prediction, conclusion?.choice, conclusion?.reason,
            conclusion?.submitted ?: false, explanation, peer)
        return book
    }
}
