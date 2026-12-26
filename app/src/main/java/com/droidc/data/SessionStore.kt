package com.droidc.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists chat sessions as JSON in app-scoped storage so the drawer history
 * is real (survives restarts) instead of the scripted `MockContent` list.
 * Reuses the `DcSession` display shape, so the drawer renders unchanged.
 *
 * Usage/cost stay honest placeholders until the engine reports token counts
 * in Phase 5.
 */
class SessionStore(private val context: Context) {

    private val file: File = File(context.filesDir, "sessions.json")

    private val _sessions = MutableStateFlow<List<DcSession>>(emptyList())
    val sessions: StateFlow<List<DcSession>> = _sessions.asStateFlow()

    /** First run: seed with the demo session so history is not empty. */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            write(
                listOf(
                    DcSession(
                        "Paginate GET /tasks",
                        "Today · 9:41",
                        "claude-sonnet",
                        "1.2k in / 0.8k out",
                        "$0.004",
                    ),
                ),
            )
        }
        refresh()
    }

    /** Persist one completed run; newest first. */
    suspend fun add(session: DcSession) = withContext(Dispatchers.IO) {
        val current = read()
        write(listOf(session) + current.filterNot { it.title == session.title })
        refresh()
    }

    private suspend fun refresh() = withContext(Dispatchers.IO) {
        _sessions.value = read()
    }

    private fun read(): List<DcSession> = try {
        if (!file.isFile) {
            emptyList()
        } else {
            val array = JSONArray(file.readText())
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                DcSession(
                    title = o.getString("title"),
                    date = o.getString("date"),
                    model = o.getString("model"),
                    usage = o.getString("usage"),
                    cost = o.getString("cost"),
                )
            }
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun write(sessions: List<DcSession>) {
        val array = JSONArray()
        sessions.forEach { s ->
            array.put(
                JSONObject()
                    .put("title", s.title)
                    .put("date", s.date)
                    .put("model", s.model)
                    .put("usage", s.usage)
                    .put("cost", s.cost),
            )
        }
        file.parentFile?.mkdirs()
        file.writeText(array.toString(2))
    }
}
