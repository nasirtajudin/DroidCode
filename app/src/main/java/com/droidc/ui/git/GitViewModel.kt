package com.droidc.ui.git

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.git.GitRepository
import com.droidc.project.ProjectStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GitUiState(
    val project: String = "",
    val loading: Boolean = false,
    val snapshot: GitRepository.Snapshot? = null,
)

/**
 * Git panel state (Phase 8 a): a read view over [GitRepository]'s real
 * objects — status is working tree vs HEAD, log walks real parent commits,
 * branches are real refs. [commitAll] stages nothing (no index yet); it
 * trees the whole working tree, which is the honest Phase-8-a workflow.
 */
class GitViewModel(private val store: ProjectStore) : ViewModel() {

    private val _state = MutableStateFlow(GitUiState())
    val state: StateFlow<GitUiState> = _state.asStateFlow()

    fun load(projectName: String, force: Boolean = false) {
        if (projectName.isBlank()) return
        if (!force && projectName == _state.value.project && _state.value.snapshot != null) return
        _state.value = GitUiState(project = projectName, loading = true)
        viewModelScope.launch(Dispatchers.IO) {
            val dir = store.resolve(projectName)
            val repo = GitRepository(dir)
            val snapshot = if (repo.isRepo()) repo.snapshot() else GitRepository.Snapshot(isRepo = false)
            _state.value = GitUiState(project = projectName, loading = false, snapshot = snapshot)
        }
    }

    /** Commit every working change (Phase-8-a semantics: whole tree, no index). */
    fun commit(message: String, onDone: (Boolean) -> Unit) {
        val project = _state.value.project
        if (project.isBlank() || message.isBlank()) {
            onDone(false)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val repo = GitRepository(store.resolve(project))
            val ok = if (repo.isRepo()) repo.commitAll(message) else repo.initAndCommit(message)
            val snapshot = repo.snapshot()
            _state.value = GitUiState(project = project, loading = false, snapshot = snapshot)
            onDone(ok)
        }
    }
}
