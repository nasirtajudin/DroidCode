package com.droidc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.droidc.core.design.DroidCodeTheme
import com.droidc.data.SettingsStore
import com.droidc.ui.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appVm: AppViewModel = viewModel { AppViewModel(SettingsStore(applicationContext)) }
            val theme by appVm.theme.collectAsState()
            DroidCodeTheme(theme) {
                DroidCodeApp(appVm)
            }
        }
    }
}
