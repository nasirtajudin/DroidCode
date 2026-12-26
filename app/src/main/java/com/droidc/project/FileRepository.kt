package com.droidc.project

import java.io.File

/**
 * Small file-IO seam used by the editor and the project store. Pure static
 * operations on an app-scoped root so both screens and tests share one
 * honest implementation (Phase 4 plumbing; UI surfaces stay frozen).
 */
object FileRepository {

    /** Top-level files under [root], shallow first, stable order; skips dot-dirs like .git. */
    fun listTopFiles(root: File, limit: Int = 8): List<File> {
        if (!root.isDirectory) return emptyList()
        return root.walkTopDown()
            .maxDepth(3)
            .filter { it.isFile && !it.path.contains("/.") }
            .toList()
            .sortedBy { it.relativeTo(root).path }
            .take(limit)
    }

    /** Directory entries one level deep, relative paths. */
    fun listDir(dir: File): List<File> =
        dir.listFiles()?.sortedBy { it.name } ?: emptyList()

    fun readLines(file: File): List<String> =
        if (file.isFile) file.readLines() else emptyList()

    fun readText(file: File): String =
        if (file.isFile) file.readText() else ""

    fun writeLines(file: File, lines: List<String>): Boolean = try {
        file.parentFile?.mkdirs()
        file.writeText(lines.joinToString("\n") + if (lines.isEmpty()) "" else "\n")
        true
    } catch (e: Exception) {
        false
    }

    fun languageOf(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
        "py" -> "Python"
        "kt", "kts" -> "Kotlin"
        "java" -> "Java"
        "js", "mjs" -> "JavaScript"
        "ts", "tsx" -> "TypeScript"
        "md" -> "Markdown"
        "json" -> "JSON"
        "sh" -> "Shell"
        "yaml", "yml" -> "YAML"
        else -> "Text"
    }
}
