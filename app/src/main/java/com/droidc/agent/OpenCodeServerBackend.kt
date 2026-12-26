package com.droidc.agent

import android.util.Log
import com.droidc.data.ApprovalKind
import com.droidc.data.ChatPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Thin client for a local `opencode serve --service` engine — the method
 * adopted from Yhoanes/opencode-android: the coding agent runs as a
 * loopback-only HTTP server on device, and the app is just a client over
 * its SSE event stream.
 *
 * Transport: plain HttpURLConnection + org.json (bundled with Android), so
 * Phase 3 adds zero dependencies. Loopback-only is a blueprint security
 * invariant — any host other than 127.0.0.1 / localhost / ::1 is rejected
 * before a socket is opened.
 *
 * Wire format follows opencode's HTTP API: GET /app liveness, POST /session
 * to create a session, GET /event for the SSE stream, POST /session/{id}/message
 * to prompt, POST /session/{id}/permissions/{id} to answer approval gates,
 * POST /session/{id}/abort to cancel. Server events are parsed tolerantly —
 * unmapped types are logged, never crashed on — so the client survives engine
 * version drift until Phase 5 locks the exact engine build.
 */
class OpenCodeServerBackend(
    private val host: String = "127.0.0.1",
    private val port: Int = EngineSupervisorService.ENGINE_PORT,
    private val connectTimeoutMs: Int = 2500,
) : AgentBackend {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _connection = MutableStateFlow(
        EngineConnection(EngineMode.SERVER, EngineState.OFFLINE, endpoint = baseUrl()),
    )
    override val connection: StateFlow<EngineConnection> = _connection.asStateFlow()

    private val _events = MutableSharedFlow<AgentEvent>(extraBufferCapacity = 128)
    override val events: SharedFlow<AgentEvent> = _events.asSharedFlow()

    private val running = AtomicBoolean(false)
    private var sseJob: Job? = null
    @Volatile private var liveConn: HttpURLConnection? = null
    @Volatile private var sessionId: String? = null
    @Volatile private var pendingPermissionId: String? = null

    init {
        require(host == "127.0.0.1" || host == "localhost" || host == "::1") {
            "Agent server is loopback-only by design; refusing remote host $host"
        }
    }

    private fun baseUrl(): String = "http://$host:$port"

    override suspend fun start() {
        if (!running.compareAndSet(false, true)) return
        _connection.value = EngineConnection(EngineMode.SERVER, EngineState.PROBING, endpoint = baseUrl())

        val alive = withContext(Dispatchers.IO) { probe() }
        if (!alive) {
            running.set(false)
            _connection.value = EngineConnection(
                EngineMode.SERVER,
                EngineState.OFFLINE,
                endpoint = baseUrl(),
                detail = "No engine on ${baseUrl()} — supervisor keeps the mock in charge until the Phase 5 binary ships.",
            )
            return
        }

        _connection.value = EngineConnection(EngineMode.SERVER, EngineState.PAIRING, endpoint = baseUrl())
        sessionId = withContext(Dispatchers.IO) { createSession() }

        sseJob = scope.launch { sseLoop() }
        _connection.value = EngineConnection(EngineMode.SERVER, EngineState.READY, endpoint = baseUrl())
    }

    /** GET /app — liveness and identity of the opencode server. */
    private fun probe(): Boolean = try {
        val conn = open("/app", "GET")
        val ok = conn.responseCode in 200..299
        conn.disconnect()
        ok
    } catch (e: Exception) {
        false
    }

    /** POST /session — create a working session and take its id. */
    private fun createSession(): String? = try {
        val conn = open("/session", "POST")
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        conn.outputStream.use {
            it.write(JSONObject().put("title", "DroidCode").toString().toByteArray())
        }
        val body = if (conn.responseCode in 200..299) {
            conn.inputStream.bufferedReader().use { r -> r.readText() }
        } else {
            Log.w(TAG, "session create failed: HTTP " + conn.responseCode)
            null
        }
        body?.let { JSONObject(it).optString("id").takeIf { id -> id.isNotBlank() } }
    } catch (e: Exception) {
        Log.w(TAG, "session create error: " + e.message)
        null
    }

    /**
     * GET /event — the SSE stream. One `data:` JSON per frame; opencode frames
     * are single-line JSON. Runs until [stop] disconnects the live connection
     * or the stream drops.
     */
    private suspend fun sseLoop() {
        withContext(Dispatchers.IO) {
            try {
                val conn = open("/event", "GET")
                liveConn = conn
                val reader = BufferedReader(conn.inputStream.reader())
                val data = StringBuilder()
                while (isActive && running.get()) {
                    val line = reader.readLine() ?: break
                    when {
                        line.startsWith("data:") -> {
                            data.clear()
                            data.append(line.removePrefix("data:").trim())
                        }
                        line.isEmpty() && data.isNotEmpty() -> handleServerEvent(data.toString())
                    }
                }
                conn.disconnect()
                liveConn = null
            } catch (e: Exception) {
                liveConn = null
                if (running.get()) {
                    _connection.value = EngineConnection(
                        EngineMode.SERVER,
                        EngineState.ERROR,
                        endpoint = baseUrl(),
                        detail = e.message ?: "event stream dropped",
                    )
                }
            }
        }
    }

    /** Tolerant mapping of engine events into [AgentEvent]s. */
    private fun handleServerEvent(raw: String) {
        val json = try {
            JSONObject(raw)
        } catch (e: Exception) {
            return
        }
        val type = json.optString("type")
        val props = json.optJSONObject("properties") ?: json
        when (type) {
            "message.updated" -> {
                if (props.optString("role") == "assistant") {
                    _events.tryEmit(AgentEvent.Phase(ChatPhase.RUNNING))
                }
            }
            "message.part.updated" -> emitPart(props)
            "permission.updated" -> {
                val id = props.optString("id")
                if (id.isNotBlank()) {
                    pendingPermissionId = id
                    _events.tryEmit(
                        AgentEvent.ApprovalRequest(
                            id = id,
                            kind = approvalKind(props),
                        ),
                    )
                }
            }
            "permission.replied" -> {
                pendingPermissionId = null
                if (!props.optBoolean("approve", true)) {
                    _events.tryEmit(AgentEvent.Rejected(approvalKind(props)))
                }
            }
            "session.idle" -> {
                _events.tryEmit(AgentEvent.Phase(ChatPhase.DONE))
                _events.tryEmit(AgentEvent.Done)
            }
            "session.error" -> {
                _events.tryEmit(AgentEvent.Failed(props.optString("message", "engine error")))
            }
            else -> Log.d(TAG, "unmapped engine event: $type")
        }
    }

    private fun emitPart(props: JSONObject) {
        val part = props.optJSONObject("part") ?: return
        when (part.optString("type")) {
            "text" -> {
                val text = part.optString("text")
                if (text.isNotEmpty()) _events.tryEmit(AgentEvent.Delta(text))
            }
            "tool" -> {
                val state = part.optJSONObject("state")
                _events.tryEmit(
                    AgentEvent.ToolTrace(
                        tool = part.optString("tool"),
                        title = state?.optString("title")?.takeIf { it.isNotBlank() } ?: part.optString("tool"),
                        digest = part.optString("title"),
                        status = state?.optString("status")?.takeIf { it.isNotBlank() } ?: "running",
                        time = "",
                    ),
                )
            }
            "step-start" -> _events.tryEmit(AgentEvent.Phase(ChatPhase.RUNNING))
            else -> Unit
        }
    }

    private fun approvalKind(props: JSONObject): ApprovalKind {
        val label = props.optString("type")
        return if (label.contains("push", ignoreCase = true)) {
            ApprovalKind.PUSH
        } else {
            ApprovalKind.PATCH
        }
    }

    override suspend fun send(request: AgentRequest) {
        if (sessionId == null) start()
        val sid = sessionId ?: return
        _events.tryEmit(AgentEvent.Phase(ChatPhase.THINKING))
        withContext(Dispatchers.IO) {
            try {
                val conn = open("/session/$sid/message", "POST")
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                val text = request.context?.let { "$it\n\n" + request.prompt } ?: request.prompt
                val body = JSONObject()
                    .put(
                        "parts",
                        org.json.JSONArray().put(JSONObject().put("type", "text").put("text", text)),
                    )
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
                if (conn.responseCode !in 200..299) {
                    _events.tryEmit(AgentEvent.Failed("engine rejected prompt (HTTP " + conn.responseCode + ")"))
                }
            } catch (e: Exception) {
                _events.tryEmit(AgentEvent.Failed(e.message ?: "send failed"))
            }
        }
    }

    override suspend fun decide(decision: AgentDecision) {
        val sid = sessionId
        val permId = decision.requestId ?: pendingPermissionId
        if (sid == null || permId == null) return
        withContext(Dispatchers.IO) {
            try {
                val conn = open("/session/$sid/permissions/$permId", "POST")
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use {
                    it.write(
                        JSONObject().put("response", if (decision.approved) "approve" else "deny")
                            .toString().toByteArray(),
                    )
                }
                conn.responseCode
            } catch (e: Exception) {
                Log.w(TAG, "permission reply failed: " + e.message)
            }
        }
    }

    override suspend fun cancel() {
        val sid = sessionId ?: return
        try {
            withContext(Dispatchers.IO) { open("/session/$sid/abort", "POST").responseCode }
        } catch (e: Exception) {
            Log.w(TAG, "abort failed: " + e.message)
        }
        _events.tryEmit(AgentEvent.Phase(ChatPhase.DONE))
        _events.tryEmit(AgentEvent.Done)
    }

    override suspend fun stop() {
        running.set(false)
        sseJob?.cancel()
        liveConn?.disconnect()
        scope.cancel()
        _connection.value = EngineConnection(EngineMode.SERVER, EngineState.OFFLINE, endpoint = baseUrl())
    }

    private fun open(path: String, method: String): HttpURLConnection {
        val conn = URL(baseUrl() + path).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = connectTimeoutMs
        conn.readTimeout = if (path == "/event") 0 else connectTimeoutMs
        conn.setRequestProperty("Accept", if (path == "/event") "text/event-stream" else "application/json")
        return conn
    }

    private companion object {
        const val TAG = "OpenCodeServer"
    }
}
