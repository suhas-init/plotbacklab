package org.plotback.lab

import org.plotback.lab.examcorner.Stage

/** Only command turns on the review surface can arm this gate. No generic yes or ordinal. */
internal class SubmissionGate {
    enum class Result { REQUEST, ACCEPT, CANCEL, OTHER }
    private var armed: String? = null
    val waiting get() = armed != null
    fun reset() { armed = null }
    fun consume(text: String, reviewId: String?): Result {
        val prior = armed
        reset()
        if (reviewId == null) return Result.OTHER
        if (prior != null) return if (prior == reviewId && text in
            listOf("confirm submission", "जमा करने की पुष्टि करें")) Result.ACCEPT else Result.CANCEL
        if (text !in listOf("submit exam", "परीक्षा जमा करें")) return Result.OTHER
        armed = reviewId
        return Result.REQUEST
    }
}

internal fun reviewId(hub: ExamHub): String? = hub.attempt?.takeIf {
    hub.viewing == null && !hub.discardAsked && it.stage in setOf(Stage.REVIEW, Stage.TIME_UP)
}?.let { "${it.attemptId}/${it.stage}" }

private val quantity = Regex("""(?<![\p{L}\p{N}./])([−-]?)(\d+)(?:\.(\d+)|/(\d+))?(?: *(cm|Hz|lux|s|%|°)(?![\p{L}\p{N}²³/]))?(?![\p{L}\p{N}])""")

// Keep the written source untouched. Spell fractional digits individually to retain leading zeros.
internal fun spokenQuantities(text: String, hi: Boolean): String = quantity.replace(text) { match ->
    val (sign, whole, decimal, denominator, unit) = match.destructured
    if (match.range.last + 1 < text.length && text[match.range.last + 1] == '/') return@replace match.value
    fun local(en: String, hindi: String) = if (hi) hindi else en
    buildString {
        if (sign.isNotEmpty()) append(local("minus ", "ऋण "))
        append(whole)
        if (decimal.isNotEmpty()) append(local(" point ", " दशमलव ") + decimal.toList().joinToString(" "))
        if (denominator.isNotEmpty()) append(local(" over ", " बटा ") + denominator)
        append(when (unit) {
            "cm" -> local(" centimetres", " सेंटीमीटर")
            "s" -> local(" seconds", " सेकंड")
            "Hz" -> local(" hertz", " हर्ट्ज़")
            "lux" -> local(" lux", " लक्स")
            "°" -> local(" degrees", " डिग्री")
            "%" -> local(" percent", " प्रतिशत")
            else -> ""
        })
    }
}
