package com.droidc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.droidc.agent.EngineSupervisorService
import com.droidc.core.design.DroidCodeTheme
import com.droidc.data.SessionStore
import com.droidc.data.SettingsStore
import com.droidc.project.ProjectStore
import com.droidc.ui.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Phase 5: foreground supervisor owns the engine process ground —
        // wake lock, notification, loopback health probe.
        EngineSupervisorService.start(applicationContext)
        setContent {
            val appVm: AppViewModel = viewModel {
                AppViewModel(
                    settings = SettingsStore(applicationContext),
                    projects = ProjectStore(applicationContext),
                    sessions = SessionStore(applicationContext),
                )
            }
            val theme by appVm.theme.collectAsState()
            DroidCodeTheme(theme) {
                DroidCodeApp(appVm)
            }
        }
    }
}
