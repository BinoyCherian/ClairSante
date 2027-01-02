package org.clairsante.app

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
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
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            Page(stringResource(R.string.review)) {
                Step(1, stringResource(R.string.step_patient))
                PatientPicker(visit)
                Step(2, stringResource(R.string.items_title))
                if (visit.items.isNotEmpty()) Text(stringResource(R.string.tick_hint))
                visit.items.forEachIndexed { index, item ->
                    Panel(stringResource(item.kind.title)) {
                        if (item.source.isNotEmpty()) Text(stringResource(R.string.heard, item.source), style = MaterialTheme.typography.bodySmall)
                        item.kind.labels.forEachIndexed { field, label ->
                            if (item.kind == Kind.ALLERGY && field == 1) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("present" to R.string.allergic, "none" to R.string.not_allergic).forEach { (value, name) ->
                                        FilterChip(
                                            selected = item.values[1] == value,
                                            onClick = { visit.edit(index, 1, value) },
                                            label = { Text(stringResource(name)) },
                                        )
                                    }
                                }
                            } else {
                                val code = item.kind == Kind.ALLERGY && field == 0 && item.values[field] == ANY_KNOWN
                                OutlinedTextField(
                                    value = if (code) stringResource(R.string.any_known) else item.values[field],
                                    readOnly = code,
                                    onValueChange = { visit.edit(index, field, it) },
                                    label = { Text(stringResource(label)) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        if (item.kind == Kind.MEDICATION) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MEDICINE_STATUSES.forEach { status ->
                                    FilterChip(
                                        selected = item.status == status,
                                        onClick = { visit.setStatus(index, if (item.status == status) "" else status) },
                                        label = { Text(stringResource(statusTitle(status)!!)) },
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(item.confirmed, { visit.tick(index, it) }, enabled = item.complete)
                            Text(stringResource(R.string.correct), Modifier.weight(1f))
                            TextButton(onClick = { visit.remove(index) }) { Text(stringResource(R.string.remove)) }
                        }
                    }
                }
                AddByHand(visit)
                Panel(stringResource(R.string.follow_ups)) {
                    visit.followUps.forEachIndexed { index, planned ->
                        Text(planned.text)
                        Text(stringResource(R.string.due, dayText(LocalDate.now().toEpochDay() + planned.days)))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(planned.confirmed, { visit.tickFollowUp(index, it) })
                            Text(stringResource(R.string.correct), Modifier.weight(1f))
                            TextButton(onClick = { visit.removeFollowUp(index) }) { Text(stringResource(R.string.remove)) }
                        }
                    }
                    AddFollowUp(visit)
                }
                Step(3, stringResource(R.string.note_title))
                Panel { visit.entries.forEach { Text(it.text) } }
                TextButton(onClick = { visit.show(Screen.RECORD) }) { Text(stringResource(R.string.back_to_note)) }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (visit.author.isEmpty()) stringResource(R.string.no_author)
                    else stringResource(R.string.approved_by, visit.author),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (visit.selected == null) {
                    Text(stringResource(R.string.choose_patient), color = MaterialTheme.colorScheme.error)
                } else if (visit.items.isNotEmpty()) {
                    Text(stringResource(R.string.checked_count, visit.items.count { it.confirmed }, visit.items.size))
                }
                Button(onClick = { visit.save() }, enabled = visit.canSave, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.confirm_save))
                }
            }
        }
    }
}

@Composable
private fun Step(number: Int, title: String) =
    Text("$number · $title", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

@Composable
private fun PatientPicker(visit: VisitViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var birth by rememberSaveable { mutableStateOf("") }
    val chosen = visit.selected
    if (chosen != null) {
        Panel(stringResource(R.string.check_patient), MaterialTheme.colorScheme.primaryContainer) {
            PatientFacts(chosen)
            TextButton(onClick = { visit.select(null) }) { Text(stringResource(R.string.change_patient)) }
        }
        return
    }
    Panel(stringResource(R.string.who_is_it)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.search_patient)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val typed = query.isNotBlank()
        val matches = if (typed) visit.search(query) else visit.heard
        if (!typed && matches.isNotEmpty()) Text(stringResource(R.string.name_heard))
        matches.take(5).forEach { record ->
            Panel(color = MaterialTheme.colorScheme.background) {
                PatientFacts(record)
                OutlinedButton(onClick = { visit.select(record) }) { Text(stringResource(R.string.this_patient)) }
            }
        }
        if (typed) {
            OutlinedTextField(
                value = birth,
                onValueChange = { birth = it },
                label = { Text(stringResource(R.string.birth_optional)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { visit.addAndSelect(query, birth) }) { Text(stringResource(R.string.add_new_patient)) }
        }
    }
}

@Composable
private fun AddByHand(visit: VisitViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = !open }) { Text(stringResource(R.string.add_by_hand)) }
    if (open) {
        Panel {
            visit.profile.items.forEach { kind ->
                TextButton(onClick = { visit.addBlank(kind); open = false }) { Text(stringResource(kind.title)) }
            }
        }
    }
}

@Composable
private fun AddFollowUp(visit: VisitViewModel) {
    var days by rememberSaveable { mutableStateOf("") }
    var what by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        value = days,
        onValueChange = { text -> days = text.filter { it in '0'..'9' }.take(4) },
        label = { Text(stringResource(R.string.in_days)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = what,
        onValueChange = { what = it },
        label = { Text(stringResource(R.string.what_for)) },
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(
        enabled = (days.toIntOrNull() ?: 0) > 0 && what.isNotBlank(),
        onClick = { visit.addFollowUp(days.toInt(), what); days = ""; what = "" },
    ) { Text(stringResource(R.string.add_follow_up)) }
}
