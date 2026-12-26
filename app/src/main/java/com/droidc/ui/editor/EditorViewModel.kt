package com.droidc.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.project.FileRepository
import com.droidc.project.ProjectStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class EditorUiState(
    val project: String = "",
    val tabs: List<String> = emptyList(),
    val active: Int = 0,
    val lines: List<String> = emptyList(),
    val dirtyPaths: Set<String> = emptySet(),
    val activeLine: Int = 0,
) {
    val activePath: String get() = tabs.getOrNull(active) ?: ""
    val isDirty: Boolean get() = activePath in dirtyPaths
}

/**
 * Real editor plumbing over [ProjectStore]: opens files from the active
 * workspace project, tracks dirty buffers, and writes back through
 * [FileRepository]. The editor screen's visual surface is unchanged — this
 * class is what makes its tabs, line numbers and save real (Phase 4), and
 * since Phase 6 it also opens arbitrary files from the Files browser.
 */
class EditorViewModel(private val store: ProjectStore) : ViewModel() {

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    /** Open buffers keyed by project-relative path. */
    private val buffers = LinkedHashMap<String, MutableList<String>>()
    private var root: File? = null

    /** Open the project's demo files when present, else its first real files. */
    fun openDefault(projectName: String) {
        if (projectName.isBlank() || projectName == _state.value.project) return
        viewModelScope.launch {
            val dir = store.resolve(projectName)
            root = dir
            val seeded = listOf("src/routes/tasks.py", "tests/test_tasks.py")
                .filter { File(dir, it).isFile() }
            val candidates = if (seeded.isNotEmpty()) {
                seeded
            } else {
                FileRepository.listTopFiles(dir, limit = 2).map { it.relativeTo(dir).path }
            }
            if (candidates.isEmpty()) return@launch
            buffers.clear()
            candidates.forEach { path -> buffers[path] = FileRepository.readLines(File(dir, path)).toMutableList() }
            _state.value = EditorUiState(project = projectName, tabs = candidates, active = 0, lines = buffers[candidates[0]] ?: mutableListOf(), activeLine = 0)
        }
    }

    /**
     * Open one file from the Files browser (Phase 6). Switching project
     * resets the buffers; reopening an open path just activates its tab.
     */
    fun openFile(projectName: String, path: String) {
        if (projectName.isBlank() || path.isBlank()) return
        viewModelScope.launch {
            val dir = store.resolve(projectName)
            if (dir != root) {
                root = dir
                buffers.clear()
                _state.value = EditorUiState(project = projectName)
            }
            val existing = _state.value.tabs.indexOf(path)
            if (existing >= 0) {
                _state.update { s ->
                    s.copy(active = existing, lines = buffers[path] ?: mutableListOf(), activeLine = 0)
                }
                return@launch
            }
            val file = File(dir, path)
            if (!file.isFile) return@launch
            buffers[path] = FileRepository.readLines(file).toMutableList()
            val tabs = _state.value.tabs + path
            _state.update { s ->
                s.copy(
                    tabs = tabs,
                    active = tabs.lastIndex,
                    lines = buffers[path] ?: mutableListOf(),
                    activeLine = 0,
                )
            }
        }
    }

    fun selectTab(index: Int) {
        _state.update { s ->
            val path = s.tabs.getOrNull(index) ?: return@update s
            s.copy(active = index, lines = buffers[path] ?: mutableListOf(), activeLine = 0)
        }
    }

    fun setActiveLine(index: Int) {
        _state.update { s -> s.copy(activeLine = index.coerceIn(0, (s.lines.size - 1).coerceAtLeast(0))) }
    }

    /** One-line edit; marks the buffer dirty until saved. */
    fun updateLine(index: Int, text: String) {
        val path = _state.value.activePath
        val buffer = buffers[path] ?: return
        if (index !in buffer.indices) return
        buffer[index] = text
        _state.update { s ->
            s.copy(
                lines = buffer.toList(),
                dirtyPaths = s.dirtyPaths + path,
            )
        }
    }

    /** Write the active buffer back to disk through [FileRepository]. */
    fun save() {
        val path = _state.value.activePath
        val buffer = buffers[path] ?: return
        val dir = root ?: return
        viewModelScope.launch {
            val written = FileRepository.writeLines(File(dir, path), buffer)
            if (written) {
                _state.update { s -> s.copy(dirtyPaths = s.dirtyPaths - path) }
            }
        }
    }
}
