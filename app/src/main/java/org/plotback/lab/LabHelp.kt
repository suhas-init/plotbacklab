package org.plotback.lab

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

internal data class LabNote(
    val question: String, val terms: String, val passage: String, val source: String
)

private val lightNotes = listOf(
    LabNote("What does lux measure?", "lux unit illuminance units",
        "Lux measures illuminance, the light arriving per unit area. The phone reports ambient light at its sensor in lux.",
        "Android Developers, Environment sensors, Monitor light levels"),
    LabNote("Why can shade lower the reading?", "shade shadow cover covered shading darker decrease drop lowers reduce reduced dim dimmer",
        "Your hand blocks some of the light reaching the sensor. Light from other directions can still reach it. Keep the phone in the same position to compare.",
        "NCERT Science, Class 6, Light, Shadows and Reflections, What exactly are shadows?"),
    LabNote("Why repeat a stale reading?", "repeat stale fresh reused timestamp",
        "PlotBack flags a reused sensor event, a missing sensor time or a sample over five seconds old at capture. Restore the conditions and wait for a new event before saving.",
        "PlotBack Lab, Evidence Challenge capture rules")
)
private val angleNotes = listOf(
    LabNote("Why does raising the ramp change its angle?", "raising raise raised higher height steep steeper slope incline change changes changed",
        "The angle is measured from horizontal. With the same board length, lifting one end while the other stays on the table increases the vertical rise and the angle. Keep the phone flush against the board.",
        "OpenStax, Algebra and Trigonometry 2e, 7.2 Right Triangle Trigonometry"),
    LabNote("How does the phone measure tilt?", "gravity accelerometer sensor tilt measure degrees zero flat still steady",
        "PlotBack uses gravity or the accelerometer to estimate tilt. Face up and level is near zero degrees. Movement can disturb the estimate. Hold still for five consistent samples.",
        "Android Developers, Motion sensors, Use the gravity sensor. PlotBack Lab, angle measurement")
)
private const val pendulumSource = "OpenStax, University Physics Volume 1, 15.4 Pendulums"
private val pendulumNotes = listOf(
    LabNote("What is one period?", "period swing swings cycle oscillation time timing",
        "One period is the time for a complete back and forth swing. Return to the same position moving in the same direction. Divide the time for ten complete cycles by ten.", pendulumSource),
    LabNote("How does length affect the period?", "length change longer shorter string slow faster",
        "For small swings under the same gravity, the period grows with the square root of length. Four times the length gives about twice the period.", pendulumSource),
    LabNote("Does bob mass change the period?", "mass change weight heavier lighter",
        "For an ideal simple pendulum at small angles, changing only the bob mass leaves the period unchanged. Keep the length and starting angle fixed.", pendulumSource)
)

internal fun notesFor(page: LabPage) = when (page) {
    LabPage.LIGHT, LabPage.EVIDENCE -> lightNotes
    LabPage.TILT -> angleNotes
    LabPage.SIM, LabPage.CAMERA -> pendulumNotes
    else -> emptyList()
}

private val words = Regex("[a-z]+")
private fun tokens(text: String) = words.findAll(text.lowercase()).map { it.value }.toSet()
private val filler = tokens("a an the how do does did is are it in of why my your i to what can will would should when about tell me explain please this that for on at with affect affects makes make if as and by from its reading readings phone ramp light angle angles board pendulum get gets happens one value more less")

internal fun retrieve(notes: List<LabNote>, input: String): LabNote? {
    val query = (tokens(input) - filler).toMutableSet()
    if (query.size > 1 && "lux" in query && "measure" !in query && "unit" !in query) query.remove("lux")
    if (query.isEmpty()) return null
    notes.singleOrNull { tokens(it.terms).containsAll(query) }?.let { return it }
    return notes.singleOrNull { note ->
        val terms = tokens(note.terms + " " + note.question)
        terms.containsAll(query)
    }
}

@Composable
internal fun LabHelp(page: LabPage, audio: LabAudio, quiet: Boolean) {
    val notes = notesFor(page)
    if (notes.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    LinkAction("Ask about this experiment") {
        audio.stop()
        open = true
    }
    if (!open) return
    var input by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    val note = retrieve(notes, query)
    fun answerFor(match: LabNote?) = match?.let { "${it.passage} Source. ${it.source}." }
        ?: "The offline notes do not cover that question. Try a suggested question."
    val answer = answerFor(note)
    fun ask(question: String) {
        audio.stop()
        query = question.trim()
        input = query
        if (!quiet && !audio.touchExploration) audio.read(answerFor(retrieve(notes, query)))
    }
    fun dismiss() {
        audio.stop()
        open = false
    }
    Panel {
        Label("Offline lab help")
        notes.forEach { Action(it.question, false) { ask(it.question) } }
        OutlinedTextField(input, {
            input = it.take(240)
            query = ""
            audio.stop()
        }, label = { Text("Your question") }, maxLines = 3)
        Action("Search notes", enabled = input.isNotBlank()) { ask(input) }
        if (query.isNotEmpty()) {
            Notice(answer, note == null)
            Action("Read answer", false, !quiet) { audio.read(answer) }
            if (note != null) key(query) { LocalExplanation(note, audio, quiet) }
        }
        Action("Close help", false) { dismiss() }
    }
}
