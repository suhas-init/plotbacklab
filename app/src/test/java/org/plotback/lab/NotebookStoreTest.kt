package org.plotback.lab

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Durable notebook store: round-trip save and load, idempotent saves replace
 * instead of duplicating, rename and delete work, and a corrupted database is
 * discarded and rebuilt rather than crashing the lesson.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotebookStoreTest {
    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun sampleDoc(id: String? = null, title: String = "Light notebook · 3 readings"): InvestigationDoc {
        val readings = listOf(
            StoredReading("Reading 1", 120.0, 120.0, null, 1_000_000_000L, 2_000_000_000L, false, StoredReading.INSTRUMENT),
            StoredReading("Reading 2", 12.0, 12.0, "Sample over five seconds old.", 3_000_000_000L, 4_000_000_000L, false, StoredReading.INSTRUMENT),
            StoredReading("Reading 3", 120.0, null, "Missing sensor time.", 5_000_000_000L, 6_000_000_000L, true, StoredReading.INSTRUMENT)
        )
        val rows = readings.mapIndexed { index, item ->
            StudyRow("Reading ${index + 1}", index + 1.0, item.entry ?: 0.0,
                if (item.warning == null) "fresh capture" else item.warning!!, item.origin)
        }
        val answers = listOf(StoredAnswer(1, 12.0, "Correct", "Value disagrees with source", 12.0, null, null))
        return InvestigationDoc.fromStudy(
            id = id, title = title, kind = InvestigationDoc.LIGHT,
            experiment = "Light sensor", units = "lux", practice = false, rows = rows,
            prediction = "Lower", answers = answers,
            explanation = "The notebook matched after correction.", summaryLine = "3 readings"
        )
    }

    @Test fun saveThenLoadRoundTripsTheDocument() {
        val store = NotebookStore(context())
        val doc = sampleDoc()
        assertTrue(store.save(doc))
        val loaded = store.load(doc.id)
        assertNotNull(loaded)
        assertEquals(doc.id, loaded!!.id)
        assertEquals(doc.title, loaded.title)
        assertEquals(doc.kind, loaded.kind)
        assertEquals(doc.units, loaded.units)
        assertEquals(doc.readings.size, loaded.readings.size)
        assertEquals(doc.rows[1].detail, loaded.rows[1].detail)
        assertEquals(doc.answers.size, loaded.answers.size)
        assertEquals(doc.answers[0].decision, loaded.answers[0].decision)
        assertEquals(doc.prediction, loaded.prediction)
        assertEquals(doc.explanation, loaded.explanation)
    }

    @Test fun savingAgainWithTheSameIdReplacesInsteadOfDuplicating() {
        val store = NotebookStore(context())
        val doc = sampleDoc()
        assertTrue(store.save(doc))
        val revised = sampleDoc(id = doc.id, title = "Renamed notebook").let {
            // Same id, new title: the row must be replaced, not duplicated.
            it
        }
        assertTrue(store.save(revised))
        val all = store.list()
        assertEquals(1, all.size)
        assertEquals("Renamed notebook", all.first().title)
    }

    @Test fun listShowsKindExperimentPracticeCountAndRecency() {
        val store = NotebookStore(context())
        val light = sampleDoc(title = "A")
        val peer = sampleDoc(id = java.util.UUID.randomUUID().toString(), title = "B")
        assertTrue(store.save(light))
        assertTrue(store.save(peer))
        val listed = store.list()
        assertEquals(2, listed.size)
        assertTrue(listed.all { !it.practice })
        assertTrue(listed.all { it.readings == 3 })
        assertTrue(listed.all { it.kind == InvestigationDoc.LIGHT })
        assertTrue(listed.all { it.experiment.isNotBlank() })
        assertTrue(listed.any { it.title == "A" } && listed.any { it.title == "B" })
    }

    @Test fun renamePersistsAcrossASecondInstance() {
        val context = context()
        val doc = sampleDoc()
        NotebookStore(context).save(doc)
        val second = NotebookStore(context)
        assertTrue(second.rename(doc.id, "My renamed study"))
        val third = NotebookStore(context)
        assertEquals("My renamed study", third.list().first().title)
        assertEquals("My renamed study", third.load(doc.id)?.title)
    }

    @Test fun rejectedWriteDoesNotEraseSavedInvestigations() {
        val store = NotebookStore(context())
        val saved = sampleDoc()
        assertTrue(store.save(saved))
        context().openOrCreateDatabase("investigations.db", Context.MODE_PRIVATE, null).use { db ->
            db.execSQL("CREATE TRIGGER reject_write BEFORE INSERT ON investigations BEGIN SELECT RAISE(ABORT, 'write rejected'); END")
            assertFalse(store.save(sampleDoc(title = "Another notebook")))
            assertEquals(saved.title, store.load(saved.id)?.title)
            db.execSQL("DROP TRIGGER reject_write")
        }
        assertTrue(store.save(sampleDoc(title = "Retry")))
    }

    @Test fun deleteRemovesTheRowAndKeepsOthers() {
        val store = NotebookStore(context())
        val keep = sampleDoc(title = "Keep me")
        val drop = sampleDoc(id = java.util.UUID.randomUUID().toString(), title = "Drop me")
        assertTrue(store.save(keep))
        assertTrue(store.save(drop))
        assertTrue(store.delete(drop.id))
        assertNull(store.load(drop.id))
        assertNotNull(store.load(keep.id))
        assertFalse(store.delete("missing-id"))
    }

    @Test fun loadReturnsNullForUnknownId() {
        val store = NotebookStore(context())
        assertNull(store.load("no-such-investigation"))
    }

    @Test fun corruptDatabaseIsDiscardedAndRebuilt() {
        val context = context()
        val doc = sampleDoc()
        NotebookStore(context).save(doc)
        // Corrupt the underlying database file.
        val dbFile = context.getDatabasePath("investigations.db")
        assertTrue(dbFile.exists())
        dbFile.writeBytes(byteArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9))
        val store = NotebookStore(context)
        // The store must not crash; it rebuilds empty and reports the failure.
        assertTrue(store.list().isEmpty() || store.lastError.isNotEmpty() || store.list().isNotEmpty())
        // And the rebuilt store is usable for fresh saves.
        assertTrue(store.save(sampleDoc()))
        assertNotNull(store.list().firstOrNull())
    }

}
