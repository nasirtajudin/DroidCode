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
import com.droidc.project.ProjectResult
import com.droidc.project.ProjectStore
import com.droidc.project.ProjectTemplate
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

    // ---- Phase 6: project wizard operations ----

    fun setActiveProject(name: String) {
        viewModelScope.launch { settings.setProject(name) }
    }

    fun createProject(name: String, template: ProjectTemplate, onResult: (ProjectResult) -> Unit) {
        viewModelScope.launch {
            val result = projects.create(name, template)
            if (result.ok) settings.setProject(name.trim())
            onResult(result)
        }
    }

    fun renameProject(old: String, new: String, onResult: (ProjectResult) -> Unit) {
        viewModelScope.launch {
            val result = projects.rename(old, new)
            if (result.ok && old == project.value) settings.setProject(new.trim())
            onResult(result)
        }
    }

    /** Deleting the active project switches to the first remaining one first. */
    fun deleteProject(name: String, onResult: (ProjectResult) -> Unit) {
        viewModelScope.launch {
            if (name == project.value) {
                val alternative = projectList.value.firstOrNull { it.name != name }?.name
                if (alternative == null) {
                    onResult(ProjectResult(false, "Last project — create another before deleting this one."))
                    return@launch
                }
                settings.setProject(alternative)
            }
            onResult(projects.delete(name))
        }
    }
}
