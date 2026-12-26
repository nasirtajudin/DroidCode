package com.droidc.data

/** One diff line. kind: '+' added, '-' removed, ' ' context. */
data class DiffLine(val kind: Char, val text: String)

data class DcSession(val title: String, val date: String, val model: String, val usage: String, val cost: String)

data class TermSession(val name: String, val cwd: String, val lines: List<String>)

data class DcJob(val command: String, val state: String, val time: String, val exit: String, val out: String)

/**
 * Scripted demo data mirroring the approved prototype, so every screen has
 * honest content until the real runtime phases land.
 */
object MockContent {

    val sessions = listOf(
        DcSession("Paginate GET /tasks", "Today · 9:41", "claude-sonnet", "1.2k in / 0.8k out", "$0.004"),
        DcSession("Pagination follow-up", "Today · 10:02", "claude-sonnet", "0 in / 0 out", "$0.000"),
        DcSession("Task board preview", "Yesterday · 16:28", "gemini-2.5-pro", "2.1k in / 0.5k out", "$0.008"),
    )

    val failLog = "$ pytest -q\n" +
        "collecting … 18 tests\n" +
        ".....F............\n" +
        "FAILED tests/test_tasks.py::test_pagination_offset\n" +
        "E  assert [1, 2] == [3, 4]\n" +
        "1 failed, 17 passed in 0.71s"

    val passLog = "$ pytest -q\n" +
        "..................  [100%]\n" +
        "18 passed in 0.68s"

    val commitLog = "[main 4c6e201] Add limit and offset pagination to tasks\n" +
        " 3 files changed, 9 insertions(+), 3 deletions(-)"

    val pushLog = "To github.com:user/task-api.git\n" +
        "   db12e80..4c6e201  feat/task-pagination -> feat/task-pagination"

    // ---- Editor ----
    val editorFile = "src/routes/tasks.py"
    val editorOther = "tests/test_tasks.py"

    val editorLines = listOf(
        "from fastapi import APIRouter, Query",
        "",
        "from src.store import store",
        "",
        "router = APIRouter()",
        "",
        "@router.get(\"/tasks\")",
        "def list_tasks(",
        "    limit: int = Query(20, ge=1, le=100),",
        "    offset: int = Query(0, ge=0),",
        "):" ,
        "    tasks = store.list_tasks()",
        "    return tasks[offset:offset + limit]",
    )

    val editorTestLines = listOf(
        "def test_pagination_offset(client, seeded_tasks):",
        "    r = client.get(\"/tasks?limit=2&offset=2\")",
        "    assert r.status_code == 200",
        "    ids = [t[\"id\"] for t in r.json()]",
        "    assert ids == [3, 4]",
    )

    // ---- Terminal ----
    val termSessions = listOf(
        TermSession(
            "shell", "~/task-api",
            listOf(
                "droidc@android:~/task-api$ git status --short",
                " M src/routes/tasks.py",
                " M tests/test_tasks.py",
                "droidc@android:~/task-api$ _",
            ),
        ),
        TermSession(
            "server", "~/task-api",
            listOf(
                "droidc@android:~/task-api$ uvicorn src.main:app --port 8000",
                "INFO:     Uvicorn running on http://127.0.0.1:8000",
                "INFO:     Application startup complete.",
            ),
        ),
    )

    val jobs = listOf(
        DcJob("pytest -q", "Succeeded", "9:44", "exit 0", passLog),
        DcJob("uvicorn src.main:app --port 8000", "Running", "9:41", "—", "INFO:     Uvicorn running on http://127.0.0.1:8000"),
        DcJob("pip install httpx", "Queued", "—", "—", "Package installation is simulated and requires approval."),
        DcJob("pytest -q (first run)", "Failed", "9:42", "exit 1", failLog),
        DcJob("rm -rf .venv", "Blocked", "—", "denylist", "Recursive deletes need Tier 3 typed confirmation."),
        DcJob("git push origin feat/task-pagination", "Cancelled", "9:40", "—", "Approval denied by user."),
    )

    // ---- Preview ----
    val previewTasks = listOf("Outline pagination route" to true, "Seed 4 task fixtures" to true, "Ship beta to testers" to false)

    val consoleLines = listOf(
        "[09:41:03] vite  connected",
        "[09:41:04] info  Loaded 4 tasks",
        "[09:41:06] error GET /api/tasks?offset=4 → 502",
        "[09:41:07] info  retry ok · 200",
    )

    // ---- Projects ----
    val projects = listOf(
        Triple("task-api", "FastAPI · main · 2 modified", true),
        Triple("notes-cli", "Python CLI · main · clean", false),
    )

    // ---- Settings ----
    val adbCommand = "adb shell dumpsys deviceidle whitelist +com.droidc"
}
