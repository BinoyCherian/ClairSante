package org.clairsante.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme

class MainActivity : ComponentActivity() {
    private val visit: VisitViewModel by viewModels()
    private lateinit var dictation: Dictation

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dictation = Dictation(this) { visit.add(it) }
        setContent {
            MaterialTheme {
                when (visit.screen) {
                    Screen.PATIENTS -> PatientsScreen(visit)
                    Screen.PATIENT -> PatientScreen(visit)
                    Screen.NOTE -> VisitScreen(visit, dictation, ::hasMicrophone)
                    Screen.CONFIRM -> ConfirmScreen(visit)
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
