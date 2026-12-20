package org.plotback.lab

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Size
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.delay
import org.plotback.lab.domain.*
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Picks the English or Hindi wording for text built outside a composable. Hindi is machine-drafted, not yet reviewed by a Hindi speaker. */
internal fun tr(en: String, hi: String) = if (Spoken.hindi) hi else en

private fun firstSavedNote() = tr("First reading saved. Reposition the phone slightly and capture again.", "पहला पठन सहेजा गया। फ़ोन को थोड़ा खिसकाएँ और फिर से लें।")
private fun settingsHint() = tr("Open Android settings, then Apps, PlotBack Lab and Permissions.", "Android सेटिंग्स खोलें, फिर ऐप्स, PlotBack Lab और अनुमतियाँ।")

internal fun cameraInstructions(page: LabPage) = if (page == LabPage.READER)
    tr("Point the rear camera at a flat, well-lit lab sheet with printed English instructions. Scans stay in memory.",
        "पिछले कैमरे को सपाट, अच्छी रोशनी वाली प्रयोग-पत्रक पर रखें जिस पर अंग्रेज़ी निर्देश छपे हों। स्कैन केवल मेमोरी में रहते हैं।")
else tr("Use a dark bob on a light thread against a bright plain wall. Support the phone, face the swing side-on and keep the bob still.",
    "हल्के धागे पर गहरा गोलक लें और पीछे चमकीली सादी दीवार रखें। फ़ोन को सहारा दें, झूले को बगल से देखें और गोलक को स्थिर रखें।")

internal val tableDirections get() = tr("Show only three upright lines in one column. June, July and August, once each. " +
    "On each line put the month, a whole number from 0 to 9999 and mm, separated by spaces. No title. Take two views.",
    "केवल तीन सीधी पंक्तियाँ एक स्तंभ में दिखाएँ: जून, जुलाई और अगस्त, एक-एक बार। हर पंक्ति में महीना, 0 से 9999 तक की पूर्ण संख्या और mm लिखें, बीच में खाली जगह रखें। कोई शीर्षक नहीं। दो दृश्य लें।")

class CameraSession {
    var active by mutableStateOf(false)
    var session by mutableIntStateOf(0)
    var goal by mutableIntStateOf(10)
    var practiceMode by mutableStateOf(false)
        private set
    var practice by mutableStateOf(Tracking())
        private set
    var status by mutableStateOf("")
    var lines by mutableStateOf<List<String>>(emptyList())
    var line by mutableIntStateOf(0)
    var denied by mutableStateOf(false)
    var completed by mutableStateOf<List<Double>>(emptyList())
    var tableMode by mutableStateOf(false)
    /** Two-phone station hooks: published by the live tracker, read by the Duo camera station. */
    var trackerReady by mutableStateOf(false)
    var trackerInterrupted by mutableStateOf(false)
    var trackerCount by mutableIntStateOf(0)
    var trackerRunning by mutableStateOf(false)
    var remoteStart by mutableIntStateOf(0)
    var candidate by mutableStateOf<TableRead?>(null)
        private set
    var confirmedView by mutableStateOf<TableRead?>(null)
        private set
    private var mode = LabPage.READER
    val directions get() = if (tableMode) tableDirections else cameraInstructions(mode)

