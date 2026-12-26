package com.droidc.agent

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Process-level engine health, shared app-wide. */
data class SupervisorHealth(
    val online: Boolean,
    val port: Int = EngineSupervisorService.ENGINE_PORT,
    val since: Long = 0,
)

/**
 * The supervisor service writes, the app reads. The Settings
 * "background health" section and the terminal/preview engine chips switch
 * from mock data to this live flow in Phase 5, when the Bionic engine ships.
 */
object EngineRuntime {

    private val _health = MutableStateFlow(SupervisorHealth(online = false))
    val health: StateFlow<SupervisorHealth> = _health.asStateFlow()

    fun report(online: Boolean, port: Int) {
        val prev = _health.value
        _health.value = SupervisorHealth(
            online = online,
            port = port,
            since = if (online != prev.online) System.currentTimeMillis() else prev.since,
        )
    }

    fun reportOffline() {
        _health.value = SupervisorHealth(online = false, port = _health.value.port, since = 0)
    }
}
