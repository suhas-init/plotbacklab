package org.plotback.lab

import org.plotback.lab.domain.tx
import android.content.*
import android.media.*
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

enum class VoiceState(val label: String) {
    LOADING("Checking offline voices…"),
    AVAILABLE("Offline English voice found. Test playback below."),
    UNAVAILABLE("Offline English speech unavailable. Use TalkBack or install an offline English voice."),
    FAILED("Voice failed. Check the offline voice in Android settings and try again.")
}

internal enum class VoicePitch(val label: String, val multiplier: Float) {
    LOWER("Lower voice pitch", .85f),
    DEFAULT("Standard voice pitch", 1f),
    HIGHER("Higher voice pitch", 1.15f)
}

interface LabAudio {
    val voice: VoiceState
    val error: String?
    val cursor: Int?
    val playing: Boolean
    val touchExploration: Boolean
    var quiet: Boolean
    var slow: Boolean
    var slowTones: Boolean
    fun read(message: String)
    /** Reads [message], then calls [done] once, only if the whole message finished (not if it was stopped or failed). */
    fun readThen(message: String, done: () -> Unit) { read(message); done() }
    fun playTones(frequencies: List<Double>, highlight: Boolean = false)
    fun stop()
}

internal fun speechChunks(message: String, limit: Int): List<String> {
    require(limit > 1)
    val result = mutableListOf<String>()
    var rest = message.trim()
    while (rest.length > limit) {
        val window = rest.take(limit)
        val sentence = rest.take(limit + 1).lastIndexOfAny(listOf(". ", "? ", "! "))
        val word = rest.take(limit + 1).indexOfLast(Char::isWhitespace)
        val end = when {
            sentence >= 0 -> sentence + 1
            word > 0 -> word
            window.last().isHighSurrogate() -> limit - 1
            else -> limit
        }
        result += rest.take(end).trimEnd()
        rest = rest.drop(end).trimStart()
    }
    if (rest.isNotEmpty()) result += rest
    return result
}

