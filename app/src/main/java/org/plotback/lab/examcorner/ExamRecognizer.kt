package org.plotback.lab.examcorner

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

/** What this phone can do for dictated answers. Typed answers always work. */
enum class VoiceSupport(val say: String) {
    READY(""),
    NEEDS_PERMISSION("Dictating needs permission to use the microphone."),
    TOO_OLD("This version of Android cannot dictate offline. Type your answer instead."),
    NO_ENGINE("This phone has no offline speech recognition installed. Type your answer instead.")
}

/**
 * One finite listening turn at a time. The caller supplies the generation and question id it was
 * started for and gets them back, so a late or duplicate callback can be recognised and dropped.
 */
interface Recognizer {
    fun support(): VoiceSupport
    fun listen(onResult: (text: String, confidence: Float?) -> Unit, onFail: (Fail) -> Unit)
    fun cancel()
}

/**
 * Android's on-device recognizer only (API 31+). It never falls back to the cloud service, no audio
 * is recorded or kept by this app, and the recognizer is destroyed after each turn.
 */
class OnDeviceRecognizer(private val context: Context, private val language: String = "en-IN") : Recognizer {
    private var engine: SpeechRecognizer? = null
    private var token = 0

    override fun support(): VoiceSupport = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> VoiceSupport.TOO_OLD
        !runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false) -> VoiceSupport.NO_ENGINE
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ->
            VoiceSupport.NEEDS_PERMISSION
        else -> VoiceSupport.READY
    }

    override fun listen(onResult: (String, Float?) -> Unit, onFail: (Fail) -> Unit) {
        cancel()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) { onFail(Fail.ERROR); return }
        val mine = ++token
        var delivered = false
        fun once(block: () -> Unit) {
            if (mine != token || delivered) return
            delivered = true
            release()
            block()
        }
        val created = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()
        if (created == null) { onFail(Fail.LANGUAGE_MISSING); return }
        engine = created
        created.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) = once {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                val confidence = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)?.firstOrNull()
                if (text.isBlank()) onFail(Fail.NO_MATCH) else onResult(text, confidence?.takeIf { it >= 0f })
            }
            override fun onError(error: Int) = once { onFail(failFor(error)) }
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
        runCatching { created.startListening(intent) }.onFailure { once { onFail(Fail.ERROR) } }
    }

    override fun cancel() {
        token++
        release()
    }

    private fun release() {
        engine?.let { e -> runCatching { e.cancel() }; runCatching { e.destroy() } }
        engine = null
    }

    companion object {
        /** Maps android.speech.SpeechRecognizer error codes. Pure, so it can be tested without a device. */
        fun failFor(code: Int): Fail = when (code) {
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> Fail.SILENCE
            SpeechRecognizer.ERROR_NO_MATCH -> Fail.NO_MATCH
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> Fail.BUSY
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> Fail.PERMISSION
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> Fail.LANGUAGE_MISSING
            else -> Fail.ERROR
        }
    }
}
