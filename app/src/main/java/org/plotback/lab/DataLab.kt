package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.*

private const val question = "Which month had the most rain?"
private fun row(i: Int, value: Int) = "${rainfall[i].month}, $value millimetres."
private fun point(i: Int, value: Int) = "Point ${i + 1} of 3. " + row(i, value)
private fun table() = rainfall.mapIndexed { i, item -> row(i, item.mm) }.joinToString(" ")

fun RainLesson.instructions() = when (stage) {
    RainStage.TABLE -> "Geography. Fictional monthly rainfall. " + table() + " Plot one point for each month."
    RainStage.PLOT -> "Table row ${selected + 1}. " + row(selected, rainfall[selected].mm) +
        (points.getOrNull(selected)?.let { " Your entry. " + point(selected, it) } ?: " Enter the rainfall in millimetres.")
    RainStage.QUESTION -> question + " Your points. " + points.mapIndexed(::point).joinToString(" ")
    RainStage.LOCKED -> "You locked ${rainfall[requireNotNull(choice)].month}. Reveal the solution when ready."
    RainStage.RESULT -> "You chose ${rainfall[requireNotNull(choice)].month}. " + solution()
}

@Composable
fun DataLab(model: LabModel, audio: Feedback) {
    val lesson = model.rain
    var clearing by rememberSaveable { mutableStateOf(false) }
    fun update(next: RainLesson) {
        audio.stop()
        model.rain = next
    }
    when (lesson.stage) {
        RainStage.TABLE -> {
            Display("Monsoon diary")
            Body("A fictional town recorded three months of rain. Plot each month, then use your graph to answer a question.")
            Panel {
                Label("RAINFALL   /   MILLIMETRES", Lilac)
                rainfall.forEachIndexed { i, item ->
                    Row(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = row(i, item.mm) }) {
                        Text(item.month, Modifier.weight(1f), fontSize = 20.sp)
                        Text("${item.mm} mm", fontSize = 20.sp, color = Mint)
                    }
                }
                Action("Read table", false) { audio.read(table()) }
            }
            Action("Start plotting") { update(lesson.copy(stage = RainStage.PLOT)) }
            Body("No camera needed. Your work stays in this session.")
        }
        RainStage.PLOT -> RainEditor(lesson, audio, ::update)
        RainStage.QUESTION -> {
            Display(question)
            RainGraph(lesson, audio)
            Label("CHOOSE A MONTH")
            rainfall.forEachIndexed { i, item ->
                Option(item.month, lesson.choice == i) { update(lesson.copy(choice = i)) }
            }
            Action("Lock answer", enabled = lesson.choice != null) { update(lesson.lock()) }
            Action("Review or edit points", false) { update(lesson.copy(stage = RainStage.PLOT, choice = null)) }
        }
        RainStage.LOCKED -> {
            Display("Answer locked")
            Body(lesson.instructions())
            Action("Reveal solution") { update(lesson.reveal()) }
        }
        RainStage.RESULT -> {
            Display("Check your answer")
            Panel {
                Label("YOUR CHOICE")
                Display(rainfall[requireNotNull(lesson.choice)].month)
                Label("WORKED SOLUTION", Gold)
                Body(lesson.solution())
                Action("Read solution", false) { audio.read(lesson.instructions()) }
            }
            Label("CHECK EACH POINT")
            rainfall.forEachIndexed { i, item ->
                Body("${item.month}. Table ${item.mm} mm. Your point ${lesson.points[i]} mm.")
            }
            RainGraph(lesson, audio)
            Action("Try again") { update(lesson.copy(stage = RainStage.PLOT, choice = null)) }
        }
    }
    if (lesson.stage != RainStage.TABLE) {
        Action("Clear lesson", false) { clearing = true }
    }
    if (clearing) {
        AlertDialog(onDismissRequest = { clearing = false },
            title = { Text("Clear rainfall points and answer?") },
            confirmButton = { TextButton({ clearing = false; update(RainLesson()) }) { Text("Clear") } },
            dismissButton = { TextButton({ clearing = false }) { Text("Keep work") } })
    }
}

