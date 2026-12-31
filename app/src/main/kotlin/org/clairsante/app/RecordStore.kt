package org.clairsante.app

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteOpenHelper

data class Patient(val id: Long, val name: String, val birthDate: String)
data class SavedVisit(val savedAt: Long, val recordingAgreed: Boolean, val note: List<Entry>, val items: List<Item>)

/** Demo database on the phone, encrypted. Still made-up data only: there is no backup or access log. */
class RecordStore(context: Context, name: String? = NAME) :
    SQLiteOpenHelper(context, name, password(context), null, 3, 0, null, null, false) {
    override fun onConfigure(db: SQLiteDatabase) = db.setForeignKeyConstraintsEnabled(true)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE patient($ID, name TEXT NOT NULL, birth_date TEXT NOT NULL DEFAULT '')")
        db.execSQL(
            "CREATE TABLE visit($ID, patient_id INTEGER NOT NULL REFERENCES patient(id) ON DELETE CASCADE, " +
                "saved_at INTEGER NOT NULL, recording_agreed INTEGER NOT NULL DEFAULT 0)",
        )
        db.execSQL("CREATE TABLE note_sentence($ID, $VISIT, section TEXT NOT NULL, text TEXT NOT NULL)")
        db.execSQL("CREATE TABLE allergy($ID, $VISIT, substance TEXT NOT NULL, status TEXT NOT NULL, source TEXT NOT NULL)")
        db.execSQL("CREATE TABLE medication($ID, $VISIT, name TEXT NOT NULL, dose TEXT NOT NULL, unit TEXT NOT NULL, details TEXT NOT NULL, source TEXT NOT NULL)")
        db.execSQL("CREATE TABLE observation($ID, $VISIT, type TEXT NOT NULL, value TEXT NOT NULL, unit TEXT NOT NULL, source TEXT NOT NULL)")
        createResultTables(db)
        createDraftTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE patient ADD COLUMN birth_date TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE visit ADD COLUMN recording_agreed INTEGER NOT NULL DEFAULT 0")
            createResultTables(db)
        }
        if (oldVersion < 3) createDraftTable(db)
    }

    private fun createDraftTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE draft($ID, updated_at INTEGER NOT NULL, data TEXT NOT NULL)")
    }

    /** Creates or replaces an unfinished visit and returns its id. */
    fun saveDraft(id: Long?, draft: Draft): Long {
        val row = ContentValues()
        id?.let { row.put("id", it) }
        row.put("updated_at", System.currentTimeMillis())
        row.put("data", draft.toJson())
        return writableDatabase.insertWithOnConflict("draft", null, row, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun drafts(): List<SavedDraft> = rows("SELECT id, updated_at, data FROM draft ORDER BY updated_at DESC") {
        SavedDraft(it.getLong(0), it.getLong(1), Draft.fromJson(it.getString(2)))
    }

    fun deleteDraft(id: Long) {
        writableDatabase.delete("draft", "id = $id", emptyArray<String>())
    }

    private fun createResultTables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE test($ID, $VISIT, name TEXT NOT NULL, result TEXT NOT NULL, unit TEXT NOT NULL, source TEXT NOT NULL)")
        db.execSQL("CREATE TABLE imaging($ID, $VISIT, exam TEXT NOT NULL, report TEXT NOT NULL, source TEXT NOT NULL)")
    }

    /** Two patients may share a name; they are never merged. */
    fun addPatient(name: String, birthDate: String): Long {
        require(name.isNotBlank()) { "A name is required" }
        return writableDatabase.add("patient", "name" to name.trim(), "birth_date" to birthDate.trim())
    }

    /** Saves the whole visit or nothing. */
    fun save(patientId: Long, recordingAgreed: Boolean, note: List<Entry>, items: List<Item>, draftId: Long? = null) {
        require(items.all { it.confirmed && it.complete }) { "Every item must be confirmed" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val visit = db.add(
                "visit",
                "patient_id" to patientId,
                "saved_at" to System.currentTimeMillis(),
                "recording_agreed" to if (recordingAgreed) 1L else 0L,
            )
            note.forEach { db.add("note_sentence", "visit_id" to visit, "section" to it.section, "text" to it.text) }
            items.forEach { item ->
                val columns = columns(item.kind)
                val values = item.values.mapIndexed { i, value -> columns[i] to value.trim() }
                db.add(table(item.kind), "visit_id" to visit, "source" to item.source, *values.toTypedArray())
            }
            // The unfinished copy goes in the same transaction.
            draftId?.let { db.delete("draft", "id = $it", emptyArray<String>()) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun patients(): List<Patient> = rows("SELECT id, name, birth_date FROM patient ORDER BY name COLLATE NOCASE, id") {
        Patient(it.getLong(0), it.getString(1), it.getString(2))
    }

    /** Newest first, for one patient only. */
    fun visits(patientId: Long): List<SavedVisit> = visitsByPatient()[patientId].orEmpty()

    /** Reads everything with one query per table, however many visits there are. */
    fun visitsByPatient(): Map<Long, List<SavedVisit>> {
        val notes = rows("SELECT visit_id, id, text, section FROM note_sentence ORDER BY id") {
            it.getLong(0) to Entry(it.getInt(1), it.getString(2), it.getString(3))
        }
            .groupBy({ it.first }, { it.second })
        val items = Kind.entries.flatMap { kind ->
            val columns = columns(kind)
            rows("SELECT visit_id, source, ${columns.joinToString()} FROM ${table(kind)} ORDER BY id") { c ->
                c.getLong(0) to Item(kind, columns.indices.map { c.getString(it + 2) }, c.getString(1), confirmed = true)
            }
        }.groupBy({ it.first }, { it.second })
        return rows("SELECT id, patient_id, saved_at, recording_agreed FROM visit ORDER BY id DESC") { row ->
            val id = row.getLong(0)
            row.getLong(1) to SavedVisit(row.getLong(2), row.getInt(3) == 1, notes[id].orEmpty(), items[id].orEmpty())
        }.groupBy({ it.first }, { it.second })
    }

    fun deleteAll() {
        writableDatabase.delete("patient", null, emptyArray<String>())
        writableDatabase.delete("draft", null, emptyArray<String>())
    }

    private fun table(kind: Kind) = kind.name.lowercase()

    private fun columns(kind: Kind) = when (kind) {
        Kind.ALLERGY -> listOf("substance", "status")
        Kind.MEDICATION -> listOf("name", "dose", "unit", "details")
        Kind.OBSERVATION -> listOf("type", "value", "unit")
        Kind.TEST -> listOf("name", "result", "unit")
        Kind.IMAGING -> listOf("exam", "report")
    }

    private fun SQLiteDatabase.add(table: String, vararg values: Pair<String, Any>): Long {
        val row = ContentValues()
        values.forEach { (column, value) -> if (value is Long) row.put(column, value) else row.put(column, value.toString()) }
        return insertOrThrow(table, null, row)
    }

    private fun <T> rows(sql: String, read: (Cursor) -> T): List<T> =
        readableDatabase.rawQuery(sql, emptyArray<String>()).use { cursor ->
            buildList { while (cursor.moveToNext()) add(read(cursor)) }
        }

    companion object {
        const val NAME = "clairsante-secure.db"

        private fun password(context: Context): String {
            System.loadLibrary("sqlcipher")
            // The unencrypted demo database of earlier versions.
            context.deleteDatabase("clairsante.db")
            return DatabaseKey.get(context)
        }

        private const val ID = "id INTEGER PRIMARY KEY AUTOINCREMENT"
        private const val VISIT = "visit_id INTEGER NOT NULL REFERENCES visit(id) ON DELETE CASCADE"
    }
}
