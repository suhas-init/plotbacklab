package org.plotback.lab

import android.os.Bundle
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
import androidx.compose.ui.platform.LocalDensity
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
    val lesson = model.lesson
    var settings by rememberSaveable { mutableStateOf(false) }
    var clearing by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    fun clearPrompt() {
        model.pause()
        audio.stop()
        clearing = true
    }
    BackHandler(lesson.stage != Stage.INTRO) {
        when (lesson.stage) {
            Stage.CONFIRM -> model.update(lesson.copy(stage = Stage.PREDICT))
            Stage.PREDICT -> model.update(lesson.copy(stage = Stage.GRAPH, choice = null))
            else -> clearPrompt()
        }
    }

    LaunchedEffect(lesson.stage, lesson.selected) {
        scroll.scrollTo(0)
        audio.stop()
    }
    LaunchedEffect(lesson.run.status, lesson.run.periods.size) {
        if (lesson.stage == Stage.MEASURE && model.announceCycles && audio.available) {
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
                Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(scroll)
                    .padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 32.dp)
                    .semantics { paneTitle = lesson.stage.name.lowercase().replaceFirstChar { it.uppercase() } },
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.ic_lab), null, Modifier.size(36.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("PlotBack Lab", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        TextButton({
                            model.pause()
                            audio.stop()
                            settings = true
                        }) { Text("Access", fontSize = 17.sp, modifier = Modifier.clearAndSetSemantics { contentDescription = "Accessibility settings" }) }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.Center,
                        itemVerticalAlignment = Alignment.CenterVertically,
                        maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.4f) 1 else 3
                    ) {
                        Text("SIMULATION", color = Gold, fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp, fontSize = 14.sp)
                        TextButton({ audio.read(lesson.summary()) }) { Text("Read aloud", fontSize = 16.sp) }
                        TextButton(audio::stop, Modifier.semantics {
                            contentDescription = "Stop audio"
                        }) { Text("Stop", fontSize = 16.sp) }
                    }
                    audio.error?.let {
                        Text(it, color = Gold, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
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
                        TextButton(::clearPrompt, Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Clear session", fontSize = 16.sp)
                        }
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
                        Toggle("Speak swing count", model.announceCycles) { model.announceCycles = it }
                        Body(if (audio.available) "Local English voice detected. Test it with Read aloud."
                            else "Offline English voice unavailable. You can use TalkBack.")
                        Body("With TalkBack on, leave spoken counts off to avoid overlapping voices.")
                    }
                }, confirmButton = { TextButton({ settings = false }) { Text("Done") } })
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
