package org.clairsante.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

data class Entry(val id: Int, val text: String, val section: Section)

enum class Screen { PATIENTS, PATIENT, NOTE, CONFIRM }

/** The visit is held in memory until the doctor confirms and saves it. */
class VisitViewModel(app: Application) : AndroidViewModel(app) {
    private val store = RecordStore(app)
    val entries = mutableStateListOf<Entry>()
    val items = mutableStateListOf<Item>()
    var agreed by mutableStateOf(false)
    var screen by mutableStateOf(Screen.PATIENTS)
        private set
    var patients by mutableStateOf(store.patients())
        private set
    var patient by mutableStateOf<Patient?>(null)
        private set
    var history by mutableStateOf(emptyList<SavedVisit>())
        private set
    private var nextId = 0

    val canSave: Boolean
        get() = items.all { it.confirmed && it.complete }

    fun addPatient(name: String, birthDate: String) {
        if (name.isBlank()) return
        val id = store.addPatient(name, birthDate)
        patients = store.patients()
        open(patients.first { it.id == id })
    }

    fun open(chosen: Patient) {
        discardVisit()
        patient = chosen
        history = store.visits(chosen.id)
        screen = Screen.PATIENT
    }

    fun startVisit() {
        discardVisit()
        screen = Screen.NOTE
    }

    fun showPatients() {
        discardVisit()
        patient = null
        screen = Screen.PATIENTS
    }

    /** Leaves the visit without saving it. */
    fun leaveVisit() {
        discardVisit()
        screen = Screen.PATIENT
    }

    fun add(text: String) {
        // Late speech results must not land in another screen or patient.
        if (screen != Screen.NOTE) return
        NoteSorter.sentences(text).forEach {
            entries.add(Entry(nextId++, it, NoteSorter.sectionFor(it)))
        }
    }

    fun move(entry: Entry, section: Section) {
        val index = entries.indexOf(entry)
        if (index >= 0) entries[index] = entry.copy(section = section)
    }

    fun delete(entry: Entry) {
        entries.remove(entry)
    }

    /** Builds the suggestions again from the current sentences, unticked. */
    fun review() {
        if (entries.isEmpty()) return
        val manual = items.filter { it.source.isEmpty() }
        items.clear()
        items.addAll(entries.flatMap { Extractor.items(it.text) } + manual)
        screen = Screen.CONFIRM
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
        val current = patient ?: return
        if (!canSave || screen != Screen.CONFIRM) return
        store.save(current.id, agreed, entries.toList(), items.toList())
        open(current)
    }

    fun deleteAll() {
        store.deleteAll()
        patients = emptyList()
        showPatients()
    }

    fun backToNote() {
        screen = Screen.NOTE
    }

    private fun discardVisit() {
        entries.clear()
        items.clear()
        agreed = false
    }

    override fun onCleared() = store.close()
}
