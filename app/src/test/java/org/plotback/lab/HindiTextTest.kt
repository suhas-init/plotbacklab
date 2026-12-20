package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import org.plotback.lab.domain.HindiText

/**
 * Every English sentence wrapped with tx(…) or en(…) in the session models must have a Hindi entry,
 * so nothing the student hears or reads in Hindi ever falls back to English. Also checks that each
 * `%s` placeholder survives translation in the same count, and that no source key is orphaned.
 */
class HindiTextTest {
    private val dir get() = listOf("src/main/java/org/plotback/lab", "app/src/main/java/org/plotback/lab")
        .map(::File).first { it.exists() }

    /** First string literal after a tx( or en( call, with \" unescaped. */
    private fun keys(regex: Regex, text: String): List<String> =
        regex.findAll(text).map { it.groupValues[1].replace("\\\"", "\"") }.toList()

    private val txKeys by lazy {
        val out = LinkedHashMap<String, MutableList<String>>()
        dir.walkTopDown().filter { it.extension == "kt" }.sortedBy { it.path }.forEach { file ->
            val text = file.readText()
            // Skip the string inside the tx(…)? comment of Say.kt itself.
            keys(Regex("""\btx\(\s*"((?:[^"\\]|\\.)*)"""", RegexOption.DOT_MATCHES_ALL), text)
                .forEach { out.getOrPut(it) { mutableListOf() }.add(file.name) }
            keys(Regex("""\ben\(\s*"((?:[^"\\]|\\.)*)"""", RegexOption.DOT_MATCHES_ALL), text)
                .forEach { out.getOrPut(it) { mutableListOf() }.add(file.name) }
        }
        out
    }

    @Test fun everyWrappedSentenceHasAHindiEntry() {
        val missing = txKeys.keys - HindiText.map.keys
        assertTrue("no Hindi entry for: $missing", missing.isEmpty())
    }

    @Test fun everyHindiEntryIsStillUsedSomewhere() {
        val orphaned = HindiText.map.keys - txKeys.keys
        assertTrue("Hindi entry not used in any source: $orphaned", orphaned.isEmpty())
    }

    @Test fun placeholdersMatchInCount() {
        fun String.holders() = windowed(2, 1, partialWindows = false).count { it == "%s" }
        val bad = txKeys.keys.filter { it.holders() != (HindiText.map[it]?.holders() ?: -1) }
        assertTrue("placeholder count mismatch: $bad", bad.isEmpty())
    }

    @Test fun hindiIsDevanagariAndNotBlank() {
        val bad = HindiText.map.filter { (en, hi0) ->
            val hi = hi0.replace("%s", "")
            hi.isBlank() || (!hi.any { it.code in 0x900..0x97F } && hi.any { it.isLetter() }) || !en.any { it.isLetterOrDigit() }
        }.keys
        assertTrue("bad entries: $bad", bad.isEmpty())
    }
}
