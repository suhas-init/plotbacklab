package org.plotback.lab

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.plotback.lab.domain.Point
import kotlin.math.PI
import kotlin.math.sin

/** Only speak through installed English voices that advertise offline synthesis. */
class Feedback(context: Context) {
    private val accessibility = context.getSystemService(android.view.accessibility.AccessibilityManager::class.java)
    val touchExploration get() = accessibility?.isTouchExplorationEnabled == true
    var slow = false
    var available by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var track: AudioTrack? = null
    private var speech: TextToSpeech? = null

    init {
        speech = TextToSpeech(context.applicationContext) { status ->
            val engine = speech ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                val voice = engine.voices.orEmpty().firstOrNull(::isLocalEnglish)
                available = voice != null && engine.setVoice(voice) == TextToSpeech.SUCCESS
            }
        }
    }

    private fun isLocalEnglish(voice: Voice) = voice.locale.language == "en" &&
        !voice.isNetworkConnectionRequired &&
        TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in voice.features.orEmpty()

    fun read(message: String) {
        stop()
        speech?.setSpeechRate(if (slow) .72f else 1f)
        val limit = TextToSpeech.getMaxSpeechInputLength() - 1
        if (!available || message.chunked(limit).any {
                speech?.speak(it, TextToSpeech.QUEUE_ADD, null, "lesson") != TextToSpeech.SUCCESS
            }) {
            error = "Offline English speech unavailable. Use TalkBack or install an offline voice."
        }
    }

    fun stop() {
        speech?.stop()
        track?.release()
        track = null
        error = null
    }

    fun close() {
        stop()
        speech?.shutdown()
        speech = null
    }

    fun playGraph(points: List<Point>) {
        if (points.isEmpty()) return stop()
        playTones(graphFrequencies(points))
    }

    fun playTones(frequencies: List<Double>) {
        stop()
        val rate = sampleRate
        val sound = toneSamples(frequencies)
        try {
            val player = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(sound.size * 2).build()
            track = player
            check(player.write(sound, 0, sound.size) == sound.size)
            player.play()
        } catch (_: RuntimeException) {
            stop()
            error = "Tone playback unavailable. Check your audio output and try again."
        }
    }
}

internal const val sampleRate = 24000

internal fun graphFrequencies(points: List<Point>): List<Double> {
    if (points.isEmpty()) return emptyList()
    val ordered = points.sortedBy { it.x }
    val low = points.minOf { it.y }
    val range = points.maxOf { it.y } - low
    return ordered.map { point ->
        if (range == 0.0) 440.0 else 330 + 330 * (point.y - low) / range
    }
}

internal fun toneSamples(frequencies: List<Double>): ShortArray {
    val rate = sampleRate
    val samplesPerPoint = rate / 2
    val sound = ShortArray(samplesPerPoint * frequencies.size)
    frequencies.forEachIndexed { index, hz ->
        for (i in 0 until samplesPerPoint * 4 / 5) {
            val envelope = minOf(1.0, i / 250.0, (samplesPerPoint * 4 / 5 - i) / 500.0)
            val wave = sin(2 * PI * hz * i / rate)
            sound[index * samplesPerPoint + i] = (wave * 7000 * envelope).toInt().toShort()
        }
    }
    return sound
}
