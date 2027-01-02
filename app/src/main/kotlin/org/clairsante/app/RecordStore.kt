package org.clairsante.app

import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteOpenHelper

/** [former] lists earlier names and merged duplicates, so a correction hides nothing. */
data class Patient(
    val id: Long,
    val name: String,
    val birthDate: String,
    val former: String = "",
    /** A hospital number or INS as typed. Nothing has checked it. */
    val identifier: String = "",
)

/** A PDF exactly as it was shared. */
data class Issued(val id: Long, val visitId: Long, val title: String, val createdAt: Long, val author: String)

data class SavedVisit(
    val id: Long,
    val savedAt: Long,
    val recordingAgreed: Boolean,
    val note: List<Entry>,
    val items: List<Item>,
    /** The visit this one corrects. */
    val amends: Long? = null,
    val photos: List<Long> = emptyList(),
    /** A later correction exists. The visit stays readable. */
    val replaced: Boolean = false,
    /** Who confirmed the visit, as set on this phone. */
    val author: String = "",
    /** What made the draft. */
    val engine: String = "",
    /** The patient said no to being recorded. */
    val declined: Boolean = false,
    /** Dictated with the patient not present. */
    val alone: Boolean = false,
)

/** The bits of the recording_agreed column. */
private const val AGREED = 1
private const val DECLINED = 2
private const val ALONE = 4

