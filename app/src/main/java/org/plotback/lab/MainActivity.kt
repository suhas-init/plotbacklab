package org.plotback.lab

import android.os.Bundle
import androidx.core.content.edit
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.*
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val model by viewModels<LabModel>()
    private lateinit var feedback: Feedback

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        feedback = Feedback(this)
        val prefs = getSharedPreferences("accessibility", MODE_PRIVATE)
        model.highContrast = prefs.getBoolean("contrast", false)
        model.reduceMotion = prefs.getBoolean("motion", false)
        model.announceCycles = prefs.getBoolean("counts", false)
        model.slowSpeech = prefs.getBoolean("slow", false)
        model.touchCues = prefs.getBoolean("touch", false)
        setContent { Lab(model, feedback) }
    }

    override fun onStop() {
        model.pause()
        feedback.stop()
        super.onStop()
    }

    override fun onDestroy() {
        feedback.close()
        super.onDestroy()
    }
}

fun Double.fmt() = String.format(Locale.US, "%.2f", this)

@Composable
fun Lab(model: LabModel, audio: Feedback) {
    val page = model.page
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val holder = rememberSaveableStateHolder()
    val lesson = model.lesson
    val pane = when (page) {
        LabPage.SIM -> "Pendulum simulation. " + lesson.stage.name.lowercase()
        LabPage.DATA -> when (model.rain.stage) {
            RainStage.TABLE -> "Data Lab. Rainfall table"
            RainStage.PLOT -> "Plot rainfall for ${rainfall[model.rain.selected].month}"
            RainStage.GRAPH -> "Your rainfall graph"
            RainStage.QUESTION -> "Rainfall question"
            RainStage.LOCKED -> "Answer locked"
            RainStage.RESULT -> "Check your answer"
        }
        else -> page.title
    }
    val parent = if (page in experiments) LabPage.EXPERIMENTS else LabPage.HOME
    fun open(destination: LabPage) {
        model.pause()
        audio.stop()
        if (model.touchCues) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        model.page = destination
    }
    LaunchedEffect(model.slowSpeech, model.touchCues, model.highContrast, model.reduceMotion, model.announceCycles) {
        audio.slow = model.slowSpeech
        context.getSharedPreferences("accessibility", android.content.Context.MODE_PRIVATE).edit {
            putBoolean("contrast", model.highContrast)
            putBoolean("motion", model.reduceMotion)
            putBoolean("counts", model.announceCycles)
            putBoolean("slow", model.slowSpeech)
            putBoolean("touch", model.touchCues)
        }
    }
    var settings by rememberSaveable { mutableStateOf(false) }
    var clearing by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    fun clearPrompt() {
        model.pause()
        audio.stop()
        clearing = true
    }
    BackHandler(page != LabPage.HOME) {
        if (page == LabPage.DATA && model.rain.stage == RainStage.QUESTION) {
            model.rain = model.rain.copy(stage = RainStage.GRAPH, choice = null)
            return@BackHandler
        }
        if (page != LabPage.SIM) {
            open(parent)
            return@BackHandler
        }
        when (lesson.stage) {
            Stage.CONFIRM -> model.update(lesson.copy(stage = Stage.PREDICT))
            Stage.PREDICT -> model.update(lesson.copy(stage = Stage.GRAPH, choice = null))
            else -> open(parent)
        }
    }

    LaunchedEffect(page, lesson.stage, lesson.selected, model.rain.stage, model.rain.selected) {
        scroll.scrollTo(0)
        audio.stop()
    }
    LaunchedEffect(lesson.run.status, lesson.run.periods.size) {
        if (page == LabPage.SIM && lesson.stage == Stage.MEASURE && model.announceCycles && audio.available && !audio.touchExploration) {
            when (lesson.run.status) {
                Status.RUNNING -> audio.read(if (lesson.run.periods.isEmpty()) "Simulation started" else
                    "${lesson.run.periods.size}")
                Status.COMPLETE -> audio.read("Ten swings complete")
                Status.PAUSED -> audio.read(lesson.pauseMessage())
                Status.READY -> Unit
            }
        }
    }

    MaterialTheme(colorScheme = palette(model.highContrast)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = Color.White) {
            Box(Modifier.safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
                    LabHeader(page, parent, { open(parent) }) {
                        model.pause()
                        audio.stop()
                        settings = true
                    }
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)
                            .padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 20.dp)
                            .semantics { paneTitle = pane },
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(page.source, color = page.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        when (page) {
                            LabPage.HOME -> StartScreen(model, ::open)
                            LabPage.EXPERIMENTS -> Library(model, ::open)
                            LabPage.DATA -> holder.SaveableStateProvider("rainfall") { DataLab(model, audio) }
                            LabPage.LIGHT -> SensorLab(page, model.light, audio, model.touchCues, settings)
                            LabPage.TILT -> SensorLab(page, model.tilt, audio, model.touchCues, settings)
                            LabPage.SOUND -> PitchLab(audio)
                            LabPage.READER, LabPage.CAMERA -> CameraLab(page, audio, settings)
                            LabPage.SIM -> holder.SaveableStateProvider("pendulum") {
                                PendulumLesson(model, audio, ::clearPrompt)
                            }
                        }
                    }
                    ScreenAudio(audio) {
                        val message = when (page) {
                            LabPage.SIM -> lesson.summary()
                            LabPage.HOME -> page.description
                            LabPage.EXPERIMENTS -> experiments.joinToString(". ") { it.title + ". " + it.description }
                            LabPage.DATA -> model.rain.instructions()
                            LabPage.LIGHT, LabPage.TILT -> sensorInstructions(page)
                            LabPage.READER, LabPage.CAMERA -> cameraInstructions(page)
                            LabPage.SOUND -> "Play a frequency, then try a pair of tones. Decide if the second sounds higher, lower or the same."
                        }
                        audio.read(message)
                    }
                }
            }
        }
        if (clearing) {
            AlertDialog(onDismissRequest = { clearing = false },
                title = { Text("Clear this session?") },
                text = { Text("This removes your practice runs, points and predictions.") },
                confirmButton = { TextButton({
                    clearing = false
                    model.update(Lesson())
                }) { Text("Clear all") } },
                dismissButton = { TextButton({ clearing = false }) { Text("Keep session") } })
        }
        if (settings) {
            AlertDialog(onDismissRequest = { settings = false },
                title = { Text("Accessibility") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Toggle("High contrast", model.highContrast) { model.highContrast = it }
                        Toggle("Reduce motion", model.reduceMotion) { model.reduceMotion = it }
                        Toggle("Slower speech", model.slowSpeech) { model.slowSpeech = it }
                        Toggle("Touch cues", model.touchCues) { model.touchCues = it }
                        Toggle("Speak swing count", model.announceCycles) { model.announceCycles = it }
                        Body(if (audio.available) "Local English voice detected. Use Test voice to hear the speed."
                            else "Offline English voice unavailable. You can use TalkBack.")
                        Action("Test voice", false) { audio.read("Welcome to PlotBack Lab. This is your reading speed.") }
                        audio.error?.let { Body(it, Gold) }
                        Body("Automatic counts stay silent during touch exploration. Use Read screen for spoken instructions.")
                    }
                }, confirmButton = { TextButton({ settings = false }) { Text("Done") } })
        }
    }
}

