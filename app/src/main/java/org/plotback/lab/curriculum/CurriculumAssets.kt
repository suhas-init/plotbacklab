package org.plotback.lab.curriculum

import android.content.Context

/**
 * Reads the packaged assets. For a language other than English the translated files are used when they are
 * complete and valid; otherwise English is used, so a bad translation never removes an activity.
 * Shipped content first, then the labelled built-in fallback. Never throws.
 */
fun CurriculumReader.fromAssets(context: Context, tag: String = "en"): Bank {
    val open = { path: String -> runCatching { context.assets.open(path).use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull() }
    val english = load(open)
    if (tag == "en") return english
    val translated = read(open("curriculum/v1/$tag/activities.json"), open("curriculum/v1/$tag/questions.json"), Origin.SHIPPED)
    val sameShape = translated.usable && translated.issues.isEmpty() &&
        translated.activities.map { it.id } == english.activities.map { it.id } &&
        translated.questions.map { it.id } == english.questions.map { it.id } &&
        translated.questions.map { it.correctIndex } == english.questions.map { it.correctIndex }
    return if (sameShape) translated else english
}
