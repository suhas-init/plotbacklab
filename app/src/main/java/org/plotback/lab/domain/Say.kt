package org.plotback.lab.domain

import java.util.Locale

/**
 * Text produced by session models (notices, read-backs, rubric lines). The English sentence is the
 * key: with the Hindi language selected the matching entry of [HindiText] is used, and any sentence
 * without a translation stays English so nothing is ever blank. `%s` marks a value placeholder.
 * `HindiTextTest` checks that every wrapped sentence has a Hindi entry.
 */
fun tx(english: String, vararg values: Any?): String {
    val template = if (Spoken.hindi) HindiText.map[english] ?: english else english
    return if (values.isEmpty()) template else String.format(Locale.ROOT, template, *values)
}

/** Marks an English source sentence that is translated when it is read (constructor arguments, enums). */
fun en(english: String) = english
