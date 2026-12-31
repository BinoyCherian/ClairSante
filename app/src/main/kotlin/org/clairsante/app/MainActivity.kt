package org.clairsante.app

import androidx.compose.ui.res.stringResource
import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    private val visit: VisitViewModel by viewModels()
    private lateinit var dictation: Dictation

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguage.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dictation = Dictation(this) { visit.add(it) }
        setContent {
            ClairTheme {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            val onVisit = visit.screen == Screen.RECORD || visit.screen == Screen.REVIEW
                            val onPatients = visit.screen == Screen.PATIENTS || visit.screen == Screen.PATIENT
                            NavigationBarItem(
                                selected = onVisit,
                                onClick = { if (!onVisit) visit.show(Screen.RECORD) },
                                icon = { Text("●", color = RecordRed) },
                                label = { Text(stringResource(R.string.tab_visit)) },
                            )
                            NavigationBarItem(
                                selected = onPatients,
                                onClick = { dictation.release(); visit.show(Screen.PATIENTS) },
                                icon = { Text("☰") },
                                label = { Text(stringResource(R.string.tab_patients)) },
                            )
                            NavigationBarItem(
                                selected = visit.screen == Screen.SETTINGS,
                                onClick = { dictation.release(); visit.show(Screen.SETTINGS) },
                                icon = { Text("⚙") },
                                label = { Text(stringResource(R.string.tab_settings)) },
                            )
                        }
                    },
                ) { padding ->
                    Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding()) {
                        when (visit.screen) {
                            Screen.RECORD -> RecordScreen(visit, dictation, ::hasMicrophone)
                            Screen.REVIEW -> ReviewScreen(visit)
                            Screen.PATIENTS -> PatientsScreen(visit)
                            Screen.PATIENT -> PatientScreen(visit)
                            Screen.SETTINGS -> SettingsScreen(visit)
                        }
                    }
                }
            }
        }
    }

    // No recording in the background.
    override fun onStop() {
        dictation.release()
        super.onStop()
    }

    private fun hasMicrophone() =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
}
