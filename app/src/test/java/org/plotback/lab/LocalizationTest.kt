package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Static checks of the Android string resources: nothing missing, placeholders identical, numbers unchanged. */
class LocalizationTest {
    private fun load(path: String): Map<String, String> {
        val file = listOf("src/main/res/$path", "app/src/main/res/$path").map(::File).first { it.exists() }
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { nodes.item(it).attributes.getNamedItem("name").nodeValue to nodes.item(it).textContent }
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
