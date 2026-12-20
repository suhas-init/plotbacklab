package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Static checks of the Android string resources: nothing missing, placeholders identical, numbers unchanged. */
class LocalizationTest {
    /** Reads every strings*.xml in the folder, so a screen's strings can live in their own file. */
    private fun load(path: String): Map<String, String> {
        val dir = listOf("src/main/res/$path", "app/src/main/res/$path").map(::File).first { it.exists() }.parentFile
        val out = LinkedHashMap<String, String>()
        dir.listFiles { f -> f.name.startsWith("strings") && f.name.endsWith(".xml") }!!.sortedBy { it.name }.forEach { file ->
            val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
            for (i in 0 until nodes.length) {
                val name = nodes.item(i).attributes.getNamedItem("name").nodeValue
                check(name !in out) { "duplicate string $name" }
                out[name] = nodes.item(i).textContent
            }
        }
        return out
    }
    private val en by lazy { load("values/strings.xml") }
    private val hi by lazy { load("values-hi/strings.xml") }
    private val placeholder = Regex("%\\d\\$[sd]")
    private val digits = Regex("\\d+(?:\\.\\d+)?")

    @Test fun everyEnglishStringHasAHindiOneAndNothingIsOrphaned() {
        assertTrue(en.size > 200)
        assertEquals("missing in Hindi: ${en.keys - hi.keys}", emptySet<String>(), en.keys - hi.keys)
        assertEquals("only in Hindi: ${hi.keys - en.keys}", emptySet<String>(), hi.keys - en.keys)
    }

    @Test fun placeholdersMatchInNumberAndKind() {
        val bad = en.filter { (k, v) -> placeholder.findAll(v).map { it.value }.sorted().toList() !=
            placeholder.findAll(hi.getValue(k)).map { it.value }.sorted().toList() }.keys
        assertTrue("placeholder mismatch: $bad", bad.isEmpty())
    }

    @Test fun numbersInTheTextAreNotChangedByTranslation() {
        val bad = en.filter { (k, v) -> digits.findAll(v.replace(placeholder, "")).map { it.value }.sorted().toList() !=
            digits.findAll(hi.getValue(k).replace(placeholder, "")).map { it.value }.sorted().toList() }.keys
        assertTrue("numbers differ: $bad", bad.isEmpty())
    }

    @Test fun hindiTextIsDevanagariExceptNamesAndEmptyForNothing() {
        val allowedLatin = setOf("page_home_title", "page_faulty_title")
        val bad = hi.filter { (k, v) -> v.isBlank() || (k !in allowedLatin && k != "act_meta" && v.none { it in '\u0900'..'\u097F' }) }.keys
        assertTrue("not Hindi: $bad", bad.isEmpty())
    }

    @Test fun hindiDoesNotJustCopyEnglishExceptSharedNames() {
        val same = en.filter { (k, v) -> hi[k] == v }.keys
        assertTrue("untranslated: $same", same.all { it == "page_home_title" || it == "act_meta" })
    }
}