    fun prepare(page: LabPage, table: Boolean = false) {
        mode = page
        tableMode = table
        status = directions
    }
    fun start() {
        session++
        active = true
        status = tr("Starting camera…", "कैमरा शुरू हो रहा है…")
        if (mode == LabPage.CAMERA) completed = emptyList()
    }
    fun chooseMotionMode(practice: Boolean) {
        if (active) return
        practiceMode = practice
        completed = emptyList()
        status = directions
    }
    fun recordMotion(token: Int, result: Tracking) {
        if (!active || token != session || mode != LabPage.CAMERA) return
        if (practiceMode) practice = result
        if (result.periods.size == goal && !result.interrupted) {
            if (!practiceMode) completed = result.periods
            active = false
        }
    }
    fun restartPractice() {
        practice = Tracking()
        status = directions
    }
    fun clearSession() {
        clearPage()
        completed = emptyList()
        restartPractice()
        practiceMode = false
        goal = 10
        prepare(LabPage.READER)
    }
    fun suspendCapture() {
        if (!active) return
        active = false
        session++
        status = if (mode == LabPage.CAMERA && practiceMode) {
            practice = practice.copy(running = false, ready = false)
            tr("Camera paused. Kept ${practice.periods.size} confirmed swings.", "कैमरा रुका। ${practice.periods.size} पुष्ट झूले रखे गए।")
        } else if (mode == LabPage.CAMERA) tr("Stopped. Attempt excluded. Restart from zero with $goal swings.", "रुका। प्रयास शामिल नहीं है। $goal झूलों के साथ शून्य से फिर शुरू करें।")
            else tr("Capture stopped. Restart the camera to scan.", "कैप्चर रुक गया। स्कैन करने के लिए कैमरा फिर शुरू करें।")
    }
    fun clearPage() {
        suspendCapture()
        candidate = null
        confirmedView = null
        lines = emptyList()
        line = 0
        status = directions
    }
    fun useReaderTable() {
        if (candidate == null) return
        tableMode = true
        lines = emptyList()
        line = 0
        status = firstSavedNote()
    }
    fun receive(token: Int, page: PrintedPage) {
        if (!active || token != session || mode != LabPage.READER) return
        active = false
        session++
        val check = checkTable(page)
        val read = check.candidate?.let { TableRead(it, page.text) }
        when {
            !tableMode -> {
                candidate = read
                lines = page.text
                line = 0
            }
            read == null -> status = check.guidance
            candidate == null -> {
                candidate = read
                useReaderTable()
            }
            candidate?.source != read.source ->
                status = tr("The two views disagree. First reading kept. Recapture the second view or start over.", "दोनों दृश्य मेल नहीं खाते। पहला पठन रखा गया है। दूसरा दृश्य फिर से लें या नए सिरे से शुरू करें।")
            else -> {
                confirmedView = read
                status = tr("Both views agree. Check each number against the original before accepting.", "दोनों दृश्य मेल खाते हैं। स्वीकार करने से पहले हर संख्या को मूल से मिलाएँ।")
            }
        }
    }

    fun summary() = when {
        lines.isNotEmpty() -> tr("Line ${line + 1} of ${lines.size}. ${lines[line]}", "पंक्ति ${line + 1} / ${lines.size}। ${lines[line]}")
        tableMode && confirmedView != null -> "$status " + requireNotNull(confirmedView).source.rows.joinToString(" ") {
            tr("${it.month}, ${it.mm} millimetres.", "${it.month}, ${it.mm} मिलीमीटर।")
        }
        mode == LabPage.CAMERA && practiceMode && practice.periods.size == goal -> tr("Practice complete. $goal full swings counted.", "अभ्यास पूरा। $goal पूरे झूले गिने गए।")
        mode == LabPage.CAMERA && completed.isNotEmpty() -> tr("$goal swings took ${completed.sum().fmt()} seconds. Mean period ${completed.average().fmt()} seconds.",
            "$goal झूलों में ${completed.sum().fmt()} सेकंड लगे। औसत आवर्तकाल ${completed.average().fmt()} सेकंड।")
        else -> status
    }
}

@Composable
private fun TableReview(state: CameraSession, audio: LabAudio, accept: (RainSource) -> Unit) {
    val second = requireNotNull(state.confirmedView)
    val first = requireNotNull(state.candidate)
    Label(tr("Check the teacher table", "शिक्षक की तालिका जाँचें"))
    Notice(state.status)
    Panel {
        second.source.rows.forEach { Body(tr("${it.month} · ${it.mm} millimetres", "${it.month} · ${it.mm} मिलीमीटर")) }
    }
    Action(tr("Read these values", "ये मान पढ़ें"), false) { audio.read(state.summary()) }
    Body(tr("Both scans can make the same mistake.", "दोनों स्कैन एक ही गलती कर सकते हैं।"))
    var details by remember { mutableStateOf(false) }
    Toggle(tr("Show recognized lines", "पहचानी गई पंक्तियाँ दिखाएँ"), details) { details = it }
    if (details) {
        for ((i, read) in listOf(first, second).withIndex()) {
            Label(tr("View ${i + 1}", "दृश्य ${i + 1}"))
            read.originals.forEach { Body(it) }
            Action(tr("Read view ${i + 1}", "दृश्य ${i + 1} पढ़ें"), false) { audio.read(read.originals.joinToString(". ")) }
        }
    }
    Action(tr("Use this table", "यह तालिका उपयोग करें")) { accept(second.source) }
    LinkAction(tr("Start over", "फिर से शुरू करें")) { audio.stop(); state.clearPage() }
}

