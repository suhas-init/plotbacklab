package org.plotback.lab

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteException
import androidx.core.database.sqlite.transaction
import android.database.sqlite.SQLiteOpenHelper

internal data class SavedSummary(
    val id: String, val title: String, val kind: String, val experiment: String,
    val practice: Boolean, val readings: Int, val updatedMs: Long
)

/**
 * Local transactional store for explicitly saved investigations. The table stores one
 * JSON document per investigation, so a schema change inside the document can migrate
 * old rows without losing them. Every write happens inside one transaction: an
 * interrupted process leaves either the previous document or the new one, never half
 * of either. Saving again with the same identifier replaces that document once
 * (idempotent). Only reported database corruption triggers a rebuild so the
 * lesson keeps working; the failure is reported through [lastError].
 */
internal class NotebookStore(context: Context) {
    private val appContext = context.applicationContext
    private var helper: Helper = Helper(appContext)
    var lastError = ""
        private set

    private class Helper(context: Context) : SQLiteOpenHelper(context, NAME, null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("""CREATE TABLE investigations(
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                kind TEXT NOT NULL,
                experiment TEXT NOT NULL,
                practice INTEGER NOT NULL,
                readings INTEGER NOT NULL,
                created_ms INTEGER NOT NULL,
                updated_ms INTEGER NOT NULL,
                document TEXT NOT NULL)""")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // Schema 1 is the first version. Later versions must migrate rows explicitly.
        }
    }

    /** Storage pressure or a busy database must never trigger destructive recovery. */
    private fun <T> attempt(block: () -> T): T? = try {
        block()
    } catch (broken: SQLiteDatabaseCorruptException) {
        lastError = "Notebook storage was damaged and has been rebuilt. " +
            "Saved investigations from before the damage may be lost."
        runCatching { helper.writableDatabase.close() }
        runCatching { appContext.deleteDatabase(NAME) }
        helper = Helper(appContext)
        runCatching(block).getOrNull()
    } catch (failure: SQLiteException) {
        lastError = "Notebook storage is unavailable. Check free space and try again."
        null
    }

    fun save(doc: InvestigationDoc): Boolean = attempt {
        val db = helper.writableDatabase
        db.transaction {
            val row = ContentValues().apply {
                put("id", doc.id)
                put("title", doc.title.take(80))
                put("kind", doc.kind)
                put("experiment", doc.experiment.take(80))
                put("practice", if (doc.practice) 1 else 0)
                put("readings", doc.readings.size)
                put("created_ms", doc.createdMs)
                put("updated_ms", System.currentTimeMillis())
                put("document", doc.toJson())
            }
            db.insertWithOnConflict("investigations", null, row, SQLiteDatabase.CONFLICT_REPLACE) != -1L
        }
    } ?: false

    fun list(): List<SavedSummary> = attempt {
        helper.readableDatabase.query("investigations",
            arrayOf("id", "title", "kind", "experiment", "practice", "readings", "updated_ms"),
            null, null, null, null, "updated_ms DESC").use { cursor ->
            val result = ArrayList<SavedSummary>(cursor.count)
            while (cursor.moveToNext()) {
                result.add(SavedSummary(cursor.getString(0), cursor.getString(1), cursor.getString(2),
                    cursor.getString(3), cursor.getInt(4) != 0, cursor.getInt(5), cursor.getLong(6)))
            }
            result
        }
    } ?: emptyList()

    fun load(id: String): InvestigationDoc? = attempt {
        helper.readableDatabase.query("investigations", arrayOf("document", "title"),
            "id = ?", arrayOf(id), null, null, null).use { cursor ->
            if (cursor.moveToFirst()) InvestigationDoc.fromJson(cursor.getString(0))?.apply {
                // Rename updates the indexed title without rewriting the original evidence.
                title = cursor.getString(1)
            } else null
        }
    }

    fun rename(id: String, title: String): Boolean = attempt {
        val clean = title.trim().take(80)
        if (clean.isEmpty()) return@attempt false
        helper.writableDatabase.update("investigations",
            ContentValues().apply { put("title", clean) }, "id = ?", arrayOf(id)) > 0
    } ?: false

    fun delete(id: String): Boolean = attempt {
        helper.writableDatabase.delete("investigations", "id = ?", arrayOf(id)) > 0
    } ?: false

    companion object {
        private const val NAME = "investigations.db"
    }
}
