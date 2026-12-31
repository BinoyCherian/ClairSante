package org.clairsante.app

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

@Composable
fun ClairTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = Teal,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD5EFEA),
        onPrimaryContainer = Color(0xFF052E29),
        secondaryContainer = Color(0xFFD5EFEA),
        onSecondaryContainer = Color(0xFF052E29),
        background = Color(0xFFF4F7F6),
        surface = Color(0xFFF4F7F6),
        surfaceContainer = Color.White,
    ),
    content = content,
)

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
    color: Color = Color.White,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            title?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = Teal) }
            content()
        }
    }
}

fun summary(item: Item) = item.values.filter { it.isNotBlank() }.joinToString(" · ")

/** Name, birth date and what is recorded, to check it is the right person. */
@Composable
fun PatientFacts(record: PatientRecord) {
    val patient = record.patient
    Text(patient.name, style = MaterialTheme.typography.titleMedium)
    Text(
        listOf(patient.birthDate.ifBlank { "birth date not recorded" }, "#${patient.id}").joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
    )
    Text("Allergies: " + record.allergies.joinToString("; ", transform = ::summary).ifEmpty { "none recorded" })
    Text("Medication: " + record.medications.joinToString("; ", transform = ::summary).ifEmpty { "none recorded" })
}
