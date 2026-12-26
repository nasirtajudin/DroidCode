package com.droidc.project

import android.content.Context
import com.droidc.data.MockContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * One real workspace project — an app-scoped directory on disk.
 * `meta` is computed from the actual files; branch stays a static "main"
 * label until the git panel ships in Phase 8.
 */
data class DcProject(
    val name: String,
    val meta: String,
    val path: String,
)

/**
 * Scans the app-scoped workspace (filesDir/workspace) for real projects and
 * seeds the demo project on first run so the approved screens start with
 * honest content. Replaces the `MockContent.projects` display list.
 */
class ProjectStore(private val context: Context) {

    val workspace: File = File(context.filesDir, "workspace")

    private val _projects = MutableStateFlow<List<DcProject>>(emptyList())
    val projects: StateFlow<List<DcProject>> = _projects.asStateFlow()

    /** First run: lay down the demo project with the exact files the prototype editor showed. */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val taskApi = File(workspace, "task-api")
        if (!taskApi.isDirectory) {
            FileRepository.writeLines(File(taskApi, "src/routes/tasks.py"), MockContent.editorLines)
            FileRepository.writeLines(File(taskApi, "tests/test_tasks.py"), MockContent.editorTestLines)
        }
        val notes = File(workspace, "notes-cli")
        if (!notes.isDirectory) {
            FileRepository.writeLines(
                File(notes, "main.py"),
                listOf(
                    "\"\"\"notes-cli — a tiny notes keeper.\"\"\"",
                    "",
                    "notes = []",
                    "",
                    "def add(text):",
                    "    notes.append(text)",
                    "",
                    "if __name__ == \"__main__\":",
                    "    add(\"hello from DroidCode\")",
                    "    print(len(notes), \"notes\")",
                ),
            )
        }
        refresh()
    }

    /** Re-scan workspace dirs and rebuild the display list. */
    suspend fun refresh() = withContext(Dispatchers.IO) {
        val dirs = workspace.listFiles()?.filter { it.isDirectory } ?: emptyList()
        _projects.value = dirs
            .sortedBy { it.name }
            .map { dir ->
                val files = FileRepository.listTopFiles(dir, limit = 100)
                val lang = files.maxByOrNull { it.name.substringAfterLast('.', "") }
                    ?.let { FileRepository.languageOf(it.name) } ?: "Files"
                DcProject(
                    name = dir.name,
                    meta = "$lang · main · ${files.size} files",
                    path = dir.absolutePath,
                )
            }
    }

    /** Directory of a project by name, or the workspace root when unknown. */
    fun resolve(name: String): File {
        val dir = File(workspace, name)
        return if (dir.isDirectory) dir else workspace
    }
}
