package org.clairsante.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecordStoreTest {
    // A null name gives a database in memory.
    private val store = RecordStore(InstrumentationRegistry.getInstrumentation().targetContext, name = null)
    private val note = listOf(Entry(0, "Metformine 500 mg.", "MEDICATION"))
    private val items = listOf(
        Item(Kind.ALLERGY, listOf("amoxicilline", "none"), "a", confirmed = true),
        Item(Kind.MEDICATION, listOf("Metformine", "500", "mg", "le soir"), "m", confirmed = true),
        Item(Kind.OBSERVATION, listOf("Pulse", "70", ""), "o", confirmed = true),
        Item(Kind.TEST, listOf("HbA1c", "", ""), "", confirmed = true),
        Item(Kind.IMAGING, listOf("Chest X-ray", "normal"), "", confirmed = true),
    )
    private val tables = listOf("visit", "note_sentence", "allergy", "medication", "observation", "test", "imaging")

    private fun count(table: String) = store.readableDatabase.rawQuery("SELECT COUNT(*) FROM $table", emptyArray<String>()).use {
        it.moveToFirst()
        it.getInt(0)
    }

    @Test fun eachItemGoesToItsOwnTable() {
        val patient = store.addPatient("Test Patient", "")
        store.save(patient, true, note, items)

        tables.forEach { assertEquals(it, 1, count(it)) }
        assertEquals(items, store.visits(patient).single().items)
    }

    @Test fun patientsWithTheSameNameStayApart() {
        val first = store.addPatient("Same Name", "")
        val second = store.addPatient("Same Name", "")
        store.save(first, false, note, items)

        assertEquals(2, count("patient"))
        assertEquals(0, store.visits(second).size)
    }

    @Test fun unconfirmedItemsAreNotSaved() {
        val patient = store.addPatient("Test Patient", "")

        assertThrows(IllegalArgumentException::class.java) {
            store.save(patient, false, note, listOf(items[0].copy(confirmed = false)))
        }
        assertEquals(0, count("visit"))
    }

    @Test fun savingAVisitRemovesItsUnfinishedCopy() {
        val patient = store.addPatient("Test Patient", "")
        val id = store.saveDraft(null, Draft("general", true, null, note, emptyList(), emptySet()))
        store.saveDraft(id, Draft("general", true, patient, note, items, emptySet()))
        assertEquals(patient, store.drafts().single().draft.patientId)

        store.save(patient, true, note, items, id)

        assertEquals(0, store.drafts().size)
    }

    @Test fun theFileOnThePhoneIsEncrypted() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase("encryption-test.db")
        RecordStore(context, "encryption-test.db").use { it.addPatient("Secret Name", "") }
        val bytes = context.getDatabasePath("encryption-test.db").readBytes()

        assertEquals(false, String(bytes, Charsets.ISO_8859_1).startsWith("SQLite format 3"))
        assertEquals(false, String(bytes, Charsets.ISO_8859_1).contains("Secret Name"))
        RecordStore(context, "encryption-test.db").use { assertEquals("Secret Name", it.patients().single().name) }
    }

    @Test fun aReportIsAPdfFile() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = java.io.File(context.cacheDir, "reports/test.pdf")
        file.parentFile!!.mkdirs()
        Report.write(file, List(200) { Block("Line $it of a long report") })

        assertEquals("%PDF", String(file.readBytes().copyOf(4)))
        // The folder must be one that can be shared.
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.reports", file)
        assertEquals("content", uri.scheme)
    }

    @Test fun aCorrectionKeepsTheOriginal() {
        val patient = store.addPatient("Test Patient", "")
        val photo = store.addPhoto(byteArrayOf(1, 2, 3))
        store.save(patient, true, note, items, photos = listOf(photo))
        val first = store.visits(patient).single()
        store.save(patient, true, note, items, amends = first.id, photos = first.photos)

        val (corrected, original) = store.visits(patient)
        assertEquals(first.id, corrected.amends)
        assertEquals(true, original.replaced)
        assertEquals(1, corrected.photos.size)
        assertEquals(1, original.photos.size)
    }

    @Test fun mergingMovesEverythingAndRemembersTheName() {
        val kept = store.addPatient("Marie Demo", "")
        val duplicate = store.addPatient("Mari Demo", "")
        store.save(duplicate, true, note, items, followUps = listOf(Planned(7, "Check", confirmed = true)), today = 100)
        store.merge(duplicate, kept)

        assertEquals("Mari Demo", store.patients().single().former)
        assertEquals(1, store.visits(kept).size)
        assertEquals(107L, store.followUps().single().due)
    }

    @Test fun aRestoredBackupIsTheSame() {
        val patient = store.addPatient("Test Patient", "")
        store.save(patient, true, note, items, photos = listOf(store.addPhoto(byteArrayOf(9, 8))))
        val backup = store.export().toString()
        val before = store.visits(patient)
        store.deleteAll()
        store.restore(org.json.JSONObject(backup))

        assertEquals(before, store.visits(patient))
        assertEquals(2, store.photo(before.single().photos.single())!!.size)
    }

    @Test fun sharedDocumentsAuthorAndStatusAreKept() {
        val patient = store.addPatient("Test Patient", "")
        val medicine = items[1].copy(status = "stopped")
        store.save(patient, true, note, listOf(medicine), author = "Dr Demo", engine = "word-rules-1")
        val saved = store.visits(patient).single()
        store.addDocument(patient, saved.id, "Referral letter", "Dr Demo", byteArrayOf(4, 5))
        store.log("Dr Demo", Action.DOCUMENT_SHARED, "#$patient")
        store.updatePatient(patient, "Test Patient", "", "H-42")

        assertEquals("Dr Demo", saved.author)
        assertEquals("stopped", saved.items.single().status)
        assertEquals(2, store.documentData(store.documents(patient).single().id)!!.size)
        assertEquals("H-42", store.patients().single().identifier)
        store.deleteAll()
        // The log outlives the records.
        assertEquals(Action.DOCUMENT_SHARED.name, store.logEntries().single().action)
    }

    @Test fun restoringAddsToTheLogWithoutRepeatingIt() {
        store.log("Dr Demo", Action.PATIENT_ADDED, "#1")
        val backup = store.export().toString()
        store.log("Dr Demo", Action.BACKUP_MADE)
        store.restore(org.json.JSONObject(backup))
        store.restore(org.json.JSONObject(backup))
        assertEquals(2, store.logEntries().size)
    }

    @Test fun refusalAndDictatingAloneAreKept() {
        val patient = store.addPatient("Test Patient", "")
        store.save(patient, false, note, items, declined = true, alone = true)
        val saved = store.visits(patient).single()
        assertEquals(false, saved.recordingAgreed)
        assertEquals(true, saved.declined)
        assertEquals(true, saved.alone)
    }

    @Test fun deletingRemovesEverything() {
        store.save(store.addPatient("Test Patient", ""), false, note, items)
        store.deleteAll()

        (tables + "patient").forEach { assertEquals(it, 0, count(it)) }
    }
}