@Composable
fun CameraLab(model: LabModel, audio: LabAudio) {
    val context = LocalContext.current
    val page = model.page
    val state = model.camera
    val reader = page == LabPage.READER
    val table = reader && state.tableMode
    var replacing by remember { mutableStateOf<RainSource?>(null) }
    fun use(source: RainSource) {
        audio.stop()
        if (model.dataStarted) replacing = source else model.importTable(source)
    }
    replacing?.let { source ->
        ConfirmDialog(tr("Replace rainfall work, drafts and answers?", "वर्षा का काम, मसौदे और उत्तर बदलें?"), tr("Replace lesson", "पाठ बदलें"), { replacing = null }) {
            replacing = null
            model.importTable(source)
        }
    }
    fun allowed() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(allowed()) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (model.page == page) {
            granted = it
            state.denied = !it
            state.status = if (it) state.directions else tr("Camera access is off. Use Android settings or the example.", "कैमरा अनुमति बंद है। Android सेटिंग्स या उदाहरण का उपयोग करें।")
        }
    }
    LifecycleResumeEffect(Unit) {
        granted = allowed()
        if (granted && state.denied) {
            state.denied = false
            state.status = state.directions
        }
        onPauseOrDispose { state.suspendCapture() }
    }
    Display(if (table) tr("Scan a table", "तालिका स्कैन करें") else pageTitle(page))
    if (!reader) SourceLabel(tr("Live camera · Experimental", "लाइव कैमरा · प्रयोगात्मक"))
    if (reader && state.lines.isNotEmpty()) {
        if (!table) Action(stringResource(R.string.sh_from_scan)) { audio.stop(); model.sheetFromScan() }
        if (state.candidate != null) Action(tr("Use in Data Lab", "डेटा लैब में उपयोग करें")) { audio.stop(); state.useReaderTable() }
        ReadingPanel(state.lines, audio, state, model) { state.clearPage() }
        return
    }
    val result = !reader && (state.completed.isNotEmpty() ||
        state.practiceMode && state.practice.periods.size == state.goal)
    if (table) SourceLabel(tr("Experimental · on-device text recognition", "प्रयोगात्मक · डिवाइस पर पाठ पहचान"))
    if (table && state.confirmedView != null) {
        TableReview(state, audio, ::use)
    } else if (result) {
        Label(if (state.practiceMode) tr("Practice complete", "अभ्यास पूरा") else tr("Timed result", "समयबद्ध परिणाम"))
        Panel { StatusText(state.summary()) }
        if (state.practiceMode) {
            PracticeBreaks(state.practice)
            Action(tr("New practice", "नया अभ्यास")) { state.restartPractice() }
            LinkAction(tr("Choose timed run", "समयबद्ध दौर चुनें")) { state.chooseMotionMode(false) }
        } else {
            state.completed.forEachIndexed { i, t -> Body(tr("Swing ${i + 1} · ${t.fmt()} seconds", "झूला ${i + 1} · ${t.fmt()} सेकंड")) }
            Action(tr("New measurement", "नया माप")) { state.completed = emptyList(); state.prepare(page) }
        }
    } else if (!state.active) {
        if (!reader) MotionSetup(state)
        if (state.status != state.directions && (!state.denied || state.status == settingsHint())) {
            Notice(state.status, warning = state.status != firstSavedNote())
        }
        Panel { Body(state.directions) }
        if (!granted) {
            if (state.denied) {
                Notice(tr("Camera access is off. Allow access in Android settings.", "कैमरा अनुमति बंद है। Android सेटिंग्स में अनुमति दें।"), true)
                Action(tr("Android settings", "Android सेटिंग्स")) {
                    val uri = android.net.Uri.fromParts("package", context.packageName, null)
                    val settings = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
                    if (runCatching { context.startActivity(settings) }.isFailure)
                        state.status = settingsHint()
                }
            } else Action(tr("Allow camera", "कैमरे की अनुमति दें")) { request.launch(Manifest.permission.CAMERA) }
        } else {
            val startLabel = when {
                table && state.candidate != null -> tr("Start second view", "दूसरा दृश्य शुरू करें")
                !reader && state.practiceMode && state.practice.periods.isNotEmpty() -> tr("Continue practice", "अभ्यास जारी रखें")
                else -> tr("Start camera", "कैमरा शुरू करें")
            }
            Action(startLabel) {
                audio.stop()
                state.start()
            }
        }
        if (table && state.candidate != null) {
            LinkAction(tr("Read first view", "पहला दृश्य पढ़ें")) { audio.read(requireNotNull(state.candidate).originals.joinToString(". ")) }
            LinkAction(tr("Start over", "फिर से शुरू करें")) { audio.stop(); state.clearPage() }
        }
    } else {
        key(state.session) {
            Capture(reader, audio, state) { reason ->
                audio.stop()
                state.suspendCapture()
                if (reason != null) state.status = reason
            }
        }
        Action(if (!reader && state.practiceMode) tr("Pause practice", "अभ्यास रोकें") else tr("Stop camera", "कैमरा बंद करें"), false) {
            audio.stop()
            state.suspendCapture()
        }
    }
    if (table) {
        if (model.dataStarted) LinkAction(tr("Return to my lesson", "मेरे पाठ पर लौटें")) { model.back() }
        Action(tr("Use example table", "उदाहरण तालिका उपयोग करें"), false) { use(RainSource.example) }
    } else if (!granted) Action(tr("Explore a data table", "डेटा तालिका देखें"), false) { model.navigate(LabPage.DATA) }
}

