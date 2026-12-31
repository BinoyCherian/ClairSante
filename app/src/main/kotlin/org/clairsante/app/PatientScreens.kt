package org.clairsante.app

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
    Page(record.patient.name) {
        TextButton(onClick = { visit.show(Screen.PATIENTS) }) { Text(stringResource(R.string.all_patients)) }
        Text(
            listOf(record.patient.birthDate, "#${record.patient.id}").filter { it.isNotBlank() }.joinToString(" · "),
        )
        if (record.allergies.isEmpty()) Text(stringResource(R.string.no_allergy))
        // Empty headings stay hidden.
        Kind.entries.forEach { kind ->
            val lines = record.visits.flatMap { saved ->
                saved.items.filter { it.kind == kind }.map { saved.savedAt to it }
            }
            if (lines.isNotEmpty()) {
                Panel(stringResource(kind.title)) {
                    lines.forEach { (time, item) -> Text("${summary(item)}  (${day(time)})") }
                }
            }
        }
        record.visits.forEach { saved ->
            var open by remember(saved) { mutableStateOf(false) }
            Box(Modifier.clickable { open = !open }) {
                Panel(stringResource(R.string.visit_note, DateFormat.getDateTimeInstance().format(Date(saved.savedAt)))) {
                    if (open) {
                        Text(stringResource(if (saved.recordingAgreed) R.string.agreed_noted else R.string.no_agreement))
                        saved.note.forEach { Text(it.text) }
                        OutlinedButton(
                            onClick = {
                                Report.share(context, Report.blocks(context, record, saved, visit.profiles, language))
                            },
                        ) { Text(stringResource(R.string.share_pdf)) }
                    } else {
                        Text(stringResource(R.string.tap_to_read), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
