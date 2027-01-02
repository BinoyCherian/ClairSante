package org.clairsante.app

import android.net.Uri
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

enum class Screen { ACTIVITY, LETTER, HOME, EDITOR, RECORD, REVIEW, PATIENTS, PATIENT, SETTINGS }

data class PatientRecord(val patient: Patient, val visits: List<SavedVisit>) {
    /** Prepared once, so that typing in a search box stays quick. */
    val searchKey = NoteSorter.normalise("${patient.name} ${patient.birthDate} ${patient.identifier}")

    /** Without the versions that a correction replaced. */
    val current get() = visits.filter { !it.replaced }

    private fun items(kind: Kind) = current.flatMap { it.items }.filter { it.kind == kind }
    val allergies get() = items(Kind.ALLERGY)
    val medications get() = items(Kind.MEDICATION)
}

/** Every change to a visit is written to the phone straight away, so closing the app loses nothing. */
class VisitViewModel(app: Application) : AndroidViewModel(app) {
    init {
        // A shared report is only needed while the other app reads it.
        Report.clear(app)
    }

    private val store = RecordStore(app)
    private val settings = Settings(app)
    private val shipped = CustomProfiles.defaults(app)
    private var changed by mutableStateOf(CustomProfiles.changed(app))
    val profiles: List<Profile> get() = CustomProfiles.merge(shipped, changed)
    val entries = mutableStateListOf<Entry>()
    val items = mutableStateListOf<Item>()
    private val extracted = mutableSetOf<String>()
    private var draftId: Long? = null
    private var dictated = false
    val followUps = mutableStateListOf<Planned>()
    val photos = mutableStateListOf<Long>()
    /** Set while a saved visit is being corrected. */
    var amends by mutableStateOf<Long?>(null)
        private set
    var reminders by mutableStateOf(store.followUps())
        private set
    var letter by mutableStateOf<Letter?>(null)
        private set
    private var phraseChanges by mutableStateOf(0)
    private var expectingSince = 0L
    var authorName by mutableStateOf(settings.authorName)
        private set
    var authorRole by mutableStateOf(settings.authorRole)
        private set
    var writer by mutableStateOf(Engines.writer(settings.writer))
        private set
    /** Name and role, as written on visits and documents. */
    val author: String get() = listOf(authorName, authorRole).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
    /** Counts shared documents, so that their list is read again. */
    var documentChanges by mutableStateOf(0)
        private set

    fun setAuthor(name: String, role: String) {
        authorName = name
        authorRole = role
        settings.authorName = name
        settings.authorRole = role
    }

    fun chooseWriter(chosen: NoteWriter) {
        writer = chosen
        settings.writer = chosen.id
    }

    private fun logged(action: Action, detail: String = "") = store.log(author, action, detail)

    fun log() = store.logEntries()

    fun documents(patientId: Long) = store.documents(patientId)

    fun documentData(id: Long) = store.documentData(id)

    /** Keeps the exact file that is about to be shared. */
    fun issue(patientId: Long, visitId: Long, title: String, data: ByteArray) {
        store.addDocument(patientId, visitId, title, author, data)
        logged(Action.DOCUMENT_SHARED, "#$patientId")
        documentChanges++
    }

    fun sharedAgain(patientId: Long) = logged(Action.DOCUMENT_SHARED, "#$patientId")

    private var nextId = 0

    var agreed by mutableStateOf(false)
        private set
    var declined by mutableStateOf(false)
        private set
    var alone by mutableStateOf(false)
        private set
    /** Agreement given for the visit as open now. A resumed or corrected visit asks again before recording. */
    var mayRecord by mutableStateOf(false)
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
        get() = selected != null && entries.isNotEmpty() && items.all { it.confirmed && it.complete } && followUps.all { it.confirmed }

    fun search(query: String): List<PatientRecord> =
        NoteSorter.normalise(query).let { wanted -> records.filter { wanted in it.searchKey } }

    private fun load(): List<PatientRecord> {
        val visits = store.visitsByPatient()
        return store.patients().map { PatientRecord(it, visits[it.id].orEmpty()) }
    }

