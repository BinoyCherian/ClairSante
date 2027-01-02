package org.clairsante.app

import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.ui.res.stringResource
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
fun RecordScreen(visit: VisitViewModel, dictation: SpeechEngine, hasMicrophone: () -> Boolean) {
    var typing by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var askAgreement by remember { mutableStateOf(false) }
    var askDiscard by remember { mutableStateOf(false) }
    val language = speechTag(visit.speech)
    val shown = currentLanguage()
    var editing by remember { mutableStateOf<Entry?>(null) }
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
            Text(stringResource(if (visit.amends == null) R.string.new_visit else R.string.correct_visit), style = MaterialTheme.typography.headlineMedium)
            Text("${visit.profile.name(shown)} · ${languageName(visit.speech)}", style = MaterialTheme.typography.bodySmall)
            if (visit.entries.isEmpty()) {
                Panel {
                    Text(stringResource(R.string.start_hint), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.name_hint))
                    Text(stringResource(R.string.demo_only), style = MaterialTheme.typography.bodySmall)
                }
            }
            PatientSpoken(visit)
            // Empty headings stay hidden. Headings from another profile count as unsorted.
            val known = visit.profile.sections.map { it.id }.toSet()
            val headings = visit.profile.sections.map { it.id to it.name(shown) } +
                (Section.UNSORTED to stringResource(R.string.unsorted))
            headings.forEach { (id, title) ->
                val lines = visit.entries.filter {
                    it.section == id || (id == Section.UNSORTED && it.section !in known && it.section != id)
                }
                if (lines.isNotEmpty()) {
                    Panel(title) { lines.forEach { EntryRow(it, visit, headings) { editing = it } } }
                }
            }
            visit.photos.forEach { id -> Photo(visit, id) { visit.removePhoto(id) } }
            AddPhoto(visit)
            if (visit.entries.isNotEmpty() || visit.photos.isNotEmpty()) {
                Row {
                    TextButton(onClick = { dictation.release(); visit.setAside() }) { Text(stringResource(R.string.set_aside)) }
                    TextButton(onClick = { askDiscard = true }) { Text(stringResource(R.string.discard_visit)) }
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (visit.declined) Text(stringResource(R.string.declined_noted), color = MaterialTheme.colorScheme.error)
            if (visit.alone) Text(stringResource(R.string.dictating_alone))
            dictation.problem?.let { (message, code) -> Text(stringResource(message, code), color = MaterialTheme.colorScheme.error) }
            if (dictation.partial.isNotEmpty()) Text(dictation.partial)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visit.phrases.forEach { phrase ->
                    AssistChip(onClick = { visit.add(phrase) }, label = { Text(phrase, maxLines = 1) })
                }
            }
            if (typing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        label = { Text(stringResource(R.string.type_sentence)) },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(enabled = typed.isNotBlank(), onClick = { visit.add(typed); typed = "" }) { Text(stringResource(R.string.add)) }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    TextButton(onClick = { typing = !typing }) { Text(stringResource(if (typing) R.string.hide else R.string.type)) }
                }
                RecordButton(dictation.listening) {
                    when {
                        dictation.listening -> dictation.stop()
                        visit.mayRecord -> record()
                        else -> askAgreement = true
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Button(
                        enabled = visit.entries.isNotEmpty() && !dictation.listening && !dictation.finishing,
                        onClick = { dictation.release(); visit.review() },
                    ) { Text(stringResource(R.string.review)) }
                }
            }
            Text(
                stringResource(if (dictation.listening) R.string.listening else R.string.tap_to_record),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    editing?.let { entry ->
        EditDialog(entry, onSave = { visit.rewrite(entry, it); editing = null }, onDismiss = { editing = null })
    }

    if (askDiscard) {
        AlertDialog(
            onDismissRequest = { askDiscard = false },
            title = { Text(stringResource(R.string.discard_question)) },
            text = { Text(stringResource(R.string.discard_text)) },
            confirmButton = {
                TextButton(onClick = { askDiscard = false; dictation.release(); visit.discard() }) { Text(stringResource(R.string.discard)) }
            },
            dismissButton = { TextButton(onClick = { askDiscard = false }) { Text(stringResource(R.string.keep)) } },
        )
    }

    if (askAgreement) {
        AlertDialog(
            onDismissRequest = { askAgreement = false },
            title = { Text(stringResource(R.string.agreement_title)) },
            text = { Text(stringResource(R.string.agreement_question)) },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { visit.agree(); askAgreement = false; record() }) { Text(stringResource(R.string.agreed_yes)) }
                    TextButton(onClick = { visit.decline(); askAgreement = false }) { Text(stringResource(R.string.patient_declined)) }
                    TextButton(onClick = { visit.dictateAlone(); askAgreement = false; record() }) {
                        Text(stringResource(R.string.dictate_alone))
                    }
                    TextButton(onClick = { askAgreement = false }) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }
}

/** The patient can be chosen as soon as their name has been said. The app never chooses by itself. */
@Composable
private fun PatientSpoken(visit: VisitViewModel) {
    val chosen = visit.selected
    if (chosen != null) {
        Panel(stringResource(R.string.check_patient), MaterialTheme.colorScheme.primaryContainer) {
            PatientFacts(chosen)
            TextButton(onClick = { visit.select(null) }) { Text(stringResource(R.string.change_patient)) }
        }
    } else if (visit.heard.isNotEmpty()) {
        Panel(stringResource(R.string.name_heard)) {
            visit.heard.take(3).forEach { record ->
                Panel(color = MaterialTheme.colorScheme.background) {
                    PatientFacts(record)
                    OutlinedButton(onClick = { visit.select(record) }) { Text(stringResource(R.string.this_patient)) }
                }
            }
        }
    }
}

/** A red circle to start; a square inside it to stop. */
@Composable
private fun RecordButton(listening: Boolean, onClick: () -> Unit) {
    val label = stringResource(if (listening) R.string.stop else R.string.record)
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = RecordRed),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        modifier = Modifier.size(84.dp).semantics { contentDescription = label },
    ) {
        Box(
            Modifier.size(if (listening) 28.dp else 36.dp)
                .clip(if (listening) RoundedCornerShape(6.dp) else CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
private fun EntryRow(entry: Entry, visit: VisitViewModel, headings: List<Pair<String, String>>, onEdit: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(entry.text, Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 6.dp))
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = { open = false; onEdit() })
            headings.filter { it.first != entry.section }.forEach { (id, title) ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_to, title)) },
                    onClick = { visit.move(entry, id); open = false },
                )
            }
            DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = { visit.delete(entry); open = false })
        }
    }
}

@Composable
private fun EditDialog(entry: Entry, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember(entry) { mutableStateOf(entry.text) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_sentence)) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }) },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
