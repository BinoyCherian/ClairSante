package org.clairsante.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

/** Sentences the professional says often, added with one tap. Kept per department. */
@Composable
fun PhraseSettings(visit: VisitViewModel) {
    var typed by rememberSaveable { mutableStateOf("") }
    Panel(stringResource(R.string.phrases)) {
        visit.phrases.forEach { phrase ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(phrase, Modifier.weight(1f))
                TextButton(onClick = { visit.removePhrase(phrase) }) { Text(stringResource(R.string.delete)) }
            }
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            label = { Text(stringResource(R.string.new_phrase)) },
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(enabled = typed.isNotBlank(), onClick = { visit.addPhrase(typed); typed = "" }) {
            Text(stringResource(R.string.add))
        }
    }
}

@Composable
fun BackupSettings(visit: VisitViewModel) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Int?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            result = runCatching {
                // Made before the file is opened, so that a failure does not empty an older backup.
                val locked = Backup.lock(visit.export(), password)
                context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(locked) }
            }.fold({ visit.backedUp(); R.string.backup_done }, { R.string.backup_failed })
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            result = runCatching {
                val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                visit.restore(Backup.open(bytes, password))
            }.fold({ R.string.restore_done }, { R.string.backup_failed })
        }
    }
    val ready = password.length >= Backup.MINIMUM_PASSWORD
    Panel(stringResource(R.string.backup)) {
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; result = null },
            label = { Text(stringResource(R.string.password)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.backup_warning))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = ready, onClick = { visit.expectReturn(); save.launch("clairsante-backup.clsb") }) {
                Text(stringResource(R.string.backup_make))
            }
            OutlinedButton(enabled = ready, onClick = { confirm = true }) { Text(stringResource(R.string.backup_restore)) }
        }
        result?.let { Text(stringResource(it)) }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.backup_restore)) },
        text = { Text(stringResource(R.string.restore_warning)) },
        confirmButton = {
            TextButton(onClick = { confirm = false; visit.expectReturn(); load.launch(arrayOf("*/*")) }) {
                Text(stringResource(R.string.backup_restore))
            }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
