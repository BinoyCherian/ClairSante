package org.clairsante.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
        Panel(stringResource(R.string.department)) {
            visit.profiles.forEach { profile ->
                Choice(profile.name(shown), visit.chosenProfile.id == profile.id) { visit.chooseProfile(profile.id) }
            }
        }
        Panel(stringResource(R.string.screen_language)) {
            (listOf<String?>(null) + APP_LANGUAGES).forEach { tag ->
                val label = if (tag == null) stringResource(R.string.system_default) else languageName(tag)
                Choice(label, screenLanguage == tag) { context.findActivity()?.let { AppLanguage.choose(it, tag) } }
            }
        }
        Panel(stringResource(R.string.speech_language)) {
            APP_LANGUAGES.forEach { tag ->
                Choice(languageName(tag), visit.speech == tag) { visit.chooseSpeech(tag) }
            }
        }
        Panel(stringResource(R.string.ai_engine)) { Text(stringResource(R.string.ai_current)) }
    }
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