    private fun persist() {
        if (entries.isEmpty() && items.isEmpty() && followUps.isEmpty() && photos.isEmpty()) {
            draftId?.let(store::deleteDraft)
            draftId = null
        } else {
            val draft = Draft(
                profile.id, agreed, selected?.patient?.id, entries.toList(), items.toList(), extracted.toSet(),
                amends, followUps.toList(), photos.toList(), dictated, declined, alone,
            )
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

    /** The camera or a file picker is about to open; coming back from it does not lock the app. */
    fun expectReturn() {
        expectingSince = SystemClock.elapsedRealtime()
    }

    fun left() {
        if (!locked) leftAt = SystemClock.elapsedRealtime()
    }

    fun returned() {
        val away = leftAt != 0L && SystemClock.elapsedRealtime() - leftAt > 30_000
        leftAt = 0L
        val expected = expectingSince != 0L && SystemClock.elapsedRealtime() - expectingSince < 5 * 60_000
        expectingSince = 0L
        if (!expected && away && lockEnabled && hasScreenLock(getApplication())) locked = true
    }

    fun chooseSpeech(language: String) {
        settings.speech = language
        speech = language
    }

    fun agree() {
        agreed = true
        declined = false
        mayRecord = true
        persist()
    }

    /** Nothing is recorded with this patient; the refusal is kept with the visit. */
    fun decline() {
        declined = true
        mayRecord = false
        persist()
    }

    /** The patient is not there to be recorded, so only the professional speaks. */
    fun dictateAlone() {
        alone = true
        mayRecord = true
        persist()
    }

    private fun create(name: String, birthDate: String): PatientRecord {
        val id = store.addPatient(name, birthDate)
        logged(Action.PATIENT_ADDED, "#$id")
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
        // A visit with nothing in it may have been for someone else, so nothing carries over.
        if (target == Screen.RECORD && entries.isEmpty() && items.isEmpty() && followUps.isEmpty() && photos.isEmpty()) clear()
        screen = target
    }

    fun add(text: String) {
        // Late speech results must not change a visit that is being checked.
        if (screen != Screen.RECORD) return
        if (entries.isEmpty()) visitProfile = profile
        NoteSorter.sentences(text).forEach {
            entries.add(Entry(nextId++, it, writer.section(it, profile, speech)))
        }
        persist()
    }

    /** Words from speech recognition, as opposed to typed text or a quick phrase. */
    fun addSpoken(text: String) {
        if (screen != Screen.RECORD) return
        dictated = true
        add(text)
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
        followUps.removeAll { it.source.isNotEmpty() && it.source !in sentences }
        sentences.filterNot { it in extracted }.forEach {
            items.addAll(writer.items(it))
            followUps.addAll(writer.followUps(it))
        }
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

    fun setStatus(index: Int, status: String) {
        items[index] = items[index].copy(status = status, confirmed = false)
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
        store.save(
            patient.id, agreed, entries.toList(), items.toList(), draftId,
            amends, followUps.toList(), photos.toList(), LocalDate.now().toEpochDay(), author, listOfNotNull(Engines.SPEECH_ID.takeIf { dictated }, writer.id).joinToString("; "),
            declined, alone,
        )
        logged(if (amends == null) Action.VISIT_SAVED else Action.VISIT_CORRECTED, "#${patient.id}")
        records = load()
        reminders = store.followUps()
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
        amends = draft.amends
        dictated = draft.dictated
        declined = draft.declined
        alone = draft.alone
        followUps.addAll(draft.followUps)
        photos.addAll(draft.photos)
        nextId = (draft.entries.maxOfOrNull { it.id } ?: -1) + 1
        screen = Screen.RECORD
        drafts = store.drafts()
    }

    fun deleteDraft(saved: SavedDraft) {
        store.dropPhotos(saved.draft.photos)
        store.deleteDraft(saved.id)
        // The deleted visit may still be the one open on the Visit tab, which would bring it back.
        if (saved.id == draftId) clear() else drafts = store.drafts()
    }

    fun discard() {
        store.dropPhotos(photos.toList())
        draftId?.let(store::deleteDraft)
        clear()
    }

    private fun clear() {
        entries.clear()
        items.clear()
        extracted.clear()
        followUps.clear()
        photos.clear()
        amends = null
        dictated = false
        declined = false
        alone = false
        agreed = false
        mayRecord = false
        selected = null
        visitProfile = null
        draftId = null
        drafts = store.drafts()
    }

    fun deleteAll() {
        store.deleteAll()
        logged(Action.ALL_DELETED)
        Report.clear(getApplication())
        records = emptyList()
        reminders = emptyList()
        viewed = null
        clear()
        screen = Screen.PATIENTS
    }

    /** Opens a copy of a saved visit. The original is kept. */
    fun correct(record: PatientRecord, saved: SavedVisit) {
        clear()
        amends = saved.id
        dictated = Engines.SPEECH_ID in saved.engine
        declined = saved.declined
        alone = saved.alone
        agreed = saved.recordingAgreed
        selected = record
        saved.note.forEach { entries.add(Entry(nextId++, it.text, it.section)) }
        items.addAll(saved.items)
        extracted.addAll(saved.note.map { it.text })
        photos.addAll(saved.photos)
        screen = Screen.RECORD
        persist()
    }

    private fun refresh() {
        records = load()
        reminders = store.followUps()
        drafts = store.drafts()
        viewed = records.find { it.patient.id == viewed?.patient?.id }
    }

    fun updatePatient(id: Long, name: String, birthDate: String, identifier: String) {
        if (name.isBlank()) return
        store.updatePatient(id, name, birthDate, identifier)
        logged(Action.PATIENT_EDITED, "#$id")
        refresh()
        selected = records.find { it.patient.id == selected?.patient?.id }
    }

    /** Moves the records of a duplicate into the patient being viewed. */
    fun merge(from: Long, into: Long) {
        val wasSelected = selected?.patient?.id
        store.merge(from, into)
        logged(Action.PATIENTS_MERGED, "#$from → #$into")
        refresh()
        selected = records.find { it.patient.id == if (wasSelected == from) into else wasSelected }
    }

    fun addFollowUp(days: Int, text: String) {
        followUps.add(Planned(days, text.trim(), confirmed = true))
        persist()
    }

    fun tickFollowUp(index: Int, confirmed: Boolean) {
        followUps[index] = followUps[index].copy(confirmed = confirmed)
        persist()
    }

    fun removeFollowUp(index: Int) {
        followUps.removeAt(index)
        persist()
    }

    fun finish(reminder: FollowUp) {
        store.finishFollowUp(reminder.id)
        reminders = store.followUps()
    }

    fun cameraOpening() {
        expectReturn()
        settings.photoFor = draftId ?: -1
    }

    fun cameraClosed() {
        settings.photoFor = null
    }

    fun addPhoto(data: ByteArray) {
        photos.add(store.addPhoto(data))
        persist()
    }

    fun removePhoto(id: Long) {
        photos.remove(id)
        store.dropPhotos(listOf(id))
        persist()
    }

    fun photo(id: Long) = store.photo(id)

    val phrases: List<String>
        get() {
            phraseChanges
            return settings.phrases(profile.id)
        }

    fun addPhrase(text: String) = keepPhrases((phrases + text.trim()).distinct())

    fun removePhrase(text: String) = keepPhrases(phrases - text)

    private fun keepPhrases(list: List<String>) {
        settings.setPhrases(profile.id, list)
        phraseChanges++
    }

    fun write(kind: LetterKind, record: PatientRecord, saved: SavedVisit) {
        letter = Letter(kind, record, saved)
        screen = Screen.LETTER
    }

    /** True while a backup is written or read, which can take a while with many pictures. */
    var backupBusy by mutableStateOf(false)
        private set
    /** The message about the last backup or restore. */
    var backupResult by mutableStateOf<Int?>(null)

    /** The records and this phone's departments and phrases, as text. */
    private fun export(): String = JSONObject()
        .put("records", store.export())
        .put("profiles", CustomProfiles.toJson(changed))
        .put("phrases", JSONObject().also { all -> profiles.forEach { all.put(it.id, JSONArray(settings.phrases(it.id))) } })
        .toString()

    fun backUp(uri: Uri, password: String) = inBackground {
        withContext(Dispatchers.IO) {
            // Made before the file is opened, so that a failure does not empty an older backup.
            val locked = Backup.lock(export(), password)
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(locked) }
        }
        logged(Action.BACKUP_MADE)
        R.string.backup_done
    }

    fun restoreFrom(uri: Uri, password: String) = inBackground {
        val (root, departments) = withContext(Dispatchers.IO) {
            val bytes = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes() }
            val root = JSONObject(Backup.open(bytes, password))
            val departments = Profiles.parse(root.getString("profiles"))
            store.restore(root.getJSONObject("records"))
            root to departments
        }
        keep(departments)
        logged(Action.BACKUP_RESTORED)
        val all = root.getJSONObject("phrases")
        all.keys().forEach { id ->
            val list = all.getJSONArray(id)
            settings.setPhrases(id, (0 until list.length()).map(list::getString))
        }
        phraseChanges++
        clear()
        viewed = null
        refresh()
        R.string.restore_done
    }

    private fun inBackground(work: suspend () -> Int) {
        backupBusy = true
        backupResult = null
        viewModelScope.launch {
            backupResult = runCatching { work() }.getOrElse { R.string.backup_failed }
            backupBusy = false
        }
    }

    // Android may close the app while the camera is open. The visit is then opened again,
    // so that the picture arrives in it. Runs last, once every property above exists.
    init {
        settings.photoFor?.let { id ->
            val saved = drafts.find { it.id == id }
            if (saved != null) resume(saved) else screen = Screen.RECORD
        }
    }

    override fun onCleared() = store.close()
}