@Composable
private fun LabHeader(page: LabPage, parent: LabPage, goBack: () -> Unit, access: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (page == LabPage.HOME) {
                    Image(painterResource(R.drawable.ic_lab), null, Modifier.size(34.dp))
                    Text("PlotBack Lab", Modifier.weight(1f), fontWeight = FontWeight.Bold,
                        fontSize = 19.sp, lineHeight = 22.sp)
                } else {
                    Box(Modifier.weight(1f)) {
                        TextButton(goBack) {
                            Text(if (parent == LabPage.HOME) "Home" else "All labs", fontSize = 16.sp)
                        }
                    }
                }
                TextButton(access, Modifier.semantics { contentDescription = "Accessibility settings" }) {
                    Text("Access", fontSize = 16.sp)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .6f))
        }
    }
}

@Composable
private fun ScreenAudio(audio: Feedback, read: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .6f))
            audio.error?.let { message ->
                Text(message, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }, color = Gold, fontSize = 14.sp, lineHeight = 18.sp)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(read, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Read screen", fontSize = 16.sp) }
                TextButton(audio::stop, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Stop audio", fontSize = 16.sp) }
            }
        }
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(value, role = Role.Switch, onValueChange = set),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 18.sp)
        Switch(value, null)
    }
}


@Composable
private fun ColumnScope.PendulumLesson(model: LabModel, audio: Feedback, clearPrompt: () -> Unit) {
    val lesson = model.lesson
    when (lesson.stage) {
        Stage.INTRO -> Intro(model)
        Stage.MEASURE -> Measure(model)
        Stage.GRAPH -> Plot(model, audio)
        Stage.PREDICT -> Predict(model)
        Stage.CONFIRM -> Confirm(model)
        Stage.REVEAL -> {
            Display("Ten swings complete")
            Body("You chose ${lesson.choice} cm for a ${lesson.goal.fmt()} second target.")
            Action("Reveal result") { model.update(lesson.reveal()) }
        }
        Stage.REVIEW -> Review(model)
    }
    if (lesson.stage != Stage.INTRO) {
        TextButton(clearPrompt, Modifier.align(Alignment.CenterHorizontally)) {
            Text("Clear session", fontSize = 16.sp)
        }
    }
}
