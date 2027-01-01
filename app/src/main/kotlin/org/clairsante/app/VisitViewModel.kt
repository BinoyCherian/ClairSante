package org.clairsante.app

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

enum class Screen { HOME, EDITOR, RECORD, REVIEW, PATIENTS, PATIENT, SETTINGS }

data class PatientRecord(val patient: Patient, val visits: List<SavedVisit>) {
    /** Prepared once, so that typing in a search box stays quick. */
    val searchKey = NoteSorter.normalise("${patient.name} ${patient.birthDate}")

    private fun items(kind: Kind) = visits.flatMap { it.items }.filter { it.kind == kind }
    val allergies get() = items(Kind.ALLERGY)
    val medications get() = items(Kind.MEDICATION)
}

/** Every change to a visit is written to the phone straight away, so closing the app loses nothing. */
class VisitViewModel(app: Application) : AndroidViewModel(app) {
    private val store = RecordStore(app)
    private val settings = Settings(app)
    private val shipped = CustomProfiles.defaults(app)
    private var changed by mutableStateOf(CustomProfiles.changed(app))
    val profiles: List<Profile> get() = CustomProfiles.merge(shipped, changed)
    val entries = mutableStateListOf<Entry>()
    val items = mutableStateListOf<Item>()
    private val extracted = mutableSetOf<String>()
    private var draftId: Long? = null
    private var nextId = 0

    var agreed by mutableStateOf(false)
        private set
    var screen by mutableStateOf(Screen.HOME)
        private set
    var records by mutableStateOf(load())
        private set
    var drafts by mutableStateOf(store.drafts())
        private set
    /** The patient this visit will be saved to. Only ever set by the doctor. */
    var selected by mutableStateOf<PatientRecord?>(null)
        private set
    /** The patient being read in the Patients module. */
    var viewed by mutableStateOf<PatientRecord?>(null)
        private set
    var speech by mutableStateOf(settings.speech)
        private set
    private var profileId by mutableStateOf(settings.profile)
    /** A resumed visit keeps the profile it was started with. */
    private var visitProfile by mutableStateOf<Profile?>(null)
    val profile: Profile get() = visitProfile ?: chosenProfile
    val chosenProfile: Profile get() = profileFor(profileId)

    private fun profileFor(id: String) = profiles.find { it.id == id } ?: profiles.first()

    /** Recalculated only when the note or the patients change. */
    val heard: List<PatientRecord> by derivedStateOf {
        val byId = records.associateBy { it.patient.id }
        patientsHeard(records.map { it.patient }, entries.map { it.text }).mapNotNull { byId[it.id] }
    }

    val canSave: Boolean
        get() = selected != null && entries.isNotEmpty() && items.all { it.confirmed && it.complete }

    fun search(query: String): List<PatientRecord> =
        NoteSorter.normalise(query).let { wanted -> records.filter { wanted in it.searchKey } }

    private fun load(): List<PatientRecord> {
        val visits = store.visitsByPatient()
        return store.patients().map { PatientRecord(it, visits[it.id].orEmpty()) }
    }

    private fun persist() {
        if (entries.isEmpty() && items.isEmpty()) {
            draftId?.let(store::deleteDraft)
            draftId = null
        } else {
            val draft = Draft(profile.id, agreed, selected?.patient?.id, entries.toList(), items.toList(), extracted.toSet())
            draftId = store.saveDraft(draftId, draft)
        }
        drafts = store.drafts()
    }

    fun chooseProfile(id: String) {
        settings.profile = id
        profileId = id
    }

    fun saveProfile(profile: Profile) = keep(changed.filter { it.id != profile.id } + profile)

    fun resetProfile(id: String) = keep(changed.filter { it.id != id })

    private fun keep(profiles: List<Profile>) {
        CustomProfiles.write(getApplication(), profiles)
        changed = profiles
    }

    var lockEnabled by mutableStateOf(settings.locked)
        private set
    /** True until the owner unlocks; again after some time away from the app. */
    var locked by mutableStateOf(settings.locked && hasScreenLock(app))
        private set
    private var leftAt = 0L

