package org.plotback.lab.science

import org.plotback.lab.*
import org.plotback.lab.domain.Decision
import java.io.StringWriter
import java.util.Properties
import java.util.UUID

internal enum class Step {
    ACCESS, PLAN, OBSERVE, FIRST, REVEAL, REPEAT, COMPARE, REFLECT, TRANSFER, REVIEW
}

internal enum class Source { PRACTICE, MANUAL, SAVED, SIMULATION }

internal fun Decision.word() = when (this) {
    Decision.KEEP -> bi("Keep","रखें")
    Decision.CORRECT -> bi("Correct","सुधारें")
    Decision.REPEAT -> bi("Repeat","दोहराएँ")
}

internal data class Journal(
    val id: String = UUID.randomUUID().toString(),
    val model: Model = Model.PERIOD,
    val source: Source = Source.MANUAL,
    val stage: Step = Step.ACCESS,
    val fields: Map<String,String> = emptyMap()
) {
    operator fun get(key: String) = fields[key].orEmpty()
    fun edit(key: String, text: String) = copy(fields = fields + (key to text))
    val practice get() = source == Source.PRACTICE
    val sourceLabel get() = when(source) {
        Source.PRACTICE -> bi("Practice examples only","केवल अभ्यास उदाहरण")
        Source.SIMULATION -> bi("Saved simulation","सहेजा अनुकरण")
        Source.SAVED -> bi("Saved observations","सहेजे अवलोकन")
        Source.MANUAL -> bi("Student measurements","विद्यार्थी के माप")
    }
    private val caseIndex get() = this["case"].toIntOrNull() ?: when (model) {
        Model.PERIOD, Model.SQUARED -> 4
        Model.TIME, Model.FREQUENCY -> 2
        Model.SPEED, Model.RAMP -> 5
        Model.PROPORTION -> 1
        Model.LIGHT -> 0
    }
    val puzzle get() = puzzles(id.hashCode())[caseIndex]
    val suggestion get() = when (caseIndex) {
        0 -> bi("Keep it. The digits match.","रखें। अंक मिलते हैं।")
        1 -> bi("Correct the copy using the source.","स्रोत देखकर प्रति सुधारें।")
        2 -> bi("The third period is high. Change it to the average of the first two.","तीसरा काल अधिक है। इसे पहले दो के औसत से बदलें।")
        3 -> bi("Both drops have the same percentage.","दोनों गिरावट का प्रतिशत समान है।")
        4 -> bi("Repeat with the same release angle.","एक ही कोण से छोड़कर दोहराएँ।")
        5 -> bi("Round before calculating the mean.","औसत से पहले पूर्णांक लें।")
        else -> bi("Replace the unusual period with the first reading.","असामान्य काल को पहले माप से बदलें।")
    }
    // Only the count-case reveal invalidates A3. Keep the original in the report and
    // the gap in the graph, regardless of whether the learner agreed with the clue.
    val lostCount get() = practice && this["case"] == "2" && stage >= Step.REPEAT
    val a get() = sample(this["a"], model)?.mapIndexed { i, entry ->
        if (lostCount && i == 2) entry.copy(quality = "count") else entry
    }
    val b get() = sample(this["b"], model)
    val step get() = this["step"].reading()
    val theory get() = this["to"].reading()?.let { model.theory(it, this["k"].reading()) }
    val ready get() = listOf("from", "to").all { key -> this[key].reading()?.let(model::valid) == true } &&
        (model == Model.LIGHT || theory != null) && this["prediction"].isNotBlank() &&
        (this["step"].isBlank() || (step ?: 0.0) > 0)
    fun decision(key: String) = Decision.entries.find { it.name == this[key] }
    val supported get() = decision("initial") == puzzle.initial && decision("revised") in puzzle.revised
    val fair get() = this["fair"] == "yes" && this["controls"].isNotBlank()
    val theoryText get() = listOfNotNull(model.law, theory?.let {
        bi("Theory","सिद्धांत") + " ≈ ${it.show()} ${model.unit}"
    }).joinToString(" ")
    val predictionText get() = this["prediction"] + if (this["prediction"].reading() == null) "" else " " + model.unit
    fun summary(): String {
        val first = Uncertainty.analyze(a.orEmpty(), step)
        val next = Uncertainty.analyze(b.orEmpty(), step)
        return buildList {
            if (lostCount) add(bi("Run A3 is preserved but excluded from calculations. Its swing count is unknown.",
                "ए का तीसरा माप सुरक्षित है। गिनती अज्ञात होने से उसे गणना में नहीं लिया।"))
            add("A. " + Uncertainty.explain(first, model.unit))
            add("B. " + Uncertainty.explain(next, model.unit))
            if (!fair) add(bi("Controls missing or changed. Repeat before drawing conclusions.", "नियंत्रण अधूरे या बदले। निष्कर्ष से पहले दोहराएँ।"))
            if (first.mean != null && next.mean != null) {
                add(bi("Comparing means. Association alone cannot show cause.", "औसतों की तुलना। केवल संबंध से कारण सिद्ध नहीं होता।"))
                add(Uncertainty.compare(next.mean, first.mean, model.unit))
            }
            if (next.mean != null) {
                theory?.let {
                    add(bi("B versus theory.", "सिद्धांत से बी की तुलना।"))
                    add(Uncertainty.compare(next.mean, it, model.unit))
                }
                this@Journal["prediction"].reading()?.let {
                    add(bi("B versus prediction.", "पूर्वानुमान से बी की तुलना।"))
                    add(Uncertainty.compare(next.mean, it, model.unit))
                }
            }
        }.joinToString(" ")
    }
    fun appendRepeat(text: String): Journal? {
        if (stage != Step.COMPARE || practice || text.contains(',') || sample(text,model) == null) return null
        val next = edit("b", this["b"] + "," + text.trim())
        return next.takeIf { it.b != null }
    }

    fun encode(): String {
        val writer = StringWriter()
        Properties().apply {
            putAll(fields)
            setProperty("_v","1")
            setProperty("_id",id)
            setProperty("_model",model.name)
            setProperty("_source",source.name)
            setProperty("_stage",stage.name)
            store(writer, null)
        }
        return writer.toString()
    }
    companion object {
        fun decode(raw: String): Journal? = runCatching {
            val p = Properties().apply { load(raw.reader()) }
            require(p.getProperty("_v") == "1")
            if (p.containsKey("case")) require(p.getProperty("case").toInt() in puzzles().indices)
            Journal(UUID.fromString(p.getProperty("_id")).toString(), Model.valueOf(p.getProperty("_model")),
                Source.valueOf(p.getProperty("_source")), Step.valueOf(p.getProperty("_stage")),
                p.stringPropertyNames().filterNot { it.startsWith("_") }.associateWith { p.getProperty(it) })
        }.getOrNull()

        fun example(index: Int) = Journal(source = Source.PRACTICE, fields = mapOf(
            "from" to "0.5", "to" to "1", "a" to "1.42,1.45,1.91", "b" to "2.00,2.03,2.01",
            "case" to index.toString(), "controls" to bi("Same bob and small release angle", "वही गोलक और छोटा कोण")
        ))
    }
}

