package org.plotback.lab.science

import org.plotback.lab.domain.Scale
import org.plotback.lab.domain.Decision
import kotlin.math.*

// These models predict the dependent quantity in the stated units only.
internal enum class Model(val symbol: String) {
    PERIOD("s"), SQUARED("s²"), RAMP("m"), TIME("s"), SPEED("m/s"), FREQUENCY("s"),
    PROPORTION("g"), LIGHT("lux");

    val nameText get() = when (this) {
        PERIOD -> bi("Length → pendulum period", "लंबाई → दोलन काल")
        SQUARED -> bi("Length → period squared", "लंबाई → आवर्त काल का वर्ग")
        RAMP -> bi("Ramp angle → height", "ढलान का कोण → ऊँचाई")
        TIME -> bi("Speed → travel time", "चाल → यात्रा समय")
        SPEED -> bi("Distance → average speed", "दूरी → औसत चाल")
        FREQUENCY -> bi("Frequency → period", "आवृत्ति → आवर्त काल")
        PROPORTION -> bi("Volume → mass", "आयतन → द्रव्यमान")
        LIGHT -> bi("Light at two positions", "दो जगहों पर प्रकाश")
    }
    val input get() = when (this) {
        RAMP -> bi("degrees","डिग्री")
        TIME -> bi("metres per second","मीटर प्रति सेकंड")
        FREQUENCY -> bi("hertz","हर्ट्ज़")
        PROPORTION -> bi("millilitres","मिलीलीटर")
        else -> bi("metres","मीटर")
    }
    val unit get() = when (symbol) {
        "s" -> bi("seconds","सेकंड")
        "s²" -> bi("seconds squared","सेकंड का वर्ग")
        "m" -> bi("metres","मीटर")
        "m/s" -> bi("metres per second","मीटर प्रति सेकंड")
        "g" -> bi("grams","ग्राम")
        else -> bi("lux","लक्स")
    }
    val fixed get() = when (this) {
        RAMP -> bi("Ramp length in metres","ढलान की लंबाई मीटर में")
        TIME -> bi("Fixed distance in metres","नियत दूरी मीटर में")
        SPEED -> bi("Fixed time in seconds","नियत समय सेकंड में")
        PROPORTION -> bi("Density in grams per millilitre","घनत्व ग्राम प्रति मिलीलीटर")
        else -> ""
    }
    val law get() = when(this) {
        PERIOD, SQUARED -> bi("Small swings, same pivot. T = 2π√(L/9.81), so T² scales with length.",
            "छोटे दोलन, वही धुरी। T = 2π√(L/9.81), इसलिए T² लंबाई के समानुपाती है।")
        RAMP -> bi("Straight ramp. Height = length × sine of angle above horizontal.", "सीधी ढलान। ऊँचाई = लंबाई × क्षैतिज से कोण की ज्या।")
        TIME -> bi("Time = distance ÷ average speed.", "समय = दूरी ÷ औसत चाल।")
        SPEED -> bi("Average speed = distance ÷ elapsed time.", "औसत चाल = दूरी ÷ बीता समय।")
        FREQUENCY -> bi("Steady cycles. Period = 1 ÷ frequency.", "नियमित चक्र। आवर्त काल = 1 ÷ आवृत्ति।")
        PROPORTION -> bi("Uniform material. Mass = density × volume.", "समरूप पदार्थ। द्रव्यमान = घनत्व × आयतन।")
        LIGHT -> bi("Ambient light has no assumed distance law. Compare measurements only.", "परिवेश के प्रकाश के लिए दूरी का कोई नियम नहीं माना। केवल मापों की तुलना करें।")
    }
    fun valid(x: Double) = x.isFinite() && x in 0.0..1e9 && (x > 0 || this == RAMP || this == LIGHT) && (this != RAMP || x <= 90)
    fun theory(x: Double, constant: Double? = null): Double? {
        if (!valid(x)) return null
        val k = constant?.takeIf { it > 0 && it.isFinite() }
        return when (this) {
            PERIOD -> 2 * PI * sqrt(x / 9.81)
            SQUARED -> 4 * PI * PI * x / 9.81
            RAMP -> k?.times(sin(Math.toRadians(x)))
            TIME -> k?.div(x)
            SPEED -> k?.let { x / it }
            FREQUENCY -> 1 / x
            PROPORTION -> k?.times(x)
            LIGHT -> null
        }?.takeIf(Double::isFinite)
    }
}