    fun chooseLock(on: Boolean) {
        settings.locked = on
        lockEnabled = on
    }

    fun unlock() {
        locked = false
    }

    fun left() {
        if (!locked) leftAt = SystemClock.elapsedRealtime()
    }

    fun returned() {
        val away = leftAt != 0L && SystemClock.elapsedRealtime() - leftAt > 30_000
        leftAt = 0L
        if (away && lockEnabled && hasScreenLock(getApplication())) locked = true
    }

    fun chooseSpeech(language: String) {
        settings.speech = language
        speech = language
    }

    fun agree() {
        agreed = true
        persist()
    }

    private fun create(name: String, birthDate: String): PatientRecord {
        val id = store.addPatient(name, birthDate)
        records = load()
        return records.first { it.patient.id == id }
    }

    fun addAndSelect(name: String, birthDate: String) {
        if (name.isNotBlank()) select(create(name, birthDate))
    }

    fun addAndView(name: String, birthDate: String) {
        if (name.isNotBlank()) view(create(name, birthDate))
    }

    fun select(record: PatientRecord?) {
        selected = record
        persist()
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
        if (entries.isEmpty()) visitProfile = profile
        NoteSorter.sentences(text).forEach {
            entries.add(Entry(nextId++, it, NoteSorter.sectionFor(it, profile)))
        }
        persist()
    }

    fun move(entry: Entry, section: String) = change(entry) { it.copy(section = section) }

    fun rewrite(entry: Entry, text: String) {
        if (text.isNotBlank()) change(entry) { it.copy(text = text.trim()) }
    }

    private fun change(entry: Entry, update: (Entry) -> Entry) {
        val index = entries.indexOf(entry)
        if (index < 0) return
        entries[index] = update(entry)
        persist()
    }

    fun delete(entry: Entry) {
        entries.remove(entry)
        persist()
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
        persist()
    }

    fun edit(index: Int, field: Int, value: String) {
        val values = items[index].values.toMutableList().also { it[field] = value }
        items[index] = items[index].copy(values = values, confirmed = false)
        persist()
    }

    fun tick(index: Int, confirmed: Boolean) {
        items[index] = items[index].copy(confirmed = confirmed)
        persist()
    }

    fun remove(index: Int) {
        items.removeAt(index)
        persist()
    }

    fun addBlank(kind: Kind) {
        items.add(Item(kind, List(kind.labels.size) { "" }, source = ""))
        persist()
    }

    fun save() {
        val patient = selected?.patient ?: return
        if (!canSave || screen != Screen.REVIEW) return
        store.save(patient.id, agreed, entries.toList(), items.toList(), draftId)
        records = load()
        clear()
        view(records.first { it.patient.id == patient.id })
    }

    /** Keeps the visit for later and goes back to the day's list, where it can be resumed. */
    fun setAside() {
        clear()
        screen = Screen.HOME
    }

    fun resume(saved: SavedDraft) {
        clear()
        val draft = saved.draft
        draftId = saved.id
        visitProfile = profileFor(draft.profile)
        agreed = draft.agreed
        selected = records.find { it.patient.id == draft.patientId }
        entries.addAll(draft.entries)
        items.addAll(draft.items)
        extracted.addAll(draft.extracted)
        nextId = (draft.entries.maxOfOrNull { it.id } ?: -1) + 1
        screen = Screen.RECORD
        drafts = store.drafts()
    }

    fun deleteDraft(saved: SavedDraft) {
        store.deleteDraft(saved.id)
        drafts = store.drafts()
    }

    fun discard() {
        draftId?.let(store::deleteDraft)
        clear()
    }

    private fun clear() {
        entries.clear()
        items.clear()
        extracted.clear()
        agreed = false
        selected = null
        visitProfile = null
        draftId = null
        drafts = store.drafts()
    }

    fun deleteAll() {
        store.deleteAll()
        Report.clear(getApplication())
        records = emptyList()
        viewed = null
        clear()
        screen = Screen.PATIENTS
    }

    override fun onCleared() = store.close()
}
