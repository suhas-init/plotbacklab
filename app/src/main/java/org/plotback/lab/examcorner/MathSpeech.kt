package org.plotback.lab.examcorner

import org.plotback.lab.domain.tx

/**
 * Turns notation into words a speech engine cannot misread: exponents, fractions, units, signs and
 * brackets are spelled out. Used for prompts and for each option, which are read as separate utterances.
 */
object MathSpeech {
    private val units get() = listOf(
        "m/s²" to tx("metres per second squared"), "m/s2" to tx("metres per second squared"), "m/s^2" to tx("metres per second squared"),
        "s²" to tx("seconds squared"), "s^2" to tx("seconds squared"), "m²" to tx("square metres"), "cm²" to tx("square centimetres"),
        "m/s" to tx("metres per second"), "kg" to tx("kilograms"), "cm" to tx("centimetres"), "mm" to tx("millimetres"),
        "Hz" to tx("hertz"), "lx" to tx("lux"), "°C" to tx("degrees Celsius"), "s" to tx("seconds"), "m" to tx("metres")
    )

    fun say(input: String): String {
        var t = input.trim()
        // Units directly after a number first, so a lone letter elsewhere is left alone.
        for ((symbol, words) in units) {
            val pattern = Regex("""(\d)\s?${Regex.escape(symbol)}(?![A-Za-z0-9²^/])""")
            t = pattern.replace(t) { "${it.groupValues[1]} $words" }
        }
        t = t.replace("²", " ${tx("squared")} ").replace("³", " ${tx("cubed")} ")
            .replace(Regex("""\^\s?\(?(-?)(\d+)\)?""")) { m -> " ${tx("to the power of")} ${if (m.groupValues[1] == "-") tx("minus") + " " else ""}${m.groupValues[2]} " }
            .replace("π", " ${tx("pi")} ").replace("√", " ${tx("the square root of")} ")
            .replace("×", " ${tx("times")} ").replace("·", " ${tx("times")} ").replace("÷", " ${tx("divided by")} ")
            .replace("≈", " ${tx("approximately equals")} ").replace("≤", " ${tx("is less than or equal to")} ").replace("≥", " ${tx("is greater than or equal to")} ")
            .replace("°", " ${tx("degrees")}").replace("=", " ${tx("equals")} ").replace("+", " ${tx("plus")} ")
            .replace("−", " ${tx("minus")} ").replace(Regex("""(^|[\s(])-(?=\d)""")) { "${it.groupValues[1]} ${tx("minus")} " }
            .replace("(", " ${tx("open bracket")} ").replace(")", " ${tx("close bracket")} ")
            .replace("/", " ${tx("divided by")} ")
        if (org.plotback.lab.domain.Spoken.hindi) {
            t = t.replace(Regex("""([0-9०-९]+)\.([0-9०-९]+)""")) { match ->
                val digits = match.groupValues[2].toList().joinToString(" ")
                "${match.groupValues[1]} दशमलव $digits"
            }.replace("%", " प्रतिशत")
        }
        return t.replace(Regex("""\s+"""), " ").trim()
    }

    /** The prompt, then every option as its own utterance, so one never runs into the next. */
    fun utterances(prompt: String, choices: List<String>): List<String> =
        listOf(say(prompt)) + choices.mapIndexed { i, c -> tx("Option %s. %s", 'A' + i, say(c)) }
}
