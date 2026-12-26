package com.droidc.agent

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The single seam between the chat UI and whatever runs the agent.
 *
 * Adopted from Yhoanes/opencode-android: the coding agent runs as a local
 * on-device server and the app is a thin client over its event stream. Every
 * engine — the Phase 3 mock and the Phase 5 Bionic `opencode serve` process —
 * speaks through this interface, so the chat surface never changes when the
 * real engine lands.
 */
interface AgentBackend {

    /** Connection state of the engine behind this backend. */
    val connection: StateFlow<EngineConnection>

    /** Event stream for the active run; consumers render, never orchestrate. */
    val events: SharedFlow<AgentEvent>

    /** Probe / pair with the engine. Safe to call again after [stop]. */
    suspend fun start()

    /** Send one user prompt; results arrive on [events]. */
    suspend fun send(request: AgentRequest)

    /** Answer the pending gate emitted as [AgentEvent.ApprovalRequest]. */
    suspend fun decide(decision: AgentDecision)

    /** Abort the current run; the backend emits [AgentEvent.Done]. */
    suspend fun cancel()

    /** Release transport resources. */
    suspend fun stop()
}
