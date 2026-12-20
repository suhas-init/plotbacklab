package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.*

@Composable
fun Explorer(
    series: Series, selected: Int, view: Exploration, model: LabModel, audio: LabAudio,
    select: (Int) -> Unit, edit: (() -> Unit)? = null,
    previous: List<Int>? = null, evidenceComparison: String? = null, actions: @Composable () -> Unit = {}
) {
    val marks = series.marks
    if (marks.isEmpty()) return
    val current = marks.firstOrNull { it.id == selected } ?: marks.first()
    val index = marks.indexOf(current)
    val c = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    fun step(i: Int) {
        if (i !in marks.indices) return
        audio.stop()
        select(marks[i].id)
        if (model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    var announcement by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val pinned = GraphTools.resolvePin(series, view.pin)
    LaunchedEffect(marks.map { it.id }, view.pin) { if (view.pin != null && pinned == null) view.pin = null }
    fun say(text: String) {
        announcement = text
        if (!model.quiet) audio.read(text)
    }
    fun jump(result: Pair<Mark, String>?) {
        if (result == null) return
        audio.stop()
        select(result.first.id)
        if (model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        say(result.second)
    }
    val name = if (series.kind == Quantity.PERIOD) "${current.name} · ${current.point.x.number()} cm" else current.name
    val comparison = evidenceComparison ?: series.compare(current)
    val largeText = LocalDensity.current.fontScale > 1.35f
    val readout = remember { BringIntoViewRequester() }
    var showReadout by remember { mutableStateOf(false) }
    LaunchedEffect(showReadout) {
        if (showReadout) {
            withFrameNanos { }
            readout.bringIntoView()
            showReadout = false
        }
    }
    Column(Modifier.fillMaxWidth().labCard().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth().background(c.tertiaryContainer, controlShape).padding(12.dp)
            .bringIntoViewRequester(readout).clearAndSetSemantics {
            contentDescription = evidenceComparison?.let { "$name. ${index + 1} of ${marks.size}. $it" }
                ?: series.description(current)
            liveRegion = LiveRegionMode.Polite
        }) {
            Text("$name  ·  ${index + 1} of ${marks.size}", color = c.tertiary,
                fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp)
            ReadingValue("${series.value(current)} ${series.kind.unit}", c.tertiary)
        }
        if (view.large || view.comparison) SelectionContainer {
            Text(comparison, color = c.onSurface, fontWeight = FontWeight.Medium,
                fontSize = 17.sp, lineHeight = 25.sp)
        }
        current.capture?.warning?.let { Body(it, c.error) }
        if (!view.large && !largeText) Chart(series, current.id, if (model.reduceMotion) null else audio.cursor, view.touch && !audio.touchExploration) { i ->
            if (marks[i].id != current.id) {
                select(marks[i].id)
                if (!model.quiet) audio.playTones(listOf(series.scale.hz(marks[i].point.y)))
                if (model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
        }
    }
    PairActions("Previous point", "Next point", { step(index - 1) }, { step(index + 1) },
        index > 0, index < marks.lastIndex)
    Action(if (audio.cursor == null) "Play graph" else "Restart graph", enabled = !model.quiet, icon = Glyph.Play) {
        audio.playTones(series.frequencies, highlight = true)
    }
    PairActions("Read point", if (current.reference == null && evidenceComparison == null) "Compare readings" else "Compare with source",
        { audio.read(series.description(current)) }, {
            view.comparison = true
            if (!model.quiet) audio.read(comparison)
        }, !model.quiet)
    Toggle("Graph tools: jump, pin and compare", view.tools) { view.tools = it }
    if (view.tools) {
        Panel {
            Label("Find and compare")
            PairActions("Jump to highest", "Jump to lowest",
                { jump(GraphTools.jumpToExtreme(series, true, current.id)) },
                { jump(GraphTools.jumpToExtreme(series, false, current.id)) })
            PairActions("Jump to biggest change", "Read overview",
                { jump(GraphTools.largestChange(series)) }, { say(GraphTools.overview(series)) },
                firstEnabled = marks.size > 1)
            if (pinned == null) Action("Pin this reading as A", false) {
                view.pin = current.id
                say("Pinned ${current.name} as A at ${series.value(current)} ${series.kind.spoken}.")
            } else {
                Action("Compare this reading with A", false, enabled = pinned.id != current.id) {
                    say(GraphTools.compare(series, pinned, current))
                }
                PairActions("Jump to A", "Clear pin A", { jump(pinned to "Pinned reading A. ${series.description(pinned)}") },
                    { view.pin = null; say("Pin cleared.") })
            }
            if (announcement.isNotEmpty()) Notice(announcement)
        }
    }
    if (edit != null) Action("Edit value", false, focusKey = "edit", icon = Glyph.Edit, onClick = edit)
    actions()
    if (!view.large && largeText) Chart(series, current.id, if (model.reduceMotion) null else audio.cursor, view.touch && !audio.touchExploration) { i ->
        if (marks[i].id != current.id) select(marks[i].id)
    }
    Toggle("Large point view", view.large) {
        view.large = it
        showReadout = it
    }
    Toggle("Show all points", view.list) { view.list = it }
    if (view.list) {
        Column(Modifier.selectableGroup()) {
            marks.forEachIndexed { i, mark ->
                key(mark.id) {
                    Option(series.description(mark), current.id == mark.id) { step(i) }
                }
            }
        }
        Action("Read all points", false, !model.quiet) {
            audio.read(marks.joinToString(" ") { series.description(it) })
        }
    }
    Label("Listen and compare")
    Body("Higher tones mean larger values. Points play at equal intervals in ${series.kind.horizontal.lowercase()} order.")
    PairActions("Play point", "Show scale", {
        audio.playTones(listOf(series.scale.hz(current.point.y)))
    }, { view.scale = !view.scale }, !model.quiet)
    if (view.scale) {
        Body("${series.kind.horizontal}. Vertical scale ${series.scale.label()} ${series.kind.spoken}. " +
            "Low to high, 330 to 660 hertz.")
    }
    if (previous?.size == marks.size) {
        Action("Play previous graph", false, !model.quiet) {
            audio.playTones(previous.map { series.scale.hz(it.toDouble()) })
        }
        Body("Both versions use the same scale. Previous values in millimetres: ${previous.joinToString()}.")
    }
    Toggle("Slower tones", model.slowTones) { audio.stop(); model.slowTones = it }
    if (audio.touchExploration) {
        Body("Touch the graph is unavailable while TalkBack is on. Use Previous point, Next point and the jump actions.")
    } else {
        Toggle("Touch the graph to hear points", view.touch) { view.touch = it }
        if (view.touch) Body("Slide a finger across the graph. It snaps to the nearest point with its pitch" +
            (if (model.touchCues) " and a short tick." else "."))
    }
    Action("Rehearse sound and touch cues", false, enabled = !model.quiet) {
        scope.launch {
            audio.playTones(listOf(330.0, 495.0, 660.0))
            delay(900)
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            delay(400)
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            delay(400)
            haptic.performHapticFeedback(HapticFeedbackType.Reject)
        }
        announcement = "Rehearsal: three rising tones, then a short tick for a new point, a firmer buzz for a confirmed jump, " +
            "and a double buzz for a warning. Your phone's touch feedback setting can mute the buzzes."
    }
}

@Composable
private fun Chart(series: Series, selected: Int, playing: Int?, touch: Boolean = false, onTouch: (Int) -> Unit = {}) {
    val c = MaterialTheme.colorScheme
    val marks = series.marks
    val rain = series.kind == Quantity.RAIN
    val period = series.kind == Quantity.PERIOD
    val spaced = period || series.kind == Quantity.TIME2
    Column(Modifier.fillMaxWidth().clearAndSetSemantics {
        contentDescription = "Graph. ${series.kind.spoken} by ${series.kind.horizontal}. Use Show all points for exact values."
    }) {
        val horizontalFractions = marks.indices.map { i -> if (spaced) series.horizontal.fraction(marks[i].point.x).toFloat() else (i + .5f) / marks.size }
        val touchModifier = if (!touch) Modifier else Modifier.pointerInput(marks.size, spaced) {
            fun nearest(x: Float): Int {
                val pad = 12.dp.toPx()
                val xs = horizontalFractions.map { if (spaced) pad + (size.width - 2 * pad) * it else it * size.width }
                return xs.indices.minBy { kotlin.math.abs(xs[it] - x) }
            }
            detectDragGestures(onDragStart = { onTouch(nearest(it.x)) }) { change, _ -> onTouch(nearest(change.position.x)) }
        }.pointerInput(marks.size, spaced) {
            detectTapGestures { onTouch(horizontalFractions.indices.minBy { i ->
                kotlin.math.abs((if (spaced) 12.dp.toPx() + (size.width - 24.dp.toPx()) * horizontalFractions[i] else horizontalFractions[i] * size.width) - it.x) }) }
        }
        Canvas(Modifier.fillMaxWidth().height(124.dp).padding(vertical = 12.dp).then(touchModifier)) {
            val base = size.height * (1 - series.scale.fraction(0.0)).toFloat()
            val pad = 12.dp.toPx()
            fun position(i: Int): Offset {
                val p = marks[i].point
                val x = if (spaced) pad + (size.width - 2 * pad) * series.horizontal.fraction(p.x).toFloat()
                    else (i + .5f) * size.width / marks.size
                return Offset(x, size.height * (1 - series.scale.fraction(p.y)).toFloat())
            }
            for (row in 0..4) {
                val y = size.height * row / 4f
                drawLine(c.outline.copy(alpha = .32f), Offset(0f, y), Offset(size.width, y),
                    1.dp.toPx(), pathEffect = dashedGuide())
            }
            drawLine(c.outline, Offset(0f, base), Offset(size.width, base), 2.dp.toPx())
            if (spaced) {
                val x = pad + (size.width - 2 * pad) * series.horizontal.fraction(0.0).toFloat()
                drawLine(c.outline, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
            }
            for (i in marks.indices) {
                val p = position(i)
                if (rain || marks[i].id == selected) drawLine(
                    if (marks[i].id == selected) c.tertiary else c.primary, Offset(p.x, base), p,
                    if (rain) 10.dp.toPx() else 2.dp.toPx(), StrokeCap.Round)
                if (!rain && !period && i > 0) drawLine(c.primary, position(i - 1), p, 3.dp.toPx())
                drawCircle(c.primary, 5.dp.toPx(), p)
                drawCircle(c.surface, 2.dp.toPx(), p)
            }
            val point = position(marks.indexOfFirst { it.id == selected })
            drawCircle(c.surface, 9.dp.toPx(), point)
            drawCircle(c.tertiary, 8.dp.toPx(), point, style = Stroke(2.dp.toPx()))
            drawCircle(c.tertiary, 4.dp.toPx(), point)
            if (playing != null && playing in marks.indices) {
                // The square frames the selection ring even when both refer to the same point.
                val r = 11.dp.toPx()
                val corner = position(playing) - Offset(r, r)
                drawRect(c.onSurface, corner, Size(2 * r, 2 * r), style = Stroke(2.dp.toPx()))
            }
        }
        if (rain && LocalDensity.current.fontScale <= 1.35f) {
            Row {
                marks.forEach { mark ->
                    val cell = if (mark.id == selected) Modifier.background(c.tertiaryContainer, controlShape) else Modifier
                    Text("${mark.name.take(3)}\n${series.value(mark)}", Modifier.weight(1f).then(cell).padding(vertical = 4.dp),
                        textAlign = TextAlign.Center, fontWeight = if (mark.id == selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (mark.id == selected) c.tertiary else c.onSurface, fontSize = 16.sp, lineHeight = 22.sp)
                }
            }
        }
        val x = if (period) "Length ${series.horizontal.label()} cm" else series.kind.horizontal
        Text("$x  ·  ${series.scale.label()} ${series.kind.unit}", Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
            color = c.onSurfaceVariant, fontSize = 16.sp, lineHeight = 22.sp)
    }
}
