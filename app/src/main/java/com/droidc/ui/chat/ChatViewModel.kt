@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.droidc.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidc.agent.AgentBackend
import com.droidc.agent.AgentBackends
import com.droidc.agent.AgentDecision
import com.droidc.agent.AgentEvent
import com.droidc.agent.AgentRequest
import com.droidc.data.ApprovalKind
import com.droidc.data.ApprovalState
import com.droidc.data.ChatPhase
import com.droidc.data.DcSession
import com.droidc.data.Role
import com.droidc.data.ScriptStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
 * Thin client over [AgentBackend] — the opencode-android pattern. All
 * sequencing (streaming, tool traces, approval gating) arrives as
 * [AgentEvent]s; this class only renders events into [ChatUiState], so the
 * surface is identical whether the mock or the real opencode server answers.
 *
 * Phase 5: the backend follows [AgentBackends.current], so a live engine is
 * adopted (and released) automatically as the supervisor reports health. A
 * swap mid-run drops the old event subscription — fine, because swaps only
 * happen while the engine transitions, before any run is in flight.
 *
 * When a run completes, the conversation is persisted as a session row via
 * [onSessionComplete] with the engine-reported usage when present.
 */
class ChatViewModel(
    private val backendFlow: StateFlow<AgentBackend> = AgentBackends.current,
    private val onSessionComplete: (suspend (DcSession) -> Unit)? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var backend: AgentBackend = backendFlow.value
    private var nextId = 1
    private var assistantId: Int? = null
    private var pendingApprovalId: String? = null
    private var sessionPersisted = false
    private var lastUsage: Pair<String, String>? = null // usage summary to cost

    init {
        viewModelScope.launch {
            backendFlow.collect { next ->
                backend = next
                next.start()
            }
        }
        viewModelScope.launch {
            backendFlow.flatMapLatest { it.events }.collect { event -> onEvent(event) }
        }
    }

    fun newChat() {
        pendingApprovalId = null
        assistantId = null
        nextId = 1
        sessionPersisted = false
        _state.value = ChatUiState()
    }

    fun send(text: String, context: String?) {
        val phase = _state.value.phase
        if (phase == ChatPhase.THINKING || phase == ChatPhase.RUNNING || phase == ChatPhase.AWAITING_APPROVAL) return
        if (text.isBlank()) return
        sessionPersisted = false
        _state.update {
            it.copy(
                messages = it.messages + ChatMessageView(nextId++, Role.USER, text = text),
                phase = ChatPhase.THINKING,
            )
        }
        viewModelScope.launch { backend.send(AgentRequest(prompt = text, context = context)) }
    }

    fun decide(decision: ApprovalState) {
        viewModelScope.launch {
            backend.decide(AgentDecision(requestId = pendingApprovalId, approved = decision == ApprovalState.APPROVED))
        }
    }

    fun stop() {
        _state.update { it.copy(streamText = "") }
        viewModelScope.launch { backend.cancel() }
    }

    private fun onEvent(event: AgentEvent) {
        when (event) {
            is AgentEvent.Phase -> _state.update {
                it.copy(
                    phase = event.phase,
                    running = when (event.phase) {
                        ChatPhase.RUNNING -> 1
                        ChatPhase.AWAITING_APPROVAL, ChatPhase.DONE, ChatPhase.IDLE -> 0
                        else -> it.running
                    },
                )
            }

            is AgentEvent.Delta -> _state.update { it.copy(streamText = event.text) }

            is AgentEvent.Text -> {
                appendSegment { add(TextSeg(event.text)) }
                _state.update { it.copy(streamText = "") }
            }

            is AgentEvent.ToolTrace -> appendSegment {
                add(
                    TraceSeg(
                        ScriptStep.Trace(
                            tool = event.tool,
                            title = event.title,
                            digest = event.digest,
                            status = event.status,
                            time = event.time,
                            log = event.log,
                            badge = event.badge,
                        ),
                    ),
                )
            }

            is AgentEvent.ApprovalRequest -> {
                pendingApprovalId = event.id
                appendSegment { add(ApprovalSeg(event.id, event.kind, ApprovalState.PENDING)) }
            }

            is AgentEvent.Blocked -> appendSegment { add(BlockedSeg(event.command, event.reason)) }

            is AgentEvent.Usage -> {
                lastUsage = parseUsage(event.usage)
                appendSegment { add(FootnoteSeg(event.usage, event.checkpoint)) }
            }

            is AgentEvent.Rejected -> appendSegment { add(TextSeg(rejectNote(event.kind))) }

            is AgentEvent.Failed -> {
                appendSegment { add(TextSeg("Engine error — ${event.message}")) }
                _state.update { it.copy(phase = ChatPhase.DONE, running = 0) }
            }

            AgentEvent.Done -> {
                _state.update {
                    it.copy(phase = ChatPhase.DONE, running = 0, streamText = "")
                }
                persistSession()
            }
        }
    }

    /** Engine usage arrives as "1.2k in · 0.8k out · $0.004" from either backend. */
    private fun parseUsage(raw: String): Pair<String, String>? {
        val parts = raw.split("·").map { it.trim() }
        if (parts.size < 3) return null
        return "${parts[0]} / ${parts[1]}" to parts[2]
    }

    /** Real history: persist one row per completed run (Phase 4). */
    private fun persistSession() {
        if (sessionPersisted || onSessionComplete == null) return
        val firstUser = _state.value.messages.firstOrNull { it.role == Role.USER }?.text ?: return
        sessionPersisted = true
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val title = firstUser.replace('\n', ' ').trim().take(48)
        val session = DcSession(
            title = title,
            date = "Today · $time",
            model = "claude-sonnet", // engine-reported model name lands with the real engine
            usage = lastUsage?.first ?: "0 in / 0 out",
            cost = lastUsage?.second ?: "$0.000",
        )
        viewModelScope.launch { onSessionComplete.invoke(session) }
    }

    /** Append a segment to the current assistant message, creating it lazily. */
    private fun appendSegment(build: (MutableList<Segment>) -> Unit) {
        ensureAssistant()
        _state.update { s ->
            val idx = s.messages.indexOfLast { it.id == assistantId }
            if (idx < 0) return@update s
            val target = s.messages[idx]
            val segments = target.segments.toMutableList().also(build)
            s.copy(
                messages = s.messages.subList(0, idx) +
                    target.copy(segments = segments) +
                    s.messages.subList(idx + 1, s.messages.size),
            )
        }
    }

    private fun ensureAssistant() {
        if (assistantId == null) {
            val message = ChatMessageView(nextId++, Role.ASSISTANT)
            assistantId = message.id
            _state.update { it.copy(messages = it.messages + message) }
        }
    }

    private fun rejectNote(kind: ApprovalKind): String = when (kind) {
        ApprovalKind.PATCH -> "Stopped — the patch was rejected. Nothing changed on disk."
        ApprovalKind.PUSH -> "Push skipped. The commit stays local on main."
    }
}
