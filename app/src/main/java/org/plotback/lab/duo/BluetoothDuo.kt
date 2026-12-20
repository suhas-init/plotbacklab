package org.plotback.lab.duo

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.io.IOException
import java.util.UUID

/**
 * Bluetooth Classic RFCOMM transport for PlotBack Duo.
 *
 * Why RFCOMM: it is a reliable ordered byte stream available on every supported Android version
 * (minSdk 26), it needs no network, accounts or location, and the secure socket variants require
 * the two phones to be bonded (paired and encrypted) first, so the teacher pairs once in system
 * settings. Only already-bonded devices are listed, so the app never scans: it needs no scan,
 * advertise or location permission. API 31 and above need the BLUETOOTH_CONNECT runtime
 * permission; API 30 and below use the install-time BLUETOOTH permission. BLE GATT would need the
 * station to advertise and a custom framing layer for no benefit at these message sizes.
 * Not yet observed on real hardware. See docs/review/DUO_TEST_SCRIPT.md.
 */
internal class BluetoothDuo(private val context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val adapter: BluetoothAdapter? = context.getSystemService(BluetoothManager::class.java)?.adapter

    val supported get() = adapter != null &&
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)
    val enabled get() = adapter?.isEnabled == true
    val permitted get() = Build.VERSION.SDK_INT < 31 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    /** Bonded phones only. Explicit selection and confirmation happen in the UI. */
    @SuppressLint("MissingPermission")
    fun bonded(): List<BluetoothDevice> = if (!permitted || !enabled) emptyList() else
        runCatching { adapter!!.bondedDevices.toList().sortedBy { it.name ?: it.address } }.getOrDefault(emptyList())

    @SuppressLint("MissingPermission")
    fun peerName(device: BluetoothDevice?): String = runCatching { device?.name }.getOrNull() ?: "Unnamed phone"

    @SuppressLint("MissingPermission")
    fun nameOf(device: BluetoothDevice): String = runCatching { device.name }.getOrNull() ?: "Unnamed phone"

    private var server: BluetoothServerSocket? = null
    private var pending: BluetoothSocket? = null
    @Volatile private var closed = false

    /** Station: accept one connection at a time until [stop]. Each accept runs on its own thread. */
    @SuppressLint("MissingPermission")
    fun listen(onLink: (DuoLink, String) -> Unit, onError: (String) -> Unit) {
        if (!supported || !enabled || !permitted) { onError("Bluetooth is off or not allowed."); return }
        closed = false
        Thread({
            try {
                val box = adapter!!.listenUsingRfcommWithServiceRecord("PlotBack Duo", SERVICE)
                server = box
                while (!closed) {
                    val socket = box.accept()
                    main.post { if (!closed) onLink(SocketLink(socket, main), peerName(socket.remoteDevice)) else runCatching { socket.close() } }
                }
            } catch (e: IOException) {
                if (!closed) main.post { onError("The station stopped listening. Check Bluetooth and try again.") }
            } catch (e: SecurityException) {
                main.post { onError("Bluetooth permission was removed.") }
            }
        }, "duo-accept").start()
    }

    /** Learner: connect to the bonded phone the learner chose and confirmed. */
    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice, onLink: (DuoLink, String) -> Unit, onError: (String) -> Unit) {
        if (!permitted) { onError("Bluetooth permission is needed."); return }
        closed = false
        Thread({
            try {
                val socket = device.createRfcommSocketToServiceRecord(SERVICE)
                pending = socket
                socket.connect()
                main.post { if (!closed) onLink(SocketLink(socket, main), peerName(socket.remoteDevice)) else runCatching { socket.close() } }
            } catch (e: IOException) {
                if (!closed) main.post { onError("Could not reach that phone. Check that it is the camera station, is nearby and has Duo open.") }
            } catch (e: SecurityException) {
                main.post { onError("Bluetooth permission was removed.") }
            }
        }, "duo-connect").start()
    }

    fun stop() {
        closed = true
        runCatching { server?.close() }
        runCatching { pending?.close() }
        server = null
        pending = null
    }

    companion object {
        val SERVICE: UUID = UUID.fromString("eab3ae33-8ebe-4dc2-9b8d-247833cf102e")
    }
}

/** One connected socket: a reader thread posting complete lines to the main thread. Bounded line length. */
@SuppressLint("MissingPermission")
private class SocketLink(private val socket: BluetoothSocket, private val main: Handler) : DuoLink {
    override var onLine: (String) -> Unit = {}
    override var onDown: () -> Unit = {}
    override val peerName: String = runCatching { socket.remoteDevice.name }.getOrNull() ?: "paired phone"
    @Volatile private var open = true
    private val out = socket.outputStream

    init {
        Thread({
            val input = socket.inputStream
            val line = java.io.ByteArrayOutputStream()
            try {
                while (open) {
                    val b = input.read()
                    if (b < 0) break
                    if (b == '\n'.code) {
                        val text = line.toString(Charsets.UTF_8.name())
                        line.reset()
                        main.post { if (open) onLine(text) }
                    } else if (line.size() < MAX_LINE * 2) line.write(b)
                    else { line.reset(); main.post { if (open) onLine("") } }   // oversize line: delivered empty and rejected
                }
            } catch (_: IOException) {
            }
            main.post { if (open) { open = false; onDown() } }
        }, "duo-read").start()
    }

    override fun send(line: String): Boolean = synchronized(this) {
        if (!open) return false
        try { out.write((line + "\n").toByteArray(Charsets.UTF_8)); out.flush(); true } catch (_: IOException) { false }
    }

    override fun close() {
        open = false
        runCatching { socket.close() }
    }
}
