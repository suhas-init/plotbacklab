package org.plotback.lab.tutor

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.plotback.lab.LabPage
import org.plotback.lab.notesFor

/** Builds and caches one engine per corpus version, off the UI thread when prewarmed. */
object TutorRuntime {
    const val ASSET = "tutor/plotback_corpus_v1.txt"
    private val lock = Any()
    @Volatile private var cached: Pair<Int, TutorEngine>? = null
    @Volatile var lastErrors: List<String> = emptyList()
        private set
    @Volatile var usingFallback = false
        private set

    fun peek(): TutorEngine? = cached?.second

    /** Synchronous only if nothing was prewarmed; indexing 50 short passages takes a few milliseconds. */
    fun load(context: Context): TutorEngine = cached?.second ?: synchronized(lock) {
        cached?.second ?: build(context).also { cached = it }.second
    }

    suspend fun prewarm(context: Context) { if (cached == null) withContext(Dispatchers.Default) { load(context) } }

    internal fun reset() { synchronized(lock) { cached = null } }

    private fun build(context: Context): Pair<Int, TutorEngine> {
        val raw = try { context.assets.open(ASSET).bufferedReader().use { it.readText() } } catch (_: Exception) { "" }
        val report = CorpusParser.parse(raw)
        lastErrors = report.errors
        usingFallback = report.passages.isEmpty()
        val passages = report.passages.ifEmpty { fallbackPassages() }
        return report.version to TutorEngine(Retriever(passages))
    }

    /** Build 2's eight notes, used only when the bundled corpus cannot be read. */
    fun fallbackPassages(): List<Passage> = listOf(LabPage.LIGHT, LabPage.TILT, LabPage.SIM).flatMap { page ->
        notesFor(page).mapIndexed { i, n ->
            Passage("B2-FALLBACK-${page.name}-${i + 1}", page.name.lowercase(), setOf(page.name) + if (page == LabPage.LIGHT) setOf("EVIDENCE") else emptySet(),
                "school", "fact", emptySet(), n.terms, n.question, n.passage, n.source, "", "", Provenance.APP, "carried")
        }
    }
}
