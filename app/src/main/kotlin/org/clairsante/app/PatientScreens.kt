package org.clairsante.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

fun patientLabel(patient: Patient) =
    listOf(patient.name, patient.birthDate, "#${patient.id}").filter { it.isNotBlank() }.joinToString(" · ")

private fun day(time: Long) = DateFormat.getDateInstance().format(Date(time))

/** Home: find a patient, or add one. */
@Composable
fun PatientsScreen(visit: VisitViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var birth by rememberSaveable { mutableStateOf("") }
    var sure by remember { mutableStateOf(false) }
    Page {
        Text("Patients", style = MaterialTheme.typography.titleLarge)
        Text("Demo: use made-up patients only")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search or new patient name") },
            modifier = Modifier.fillMaxWidth(),
        )
        val found = visit.patients.filter { it.name.contains(query.trim(), ignoreCase = true) }
        found.forEach { patient ->
            OutlinedButton(onClick = { visit.open(patient) }, modifier = Modifier.fillMaxWidth()) {
                Text(patientLabel(patient))
            }
        }
        if (query.isNotBlank()) {
            OutlinedTextField(
                value = birth,
                onValueChange = { birth = it },
                label = { Text("Date of birth (optional)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { visit.addPatient(query, birth) }) { Text("Add patient") }
        }
        if (visit.patients.isNotEmpty()) {
            TextButton(onClick = { if (sure) visit.deleteAll() else sure = true }) {
                Text(if (sure) "Tap again to delete everything" else "Delete all records")
            }
        }
    }
}

/** What has been recorded for one patient. Entries are listed as saved, never merged. */
@Composable
fun PatientScreen(visit: VisitViewModel) {
    BackHandler { visit.showPatients() }
    val patient = visit.patient ?: return
    Page {
        TextButton(onClick = { visit.showPatients() }) { Text("All patients") }
        Text(patientLabel(patient), style = MaterialTheme.typography.titleLarge)
        Button(
            onClick = { visit.startVisit() },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("New visit", color = Color.White) }

        if (visit.history.none { saved -> saved.items.any { it.kind == Kind.ALLERGY } }) {
            Text("No allergy recorded. This does not mean there is none.")
        }
        // Empty headings stay hidden.
        Kind.entries.forEach { kind ->
            val lines = visit.history.flatMap { saved ->
                saved.items.filter { it.kind == kind }.map { saved.savedAt to it }
            }
            if (lines.isNotEmpty()) {
                Text(kind.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                lines.forEach { (time, item) ->
                    Text("${item.values.filter { it.isNotBlank() }.joinToString(" · ")}  (${day(time)})")
                }
            }
        }

        if (visit.history.isNotEmpty()) Text("Visit notes", style = MaterialTheme.typography.titleMedium)
        visit.history.forEach { saved ->
            var open by remember(saved) { mutableStateOf(false) }
            Card(onClick = { open = !open }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(DateFormat.getDateTimeInstance().format(Date(saved.savedAt)))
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