/** Demo database on the phone, encrypted. Still made-up data only: reading a record is not logged. */
class RecordStore(context: Context, name: String? = NAME) :
    SQLiteOpenHelper(context, name, password(context), null, 5, 0, null, null, false) {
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
        createToolTables(db)
        createTraceTables(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE patient ADD COLUMN birth_date TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE visit ADD COLUMN recording_agreed INTEGER NOT NULL DEFAULT 0")
            createResultTables(db)
        }
        if (oldVersion < 3) createDraftTable(db)
        if (oldVersion < 4) createToolTables(db)
        if (oldVersion < 5) createTraceTables(db)
    }

    private fun createDraftTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE draft($ID, updated_at INTEGER NOT NULL, data TEXT NOT NULL)")
    }

    private fun createToolTables(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE patient ADD COLUMN former TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE visit ADD COLUMN amends INTEGER")
        db.execSQL(
            "CREATE TABLE follow_up($ID, patient_id INTEGER NOT NULL REFERENCES patient(id) ON DELETE CASCADE, " +
                "due INTEGER NOT NULL, text TEXT NOT NULL, done INTEGER NOT NULL DEFAULT 0)",
        )
        // A picture has no visit until the visit is confirmed.
        db.execSQL("CREATE TABLE photo($ID, visit_id INTEGER REFERENCES visit(id) ON DELETE CASCADE, data BLOB NOT NULL)")
    }

    private fun createTraceTables(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE patient ADD COLUMN identifier TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE visit ADD COLUMN author TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE visit ADD COLUMN engine TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE medication ADD COLUMN status TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "CREATE TABLE document($ID, patient_id INTEGER NOT NULL REFERENCES patient(id) ON DELETE CASCADE, " +
                "visit_id INTEGER NOT NULL, title TEXT NOT NULL, created_at INTEGER NOT NULL, author TEXT NOT NULL, data BLOB NOT NULL)",
        )
        // Only ever added to by the app.
        db.execSQL("CREATE TABLE audit($ID, at INTEGER NOT NULL, who TEXT NOT NULL, action TEXT NOT NULL, detail TEXT NOT NULL)")
    }

    fun addDocument(patientId: Long, visitId: Long, title: String, author: String, data: ByteArray) {
        val row = ContentValues()
        row.put("patient_id", patientId)
        row.put("visit_id", visitId)
        row.put("title", title)
        row.put("created_at", System.currentTimeMillis())
        row.put("author", author)
        row.put("data", data)
        writableDatabase.insertOrThrow("document", null, row)
    }

    fun documents(patientId: Long): List<Issued> =
        rows("SELECT id, visit_id, title, created_at, author FROM document WHERE patient_id = $patientId ORDER BY id DESC") {
            Issued(it.getLong(0), it.getLong(1), it.getString(2), it.getLong(3), it.getString(4))
        }

    fun documentData(id: Long): ByteArray? = rows("SELECT data FROM document WHERE id = $id") { it.getBlob(0) }.firstOrNull()

    fun log(who: String, action: Action, detail: String = "") {
        writableDatabase.add("audit", "at" to System.currentTimeMillis(), "who" to who, "action" to action.name, "detail" to detail)
    }

    fun logEntries(): List<LogEntry> = rows("SELECT at, who, action, detail FROM audit ORDER BY at DESC, id DESC LIMIT 200") {
        LogEntry(it.getLong(0), it.getString(1), it.getString(2), it.getString(3))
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
    fun save(
        patientId: Long,
        recordingAgreed: Boolean,
        note: List<Entry>,
        items: List<Item>,
        draftId: Long? = null,
        amends: Long? = null,
        followUps: List<Planned> = emptyList(),
        photos: List<Long> = emptyList(),
        today: Long = 0,
        author: String = "",
        engine: String = "",
        declined: Boolean = false,
        alone: Boolean = false,
    ) {
        require(items.all { it.confirmed && it.complete }) { "Every item must be confirmed" }
        require(followUps.all { it.confirmed }) { "Every follow-up must be confirmed" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val visit = db.add(
                "visit",
                "patient_id" to patientId,
                "saved_at" to System.currentTimeMillis(),
                "recording_agreed" to (
                    (if (recordingAgreed) AGREED else 0) or (if (declined) DECLINED else 0) or (if (alone) ALONE else 0)
                    ).toLong(),
            )
            amends?.let { db.execSQL("UPDATE visit SET amends = $it WHERE id = $visit") }
            val made = ContentValues()
            made.put("author", author)
            made.put("engine", engine)
            db.update("visit", made, "id = $visit", emptyArray<String>())
            followUps.forEach { db.add("follow_up", "patient_id" to patientId, "due" to today + it.days, "text" to it.text) }
            photos.forEach {
                // A picture of the visit being corrected is copied, so the original keeps its own.
                db.execSQL("INSERT INTO photo(visit_id, data) SELECT $visit, data FROM photo WHERE id = $it AND visit_id IS NOT NULL")
                db.execSQL("UPDATE photo SET visit_id = $visit WHERE id = $it AND visit_id IS NULL")
            }
            note.forEach { db.add("note_sentence", "visit_id" to visit, "section" to it.section, "text" to it.text) }
            items.forEach { item ->
                val columns = columns(item.kind)
                val values = item.values.mapIndexed { i, value -> columns[i] to value.trim() }
                val extra = if (item.kind == Kind.MEDICATION) listOf("status" to item.status) else emptyList()
                db.add(table(item.kind), "visit_id" to visit, "source" to item.source, *(values + extra).toTypedArray())
            }
            // The unfinished copy goes in the same transaction.
            draftId?.let { db.delete("draft", "id = $it", emptyArray<String>()) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun patients(): List<Patient> = rows("SELECT id, name, birth_date, former, identifier FROM patient ORDER BY name COLLATE NOCASE, id") {
        Patient(it.getLong(0), it.getString(1), it.getString(2), it.getString(3), it.getString(4))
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
            val status = if (kind == Kind.MEDICATION) "status" else "''"
            rows("SELECT visit_id, source, $status, ${columns.joinToString()} FROM ${table(kind)} ORDER BY id") { c ->
                val values = columns.indices.map { c.getString(it + 3) }
                c.getLong(0) to Item(kind, values, c.getString(1), confirmed = true, status = c.getString(2))
            }
        }.groupBy({ it.first }, { it.second })
        val photos = rows("SELECT visit_id, id FROM photo WHERE visit_id IS NOT NULL ORDER BY id") { it.getLong(0) to it.getLong(1) }
            .groupBy({ it.first }, { it.second })
        val replaced = rows("SELECT amends FROM visit WHERE amends IS NOT NULL") { it.getLong(0) }.toSet()
        return rows("SELECT id, patient_id, saved_at, recording_agreed, amends, author, engine FROM visit ORDER BY id DESC") { row ->
            val id = row.getLong(0)
            row.getLong(1) to SavedVisit(
                id, row.getLong(2), row.getInt(3) and AGREED != 0, notes[id].orEmpty(), items[id].orEmpty(),
                if (row.isNull(4)) null else row.getLong(4), photos[id].orEmpty(), id in replaced,
                row.getString(5), row.getString(6), row.getInt(3) and DECLINED != 0, row.getInt(3) and ALONE != 0,
            )
        }.groupBy({ it.first }, { it.second })
    }

    fun updatePatient(id: Long, name: String, birthDate: String, identifier: String = "") {
        require(name.isNotBlank()) { "A name is required" }
        val old = patients().first { it.id == id }
        if (old.name == name.trim() && old.birthDate == birthDate.trim() && old.identifier == identifier.trim()) return
        val row = ContentValues()
        row.put("name", name.trim())
        row.put("birth_date", birthDate.trim())
        row.put("identifier", identifier.trim())
        row.put("former", listOf(old.former, label(old)).filter { it.isNotBlank() }.joinToString("; "))
        writableDatabase.update("patient", row, "id = $id", emptyArray<String>())
    }

    private fun label(patient: Patient) = listOf(patient.name, patient.birthDate, patient.identifier).filter { it.isNotBlank() }.joinToString(" ")

    /** Moves everything of [from] to [into] and removes the duplicate. */
    fun merge(from: Long, into: Long) {
        require(from != into)
        val all = patients().associateBy { it.id }
        val gone = all.getValue(from)
        val kept = all.getValue(into)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE visit SET patient_id = $into WHERE patient_id = $from")
            db.execSQL("UPDATE follow_up SET patient_id = $into WHERE patient_id = $from")
            db.execSQL("UPDATE document SET patient_id = $into WHERE patient_id = $from")
            drafts().filter { it.draft.patientId == from }.forEach { saveDraft(it.id, it.draft.copy(patientId = into)) }
            val row = ContentValues()
            row.put("former", listOf(kept.former, label(gone), gone.former).filter { it.isNotBlank() }.joinToString("; "))
            if (kept.identifier.isBlank()) row.put("identifier", gone.identifier)
            db.update("patient", row, "id = $into", emptyArray<String>())
            db.delete("patient", "id = $from", emptyArray<String>())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun followUps(): List<FollowUp> = rows("SELECT id, patient_id, due, text FROM follow_up WHERE done = 0 ORDER BY due, id") {
        FollowUp(it.getLong(0), it.getLong(1), it.getLong(2), it.getString(3))
    }

    fun finishFollowUp(id: Long) = writableDatabase.execSQL("UPDATE follow_up SET done = 1 WHERE id = $id")

    fun addPhoto(data: ByteArray): Long {
        val row = ContentValues()
        row.put("data", data)
        return writableDatabase.insertOrThrow("photo", null, row)
    }

    fun photo(id: Long): ByteArray? = rows("SELECT data FROM photo WHERE id = $id") { it.getBlob(0) }.firstOrNull()

    /** Removes pictures that never became part of a saved visit. */
    fun dropPhotos(ids: List<Long>) = ids.forEach {
        writableDatabase.execSQL("DELETE FROM photo WHERE id = $it AND visit_id IS NULL")
    }

    /** Every table as text, for a backup. */
    fun export(): JSONObject = JSONObject().also { all ->
        (TABLES + "audit").forEach { table ->
            all.put(
                table,
                JSONArray(
                    rows("SELECT * FROM $table ORDER BY id") { c ->
                        JSONObject().also { row ->
                            for (i in 0 until c.columnCount) {
                                val name = c.getColumnName(i)
                                when (c.getType(i)) {
                                    Cursor.FIELD_TYPE_INTEGER -> row.put(name, c.getLong(i))
                                    Cursor.FIELD_TYPE_STRING -> row.put(name, c.getString(i))
                                    Cursor.FIELD_TYPE_BLOB ->
                                        row.put(name, JSONObject().put("blob", Base64.getEncoder().encodeToString(c.getBlob(i))))
                                }
                            }
                        }
                    },
                ),
            )
        }
    }

    /** Replaces everything with a backup, or changes nothing. */
    fun restore(all: JSONObject) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            TABLES.reversed().forEach { db.execSQL("DELETE FROM $it") }
            TABLES.forEach { table ->
                // Backups from earlier versions lack the newer tables.
                val list = all.optJSONArray(table) ?: JSONArray()
                for (n in 0 until list.length()) {
                    val source = list.getJSONObject(n)
                    val row = ContentValues()
                    source.keys().forEach { key ->
                        // Only real column names may reach the database.
                        require(key.matches(Regex("[a-z_]+")))
                        when (val value = source.get(key)) {
                            is JSONObject -> row.put(key, Base64.getDecoder().decode(value.getString("blob")))
                            is Number -> row.put(key, value.toLong())
                            else -> row.put(key, value.toString())
                        }
                    }
                    db.insertOrThrow(table, null, row)
                }
            }
            restoreLog(db, all.optJSONArray("audit") ?: JSONArray())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Adds the backup's log entries that this phone lacks. The log is never replaced or shortened. */
    private fun restoreLog(db: SQLiteDatabase, list: JSONArray) {
        for (n in 0 until list.length()) {
            val entry = list.getJSONObject(n)
            val values = listOf("at", "who", "action", "detail").map { entry.get(it).toString() }
            db.execSQL(
                "INSERT INTO audit(at, who, action, detail) SELECT ?1, ?2, ?3, ?4 WHERE NOT EXISTS " +
                    "(SELECT 1 FROM audit WHERE at = CAST(?1 AS INTEGER) AND who = ?2 AND action = ?3 AND detail = ?4)",
                values.toTypedArray(),
            )
        }
    }

    fun deleteAll() {
        writableDatabase.delete("patient", null, emptyArray<String>())
        writableDatabase.delete("draft", null, emptyArray<String>())
        writableDatabase.delete("photo", null, emptyArray<String>())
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

        // Parents before children.
        private val TABLES = listOf(
            "patient", "visit", "note_sentence", "allergy", "medication", "observation", "test", "imaging",
            "draft", "follow_up", "photo", "document",
        )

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
