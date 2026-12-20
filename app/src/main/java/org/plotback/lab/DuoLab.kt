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
import androidx.compose.ui.res.stringResource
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
    val cue = LocalCue.current
    var wasConnected by remember { mutableStateOf(false) }
    LaunchedEffect(hub.connected) {
        if (wasConnected && !hub.connected) {
            cue(Cue.DISCONNECTED)
            if (!audio.playing && !model.quiet && !audio.touchExploration)
                audio.read(tr("Connection ended", "संपर्क समाप्त"))
        }
        wasConnected = hub.connected
    }
    val context = LocalContext.current
    hub.savedLight?.let { doc ->
        Display(doc.title)
        Body(doc.summaryLine)
        Action(tr("Read comparison", "तुलना पढ़ें")) { audio.read(doc.summaryLine) }
        ExportAction(doc) { }
        Action(tr("Close comparison", "तुलना बंद करें"), false) { hub.savedLight = null }
        return
    }
    DisposableEffect(Unit) {
        hub.screenOpen = true
        hub.cameraAllowed = {
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        }
        onDispose { hub.screenOpen = false }
    }
    Display(stringResource(R.string.du_title))
    SourceLabel(stringResource(R.string.du_source))
    when (hub.role) {
        DuoRole.NONE -> RoleChoice(model, hub)
        DuoRole.LEARNER -> LearnerView(model, hub, audio, open)
        DuoRole.STATION -> StationView(model, hub, audio)
    }
    Notice(hub.notice, hub.notice.contains("not") || hub.notice.contains("Could"))
}

@Composable
private fun RoleChoice(model: LabModel, hub: DuoHub) {
    Body(stringResource(R.string.du_role_intro))
    Panel {
        Label(stringResource(R.string.du_before))
        Body(stringResource(R.string.du_step1))
        Body(stringResource(R.string.du_step2))
    }
    Action(stringResource(R.string.du_learner), focusKey = tx("This phone is the learner's phone")) { hub.chooseLearner() }
    Action(stringResource(R.string.du_station), false, focusKey = tx("This phone is the camera station")) { hub.chooseStation(model.camera) }
}

