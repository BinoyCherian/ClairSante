package org.clairsante.app

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Patient(val id: Long, val name: String)
data class SavedVisit(val patient: String, val savedAt: Long, val note: List<String>, val items: List<Item>)

/** Demo database on the phone. It is not encrypted: made-up data only. */
class RecordStore(context: Context, name: String? = "clairsante.db") : SQLiteOpenHelper(context, name, null, 1) {
    override fun onConfigure(db: SQLiteDatabase) = db.setForeignKeyConstraintsEnabled(true)

    override fun onCreate(db: SQLiteDatabase) {
        val id = "id INTEGER PRIMARY KEY AUTOINCREMENT"
        val visit = "visit_id INTEGER NOT NULL REFERENCES visit(id) ON DELETE CASCADE"
        db.execSQL("CREATE TABLE patient($id, name TEXT NOT NULL)")
        db.execSQL("CREATE TABLE visit($id, patient_id INTEGER NOT NULL REFERENCES patient(id) ON DELETE CASCADE, saved_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE note_sentence($id, $visit, section TEXT NOT NULL, text TEXT NOT NULL)")
        db.execSQL("CREATE TABLE allergy($id, $visit, substance TEXT NOT NULL, status TEXT NOT NULL, source TEXT NOT NULL)")
        db.execSQL("CREATE TABLE medication($id, $visit, name TEXT NOT NULL, dose TEXT NOT NULL, unit TEXT NOT NULL, details TEXT NOT NULL, source TEXT NOT NULL)")
        db.execSQL("CREATE TABLE observation($id, $visit, type TEXT NOT NULL, value TEXT NOT NULL, unit TEXT NOT NULL, source TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** Saves everything or nothing. [patientId] null means a new patient called [newName]. */
    fun save(patientId: Long?, newName: String, note: List<Entry>, items: List<Item>) {
        require(items.all { it.confirmed && it.complete }) { "Every item must be confirmed" }
        require(patientId != null || newName.isNotBlank()) { "A patient is required" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val patient = patientId ?: db.add("patient", "name" to newName.trim())
            val visit = db.add("visit", "patient_id" to patient, "saved_at" to System.currentTimeMillis())
            note.forEach { db.add("note_sentence", "visit_id" to visit, "section" to it.section.name, "text" to it.text) }
            items.forEach { item ->
                val columns = columns(item.kind)
                val values = item.values.mapIndexed { i, value -> columns[i] to value.trim() }
                db.add(table(item.kind), "visit_id" to visit, "source" to item.source, *values.toTypedArray())
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun patients(): List<Patient> = rows("SELECT id, name FROM patient ORDER BY name") { Patient(it.getLong(0), it.getString(1)) }

    fun visits(): List<SavedVisit> = rows(
        "SELECT visit.id, patient.name, saved_at FROM visit JOIN patient ON patient.id = patient_id ORDER BY visit.id DESC",
    ) { row ->
        val id = row.getLong(0)
        val note = rows("SELECT text FROM note_sentence WHERE visit_id = $id ORDER BY id") { it.getString(0) }
        val items = Kind.entries.flatMap { kind ->
            val columns = columns(kind)
            rows("SELECT ${columns.joinToString()}, source FROM ${table(kind)} WHERE visit_id = $id ORDER BY id") { c ->
                Item(kind, columns.indices.map { c.getString(it) }, c.getString(columns.size), confirmed = true)
            }
        }
        SavedVisit(row.getString(1), row.getLong(2), note, items)
    }

    fun deleteAll() {
        writableDatabase.delete("patient", null, null)
    }

    private fun table(kind: Kind) = kind.name.lowercase()

    private fun columns(kind: Kind) = when (kind) {
        Kind.ALLERGY -> listOf("substance", "status")
        Kind.MEDICATION -> listOf("name", "dose", "unit", "details")
        Kind.OBSERVATION -> listOf("type", "value", "unit")
    }

    private fun SQLiteDatabase.add(table: String, vararg values: Pair<String, Any>): Long {
        val row = ContentValues()
        values.forEach { (column, value) -> if (value is Long) row.put(column, value) else row.put(column, value.toString()) }
        return insertOrThrow(table, null, row)
    }

    private fun <T> rows(sql: String, read: (Cursor) -> T): List<T> =
        readableDatabase.rawQuery(sql, null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(read(cursor)) }
        }
}
