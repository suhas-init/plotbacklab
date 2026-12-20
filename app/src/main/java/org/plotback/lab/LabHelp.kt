package org.plotback.lab

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import org.plotback.lab.domain.Mark
import org.plotback.lab.domain.Quantity
import org.plotback.lab.domain.number
import kotlin.math.abs

internal data class LabNote(
    val question: String, val terms: String, val passage: String, val source: String,
    val experiment: String = "", val level: String = "", val topic: String = ""
)

private val lightNotes = listOf(
    LabNote("What does lux measure?", "lux unit illuminance units",
        "Lux measures illuminance, the light arriving per unit area. The phone reports ambient light at its sensor in lux.",
        "Android Developers, Environment sensors, Monitor light levels",
        experiment = "Light", level = "Class 6 and up", topic = "Light"),
    LabNote("Why can shade lower the reading?", "shade shadow cover covered shading darker decrease drop lowers reduce reduced dim dimmer",
        "Your hand blocks some of the light reaching the sensor. Light from other directions can still reach it. Keep the phone in the same position to compare.",
        "NCERT Science, Class 6, Light, Shadows and Reflections, What exactly are shadows?",
        experiment = "Light", level = "Class 6 and up", topic = "Shadows"),
    LabNote("Why repeat a stale reading?", "repeat stale fresh reused timestamp",
        "PlotBack flags a reused sensor event, a missing sensor time or a sample over five seconds old at capture. Restore the conditions and wait for a new event before saving.",
        "PlotBack Lab, Evidence Challenge capture rules",
        experiment = "Light", level = "Class 6 and up", topic = "Measurement care")
)
private val angleNotes = listOf(
    LabNote("Why does raising the ramp change its angle?", "raising raise raised higher height steep steeper slope incline change changes changed",
        "The angle is measured from horizontal. With the same board length, lifting one end while the other stays on the table increases the vertical rise and the angle. Keep the phone flush against the board.",
        "OpenStax, Algebra and Trigonometry 2e, 7.2 Right Triangle Trigonometry",
        experiment = "Angle", level = "Class 9 and up", topic = "Trigonometry"),
    LabNote("How does the phone measure tilt?", "gravity accelerometer sensor tilt measure degrees zero flat still steady",
        "PlotBack uses gravity or the accelerometer to estimate tilt. Face up and level is near zero degrees. Movement can disturb the estimate. Hold still for five consistent samples.",
        "Android Developers, Motion sensors, Use the gravity sensor. PlotBack Lab, angle measurement",
        experiment = "Angle", level = "Class 9 and up", topic = "Sensors")
)
private const val pendulumSource = "OpenStax, University Physics Volume 1, 15.4 Pendulums"
private val pendulumNotes = listOf(
    LabNote("What is one period?", "period swing swings cycle oscillation time timing",
        "One period is the time for a complete back and forth swing. Return to the same position moving in the same direction. Divide the time for ten complete cycles by ten.",
        pendulumSource, experiment = "Pendulum", level = "Class 9 and up", topic = "Period"),
    LabNote("How does length affect the period?", "length change longer shorter string slow faster",
        "For small swings under the same gravity, the period grows with the square root of length. Four times the length gives about twice the period.",
        pendulumSource, experiment = "Pendulum", level = "Class 9 and up", topic = "Period"),
    LabNote("Does bob mass change the period?", "mass change weight heavier lighter",
        "For an ideal simple pendulum at small angles, changing only the bob mass leaves the period unchanged. Keep the length and starting angle fixed.",
        pendulumSource, experiment = "Pendulum", level = "Class 11 and up", topic = "Period"),
    LabNote("Why time ten swings instead of one?", "ten swings timing accuracy uncertainty error seconds divide",
        "Timing one swing with a phone stopwatch is uncertain by your reaction time. Timing ten complete swings and dividing by ten shares that uncertainty across ten periods, so each period keeps a smaller share of it.",
        "NCERT Physics, Class 11, Laboratory Manual, Experiment: to plot L versus T squared for a simple pendulum",
        experiment = "Pendulum", level = "Class 9 and up", topic = "Uncertainty"),
    LabNote("Why plot T squared against length?", "graph plot square straight line pattern",
        "Plotting T squared against length turns the square-root law into a straight line through the origin. A straight line is easier to check by ear and by touch than a curve, and its slope connects to g.",
        "NCERT Physics, Class 11, Laboratory Manual, Experiment: to plot L versus T squared for a simple pendulum",
        experiment = "Pendulum", level = "Class 11 and up", topic = "Graphing")
)
private val studyNotes = listOf(
    LabNote("Why keep the swing small?", "small angle swing amplitude large bigger",
        "The simple pendulum law holds for small swings. A large swing makes the period longer than the small-swing formula predicts, so keep the swing under about ten degrees from rest.",
        pendulumSource, experiment = "Pendulum", level = "Class 11 and up", topic = "Limits"),
    LabNote("How do I measure the length?", "measure length metre rule pivot centre bob",
        "Measure from the point of suspension to the centre of the bob, not to its top or bottom. Use the same metre rule each time and record the length in metres.",
        "NCERT Physics, Class 11, Laboratory Manual, Experiment: to plot L versus T squared for a simple pendulum",
        experiment = "Pendulum", level = "Class 11 and up", topic = "Measurement care")
)
private val dissolveNotes = listOf(
    LabNote("What does dissolving mean?", "dissolving disappear vanish sugar salt water solution",
        "In dissolving, a substance spreads through the liquid and seems to disappear, though it is still there. It is a change that can often be reversed by evaporation.",
        "NCERT Science, Class 6, Changes Around Us, Can all changes always be reversed?",
        experiment = "Dissolving", level = "Class 6 and up", topic = "Changes"),
    LabNote("Why stir the same way every time?", "stir stirring spoon same controlled fair test",
        "Stirring speeds up dissolving. If you stir faster in one cup than another, the comparison is not fair. Keep the number of stirs, the direction and the speed the same in every trial.",
        "NCERT Science, Class 7, Physical and Chemical Changes, Physical changes",
        experiment = "Dissolving", level = "Class 6 and up", topic = "Fair test")
)

