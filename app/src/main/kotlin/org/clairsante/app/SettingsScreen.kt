package org.clairsante.app

import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(visit: VisitViewModel) {
    val context = LocalContext.current
    val screenLanguage = AppLanguage.current(context)
    val shown = currentLanguage()
    Page(stringResource(R.string.tab_settings)) {
        Panel(stringResource(R.string.about_you)) {
            OutlinedTextField(
                value = visit.authorName,
                onValueChange = { visit.setAuthor(it, visit.authorRole) },
                label = { Text(stringResource(R.string.your_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = visit.authorRole,
                onValueChange = { visit.setAuthor(visit.authorName, it) },
                label = { Text(stringResource(R.string.your_role)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Panel(stringResource(R.string.department)) {
            visit.profiles.forEach { profile ->
                Choice(profile.name(shown), visit.chosenProfile.id == profile.id) { visit.chooseProfile(profile.id) }
            }
            TextButton(onClick = { visit.show(Screen.EDITOR) }) { Text(stringResource(R.string.edit_department)) }
        }
        val system = stringResource(R.string.system_default)
        LanguageSetting(
            stringResource(R.string.screen_language), listOf<String?>(null) + APP_LANGUAGES, screenLanguage,
            { if (it == null) system else languageName(it) },
        ) { tag -> context.findActivity()?.let { AppLanguage.choose(it, tag) } }
        LanguageSetting(
            stringResource(R.string.speech_language), APP_LANGUAGES, visit.speech, { languageName(it) },
        ) { visit.chooseSpeech(it) }
        PhraseSettings(visit)
        BackupSettings(visit)
        Panel(stringResource(R.string.security)) {
            val possible = hasScreenLock(context)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = visit.lockEnabled,
                    enabled = possible,
                    role = Role.Switch,
                    onValueChange = { visit.chooseLock(it) },
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.app_lock), Modifier.weight(1f))
                Switch(checked = visit.lockEnabled, onCheckedChange = null, enabled = possible)
            }
            Text(stringResource(if (possible) R.string.app_lock_hint else R.string.no_screen_lock))
        }
        Panel(stringResource(R.string.ai_speech)) { Choice(stringResource(R.string.engine_phone), true) {} }
        Panel(stringResource(R.string.ai_writer)) {
            Engines.writers.forEach { writer ->
                Choice(stringResource(writer.title), visit.writer.id == writer.id) { visit.chooseWriter(writer) }
            }
        }
        TextButton(onClick = { visit.show(Screen.ACTIVITY) }) { Text(stringResource(R.string.activity)) }
    }
}

/** Shows the current choice. A tap opens the whole list, which is too long for the screen itself. */
@Composable
private fun <T> LanguageSetting(
    title: String,
    options: List<T>,
    current: T,
    label: @Composable (T) -> String,
    onChoose: (T) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Panel(title) {
        TextButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(label(current), Modifier.fillMaxWidth())
        }
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    Choice(label(option), option == current) {
                        open = false
                        onChoose(option)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label)
    }
}