/** Main-thread owner. Every callback belongs to exactly one playback generation. */
class Feedback(context: Context) : LabAudio {
    private val app = context.applicationContext
    private val localized = context.resources
    private val accessibility = app.getSystemService(AccessibilityManager::class.java)
    private val manager = app.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    override val touchExploration get() = accessibility?.isTouchExplorationEnabled == true
    override var slow = false
    override var slowTones = false
    override var quiet = false
    var pitch = VoicePitch.DEFAULT.multiplier
    override var voice by mutableStateOf(VoiceState.LOADING)
        private set
    override var error by mutableStateOf<String?>(null)
        private set
    override var cursor by mutableStateOf<Int?>(null)
        private set
    override var playing by mutableStateOf(false)
        private set
    /** Language tag of the voice we look for: the student's app language, never a silent fallback to another one. */
    val wanted: String = AppLanguage.saved(app)?.tag ?: "en"
    internal var offlineLanguages by mutableStateOf(emptySet<String>())
        private set
    private var track: AudioTrack? = null
    private var speech: TextToSpeech? = null
    private var focus: AudioFocusRequest? = null
    private var generation = 0L
    internal var beforePlayback: (() -> Unit)? = null
    internal var interrupted: (() -> Unit)? = null
    private var closed = false
    private var utterance: String? = null
    private val queue = ArrayDeque<String>()
    private var serial = 0L
    private var whenDone: (() -> Unit)? = null
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            interrupted?.invoke()
            stop()
        }
    }
    private val listener = object : UtteranceProgressListener() {
        override fun onStart(id: String) = Unit
        override fun onDone(id: String) {
            main.post {
                if (id == utterance) {
                    if (queue.isEmpty()) {
                        val finished = whenDone
                        whenDone = null
                        stop()
                        finished?.invoke()
                    } else speakNext()
                }
            }
        }
        @Deprecated("Required by TextToSpeech")
        override fun onError(id: String) {
            main.post { if (id == utterance) failVoice() }
        }
        @Deprecated("Required by TextToSpeech")
        override fun onStop(id: String, interrupted: Boolean) {
            main.post { if (id == utterance) stop() }
        }
    }

    init {
        ContextCompat.registerReceiver(app, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED)
        main.postDelayed({
            if (!closed && voice == VoiceState.LOADING) {
                voice = VoiceState.FAILED
                if (error == VoiceState.LOADING.label) error = voiceError()
            }
        }, 8000)
        try {
            speech = TextToSpeech(app) { status ->
                main.post {
                    if (!closed) {
                        initialize(status)
                        if (error == VoiceState.LOADING.label)
                            error = if (voice == VoiceState.AVAILABLE) null else voiceError()
                    }
                }
            }
        } catch (_: RuntimeException) {
            voice = VoiceState.FAILED
        }
    }

    private fun initialize(status: Int) {
        val engine = speech ?: return
        voice = try {
            val installed = engine.voices.orEmpty().filter {
                !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() }
            offlineLanguages = installed.map { it.locale.language }.toSet()
            val local = installed.filter { it.locale.language == wanted }
                .sortedWith(compareBy({ it.locale != Locale.getDefault() },
                    { it.locale.country != Locale.getDefault().country }, { it.name }))
            when {
                status != TextToSpeech.SUCCESS -> VoiceState.FAILED
                local.isEmpty() -> VoiceState.UNAVAILABLE
                local.none { engine.setVoice(it) == TextToSpeech.SUCCESS } -> VoiceState.FAILED
                engine.setOnUtteranceProgressListener(listener) != TextToSpeech.SUCCESS -> VoiceState.FAILED
                else -> VoiceState.AVAILABLE
            }
        } catch (_: RuntimeException) { VoiceState.FAILED }
    }

    private fun voiceError(): String = when (voice) {
        VoiceState.UNAVAILABLE -> localized.getString(if (wanted == "hi") R.string.voice_missing_hi else R.string.voice_missing_en)
        VoiceState.FAILED -> localized.getString(R.string.voice_failed)
        else -> voice.label
    }

    private fun begin(): Boolean {
        if (closed) return false
        if (quiet) {
            error = tx("App audio is off. Change Quiet mode in Accessibility.")
            return false
        }
        beforePlayback?.invoke()
        val token = generation
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes).setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener({ change ->
                if (token == generation && change < 0) {
                    interrupted?.invoke()
                    stop()
                }
            }, main).build()
        if (runCatching { manager?.requestAudioFocus(request) }.getOrNull() != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            error = tx("Audio busy. Try again when other playback stops.")
            return false
        }
        focus = request
        playing = true
        return true
    }

    override fun read(message: String) {
        stop()
        if (voice != VoiceState.AVAILABLE) {
            error = voiceError()
            return
        }
        if (message.isBlank() || !begin()) return
        queue.addAll(speechChunks(spokenQuantities(message, wanted == "hi"), TextToSpeech.getMaxSpeechInputLength() - 1))
        speakNext()
    }

    override fun readThen(message: String, done: () -> Unit) {
        read(message)
        // read() calls stop() first, so any earlier callback is already gone. Only keep this one if speech began.
        whenDone = if (playing) done else null
    }

    private fun speakNext() {
        val id = "$generation-${++serial}"
        utterance = id
        val started = runCatching {
            speech?.setSpeechRate(if (slow) .72f else 1f)
            speech?.setPitch(pitch)
            speech?.speak(queue.removeFirst(), TextToSpeech.QUEUE_ADD, null, id) == TextToSpeech.SUCCESS
        }.getOrDefault(false)
        if (!started) failVoice()
    }

    private fun failVoice() {
        stop()
        error = localized.getString(R.string.voice_failed)
    }

    override fun stop() {
        whenDone = null
        generation++
        playing = false
        cursor = null
        utterance = null
        queue.clear()
        runCatching { speech?.stop() }
        track?.let {
            it.setPlaybackPositionUpdateListener(null)
            runCatching { it.stop() }
            it.release()
        }
        track = null
        focus?.let { runCatching { manager?.abandonAudioFocusRequest(it) } }
        focus = null
        error = null
    }

    fun close() {
        closed = true
        stop()
        runCatching { speech?.shutdown() }
        speech = null
        app.unregisterReceiver(noisy)
        main.removeCallbacksAndMessages(null)
    }

    override fun playTones(frequencies: List<Double>, highlight: Boolean) {
        stop()
        if (frequencies.isEmpty() || !begin()) return
        val token = generation
        try {
            val sound = toneSamples(frequencies, slowTones)
            val stride = sound.size / frequencies.size
            val player = AudioTrack.Builder().setAudioAttributes(attributes)
                .setAudioFormat(AudioFormat.Builder().setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(sound.size * 2).build()
            track = player
            check(player.write(sound, 0, sound.size) == sound.size)
            player.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(track: AudioTrack) {
                    if (token == generation) stop()
                }
                override fun onPeriodicNotification(track: AudioTrack) {
                    if (token == generation && highlight) {
                        cursor = (track.playbackHeadPosition / stride).coerceIn(frequencies.indices)
                    }
                }
            }, main)
            if (highlight) {
                cursor = 0
                player.positionNotificationPeriod = stride
            }
            player.notificationMarkerPosition = sound.lastIndex
            player.play()
            // Release even on outputs which omit the final marker callback.
            main.postDelayed({ if (generation == token) stop() }, 1000L * sound.size / sampleRate + 500)
        } catch (_: RuntimeException) {
            stop()
            error = tx("Tone playback unavailable. Check your audio output and try again.")
        }
    }
}

internal const val sampleRate = 24000

internal fun toneSamples(frequencies: List<Double>, slow: Boolean = false): ShortArray {
    require(frequencies.all { it.isFinite() && it > 0.0 && it < sampleRate / 2 })
    val stride = if (slow) sampleRate else sampleRate / 2
    val sound = ShortArray(stride * frequencies.size)
    frequencies.forEachIndexed { index, hz ->
        val length = stride * 4 / 5
        for (i in 0 until length) {
            val envelope = minOf(1.0, i / 250.0, (length - i) / 500.0)
            val wave = sin(2 * PI * hz * i / sampleRate)
            sound[index * stride + i] = (wave * 7000 * envelope).toInt().toShort()
        }
    }
    return sound
}
