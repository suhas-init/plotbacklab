package org.plotback.lab

import android.Manifest
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

import kotlinx.coroutines.delay
import org.plotback.lab.examcorner.*

internal class VoiceSession {
    var active by mutableStateOf(false)
    var note by mutableStateOf("")
    var announced: String? = null
    var turn by mutableIntStateOf(0)
    var misses = 0
    var lastSpoken = ""
    var pending: SpokenAction? = null
    fun stop(reason: String = "") {
        active = false
        pending = null
        announced = null
        lastSpoken = ""
        misses = 0
        turn = 0
        note = reason
    }
}

internal fun VoiceActions.interrupt() {
    cancelTurn?.invoke()
    if (session.active) session.stop(tr("Voice paused. Tap to restart.", "आवाज़ रुकी। फिर से शुरू करने के लिए दबाएँ।"))
}

private val cautious = Regex("delete|remove|discard|clear|reset|share|export|send|undo|replace|connect|erase|start over|practise again|फिर से अभ्यास|close graph|restore|allow this phone|वापस लें|ग्राफ़ बंद|अनुमति|हटा|मिटा|साफ़|साझा|भेज|निर्यात|पूर्ववत|जोड़ें|रद्द")

@Composable
internal fun VoicePanel(model: LabModel, audio: LabAudio, registry: VoiceActions, title: String,
                        back: () -> Unit, home: () -> Unit, settings: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val engine = registry.recognizer ?: remember { OnDeviceRecognizer(context, model.language.tag + "-IN") }
    val turns = remember { CommandTurns(engine, SystemClock::elapsedRealtime) }
    val session = registry.session
    val exam = model.exam
    val busy = exam.commandListening || exam.stage == Stage.LISTENING
    val unavailable = tr("Offline commands unavailable. Check microphone permission and the offline language pack. Touch still works.",
        "ऑफ़लाइन कमांड उपलब्ध नहीं। माइक्रोफ़ोन अनुमति और भाषा पैक जाँचें। स्पर्श से काम कर सकते हैं।")
    val interrupted = tr("Voice paused. Tap to restart.", "आवाज़ रुकी। फिर से शुरू करने के लिए दबाएँ।")
    val retry = tr("Try again or say list options.", "फिर बोलें या कहें विकल्प बताओ।")
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) session.active = true else session.stop(unavailable)
    }
    DisposableEffect(turns) {
        registry.cancelTurn = turns::cancel
        onDispose {
            turns.cancel()
            registry.cancelTurn = null
        }
    }
    val location = model.location
    LaunchedEffect(session.active, session.turn, location, audio.playing, busy, model.quiet) {
        if (!session.active) return@LaunchedEffect
        if (model.quiet || session.turn >= 30) {
            session.stop(interrupted)
            return@LaunchedEffect
        }
        if (busy) {
            session.pending = null
            session.note = tr("Exam microphone in use", "परीक्षा का माइक्रोफ़ोन चालू है")
            return@LaunchedEffect
        }
        if (audio.playing) {
            session.note = tr("Playing audio", "ऑडियो चल रहा है")
            return@LaunchedEffect
        }
        delay(if (audio.touchExploration) 1500 else 550)
        if (!view.hasWindowFocus() || engine.support() != VoiceSupport.READY) {
            session.stop(unavailable)
            return@LaunchedEffect
        }
        if (!session.active || busy || audio.playing || model.location != location) return@LaunchedEffect
        if (session.announced != location) {
            session.announced = location
            session.pending = null
            session.lastSpoken = ""
            if (!audio.touchExploration && audio.voice == VoiceState.AVAILABLE && model.page != LabPage.EXAM) {
                val guide = when (model.page) {
                    LabPage.HOME -> tr("Say open experiments or help.", "प्रयोग खोलें या मदद बोलें।")
                    LabPage.EXPERIMENTS -> tr("Say open pitch for listening practice, or list options.", "पिच खोलें या विकल्प बताओ बोलें।")
                    LabPage.SOUND -> tr("Say start practice. After two tones say higher, lower or the same. Then say review.",
                        "अभ्यास शुरू करें बोलें। दो स्वर सुनकर ऊँचा, नीचा या समान बोलें। फिर समीक्षा बोलें।")
                    else -> ""
                }
                session.lastSpoken = if (model.settings) title else "$title. $guide"
                audio.read(session.lastSpoken)
                if (audio.playing) return@LaunchedEffect
            }
        }
        val snapshot = registry.snapshot()
        session.note = if (session.pending != null) tr("Confirm or cancel", "पुष्टि करें या रद्द करें")
            else tr("Listening", "सुन रहा है")
        fun miss() {
            session.pending = null
            if (++session.misses >= 2) session.stop(interrupted)
            else { session.turn++; audio.read(retry) }
        }
        try {
            turns.begin { raw ->
                if (!session.active || model.location != location || audio.playing || !view.hasWindowFocus() ||
                    exam.commandListening || exam.stage == Stage.LISTENING || engine.support() != VoiceSupport.READY) {
                    session.stop(interrupted)
                    return@begin
                }
                if (raw == null) { miss(); return@begin }
                val q = words(raw)
                fun speak(text: String) {
                    session.lastSpoken = text
                    audio.read(text)
                }
                val pending = session.pending
                session.pending = null
                session.note = tr("Processing", "जाँच जारी है")
                val controls = registry.snapshot()
                val choices = controls.filter { it.choice }.ifEmpty { controls }
                when {
                    q in listOf("stop listening", "सुनना बंद करो", "सुनना बंद करें") -> session.stop()
                    pending != null -> {
                        if (q in listOf("confirm", "yes", "हाँ", "पुष्टि करें") && pending in controls) pending.run()
                        else audio.read(tr("Cancelled", "रद्द किया"))
                    }
                    q in listOf("where am i", "मैं कहाँ हूँ", "मैं कहां हूं") -> speak(title)
                    q in listOf("back", "वापस", "वापस जाओ") -> back()
                    q in listOf("home", "होम", "घर", "मुख्य पृष्ठ") -> if (model.settings || model.dirtyRain) back() else home()
                    q in listOf("settings", "open settings", "सेटिंग खोलें", "सेटिंग्स") -> settings()
                    q in listOf("speak slower", "धीरे बोलें", "धीरे बोलो") -> model.slowSpeech = true
                    q in listOf("stop speaking", "बोलना बंद करो") -> audio.stop()
                    q in listOf("read my answer", "मेरा उत्तर पढ़ें") && model.page == LabPage.EXAM -> {
                        val a = exam.attempt
                        audio.read(a?.let { it.answerText(it.index, true) ?: it.answerText(it.index) } ?: tr("No answer", "उत्तर नहीं"))
                    }
                    q in listOf("repeat", "दोहराएँ", "दोहराओ") ->
                        audio.read(session.lastSpoken.ifBlank { if (model.settings) title else model.readback() })
                    q in listOf("read instructions", "निर्देश पढ़ें", "read current value", "मान पढ़ें") ->
                        if (model.settings) speak(title) else (resolveVoice(q, controls)?.run ?: { speak(model.readback()) })()
                    q in listOf("help", "list options", "मदद", "विकल्प बताओ", "विकल्प बताएँ") -> {
                        val options = choices.mapIndexed { i, a -> "${i+1}. ${a.label}" }.joinToString(". ")
                        val others = if (controls == choices) "" else controls.filterNot { it.choice }.joinToString(". ") { it.label }
                        speak("$title. $options. $others")
                    }
                    else -> {
                        val action = resolveVoice(q, snapshot)
                        if (action == null || action !in controls) { miss(); return@begin }
                        session.lastSpoken = ""
                        if (cautious.containsMatchIn(words(action.label))) {
                            session.pending = action
                            audio.read(action.label + tr(". Say confirm or cancel.", "। पुष्टि करें या रद्द करें।"))
                        } else action.run()
                    }
                }
                session.misses = 0
                session.turn++
            }
            delay(10000)
            turns.cancel()
            miss()
        } finally { turns.cancel() }
    }
    CompositionLocalProvider(LocalActions provides null) {
        if (session.active) LinkAction(tr("Stop listening", "सुनना बंद करें") + " · " + session.note) {
            turns.cancel()
            session.stop()
            audio.stop()
        } else if (model.page == LabPage.HOME || model.settings || session.note.isNotEmpty()) {
            if (registry.recognizer != null) Body("English commands · Vosk offline. First use loads the model. Say Help for numbered options.")
            LinkAction(tr("Hands-free · say Help", "बिना छुए · मदद बोलें"), !busy) {
                session.stop()
                when (engine.support()) {
                    VoiceSupport.NEEDS_PERMISSION -> permission.launch(Manifest.permission.RECORD_AUDIO)
                    VoiceSupport.READY -> session.active = true
                    else -> session.stop(unavailable)
                }
            }
            if (session.note.isNotEmpty()) Body(session.note)
        }
    }
}
