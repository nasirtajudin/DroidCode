package com.droidc.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.agent.AgentBackends
import com.droidc.agent.EngineRuntime
import com.droidc.core.design.ThemeMode
import com.droidc.data.DcSession
import com.droidc.data.SessionStore
import com.droidc.data.SettingsStore
import com.droidc.project.DcProject
import com.droidc.project.ProjectStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * App-level state: theme, onboarding, active project — plus the real
 * workspace project list and persisted chat sessions (Phase 4).
 */
class AppViewModel(
    private val settings: SettingsStore,
    private val projects: ProjectStore,
    private val sessions: SessionStore,
) : ViewModel() {

    val theme: StateFlow<ThemeMode> = settings.theme
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val onboarded: StateFlow<Boolean> = settings.onboarded
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val project: StateFlow<String> = settings.project
        .stateIn(viewModelScope, SharingStarted.Eagerly, "task-api")

    val projectList: StateFlow<List<DcProject>> = projects.projects
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sessionList: StateFlow<List<DcSession>> = sessions.sessions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // Phase 5: the chat surface follows the live engine — swap to the
        // opencode server backend when the supervisor reports it online.
        AgentBackends.attach(EngineRuntime.health, viewModelScope)
        viewModelScope.launch {
            projects.ensureSeeded()
            sessions.ensureSeeded()
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settings.setTheme(mode) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { settings.setOnboarded() }
    }

    /** Called by the chat stack when a run completes, to persist history. */
    fun addSession(session: DcSession) {
        viewModelScope.launch { sessions.add(session) }
    }
}
