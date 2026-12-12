package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.*

private const val question = "Which month had the most rain?"
private fun row(i: Int, value: Int) = "${rainfall[i].month}, $value millimetres."
private fun point(i: Int, value: Int) = "Point ${i + 1} of ${rainfall.size}. " + row(i, value)
private fun table() = rainfall.mapIndexed { i, item -> row(i, item.mm) }.joinToString(" ")
private fun RainLesson.pointSummary() = points.mapIndexed(::point).joinToString(" ")

fun RainLesson.instructions() = when (stage) {
    RainStage.TABLE -> "Geography. Fictional monthly rainfall. " + table() + " Plot one point for each month."
    RainStage.PLOT -> "Table row ${selected + 1}. " + row(selected, rainfall[selected].mm) +
        (points.getOrNull(selected)?.let { " Your entry. " + point(selected, it) } ?: " Enter the rainfall in millimetres.")
    RainStage.GRAPH -> "Your rainfall graph. " + pointSummary() + " Higher tones mean more rain within this graph."
    RainStage.QUESTION -> "$question Your points. " + pointSummary()
    RainStage.LOCKED -> "You locked ${rainfall[requireNotNull(choice)].month}. Reveal the solution when ready."
    RainStage.RESULT -> "You chose ${rainfall[requireNotNull(choice)].month}. " + solution()
}

@Composable
fun DataLab(model: LabModel, audio: Feedback) {
    val lesson = model.rain
    var clearing by rememberSaveable { mutableStateOf(false) }
    var undoNotice by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current
    fun update(next: RainLesson) {
        audio.stop()
        undoNotice = null
        if (model.touchCues && next.revisions != lesson.revisions) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        model.rain = next
    }

    when (lesson.stage) {
        RainStage.TABLE -> {
            Display("Monsoon diary")
            Body("Plot three months of fictional rainfall, then use your graph to answer a question.")
            Panel {
                Label("RAINFALL IN MILLIMETRES", Lilac)
                rainfall.forEachIndexed { i, item ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .55f))
                    Row(
                        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = row(i, item.mm) },
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(item.month, Modifier.weight(1f), fontSize = 20.sp)
                        Text("${item.mm} mm", fontSize = 20.sp, color = Mint)
                    }
                }
                Action("Read table", false) { audio.read(table()) }
            }
            Action("Start plotting") { update(lesson.copy(stage = RainStage.PLOT)) }
            Body("No camera needed. Your work stays in this session.")
        }
        RainStage.PLOT -> {
            undoNotice?.let { message -> Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Mint) }
            RainEditor(lesson, audio, ::update)
        }
        RainStage.GRAPH -> {
            Display("Your rainfall graph")
            RainGraph(lesson, audio) { index -> update(lesson.copy(stage = RainStage.PLOT, selected = index)) }
            Action("Answer question") { update(lesson.copy(stage = RainStage.QUESTION)) }
            Text(undoNotice ?: "Undo restores your last saved entry.",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Action("Undo last save", false) {
                val previous = lesson.undo()
                update(previous)
                val restored = previous.points.getOrNull(previous.selected)
                undoNotice = if (restored == null) "Last point removed."
                    else "Restored " + row(previous.selected, restored)
            }
        }
        RainStage.QUESTION -> {
            Display(question)
            Panel {
                Label("YOUR PLOTTED VALUES", Lilac)
                lesson.points.forEachIndexed { i, value -> Body(row(i, value)) }
                Action("Read all points", false) { audio.read(lesson.pointSummary()) }
            }
            rainfall.forEachIndexed { i, item ->
                Option(item.month, lesson.choice == i) { update(lesson.copy(choice = i)) }
            }
            Action("Lock answer", enabled = lesson.choice != null) { update(lesson.lock()) }
            Action("Review graph", false) { update(lesson.copy(stage = RainStage.GRAPH, choice = null)) }
        }
        RainStage.LOCKED -> {
            Display("Answer locked")
            Panel {
                Label("YOUR CHOICE")
                Text(rainfall[requireNotNull(lesson.choice)].month, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Body("Reveal the worked solution when ready.")
            }
            Action("Reveal solution") { update(lesson.reveal()) }
        }
        RainStage.RESULT -> {
            Display("Check your answer")
            Panel {
                Body("You chose ${rainfall[requireNotNull(lesson.choice)].month}.")
                Label("WORKED SOLUTION", Gold)
                Body(lesson.solution())
                Action("Read solution", false) { audio.read(lesson.instructions()) }
            }
            Panel {
                Label("CHECK EACH POINT", Lilac)
                rainfall.forEachIndexed { i, item ->
                    Body("${item.month}. Table ${item.mm} mm. Your point ${lesson.points[i]} mm.")
                }
            }
            Action("Try again") { update(lesson.copy(stage = RainStage.GRAPH, choice = null)) }
        }
    }
    if (lesson.stage != RainStage.TABLE) {
        Action("Clear lesson", false) { clearing = true }
    }
    if (clearing) {
        AlertDialog(onDismissRequest = { clearing = false },
            title = { Text("Clear rainfall points and answer?") },
            confirmButton = {
                TextButton({ clearing = false; update(RainLesson()) }) { Text("Clear") }
            },
            dismissButton = { TextButton({ clearing = false }) { Text("Keep work") } })
    }
}

