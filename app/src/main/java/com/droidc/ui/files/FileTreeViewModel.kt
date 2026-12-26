package com.droidc.ui.files

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.project.FileNode
import com.droidc.project.FileTree
import com.droidc.project.ProjectStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FileTreeUiState(
    val project: String = "",
    val roots: List<FileNode> = emptyList(),
    val expanded: Set<String> = emptySet(),
    val fileCount: Int = 0,
)

/**
 * Drives the Files browser (Phase 6): rebuilds the tree when the active
 * project changes, expands/collapses directories on tap. Files are opened
 * through a callback into the editor's [com.droidc.ui.editor.EditorViewModel].
 */
class FileTreeViewModel(private val store: ProjectStore) : ViewModel() {

    private val _state = MutableStateFlow(FileTreeUiState())
    val state: StateFlow<FileTreeUiState> = _state.asStateFlow()

    fun setProject(name: String) {
        if (name.isBlank() || name == _state.value.project) return
        viewModelScope.launch(Dispatchers.IO) {
            val dir = store.resolve(name)
            if (!dir.isDirectory) return@launch
            val roots = FileTree.build(dir)
            _state.value = FileTreeUiState(
                project = name,
                roots = roots,
                expanded = roots.filter { it.isDir }.map { it.path }.toSet(),
                fileCount = FileTree.countFiles(roots),
            )
        }
    }

    /** Refresh from disk after editor saves / project mutations. */
    fun refresh() {
        val name = _state.value.project
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val dir = store.resolve(name)
            val roots = FileTree.build(dir)
            _state.update { s ->
                s.copy(roots = roots, fileCount = FileTree.countFiles(roots))
            }
        }
    }

    fun toggle(path: String) {
        _state.update { s ->
            s.copy(expanded = if (path in s.expanded) s.expanded - path else s.expanded + path)
        }
    }
}