// Import only measurement data. Do not copy notebook titles, answers, peer data or free text.
internal fun snapshots(doc: InvestigationDoc): List<Journal> = when {
    doc.kind == InvestigationDoc.PENDULUM && doc.units == "seconds" ->
        doc.rows.groupBy { it.x to it.origin }.mapNotNull { (key, rows) ->
            if (key.second !in setOf(StoredReading.MANUAL, StoredReading.SIMULATION) ||
                !Model.PERIOD.valid(key.first) || rows.size > 20) return@mapNotNull null
            Journal(source = if (key.second == StoredReading.SIMULATION) Source.SIMULATION else Source.SAVED,
                fields = mapOf("from" to key.first.toString(), "a" to rows.joinToString(",") { it.y.toString() }))
        }
    doc.kind == InvestigationDoc.LIGHT && doc.units == "lux" -> doc.readings.map {
        val flag = if (it.warning != null || it.reused) "!" else ""
        Journal(model = Model.LIGHT, source = Source.SAVED, fields = mapOf(
            "a" to (it.original?.let { v -> flag + v } ?: "?"), "copy" to (it.entry?.toString() ?: "?")))
    }
    else -> emptyList()
}

internal data class Section(val title: String, val content: String) {
    override fun toString() = "$title\n$content"
}

internal fun Journal.sections(): List<Section> = buildList {
    fun item(enTitle: String, hi: String, text: String) {
        if (text.isNotBlank()) add(Section(bi(enTitle,hi), text))
    }
    item("Objective", "उद्देश्य", model.nameText + " · " + get("objective"))
    item("Apparatus and controls", "साधन और नियंत्रण", get("controls") + " " + model.fixed + " " + get("k"))
    item("Prediction", "पूर्वानुमान", "${get("from")} → ${get("to")} ${model.input}. $predictionText")
    item("Original A", "मूल ए", "$sourceLabel · ${get("a")} ${model.unit}")
    item("Original notebook copy", "मूल कॉपी", get("copy"))
    item("Value to inspect", "जाँचने का मान", get("inspect"))
    item("Practice evidence", "अभ्यास प्रमाण", puzzle.claim)
    item("First decision", "पहला निर्णय", decision("initial")?.word().orEmpty())
    item("Rule-based suggestion", "नियम आधारित सुझाव", suggestion.takeIf { get("shownRule") == "1" }.orEmpty())
    item("New evidence", "नया प्रमाण", puzzle.extra)
    item("Revised decision", "नया निर्णय", decision("revised")?.word().orEmpty() + " · " + get("why"))
    item("Revised practice copy","सुधारी अभ्यास प्रति",get("revision"))
    item("Correction and reason", "सुधार और कारण", get("correction"))
    item("What if", "क्या होगा", theoryText)
    item("Required evidence", "आवश्यक प्रमाण", get("required"))
    item("Fair test", "निष्पक्ष परीक्षण", get("risk") + " " + if (fair) bi("Controls held","नियंत्रण समान") else bi("Check controls","नियंत्रण जाँचें"))
    item("Repeat B", "दोहराव बी", (if (practice) sourceLabel else bi("Student measurements","विद्यार्थी के माप")) + " · " + get("b") + " " + model.unit)
    item("Comparison", "तुलना", summary())
    item("Conclusion", "निष्कर्ष", get("verdict") + " · " + get("conclusion"))
    item("Viva", "मौखिक व्याख्या", get("viva"))
    item("Uncertainty", "अनिश्चितता", get("uncertain"))
    item("Next experiment", "अगला प्रयोग", get("next"))
    item("Transfer", "नया सवाल", puzzle.transfer + " · " + decision("transfer")?.word().orEmpty())
}

internal fun List<Section>.export(selected: Set<Int>) =
    filterIndexed { index, _ -> index in selected }.joinToString("\n\n")
