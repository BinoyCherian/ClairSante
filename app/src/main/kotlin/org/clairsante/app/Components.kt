package org.clairsante.app

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import android.content.Context
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Teal = Color(0xFF0B6E62)
val RecordRed = Color(0xFFD13438)

private val light = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EFEA),
    onPrimaryContainer = Color(0xFF052E29),
    secondaryContainer = Color(0xFFD5EFEA),
    onSecondaryContainer = Color(0xFF052E29),
    background = Color(0xFFF4F7F6),
    surface = Color(0xFFF4F7F6),
    surfaceContainer = Color.White,
)

private val dark = darkColorScheme(
    primary = Color(0xFF7BD6C6),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF00504A),
    onPrimaryContainer = Color(0xFFD5EFEA),
    secondaryContainer = Color(0xFF00504A),
    onSecondaryContainer = Color(0xFFD5EFEA),
    background = Color(0xFF0F1514),
    surface = Color(0xFF0F1514),
    surfaceContainer = Color(0xFF1B2422),
)

/** Follows the phone's light or dark setting. */
@Composable
fun ClairTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) dark else light, content = content)

/** A scrolling screen with a large title. */
@Composable
fun Page(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        content()
    }
}

@Composable
fun Panel(
    title: String? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            title?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
            content()
        }
    }
}

/** The language the screen is shown in. */
@Composable
fun currentLanguage(): String = LocalConfiguration.current.locales[0].language

/** Stored codes are shown in the screen's language. */
fun describe(context: Context, item: Item): String = item.values.mapIndexed { index, value ->
    val word = when {
        item.kind == Kind.ALLERGY && index == 0 && value == ANY_KNOWN -> R.string.any_known
        item.kind == Kind.ALLERGY && index == 1 && value == "present" -> R.string.allergic
        item.kind == Kind.ALLERGY && index == 1 && value == "none" -> R.string.not_allergic
        item.kind == Kind.OBSERVATION && value == "Blood pressure" -> R.string.blood_pressure
        item.kind == Kind.OBSERVATION && value == "Temperature" -> R.string.temperature
        item.kind == Kind.OBSERVATION && value == "Pulse" -> R.string.pulse
        else -> null
    }
    if (word == null) value else context.getString(word)
}.let { values -> values + listOfNotNull(statusTitle(item.status)?.let(context::getString)) }
    .filter { it.isNotBlank() }.joinToString(" · ")

fun statusTitle(status: String): Int? = when (status) {
    "taking" -> R.string.taking
    "given" -> R.string.given
    "stopped" -> R.string.stopped
    else -> null
}

@Composable
fun summary(item: Item): String = describe(LocalContext.current, item)

/** What was noted about recording at a visit. */
fun consentNotes(visit: SavedVisit): List<Int> = listOfNotNull(
    R.string.agreed_noted.takeIf { visit.recordingAgreed },
    R.string.declined_noted.takeIf { visit.declined },
    R.string.alone_noted.takeIf { visit.alone },
).ifEmpty { listOf(R.string.no_agreement) }

/** Name, birth date and what is recorded, to check it is the right person. */
@Composable
fun PatientFacts(record: PatientRecord) {
    val patient = record.patient
    val none = stringResource(R.string.none_recorded)
    val unknown = stringResource(R.string.birth_unknown)
    Text(patient.name, style = MaterialTheme.typography.titleMedium)
    Text("${patient.birthDate.ifBlank { unknown }} · #${patient.id}", style = MaterialTheme.typography.bodySmall)
    if (patient.identifier.isNotBlank()) {
        Text(stringResource(R.string.unverified, patient.identifier), style = MaterialTheme.typography.bodySmall)
    }
    Conflicts(record)
    val allergies = record.allergies.map { summary(it) }.joinToString("; ").ifEmpty { none }
    Text(stringResource(R.string.allergies_line, allergies))
    val medications = record.medications.map { summary(it) }.joinToString("; ").ifEmpty { none }
    Text(stringResource(R.string.medication_line, medications))
}

/** A day counted since 1 January 1970, written the local way. */
fun dayText(day: Long): String = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

@Composable
fun Conflicts(record: PatientRecord) {
    val substances = Checks.conflictingAllergies(record.allergies)
    if (substances.isNotEmpty()) {
        Text(stringResource(R.string.conflict, substances.joinToString()), color = MaterialTheme.colorScheme.error)
    }
}
