package com.droidc.ui.terminal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.terminal.ShellSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** One executed command: header line, streamed output, exit code. */
data class TermBlock(
    val id: Int,
    val command: String,
    val lines: List<String> = emptyList(),
    val exit: Int? = null,
) {
    val running: Boolean get() = exit == null
}

data class TerminalUiState(
    val blocks: List<TermBlock> = emptyList(),
    val cwd: String = "~",
    val running: Boolean = false,
)

/**
 * Real shell behind the terminal surface (Phase 5): commands execute in the
 * app-scoped workspace via [ShellSession]; output streams into blocks that
 * render with the existing visual language. The scripted "server" demo
 * session from MockContent remains next to it until its own phase lands.
 */
class TerminalViewModel(
    workspace: File,
    usrBin: File,
) : ViewModel() {

    private val session = ShellSession(home = workspace, usrBin = usrBin)
    private var nextId = 1

    private val _state = MutableStateFlow(TerminalUiState(cwd = prettyPath(session.cwd, session.home)))
    val state: StateFlow<TerminalUiState> = _state.asStateFlow()

    fun run(command: String) {
        if (command.isBlank()) return
        val blockId = nextId++
        _state.update {
            it.copy(
                blocks = (it.blocks + TermBlock(blockId, command.trim())).takeLast(MAX_BLOCKS),
                running = true,
            )
        }
        session.run(
            command,
            onLine = { line ->
                _state.update { s ->
                    s.copy(blocks = s.blocks.map { if (it.id == blockId) it.copy(lines = it.lines + line) else it })
                }
            },
            onExit = { code ->
                _state.update { s ->
                    s.copy(
                        blocks = s.blocks.map { if (it.id == blockId) it.copy(exit = code) else it },
                        running = false,
                        cwd = prettyPath(session.cwd, session.home),
                    )
                }
            },
        )
    }

    /** New session: abort anything running and start fresh at the project home. */
    fun newSession() {
        session.reset()
        nextId = 1
        _state.value = TerminalUiState(cwd = prettyPath(session.cwd, session.home))
    }

    fun abort() = session.abort()

    private fun prettyPath(dir: File, home: File): String =
        if (dir == home) "~" else "~/" + dir.relativeToOrNull(home)?.path.orEmpty().replace(File.separatorChar, '/')
}

private const val MAX_BLOCKS = 100