internal fun String.reading() = trim().toDoubleOrNull()?.takeIf { it in 0.0..1e9 }

// Comma separates runs. Missing or flagged positions must never slide along the graph.
internal fun sample(text: String, model: Model): List<Uncertainty.Entry>? {
    val tokens = text.split(',').map { it.trim() }
    if (tokens.size > 20) return null
    return tokens.mapIndexed { index, token ->
        val flagged = token.startsWith("!")
        val value = when (token) {
            "?", "×" -> null
            else -> token.removePrefix("!").reading()?.takeIf { it > 0 || model in listOf(Model.LIGHT, Model.RAMP) } ?: return null
        }
        Uncertainty.Entry((index+1).toString(), value, model.symbol, if (flagged) "!" else null, token == "×")
    }
}

internal data class PairPoint(val a: Double?, val b: Double?) {
    val difference get() = if (a != null && b != null) b - a else null
}

internal class Comparison(first: List<Uncertainty.Entry>, second: List<Uncertainty.Entry>) {
    init {
        val units = (first + second).map { it.unit }.distinct()
        require(units.size == 1 && units.single().isNotBlank())
    }
    private fun List<Uncertainty.Entry>.at(i: Int) = getOrNull(i)?.takeIf { it.usable }?.value
    val points = List(max(first.size, second.size)) { PairPoint(first.at(it), second.at(it)) }
    val unequal = first.size != second.size
    private val values = points.flatMap { listOfNotNull(it.a, it.b) }
    fun nextGap(after: Int, single: Boolean): Int? =
        (points.indices.drop(after + 1) + points.indices.take(after)).firstOrNull {
            points[it].a == null || (!single && points[it].b == null)
        }
    val scale = Scale.covering(values, values.maxOrNull()?.takeIf { it > 0 } ?: 1.0)
    fun tones(index: Int) = listOfNotNull(points[index].a, points[index].b).map(scale::hz)
}

internal data class Puzzle(
    val claim: String, val extra: String, val reason: String,
    val initial: Decision, val revised: Set<Decision>,
    val transfer: String, val answer: Decision
) {
    fun supported(first: Decision, last: Decision) = first == initial && last in revised
}

