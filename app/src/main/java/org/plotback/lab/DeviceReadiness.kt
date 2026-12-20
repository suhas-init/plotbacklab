package org.plotback.lab

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Vibrator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import org.plotback.lab.examcorner.OnDeviceRecognizer
import org.plotback.lab.examcorner.VoiceSupport

/** Inspect capabilities only. Opening this panel never starts recording or asks for permission. */
@Composable
internal fun DeviceReadiness(audio: LabAudio) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Action(if (expanded) tr("Hide device checks","उपकरण जाँच छिपाएँ") else tr("Check this phone","फ़ोन की जाँच करें"), false) {
        expanded = !expanded
    }
    if (!expanded) return
    val context = LocalContext.current
    val pm = context.packageManager
    val sensors = context.getSystemService(SensorManager::class.java)
    val engine = OnDeviceRecognizer(context).support()
    val mic = ContextCompat.checkSelfPermission(context,Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    fun status(ok: Boolean) = if (ok) tr("Detected","उपलब्ध") else tr("Not detected","नहीं मिला")
    Panel {
        Label(tr("Offline speech","ऑफ़लाइन वाणी"))
        for (language in AppLanguage.entries) {
            val dir = if (language == AppLanguage.ENGLISH) "model-en-us" else "model-hi"
            val bundled = remember(dir) { runCatching { context.assets.list(dir).orEmpty().contains("am") }.getOrDefault(false) }
            val speech = when (audio.voice) {
                VoiceState.LOADING -> tr("Checking…","जाँच जारी…")
                VoiceState.FAILED -> tr("Engine failed","वाणी सेवा विफल")
                else -> status(language.tag in (audio as? Feedback)?.offlineLanguages.orEmpty())
            }
            val commands = when {
                bundled -> tr("Command model packaged","कमांड मॉडल शामिल")
                engine == VoiceSupport.READY || engine == VoiceSupport.NEEDS_PERMISSION ->
                    tr("Android engine detected. Language needs a trial.","Android सेवा मिली। भाषा आज़माएँ।")
                else -> tr("Use touch or keyboard","स्पर्श या कीबोर्ड लें")
            }
            Body(language.nativeName + " · " + tr("Voice","वाणी") + " · " + speech + "\n" + commands)
        }
        Body(tr("Try speech in airplane mode. Dictation needs Android support. TalkBack and text work independently.",
            "उड़ान मोड में वाणी आज़माएँ। श्रुतलेख के लिए Android का समर्थन चाहिए। टॉकबैक और पाठ अलग काम करते हैं।"))
        Label(tr("Hardware","हार्डवेयर"))
        val capabilities = listOf(
            tr("Camera","कैमरा") to pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
            tr("Microphone","माइक्रोफ़ोन") to pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE),
            tr("Bluetooth","ब्लूटूथ") to pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH),
            tr("Light sensor","प्रकाश सेंसर") to (sensors?.getDefaultSensor(Sensor.TYPE_LIGHT) != null),
            tr("Accelerometer","त्वरण सेंसर") to (sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null),
            tr("Vibration","कंपन") to (context.getSystemService(Vibrator::class.java)?.hasVibrator() == true)
        )
        capabilities.forEach { (name, present) -> Body("$name · " + status(present)) }
        Body(if (mic) tr("Microphone permission granted.","माइक्रोफ़ोन अनुमति मिली।")
            else tr("Microphone permission off. Use buttons.","माइक्रोफ़ोन अनुमति बंद। बटन चुनें।"))
        Body(tr("Detection does not test accuracy or pairing. Use the supplied pendulum practice without hardware.",
            "पहचान से शुद्धता या कनेक्शन की पुष्टि नहीं होती। बिना उपकरण दिए लोलक का अभ्यास करें।"))
    }
}
