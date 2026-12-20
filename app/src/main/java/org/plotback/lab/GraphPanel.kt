package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import org.plotback.lab.domain.number

@Composable
internal fun ChooseTable(model: LabModel, audio: LabAudio) {
    val s = model.sheet
    val revision = s.rev
    val candidates = remember(revision) { tables(s.corrected) }
    var selected by remember(revision) { mutableIntStateOf(-1) }
    Body(tr("For a graph, use a header like Time(s), Height(cm), then one row per line. Use a dot for decimals and ? for missing Y.",
        "ग्राफ़ के लिए समय(s), ऊँचाई(cm) जैसे शीर्षक दें। हर पंक्ति अलग रखें। दशमलव के लिए बिंदु और लापता Y के लिए ? लिखें।"))
    candidates.forEachIndexed { i, t ->
        Action(tr("Table at line ", "तालिका पंक्ति ") + (t.start+1) + " · " + t.headings.joinToString(), false) { selected = i }
    }
    val table = candidates.getOrNull(selected) ?: return
    var x by remember(table) { mutableIntStateOf(0) }
    var y by remember(table) { mutableIntStateOf(1) }
    Panel {
        Label(tr("Independent variable", "स्वतंत्र चर"))
        table.headings.forEachIndexed { i, name -> Option("X · $name", i == x) { x = i } }
        Label(tr("Dependent variable", "आश्रित चर"))
        table.headings.forEachIndexed { i, name -> Option("Y · $name", i == y) { y = i } }
        val points = table.select(x, y)
        if (points == null) {
            Notice(tr("Choose different columns. Check row widths, units and digits. Supply at least two rows and one known Y.",
                "अलग स्तंभ चुनें। पंक्ति, इकाइयाँ और अंक जाँचें। दो पंक्तियाँ और एक ज्ञात Y ज़रूरी हैं।"), true)
        } else {
            val graph = SheetGraph(s.original.toList(), s.corrected.toList(), s.origin.label,
                table.headings[x], table.headings[y], points)
            val summary = points.indices.joinToString(". ") { graph.describe(it) }
            Body(summary)
            Notice(tr("Check each decimal and unit against the source. OCR can drop a dot.",
                "स्रोत से दशमलव और इकाइयाँ मिलाएँ। स्कैन में बिंदु छूट सकता है।"))
            Action(tr("Speak table", "तालिका पढ़ें"), false) { audio.read(summary) }
            Action(tr("I checked X and Y. Draw graph", "X और Y जाँचे। ग्राफ़ बनाएँ")) {
                audio.stop()
                model.graph = graph
            }
        }
    }
}

