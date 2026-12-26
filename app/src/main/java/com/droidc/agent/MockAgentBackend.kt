package com.droidc.agent

import com.droidc.data.ChatPhase
import com.droidc.data.ChatScript
import com.droidc.data.ScriptStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The scripted "paginate GET /tasks" story behind the agent seam — the exact
 * Phase 2 demo, now delivered as [AgentEvent]s instead of living in the
 * ViewModel. No engine binary needed; this is the default backend until the
 * Phase 5 Bionic runtime ships.
 *
 * Timing (thinking beat, trace delays, streaming cadence) mirrors Phase 2 so
 * the approved look and feel is untouched by the refactor.
 */
class MockAgentBackend : AgentBackend {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _connection = MutableStateFlow(
        EngineConnection(EngineMode.MOCK, EngineState.READY, endpoint = "in-process"),
    )
    override val connection: StateFlow<EngineConnection> = _connection.asStateFlow()

    private val _events = MutableSharedFlow<AgentEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<AgentEvent> = _events.asSharedFlow()

    private val decisions = Channel<AgentDecision>(Channel.CONFLATED)
    private var runJob: Job? = null

    override suspend fun start() {
        // In-process mock — nothing to pair. State stays READY.
    }

    override suspend fun send(request: AgentRequest) {
        if (runJob?.isActive == true) return
        _events.emit(AgentEvent.Phase(ChatPhase.THINKING))
        runJob = scope.launch { runScript() }
    }

    override suspend fun decide(decision: AgentDecision) {
        decisions.trySend(decision)
    }

    override suspend fun cancel() {
        runJob?.cancel()
        _events.emit(AgentEvent.Phase(ChatPhase.DONE))
        _events.emit(AgentEvent.Done)
    }

    override suspend fun stop() {
        runJob?.cancel()
        // The mock holds no transport to release; the scope stays warm so a
        // swapped-back backend resumes instantly.
    }

    private suspend fun runScript() {
        delay(650) // brief "thinking" beat, as in Phase 2
        _events.emit(AgentEvent.Phase(ChatPhase.RUNNING))
        loop@ for (step in ChatScript.steps) {
            when (step) {
                is ScriptStep.Say -> streamText(step.text)

                is ScriptStep.Trace -> {
                    delay(700)
                    _events.emit(
                        AgentEvent.ToolTrace(
                            tool = step.tool,
                            title = step.title,
                            digest = step.digest,
                            status = step.status,
                            time = step.time,
                            log = step.log,
                            badge = step.badge,
                        ),
                    )
                }

                is ScriptStep.Approval -> {
                    _events.emit(AgentEvent.ApprovalRequest(step.id, step.kind))
                    _events.emit(AgentEvent.Phase(ChatPhase.AWAITING_APPROVAL))
                    val decision = decisions.receive()
                    _events.emit(AgentEvent.Phase(ChatPhase.RUNNING))
                    delay(350)
                    if (!decision.approved) {
                        _events.emit(AgentEvent.Rejected(step.kind))
                        break@loop
                    }
                }

                is ScriptStep.Blocked -> {
                    delay(500)
                    _events.emit(AgentEvent.Blocked(step.command, step.reason))
                }

                is ScriptStep.Footnote -> {
                    delay(400)
                    _events.emit(AgentEvent.Usage(step.usage, step.checkpoint))
                }
            }
        }
        _events.emit(AgentEvent.Phase(ChatPhase.DONE))
        _events.emit(AgentEvent.Done)
    }

    private suspend fun streamText(full: String) {
        var i = 0
        while (i < full.length) {
            i = (i + 2).coerceAtMost(full.length)
            _events.emit(AgentEvent.Delta(full.take(i)))
            delay(14)
        }
        _events.emit(AgentEvent.Text(full))
    }
}
