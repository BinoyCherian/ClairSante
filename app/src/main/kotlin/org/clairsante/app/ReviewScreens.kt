package org.clairsante.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
private fun Page(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { content() }
    }
}

@Composable
fun ConfirmScreen(visit: VisitViewModel) {
    BackHandler { visit.back() }
    Page {
        Text("Check before saving", style = MaterialTheme.typography.titleLarge)
        Text("Patient (made-up)")
        visit.patients.forEach { patient ->
            FilterChip(
                selected = visit.patientId == patient.id,
                onClick = { visit.choosePatient(patient.id) },
                label = { Text("${patient.name} (#${patient.id})") },
            )
        }
        OutlinedTextField(
            value = visit.newPatient,
            onValueChange = { visit.typePatient(it) },
            label = { Text("New patient name") },
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Suggestions can be wrong or incomplete. Tick each one only after checking it.")
        visit.items.forEachIndexed { index, item ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.kind.title, style = MaterialTheme.typography.titleMedium)
                    if (item.source.isNotEmpty()) Text("Heard: \"${item.source}\"", style = MaterialTheme.typography.bodySmall)
                    item.kind.labels.forEachIndexed { field, label ->
                        OutlinedTextField(
                            value = item.values[field],
                            onValueChange = { visit.edit(index, field, it) },
                            label = { Text(label) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(item.confirmed, { visit.tick(index, it) }, enabled = item.complete)
                        Text("Correct", Modifier.weight(1f))
                        TextButton(onClick = { visit.remove(index) }) { Text("Remove") }
                    }
                }
            }
        }
        Text("Add by hand:")
        Kind.entries.forEach { kind -> TextButton(onClick = { visit.addBlank(kind) }) { Text("+ ${kind.title}") } }
        Button(onClick = { visit.save() }, enabled = visit.canSave, modifier = Modifier.fillMaxWidth()) {
            Text("Confirm and save")
        }
        TextButton(onClick = { visit.back() }) { Text("Back to note") }
    }
}

@Composable
fun RecordsScreen(visit: VisitViewModel) {
    BackHandler { visit.back() }
    var sure by remember { mutableStateOf(false) }
    Page {
        TextButton(onClick = { visit.back() }) { Text("Back") }
        Text("Saved records", style = MaterialTheme.typography.titleLarge)
        if (visit.records.isEmpty()) Text("Nothing saved yet.")
        visit.records.forEach { record ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(record.patient, style = MaterialTheme.typography.titleMedium)
                    Text(DateFormat.getDateTimeInstance().format(Date(record.savedAt)))
                    record.items.forEach { item ->
                        Text("${item.kind.title}: ${item.values.filter { it.isNotBlank() }.joinToString(" · ")}")
                    }
                    Text("Note", style = MaterialTheme.typography.titleSmall)
                    record.note.forEach { Text(it) }
                }
            }
        }
        if (visit.records.isNotEmpty()) {
            TextButton(onClick = { if (sure) visit.deleteAll() else sure = true }) {
                Text(if (sure) "Tap again to delete everything" else "Delete all records")
            }
        }
    }
}
