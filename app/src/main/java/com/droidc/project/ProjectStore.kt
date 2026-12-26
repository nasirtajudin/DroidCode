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

/** Outcome of a project mutation, for honest notices in the wizard UI. */
data class ProjectResult(val ok: Boolean, val message: String? = null)

/** Starter file sets for the new-project wizard. */
enum class ProjectTemplate(val label: String) {
    EMPTY("Empty"),
    PYTHON_CLI("Python CLI"),
    FASTAPI("FastAPI"),
}

/**
 * Owns the app-scoped workspace (filesDir/workspace): scans real projects,
 * seeds the demo project on first run, and since Phase 6 creates, renames
 * and deletes projects with path-safety guards. Replaces the
 * `MockContent.projects` display list.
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
            FileRepository.writeLines(File(notes, "main.py"), notesCliLines())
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

    // ---- Phase 6: wizard operations ----

    /**
     * Create a project directory from a template. Names are kebab-case
     * (lowercase letters, digits, dashes, underscores) so they stay safe on
     * every filesystem and in shell commands later.
     */
    suspend fun create(name: String, template: ProjectTemplate): ProjectResult = withContext(Dispatchers.IO) {
        val clean = name.trim()
        when {
            !NAME_REGEX.matches(clean) -> ProjectResult(
                false,
                "Name must be 1–32 chars of a-z, 0-9, dash or underscore, starting with a letter or digit.",
            )
            File(workspace, clean).exists() -> ProjectResult(false, "\"$clean\" already exists in the workspace.")
            else -> {
                val dir = File(workspace, clean)
                writeTemplate(dir, template, clean)
                refresh()
                ProjectResult(true)
            }
        }
    }

    /** Rename a project directory; paths are guarded to stay inside the workspace. */
    suspend fun rename(old: String, new: String): ProjectResult = withContext(Dispatchers.IO) {
        val clean = new.trim()
        when {
            !NAME_REGEX.matches(clean) -> ProjectResult(
                false,
                "Name must be 1–32 chars of a-z, 0-9, dash or underscore, starting with a letter or digit.",
            )
            old == clean -> ProjectResult(true)
            File(workspace, clean).exists() -> ProjectResult(false, "\"$clean\" already exists in the workspace.")
            !File(workspace, old).isDirectory -> ProjectResult(false, "\"$old\" no longer exists.")
            else -> {
                val moved = File(workspace, old).renameTo(File(workspace, clean))
                if (moved) {
                    refresh()
                    ProjectResult(true)
                } else {
                    ProjectResult(false, "Rename failed on disk.")
                }
            }
        }
    }

    /**
     * Delete a project directory recursively. Refuses to remove the last
n     * project; switching the active project first is the caller's job.
     */
    suspend fun delete(name: String): ProjectResult = withContext(Dispatchers.IO) {
        val dir = File(workspace, name)
        val remaining = workspace.listFiles()?.count { it.isDirectory && it.name != name } ?: 0
        when {
            !dir.isDirectory -> ProjectResult(false, "\"$name\" no longer exists.")
            !dir.guarded() -> ProjectResult(false, "Refusing to delete outside the workspace.")
            remaining == 0 -> ProjectResult(false, "Last project — create another before deleting this one.")
            else -> {
                dir.walkBottomDown().forEach { it.delete() }
                refresh()
                ProjectResult(true)
            }
        }
    }

    /** Path guard: every mutation must stay inside the workspace root. */
    private fun File.guarded(): Boolean = try {
        canonicalPath.startsWith(workspace.canonicalPath + File.separator)
    } catch (e: Exception) {
        false
    }

    private fun writeTemplate(dir: File, template: ProjectTemplate, name: String) {
        dir.mkdirs()
        when (template) {
            ProjectTemplate.EMPTY -> {
                FileRepository.writeLines(File(dir, "README.md"), listOf("# $name", "", "Created with DroidCode."))
            }
            ProjectTemplate.PYTHON_CLI -> {
                FileRepository.writeLines(
                    File(dir, "main.py"),
                    listOf(
                        "\"\"\"$name — a tiny Python CLI.\"\"\"",
                        "",
                        "import sys",
                        "",
                        "",
                        "def main(argv=None):",
                        "    args = argv if argv is not None else sys.argv[1:]",
                        "    if not args:",
                        "        print(\"usage: python main.py <text>\")",
                        "        return 1",
                        "    print(\" \".join(args).upper())",
                        "    return 0",
                        "",
                        "",
                        "if __name__ == \"__main__\":",
                        "    raise SystemExit(main())",
                    ),
                )
                FileRepository.writeLines(
                    File(dir, "README.md"),
                    listOf("# $name", "", "Python CLI scaffold. Run with `python main.py hello`."),
                )
            }
            ProjectTemplate.FASTAPI -> {
                FileRepository.writeLines(
                    File(dir, "src/main.py"),
                    listOf(
                        "from fastapi import FastAPI",
                        "",
                        "from src.routes.tasks import router as tasks_router",
                        "",
                        "app = FastAPI(title=\"$name\")",
                        "app.include_router(tasks_router, prefix=\"/api\")",
                    ),
                )
                FileRepository.writeLines(
                    File(dir, "src/store.py"),
                    listOf(
                        "\"\"\"In-memory task store.\"\"\"",
                        "",
                        "",
                        "class TaskStore:",
                        "    def __init__(self):",
                        "        self._tasks = [",
                        "            {\"id\": 1, \"title\": \"outline the route\"},",
                        "            {\"id\": 2, \"title\": \"seed fixtures\"},",
                        "            {\"id\": 3, \"title\": \"ship to testers\"},",
                        "        ]",
                        "",
                        "    def list_tasks(self):",
                        "        return list(self._tasks)",
                        "",
                        "",
                        "store = TaskStore()",
                    ),
                )
                FileRepository.writeLines(File(dir, "src/routes/tasks.py"), MockContent.editorLines)
                FileRepository.writeLines(File(dir, "tests/test_tasks.py"), MockContent.editorTestLines)
                FileRepository.writeLines(
                    File(dir, "requirements.txt"),
                    listOf("fastapi", "uvicorn", "httpx", "pytest"),
                )
                FileRepository.writeLines(
                    File(dir, "README.md"),
                    listOf("# $name", "", "FastAPI service scaffold. Run with `uvicorn src.main:app --reload`."),
                )
            }
        }
    }

    private fun notesCliLines(): List<String> = listOf(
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
    )

    private companion object {
        val NAME_REGEX = Regex("^[a-z0-9][a-z0-9-_]{0,31}$")
    }
}