@Composable
private fun RainEditor(lesson: RainLesson, audio: Feedback, update: (RainLesson) -> Unit) {
    val index = lesson.selected
    val item = rainfall[index]
    val saved = lesson.points.getOrNull(index)
    val focus = LocalFocusManager.current
    var draft by rememberSaveable(index, saved) { mutableStateOf(saved?.toString().orEmpty()) }
    var showStepper by rememberSaveable { mutableStateOf(false) }
    val number = coordinate(draft)?.takeIf { it in 0.0..9999.0 && it % 1 == 0.0 }?.toInt()
    val dirty = if (draft.isEmpty()) saved != null else number == null || number != saved
    Display("Plot ${item.month}")
    Panel {
        Label("TABLE ROW ${index + 1} OF ${rainfall.size}", Lilac)
        Text("${item.month} · ${item.mm} mm", fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
        Action("Read table", false) { audio.read(table()) }
    }
    CoordinateField("Rainfall (mm)", draft, "Enter a whole number from 0 to 9999.", number == null) { draft = it }
    if (showStepper) {
        val value = number ?: 0
        ValueStepper(value) { draft = it.toString() }
    }
    Action(if (showStepper) "Hide value controls" else "Adjust without keyboard", false) {
        focus.clearFocus()
        showStepper = !showStepper
    }
    Action(if (saved == null) "Save point" else "Save changes", enabled = dirty && number != null) {
        focus.clearFocus()
        update(lesson.save(requireNotNull(number)))
    }
    if (dirty) Action("Discard changes", false) { draft = saved?.toString().orEmpty() }
    if (saved != null && !dirty) {
        Text("Saved. " + point(index, saved), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Mint)
        if (lesson.points.size < rainfall.size) {
            Action("Plot ${rainfall[lesson.points.size].month}") { update(lesson.copy(selected = lesson.points.size)) }
        } else {
            Action("Review graph") { update(lesson.copy(stage = RainStage.GRAPH)) }
        }
    }
    if (lesson.points.isNotEmpty()) {
        Action("Undo last save", false, !dirty) { update(lesson.undo()) }
    }
}

@Composable
private fun ValueStepper(value: Int, change: (Int) -> Unit) {
    Panel {
        Text("Draft: $value millimetres", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 18.sp)
        listOf(10, 1, -1, -10).forEach { step ->
            val amount = kotlin.math.abs(step)
            val action = if (step > 0) "Add" else "Subtract"
            val unit = if (amount == 1) "millimetre" else "millimetres"
            val label = "$action $amount $unit"
            Action(label, false, enabled = value + step in 0..9999) { change(value + step) }
        }
    }
}

@Composable
private fun RainGraph(lesson: RainLesson, audio: Feedback, edit: (Int) -> Unit) {
    val points = lesson.points
    val highlight = lesson.selected
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    Panel {
        Label("MILLIMETRES BY MONTH", Lilac)
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val top = maxOf(100, points.max())
            val margin = 8.dp.toPx()
            val plotHeight = size.height - margin * 2
            val base = margin + plotHeight
            repeat(5) { tick ->
                val y = margin + plotHeight * tick / 4f
                drawLine(outline.copy(alpha = .45f), Offset(0f, y), Offset(size.width, y))
            }
            points.forEachIndexed { i, mm ->
                val centre = Offset((i + .5f) * size.width / points.size, base - plotHeight * mm / top)
                val colour = if (i == highlight) Gold else primary
                drawLine(colour.copy(alpha = .65f), Offset(centre.x, base), centre, 12.dp.toPx(), StrokeCap.Round)
                drawCircle(colour, 6.dp.toPx(), centre)
            }
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            rainfall.forEach { item ->
                Text(item.month.take(3), Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Body("Higher tones mean more rain within this graph.")
        Action("Play graph tones") {
            audio.playGraph(points.mapIndexed { i, value -> Point(i.toDouble(), value.toDouble()) })
        }
        Action("Read all points", false) { audio.read(lesson.pointSummary()) }
    }
    Label("POINTS YOU CAN EDIT")
    points.forEachIndexed { index, value ->
        Option("Edit ${rainfall[index].month} · $value mm", index == highlight, "Edit " + point(index, value)) {
            edit(index)
        }
    }
}
