package org.clairsante.app

import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.text.DateFormat
import java.util.Date

private fun day(time: Long) = DateFormat.getDateInstance().format(Date(time))

/** The patient module: search, read and add. */
@Composable
fun PatientsScreen(visit: VisitViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var birth by rememberSaveable { mutableStateOf("") }
    var sure by remember { mutableStateOf(false) }
    Page(stringResource(R.string.tab_patients)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.search_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val found = visit.search(query)
        // Drawing hundreds of cards at once would make the screen slow.
        found.take(30).forEach { record ->
            Box(Modifier.clickable { visit.view(record) }) { Panel { PatientFacts(record) } }
        }
        if (found.size > 30) Text(stringResource(R.string.more_patients, found.size - 30))
        if (query.isNotBlank()) {
            OutlinedTextField(
                value = birth,
                onValueChange = { birth = it },
                label = { Text(stringResource(R.string.birth_optional)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { visit.addAndView(query, birth) }) { Text(stringResource(R.string.add_patient)) }
        } else if (visit.records.isEmpty()) {
            Text(stringResource(R.string.no_patients))
        }
        if (visit.records.isNotEmpty()) {
            TextButton(onClick = { if (sure) visit.deleteAll() else sure = true }) {
                Text(stringResource(if (sure) R.string.delete_again else R.string.delete_all))
            }
        }
    }
}

/** What has been recorded for one patient. Entries are listed as saved, never merged. */
@Composable
fun PatientScreen(visit: VisitViewModel) {
    BackHandler { visit.show(Screen.PATIENTS) }
    val record = visit.viewed ?: return
    val context = LocalContext.current
    val language = currentLanguage()
    val reportTitle = stringResource(R.string.report_title)
    var query by rememberSaveable(record.patient.id) { mutableStateOf("") }
    val documents = remember(record, visit.documentChanges) { visit.documents(record.patient.id) }
    val wanted = NoteSorter.normalise(query)
    fun matches(vararg texts: String) = wanted.isEmpty() || texts.any { wanted in NoteSorter.normalise(it) }
    Page(record.patient.name) {
        TextButton(onClick = { visit.show(Screen.PATIENTS) }) { Text(stringResource(R.string.all_patients)) }
        Text(
            listOf(record.patient.birthDate, "#${record.patient.id}").filter { it.isNotBlank() }.joinToString(" · "),
        )
        if (record.allergies.isEmpty()) Text(stringResource(R.string.no_allergy))
        if (record.patient.former.isNotBlank()) Text(stringResource(R.string.previously, record.patient.former))
        if (record.patient.identifier.isNotBlank()) Text(stringResource(R.string.unverified, record.patient.identifier))
        Conflicts(record)
        Checks.duplicates(record.patient, visit.records.map { it.patient }).forEach {
            Text(stringResource(R.string.duplicate, "${it.name} #${it.id}"), color = MaterialTheme.colorScheme.error)
        }
        PatientChanges(visit, record)
        // Empty headings stay hidden.
        Kind.entries.forEach { kind ->
            val lines = record.current.flatMap { saved ->
                saved.items.filter { it.kind == kind }.map { saved.savedAt to it }
            }
            if (lines.isNotEmpty()) {
                Panel(stringResource(kind.title)) {
                    lines.forEach { (time, item) -> Text("${summary(item)}  (${day(time)})") }
                }
            }
        }
        Text(stringResource(R.string.timeline), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.search_record)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        // Visits and shared documents together, newest first.
        val visits = record.visits.filter { saved ->
            matches(*(saved.note.map { it.text } + saved.items.flatMap { it.values } + saved.author).toTypedArray())
        }
        val timeline = (visits.map { it.savedAt to (it as Any) } + documents.filter { matches(it.title, it.author) }.map { it.createdAt to (it as Any) })
            .sortedByDescending { it.first }
        timeline.forEach { (_, event) ->
            if (event is Issued) {
                Panel("${event.title}, ${DateFormat.getDateTimeInstance().format(Date(event.createdAt))}") {
                    if (event.author.isNotBlank()) Text(event.author, style = MaterialTheme.typography.bodySmall)
                    TextButton(
                        onClick = {
                            visit.documentData(event.id)?.let {
                                visit.expectReturn()
                                visit.sharedAgain(record.patient.id)
                                Report.share(context, it)
                            }
                        },
                    ) { Text(stringResource(R.string.share_again)) }
                }
                return@forEach
            }
            val saved = event as SavedVisit
            var open by remember(saved.id) { mutableStateOf(false) }
            Box(Modifier.clickable { open = !open }) {
                Panel(stringResource(R.string.visit_note, DateFormat.getDateTimeInstance().format(Date(saved.savedAt)))) {
                    if (saved.replaced) Text(stringResource(R.string.replaced), color = MaterialTheme.colorScheme.error)
                    if (saved.amends != null) Text(stringResource(R.string.corrected))
                    if (saved.author.isNotBlank()) Text(stringResource(R.string.approved_by, saved.author))
                    if (open) {
                        if (saved.engine.isNotBlank()) {
                            Text(stringResource(R.string.engine_line, saved.engine), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(stringResource(if (saved.recordingAgreed) R.string.agreed_noted else R.string.no_agreement))
                        saved.note.forEach { Text(it.text) }
                        saved.photos.forEach { Photo(visit, it) }
                        if (!saved.replaced) {
                            OutlinedButton(
                                onClick = {
                                    visit.expectReturn()
                                    val data = Report.bytes(Report.blocks(context, record, saved, visit.profiles, language))
                                    visit.issue(record.patient.id, saved.id, reportTitle, data)
                                    Report.share(context, data)
                                },
                            ) { Text(stringResource(R.string.share_pdf)) }
                            LetterKind.entries.forEach { kind ->
                                TextButton(onClick = { visit.write(kind, record, saved) }) { Text(stringResource(kind.title)) }
                            }
                            TextButton(onClick = { visit.correct(record, saved) }) { Text(stringResource(R.string.correct_visit)) }
                        }
                    } else {
                        Text(stringResource(R.string.tap_to_read), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** Correcting the name or birth date, and joining two entries for the same person. */
@Composable
private fun PatientChanges(visit: VisitViewModel, record: PatientRecord) {
    val patient = record.patient
    var editing by rememberSaveable(patient.id) { mutableStateOf(false) }
    var merging by rememberSaveable(patient.id) { mutableStateOf(false) }
    Row {
        TextButton(onClick = { editing = !editing; merging = false }) { Text(stringResource(R.string.edit_patient)) }
        if (visit.records.size > 1) {
            TextButton(onClick = { merging = !merging; editing = false }) { Text(stringResource(R.string.merge)) }
        }
    }
    if (editing) {
        var name by remember(patient) { mutableStateOf(patient.name) }
        var birth by remember(patient) { mutableStateOf(patient.birthDate) }
        var identifier by remember(patient) { mutableStateOf(patient.identifier) }
        Panel {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.patient_name)) })
            OutlinedTextField(value = birth, onValueChange = { birth = it }, label = { Text(stringResource(R.string.birth_optional)) })
            OutlinedTextField(value = identifier, onValueChange = { identifier = it }, label = { Text(stringResource(R.string.identifier)) })
            Button(enabled = name.isNotBlank(), onClick = { visit.updatePatient(patient.id, name, birth, identifier); editing = false }) {
                Text(stringResource(R.string.save))
            }
        }
    }
    if (merging) {
        var query by remember { mutableStateOf("") }
        var chosen by remember { mutableStateOf<PatientRecord?>(null) }
        Panel(stringResource(R.string.merge)) {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text(stringResource(R.string.search_patient)) })
            visit.search(query).filter { it.patient.id != patient.id }.take(5).forEach { other ->
                Panel(color = MaterialTheme.colorScheme.background) {
                    PatientFacts(other)
                    OutlinedButton(onClick = { chosen = other }) { Text(stringResource(R.string.merge_yes)) }
                }
            }
        }
        chosen?.let { other ->
            AlertDialog(
                onDismissRequest = { chosen = null },
                title = { Text(stringResource(R.string.merge)) },
                text = { Text(stringResource(R.string.merge_question, "${other.patient.name} #${other.patient.id}")) },
                confirmButton = {
                    TextButton(onClick = { chosen = null; merging = false; visit.merge(other.patient.id, patient.id) }) {
                        Text(stringResource(R.string.merge_yes))
                    }
                },
                dismissButton = { TextButton(onClick = { chosen = null }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}
