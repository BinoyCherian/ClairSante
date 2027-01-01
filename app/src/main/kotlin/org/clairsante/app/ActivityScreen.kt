package org.clairsante.app

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import java.text.DateFormat
import java.util.Date

/** What the log can record. Stored by name, shown in the screen's language. */
enum class Action(val title: Int) {
    VISIT_SAVED(R.string.act_saved),
    VISIT_CORRECTED(R.string.act_corrected),
    PATIENT_ADDED(R.string.act_added),
    PATIENT_EDITED(R.string.act_edited),
    PATIENTS_MERGED(R.string.act_merged),
    DOCUMENT_SHARED(R.string.act_shared),
    BACKUP_MADE(R.string.act_backup),
    BACKUP_RESTORED(R.string.act_restored),
    ALL_DELETED(R.string.act_deleted),
}

data class LogEntry(val at: Long, val who: String, val action: String, val detail: String)

/** Newest first. Holds patient numbers only, no names or clinical content. */
@Composable
fun ActivityScreen(visit: VisitViewModel) {
    BackHandler { visit.show(Screen.SETTINGS) }
    val entries = remember { visit.log() }
    Page(stringResource(R.string.activity)) {
        TextButton(onClick = { visit.show(Screen.SETTINGS) }) { Text(stringResource(R.string.tab_settings)) }
        entries.forEach { entry ->
            val action = Action.entries.find { it.name == entry.action }
            Panel {
                Text(
                    listOf(action?.let { stringResource(it.title) } ?: entry.action, entry.detail)
                        .filter { it.isNotBlank() }.joinToString(" · "),
                )
                Text(
                    listOf(DateFormat.getDateTimeInstance().format(Date(entry.at)), entry.who)
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
