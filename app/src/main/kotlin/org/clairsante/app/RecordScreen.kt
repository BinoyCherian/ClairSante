package org.clairsante.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Home: speak first, choose the patient afterwards. */
@Composable
fun RecordScreen(visit: VisitViewModel, dictation: Dictation, hasMicrophone: () -> Boolean) {
    var french by rememberSaveable { mutableStateOf(false) }
    var typing by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var askAgreement by remember { mutableStateOf(false) }
    var askDiscard by remember { mutableStateOf(false) }
    val language = if (french) "fr-FR" else "en-US"
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) dictation.start(language)
    }
    fun record() {
        if (hasMicrophone()) dictation.start(language) else permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("New visit", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                listOf(false to "EN", true to "FR").forEach { (value, name) ->
                    FilterChip(
                        selected = french == value,
                        enabled = !dictation.listening,
                        onClick = { french = value },
                        label = { Text(name) },
                    )
                }
            }
            if (visit.entries.isEmpty()) {
                Panel {
                    Text("Tap the red button and talk through the visit.", style = MaterialTheme.typography.titleMedium)
                    Text("Say the patient's name and you will be offered their record when you review.")
                    Text("Demo: made-up patients only.", style = MaterialTheme.typography.bodySmall)
                }
            }
            // Empty headings stay hidden.
            Section.entries.forEach { section ->
                val lines = visit.entries.filter { it.section == section }
                if (lines.isNotEmpty()) {
                    Panel(section.title) { lines.forEach { EntryRow(it, visit) } }
                }
            }
            if (visit.entries.isNotEmpty()) {
                TextButton(onClick = { askDiscard = true }) { Text("Discard visit") }
            }
        }

        Column(
            Modifier.fillMaxWidth().background(Color.White).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            dictation.problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (dictation.partial.isNotEmpty()) Text(dictation.partial)
            if (typing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        label = { Text("Type a sentence") },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(enabled = typed.isNotBlank(), onClick = { visit.add(typed); typed = "" }) { Text("Add") }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    TextButton(onClick = { typing = !typing }) { Text(if (typing) "Hide" else "Type") }
                }
                RecordButton(dictation.listening) {
                    when {
                        dictation.listening -> dictation.stop()
                        visit.agreed -> record()
                        else -> askAgreement = true
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Button(
                        enabled = visit.entries.isNotEmpty() && !dictation.listening && !dictation.finishing,
                        onClick = { dictation.release(); visit.review() },
                    ) { Text("Review") }
                }
            }
            Text(
                if (dictation.listening) "Listening… tap to stop" else "Tap to record",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    if (askDiscard) {
        AlertDialog(
            onDismissRequest = { askDiscard = false },
            title = { Text("Discard this visit?") },
            text = { Text("It has not been saved.") },
            confirmButton = {
                TextButton(onClick = { askDiscard = false; dictation.release(); visit.discard() }) { Text("Discard") }
            },
            dismissButton = { TextButton(onClick = { askDiscard = false }) { Text("Keep") } },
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

/** A red circle to start; a square inside it to stop. */
@Composable
private fun RecordButton(listening: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = RecordRed),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        modifier = Modifier.size(84.dp).semantics { contentDescription = if (listening) "Stop" else "Record" },
    ) {
        Box(
            Modifier.size(if (listening) 28.dp else 36.dp)
                .clip(if (listening) RoundedCornerShape(6.dp) else CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
private fun EntryRow(entry: Entry, visit: VisitViewModel) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(entry.text, Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 6.dp))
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