@Composable
private fun MotionSetup(state: CameraSession) {
    var restart by remember { mutableStateOf(false) }
    var newGoal by remember { mutableStateOf<Int?>(null) }
    Label(tr("Choose a run", "दौर चुनें"))
    Column(Modifier.selectableGroup()) {
        Option(tr("Timed run", "समयबद्ध दौर"), !state.practiceMode) { state.chooseMotionMode(false) }
        Option(tr("Camera practice", "कैमरा अभ्यास"), state.practiceMode) { state.chooseMotionMode(true) }
    }
    if (state.practiceMode) {
        Body(tr("Keep confirmed swings through interruptions. Only the count is saved.", "रुकावट के बाद भी पुष्ट झूले रखे जाते हैं। केवल गिनती सहेजी जाती है।"))
        if (state.practice.periods.isNotEmpty()) {
            Body("${state.practice.periods.size} of ${state.goal} full swings kept.")
            LinkAction(tr("Start practice from zero", "अभ्यास शून्य से शुरू करें")) { restart = true }
        }
    } else Body(tr("Time one continuous run. An interruption requires a fresh attempt.", "एक लगातार दौर का समय मापें। रुकावट आने पर नया प्रयास करना होगा।"))
    Column(Modifier.selectableGroup()) {
        for (goal in listOf(3, 10)) {
            Option("$goal swings", state.goal == goal) {
                if (state.goal != goal) {
                    if (state.practice.periods.isEmpty()) {
                        state.goal = goal
                        state.restartPractice()
                    } else {
                        newGoal = goal
                        restart = true
                    }
                }
            }
        }
    }
    if (restart) ConfirmDialog(tr("Clear the confirmed practice swings?", "पुष्ट अभ्यास झूले हटाएँ?"), tr("Start from zero", "शून्य से शुरू करें"), {
        restart = false
        newGoal = null
    }) {
        newGoal?.let { state.goal = it }
        newGoal = null
        restart = false
        state.restartPractice()
    }
}

@Composable
private fun PracticeBreaks(practice: Tracking) {
    if (practice.breaks.isEmpty()) return
    var visible by remember { mutableStateOf(false) }
    Toggle(tr("Show recent interruptions", "हाल की रुकावटें दिखाएँ"), visible) { visible = it }
    if (visible) practice.breaks.forEach {
        Body(tr("After ${it.count} confirmed swings. ${it.reason}", "${it.count} पुष्ट झूलों के बाद। ${it.reason}"))
    }
}

