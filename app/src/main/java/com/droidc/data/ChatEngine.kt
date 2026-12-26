package com.droidc.data

/**
 * The scripted agent story, consumed by MockAgentBackend (agent package).
 * Steps mirror the approved prototype conversation ("Paginate GET /tasks").
 */
sealed class ScriptStep {
    data class Say(val text: String) : ScriptStep()
    data class Trace(
        val tool: String,
        val title: String,
        val digest: String,
        val status: String,
        val time: String,
        val log: String? = null,
        val badge: String? = null,
    ) : ScriptStep()
    data class Approval(val id: String, val kind: ApprovalKind) : ScriptStep()
    data class Blocked(val command: String, val reason: String) : ScriptStep()
    data class Footnote(val usage: String, val checkpoint: String) : ScriptStep()
}

enum class ApprovalKind { PATCH, PUSH }

object ChatScript {

    const val USER_TEXT = "Add pagination to GET /tasks and make the tests pass."
    const val USER_CONTEXT = "@src/routes/tasks.py"
    const val USER_META = "claude-sonnet · 1.2k in / 0.8k out · $0.004"

    val plan = """I'll add bounded pagination to the list endpoint and pin the tests to it.

- Read the route and its tests
- Add limit and offset query params (limit 1–100, default 20)
- Patch tests/test_tasks.py to cover offset slicing
- Run pytest, fix what fails, then commit on main"""

    val steps: List<ScriptStep> = listOf(
        ScriptStep.Say(plan),
        ScriptStep.Trace("fs.read", "src/routes/tasks.py", "Read 12 lines", "Succeeded", "84 ms"),
        ScriptStep.Trace("fs.search", "tests/", "Found 4 task route tests", "Succeeded", "112 ms"),
        ScriptStep.Approval("patch-1", ApprovalKind.PATCH),
        ScriptStep.Trace("fs.patch", "src/routes/tasks.py", "Add bounded limit and offset", "Succeeded", "146 ms", badge = "cp-12"),
        ScriptStep.Trace(
            "shell.exec", "pytest -q", "First run · 1 failed, 17 passed", "Failed", "0.71 s",
            log = MockContent.failLog,
        ),
        ScriptStep.Say(
            "The slice used the limit as the start. offset is the start index — " +
                "returning tasks[offset : offset + limit] keeps pages aligned with the tests."
        ),
        ScriptStep.Trace("fs.patch", "src/routes/tasks.py", "Fix slice to start at offset", "Succeeded", "91 ms"),
        ScriptStep.Trace(
            "shell.exec", "pytest -q", "Verification · 18 tests passed", "Succeeded", "0.68 s",
            log = MockContent.passLog,
        ),
        ScriptStep.Trace(
            "git.commit", "main", "Add limit and offset pagination to tasks", "Succeeded", "142 ms",
            log = MockContent.commitLog,
            badge = "Tier 1 · silent",
        ),
        ScriptStep.Approval("push-1", ApprovalKind.PUSH),
        ScriptStep.Trace(
            "git.push", "origin", "feat/task-pagination", "Succeeded", "1.2 s",
            log = MockContent.pushLog,
        ),
        ScriptStep.Blocked(
            "rm -rf ~/task-api/.venv",
            "Blocked by denylist — recursive deletes need Tier 3 typed confirmation.",
        ),
        ScriptStep.Footnote("1.2k in · 0.8k out · $0.004", "cp-12"),
    )
}

/** Approval payload shown inside the approval cards. */
object ApprovalData {
    val patchTitle = "src/routes/tasks.py"
    val patchMeta = "+7 −2 · checkpoint cp-12 created"

    val patchLines = listOf(
        DiffLine(" ", "  limit: int = Query(20, ge=1, le=100),"),
        DiffLine("+", "  offset: int = Query(0, ge=0),"),
        DiffLine(" ", "  tasks = store.list_tasks()"),
        DiffLine("-", "  return tasks[:limit]"),
        DiffLine("+", "  return tasks[offset:offset + limit]"),
    )

    val pushCommand = "git push origin feat/task-pagination"
    val pushNote = "Project-scoped consent — pushing shares this branch with GitHub."
}
