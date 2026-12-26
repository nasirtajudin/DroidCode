package com.droidc.agent

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Chooses the live backend for the chat surface.
 *
 * Phase 5: [attach] watches the supervisor's engine health. When the probe
 * reports the loopback engine online, an [OpenCodeServerBackend] is swapped
 * in; when it drops, the shared [MockAgentBackend] takes over again so the
 * chat surface never blocks on a missing engine. Both backends speak
 * [AgentEvent], so the UI cannot tell the difference.
 */
object AgentBackends {

    private val mock = MockAgentBackend()

    private val _current = MutableStateFlow<AgentBackend>(mock)
    val current: StateFlow<AgentBackend> = _current.asStateFlow()

    /**
     * React to engine health forever. Idempotent: re-attaching only adds
     * another watcher and the swap logic checks the current backend type.
     */
    fun attach(health: StateFlow<SupervisorHealth>, scope: CoroutineScope) {
        scope.launch {
            health.collect { h ->
                val active = _current.value
                if (h.online && active !is OpenCodeServerBackend) {
                    _current.value = OpenCodeServerBackend(port = h.port)
                } else if (!h.online && active is OpenCodeServerBackend) {
                    active.stop()
                    _current.value = mock
                }
            }
        }
    }
}
