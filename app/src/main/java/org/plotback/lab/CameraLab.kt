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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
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

internal fun cameraInstructions(page: LabPage) = if (page == LabPage.READER)
    "Point the rear camera at a flat, well-lit lab sheet with printed English instructions. Scans stay in memory."
else "Use a dark bob on a light thread against a bright plain wall. Support the phone, face the swing side-on and keep the bob still to begin."

class CameraSession {
    var active by mutableStateOf(false)
    var session by mutableIntStateOf(0)
    var goal by mutableIntStateOf(10)
    var status by mutableStateOf("")
    var lines by mutableStateOf<List<String>>(emptyList())
    var line by mutableIntStateOf(0)
    var denied by mutableStateOf(false)
    var completed by mutableStateOf<List<Double>>(emptyList())
    private var mode = LabPage.READER

    fun prepare(page: LabPage) {
        mode = page
        status = cameraInstructions(page)
    }
    fun start() {
        session++
        active = true
        status = "Starting camera…"
        if (mode == LabPage.CAMERA) completed = emptyList()
    }
    fun suspendCapture() {
        if (!active) return
        active = false
        session++
        status = if (mode == LabPage.CAMERA) "Stopped. Attempt excluded. Restart from zero with $goal swings."
            else "Capture stopped. Restart the camera to scan."
    }
    fun clearPage() {
        lines = emptyList()
        line = 0
        status = cameraInstructions(mode)
    }
    fun summary() = when {
        lines.isNotEmpty() -> "Line ${line + 1} of ${lines.size}. ${lines[line]}"
        mode == LabPage.CAMERA && completed.isNotEmpty() -> "$goal swings took ${completed.sum().fmt()} seconds. " +
            "Mean period ${completed.average().fmt()} seconds."
        else -> status
    }
}

