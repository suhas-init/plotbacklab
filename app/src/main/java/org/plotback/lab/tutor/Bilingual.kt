package org.plotback.lab.tutor

import java.text.Normalizer
import org.plotback.lab.words

/** Query vocabulary only. Never rewrite a notebook, an exam answer, a number or a source. */
internal object Bilingual {
    private val groups = mapOf(
        "lux" to "लक्स लक्स् लक्समीटर", "measure" to "मापता मापते मापती मापें नापता नापते नापें",
        "light" to "प्रकाश रोशनी रौशनी", "sensor" to "सेंसर संवेदक सेन्सर", "phone" to "फोन फ़ोन मोबाइल",
        "shadow" to "परछाई परछाईं छाया", "form" to "बनती बनता बने", "shade" to "ढकने ढकना",
        "reading" to "माप रीडिंग पठन मान रिडिंग", "highest" to "उच्चतम अधिकतम सर्वाधिक", "lowest" to "न्यूनतम सबसेकम",
        "how much" to "कितना कितनी", "difference" to "अंतर अन्तर फर्क फ़र्क", "change" to "बदलाव परिवर्तन बदलता बदलती बदलने असर प्रभाव",
        "angle" to "कोण", "tilt" to "झुकाव", "ramp" to "ढलान रैंप", "gravity" to "गुरुत्व गुरुत्वाकर्षण",
        "pendulum" to "लोलक पेंडुलम पेण्डुलम", "period" to "आवर्तकाल आवर्त्तकाल दोलनकाल पीरियड",
        "oscillation" to "दोलन कंपन", "bob" to "गोलक", "mass" to "द्रव्यमान", "length" to "लंबाई लम्बाई",
        "formula" to "सूत्र फॉर्मूला", "squared" to "वर्ग", "ten" to "दस", "swings" to "झूले दोलनों",
        "sound" to "ध्वनि आवाज़ आवाज ध्वनी", "wave" to "तरंग", "speed" to "चाल गति", "air" to "हवा वायु",
        "pitch" to "तारत्व पिच", "loudness" to "प्रबलता", "graph" to "ग्राफ़ ग्राफ आलेख", "slope" to "प्रवणता ढाल",
        "solute" to "विलेय", "solvent" to "विलायक", "dissolve" to "घुलना घुलती घुलता घुलने",
        "stirring" to "हिलाने चलाने", "sugar" to "चीनी शक्कर", "faster" to "जल्दी तेज़",
        "why" to "क्यों क्यूँ", "what" to "क्या कौन कौनसा", "how" to "कैसे", "where" to "कहाँ कहां",
        "my" to "मेरा मेरी मेरे", "and" to "और", "one" to "एक", "time" to "समय", "repeat" to "दोहराएँ दोहराना",
        "" to "है हैं का की के से पर में को लिए वाला बताओ बताइए बताएँ बताएं करें जाता जाती होता होती होते गया था थी हुआ हुई सा सी कितना"
    )
    private fun normalize(text: String) = Normalizer.normalize(text, Normalizer.Form.NFC)
    private val lexicon = buildMap {
        for ((term, variants) in groups) variants.split(" ").forEach { putIfAbsent(normalize(it), term) }
    }
    private val devanagari = Regex("[\\u0900-\\u097f]")
    fun translate(raw: String): String? {
        if (!devanagari.containsMatchIn(raw)) return raw
        val q = words(normalize(raw)).replace("सबसे अधिक", "अधिकतम").replace("सबसे ज्यादा", "अधिकतम")
            .replace("सबसे कम", "न्यूनतम").replace("आवर्त काल", "आवर्तकाल")
        val tokens = q.split(" ").map { word ->
            lexicon[word] ?: if (devanagari.containsMatchIn(word)) return null else word
        }.filter { it.isNotBlank() }
        val terms = tokens.toSet()
        if ("reading" in terms && "difference" in terms && tokens.count { it.toIntOrNull() != null } == 2 &&
            tokens.all { it in setOf("reading", "and", "difference", "what", "how much", "my") || it.toIntOrNull() != null }) {
            val ids = tokens.filter { it.toIntOrNull() != null }
            return "difference from reading ${ids.first()} to reading ${ids.last()}"
        }
        return tokens.joinToString(" ")
    }

    // Short authored explanations alongside the original English passage and its citation.
    val notes = mapOf(
        "B2-LGT-01" to ("लक्स" to "किसी सतह पर पड़ने वाले प्रकाश की मात्रा को लक्स में मापते हैं। फ़ोन अपने सेंसर पर प्रकाश मापता है।"),
        "LGT-06" to ("छाया" to "जब कोई वस्तु प्रकाश का रास्ता रोकती है तो उसके पीछे कम प्रकाश वाला क्षेत्र बनता है।"),
        "B2-PEN-01" to ("आवर्तकाल" to "एक पूरा दोलन करने में लगा समय। उसी स्थिति में उसी दिशा से लौटना ज़रूरी है।"),
        "B2-PEN-02" to ("लंबाई" to "छोटे दोलनों और समान गुरुत्व में लंबाई चार गुनी करने पर आवर्तकाल लगभग दोगुना होता है।"),
        "B2-PEN-03" to ("द्रव्यमान" to "आदर्श सरल लोलक के छोटे दोलनों में गोलक के द्रव्यमान से आवर्तकाल नहीं बदलता।"),
        "PEN-05" to ("सरल लोलक का सूत्र" to "छोटे कोण पर आवर्तकाल लगभग दो पाई गुणा, लंबाई बटा गुरुत्वीय त्वरण का वर्गमूल है।"),
        "SND-01" to ("ध्वनि तरंग" to "ध्वनि माध्यम के कणों के कंपन से आगे बढ़ती है।"),
        "SND-04" to ("तारत्व" to "तारत्व आवृत्ति से जुड़ा है। तेज़ सुनाई देना और ऊँचा स्वर अलग गुण हैं।"),
        "GRF-03" to ("ग्राफ़ की ढाल" to "दो बिंदुओं के बीच औसत ढाल, वाई का बदलाव बटा एक्स का बदलाव है। एक्स का बदलाव शून्य हो तो यह अनुपात परिभाषित नहीं है।"),
        "DIS-01" to ("विलेय और विलायक" to "चीनी के पानी में चीनी विलेय है और पानी विलायक है।"),
        "DIS-02" to ("घुलने की गति" to "हिलाने से चीनी जल्दी घुल सकती है। समान मात्रा और तापमान में समय की तुलना करें।")
    )
}