@Composable
private fun BluetoothGate(hub: DuoHub, content: @Composable (BluetoothDuo) -> Unit) {
    val context = LocalContext.current
    val bt = remember { DuoTransport.factory(context) }
    var permitted by remember { mutableStateOf(bt.permitted) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permitted = bt.permitted }
    DisposableEffect(Unit) { onDispose { } }
    when {
        !bt.supported -> Notice(stringResource(R.string.du_no_bt), true)
        !permitted -> {
            Body(stringResource(R.string.du_perm))
            Action(stringResource(R.string.du_allow_nearby), focusKey = tx("Allow nearby devices")) { if (Build.VERSION.SDK_INT >= 31) ask.launch(Manifest.permission.BLUETOOTH_CONNECT) }
        }
        !bt.enabled -> {
            Notice(stringResource(R.string.du_bt_off), true)
            Action(stringResource(R.string.du_open_bt), focusKey = tx("Open Bluetooth settings")) { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        }
        else -> content(bt)
    }
}

@Composable
private fun LearnerView(model: LabModel, hub: DuoHub, audio: LabAudio, open: (LabPage) -> Unit) {
    val resources = androidx.compose.ui.platform.LocalResources.current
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
                Notice(stringResource(R.string.du_connected_wait))
                LinkAction(stringResource(R.string.du_cancel)) { hub.disconnect() }
            } else {
                Label(stringResource(R.string.du_choose_station))
                Body(stringResource(R.string.du_only_paired))
                val devices = remember(controller.link) { bt.bonded() }
                if (devices.isEmpty()) {
                    Body(stringResource(R.string.du_none_paired))
                    Action(stringResource(R.string.du_open_bt), false, focusKey = tx("Open Bluetooth settings")) { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                }
                devices.forEach { device -> Action(stringResource(R.string.du_use_peer, bt.peerName(device)), false, focusKey = tx("Use %s", bt.peerName(device))) { chosen = device } }
                chosen?.let { device ->
                    ConfirmDialog(stringResource(R.string.du_connect_ask, bt.peerName(device)),
                        stringResource(R.string.du_connect), { chosen = null }) {
                        chosen = null
                        pairing = resources.getString(R.string.du_connecting, bt.peerName(device))
                        bt.connect(device, { link, name -> pairing = ""; hub.attach(link, name) }, { error -> pairing = ""; hub.notice = error })
                    }
                }
                if (pairing.isNotEmpty()) Notice(pairing)
            }
        }
    } else {
        val fromFaulty = hub.returnToFaulty
        val hand = hub.hand
        if (!fromFaulty && !controller.busy && !model.exam.inProgress && hub.light?.active != true && hand != null) {
            DuoSwitch(model, audio, hand, false)
            if (hand.invited || hand.active) {
                LinkAction(stringResource(R.string.du_disconnect)) { hub.disconnect() }
                DuoTicks(hub)
                return
            }
        }
        if (!fromFaulty && !controller.busy) DuoLightPanel(model, audio)
        if (!fromFaulty && controller.phase.terminal && controller.phase != RunPhase.DONE) {
            Body(stringResource(R.string.du_length_help))
            NumericEntry(hub.lengthDraft, stringResource(R.string.st_length_label), false, stringResource(R.string.st_unit_m))
        }
        when (controller.phase) {
            RunPhase.NONE, RunPhase.CANCELLED, RunPhase.INTERRUPTED, RunPhase.FAILED -> {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Option(stringResource(R.string.du_10), hub.cycles == 10) { hub.cycles = 10 }
                    Option(stringResource(R.string.du_3), hub.cycles == 3) { hub.cycles = 3 }
                }
                val length = if (fromFaulty) model.faulty.metres else Strict.decimal(hub.lengthDraft.text)
                Action(stringResource(R.string.du_start_run), enabled = length != null && hub.light?.active != true, focusKey = tx("Start a run")) {
                    hub.metres = length
                    audio.stop()
                    controller.startRun(hub.cycles)
                }
            }
            RunPhase.STARTING, RunPhase.ARMED -> {
                Body(stringResource(R.string.du_wait_cam))
                Action(stringResource(R.string.du_cancel_run), false, focusKey = tx("Cancel this run")) { controller.cancelRun() }
            }
            RunPhase.READY -> {
                Display(stringResource(R.string.du_cam_ready))
                Body(stringResource(R.string.du_press_go))
                Action(stringResource(R.string.du_go), focusKey = tx("Go, then release the bob")) { audio.stop(); controller.goRun() }
                Action(stringResource(R.string.du_cancel_run), false, focusKey = tx("Cancel this run")) { controller.cancelRun() }
            }
            RunPhase.GOING, RunPhase.TIMING -> {
                Body(stringResource(R.string.du_timing))
                Body(tr("Confirmed swings", "पुष्ट झूले") + " · " + controller.cyclesSoFar)
                Action(stringResource(R.string.du_cancel_run), false, focusKey = tx("Cancel this run")) { controller.cancelRun() }
            }
            RunPhase.CANCELLING -> Body(stringResource(R.string.du_cancelling))
            RunPhase.DONE -> {
                val result = controller.results.last()
                Display(stringResource(R.string.du_swings, result.cycles))
                ReadingValue(stringResource(R.string.du_s, "%.2f".format(java.util.Locale.US, result.seconds)))
                Body(stringResource(R.string.du_timed_on, "%.2f".format(java.util.Locale.US, result.seconds / result.cycles)))
                if (fromFaulty) {
                    Action(stringResource(R.string.du_use_timing), focusKey = tx("Use this timing in my investigation")) {
                        val observation = hub.accept(result, model.faulty.metres)
                        if (observation != null && model.faulty.acceptExternal(result.seconds, result.cycles, Provenance.DUO)) {
                            hub.returnToFaulty = false
                            open(LabPage.FAULTY)
                        } else hub.notice = resources.getString(R.string.du_could_not_use)
                    }
                } else {
                    Action(stringResource(R.string.du_keep_timing), focusKey = tx("Keep this timing in the list")) { hub.accept(result, hub.metres) }
                }
                Action(stringResource(R.string.du_run_again), false, focusKey = tx("Run again")) { controller.startRun(hub.cycles) }
            }
        }
        if (hub.accepted.isNotEmpty()) {
            Panel {
                Label(stringResource(R.string.du_kept))
                hub.accepted.forEach { Body(stringResource(R.string.du_kept_line, "${it.metres?.number()}", it.totalSeconds.twoDp(), "${it.cycles}", it.provenance.label)) }
            }
        }
        LinkAction(stringResource(R.string.du_disconnect)) { hub.disconnect() }
    }
    if (controller.link == Link.DOWN && controller.message.contains(tx("not used"))) {
        Body(stringResource(R.string.du_broken))
    }
    LinkAction(stringResource(R.string.du_change_role)) { hub.changeRole() }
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
            Body(stringResource(R.string.du_still))
            Action(stringResource(R.string.du_wait_learner), focusKey = tx("Wait for the learner's phone")) {
                listening = true; error = ""
                bt.listen({ link, name -> hub.attach(link, name) }, { message -> listening = false; error = message })
            }
        } else if (station.awaitingConfirm) {
            Label(stringResource(R.string.du_allow_ask, hub.peerName))
            Body(stringResource(R.string.du_allow_only))
            Action(stringResource(R.string.du_allow_phone), focusKey = tx("Allow this phone")) { station.confirmPeer() }
            Action(stringResource(R.string.du_do_not), false, focusKey = tx("Do not allow")) { station.rejectPeer(); hub.disconnect(); listening = false }
        }
    }
    if (station.confirmed && station.link == Link.UP) {
        Label(stringResource(R.string.du_cam_station, station.phase.lowercase()))
        Body(stringResource(R.string.du_station_help))
        val hand = hub.hand
        if (!model.exam.inProgress && station.phase == "IDLE" && !model.camera.active && hub.light?.active != true &&
            hand != null && (hand.invited || hand.active)) {
            DuoSwitch(model, audio, hand, true)
        } else {
            if (station.phase == "IDLE" && !model.camera.active) DuoLightPanel(model, audio)
            if (hub.light?.active != true) CameraLab(model, audio)
        }
    }
    LinkAction(stringResource(R.string.du_disc_stop)) { hub.disconnect(); listening = false }
    LinkAction(stringResource(R.string.du_change_role)) { hub.changeRole() }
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
