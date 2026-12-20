package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test

/**
 * CSV export contract: every cell quoted, user text that could be read as a
 * spreadsheet formula gets a leading apostrophe, quotes inside cells are
 * doubled, and the header carries the units and capture provenance columns.
 */
class ExportTest {
    private fun doc(answers: List<StoredAnswer> = emptyList(),
                    peer: List<StoredPeer> = emptyList(),
                    explanation: String = ""): InvestigationDoc {
        val rows = listOf(
            StudyRow("Reading 1", 1.0, 120.0, "fresh capture", StoredReading.INSTRUMENT),
            StudyRow("Reading 2", 2.0, 12.0, "Sample over five seconds old.", StoredReading.INSTRUMENT)
        )
        return InvestigationDoc.fromStudy(
            id = "csv-test", title = "Export notebook", kind = InvestigationDoc.LIGHT,
            experiment = "Light sensor", units = "lux", practice = false, rows = rows,
            prediction = "Lower", answers = answers, explanation = explanation,
            summaryLine = "2 readings"
        )
    }

    @Test fun plainCellsAreQuoted() {
        val csv = investigationCsv(doc())
        assertTrue(csv.contains("\"Reading 1\""))
        assertTrue(csv.contains("\"120.00\""))
        assertTrue(csv.contains("\"lux\""))
        assertTrue(csv.contains("\"fresh capture\""))
    }

    @Test fun formulaPrefixesAreNeutralised() {
        // User text that a spreadsheet could execute gets a leading apostrophe.
        val csv = investigationCsv(doc(explanation = "=SUM(A1:A9)"))
        assertTrue(csv.contains("'=SUM(A1:A9)"))
        // Viva reason and peer-review fields carry user text too.
        val csv3 = investigationCsv(doc(answers = listOf(
            StoredAnswer(1, 12.0, "Keep", "-2+3", 12.0, null, null))))
        assertTrue(csv3.contains("'-2+3"))
        val csv4 = investigationCsv(doc(explanation = "@risk"))
        assertTrue(csv4.contains("'@risk"))
        val csv5 = investigationCsv(doc(answers = listOf(
            StoredAnswer(2, 12.0, "Keep", "+cmd|/C calc", 12.0, null, null))))
        assertTrue(csv5.contains("'+cmd|/C calc"))
        val csv6 = investigationCsv(doc(answers = listOf(
            StoredAnswer(1, 12.0, "Keep", "\ttab starts this one", 12.0, null, null))))
        assertTrue(csv6.contains("'\ttab starts this one"))
    }

    @Test fun quotesInsideCellsAreDoubled() {
        val csv = investigationCsv(doc(explanation = "he said \"shade\""))
        assertTrue(csv.contains("\"\"shade\"\""))
    }

    @Test fun headerCarriesProvenanceColumns() {
        val csv = investigationCsv(doc())
        assertTrue(csv.contains("Origin"))
        assertTrue(csv.contains("Quality at capture"))
        assertTrue(csv.contains("Units"))
        assertTrue(csv.contains("PlotBack investigation export"))
    }

    @Test fun everyLineHasTheSameCellCount() {
        val csv = investigationCsv(doc())
        val lines = csv.trim().split("\r\n")
        assertTrue(lines.size > 5)
        // Each table row has a fixed cell count; the study-row table uses 6
        // (Label, Label, X, Y, Detail, Origin). Quoted cells are separated by
        // "," so splitting on '","' counts cells minus one.
        fun cells(line: String): Int = line.split("\",\"").size
        fun assertRow(startsWith: String, expected: Int) {
            lines.filter { it.startsWith(startsWith) }.forEach { line ->
                assertEquals("line $line", expected, cells(line))
            }
        }
        assertRow("\"Study row\"", 6)
        // Readings-table rows: "Reading 1","120.00",... -> 8 cells.
        assertRow("\"Reading 1\",\"120.00\"", 8)
        assertRow("\"Reading 2\",\"12.00\"", 8)
        // Study-row duplicates: "Reading 1","Reading 1",... -> 6 cells.
        assertRow("\"Reading 1\",\"Reading 1\"", 6)
        // Metadata lines are 2 cells (name, value).
        assertRow("\"Title\"", 2)
        assertRow("\"Kind\"", 2)
    }

    @Test fun practiceCopiesAreLabelled() {
        val rows = listOf(StudyRow("Trial 1", 1.0, 34.0, "Endpoint observed by partner", StoredReading.MANUAL))
        val practiceDoc = InvestigationDoc.fromStudy(
            id = "p", title = "Practice", kind = InvestigationDoc.DISSOLVE,
            experiment = "Dissolving", units = "s", practice = true, rows = rows,
            prediction = null, answers = emptyList(), explanation = "", summaryLine = "1 trial"
        )
        val csv = investigationCsv(practiceDoc)
        assertTrue(csv.contains("\"yes\""))
    }
}