@Composable
internal fun ReadingPanel(lines: List<String>, audio: LabAudio, state: CameraSession = remember { CameraSession() },
                          model: LabModel? = null, clear: () -> Unit) {
    val index = state.line
    val selected = "Line ${index + 1} of ${lines.size}. ${lines[index]}"
    Panel {
        Label(tr("Recognized text", "पहचाना गया पाठ"))
        Text(selected, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 23.sp, lineHeight = 32.sp)
        Action(tr("Read line", "पंक्ति पढ़ें")) { audio.read(selected) }
        PairActions(tr("Previous line", "पिछली पंक्ति"), tr("Next line", "अगली पंक्ति"), { audio.stop(); state.line = index - 1 },
            { audio.stop(); state.line = index + 1 }, index > 0, index < lines.lastIndex)
        Action(tr("Continue from this line", "इस पंक्ति से आगे पढ़ें"), false) { audio.read(lines.drop(index).joinToString("\n")) }
        Action(tr("Read whole page", "पूरा पृष्ठ पढ़ें"), false) { audio.read(lines.joinToString("\n")) }
        if (model != null) Toggle(tr("Slower speech", "धीमी आवाज़"), model.slowSpeech) { audio.stop(); model.slowSpeech = it }
        Action(tr("Stop reading", "पढ़ना रोकें"), false) { audio.stop() }
    }
    Body(tr("Check numbers and equations against the original or an accessible electronic copy.", "संख्याओं और समीकरणों को मूल या सुलभ इलेक्ट्रॉनिक प्रति से मिलाएँ।"))
    Action(tr("Clear and scan again", "साफ़ करें और फिर स्कैन करें"), false) { audio.stop(); clear() }
}

