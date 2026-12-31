package org.clairsante.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

data class Entry(val id: Int, val text: String, val section: Section)

enum class Screen { NOTE, CONFIRM, RECORDS }

/** The visit is held in memory until the doctor confirms and saves it. */
class VisitViewModel(app: Application) : AndroidViewModel(app) {
    private val store = RecordStore(app)
    val entries = mutableStateListOf<Entry>()
    val items = mutableStateListOf<Item>()
    var agreed by mutableStateOf(false)
    var screen by mutableStateOf(Screen.NOTE)
        private set
    var saved by mutableStateOf(false)
        private set
    var patients by mutableStateOf(emptyList<Patient>())
        private set
    var records by mutableStateOf(emptyList<SavedVisit>())
        private set
    var patientId by mutableStateOf<Long?>(null)
        private set
    var newPatient by mutableStateOf("")
        private set
    private var nextId = 0

    val canSave: Boolean
        get() = (patientId != null || newPatient.isNotBlank()) && items.all { it.confirmed && it.complete }

    fun add(text: String) {
        if (saved) return
        NoteSorter.sentences(text).forEach {
            entries.add(Entry(nextId++, it, NoteSorter.sectionFor(it)))
        }
    }

    fun move(entry: Entry, section: Section) {
        val index = entries.indexOf(entry)
        if (!saved && index >= 0) entries[index] = entry.copy(section = section)
    }

    fun delete(entry: Entry) {
        if (!saved) entries.remove(entry)
    }

    /** Builds the suggestions again from the current sentences, unticked. */
    fun review() {
        if (entries.isEmpty() || saved) return
        val manual = items.filter { it.source.isEmpty() }
        items.clear()
        items.addAll(entries.flatMap { Extractor.items(it.text) } + manual)
        patients = store.patients()
        screen = Screen.CONFIRM
    }

    fun choosePatient(id: Long) {
        patientId = id
        newPatient = ""
    }

    fun typePatient(name: String) {
        newPatient = name
        patientId = null
    }

    fun edit(index: Int, field: Int, value: String) {
        val values = items[index].values.toMutableList().also { it[field] = value }
        items[index] = items[index].copy(values = values, confirmed = false)
    }

    fun tick(index: Int, confirmed: Boolean) {
        items[index] = items[index].copy(confirmed = confirmed)
    }

    fun remove(index: Int) {
        items.removeAt(index)
    }

    fun addBlank(kind: Kind) {
        items.add(Item(kind, List(kind.labels.size) { "" }, source = ""))
    }

    fun save() {
        if (!canSave || saved) return
        store.save(patientId, newPatient, entries.toList(), items.toList())
        saved = true
        screen = Screen.NOTE
    }

    fun showRecords() {
        records = store.visits()
        screen = Screen.RECORDS
    }

    fun deleteAll() {
        store.deleteAll()
        records = emptyList()
        patientId = null
    }

    fun back() {
        screen = Screen.NOTE
    }

    fun newVisit() {
        entries.clear()
        items.clear()
        agreed = false
        saved = false
        patientId = null
        newPatient = ""
    }

    override fun onCleared() = store.close()
}