@Composable
internal fun GraphPanel(model: LabModel, audio: LabAudio, graph: SheetGraph) {
    val points = graph.points
    val cue = LocalCue.current
    var index by remember { mutableIntStateOf(0) }
    var pin by remember { mutableStateOf<Int?>(null) }
    var edit by remember { mutableStateOf(false) }
    var undo by remember { mutableStateOf<SheetGraph?>(null) }
    var notice by remember { mutableStateOf("") }
    val ys = points.mapNotNull { it.y }
    val low = ys.min()
    val high = ys.max()
    fun say(text: String) {
        notice = text
        if (!audio.quiet) audio.read(text)
    }
    fun step(i: Int) {
        index = i
        cue(if (i == 0 || i == points.lastIndex) Cue.END else Cue.SELECT)
        say(graph.describe(i))
    }
    val overview = tr("${points.size} points. Y from ${low.number()} to ${high.number()}. Missing: ${points.size - ys.size}.",
        "${points.size} बिंदु। Y ${low.number()} से ${high.number()} तक। अनुपलब्ध ${points.size - ys.size}।")
    Display("${graph.yName} / ${graph.xName}")
    Body(overview)
    if (notice.isNotEmpty()) Notice(notice)
    Toggle(tr("Join in row order", "पंक्ति क्रम में जोड़ें"), graph.line) { model.graph = graph.copy(line = it) }
    Plot(graph, index)
    ReadingValue(graph.describe(index))
    PairActions(tr("Previous point", "पिछला बिंदु"), tr("Next point", "अगला बिंदु"),
        { step(index-1) }, { step(index+1) }, index > 0, index < points.lastIndex)
    Action(tr("Read graph", "ग्राफ़ पढ़ें")) { say(overview + " " + points.indices.joinToString(". ") { graph.describe(it) }) }
    Action(tr("Play graph", "ग्राफ़ बजाएँ"), false, !audio.quiet && ys.size == points.size) {
        audio.playTones(ys.map { if (low == high) 440.0 else 330 + 330 * (it - low) / (high - low) })
    }
    if (ys.size != points.size) Body(tr("Tones unavailable across gaps. Use Read graph.", "अंतराल होने पर स्वर बंद हैं। ग्राफ़ पढ़ें।"))
    fun jump(max: Boolean) {
        val ties = graph.extremes(max)
        index = ties.first()
        say(ties.joinToString(". ") { graph.describe(it) })
    }
    PairActions(tr("Highest point", "सबसे ऊँचा बिंदु"), tr("Lowest point", "सबसे नीचा बिंदु"), { jump(true) }, { jump(false) })
    PairActions(tr("Pin point", "बिंदु पिन करें"), tr("Compare points", "बिंदु मिलाएँ"), {
        pin = index
        say(tr("Pinned ", "पिन किया ") + graph.describe(index))
    }, {
        val a = requireNotNull(pin)
        val first = points[a].y
        val second = points[index].y
        val delta = if (first == null || second == null) "" else " ΔY = " + (second.toBigDecimal() - first.toBigDecimal()).toPlainString()
        say(graph.describe(a) + ". " + graph.describe(index) + delta)
    }, secondEnabled = pin != null && pin != index)
    Toggle(tr("Edit coordinates", "निर्देशांक बदलें"), edit) { edit = it }
    if (edit) {
        val x = remember(index, points) { Draft().apply { reset(points[index].x.number()) } }
        val y = remember(index, points) { Draft().apply { reset(points[index].y?.number().orEmpty()) } }
        NumericEntry(x, graph.xName, false, "")
        NumericEntry(y, graph.yName, false, "")
        val a = coordinate(x.text)
        val b = coordinate(y.text)
        Action(tr("Apply coordinates", "निर्देशांक लगाएँ"), enabled = a != null && b != null) {
            undo = graph
            model.graph = graph.copy(points = points.toMutableList().apply { set(index, SheetPoint(requireNotNull(a), b)) })
            edit = false
            notice = ""
        }
    }
    if (undo != null) Action(tr("Undo point edit", "बिंदु का बदलाव हटाएँ"), false) {
        model.graph = undo
        undo = null
        notice = ""
    }
    Action(tr("Compare with confirmed table", "पुष्ट तालिका से मिलाएँ"), false) {
        val changes = points.indices.filter { graph.reference[it] != points[it] }
        say(if (changes.isEmpty()) tr("All coordinates match.", "सभी निर्देशांक समान हैं।")
            else changes.joinToString(". ") { graph.describe(it) + tr(". Source ", "। स्रोत ") + graph.copy(points = graph.reference).describe(it) })
    }
    var source by remember { mutableStateOf(false) }
    Toggle(tr("Original and corrected lines", "मूल और सुधारी पंक्तियाँ"), source) { source = it }
    if (source) graph.source.forEachIndexed { i, row -> Body("$row → ${graph.corrected.getOrNull(i).orEmpty()}") }
    val doc = remember(graph) { InvestigationDoc.fromGraph(graph, overview) }
    Action(tr("Save graph copy", "ग्राफ़ की प्रति सहेजें")) {
        if (model.persistStudy(doc)) {
            cue(Cue.DONE)
            say(tr("Graph saved on this phone.", "ग्राफ़ इस फ़ोन पर सहेजा गया।"))
        } else say(model.storeNotice)
    }
    ExportAction(doc) { notice = if (it) tr("Exported", "निर्यात हो गया") else tr("Export cancelled or failed", "निर्यात नहीं हुआ") }
    Action(tr("Close graph", "ग्राफ़ बंद करें"), false) { model.back() }
}

