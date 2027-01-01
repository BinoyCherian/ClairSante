package org.clairsante.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private data class Heading(val section: Section, val name: String, val keywords: String)

/** Headings and key words of the chosen department. */
@Composable
fun EditorScreen(visit: VisitViewModel) {
    BackHandler { visit.show(Screen.SETTINGS) }
    val language = currentLanguage()
    val profile = visit.chosenProfile
    fun rows(of: Profile) = of.sections.map { Heading(it, it.name(language), it.keywords.joinToString(", ")) }
    val rows = remember(profile, language) { mutableStateListOf<Heading>().apply { addAll(rows(profile)) } }
    Page(profile.name(language)) {
        TextButton(onClick = { visit.show(Screen.SETTINGS) }) { Text(stringResource(R.string.tab_settings)) }
        rows.forEachIndexed { index, row ->
            Panel {
                OutlinedTextField(
                    value = row.name,
                    onValueChange = { rows[index] = row.copy(name = it) },
                    label = { Text(stringResource(R.string.heading_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = row.keywords,
                    onValueChange = { rows[index] = row.copy(keywords = it) },
                    label = { Text(stringResource(R.string.key_words)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { rows.removeAt(index) }) { Text(stringResource(R.string.delete)) }
            }
        }
        OutlinedButton(
            onClick = {
                // A new heading wins over the shipped ones when both match.
                val id = "CUSTOM_${System.currentTimeMillis()}"
                rows.add(Heading(Section(id, emptyMap(), emptyList(), 0), "", ""))
            },
        ) { Text(stringResource(R.string.add_heading)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val sections = rows.filter { it.name.isNotBlank() }.map {
                        val section = if (it.section.names.isEmpty()) it.section.copy(names = mapOf("en" to it.name.trim())) else it.section
                        CustomProfiles.edited(section, language, it.name, it.keywords)
                    }
                    visit.saveProfile(profile.copy(sections = sections))
                    visit.show(Screen.SETTINGS)
                },
            ) { Text(stringResource(R.string.save)) }
            TextButton(onClick = { visit.resetProfile(profile.id); visit.show(Screen.SETTINGS) }) {
                Text(stringResource(R.string.reset_default))
            }
        }
    }
}
