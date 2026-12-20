package org.plotback.lab

import org.plotback.lab.domain.measured
import org.plotback.lab.domain.number

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * CSV export for teacher review. Every cell is quoted; user-entered text that could be
 * read as a spreadsheet formula (=, +, -, @, tab, carriage return) is prefixed with an
 * apostrophe so spreadsheet apps show it as text. Units, origin, capture quality,
 * attempts and corrections are preserved. Elapsed timestamps stay as recorded at
 * capture and are labelled as their original boot clock.
 */
internal fun investigationCsv(doc: InvestigationDoc): String {
    val sb = StringBuilder()
    fun cell(text: String): String {
        val guarded = if (text.isNotEmpty() && text[0] in "=+-@\t\r") "'$text" else text
        return "\"" + guarded.replace("\"", "\"\"") + "\""
    }
    fun line(vararg cells: String) {
        sb.append(cells.joinToString(",") { cell(it) }).append("\r\n")
    }
    line("PlotBack investigation export")
    line("Title", doc.title)
    line("Kind", doc.kind)
    line("Experiment", doc.experiment)
    line("Units", doc.units)
    line("Practice copy", if (doc.practice) "yes" else "no")
    line()
    doc.graphData?.let(SheetGraph::decode)?.let { graph ->
        line("Original line", "Corrected line")
        graph.source.forEachIndexed { i, row -> line(row, graph.corrected.getOrNull(i).orEmpty()) }
        line(graph.xName, graph.yName, "Confirmed X", "Confirmed Y")
        graph.points.forEachIndexed { i, p ->
            val ref = graph.reference[i]
            line(p.x.number(), p.y?.number() ?: "missing", ref.x.number(), ref.y?.number() ?: "missing")
        }
        return sb.toString()
    }
    line("Record", "Value", "Units", "Origin", "Quality at capture",
        "Elapsed ns at capture", "Saved ns at capture", "Reused sensor event")
    doc.readings.forEach { item ->
        line(item.name, item.entry?.measured() ?: "missing", doc.units, item.origin,
            item.warning ?: "fresh capture", item.eventNs.toString(), item.savedNs.toString(),
            if (item.reused) "yes" else "no")
    }
    if (doc.rows.isNotEmpty()) {
        line()
        line("Study row", "Label", "X", "Y", "Detail", "Origin")
        doc.rows.forEach { item ->
            line(item.label, item.label, item.x.number(), item.y.measured(), item.detail, item.origin)
        }
    }
    doc.prediction?.let { line("Prediction recorded", it) }
    doc.conclusion?.let {
        line("Conclusion", it.choice, it.reason ?: "", if (it.submitted) "submitted" else "not submitted")
    }
    if (doc.answers.isNotEmpty()) {
        line()
        line("Attempt", "Inspected record", "Entry", "Decision", "Reason",
            "Source value", "Source quality", "Controlled repeat")
        doc.answers.forEach { item ->
            line("Viva attempt", (item.index + 1).toString(), item.entry.measured(), item.decision,
                item.reason, item.sourceOriginal?.measured() ?: "missing",
                item.sourceWarning ?: "fresh capture", item.repeatLux?.measured() ?: "")
        }
    }
    if (doc.peer.isNotEmpty()) {
        line()
        line("Peer review", "Inspected reading", "Decision", "Reason",
            "What would change their mind", "Supported by evidence")
        doc.peer.forEach { item ->
            line("Learner B", (item.index + 1).toString(), item.decision, item.reason,
                item.mindChange, if (item.supported) "yes" else "no")
        }
    }
    if (doc.explanation.isNotEmpty()) line("Student explanation", doc.explanation)
    return sb.toString()
}

internal fun exportName(doc: InvestigationDoc): String {
    val clean = (doc.kind + " " + doc.title)
        .map { if (it.isLetterOrDigit() || it.isWhitespace()) it else '-' }
        .joinToString("").split(Regex("\\s+")).filter { it.isNotBlank() }
        .joinToString("-").take(60)
    return "PlotBack-$clean.csv"
}

/** User-initiated export through the Android document picker. No storage permission needed. */
@Composable
internal fun ExportAction(doc: InvestigationDoc, onDone: (Boolean) -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        var written = false
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(investigationCsv(doc).toByteArray())
                written = true
            }
        }
        onDone(written)
    }
    Action("Export as CSV") { launcher.launch(exportName(doc)) }
}
