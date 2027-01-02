package org.clairsante.app

import androidx.compose.ui.res.stringResource
import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.RowScope
import androidx.activity.compose.BackHandler
import android.view.WindowManager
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
    private lateinit var dictation: SpeechEngine

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguage.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dictation = Dictation(this) { visit.addSpoken(it) }
        setContent {
            ClairTheme {
                // Screenshots and the recent-apps preview are blocked while the lock is on.
                LaunchedEffect(visit.lockEnabled) {
                    if (visit.lockEnabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                if (visit.locked) LockScreen(visit::unlock) else App()
            }
        }
    }

    @Composable
    private fun App() {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    val screen = visit.screen
                    Tab(screen == Screen.HOME, R.drawable.ic_today, R.string.tab_today, Screen.HOME)
                    Tab(screen == Screen.RECORD || screen == Screen.REVIEW, R.drawable.ic_mic, R.string.tab_visit, Screen.RECORD)
                    Tab(screen == Screen.PATIENTS || screen == Screen.PATIENT || screen == Screen.LETTER, R.drawable.ic_people, R.string.tab_patients, Screen.PATIENTS)
                    Tab(screen == Screen.SETTINGS || screen == Screen.EDITOR || screen == Screen.ACTIVITY, R.drawable.ic_settings, R.string.tab_settings, Screen.SETTINGS)
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding()) {
                when (visit.screen) {
                    Screen.HOME -> HomeScreen(visit)
                    Screen.RECORD -> RecordScreen(visit, dictation, ::hasMicrophone)
                    Screen.REVIEW -> ReviewScreen(visit)
                    Screen.PATIENTS -> PatientsScreen(visit)
                    Screen.PATIENT -> PatientScreen(visit)
                    Screen.SETTINGS -> SettingsScreen(visit)
                    Screen.EDITOR -> EditorScreen(visit)
                    Screen.LETTER -> LetterScreen(visit)
                    Screen.ACTIVITY -> ActivityScreen(visit)
                }
            }
        }
        if (visit.screen != Screen.HOME && visit.screen in listOf(Screen.RECORD, Screen.PATIENTS, Screen.SETTINGS)) {
            BackHandler { dictation.release(); visit.show(Screen.HOME) }
        }
    }

    @Composable
    private fun RowScope.Tab(selected: Boolean, icon: Int, label: Int, target: Screen) {
        NavigationBarItem(
            selected = selected,
            onClick = {
                if (!selected) {
                    if (target != Screen.RECORD) dictation.release()
                    visit.show(target)
                }
            },
            icon = { Icon(painterResource(icon), contentDescription = null) },
            label = { Text(stringResource(label)) },
        )
    }

    // No recording in the background.
    override fun onStart() {
        super.onStart()
        visit.returned()
    }

    override fun onStop() {
        if (!isChangingConfigurations) visit.left()
        dictation.release()
        super.onStop()
    }

    private fun hasMicrophone() =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
}
