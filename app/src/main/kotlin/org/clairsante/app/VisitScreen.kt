package org.clairsante.app

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun VisitScreen(visit: VisitViewModel, dictation: Dictation, hasMicrophone: () -> Boolean) {
    var leaving by remember { mutableStateOf(false) }
    fun leave() {
        if (visit.entries.isEmpty()) { dictation.release(); visit.leaveVisit() } else leaving = true
    }
    BackHandler { leave() }
    var french by rememberSaveable { mutableStateOf(false) }
    var askAgreement by remember { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    val language = if (french) "fr-FR" else "en-US"
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) dictation.start(language)
    }
    fun record() {
        if (hasMicrophone()) dictation.start(language) else permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    Scaffold(
        bottomBar = {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                dictation.problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (dictation.partial.isNotEmpty()) Text(dictation.partial)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = typed,
                            onValueChange = { typed = it },
                            label = { Text("Or type a sentence") },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            enabled = typed.isNotBlank(),
                            onClick = { visit.add(typed); typed = "" },
                        ) { Text("Add") }
                    }
                    Button(
                        onClick = {
                            when {
                                dictation.listening -> dictation.stop()
                                visit.agreed -> record()
                                else -> askAgreement = true
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                        modifier = Modifier.size(88.dp),
                    ) { Text(if (dictation.listening) "Stop" else "Rec", color = Color.White) }
                    TextButton(
                        enabled = visit.entries.isNotEmpty() && !dictation.listening,
                        onClick = { dictation.release(); visit.review() },
                    ) { Text("Check and save") }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).statusBarsPadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                TextButton(onClick = { leave() }) { Text("Back to patient") }
                visit.patient?.let { Text(patientLabel(it), style = MaterialTheme.typography.titleMedium) }
                // Recorded allergies stay in view during the visit.
                visit.history.flatMap { it.items }.filter { it.kind == Kind.ALLERGY }.forEach {
                    Text("Recorded allergy: ${it.values.joinToString(" · ")}", color = MaterialTheme.colorScheme.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "English", true to "Français").forEach { (value, name) ->
                        FilterChip(
                            selected = french == value,
                            enabled = !dictation.listening,
                            onClick = { french = value },
                            label = { Text(name) },
                        )
                    }
                }
            }
            if (visit.entries.isEmpty()) {
                item { Text("Tap the red button and speak, for example: \"She has had a cough since Monday.\"") }
            }
            // Empty headings stay hidden.
            Section.entries.forEach { section ->
                val lines = visit.entries.filter { it.section == section }
                if (lines.isNotEmpty()) {
                    item(key = section.name) {
                        Text(section.title, style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    items(lines, key = { it.id }) { EntryRow(it, visit) }
                }
            }
        }
    }

    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            title = { Text("Leave without saving?") },
            text = { Text("This visit will be lost.") },
            confirmButton = {
                TextButton(onClick = { leaving = false; dictation.release(); visit.leaveVisit() }) { Text("Discard visit") }
            },
            dismissButton = { TextButton(onClick = { leaving = false }) { Text("Stay") } },
        )
    }

    if (askAgreement) {
        AlertDialog(
            onDismissRequest = { askAgreement = false },
            title = { Text("Recording agreement") },
            text = { Text("Has the patient been informed and agreed to be recorded?") },
            confirmButton = {
                TextButton(onClick = { visit.agreed = true; askAgreement = false; record() }) { Text("Yes, agreed") }
            },
            dismissButton = { TextButton(onClick = { askAgreement = false }) { Text("No") } },
        )
    }
}

@Composable
private fun EntryRow(entry: Entry, visit: VisitViewModel) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(entry.text, Modifier.fillMaxWidth().clickable { open = true }.padding(8.dp))
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Section.entries.filter { it != entry.section }.forEach { target ->
                DropdownMenuItem(
                    text = { Text("Move to: ${target.title}") },
                    onClick = { visit.move(entry, target); open = false },
                )
            }
            DropdownMenuItem(text = { Text("Delete") }, onClick = { visit.delete(entry); open = false })
        }
    }
}
