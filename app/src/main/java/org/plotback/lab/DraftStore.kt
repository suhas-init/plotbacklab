package org.plotback.lab

import android.util.AtomicFile
import java.io.File

/**
 * Small bounded store for in-progress work such as an unfinished investigation or exam attempt.
 * One file per key, replaced atomically: a failed write leaves the previous draft intact.
 * Drafts stay on this phone, are never exported, and are removed when the work is finished or cleared.
 */
internal interface DraftStore {
    fun write(key: String, json: String): Boolean
    fun read(key: String): String?
    fun delete(key: String)
}

internal class FileDraftStore(private val dir: File) : DraftStore {
    private fun file(key: String): AtomicFile {
        require(key.matches(Regex("[a-z0-9-]{1,48}")))
        return AtomicFile(File(dir, "$key.json"))
    }

    override fun write(key: String, json: String): Boolean {
        if (json.length > MAX) return false
        if (json.isEmpty()) { delete(key); return true }
        val target = file(key)
        dir.mkdirs()
        val out = runCatching { target.startWrite() }.getOrNull() ?: return false
        return try {
            out.write(json.toByteArray(Charsets.UTF_8))
            target.finishWrite(out)
            true
        } catch (failure: java.io.IOException) {
            target.failWrite(out)
            false
        }
    }

    override fun read(key: String): String? = runCatching {
        val f = file(key)
        if (f.baseFile.exists() || File(f.baseFile.path + ".new").exists()) String(f.readFully(), Charsets.UTF_8) else null
    }.getOrNull()

    override fun delete(key: String) { runCatching { file(key).delete() } }

    companion object { const val MAX = 60_000 }
}

/** In-memory store for tests of boundaries that do not need a filesystem. */
internal class MemoryDraftStore : DraftStore {
    val items = linkedMapOf<String, String>()
    var failWrites = false
    override fun write(key: String, json: String): Boolean {
        if (failWrites) return false
        if (json.isEmpty()) items.remove(key) else items[key] = json
        return true
    }
    override fun read(key: String) = items[key]
    override fun delete(key: String) { items.remove(key) }
}
