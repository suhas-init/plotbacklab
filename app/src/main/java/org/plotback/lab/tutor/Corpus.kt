package org.plotback.lab.tutor

/** How a passage may be described to the student. */
enum class Provenance { CURRICULAR, APP, ORIGINAL }

/** A short original summary with a verified-or-labelled source. Never executable. */
data class Passage(
    val id: String,
    val topic: String,
    val labs: Set<String>,
    val level: String,
    val kind: String,
    val units: Set<String>,
    val aliases: String,
    val question: String,
    val text: String,
    val source: String,
    val url: String,
    val locator: String,
    val provenance: Provenance,
    val checked: String
) {
    /** Speakable citation. The URL is secondary and is never spoken. */
    val citation: String get() = source
}

data class CorpusReport(val version: Int, val passages: List<Passage>, val errors: List<String>) {
    val valid get() = errors.isEmpty()
}

object CorpusParser {
    val knownLabs = setOf("LIGHT", "TILT", "SIM", "CAMERA", "SOUND", "EVIDENCE", "DISSOLVE")
    private val kinds = setOf("fact", "app", "teaching")
    private val required = listOf("id", "topic", "labs", "level", "kind", "aliases", "question", "text", "source", "provenance", "checked")
    private val idPattern = Regex("[A-Z0-9]+(-[A-Z0-9]+)+")

    /** Parses blank-line separated "key: value" blocks. Malformed blocks are reported and skipped. */
    fun parse(raw: String): CorpusReport {
        val errors = mutableListOf<String>()
        var version = 0
        val passages = mutableListOf<Passage>()
        val seen = HashSet<String>()
        for (block in raw.replace("\r\n", "\n").split(Regex("\n\\s*\n"))) {
            val fields = LinkedHashMap<String, String>()
            var bad = false
            for (line in block.lines()) {
                if (line.isBlank() || line.startsWith("#")) continue
                val colon = line.indexOf(':')
                if (colon <= 0) { errors += "malformed line: ${line.take(40)}"; bad = true; continue }
                val key = line.substring(0, colon).trim()
                if (key in fields) { errors += "repeated field $key in ${fields["id"] ?: "block"}"; bad = true }
                fields[key] = line.substring(colon + 1).trim()
            }
            if (fields.isEmpty()) continue
            if (fields.keys == setOf("version")) { version = fields["version"]?.toIntOrNull() ?: 0; continue }
            val id = fields["id"].orEmpty()
            val label = id.ifEmpty { "(no id)" }
            for (key in required) if (fields[key].isNullOrBlank() && key != "aliases") { errors += "$label missing $key"; bad = true }
            if (id.isNotEmpty() && !idPattern.matches(id)) { errors += "$label has a malformed id"; bad = true }
            if (id.isNotEmpty() && !seen.add(id)) { errors += "duplicate id $id"; bad = true }
            if (fields["kind"] !in kinds) { errors += "$label has an unknown kind"; bad = true }
            val provenance = Provenance.entries.firstOrNull { it.name.equals(fields["provenance"], true) }
            if (provenance == null) { errors += "$label has an unknown provenance"; bad = true }
            val labs = fields["labs"].orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            if (labs.isEmpty() || !knownLabs.containsAll(labs)) { errors += "$label has an unknown lab"; bad = true }
            if (provenance == Provenance.CURRICULAR && fields["url"].isNullOrBlank()) { errors += "$label cites a reference without a URL"; bad = true }
            val url = fields["url"].orEmpty()
            if (url.isNotEmpty() && !url.startsWith("https://")) { errors += "$label URL must be https"; bad = true }
            val text = fields["text"].orEmpty()
            if (text.length !in 40..500) { errors += "$label text length ${text.length} outside 40..500"; bad = true }
            if (fields["question"].orEmpty().let { it.length > 120 || !it.endsWith("?") }) { errors += "$label question must be a short question"; bad = true }
            if (bad || provenance == null) continue
            passages += Passage(
                id, fields.getValue("topic"), labs, fields.getValue("level"), fields.getValue("kind"),
                fields["units"].orEmpty().split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet(),
                fields["aliases"].orEmpty(), fields.getValue("question"), text, fields.getValue("source"),
                url, fields["locator"].orEmpty(), provenance, fields.getValue("checked")
            )
        }
        if (version <= 0) errors += "missing corpus version"
        return CorpusReport(version, passages, errors)
    }
}
