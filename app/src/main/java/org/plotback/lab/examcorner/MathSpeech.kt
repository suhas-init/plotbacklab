package org.plotback.lab.examcorner

/**
 * Turns notation into words a speech engine cannot misread: exponents, fractions, units, signs and
 * brackets are spelled out. Used for prompts and for each option, which are read as separate utterances.
 */
object MathSpeech {
    private val units = listOf(
        "m/s²" to "metres per second squared", "m/s2" to "metres per second squared", "m/s^2" to "metres per second squared",
        "s²" to "seconds squared", "s^2" to "seconds squared", "m²" to "square metres", "cm²" to "square centimetres",
        "m/s" to "metres per second", "kg" to "kilograms", "cm" to "centimetres", "mm" to "millimetres",
        "Hz" to "hertz", "lx" to "lux", "°C" to "degrees Celsius", "s" to "seconds", "m" to "metres"
    )

    fun say(input: String): String {
        var t = input.trim()
        // Units directly after a number first, so a lone letter elsewhere is left alone.
        for ((symbol, words) in units) {
            val pattern = Regex("""(\d)\s?${Regex.escape(symbol)}(?![A-Za-z0-9²^/])""")
            t = pattern.replace(t) { "${it.groupValues[1]} $words" }
        }
        t = t.replace("²", " squared ").replace("³", " cubed ")
            .replace(Regex("""\^\s?\(?(-?)(\d+)\)?""")) { m -> " to the power of ${if (m.groupValues[1] == "-") "minus " else ""}${m.groupValues[2]} " }
            .replace("π", " pi ").replace("√", " the square root of ")
            .replace("×", " times ").replace("·", " times ").replace("÷", " divided by ")
            .replace("≈", " approximately equals ").replace("≤", " is less than or equal to ").replace("≥", " is greater than or equal to ")
            .replace("°", " degrees").replace("=", " equals ").replace("+", " plus ")
            .replace("−", " minus ").replace(Regex("""(^|[\s(])-(?=\d)""")) { "${it.groupValues[1]} minus " }
            .replace("(", " open bracket ").replace(")", " close bracket ")
            .replace("/", " divided by ")
        return t.replace(Regex("""\s+"""), " ").trim()
    }

    /** The prompt, then every option as its own utterance, so one never runs into the next. */
    fun utterances(prompt: String, choices: List<String>): List<String> =
        listOf(say(prompt)) + choices.mapIndexed { i, c -> "Option ${'A' + i}. ${say(c)}" }
}
