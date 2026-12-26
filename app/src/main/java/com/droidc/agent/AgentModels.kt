package com.droidc.agent

import com.droidc.data.ApprovalKind
import com.droidc.data.ChatPhase
import com.droidc.data.DiffLine

/**
 * Protocol types shared by every agent backend and the chat UI.
 * The UI is a thin client over these events — the opencode-android pattern:
 * all sequencing (streaming, tool traces, approval gating) lives behind the
 * [AgentBackend] seam, never in the ViewModel.
 */

/** One conversation unit on the backend. */
data class AgentSession(
    val id: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Where the backend lives. */
enum class EngineMode { MOCK, SERVER }

/** How far the handshake with the backend got. */
enum class EngineState { OFFLINE, PROBING, PAIRING, READY, ERROR }

data class EngineConnection(
    val mode: EngineMode,
    val state: EngineState,
    val endpoint: String? = null,
    val detail: String? = null,
)

/** One user prompt with optional file context (e.g. "@src/routes/tasks.py"). */
data class AgentRequest(
    val prompt: String,
    val context: String? = null,
)

/** One approval verdict routed back to the backend. */
data class AgentDecision(
    val requestId: String?,
    val approved: Boolean,
)

/** Events streamed from any backend; consumers render, never orchestrate. */
sealed interface AgentEvent {
    /** Engine phase change — drives the composer state and running counter. */
    data class Phase(val phase: ChatPhase) : AgentEvent

    /** Streaming token batch for the assistant text currently being written. */
    data class Delta(val text: String) : AgentEvent

    /** A complete assistant text block, committed as a message segment. */
    data class Text(val text: String) : AgentEvent

    /** One tool call, rendered as a tool-trace card. */
    data class ToolTrace(
        val tool: String,
        val title: String,
        val digest: String,
        val status: String,
        val time: String,
        val log: String? = null,
        val badge: String? = null,
    ) : AgentEvent

    /** An approval gate — Tier-2 patch, Tier-3 push, or future kinds. */
    data class ApprovalRequest(
        val id: String,
        val kind: ApprovalKind,
        val diff: List<DiffLine> = emptyList(),
        val command: String? = null,
        val note: String? = null,
    ) : AgentEvent

    /** Denylist block — rendered as the red blocked-command card. */
    data class Blocked(val command: String, val reason: String) : AgentEvent

    /** Usage footnote with the checkpoint the run created. */
    data class Usage(val usage: String, val checkpoint: String) : AgentEvent

    /** The backend acknowledged a rejection and stopped the run. */
    data class Rejected(val kind: ApprovalKind) : AgentEvent

    /** Transport or engine failure; the run ends without a Done side effect. */
    data class Failed(val message: String) : AgentEvent

    /** Terminal event of a run. */
    data object Done : AgentEvent
}
