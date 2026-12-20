package org.plotback.lab

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import org.plotback.lab.domain.*
import org.plotback.lab.duo.*

/** Opens the Bluetooth transport lazily so JVM tests and phones without Bluetooth are unaffected. */
internal object DuoTransport {
    var factory: (android.content.Context) -> BluetoothDuo = { BluetoothDuo(it) }
}

@Composable
internal fun DuoLab(model: LabModel, audio: LabAudio, open: (LabPage) -> Unit) {
    val hub = model.duo
    val context = LocalContext.current
    DisposableEffect(Unit) {
        hub.cameraAllowed = {
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        }
        onDispose { hub.screenOpen = false }
    }
    Display("Two-phone pendulum")
    SourceLabel("Same app on both phones · Bluetooth only · no internet")
    when (hub.role) {
        DuoRole.NONE -> RoleChoice(model, hub)
        DuoRole.LEARNER -> LearnerView(model, hub, audio, open)
        DuoRole.STATION -> StationView(model, hub, audio)
    }
    Notice(hub.notice, hub.notice.contains("not") || hub.notice.contains("Could"))
}

@Composable
private fun RoleChoice(model: LabModel, hub: DuoHub) {
    Body("One phone stays still and watches the pendulum with its camera. The other phone is yours: it starts a run, " +
        "tells you when the camera is ready, and receives the timing. The camera station times every swing on its own clock " +
        "and sends only numbers. Pictures never leave the station phone.")
    Panel {
        Label("Before you start")
        Body("1. Pair the two phones once in Android Bluetooth settings.")
        Body("2. On the camera phone choose Camera station. On your phone choose Learner.")
    }
    Action("This phone is the learner's phone") { hub.chooseLearner() }
    Action("This phone is the camera station", false) { hub.chooseStation(model.camera) }
}

