package org.plotback.lab

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import org.plotback.lab.duo.*
import java.util.concurrent.Executors

/** A hand can cover the rear lens without aiming at a small control. Never edits or marks a step. */
@Composable
internal fun HandPanel(audio: LabAudio, remote: HandLink? = null, move: (PageMove) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var running by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { denied = !it }
    val latest by rememberUpdatedState(move)
    val cue = LocalCue.current
    val instructions = tr("Aim the rear camera at a bright plain surface. When ready, cover the lens for half a second for next or one and a half for previous, then uncover. Shadows can trigger it.",
        "पिछला कैमरा रोशन सादी सतह की ओर रखें। तैयार होने पर अगले चरण के लिए आधा सेकंड या पिछले के लिए डेढ़ सेकंड लेंस ढकें और हटाएँ। छाया से भी चरण बदल सकता है।")
    val status = when {
        denied -> tr("Camera denied. Use buttons or allow it in Android settings.", "कैमरा अनुमति नहीं मिली। बटन चुनें या सेटिंग में अनुमति दें।")
        error -> tr("No usable camera signal. Reposition and retry.", "कैमरा संकेत नहीं मिला। दिशा बदलकर फिर कोशिश करें।")
        running && ready -> tr("Camera ready. Cover and release.", "कैमरा तैयार। ढकें और हटाएँ।")
        running -> tr("Calibrating. Uncover the lens and increase light.", "जाँच जारी है। लेंस खोलें और रोशनी बढ़ाएँ।")
        else -> ""
    }
    Body(instructions)
    if (status.isNotBlank()) Notice(status, error || denied)
    LaunchedEffect(status) {
        if (status.isNotBlank() && !audio.quiet && !audio.touchExploration) audio.read(status)
    }
    if (!running) {
        // Camera consent must be a deliberate local action, including after a remote request.
        CompositionLocalProvider(LocalActions provides null) {
            Action(tr("Start camera hand switch", "कैमरे से हाथ का नियंत्रण शुरू करें"), false) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
                    permission.launch(Manifest.permission.CAMERA)
                else {
                    denied = false
                    error = false
                    ready = false
                    running = true
                }
            }
        }
        return
    }
    Action(tr("Stop hand switch", "हाथ का नियंत्रण रोकें"), false) { running = false }
    LifecycleResumeEffect(Unit, lifecycleOwner = owner) {
        onPauseOrDispose { running = false; remote?.stop() }
    }
    var signal by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (running) {
            delay(2000)
            if (android.os.SystemClock.elapsedRealtime() - signal > 6000) {
                error = true
                running = false
            }
        }
    }
    DisposableEffect(owner) {
        val main = ContextCompat.getMainExecutor(context)
        val worker = Executors.newSingleThreadExecutor()
        val detector = CoverDetector()
        val stream = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        var provider: ProcessCameraProvider? = null
        var live = true
        fun failed() { if (live) { error = true; running = false } }
        stream.setAnalyzer(worker) { image ->
            try {
                val plane = image.planes.first()
                var total = 0
                var dark = 0
                for (i in 1..10) for (j in 1..10) {
                    val offset = (i * image.height / 11) * plane.rowStride + (j * image.width / 11) * plane.pixelStride
                    val y = plane.buffer.get(offset).toInt() and 255
                    total += y
                    if (y < 45) dark++
                }
                val event = detector.frame(image.imageInfo.timestamp / 1_000_000L, total / 100, dark)
                val calibrated = detector.ready
                main.execute {
                    if (live && running) {
                        signal = android.os.SystemClock.elapsedRealtime()
                        ready = calibrated
                        if (event != null) {
                            cue(Cue.SELECT)
                            latest(event)
                        }
                    }
                }
            } catch (_: RuntimeException) { main.execute { failed() } }
            finally { image.close() }
        }
        runCatching {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                if (live) runCatching {
                    val camera = future.get()
                    provider = camera
                    camera.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, stream)
                    remote?.allow()
                }.onFailure { failed() }
            }, main)
        }.onFailure { failed() }
        onDispose {
            live = false
            stream.clearAnalyzer()
            provider?.unbind(stream)
            worker.shutdown()
        }
    }
}

internal fun moveSheet(sheet: SheetSession, action: PageMove, audio: LabAudio) {
    if (sheet.stage != SheetStage.CHECKLIST) return
    val old = sheet.current
    sheet.go(old + if (action == PageMove.NEXT) 1 else -1)
    if (!audio.touchExploration && !audio.quiet)
        audio.read((if (sheet.current == old) tr("Boundary. ", "सीमा। ") else "") + sheet.speak(sheet.current))
}

@Composable
internal fun DuoSwitch(model: LabModel, audio: LabAudio, hand: HandLink, station: Boolean) {
    val sheet = model.sheet
    if (!station && sheet.stage != SheetStage.CHECKLIST) {
        Body(tr("For two-phone step navigation, first confirm a lab sheet on this phone.",
            "दो फ़ोन से चरण बदलने के लिए पहले इस फ़ोन पर चेकलिस्ट बनाएँ।"))
        return
    }
    DisposableEffect(hand) {
        if (!station) hand.move = { moveSheet(sheet, it, audio) }
        onDispose { hand.move = null; hand.stop() }
    }
    if (!hand.invited && !hand.active) {
        if (!station) CompositionLocalProvider(LocalActions provides null) {
            Action(tr("Request step control from station", "स्टेशन से चरण नियंत्रण माँगें"), false) { hand.invite() }
        }
        return
    }
    Panel {
        Label(tr("Remote worksheet steps", "दूसरे फ़ोन से चरण नियंत्रण"))
        Body(tr("Only next and previous events are shared. No video or worksheet text.",
            "केवल अगले और पिछले चरण के संकेत साझा होंगे। वीडियो और पाठ निजी रहेंगे।"))
        if (station) HandPanel(audio, hand, hand::emit)
        else {
            if (!hand.active) Notice(tr("Waiting for station permission", "स्टेशन की अनुमति की प्रतीक्षा"))
            Body(sheet.speak(sheet.current))
            PairActions(tr("Previous step", "पिछला चरण"), tr("Next step", "अगला चरण"),
                { moveSheet(sheet, PageMove.PREVIOUS, audio) }, { moveSheet(sheet, PageMove.NEXT, audio) })
        }
        Action(tr("End step control", "चरण नियंत्रण रोकें"), false) { hand.stop() }
    }
}
