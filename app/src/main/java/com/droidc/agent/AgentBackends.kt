package com.droidc.agent

/**
 * Chooses the backend for the chat surface.
 *
 * Phase 3 always starts on the mock so the demo never blocks on a missing
 * engine; when the supervisor reports a live opencode server (Phase 5 ships
 * the Bionic binary) the caller swaps via [swap] and the chat surface keeps
 * behaving identically because both backends speak [AgentEvent].
 */
object AgentBackends {

    @Volatile
    private var backend: AgentBackend = MockAgentBackend()

    val current: AgentBackend
        get() = backend

    fun swap(next: AgentBackend) {
        backend = next
    }
}