@Composable
fun CameraLab(model: LabModel, audio: LabAudio) {
    val context = LocalContext.current
    val page = model.page
    val state = model.camera
    val reader = page == LabPage.READER
    fun allowed() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(allowed()) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        state.denied = !it
        state.status = if (it) cameraInstructions(page) else "Camera access is off. Choose Android settings or use an example."
    }
    LifecycleResumeEffect(Unit) {
        granted = allowed()
        onPauseOrDispose { state.suspendCapture() }
    }
    Display(page.title)
    if (reader && state.lines.isNotEmpty()) {
        ReadingPanel(state.lines, audio, state, model) { state.clearPage() }
        return
    }
    if (!reader && state.completed.isNotEmpty()) {
        Label("Experimental result")
        Body(state.summary())
        state.completed.forEachIndexed { i, t -> Body("Swing ${i + 1} · ${t.fmt()} seconds") }
        Action("New measurement") { state.completed = emptyList(); state.prepare(page) }
        return
    }
    if (!state.active) Body(cameraInstructions(page))
    if (!granted) {
        if (state.denied) {
            Notice("Camera access is off. Allow access in Android settings.", true)
            Action("Android settings") {
                val uri = android.net.Uri.fromParts("package", context.packageName, null)
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
            }
        } else Action("Allow camera") { request.launch(Manifest.permission.CAMERA) }
        Action("Explore a data table", false) { model.navigate(LabPage.DATA) }
        return
    }
    if (!state.active) {
        if (state.status != cameraInstructions(page)) Notice(state.status)
        Action("Start camera") { audio.stop(); state.start() }
    } else {
        key(state.session, state.goal) {
            Capture(reader, audio, state, state.goal, { state.goal = it; state.start() }, {
                state.lines = it
                state.line = 0
                state.active = false
            }) { reason ->
                state.suspendCapture()
                if (reason != null) state.status = reason
            }
        }
        Action("Stop camera", false) { audio.stop(); state.suspendCapture() }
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
    reader: Boolean, audio: LabAudio, state: CameraSession, goal: Int, changeGoal: (Int) -> Unit,
    result: (List<String>) -> Unit, reset: (String?) -> Unit
) {
    val token = state.session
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
    val trial = remember { MotionTrial(goal) }
    var tracking by remember { mutableStateOf(Tracking()) }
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
                controller.setImageAnalysisAnalyzer(worker) { frame ->
                    try {
                        val plane = frame.planes.first()
                        val detection = finder.find(plane.buffer, frame.width, frame.height,
                            plane.rowStride, plane.pixelStride, frame.imageInfo.rotationDegrees)
                        val next = trial.frame(frame.imageInfo.timestamp, detection)
                        main.execute {
                            if (live && state.session == token) {
                                lastFrame = SystemClock.elapsedRealtime()
                                tracking = next
                                if (next.periods.size == goal) {
                                    state.completed = next.periods
                                    state.active = false
                                }
                            }
                        }
                    } catch (_: RuntimeException) {
                        main.execute { if (live && state.session == token) failure = "Could not analyse camera frames." }
                    } finally {
                        frame.close()
                    }
                }
            }
            preview.controller = controller
            controller.bindToLifecycle(owner)
            val init = controller.initializationFuture
            init.addListener({
                if (live && runCatching { init.get() }.isFailure) failure = "Camera unavailable."
            }, main)
        } catch (_: RuntimeException) {
            failure = "Could not start the rear camera."
        }
        onDispose {
            live = false
            stream.removeObserver(observer)
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            preview.controller = null
            worker.shutdown()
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
        SideEffect { state.status = requireNotNull(failure) }
        StatusText(requireNotNull(failure))
        Action("Retry camera") { reset(null) }
        return
    }
    AndroidView({ preview }, Modifier.fillMaxWidth().height(222.dp).clip(RoundedCornerShape(20.dp))
        .clearAndSetSemantics { contentDescription = "Rear camera preview" })
    if (reader) {
        val status = when {
            busy -> "Reading page…"
            ready -> "Preview started. Centre the print and hold steady."
            else -> "Starting camera…"
        }
        SideEffect { state.status = status }
        StatusText(status)
        Action("Scan and read", enabled = ready && !busy) {
            if (busy) return@Action
            audio.stop()
            busy = true
            fun finish(lines: List<String>?, message: String) {
                if (!live || !state.active || token != state.session) return
                busy = false
                if (lines.isNullOrEmpty()) {
                    failure = message
                } else {
                    result(lines)
                }
            }
            try {
                controller.takePicture(Dispatchers.Default.asExecutor(), object : ImageCapture.OnImageCapturedCallback() {
                    override fun onError(exception: ImageCaptureException) {
                        main.execute { finish(null, "Could not take a picture. Try again.") }
                    }
                    override fun onCaptureSuccess(image: ImageProxy) {
                        recognize(image) { text, error -> main.execute { finish(text, error) } }
                    }
                })
            } catch (_: RuntimeException) {
                finish(null, "Camera unavailable. Try again.")
            }
        }
    } else {
        val count = tracking.periods.size
        val complete = count == goal
        val message = when {
            complete -> "$goal swings took ${tracking.periods.sum().fmt()} seconds. " +
                "Mean period ${tracking.periods.average().fmt()} seconds."
            tracking.interrupted -> "Stopped after $count swings. ${tracking.message} " +
                "Attempt excluded. Let the bob rest and retry from zero."
            else -> "${tracking.message} $count of $goal swings."
        }
        SideEffect { state.status = message }
        StatusText(message)
        val action = when {
            tracking.interrupted -> "Retry from zero"
            complete -> "New measurement"
            tracking.running -> "Stop and recalibrate"
            else -> "Start timing"
        }
        Action(action, enabled = tracking.interrupted || complete || tracking.running || ready && tracking.ready) {
            audio.stop()
            when {
                complete -> reset(null)
                tracking.interrupted -> state.start()
                tracking.running -> reset("Stopped manually. Start a fresh attempt.")
                else -> tracking = trial.start()
            }
        }
        Action("Hear tracking status", false) { audio.read(message) }
        if (complete) {
            tracking.periods.forEachIndexed { i, seconds -> Body("Swing ${i + 1} · ${seconds.fmt()} seconds") }
        } else if (!tracking.running && !tracking.interrupted) {
            Action(if (goal == 10) "Use 3 swings" else "Use 10 swings", false) {
                changeGoal(if (goal == 10) 3 else 10)
            }
        }
        Body("Experimental timing. Keep the phone fixed. Compare the result with a stopwatch.")
    }
}

private fun recognize(image: ImageProxy, complete: (List<String>?, String) -> Unit) {
    val failure = "Could not read this image. Try a clearer view."
    try {
        val bitmap = image.toBitmap()
        val input = InputImage.fromBitmap(bitmap, image.imageInfo.rotationDegrees)
        val engine = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        engine.process(input).addOnCompleteListener { task ->
            engine.close()
            if (task.isSuccessful) {
                val lines = task.result.text.lines().map(String::trim).filter(String::isNotEmpty)
                complete(lines, "No text found. Move closer or improve the lighting.")
            } else complete(null, failure)
        }
    } catch (_: RuntimeException) {
        complete(null, failure)
    } finally {
        image.close()
    }
}

@Composable
private fun StatusText(message: String) {
    Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 18.sp, lineHeight = 25.sp)
}
