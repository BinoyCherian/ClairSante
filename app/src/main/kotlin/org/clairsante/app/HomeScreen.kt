package org.clairsante.app

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** The day's work: start a visit, pick up an unfinished one, see what was saved. */
@Composable
fun HomeScreen(visit: VisitViewModel) {
    val time = DateFormat.getTimeInstance(DateFormat.SHORT)
    val midnight = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    var deleting by remember { mutableStateOf<SavedDraft?>(null) }
    val today = visit.records
        .flatMap { record -> record.current.filter { it.savedAt >= midnight }.map { record to it } }
        .sortedByDescending { it.second.savedAt }
    deleting?.let { saved ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.discard_question)) },
            text = { Text(stringResource(R.string.discard_text)) },
            confirmButton = {
                TextButton(onClick = { deleting = null; visit.deleteDraft(saved) }) { Text(stringResource(R.string.discard)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.keep)) } },
        )
    }
    Page(stringResource(R.string.tab_today)) {
        Text(
            "${DateFormat.getDateInstance(DateFormat.FULL).format(Date())} · ${visit.chosenProfile.name(currentLanguage())}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(
            onClick = { visit.show(Screen.RECORD) },
            colors = ButtonDefaults.buttonColors(containerColor = RecordRed, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
        ) { Text(stringResource(R.string.new_visit), style = MaterialTheme.typography.titleLarge) }
        if (visit.drafts.isNotEmpty()) {
            Text(stringResource(R.string.unfinished), style = MaterialTheme.typography.titleMedium)
            visit.drafts.forEach { saved ->
                Panel(DateFormat.getDateTimeInstance().format(Date(saved.updatedAt))) {
                    saved.draft.entries.firstOrNull()?.let { Text(it.text, maxLines = 2) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { visit.resume(saved) }) { Text(stringResource(R.string.resume)) }
                        TextButton(onClick = { deleting = saved }) { Text(stringResource(R.string.delete)) }
                    }
                }
            }
        }
        if (visit.reminders.isNotEmpty()) {
            Text(stringResource(R.string.follow_ups), style = MaterialTheme.typography.titleMedium)
            val byId = visit.records.associateBy { it.patient.id }
            visit.reminders.take(20).forEach { reminder ->
                val record = byId[reminder.patientId] ?: return@forEach
                Panel(stringResource(R.string.due, dayText(reminder.due))) {
                    Text(record.patient.name, style = MaterialTheme.typography.titleMedium)
                    Text(reminder.text)
                    Row {
                        TextButton(onClick = { visit.finish(reminder) }) { Text(stringResource(R.string.done)) }
                        TextButton(onClick = { visit.view(record) }) { Text(stringResource(R.string.tab_patients)) }
                    }
                }
            }
        }
        Text(stringResource(R.string.saved_today), style = MaterialTheme.typography.titleMedium)
        if (today.isEmpty()) Text(stringResource(R.string.nothing_today))
        today.take(30).forEach { (record, saved) ->
            Box(Modifier.clickable { visit.view(record) }) {
                Panel {
                    Text(record.patient.name, style = MaterialTheme.typography.titleMedium)
                    Text(time.format(Date(saved.savedAt)), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