@Composable
private fun BluetoothGate(hub: DuoHub, content: @Composable (BluetoothDuo) -> Unit) {
    val context = LocalContext.current
    val bt = remember { DuoTransport.factory(context) }
    var permitted by remember { mutableStateOf(bt.permitted) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permitted = bt.permitted }
    DisposableEffect(Unit) { onDispose { } }
    when {
        !bt.supported -> Notice("This phone has no Bluetooth. Two-phone timing is not available. The single-phone path still works.", true)
        !permitted -> {
            Body("Duo needs permission to talk to your already paired phones. It does not search for devices or use your location.")
            Action("Allow nearby devices") { if (Build.VERSION.SDK_INT >= 31) ask.launch(Manifest.permission.BLUETOOTH_CONNECT) }
        }
        !bt.enabled -> {
            Notice("Bluetooth is off.", true)
            Action("Open Bluetooth settings") { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        }
        else -> content(bt)
    }
}

@Composable
private fun LearnerView(model: LabModel, hub: DuoHub, audio: LabAudio, open: (LabPage) -> Unit) {
    val controller = hub.controller ?: return
    val context = LocalContext.current
    var chosen by remember { mutableStateOf<android.bluetooth.BluetoothDevice?>(null) }
    var pairing by remember { mutableStateOf("") }
    LaunchedEffect(controller.phase, controller.link) {
        if (!model.quiet && controller.phase in setOf(RunPhase.READY, RunPhase.DONE, RunPhase.INTERRUPTED, RunPhase.FAILED)) {
            audio.read(controller.message)
        }
    }
    Notice(controller.statusLine, controller.phase == RunPhase.INTERRUPTED || controller.phase == RunPhase.FAILED)
    if (controller.link != Link.UP) {
        BluetoothGate(hub) { bt ->
            if (controller.link == Link.HANDSHAKE) {
                Notice("Connected. Waiting for the camera station to allow this phone.")
                LinkAction("Cancel") { hub.disconnect() }
            } else {
                Label("Choose the camera station")
                Body("Only phones you have already paired are listed.")
                val devices = remember(controller.link) { bt.bonded() }
                if (devices.isEmpty()) {
                    Body("No paired phones found. Pair the camera phone in Android Bluetooth settings, then return here.")
                    Action("Open Bluetooth settings", false) { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                }
                devices.forEach { device -> Action("Use ${bt.peerName(device)}", false) { chosen = device } }
                chosen?.let { device ->
                    ConfirmDialog("Connect to ${bt.peerName(device)}? It must be the camera station with Duo open.",
                        "Connect", { chosen = null }) {
                        chosen = null
                        pairing = "Connecting to ${bt.peerName(device)}."
                        bt.connect(device, { link, name -> pairing = ""; hub.attach(link, name) }, { error -> pairing = ""; hub.notice = error })
                    }
                }
                if (pairing.isNotEmpty()) Notice(pairing)
            }
        }
    } else {
        val fromFaulty = hub.returnToFaulty
        if (!fromFaulty && controller.phase.terminal && controller.phase != RunPhase.DONE) {
            Body("Length of the string, from pivot to the centre of the bob, in metres.")
            NumericEntry(hub.lengthDraft, "Length in metres", false, "m")
        }
        when (controller.phase) {
            RunPhase.NONE, RunPhase.CANCELLED, RunPhase.INTERRUPTED, RunPhase.FAILED -> {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Option("10 swings", hub.cycles == 10) { hub.cycles = 10 }
                    Option("3 swings, practice", hub.cycles == 3) { hub.cycles = 3 }
                }
                val length = if (fromFaulty) model.faulty.metres else Strict.decimal(hub.lengthDraft.text)
                Action("Start a run", enabled = length != null) {
                    hub.metres = length
                    audio.stop()
                    controller.startRun(hub.cycles)
                }
            }
            RunPhase.STARTING, RunPhase.ARMED -> {
                Body("Waiting for the camera to steady on the bob. Hold the bob still at rest.")
                Action("Cancel this run", false) { controller.cancelRun() }
            }
            RunPhase.READY -> {
                Display("Camera ready")
                Body("Press Go, then release the bob and let it swing. I will stay quiet while the camera times it.")
                Action("Go, then release the bob") { audio.stop(); controller.goRun() }
                Action("Cancel this run", false) { controller.cancelRun() }
            }
            RunPhase.GOING, RunPhase.TIMING -> {
                Body("Timing on the camera station. Let the bob swing.")
                Action("Cancel this run", false) { controller.cancelRun() }
            }
            RunPhase.CANCELLING -> Body("Cancelling.")
            RunPhase.DONE -> {
                val result = controller.results.last()
                Display("${result.cycles} swings")
                ReadingValue("${"%.2f".format(java.util.Locale.US, result.seconds)} s")
                Body("Timed on the camera station. One period is ${"%.2f".format(java.util.Locale.US, result.seconds / result.cycles)} seconds.")
                if (fromFaulty) {
                    Action("Use this timing in my investigation") {
                        val observation = hub.accept(result, model.faulty.metres)
                        if (observation != null && model.faulty.acceptExternal(result.seconds, result.cycles, Provenance.DUO)) {
                            hub.returnToFaulty = false
                            open(LabPage.FAULTY)
                        } else hub.notice = "Could not use this timing here. Open Find the faulty trial at the measure step."
                    }
                } else {
                    Action("Keep this timing in the list") { hub.accept(result, hub.metres) }
                }
                Action("Run again", false) { controller.startRun(hub.cycles) }
            }
        }
        if (hub.accepted.isNotEmpty()) {
            Panel {
                Label("Timings kept")
                hub.accepted.forEach { Body("${it.metres?.number()} metres · ${it.totalSeconds.twoDp()} seconds for ${it.cycles} swings · ${it.provenance.label}") }
            }
        }
        LinkAction("Disconnect") { hub.disconnect() }
    }
    if (controller.link == Link.DOWN && controller.message.contains("not used")) {
        Body("A broken connection cancels the run in progress. Reconnect, then start a new run.")
    }
    LinkAction("Change this phone's role") { hub.changeRole() }
    DuoTicks(hub)
}

@Composable
private fun StationView(model: LabModel, hub: DuoHub, audio: LabAudio) {
    val station = hub.station ?: return
    var listening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val context = LocalContext.current
    DisposableEffect(Unit) {
        hub.screenOpen = true
        onDispose { hub.screenOpen = false }
    }
    Notice(station.message)
    if (error.isNotEmpty()) Notice(error, true)
    BluetoothGate(hub) { bt ->
        DisposableEffect(listening) { onDispose { if (listening) bt.stop() } }
        if (!listening && !hub.connected) {
            Body("Keep this phone still on a table, facing the bob at rest, with a plain light background.")
            Action("Wait for the learner's phone") {
                listening = true; error = ""
                bt.listen({ link, name -> hub.attach(link, name) }, { message -> listening = false; error = message })
            }
        } else if (station.awaitingConfirm) {
            Label("Allow ${hub.peerName}?")
            Body("Only allow a phone that belongs to the learner you are working with.")
            Action("Allow this phone") { station.confirmPeer() }
            Action("Do not allow", false) { station.rejectPeer(); hub.disconnect(); listening = false }
        }
    }
    if (station.confirmed && station.link == Link.UP) {
        Label("Camera station · ${station.phase.lowercase()}")
        Body("The learner starts each run from their phone. This phone times the swings and sends numbers only.")
        CameraLab(model, audio)
    }
    LinkAction("Disconnect and stop waiting") { hub.disconnect(); listening = false }
    LinkAction("Change this phone's role") { hub.changeRole() }
    DuoTicks(hub)
}

/** Drives retries, silence detection and camera observation about once a second while this screen is shown. */
@Composable
private fun DuoTicks(hub: DuoHub) {
    LaunchedEffect(hub) {
        while (true) {
            delay(1000)
            hub.tick()
        }
    }
}
