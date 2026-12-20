package org.plotback.lab

import androidx.compose.runtime.*
import org.plotback.lab.domain.*

/** The English experiment name is what gets saved and exported; [experimentName] is what the screen shows. */
internal val SensorNotebook.experiment get() =
    if (kind == Quantity.LIGHT) "Room light versus shade" else "Ramp angle"
internal val SensorNotebook.experimentName get() =
    if (kind == Quantity.LIGHT) tr("Room light versus shade", "कमरे की रोशनी बनाम छाया") else tr("Ramp angle", "ढलान का कोण")

internal fun SensorNotebook.instruction(): String {
    val light = kind == Quantity.LIGHT
    return when {
        values.isEmpty() -> if (light)
            tr("Keep the phone face up in steady room light. Save reading 1 with the sensor uncovered.",
                "फ़ोन को स्थिर कमरे की रोशनी में ऊपर मुँह करके रखें। सेंसर खुला रखकर पठन 1 सहेजें।")
        else tr("Use a firm board as a ramp. Lay it flat. Hold the phone face up against it so it cannot slide. Save reading 1.",
            "मज़बूत तख़्ते को ढलान बनाएँ। पहले उसे सपाट रखें। फ़ोन को ऊपर मुँह करके उस पर थामें ताकि वह फिसले नहीं। पठन 1 सहेजें।")
        needsPrediction -> if (light) tr("Predict what shading the sensor will do to the lux reading.",
            "अनुमान लगाएँ कि सेंसर को छाया देने से लक्स पठन पर क्या असर होगा।")
            else tr("Predict what raising one end of the board will do to the angle.",
                "अनुमान लगाएँ कि तख़्ते का एक सिरा उठाने से कोण पर क्या असर होगा।")
        values.size == 1 -> if (light)
            tr("Keep the phone still. Shade the top sensor with your hand. Wait for a new value and save reading 2.",
                "फ़ोन को स्थिर रखें। ऊपरी सेंसर पर हाथ से छाया करें। नया मान आने तक रुकें और पठन 2 सहेजें।")
        else tr("Raise one end slightly onto a stable support. Keep the phone flat against the board. Hold still and save reading 2.",
            "एक सिरे को थोड़ा उठाकर स्थिर सहारे पर रखें। फ़ोन को तख़्ते से सटाकर सपाट रखें। स्थिर रहें और पठन 2 सहेजें।")
        else -> tr("Choose Explore readings. Play the graph or step through points, then defend your conclusion about readings 1 and 2.",
            "पठन देखें चुनें। ग्राफ़ बजाएँ या बिंदुओं पर चलें, फिर पठन 1 और 2 के बारे में अपने निष्कर्ष का बचाव करें।")
    }
}

internal enum class Trend(private val en: String, private val hi: String) {
    UP("Higher", "अधिक"), DOWN("Lower", "कम"), SAME("About the same", "लगभग समान"), RETRY("Need fresh readings", "नए पठन चाहिए");
    val label get() = tr(en, hi)
}

internal class Conclusion {
    var choice by mutableStateOf<Trend?>(null)
    var reason by mutableStateOf<String?>(null)
    var submitted by mutableStateOf(false)
}

internal fun SensorNotebook.observed(): Trend {
    if (values.take(2).any { it.capture?.warning != null }) return Trend.RETRY
    val first = values[0].point.y.measured().toDouble()
    val second = values[1].point.y.measured().toDouble()
    return when {
        second > first -> Trend.UP
        second < first -> Trend.DOWN
        else -> Trend.SAME
    }
}

@Composable
internal fun Defend(book: SensorNotebook) {
    val answer = book.conclusion
    val pair = book.values.take(2).joinToString(" ") {
        "${it.name}. ${it.point.y.measured()} ${book.kind.say}. ${it.capture?.warning.orEmpty()}"
    }
    Label(tr("Defend your conclusion", "अपने निष्कर्ष का बचाव करें"))
    Body(tr("${book.experiment}. Prediction for reading 2 was ${book.prediction}. $pair",
        "${book.experimentName}। पठन 2 का अनुमान ${book.prediction} था। $pair"))
    val numbers = tr("I compared the two recorded values at the displayed precision.", "मैंने दोनों दर्ज मानों की दिखाई गई परिशुद्धता पर तुलना की।")
    val stale = tr("At least one reading has a sensor warning.", "कम से कम एक पठन में सेंसर चेतावनी है।")
    val mine = tr("My prediction must be right.", "मेरा अनुमान सही होना चाहिए।")
    if (!answer.submitted) {
        Body(tr("How does reading 2 compare with reading 1?", "पठन 2 की पठन 1 से तुलना कैसी है?"))
        Trend.entries.forEach { Option(it.label, answer.choice == it) { answer.choice = it } }
        Label(tr("What supports your conclusion?", "आपके निष्कर्ष का आधार क्या है?"))
        listOf(numbers, stale, mine).forEach {
            Option(it, answer.reason == it) { answer.reason = it }
        }
        Action(tr("Check conclusion", "निष्कर्ष जाँचें"), enabled = answer.choice != null && answer.reason != null) {
            answer.submitted = true
        }
    } else {
        val expected = book.observed()
        val supported = answer.choice == expected && answer.reason == (if (expected == Trend.RETRY) stale else numbers)
        val feedback = when {
            expected == Trend.RETRY -> tr("Repeat the flagged measurement. Check the source in Evidence Challenge.", "चिह्नित माप दोहराएँ। साक्ष्य चुनौती में स्रोत जाँचें।")
            else -> tr("Reading 2. ${expected.label}. ", "पठन 2। ${expected.label}। ") + difference(book.values[0].point.y, book.values[1].point.y, book.kind.say)
        }
        Body(tr("Your conclusion. ${answer.choice?.label}. ${answer.reason}", "आपका निष्कर्ष। ${answer.choice?.label}। ${answer.reason}"))
        Notice((if (supported) tr("Supported. ", "समर्थित। ") else tr("Review the evidence. ", "साक्ष्य फिर देखें। ")) + feedback, !supported)
        LinkAction(tr("Try conclusion again", "निष्कर्ष फिर आज़माएँ")) { book.conclusion = Conclusion() }
    }
}
