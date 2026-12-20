package org.plotback.lab

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import org.json.JSONObject
import org.plotback.lab.examcorner.Fail
import org.plotback.lab.examcorner.Recognizer
import org.plotback.lab.examcorner.VoiceSupport
import org.vosk.Model
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File
import java.util.concurrent.Executors

internal fun bundledCommands(context: Context, hindi: Boolean): Recognizer? {
    val folder = if (hindi) "model-hi" else "model-en-us"
    if (context.assets.list(folder).isNullOrEmpty()) return null
    return OfflineCommands(context.applicationContext, folder, if (hindi) "commands-hi.txt" else "commands.txt")
}

/** Foreground command recognition only. No answer dictation or persistent audio. */
private class OfflineCommands(private val context: Context, private val folderName: String, private val commands: String) : Recognizer, AutoCloseable {
    private var model: Model? = null
    private var service: SpeechService? = null
    private var decoder: org.vosk.Recognizer? = null
    private var generation = 0L
    private var loading = false
    private var closed = false
    private val main = Handler(Looper.getMainLooper())
    private val grammar by lazy {
        val phrases = context.assets.open(commands).bufferedReader().use { it.readLines() }
        org.json.JSONArray(phrases).toString()
    }

    override fun support() = when {
        closed -> VoiceSupport.NO_ENGINE
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ->
            VoiceSupport.NEEDS_PERMISSION
        else -> VoiceSupport.READY
    }

    override fun listen(onResult: (String, Float?) -> Unit, onFail: (Fail) -> Unit) {
        cancel()
        val id = generation
        fun fail(reason: Fail) {
            if (id != generation) return
            cancel()
            onFail(reason)
        }
        fun start(m: Model) {
            if (id != generation) return
            if (support() != VoiceSupport.READY) return fail(Fail.PERMISSION)
            runCatching {
                val recognizer = org.vosk.Recognizer(m, 16000f, grammar)
                decoder = recognizer
                recognizer.setWords(true)
                val mic = SpeechService(recognizer, 16000f)
                service = mic
                check(mic.startListening(object : RecognitionListener {
                    override fun onPartialResult(hypothesis: String?) = Unit
                    override fun onResult(hypothesis: String?) {
                        if (generation != id) return
                        val json = runCatching { JSONObject(hypothesis.orEmpty()) }.getOrNull()
                        val text = json?.optString("text").orEmpty()
                        val words = json?.optJSONArray("result")
                        val confidence = words?.let { a ->
                            (0 until a.length()).minOfOrNull { a.optJSONObject(it)?.optDouble("conf", 0.0) ?: 0.0 }
                        }
                        if (text.isBlank() || "[unk]" in text || confidence == null) return fail(Fail.NO_MATCH)
                        cancel()
                        onResult(text, confidence.toFloat())
                    }
                    override fun onFinalResult(hypothesis: String?) = onResult(hypothesis)
                    override fun onError(exception: Exception?) = fail(Fail.ERROR)
                    override fun onTimeout() = fail(Fail.SILENCE)
                }, 8500))
            }.onFailure { fail(Fail.ERROR) }
        }
        model?.let { start(it); return }
        if (loading || closed) return fail(Fail.BUSY)
        loading = true
        loader.execute {
            val loaded = runCatching { Model(unpack(context, folderName).path) }.getOrNull()
            main.post {
                loading = false
                if (closed) loaded?.close()
                else if (loaded == null) fail(Fail.ERROR)
                else { model = loaded; start(loaded) }
            }
        }
    }

    override fun cancel() {
        generation++
        service?.let { it.cancel(); it.shutdown() }
        service = null
        decoder?.close()
        decoder = null
    }

    override fun close() {
        closed = true
        cancel()
        model?.close()
        model = null
    }

    companion object {
        private val loader = Executors.newSingleThreadExecutor()
        private fun unpack(context: Context, folderName: String): File {
            val assets = context.assets
            val version = assets.open("$folderName/uuid").bufferedReader().use { it.readText().trim() }
            val folder = File(context.noBackupFilesDir, "commands-$version")
            val marker = File(folder, "complete")
            if (marker.isFile) return folder
            fun copy(path: String, target: File) {
                val children = checkNotNull(assets.list(path))
                if (children.isEmpty()) {
                    assets.open(path).use { input -> target.outputStream().use { input.copyTo(it) } }
                } else {
                    check(target.isDirectory || target.mkdirs())
                    children.forEach { copy("$path/$it", File(target, it)) }
                }
            }
            copy(folderName, folder)
            check(marker.createNewFile())
            return folder
        }
    }
}
