package com.droidc.ui.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.preview.LoopbackServer
import com.droidc.project.ProjectStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class PreviewState { IDLE, RUNNING, FAILED }

data class PreviewUiState(
    val state: PreviewState = PreviewState.IDLE,
    val project: String = "",
    val port: Int = LoopbackServer.DEFAULT_PORT,
    val url: String = "http://127.0.0.1:${LoopbackServer.DEFAULT_PORT}",
    val console: List<String> = emptyList(),
)

/**
 * Real preview plumbing (Phase 7): starts the loopback server on the active
 * project's files and streams its log into the console block. The mock task
 * board stays as the idle-state visual until the Bionic dev servers arrive
 * (5 b); the WebView renders whatever the project actually contains.
 */
class PreviewViewModel(private val store: ProjectStore) : ViewModel() {

    private val _state = MutableStateFlow(PreviewUiState())
    val state: StateFlow<PreviewUiState> = _state.asStateFlow()

    private var server: LoopbackServer? = null

    fun onProjectChanged(name: String) {
        if (name == _state.value.project) return
        stop()
        _state.update { it.copy(project = name, console = emptyList()) }
    }

    fun serve(projectName: String) {
        if (projectName.isBlank()) return
        stop()
        viewModelScope.launch(Dispatchers.IO) {
            val dir = store.resolve(projectName)
            if (!dir.isDirectory) {
                _state.update { it.copy(state = PreviewState.FAILED, project = projectName) }
                return@launch
            }
            val hasIndex = File(dir, "index.html").isFile()
            append("$projectName · serving ${dir.absolutePath}")
            if (!hasIndex) append("no index.html at project root — the browser opens a directory listing")
            val s = LoopbackServer(
                port = LoopbackServer.DEFAULT_PORT,
                rootProvider = { dir },
                onLog = { line -> append(line) },
            )
            server = s
            s.start()
            _state.update {
                it.copy(
                    state = PreviewState.RUNNING,
                    project = projectName,
                    url = "http://127.0.0.1:${LoopbackServer.DEFAULT_PORT}",
                )
            }
        }
    }

    fun stop() {
        server?.stop()
        server = null
        if (_state.value.state != PreviewState.IDLE) {
            append("server stopped")
            _state.update { it.copy(state = PreviewState.IDLE) }
        }
    }

    fun clearConsole() {
        _state.update { it.copy(console = emptyList()) }
    }

    private fun append(line: String) {
        _state.update { s -> s.copy(console = (s.console + line).takeLast(MAX_LINES)) }
    }

    override fun onCleared() {
        server?.stop()
        server = null
        super.onCleared()
    }
}

private const val MAX_LINES = 150
