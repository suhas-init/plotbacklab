package org.plotback.lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.unit.dp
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
    val submission = SubmissionGate()
    var pending: SpokenAction? = null
    fun stop(reason: String = "") {
        submission.reset()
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
    dialog?.cancelTurn?.invoke()
    cancelTurn?.invoke()
    if (session.active) session.stop(tr("Voice paused. Tap to restart.", "आवाज़ रुकी। फिर से शुरू करने के लिए दबाएँ।"))
}

private val cautious = Regex("delete|remove|discard|clear|reset|share|export|send|undo|replace|connect|erase|start over|practise again|फिर से अभ्यास|close graph|restore|allow this phone|वापस लें|ग्राफ़ बंद|अनुमति|हटा|मिटा|साफ़|साझा|भेज|निर्यात|पूर्ववत|जोड़ें|रद्द")

@Composable
internal fun VoicePanel(model: LabModel, audio: LabAudio, registry: VoiceActions, title: String,
                        back: () -> Unit, home: () -> Unit, settings: (() -> Unit)?) {
    if (registry.dialog != null) return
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
    val cue = LocalCue.current
    val module = settings == null
    val onHome = !module && model.page == LabPage.HOME && !model.settings
    val route = model.location
    val science = module && registry.science
    val location = if (module) title else route
    val examVisible = !module && !model.settings && model.page == LabPage.EXAM
    val stage = if (examVisible) exam.stage else null
    DisposableEffect(registry, location) {
        onDispose {
            session.submission.reset()
            session.pending = null
        }
    }
    val review = if (examVisible) reviewId(exam) else null
    LaunchedEffect(session.active, session.turn, location, stage, review, audio.playing, busy, model.quiet) {
        if (!session.active) return@LaunchedEffect
        if (model.quiet || session.turn >= (if (science) 48 else 30)) {
            session.stop(interrupted)
            return@LaunchedEffect
        }
        if (busy) {
            session.submission.reset()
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
        if (!session.active || busy || audio.playing || model.location != route) return@LaunchedEffect
        if (session.announced != location) {
            session.announced = location
            session.submission.reset()
            session.pending = null
            session.lastSpoken = ""
            if (!audio.touchExploration && audio.voice == VoiceState.AVAILABLE && model.page != LabPage.EXAM) {
                val guide = if (module) tr("Say help for options.", "विकल्पों के लिए मदद बोलें।") else when (model.page) {
                    LabPage.HOME -> tr("Say open science challenge or help.", "विज्ञान चुनौती खोलें या मदद बोलें।")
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
        session.note = if (session.submission.waiting) tr("Confirm submission or cancel", "जमा करने की पुष्टि करें या रद्द करें")
            else if (session.pending != null) tr("Confirm or cancel", "पुष्टि करें या रद्द करें")
            else tr("Listening", "सुन रहा है")
        if (session.pending != null) session.note = session.pending!!.label + tr(" · Confirm or cancel"," · पुष्टि करें या रद्द करें")
        fun miss() {
            cue(Cue.ERROR)
            session.submission.reset()
            session.pending = null
            if (++session.misses >= 2) session.stop(tr("No clear command. Move to a quieter place or use touch. Tap Hands-free to retry.",
                "कमांड साफ़ नहीं सुनी। शांत जगह या स्पर्श आज़माएँ। फिर बिना छुए दबाएँ।"))
            else { session.turn++; audio.read(retry) }
        }
        try {
            turns.begin { raw ->
                if (registry.dialog != null || !session.active || model.location != route || audio.playing || !view.hasWindowFocus() ||
                    exam.commandListening || exam.stage == Stage.LISTENING || engine.support() != VoiceSupport.READY) {
                    session.stop(interrupted)
                    return@begin
                }
                if (examVisible && (exam.stage != stage || reviewId(exam) != review)) {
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
                if (pending != null && pending !in snapshot) { miss(); return@begin }
                val choices = controls.filter { it.choice }.ifEmpty { controls }
                val submit = session.submission.consume(q, review.takeIf { pending == null })
                fun screen() = when {
                    module -> title + ". " + controls.joinToString(". ") { it.label }
                    model.settings -> title
                    else -> model.readback()
                }
                when {
                    q in listOf("stop listening", "pause listening", "सुनना रोकें", "सुनना बंद करो", "सुनना बंद करें") -> session.stop()
                    submit == SubmissionGate.Result.REQUEST -> {
                        cue(Cue.WARNING)
                        speak(context.getString(R.string.exam_submit_ask, exam.attempt?.unansweredCount() ?: 0) +
                            tr(" Say confirm submission or cancel.", " जमा करने की पुष्टि करें या रद्द करें बोलें।"))
                    }
                    submit == SubmissionGate.Result.ACCEPT -> {
                        if (exam.act { it.submit(true) } == Outcome.OK) cue(Cue.DONE)
                    }
                    submit == SubmissionGate.Result.CANCEL -> speak(tr("Cancelled", "रद्द किया"))
                    pending != null -> {
                        if (q in listOf("confirm", "पुष्टि करें") && pending in controls) {
                            pending.run()
                            if (pending.choice && !audio.touchExploration) speak(tr("Selected. ", "चुना। ") + pending.label)
                        }
                        else audio.read(tr("Cancelled", "रद्द किया"))
                    }
                    q in listOf("cancel", "रद्द करें") && examVisible && stage == Stage.CONFIRMING ->
                        exam.act { it.cancelDraft() }
                    q in listOf("where am i", "मैं कहाँ हूँ", "मैं कहां हूं") -> speak(title)
                    q in listOf("exit", "बाहर निकलें") && module -> home()
                    q in listOf("back", "go back", "वापस", "वापस जाओ") -> back()
                    q in listOf("home", "go home", "होम", "घर", "मुख्य पृष्ठ") -> if (!module && (model.settings || model.dirtyRain)) back() else home()
                    settings != null && q in listOf("settings", "open accessibility settings", "सुलभता सेटिंग खोलें", "open settings", "सेटिंग खोलें", "सेटिंग्स") -> settings()
                    q in listOf("speak slower", "धीरे बोलें", "धीरे बोलो") -> model.slowSpeech = true
                    q in listOf("stop speaking", "stop graph", "stop audio", "ग्राफ़ रोकें", "बोलना बंद करो") -> audio.stop()
                    q in listOf("read my answer", "मेरा उत्तर पढ़ें") && examVisible -> {
                        val a = exam.attempt
                        audio.read(a?.let { it.answerText(it.index, true) ?: it.answerText(it.index) } ?: tr("No answer", "उत्तर नहीं"))
                    }
                    q in listOf("repeat", "फिर से", "repeat instructions", "निर्देश दोहराएँ", "दोहराएँ", "दोहराओ") ->
                        audio.read(session.lastSpoken.ifBlank { screen() })
                    q in listOf("read this screen", "स्क्रीन पढ़ें", "read observations", "अवलोकन पढ़ें") -> speak(screen())
                    q in listOf("read instructions", "निर्देश पढ़ें", "read current value", "मान पढ़ें") ->
                        if (model.settings || science) speak(title) else (resolveVoice(q, controls)?.run ?: { speak(screen()) })()
                    q in listOf("help", "what can i say", "क्या बोलूँ", "list options", "मदद", "विकल्प बताओ", "विकल्प बताएँ") -> {
                        val options = choices.mapIndexed { i, a -> "${i+1}. ${a.label}" }.joinToString(". ")
                        val others = if (controls == choices) "" else controls.filterNot { it.choice }.joinToString(". ") { it.label }
                        val hint = if (review != null) tr("Say submit exam.", "परीक्षा जमा करें बोलें।") else ""
                        speak("$title. $hint $options. $others")
                    }
                    else -> {
                        val action = resolveVoice(q, snapshot)
                        if (action == null || action !in controls) { miss(); return@begin }
                        session.lastSpoken = ""
                        if (action.needsConfirmation(science) ||
                            (cautious.containsMatchIn(words(action.label)) && !(examVisible && action.choice))) {
                            session.pending = action
                            audio.read(action.label + tr(". Say confirm or cancel.", "। पुष्टि करें या रद्द करें।"))
                        } else {
                            action.run()
                            if (examVisible && stage == Stage.CONFIRMING && exam.stage == Stage.QUESTION &&
                                q in listOf("confirm", "पुष्टि करें", "confirm this answer")) {
                                cue(Cue.CONFIRM)
                                if (!audio.touchExploration) speak(tr("Answer saved. Say next or review.", "उत्तर सहेजा। अगला या समीक्षा बोलें।"))
                            }
                        }
                    }
                }
                if (session.active) { session.misses = 0; session.turn++ }
            }
            delay(10000)
            turns.cancel()
            miss()
        } finally { turns.cancel() }
    }
    CompositionLocalProvider(LocalActions provides null) {
        val activity = androidx.activity.compose.LocalActivity.current as? MainActivity
        if (session.active) LinkAction(tr("Stop listening", "सुनना बंद करें") + " · " + session.note) {
            turns.cancel()
            session.stop()
            audio.stop()
        } else {
            var directory by remember { mutableStateOf(false) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onHome) {
                    val other = if (model.language == AppLanguage.HINDI) AppLanguage.ENGLISH else AppLanguage.HINDI
                    LinkAction(other.nativeName) { activity?.switchLanguage(other) }
                }
                LinkAction(tr("Hands-free", "बिना छुए"), !busy) {
                    session.stop()
                    when (engine.support()) {
                        VoiceSupport.NEEDS_PERMISSION -> permission.launch(Manifest.permission.RECORD_AUDIO)
                        VoiceSupport.READY -> session.active = true
                        else -> session.stop(unavailable)
                    }
                }
                LinkAction(if (onHome) tr("Voice help","आवाज़ मदद") else tr("What can I say?", "क्या बोलूँ?")) { directory = !directory }
            }
            if (directory) {
                Body(tr("Say Help for current options, then Option one, Next, Back, Home or Stop listening. Commands pause during playback.",
                    "मौजूदा विकल्पों के लिए मदद बोलें। फिर विकल्प एक, अगला, वापस, होम या सुनना बंद करें बोलें। ऑडियो के दौरान सुनना रुकता है।"))
                Body(registry.snapshot().joinToString(" · ") { it.label })
                if (registry.recognizer != null) Body(tr("Offline English commands only. Say Help for numbered options. Dictation needs Android support.",
                    "केवल ऑफ़लाइन हिंदी कमांड। विकल्पों के लिए मदद बोलें। बोले हुए उत्तर के लिए Android का समर्थन चाहिए।"))
            }
            if (session.note.isNotEmpty()) Body(session.note)
        }
    }
}
