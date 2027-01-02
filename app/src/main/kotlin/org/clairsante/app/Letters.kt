package org.clairsante.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.text.DateFormat
import java.util.Date

enum class LetterKind(val title: Int) { REFERRAL(R.string.referral), INSTRUCTIONS(R.string.instructions) }

data class Letter(val kind: LetterKind, val record: PatientRecord, val visit: SavedVisit)

/** A first draft made only of what was confirmed and said. The professional edits it before sharing. */
fun draftLetter(context: Context, letter: Letter, profiles: List<Profile>, language: String, author: String): String {
    val (kind, record, visit) = letter
    val sections = profiles.flatMap { it.sections }.associateBy { it.id }
    val referral = kind == LetterKind.REFERRAL
    return buildString {
        appendLine(DateFormat.getDateInstance().format(Date(visit.savedAt)))
        appendLine(record.patient.name)
        if (record.patient.birthDate.isNotBlank()) appendLine(record.patient.birthDate)
        appendLine()
        if (referral) appendLine(context.getString(R.string.dear_colleague))
        appendLine(context.getString(if (referral) R.string.referral_intro else R.string.instructions_intro))
        // Patients get the plan and treatment; colleagues get the whole note.
        val wanted = visit.note.filter { referral || it.section in setOf("PLAN", "TREATMENT", "EXERCISES", "CARE") }
        wanted.groupBy { sections[it.section]?.name(language) ?: context.getString(R.string.unsorted) }
            .forEach { (title, lines) ->
                appendLine()
                appendLine(title)
                lines.forEach { appendLine(it.text) }
            }
        val shown = if (referral) listOf(Kind.ALLERGY, Kind.MEDICATION, Kind.OBSERVATION, Kind.TEST, Kind.IMAGING)
            else listOf(Kind.MEDICATION, Kind.TEST, Kind.IMAGING)
        shown.forEach { item ->
            // Allergies, and for a colleague medicines, come from the whole record; the rest from this visit.
            val lines = when {
                item == Kind.ALLERGY -> record.allergies.map { describe(context, it) }
                item == Kind.MEDICATION && referral -> record.current.flatMap { saved ->
                    // Each with its date, because an older entry may no longer be true.
                    val day = DateFormat.getDateInstance().format(Date(saved.savedAt))
                    saved.items.filter { it.kind == item }.map { "${describe(context, it)} ($day)" }
                }
                else -> visit.items.filter { it.kind == item }.map { describe(context, it) }
            }
            if (lines.isNotEmpty()) {
                appendLine()
                appendLine(context.getString(item.title))
                lines.forEach { appendLine(it) }
            }
        }
        appendLine()
        if (Engines.SPEECH_ID in visit.engine) {
            appendLine(context.getString(R.string.ai_mention))
            appendLine()
        }
        appendLine(context.getString(R.string.regards))
        append(author)
    }
}

@Composable
fun LetterScreen(visit: VisitViewModel) {
    BackHandler { visit.show(Screen.PATIENT) }
    val letter = visit.letter ?: return
    val context = LocalContext.current
    val language = currentLanguage()
    var text by rememberSaveable(letter.visit.id, letter.kind) {
        mutableStateOf(draftLetter(context, letter, visit.profiles, language, visit.author))
    }
    val title = stringResource(letter.kind.title)
    Page(title) {
        TextButton(onClick = { visit.show(Screen.PATIENT) }) { Text(stringResource(R.string.cancel)) }
        OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                visit.expectReturn()
                val data = Report.bytes(listOf(Block(title, 16f, true), Block(text)))
                visit.issue(letter.record.patient.id, letter.visit.id, title, data)
                Report.share(context, data)
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.share_pdf)) }
    }
}
