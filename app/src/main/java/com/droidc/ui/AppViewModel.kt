package com.droidc.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.core.design.ThemeMode
import com.droidc.data.SettingsStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App-level state: theme mode + onboarding completion. */
class AppViewModel(private val store: SettingsStore) : ViewModel() {

    val theme: StateFlow<ThemeMode> = store.theme
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val onboarded: StateFlow<Boolean> = store.onboarded
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val project: StateFlow<String> = store.project
        .stateIn(viewModelScope, SharingStarted.Eagerly, "task-api")

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { store.setTheme(mode) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { store.setOnboarded() }
    }
}
