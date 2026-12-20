package org.plotback.lab

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * App language. Adding a language means adding a values-xx resource folder, an entry here and, for lessons,
 * a curriculum/v1/xx folder. Nothing else in the code names a language.
 */
enum class AppLanguage(val tag: String, val nativeName: String) {
    ENGLISH("en", "English"), HINDI("hi", "हिन्दी");

    companion object {
        const val PREFS = "accessibility"
        const val KEY = "language"
        fun from(tag: String?) = entries.firstOrNull { it.tag == tag } ?: ENGLISH
        fun saved(context: Context): AppLanguage? =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)?.let { from(it) }
    }
}

/** Resources for [language] regardless of the phone's own language, so the choice is the student's. */
internal fun Context.withLanguage(language: AppLanguage): Context {
    val locale = Locale.forLanguageTag(language.tag)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}
