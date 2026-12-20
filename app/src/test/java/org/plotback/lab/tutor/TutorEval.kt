package org.plotback.lab.tutor

import org.plotback.lab.LabPage
import java.io.File

/** One labelled evaluation row. expected is a passage id, ABSTAIN or CLARIFY. */
data class EvalRow(val lab: String, val query: String, val expected: String) {
    val answerable get() = expected != "ABSTAIN" && expected != "CLARIFY"
}

data class EvalScore(
    val name: String, val rows: Int, val answerable: Int, val top1: Int, val unanswerable: Int,
    val falseAnswers: Int, val abstained: Int, val clarifyLabels: Int, val clarified: Int, val wrongAnswers: Int
) {
    fun line() = "$name: top-1 $top1/$answerable on answerable; false answers $falseAnswers/$unanswerable on unanswerable " +
        "(abstain or clarify labels); correct abstentions $abstained/${unanswerable - clarifyLabels}; " +
        "correct clarifications $clarified/$clarifyLabels; wrong answers on answerable $wrongAnswers/$answerable"
}

object TutorEval {
    fun corpusText() = File("src/main/assets/tutor/plotback_corpus_v1.txt").readText()
    fun corpus() = CorpusParser.parse(corpusText())
    fun rows(resource: String): List<EvalRow> =
        requireNotNull(TutorEval::class.java.getResourceAsStream("/tutor/$resource")) { "missing $resource" }
            .bufferedReader().readLines().filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line -> line.split('\t').let { EvalRow(it[0], it[1], it[2].trim()) } }

    private fun score(name: String, rows: List<EvalRow>, answer: (EvalRow) -> String): EvalScore {
        var top1 = 0; var wrong = 0; var falseAnswers = 0; var abstained = 0; var clarified = 0
        val results = rows.associateWith(answer)
        for ((row, got) in results) {
            when {
                row.answerable -> if (got == row.expected) top1++ else if (got != "ABSTAIN" && got != "CLARIFY") wrong++
                else -> {
                    if (got != "ABSTAIN" && got != "CLARIFY") falseAnswers++
                    else if (row.expected == "ABSTAIN" && got == "ABSTAIN") abstained++
                    else if (row.expected == "CLARIFY" && got == "CLARIFY") clarified++
                }
            }
        }
        val answerable = rows.count { it.answerable }
        return EvalScore(name, rows.size, answerable, top1, rows.size - answerable, falseAnswers, abstained,
            rows.count { it.expected == "CLARIFY" }, clarified, wrong)
    }

    fun outcome(retriever: Retriever, row: EvalRow): String = when (val r = retriever.retrieve(row.query, row.lab)) {
        is Retrieval.Answer -> r.passage.id
        is Retrieval.Clarify -> "CLARIFY"
        is Retrieval.Abstain -> "ABSTAIN"
    }

    fun scoreNew(retriever: Retriever, rows: List<EvalRow>) = score("new", rows) { outcome(retriever, it) }

    private val build2 = mapOf(
        LabPage.LIGHT to listOf("B2-LGT-01", "B2-LGT-02", "B2-LGT-03"),
        LabPage.TILT to listOf("B2-TLT-01", "B2-TLT-02"),
        LabPage.SIM to listOf("B2-PEN-01", "B2-PEN-02", "B2-PEN-03")
    )

    /** Build 2 literal matching answers only inside its eight notes and has no clarify path. */
    fun oldOutcome(row: EvalRow): String {
        val page = LabPage.valueOf(row.lab)
        val notes = baselineNotes(page)
        val hit = baselineRetrieve(notes, row.query) ?: return "ABSTAIN"
        val topic = when (page) {
            LabPage.EVIDENCE -> LabPage.LIGHT
            LabPage.CAMERA -> LabPage.SIM
            else -> page
        }
        return build2.getValue(topic)[notes.indexOf(hit)]
    }

    /** Shared coverage: rows an eight-note index can possibly answer, plus every unanswerable row. */
    fun shared(rows: List<EvalRow>): List<EvalRow> {
        val ids = build2.values.flatten().toSet()
        return rows.filter { !it.answerable || it.expected in ids }
    }

    fun scoreOld(rows: List<EvalRow>) = score("old", rows) { oldOutcome(it) }
}
