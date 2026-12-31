package org.clairsante.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
    Page("Patients") {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search name or birth date") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val found = visit.search(query)
        // Drawing hundreds of cards at once would make the screen slow.
        found.take(30).forEach { record ->
            Box(Modifier.clickable { visit.view(record) }) { Panel { PatientFacts(record) } }
        }
        if (found.size > 30) Text("${found.size - 30} more. Type a name to narrow the list.")
        if (query.isNotBlank()) {
            OutlinedTextField(
                value = birth,
                onValueChange = { birth = it },
                label = { Text("Date of birth (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { visit.addAndView(query, birth) }) { Text("Add patient") }
        } else if (visit.records.isEmpty()) {
            Text("No patients yet. Type a name to add one.")
        }
        if (visit.records.isNotEmpty()) {
            TextButton(onClick = { if (sure) visit.deleteAll() else sure = true }) {
                Text(if (sure) "Tap again to delete everything" else "Delete all records")
            }
        }
    }
}

/** What has been recorded for one patient. Entries are listed as saved, never merged. */
@Composable
fun PatientScreen(visit: VisitViewModel) {
    BackHandler { visit.show(Screen.PATIENTS) }
    val record = visit.viewed ?: return
    Page(record.patient.name) {
        TextButton(onClick = { visit.show(Screen.PATIENTS) }) { Text("All patients") }
        Text(
            listOf(record.patient.birthDate, "#${record.patient.id}").filter { it.isNotBlank() }.joinToString(" · "),
        )
        if (record.allergies.isEmpty()) Text("No allergy recorded. This does not mean there is none.")
        // Empty headings stay hidden.
        Kind.entries.forEach { kind ->
            val lines = record.visits.flatMap { saved ->
                saved.items.filter { it.kind == kind }.map { saved.savedAt to it }
            }
            if (lines.isNotEmpty()) {
                Panel(kind.title) {
                    lines.forEach { (time, item) -> Text("${summary(item)}  (${day(time)})") }
                }
            }
        }
        record.visits.forEach { saved ->
            var open by remember(saved) { mutableStateOf(false) }
            Box(Modifier.clickable { open = !open }) {
                Panel("Visit note, ${DateFormat.getDateTimeInstance().format(Date(saved.savedAt))}") {
                    if (open) {
                        Text(if (saved.recordingAgreed) "Recording agreed" else "No recording agreement noted")
                        saved.note.forEach { Text(it) }
                    } else {
                        Text("Tap to read", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
