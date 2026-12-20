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

internal fun cameraInstructions(page: LabPage) = if (page == LabPage.READER)
    "Point the rear camera at a flat, well-lit lab sheet with printed English instructions. Scans stay in memory."
else "Use a dark bob on a light thread against a bright plain wall. Support the phone, face the swing side-on and keep the bob still."

internal const val tableDirections = "Show only three upright lines in one column. June, July and August, once each. " +
    "On each line put the month, a whole number from 0 to 9999 and mm, separated by spaces. No title. Take two views."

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
        status = "Starting camera…"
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
            "Camera paused. Kept ${practice.periods.size} confirmed swings."
        } else if (mode == LabPage.CAMERA) "Stopped. Attempt excluded. Restart from zero with $goal swings."
            else "Capture stopped. Restart the camera to scan."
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
        status = "First reading saved. Reposition the phone slightly and capture again."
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
                status = "The two views disagree. First reading kept. Recapture the second view or start over."
            else -> {
                confirmedView = read
                status = "Both views agree. Check each number against the original before accepting."
            }
        }
    }

    fun summary() = when {
        lines.isNotEmpty() -> "Line ${line + 1} of ${lines.size}. ${lines[line]}"
        tableMode && confirmedView != null -> "$status " + requireNotNull(confirmedView).source.rows.joinToString(" ") {
            "${it.month}, ${it.mm} millimetres."
        }
        mode == LabPage.CAMERA && practiceMode && practice.periods.size == goal -> "Practice complete. $goal full swings counted."
        mode == LabPage.CAMERA && completed.isNotEmpty() -> "$goal swings took ${completed.sum().fmt()} seconds. " +
            "Mean period ${completed.average().fmt()} seconds."
        else -> status
    }
}

