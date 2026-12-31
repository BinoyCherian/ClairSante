package org.clairsante.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ReviewScreen(visit: VisitViewModel) {
    BackHandler { visit.show(Screen.RECORD) }
    Page("Review") {
        PatientPicker(visit)
        if (visit.items.isNotEmpty()) Text("Suggestions can be wrong. Tick each one after checking it.")
        visit.items.forEachIndexed { index, item ->
            Panel(item.kind.title) {
                if (item.source.isNotEmpty()) Text("Heard: \"${item.source}\"", style = MaterialTheme.typography.bodySmall)
                item.kind.labels.forEachIndexed { field, label ->
                    if (item.kind == Kind.ALLERGY && field == 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("present" to "Allergic", "none" to "Not allergic").forEach { (value, name) ->
                                FilterChip(
                                    selected = item.values[1] == value,
                                    onClick = { visit.edit(index, 1, value) },
                                    label = { Text(name) },
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = item.values[field],
                            onValueChange = { visit.edit(index, field, it) },
                            label = { Text(label) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(item.confirmed, { visit.tick(index, it) }, enabled = item.complete)
                    Text("Correct", Modifier.weight(1f))
                    TextButton(onClick = { visit.remove(index) }) { Text("Remove") }
                }
            }
        }
        AddByHand(visit)
        if (visit.selected == null) Text("Choose the patient to save.", color = MaterialTheme.colorScheme.error)
        Button(onClick = { visit.save() }, enabled = visit.canSave, modifier = Modifier.fillMaxWidth()) {
            Text("Confirm and save")
        }
        TextButton(onClick = { visit.show(Screen.RECORD) }) { Text("Back to note") }
    }
}

@Composable
private fun PatientPicker(visit: VisitViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var birth by rememberSaveable { mutableStateOf("") }
    val chosen = visit.selected
    if (chosen != null) {
        Panel("Patient: check this is the right person", MaterialTheme.colorScheme.primaryContainer) {
            PatientFacts(chosen)
            TextButton(onClick = { visit.select(null) }) { Text("Change patient") }
        }
        return
    }
    Panel("Who is this visit for?") {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search patient") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val typed = query.isNotBlank()
        val matches = if (typed) visit.search(query) else visit.heard
        if (!typed && matches.isNotEmpty()) Text("Name heard in the note:")
        matches.take(5).forEach { record ->
            Panel(color = MaterialTheme.colorScheme.background) {
                PatientFacts(record)
                OutlinedButton(onClick = { visit.select(record) }) { Text("This is the patient") }
            }
        }
        if (typed) {
            OutlinedTextField(
                value = birth,
                onValueChange = { birth = it },
                label = { Text("Date of birth (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { visit.addAndSelect(query, birth) }) { Text("Add as new patient") }
        }
    }
}

@Composable
private fun AddByHand(visit: VisitViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = !open }) { Text("Add an item by hand") }
    if (open) {
        Panel {
            Kind.entries.forEach { kind ->
                TextButton(onClick = { visit.addBlank(kind); open = false }) { Text(kind.title) }
            }
        }
    }
}