@Composable
private fun Capture(
    reader: Boolean, audio: LabAudio, state: CameraSession,
    reset: (String?) -> Unit
) {
    val token = remember { state.session }
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val main = remember { ContextCompat.getMainExecutor(context) }
    val controller = remember { LifecycleCameraController(context) }
    val preview = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }
    val still = remember { StillReader() }
    val goal = state.goal
    val practiceMode = state.practiceMode
    val trial = remember { MotionTrial(goal, !reader && practiceMode, state.practice) }
    var tracking by remember { mutableStateOf(trial.snapshot()) }
    var handledStart by remember { mutableIntStateOf(state.remoteStart) }
    var failure by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var live by remember { mutableStateOf(true) }
    var lastFrame by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val stream = preview.previewStreamState
    DisposableEffect(controller) {
        val worker = Executors.newSingleThreadExecutor()
        val observer = androidx.lifecycle.Observer<PreviewView.StreamState> {
            ready = it == PreviewView.StreamState.STREAMING
        }
        stream.observe(owner, observer)
        try {
            controller.setEnabledUseCases(if (reader) CameraController.IMAGE_CAPTURE else CameraController.IMAGE_ANALYSIS)
            if (reader) {
                controller.imageCaptureResolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(ResolutionStrategy(Size(1600, 1200),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build()
            } else {
                val finder = TargetFinder()
                val pendingUpdate = AtomicBoolean(false)
                controller.setImageAnalysisAnalyzer(worker) { frame ->
                    try {
                        val plane = frame.planes.first()
                        val detection = finder.find(plane.buffer, frame.width, frame.height,
                            plane.rowStride, plane.pixelStride, frame.imageInfo.rotationDegrees)
                        trial.frame(frame.imageInfo.timestamp, detection)
                        if (pendingUpdate.compareAndSet(false, true)) {
                            main.execute {
                                pendingUpdate.set(false)
                                if (live && state.active && state.session == token) {
                                    lastFrame = SystemClock.elapsedRealtime()
                                    tracking = trial.snapshot()
                                    state.recordMotion(token, tracking)
                                }
                            }
                        }
                    } catch (_: RuntimeException) {
                        main.execute { if (live && state.active && state.session == token) failure = tr("Could not analyse camera frames.", "कैमरा फ़्रेम का विश्लेषण नहीं हो सका।") }
                    } finally {
                        frame.close()
                    }
                }
            }
            preview.controller = controller
            controller.bindToLifecycle(owner)
            val init = controller.initializationFuture
            init.addListener({
                if (live && token == state.session && runCatching { init.get() }.isFailure) failure = tr("Camera unavailable.", "कैमरा उपलब्ध नहीं है।")
            }, main)
        } catch (_: RuntimeException) {
            failure = tr("Could not start the rear camera.", "पिछला कैमरा शुरू नहीं हो सका।")
        }
        onDispose {
            live = false
            still.close()
            stream.removeObserver(observer)
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            preview.controller = null
            worker.shutdown()
        }
    }
    if (!reader) {
        SideEffect {
            state.trackerReady = ready && tracking.ready && !tracking.running
            state.trackerCount = tracking.periods.size
            state.trackerRunning = tracking.running
            state.trackerInterrupted = tracking.interrupted
        }
        DisposableEffect(Unit) {
            onDispose {
                state.trackerReady = false
                state.trackerRunning = false
            }
        }
        LaunchedEffect(state.remoteStart) {
            if (state.remoteStart > handledStart) {
                handledStart = state.remoteStart
                if (!practiceMode && ready && tracking.ready) tracking = trial.start()
            }
        }
    }
    LaunchedEffect(busy) {
        if (busy) {
            delay(12000)
            if (busy && live && token == state.session) {
                still.close()
                reset(tr("Reading timed out. Reframe and start again.", "पठन का समय समाप्त हुआ। फ़्रेम ठीक करें और फिर शुरू करें।"))
            }
        }
    }
    LaunchedEffect(controller) {
        while (true) {
            delay(1000)
            if ((!reader || !ready) && SystemClock.elapsedRealtime() - lastFrame > 8000) {
                failure = tr("Camera signal unavailable. Close other camera apps and retry.", "कैमरा संकेत उपलब्ध नहीं है। अन्य कैमरा ऐप बंद करके फिर प्रयास करें।")
                break
            }
        }
    }
    if (failure != null) {
        LaunchedEffect(failure) { reset(failure) }
        StatusText(requireNotNull(failure))
        return
    }
    if (reader) {
        CameraPreview(preview)
        val status = when {
            busy -> tr("Reading page…", "पृष्ठ पढ़ा जा रहा है…")
            ready -> tr("Preview started. Centre the print and hold steady.", "प्रीव्यू शुरू हुआ। छपाई को बीच में रखें और स्थिर पकड़ें।")
            else -> tr("Starting camera…", "कैमरा शुरू हो रहा है…")
        }
        SideEffect { state.status = status }
        StatusText(status)
        val capture = when {
            !state.tableMode -> tr("Scan and read", "स्कैन करें और पढ़ें")
            state.candidate == null -> tr("Capture first view", "पहला दृश्य लें")
            else -> tr("Capture second view", "दूसरा दृश्य लें")
        }
        Action(capture, enabled = ready && !busy) {
            if (busy || state.session != token || !state.active) return@Action
            audio.stop()
            busy = true
            fun finish(page: PrintedPage?, message: String) {
                if (!live || !busy || !state.active || token != state.session) return
                busy = false
                audio.stop()
                if (page == null || page.lines.isEmpty()) {
                    failure = message
                } else {
                    state.receive(token, page)
                }
            }
            try {
                controller.takePicture(Dispatchers.Default.asExecutor(), object : ImageCapture.OnImageCapturedCallback() {
                    override fun onError(exception: ImageCaptureException) {
                        main.execute { finish(null, tr("Could not take a picture. Try again.", "चित्र नहीं लिया जा सका। फिर प्रयास करें।")) }
                    }
                    override fun onCaptureSuccess(image: ImageProxy) {
                        still.recognize(image) { text, error -> main.execute { finish(text, error) } }
                    }
                })
            } catch (_: RuntimeException) {
                finish(null, tr("Camera unavailable. Try again.", "कैमरा उपलब्ध नहीं है। फिर प्रयास करें।"))
            }
        }
    } else {
        val count = tracking.periods.size
        val guide = trackingGuide(tracking.message, goal)
        val message = when {
            tracking.interrupted -> tr("Stopped after $count swings. $guide Attempt excluded. Let the bob rest and retry from zero.",
                "$count झूलों के बाद रुका। $guide प्रयास शामिल नहीं है। गोलक को स्थिर होने दें और शून्य से फिर प्रयास करें।")
            else -> tr("$guide $count of $goal swings confirmed.", "$guide $goal में से $count झूले पुष्ट हुए।")
        }
        SideEffect { state.status = message }
        val latestBreak = tracking.breaks.lastOrNull()
        Label(if (practiceMode) tr("Camera practice", "कैमरा अभ्यास") else tr("Timed run", "समयबद्ध दौर"))
        if (practiceMode && latestBreak != null && !tracking.running) {
            Notice(tr("${latestBreak.reason} Kept ${latestBreak.count} confirmed swings. Let the bob rest before continuing.",
                "${latestBreak.reason} ${latestBreak.count} पुष्ट झूले रखे गए। आगे बढ़ने से पहले गोलक को स्थिर होने दें।"), warning = true)
        }
        val cue = LocalCue.current
        var lastCue by remember { mutableLongStateOf(-3000L) }
        var announced by remember { mutableStateOf("") }
        LaunchedEffect(guide, tracking.interrupted, tracking.ready) {
            if (!tracking.interrupted && !tracking.ready) delay(350)
            delay((2000L - (SystemClock.elapsedRealtime() - lastCue)).coerceAtLeast(0))
            lastCue = SystemClock.elapsedRealtime()
            announced = guide
            if (tracking.interrupted) cue(Cue.LOST) else if (tracking.ready) cue(Cue.CONFIRM)
            if (!audio.playing && !audio.touchExploration && !audio.quiet && audio.voice == VoiceState.AVAILABLE &&
                (!tracking.running || count == 0)) audio.read(message)
        }
        StatusText(message, announce = announced == guide && !tracking.running)
        ReadingValue(tr("$count of $goal", "$count / $goal"))
        val action = when {
            tracking.interrupted -> tr("Retry from zero", "शून्य से फिर प्रयास करें")
            tracking.running -> if (practiceMode) tr("Pause and recalibrate", "रोकें और फिर से कैलिब्रेट करें") else tr("Stop and recalibrate", "रोकें और फिर से कैलिब्रेट करें")
            practiceMode && (count > 0 || latestBreak != null) -> tr("Resume counting", "गिनती फिर शुरू करें")
            practiceMode -> tr("Start counting", "गिनती शुरू करें")
            else -> tr("Start timing", "समय मापना शुरू करें")
        }
        Action(action, enabled = tracking.interrupted || tracking.running || ready && tracking.ready) {
            audio.stop()
            when {
                tracking.interrupted -> state.start()
                tracking.running -> reset(if (practiceMode) null else tr("Stopped manually. Start a fresh attempt.", "हाथ से रोका गया। नया प्रयास शुरू करें।"))
                else -> tracking = trial.start()
            }
        }
        Action(tr("Hear tracking status", "ट्रैकिंग स्थिति सुनें"), false) { audio.read(message) }
        CameraPreview(preview)
        Body(if (practiceMode) tr("Practice counts swings. Use a timed run to measure the period.", "अभ्यास में झूले गिने जाते हैं। आवर्तकाल मापने के लिए समयबद्ध दौर चुनें।")
            else tr("Check timing against a stopwatch. Interrupted attempts are excluded.", "समय को स्टॉपवॉच से मिलाएँ। रुकावट वाले प्रयास शामिल नहीं होते।"))
    }
}

@Composable
private fun CameraPreview(preview: PreviewView) {
    AndroidView({ preview }, Modifier.fillMaxWidth().height(222.dp).clip(RoundedCornerShape(12.dp))
        .clearAndSetSemantics { contentDescription = tr("Rear camera preview", "पिछले कैमरे का प्रीव्यू") })
}
/** One still at a time. CameraX owns the proxy until the worker has copied its pixels. */
private class StillReader : AutoCloseable {
    private val closed = java.util.concurrent.atomic.AtomicBoolean(false)
    private val current = java.util.concurrent.atomic.AtomicReference<com.google.mlkit.vision.text.TextRecognizer?>()

    override fun close() {
        closed.set(true)
        current.getAndSet(null)?.close()
    }

    fun recognize(image: ImageProxy, complete: (PrintedPage?, String) -> Unit) {
        val failure = tr("Could not read this image. Try a clearer view.", "यह चित्र पढ़ा नहीं जा सका। अधिक स्पष्ट दृश्य आज़माएँ।")
        val rotation: Int
        val bitmap: android.graphics.Bitmap
        try {
            if (closed.get()) return
            rotation = image.imageInfo.rotationDegrees
            bitmap = image.toBitmap()
        } catch (_: RuntimeException) {
            complete(null, failure)
            return
        } finally {
            image.close()
        }
        if (closed.get()) return
        try {
            val engine = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            current.set(engine)
            if (closed.get()) {
                close()
                return
            }
            val input = InputImage.fromBitmap(bitmap, rotation)
            engine.process(input).addOnCompleteListener(Dispatchers.Default.asExecutor()) { task ->
                if (current.compareAndSet(engine, null)) engine.close()
                if (closed.get()) return@addOnCompleteListener
                if (!task.isSuccessful) {
                    complete(null, failure)
                    return@addOnCompleteListener
                }
                try {
                    val lines = task.result.textBlocks.flatMap { it.lines }.filter { it.text.isNotBlank() }
                    if (lines.size > 200 || lines.sumOf { it.text.length } > 16000) {
                        complete(null, tr("Too much text at once. Scan one section at a time.", "एक साथ बहुत अधिक पाठ है। एक बार में एक भाग स्कैन करें।"))
                        return@addOnCompleteListener
                    }
                    val rows = lines.map { line ->
                        val bounds = line.boundingBox ?: android.graphics.Rect()
                        val boxes = line.elements.mapNotNull { it.boundingBox }.sortedBy { it.left }
                        val gap = boxes.zipWithNext().maxOfOrNull { (a, b) -> b.left - a.right } ?: 0
                        PrintedLine(line.text, bounds.left, bounds.top, bounds.right, bounds.bottom, line.angle, gap)
                    }
                    val turned = rotation == 90 || rotation == 270
                    val page = PrintedPage(if (turned) bitmap.height else bitmap.width,
                        if (turned) bitmap.width else bitmap.height, rotation, rows)
                    complete(page, tr("No text found. Reframe and try again.", "कोई पाठ नहीं मिला। फ़्रेम ठीक करके फिर प्रयास करें।"))
                } catch (_: RuntimeException) {
                    complete(null, failure)
                }
            }
        } catch (_: RuntimeException) {
            close()
            complete(null, failure)
        }
    }
}

@Composable
private fun StatusText(message: String, announce: Boolean = true) {
    val modifier = if (announce) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
    Text(message, modifier, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
}

private fun trackingGuide(message: String, goal: Int): String {
    if (!Spoken.hindi) return message
    return when {
        message.startsWith("Target centered") -> "गोलक बीच में स्थिर है। अंशांकन पूरा। $goal झूले माप सकते हैं।"
        message.startsWith("Bob detected") -> "गोलक दिखा। स्थिर रखें।"
        message.startsWith("Bob too small") -> "गोलक छोटा दिखता है। कैमरा पास लाएँ।"
        message.startsWith("Bob too large") -> "कैमरा दूर ले जाएँ।"
        message.startsWith("Object on the left") -> "कैमरा बाईं ओर घुमाएँ।"
        message.startsWith("Object on the right") -> "कैमरा दाईं ओर घुमाएँ।"
        message.startsWith("Object near the top") -> "कैमरा ऊपर घुमाएँ।"
        message.startsWith("Object near the bottom") -> "कैमरा नीचे घुमाएँ।"
        message.startsWith("Release gently") -> "धीरे से छोड़ें। दोनों छोर दिखने चाहिए।"
        message.startsWith("Hold the object") -> "गोलक को विराम की स्थिति में स्थिर रखें।"
        message.startsWith("Frame timing") -> "फ़्रेम का समय बाधित हुआ।"
        message.startsWith("Bring a dark") -> "गहरा गोलक नहीं दिख रहा।"
        message.startsWith("Keep just") -> "केवल एक गहरी वस्तु दिखाएँ।"
        message.startsWith("Use a brighter") -> "सादा और उजला पर्दा लगाएँ।"
        else -> message
    }
}