@Composable
private fun Plot(graph: SheetGraph, selected: Int) {
    val colors = MaterialTheme.colorScheme
    val xs = graph.points.map { it.x }
    val ys = graph.points.mapNotNull { it.y }
    val left = xs.min()
    val bottom = ys.min()
    val dx = xs.max() - left
    val dy = ys.max() - bottom
    Body("X  ${left.number()} … ${xs.max().number()}     Y  ${bottom.number()} … ${ys.max().number()}")
    Canvas(Modifier.fillMaxWidth().height(190.dp)) {
        val pad = 14.dp.toPx()
        val h = size.height - 2 * pad
        val w = size.width - 2 * pad
        drawLine(colors.outline, Offset(pad,pad), Offset(pad,h+pad), 2f)
        drawLine(colors.outline, Offset(pad,h+pad), Offset(w+pad,h+pad), 2f)
        var last: Offset? = null
        graph.points.forEachIndexed { i, p ->
            val at = p.y?.let {
                Offset(pad + w * (if (dx == 0.0) .5f else ((p.x-left)/dx).toFloat()),
                    pad + h * (if (dy == 0.0) .5f else (1 - (it-bottom)/dy).toFloat()))
            }
            if (at != null) {
                if (graph.line) last?.let { drawLine(colors.primary, it, at, 2.dp.toPx()) }
                drawCircle(if (i == selected) colors.tertiary else colors.primary, if (i == selected) 9.dp.toPx() else 5.dp.toPx(), at)
            }
            last = at
        }
    }
}

/** Build a real table using only focusable controls, without providing sample observations. */
@Composable
internal fun TableBuilder(model: LabModel) {
    var expanded by remember { mutableStateOf(false) }
    Toggle(tr("Build a table without typing", "बिना टाइप किए तालिका बनाएँ"), expanded) { expanded = it }
    val headings = listOf(tr("Time(s)", "समय(s)"), tr("Length(cm)", "लंबाई(cm)"),
        tr("Height(cm)", "ऊँचाई(cm)"), tr("Angle(°)", "कोण(°)"), tr("Light(lx)", "प्रकाश(lx)"))
    var x by remember { mutableIntStateOf(0) }
    var y by remember { mutableIntStateOf(1) }
    val rows = remember { mutableStateListOf<String>() }
    val first = remember { Draft().apply { buttons = true } }
    val second = remember { Draft().apply { buttons = true } }
    if (!expanded) return
    Panel {
        if (rows.isEmpty()) {
            Label(tr("Choose X and Y with units", "इकाई सहित X और Y चुनें"))
            for (i in headings.indices) Option("X · " + headings[i], x == i) { x = i }
            for (i in headings.indices) Option("Y · " + headings[i], y == i) { y = i }
        }
        val header = headings[x] + "," + headings[y]
        Body(header)
        if (x == y) {
            Notice(tr("Choose two different quantities.", "अलग राशियाँ चुनें।"), true)
            return@Panel
        }
        rows.forEachIndexed { i, row -> Body("${i+1}. $row") }
        val a = coordinate(first.text)
        val b = coordinate(second.text)
        NumericEntry(first, "X · " + headings[x], false, "")
        NumericEntry(second, "Y · " + headings[y], false, "")
        Action(tr("Add observation", "अवलोकन जोड़ें"), enabled = a != null && b != null && rows.size < SHEET_MAX_LINES-1) {
            rows += requireNotNull(a).number() + "," + requireNotNull(b).number()
            first.text = ""
            second.text = ""
        }
        Action(tr("Undo last row", "पिछली पंक्ति हटाएँ"), false, rows.isNotEmpty()) { rows.removeAt(rows.lastIndex) }
        Action(tr("Review my table", "मेरी तालिका जाँचें"), enabled = rows.size >= 2) {
            model.sheet.load(listOf(header) + rows, SheetOrigin.TYPED)
        }
    }
}