@Composable
private fun TableReview(state: CameraSession, audio: LabAudio, accept: (RainSource) -> Unit) {
    val second = requireNotNull(state.confirmedView)
    val first = requireNotNull(state.candidate)
    Label("Check the teacher table")
    Notice(state.status)
    Panel {
        second.source.rows.forEach { Body("${it.month} · ${it.mm} millimetres") }
    }
    Action("Read these values", false) { audio.read(state.summary()) }
    Body("Both scans can make the same mistake.")
    var details by remember { mutableStateOf(false) }
    Toggle("Show recognized lines", details) { details = it }
    if (details) {
        for ((i, read) in listOf(first, second).withIndex()) {
            Label("View ${i + 1}")
            read.originals.forEach { Body(it) }
            Action("Read view ${i + 1}", false) { audio.read(read.originals.joinToString(". ")) }
        }
    }
    Action("Use this table") { accept(second.source) }
    LinkAction("Start over") { audio.stop(); state.clearPage() }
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
        ConfirmDialog("Replace rainfall work, drafts and answers?", "Replace lesson", { replacing = null }) {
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
            state.status = if (it) state.directions else "Camera access is off. Use Android settings or the example."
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
    Display(if (table) "Scan a table" else page.title)
    if (!reader) SourceLabel("Live camera · Experimental")
    if (reader && state.lines.isNotEmpty()) {
        if (!table) Action(stringResource(R.string.sh_from_scan)) { audio.stop(); model.sheetFromScan() }
        if (state.candidate != null) Action("Use in Data Lab") { audio.stop(); state.useReaderTable() }
        ReadingPanel(state.lines, audio, state, model) { state.clearPage() }
        return
    }
    val result = !reader && (state.completed.isNotEmpty() ||
        state.practiceMode && state.practice.periods.size == state.goal)
    if (table) SourceLabel("Experimental · on-device text recognition")
    if (table && state.confirmedView != null) {
        TableReview(state, audio, ::use)
    } else if (result) {
        Label(if (state.practiceMode) "Practice complete" else "Timed result")
        Panel { StatusText(state.summary()) }
        if (state.practiceMode) {
            PracticeBreaks(state.practice)
            Action("New practice") { state.restartPractice() }
            LinkAction("Choose timed run") { state.chooseMotionMode(false) }
        } else {
            state.completed.forEachIndexed { i, t -> Body("Swing ${i + 1} · ${t.fmt()} seconds") }
            Action("New measurement") { state.completed = emptyList(); state.prepare(page) }
        }
    } else if (!state.active) {
        if (!reader) MotionSetup(state)
        if (state.status != state.directions && (!state.denied || state.status.startsWith("Open Android"))) {
            Notice(state.status, warning = !state.status.startsWith("First reading saved"))
        }
        Panel { Body(state.directions) }
        if (!granted) {
            if (state.denied) {
                Notice("Camera access is off. Allow access in Android settings.", true)
                Action("Android settings") {
                    val uri = android.net.Uri.fromParts("package", context.packageName, null)
                    val settings = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
                    if (runCatching { context.startActivity(settings) }.isFailure)
                        state.status = "Open Android settings, then Apps, PlotBack Lab and Permissions."
                }
            } else Action("Allow camera") { request.launch(Manifest.permission.CAMERA) }
        } else {
            val startLabel = when {
                table && state.candidate != null -> "Start second view"
                !reader && state.practiceMode && state.practice.periods.isNotEmpty() -> "Continue practice"
                else -> "Start camera"
            }
            Action(startLabel) {
                audio.stop()
                state.start()
            }
        }
        if (table && state.candidate != null) {
            LinkAction("Read first view") { audio.read(requireNotNull(state.candidate).originals.joinToString(". ")) }
            LinkAction("Start over") { audio.stop(); state.clearPage() }
        }
    } else {
        key(state.session) {
            Capture(reader, audio, state) { reason ->
                audio.stop()
                state.suspendCapture()
                if (reason != null) state.status = reason
            }
        }
        Action(if (!reader && state.practiceMode) "Pause practice" else "Stop camera", false) {
            audio.stop()
            state.suspendCapture()
        }
    }
    if (table) {
        if (model.dataStarted) LinkAction("Return to my lesson") { model.back() }
        Action("Use example table", false) { use(RainSource.example) }
    } else if (!granted) Action("Explore a data table", false) { model.navigate(LabPage.DATA) }
}

@Composable
private fun MotionSetup(state: CameraSession) {
    var restart by remember { mutableStateOf(false) }
    var newGoal by remember { mutableStateOf<Int?>(null) }
    Label("Choose a run")
    Column(Modifier.selectableGroup()) {
        Option("Timed run", !state.practiceMode) { state.chooseMotionMode(false) }
        Option("Camera practice", state.practiceMode) { state.chooseMotionMode(true) }
    }
    if (state.practiceMode) {
        Body("Keep confirmed swings through interruptions. Only the count is saved.")
        if (state.practice.periods.isNotEmpty()) {
            Body("${state.practice.periods.size} of ${state.goal} full swings kept.")
            LinkAction("Start practice from zero") { restart = true }
        }
    } else Body("Time one continuous run. An interruption requires a fresh attempt.")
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
    if (restart) ConfirmDialog("Clear the confirmed practice swings?", "Start from zero", {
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
    Toggle("Show recent interruptions", visible) { visible = it }
    if (visible) practice.breaks.forEach {
        Body("After ${it.count} confirmed swings. ${it.reason}")
    }
}

@Composable
internal fun ReadingPanel(lines: List<String>, audio: LabAudio, state: CameraSession = remember { CameraSession() },
                          model: LabModel? = null, clear: () -> Unit) {
    val index = state.line
    val selected = "Line ${index + 1} of ${lines.size}. ${lines[index]}"
    Panel {
        Label("Recognized text")
        Text(selected, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 23.sp, lineHeight = 32.sp)
        Action("Read line") { audio.read(selected) }
        PairActions("Previous line", "Next line", { audio.stop(); state.line = index - 1 },
            { audio.stop(); state.line = index + 1 }, index > 0, index < lines.lastIndex)
        Action("Continue from this line", false) { audio.read(lines.drop(index).joinToString("\n")) }
        Action("Read whole page", false) { audio.read(lines.joinToString("\n")) }
        if (model != null) Toggle("Slower speech", model.slowSpeech) { audio.stop(); model.slowSpeech = it }
        Action("Stop reading", false) { audio.stop() }
    }
    Body("Check numbers and equations against the original or an accessible electronic copy.")
    Action("Clear and scan again", false) { audio.stop(); clear() }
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
                        main.execute { if (live && state.active && state.session == token) failure = "Could not analyse camera frames." }
                    } finally {
                        frame.close()
                    }
                }
            }
            preview.controller = controller
            controller.bindToLifecycle(owner)
            val init = controller.initializationFuture
            init.addListener({
                if (live && token == state.session && runCatching { init.get() }.isFailure) failure = "Camera unavailable."
            }, main)
        } catch (_: RuntimeException) {
            failure = "Could not start the rear camera."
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
                reset("Reading timed out. Reframe and start again.")
            }
        }
    }
    LaunchedEffect(controller) {
        while (true) {
            delay(1000)
            if ((!reader || !ready) && SystemClock.elapsedRealtime() - lastFrame > 8000) {
                failure = "Camera signal unavailable. Close other camera apps and retry."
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
            busy -> "Reading page…"
            ready -> "Preview started. Centre the print and hold steady."
            else -> "Starting camera…"
        }
        SideEffect { state.status = status }
        StatusText(status)
        val capture = when {
            !state.tableMode -> "Scan and read"
            state.candidate == null -> "Capture first view"
            else -> "Capture second view"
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
                        main.execute { finish(null, "Could not take a picture. Try again.") }
                    }
                    override fun onCaptureSuccess(image: ImageProxy) {
                        still.recognize(image) { text, error -> main.execute { finish(text, error) } }
                    }
                })
            } catch (_: RuntimeException) {
                finish(null, "Camera unavailable. Try again.")
            }
        }
    } else {
        val count = tracking.periods.size
        val message = when {
            tracking.interrupted -> "Stopped after $count swings. ${tracking.message} " +
                "Attempt excluded. Let the bob rest and retry from zero."
            else -> "${tracking.message} $count of $goal swings confirmed."
        }
        SideEffect { state.status = message }
        val latestBreak = tracking.breaks.lastOrNull()
        Label(if (practiceMode) "Camera practice" else "Timed run")
        if (practiceMode && latestBreak != null && !tracking.running) {
            Notice("${latestBreak.reason} Kept ${latestBreak.count} confirmed swings. " +
                "Let the bob rest before continuing.", warning = true)
        }
        StatusText(message, announce = tracking.interrupted || tracking.ready)
        ReadingValue("$count of $goal")
        val action = when {
            tracking.interrupted -> "Retry from zero"
            tracking.running -> if (practiceMode) "Pause and recalibrate" else "Stop and recalibrate"
            practiceMode && (count > 0 || latestBreak != null) -> "Resume counting"
            practiceMode -> "Start counting"
            else -> "Start timing"
        }
        Action(action, enabled = tracking.interrupted || tracking.running || ready && tracking.ready) {
            audio.stop()
            when {
                tracking.interrupted -> state.start()
                tracking.running -> reset(if (practiceMode) null else "Stopped manually. Start a fresh attempt.")
                else -> tracking = trial.start()
            }
        }
        Action("Hear tracking status", false) { audio.read(message) }
        CameraPreview(preview)
        Body(if (practiceMode) "Practice counts swings. Use a timed run to measure the period."
            else "Check timing against a stopwatch. Interrupted attempts are excluded.")
    }
}

@Composable
private fun CameraPreview(preview: PreviewView) {
    AndroidView({ preview }, Modifier.fillMaxWidth().height(222.dp).clip(RoundedCornerShape(12.dp))
        .clearAndSetSemantics { contentDescription = "Rear camera preview" })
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
        val failure = "Could not read this image. Try a clearer view."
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
                        complete(null, "Too much text at once. Scan one section at a time.")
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
                    complete(page, "No text found. Reframe and try again.")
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
