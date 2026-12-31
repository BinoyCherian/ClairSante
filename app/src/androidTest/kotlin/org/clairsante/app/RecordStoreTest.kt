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
    private val note = listOf(Entry(0, "Metformine 500 mg.", Section.MEDICATION))
    private val items = listOf(
        Item(Kind.ALLERGY, listOf("amoxicilline", "none"), "a", confirmed = true),
        Item(Kind.MEDICATION, listOf("Metformine", "500", "mg", "le soir"), "m", confirmed = true),
        Item(Kind.OBSERVATION, listOf("Pulse", "70", ""), "o", confirmed = true),
    )

    private fun count(table: String) = store.readableDatabase.rawQuery("SELECT COUNT(*) FROM $table", null).use {
        it.moveToFirst()
        it.getInt(0)
    }

    @Test fun eachItemGoesToItsOwnTable() {
        store.save(null, "Test Patient", note, items)

        listOf("patient", "visit", "note_sentence", "allergy", "medication", "observation")
            .forEach { assertEquals(it, 1, count(it)) }
        assertEquals(items, store.visits().single().items)
    }

    @Test fun unconfirmedItemsAreNotSaved() {
        assertThrows(IllegalArgumentException::class.java) {
            store.save(null, "Test Patient", note, listOf(items[0].copy(confirmed = false)))
        }
        assertEquals(0, count("patient"))
    }

    @Test fun deletingRemovesEverything() {
        store.save(null, "Test Patient", note, items)
        store.deleteAll()

        assertEquals(0, count("medication") + count("visit") + count("note_sentence"))
    }
}
