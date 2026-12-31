package org.clairsante.app

import android.app.Application
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

data class Entry(val id: Int, val text: String, val section: Section)

enum class Screen { RECORD, REVIEW, PATIENTS, PATIENT }

data class PatientRecord(val patient: Patient, val visits: List<SavedVisit>) {
    /** Prepared once, so that typing in a search box stays quick. */
    val searchKey = NoteSorter.normalise("${patient.name} ${patient.birthDate}")
    private fun items(kind: Kind) = visits.flatMap { it.items }.filter { it.kind == kind }
    val allergies get() = items(Kind.ALLERGY)
    val medications get() = items(Kind.MEDICATION)
}

/** The visit is held in memory until the doctor picks the patient and saves it. */
class VisitViewModel(app: Application) : AndroidViewModel(app) {
    private val store = RecordStore(app)
    val entries = mutableStateListOf<Entry>()
    val items = mutableStateListOf<Item>()
    var agreed by mutableStateOf(false)
    var screen by mutableStateOf(Screen.RECORD)
        private set
    var records by mutableStateOf(load())
        private set
    /** The patient this visit will be saved to. Only ever set by the doctor. */
    var selected by mutableStateOf<PatientRecord?>(null)
        private set
    /** The patient being read in the Patients module. */
    var viewed by mutableStateOf<PatientRecord?>(null)
        private set
    private var nextId = 0
    private val extracted = mutableSetOf<String>()

    /** Recalculated only when the note or the patients change. */
    val heard: List<PatientRecord> by derivedStateOf {
        val byId = records.associateBy { it.patient.id }
        patientsHeard(records.map { it.patient }, entries.map { it.text }).mapNotNull { byId[it.id] }
    }

    val canSave: Boolean
        get() = selected != null && entries.isNotEmpty() && items.all { it.confirmed && it.complete }

    fun search(query: String): List<PatientRecord> =
        NoteSorter.normalise(query).let { wanted ->
            records.filter { wanted in it.searchKey }
        }

    private fun load(): List<PatientRecord> {
        val visits = store.visitsByPatient()
        return store.patients().map { PatientRecord(it, visits[it.id].orEmpty()) }
    }

    private fun create(name: String, birthDate: String): PatientRecord {
        val id = store.addPatient(name, birthDate)
        records = load()
        return records.first { it.patient.id == id }
    }

    fun addAndSelect(name: String, birthDate: String) {
        if (name.isNotBlank()) selected = create(name, birthDate)
    }

    fun addAndView(name: String, birthDate: String) {
        if (name.isNotBlank()) view(create(name, birthDate))
    }

    fun select(record: PatientRecord?) {
        selected = record
    }

    fun view(record: PatientRecord) {
        viewed = record
        screen = Screen.PATIENT
    }

    fun show(target: Screen) {
        screen = target
    }

    fun add(text: String) {
        // Late speech results must not change a visit that is being checked.
        if (screen != Screen.RECORD) return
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

    /** Adds suggestions for new sentences; checks and corrections already made are kept. */
    fun review() {
        if (entries.isEmpty()) return
        val sentences = entries.map { it.text }.toSet()
        items.removeAll { it.source.isNotEmpty() && it.source !in sentences }
        sentences.filterNot { it in extracted }.forEach { items.addAll(Extractor.items(it)) }
        extracted.retainAll(sentences)
        extracted.addAll(sentences)
        screen = Screen.REVIEW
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
        val patient = selected?.patient ?: return
        if (!canSave || screen != Screen.REVIEW) return
        store.save(patient.id, agreed, entries.toList(), items.toList())
        records = load()
        discard()
        view(records.first { it.patient.id == patient.id })
    }

    fun discard() {
        entries.clear()
        items.clear()
        extracted.clear()
        agreed = false
        selected = null
    }

    fun deleteAll() {
        store.deleteAll()
        records = emptyList()
        viewed = null
        selected = null
        screen = Screen.PATIENTS
    }

    override fun onCleared() = store.close()
}
