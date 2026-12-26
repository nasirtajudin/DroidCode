package com.droidc.project

import java.io.File

/** One node of a project's file tree; `path` is project-relative. */
data class FileNode(
    val name: String,
    val path: String,
    val isDir: Boolean,
    val children: List<FileNode> = emptyList(),
)

/**
 * Builds the expandable tree that feeds the Files browser (Phase 6).
 * Dirs first, then files; dot-directories (.git, .idea) are skipped; depth
 * is capped so a runaway tree can never stall the UI.
 */
object FileTree {

    private const val MAX_DEPTH = 6

    fun build(root: File): List<FileNode> = listDir(root, "", 0)

    private fun listDir(dir: File, rel: String, depth: Int): List<FileNode> {
        if (depth > MAX_DEPTH) return emptyList()
        val entries = dir.listFiles()?.filter { !it.name.startsWith(".") } ?: return emptyList()
        return entries
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { f ->
                val childRel = if (rel.isEmpty()) f.name else "$rel/${f.name}"
                if (f.isDirectory) {
                    FileNode(f.name, childRel, true, listDir(f, childRel, depth + 1))
                } else {
                    FileNode(f.name, childRel, false)
                }
            }
    }

    fun countFiles(nodes: List<FileNode>): Int = nodes.sumOf { node ->
        if (node.isDir) countFiles(node.children) else 1
    }
}