internal fun puzzles(variant: Int = 0): List<Puzzle> {
    val swings = 6 + Math.floorMod(variant, 5)
    val start = 80 + 4 * Math.floorMod(variant, 5)
    val end = start * 3 / 4
    val keep = Decision.KEEP
    val fix = Decision.CORRECT
    val redo = Decision.REPEAT
    return listOf(
        Puzzle(bi("Source and notebook both say 120 lux. Trust this entry?", "स्रोत और कॉपी दोनों में 120 लक्स। क्या इसे मानें?"),
            bi("The event was reused. A friend says matching digits are enough.", "वही पुराना संकेत फिर लिया गया। मित्र कहता है कि अंक मिलना काफ़ी है।"),
            bi("Matching digits cannot refresh a stale capture.", "अंक मिलने से पुराना माप नया नहीं होता।"), keep, setOf(redo),
            bi("Both say 85 lux. The sensor froze before capture.", "दोनों 85 लक्स। माप से पहले सेंसर रुक गया।"), redo),
        Puzzle(bi("Fresh source 120 lux. Copy 102 lux.", "नया स्रोत 120 लक्स। कॉपी में 102 लक्स।"),
            bi("The timestamp is valid. A friend says the graph looks smoother at 102.", "समय सही है। मित्र के अनुसार 102 पर ग्राफ़ बेहतर दिखता है।"),
            bi("Correct the copy to 120. Graph shape cannot replace a source.", "कॉपी में 120 करें। ग्राफ़ स्रोत की जगह नहीं लेता।"), fix, setOf(fix),
            bi("Fresh source 46 grams. Copy 64 grams.", "नया स्रोत 46 ग्राम। कॉपी 64 ग्राम।"), fix),
        Puzzle(bi("Run 3 logs 10 swings in 19.1 seconds. Is the recorded period of 1.91 seconds sound?", "तीसरे माप में 19.1 सेकंड में 10 दोलन। क्या दर्ज काल 1.91 सेकंड सही है?"),
            bi("The counter stopped. The actual count is missing.", "गिनती रुक गई। वास्तविक संख्या गायब है।"),
            bi("Without the count we cannot divide elapsed time reliably.", "गिनती बिना समय को सही बाँट नहीं सकते।"), keep, setOf(redo),
            bi("$swings verified swings in ${swings*2} seconds. Period 2 seconds.", "${swings*2} सेकंड में $swings पुष्ट दोलन। काल 2 सेकंड।"), keep),
        Puzzle(bi("Light falls from 100 to 80 lux. Report says 20 percent.", "प्रकाश 100 से 80 लक्स। रिपोर्ट में 20 प्रतिशत।"),
            bi("Compare another drop of 20, from 200 to 180. A friend also writes 20 percent.", "दूसरी गिरावट भी 20, पर 200 से 180। मित्र ने फिर 20 प्रतिशत लिखा।"),
            bi("Divide by the starting value. The second drop is 10 percent.", "शुरुआती मान से भाग दें। दूसरी गिरावट 10 प्रतिशत है।"), keep, setOf(fix),
            bi("From $start to $end lux, a drop of 25 percent.", "$start से $end लक्स, गिरावट 25 प्रतिशत।"), keep),
        Puzzle(bi("A longer pendulum took longer. One trial proves length alone caused it.", "लंबे लोलक ने अधिक समय लिया। एक माप से केवल लंबाई का असर सिद्ध हुआ।"),
            bi("The release angle also changed. The graph still rises.", "छोड़ने का कोण भी बदला। ग्राफ़ फिर भी बढ़ता है।"),
            bi("Limit the claim to the observation or repeat with a fixed angle.", "केवल अवलोकन लिखें या कोण स्थिर रखकर दोहराएँ।"), redo, setOf(redo, fix),
            bi("Test the effect of stirring. Water temperature also changed. Is another run needed?", "हिलाने का असर जाँचें। पानी का ताप भी बदला। क्या फिर मापना होगा?"), redo),
        Puzzle(bi("Source 1.49 seconds. Notebook 1.49 seconds.", "स्रोत 1.49 सेकंड। कॉपी 1.49 सेकंड।"),
            bi("For the mean a friend uses 1 minute, rounding before converting.", "औसत के लिए मित्र इकाई बदलने से पहले पूर्णांक लेकर 1 मिनट लिखता है।"),
            bi("Keep seconds consistent and round only the final result.", "सेकंड की इकाई रखें और केवल अंतिम मान को पूर्णांकित करें।"), keep, setOf(fix),
            bi("Source 2.25 metres. Copy 2.25 centimetres.", "स्रोत 2.25 मीटर। कॉपी 2.25 सेंटीमीटर।"), fix),
        Puzzle(bi("A3 is 1.91 seconds. The source and copy match.", "ए का तीसरा माप 1.91 सेकंड है। स्रोत और प्रति मिलते हैं।"),
            bi("An independent counter verifies ten swings in 19.1 seconds. Judge the copy alone.",
                "स्वतंत्र गिनती ने 19.1 सेकंड में दस दोलन सत्यापित किए। केवल प्रति जाँचें।"),
            bi("Keep the verified observation. Check conditions before explaining the difference.",
                "सत्यापित माप रखें। अंतर समझाने से पहले परिस्थितियाँ जाँचें।"), keep, setOf(keep),
            bi("Eight verified swings in 16 seconds. Copy says 2 seconds per swing.",
                "16 सेकंड में आठ पुष्ट दोलन। प्रति में प्रति दोलन 2 सेकंड।"), keep)
    )
}
