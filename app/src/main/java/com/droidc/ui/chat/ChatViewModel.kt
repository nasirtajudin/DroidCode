package com.droidc.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.data.ApprovalKind
import com.droidc.data.ApprovalState
import com.droidc.data.ChatPhase
import com.droidc.data.ChatScript
import com.droidc.data.Role
import com.droidc.data.ScriptStep
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Segment
data class TextSeg(val text: String) : Segment
data class TraceSeg(val step: ScriptStep.Trace) : Segment
data class ApprovalSeg(val id: String, val kind: ApprovalKind, val state: ApprovalState) : Segment
data class BlockedSeg(val command: String, val reason: String) : Segment
data class FootnoteSeg(val usage: String, val checkpoint: String) : Segment

data class ChatMessageView(val id: Int, val role: Role, val segments: List<Segment> = emptyList(), val text: String = "")

data class ChatUiState(
    val phase: ChatPhase = ChatPhase.IDLE,
    val messages: List<ChatMessageView> = emptyList(),
    val streamText: String = "",
    val running: Int = 0,
)

/**
 * Drives the scripted conversation from [ChatScript]: streams assistant text,
 * emits tool-trace cards, gates at approvals, honours denylist blocks.
 * Phase 3 swaps the engine for the real backend behind the same surface.
 */
class ChatViewModel : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private val approvals = Channel<ApprovalState>(Channel.CONFLATED)
    private var scriptJob: Job? = null
    private var nextId = 1

    fun newChat() {
        scriptJob?.cancel()
        nextId = 1
        _state.value = ChatUiState()
    }

    fun send(text: String, context: String?) {
        val phase = _state.value.phase
        if (phase == ChatPhase.THINKING || phase == ChatPhase.RUNNING || phase == ChatPhase.AWAITING_APPROVAL) return
        if (text.isBlank()) return
        _state.update {
            it.copy(
                messages = it.messages + ChatMessageView(nextId++, Role.USER, text = text),
                phase = ChatPhase.THINKING,
            )
        }
        scriptJob = viewModelScope.launch { runScript() }
    }

    fun decide(decision: ApprovalState) {
        approvals.trySend(decision)
    }

    fun stop() {
        scriptJob?.cancel()
        _state.update { it.copy(phase = ChatPhase.DONE, running = 0, streamText = "") }
    }

    private suspend fun runScript() {
        delay(650) // brief "thinking" beat
        _state.update { it.copy(phase = ChatPhase.RUNNING, running = 1) }
        val assistant = ChatMessageView(nextId++, Role.ASSISTANT)
        _state.update { it.copy(messages = it.messages + assistant) }
        val segments = mutableListOf<Segment>()

        suspend fun commit() {
            _state.update {
                it.copy(messages = it.messages.dropLast(1) + assistant.copy(segments = segments.toList()))
            }
        }

        loop@ for (step in ChatScript.steps) {
            when (step) {
                is ScriptStep.Say -> {
                    streamText(step.text) { t -> _state.update { s -> s.copy(streamText = t) } }
                    segments += TextSeg(step.text)
                    _state.update { it.copy(streamText = "") }
                    commit()
                }
                is ScriptStep.Trace -> {
                    _state.update { it.copy(running = 1) }
                    delay(700)
                    segments += TraceSeg(step)
                    commit()
                }
                is ScriptStep.Approval -> {
                    segments += ApprovalSeg(step.id, step.kind, ApprovalState.PENDING)
                    _state.update { it.copy(phase = ChatPhase.AWAITING_APPROVAL, running = 0) }
                    commit()
                    val decision = approvals.receive()
                    segments[segments.lastIndex] = ApprovalSeg(step.id, step.kind, decision)
                    _state.update { it.copy(phase = ChatPhase.RUNNING, running = 1) }
                    commit()
                    delay(350)
                    if (decision == ApprovalState.REJECTED) {
                        segments += TextSeg(rejectNote(step.kind))
                        commit()
                        break@loop
                    }
                }
                is ScriptStep.Blocked -> {
                    _state.update { it.copy(running = 0) }
                    delay(500)
                    segments += BlockedSeg(step.command, step.reason)
                    commit()
                }
                is ScriptStep.Footnote -> {
                    delay(400)
                    segments += FootnoteSeg(step.usage, step.checkpoint)
                    commit()
                }
            }
        }
        _state.update { it.copy(phase = ChatPhase.DONE, running = 0) }
    }

    private fun rejectNote(kind: ApprovalKind): String = when (kind) {
        ApprovalKind.PATCH -> "Stopped — the patch was rejected. Nothing changed on disk."
        ApprovalKind.PUSH -> "Push skipped. The commit stays local on main."
    }

    private suspend fun streamText(full: String, onChunk: (String) -> Unit) {
        var i = 0
        while (i < full.length) {
            i = (i + 2).coerceAtMost(full.length)
            onChunk(full.take(i))
            delay(14)
        }
    }
}