internal fun notesFor(page: LabPage) = when (page) {
    LabPage.LIGHT, LabPage.EVIDENCE -> lightNotes
    LabPage.TILT -> angleNotes
    LabPage.SIM, LabPage.CAMERA -> pendulumNotes
    LabPage.STUDY -> pendulumNotes + studyNotes
    LabPage.DISSOLVE -> dissolveNotes
    else -> emptyList()
}

/**
 * Ranked BM25 retrieval over one page's notes, kept compatible with the old
 * literal-token contract: each note's own question must return that note, and
 * paraphrases must beat the no-answer threshold.
 */
internal fun retrieve(notes: List<LabNote>, input: String): LabNote? {
    SearchIndex.index(notes)
    return SearchIndex.retrieve(input)
}

/** Deterministic answers about the user's own readings for "my readings" questions. */
internal fun myReadingsAnswer(readings: List<Mark>, quantity: Quantity): String {
    if (readings.size < 2) {
        val single = readings.firstOrNull()
            ?: return "No readings are saved in this investigation yet. Save at least two to ask about them."
        return "Only reading 1 is saved, ${single.point.y.number()} ${quantity.spoken}. Save a second reading to compare."
    }
    val first = readings.first()
    val last = readings.last()
    val change = last.point.y - first.point.y
    val ratio = if (first.point.y != 0.0) last.point.y / first.point.y else Double.NaN
    val pattern = when {
        change > 0 -> "rose"
        change < 0 -> "fell"
        else -> "stayed level"
    }
    val ratioText = if (ratio.isFinite() && first.point.y != 0.0)
        " The last is about ${ratio.number()} times the first." else ""
    return "Your readings: first ${first.point.y.number()} ${quantity.spoken}, " +
        "last ${last.point.y.number()} ${quantity.spoken}, over ${readings.size} saved readings. " +
        "From reading 1 to reading ${readings.size}, the value $pattern by ${abs(change).number()} ${quantity.spoken}." +
        ratioText + " This is only your recorded data; the spread between runs shows the uncertainty."
}

private val myReadingsWords = setOf("my", "i", "our", "reading", "readings", "data", "notebook",
    "saved", "record", "recorded", "recordings", "results", "result", "numbers", "number",
    "entries", "entry", "values", "value", "measurement", "measurements", "investigation")

/** Does the query point at the user's own data rather than a concept? */
internal fun asksAboutMyReadings(input: String): Boolean {
    val tokens = SearchIndex.analyze(input).toSet()
    if (tokens.isEmpty()) return false
    val self = tokens.intersect(myReadingsWords)
    val selfCount = self.size
    val possessive = input.lowercase().let {
        it.contains("my ") || it.contains("myself") || it.contains("our ") || it.contains(" i ")
    }
    return (possessive && selfCount >= 1) || selfCount >= 2
}

@Composable
internal fun LabHelp(page: LabPage, audio: LabAudio, quiet: Boolean,
    readings: List<Mark> = emptyList(),
    quantity: Quantity = Quantity.LIGHT) {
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
    var usedMyReadings by rememberSaveable { mutableStateOf(false) }
    val note = if (query.isEmpty()) null else retrieve(notes, query)
    fun answerFor(match: LabNote?, question: String): QueryAnswer {
        if (asksAboutMyReadings(question)) {
            return QueryAnswer(myReadingsAnswer(readings, quantity), null)
        }
        return match?.let { QueryAnswer.fromNote(it) } ?: QueryAnswer.noAnswer()
    }
    val currentAnswer = if (query.isEmpty()) QueryAnswer.noAnswer() else answerFor(note, query)
    val answer = currentAnswer.text
    fun ask(question: String) {
        audio.stop()
        query = question.trim()
        input = query
        usedMyReadings = asksAboutMyReadings(query)
        if (!quiet && !audio.touchExploration) {
            audio.read(answerFor(if (query.isEmpty()) null else retrieve(notes, query), query).text)
        }
    }
    fun dismiss() {
        audio.stop()
        open = false
    }
    Panel {
        Label("Offline lab help")
        if (readings.size >= 2) {
            Body("Concept questions use the notes. Questions about your own readings " +
                "are computed from your recorded data.")
        }
        notes.forEach { Action(it.question, false) { ask(it.question) } }
        OutlinedTextField(input, {
            input = it.take(240)
            query = ""
            audio.stop()
        }, label = { Text("Your question") }, maxLines = 3)
        Action("Search notes", enabled = input.isNotBlank()) { ask(input) }
        if (query.isNotEmpty()) {
            Notice(answer, note == null && !usedMyReadings)
            Action("Read answer", false, !quiet) { audio.read(answer) }
            if (usedMyReadings) {
                Body("Computed from your saved readings. Source: your recorded data.")
                val last = readings.lastOrNull()
                if (last != null) Body("Readings on record: ${readings.size}. Latest: reading ${readings.size}, ${last.point.y.number()} ${quantity.spoken}.")
            }
            if (note != null && !usedMyReadings) key(query) { LocalExplanation(note, audio, quiet) }
        }
        Action("Close help", false) { dismiss() }
    }
}