@Composable
private fun RainEditor(lesson: RainLesson, audio: Feedback, update: (RainLesson) -> Unit) {
    val i = lesson.selected
    val item = rainfall[i]
    val saved = lesson.points.getOrNull(i)
    val focus = LocalFocusManager.current
    var draft by rememberSaveable(i, saved) { mutableStateOf(saved?.toString().orEmpty()) }
    val number = coordinate(draft)?.takeIf { it in 0.0..9999.0 && it % 1 == 0.0 }?.toInt()
    val dirty = if (draft.isEmpty()) saved != null else number == null || number != saved
    Display("Plot ${item.month}")
    Panel {
        Label("TABLE ROW   ${i + 1} / 3", Lilac)
        Text("${item.month}   ·   ${item.mm} mm", fontSize = 24.sp)
        Action("Read table", false) { audio.read(table()) }
    }
    Body("X is ${item.month}. Enter your Y value in whole millimetres.")
    CoordinateField("Rainfall (mm)", draft, "Enter a whole number from 0 to 9999.", number == null) { draft = it }
    Action(if (saved == null) "Save point" else "Save changes", enabled = dirty && number != null) {
        focus.clearFocus()
        update(lesson.save(requireNotNull(number)))
    }
    if (dirty) Action("Discard changes", false) { draft = saved?.toString().orEmpty() }
    if (saved != null && !dirty) {
        Text("Saved. " + point(i, saved), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Mint)
        if (lesson.points.size < rainfall.size) {
            Action("Plot ${rainfall[lesson.points.size].month}") { update(lesson.copy(selected = lesson.points.size)) }
        } else {
            Action("Answer question") { update(lesson.copy(stage = RainStage.QUESTION)) }
        }
    }
    if (lesson.points.isNotEmpty()) {
        Action("Undo last save", false, !dirty) { update(lesson.undo()) }
        RainGraph(lesson, audio, if (dirty) null else { index -> update(lesson.copy(selected = index)) })
    }
}

@Composable
private fun RainGraph(lesson: RainLesson, audio: Feedback, select: ((Int) -> Unit)? = null) {
    val points = lesson.points
    val highlight = if (lesson.stage == RainStage.PLOT) lesson.selected else -1
    Panel {
        Label("YOUR GRAPH")
        Body("Rainfall by month in millimetres. Higher tones mean more rain within this graph.")
        Canvas(Modifier.fillMaxWidth().height(104.dp)) {
            val top = maxOf(100, points.max())
            val base = size.height - 10.dp.toPx()
            repeat(3) { i ->
                val x = (i + .5f) * size.width / 3
                drawLine(Lilac.copy(alpha = .4f), Offset(x, 0f), Offset(x,base))
            }
            drawLine(Lilac, Offset(0f,base), Offset(size.width,base), 2.dp.toPx())
            points.forEachIndexed { i, v ->
                val pos = Offset((i + .5f) * size.width / 3, base * (1 - v.toFloat()/top))
                drawLine(Mint.copy(alpha=.4f), Offset(pos.x,base), pos, 6.dp.toPx())
                drawCircle(if (i == highlight) Gold else Mint, 7.dp.toPx(), pos)
            }
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.SpaceAround) {
            rainfall.forEach { Text(it.month.take(3)) }
        }
        points.forEachIndexed { i, value ->
            val label = point(i, value)
            if (select != null) {
                Option("Edit ${rainfall[i].month} · $value mm", i == highlight, "Edit $label") { select(i) }
            } else Body(label)
        }
        if (highlight in points.indices) Action("Read point", false) { audio.read(point(highlight, points[highlight])) }
        Action("Read all points", false) { audio.read(points.mapIndexed(::point).joinToString(" ")) }
        Action("Play graph tones", false) { audio.playGraph(points.mapIndexed { i,v -> Point(i.toDouble(),v.toDouble()) }) }
    }
}
