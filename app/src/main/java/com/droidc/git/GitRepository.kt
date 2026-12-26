package com.droidc.git

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Read/write git for workspace projects, in pure Kotlin (Phase 8 a).
 *
 * Writes real loose objects, trees, commits and refs — stock git can read
 * these repositories. Reads back HEAD, branches, commit log and a working
 * tree vs HEAD status (staging via .git/index arrives with the engine-era
 * git binary in Phase 5 b — until then there is nothing to unstage).
 * Dot-files other than .git are not tracked, matching the Files browser.
 */
class GitRepository(private val dir: File) {

    data class LogEntry(
        val sha: String,
        val message: String,
        val author: String,
        val date: String,
    )

    data class StatusEntry(val path: String, val state: String) // M / D / ?

    data class Snapshot(
        val isRepo: Boolean,
        val branch: String = "",
        val headSha: String? = null,
        val log: List<LogEntry> = emptyList(),
        val branches: List<String> = emptyList(),
        val status: List<StatusEntry> = emptyList(),
    )

    private val gitDir get() = File(dir, ".git")

    fun isRepo(): Boolean = File(gitDir, "HEAD").isFile()

    fun branch(): String {
        val head = File(gitDir, "HEAD")
        if (!head.isFile) return "main"
        return head.readText().trim().removePrefix("ref: refs/heads/").ifEmpty { "main" }
    }

    fun branches(): List<String> =
        File(gitDir, "refs/heads").listFiles()
            ?.filter { it.isFile }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()

    fun headSha(): String? {
        val ref = File(gitDir, "refs/heads/${branch()}")
        return if (ref.isFile) ref.readText().trim().takeIf { it.length >= 40 } else null
    }

    // ---- write side (Phase 8 a) ----

    /**
     * Create .git with one initial commit over the current working files.
     * Safe to call on a fresh project; an existing repo is left untouched
     * (call [commitAll] instead).
     */
    fun initAndCommit(message: String): Boolean = try {
        File(gitDir, "objects").mkdirs()
        File(gitDir, "refs/heads").mkdirs()
        val head = File(gitDir, "HEAD")
        if (!head.isFile) head.writeText("ref: refs/heads/main\n")
        commitAll(message)
    } catch (e: Exception) {
        false
    }

    /** Tree the working files, commit on the current branch, move the ref. */
    fun commitAll(message: String): Boolean = try {
        File(gitDir, "objects").mkdirs()
        File(gitDir, "refs/heads").mkdirs()
        val tree = writeTree(dir) ?: return false
        val parent = headSha()
        val sha = writeCommit(tree, parent, message)
        File(gitDir, "refs/heads/${branch()}").writeText("$sha\n")
        true
    } catch (e: Exception) {
        false
    }

    /** Walk the working tree (dot-files skipped) and write its tree object. */
    private fun writeTree(workDir: File): String? {
        val files = workDir.listFiles()?.filter { !it.name.startsWith(".") } ?: return null
        if (files.isEmpty() && workDir == dir) return null
        val entries = mutableListOf<Triple<String, String, String>>() // mode, name, sha
        files.sortedBy { it.name }.forEach { f ->
            if (f.isDirectory) {
                val child = childTree(f) ?: return@forEach
                entries += Triple("40000", f.name, child)
            } else {
                entries += Triple("100644", f.name, GitObjects.writeObject(gitDir, "blob", f.readBytes()))
            }
        }
        if (entries.isEmpty()) return null
        return writeTreeObject(entries)
    }

    private fun childTree(childDir: File): String? {
        val entries = mutableListOf<Triple<String, String, String>>()
        (childDir.listFiles()?.filter { !it.name.startsWith(".") } ?: emptyList()).sortedBy { it.name }.forEach { f ->
            if (f.isDirectory) {
                childTree(f)?.let { entries += Triple("40000", f.name, it) }
            } else {
                entries += Triple("100644", f.name, GitObjects.writeObject(gitDir, "blob", f.readBytes()))
            }
        }
        if (entries.isEmpty()) return null
        return writeTreeObject(entries)
    }

    private fun writeTreeObject(entries: List<Triple<String, String, String>>): String {
        val body = entries
            .sortedBy { it.second }
            .flatMap { (mode, name, sha) -> GitObjects.treeEntry(mode, name, sha).toList() }
            .toByteArray()
        return GitObjects.writeObject(gitDir, "tree", body)
    }

    private fun writeCommit(treeSha: String, parent: String?, message: String): String {
        val stamp = System.currentTimeMillis() / 1000
        val ident = "DroidCode <droidcode@local.device> $stamp +0000"
        val body = buildString {
            append("tree $treeSha\n")
            if (parent != null) append("parent $parent\n")
            append("author $ident\n")
            append("committer $ident\n")
            append("\n")
            append(message.trim())
            append("\n")
        }.toByteArray(Charsets.UTF_8)
        return GitObjects.writeObject(gitDir, "commit", body)
    }

    // ---- read side ----

    fun snapshot(): Snapshot {
        if (!isRepo()) return Snapshot(isRepo = false)
        val head = headSha()
        val log = if (head != null) log(head) else emptyList()
        return Snapshot(
            isRepo = true,
            branch = branch(),
            headSha = head,
            log = log,
            branches = branches(),
            status = status(head),
        )
    }

    private fun log(start: String, limit: Int = 30): List<LogEntry> {
        val entries = mutableListOf<LogEntry>()
        var sha: String? = start
        var guard = 0
        while (sha != null && guard++ < limit) {
            val (type, body) = GitObjects.readObject(gitDir, sha) ?: break
            if (type != "commit") break
            entries += parseCommit(sha, body)
            sha = parseParent(body)
        }
        return entries
    }

    private fun parseCommit(sha: String, body: ByteArray): LogEntry {
        val text = String(body, Charsets.UTF_8)
        val header = text.substringBefore("\n\n")
        val message = text.substringAfter("\n\n", "").trim()
        val authorLine = header.lineSequence().firstOrNull { it.startsWith("author ") } ?: ""
        val author = authorLine.removePrefix("author ").substringBefore(" <").ifBlank { "unknown" }
        val stamp = authorLine.substringAfterLast(" ").substringBefore(" ").toLongOrNull()
        val date = stamp?.let {
            SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(it * 1000))
        } ?: ""
        return LogEntry(sha, message, author, date)
    }

    private fun parseParent(body: ByteArray): String? =
        String(body, Charsets.UTF_8).lineSequence()
            .firstOrNull { it.startsWith("parent ") }
            ?.removePrefix("parent ")
            ?.trim()

    /** Working tree vs HEAD commit. M modified, D deleted in worktree, ? untracked. */
    private fun status(headSha: String?): List<StatusEntry> {
        val headMap = headSha
            ?.let { s -> GitObjects.readObject(gitDir, s)?.let { (t, b) -> if (t == "commit") firstTree(b) else null } }
            ?.let { flattenTree(it, "") }
            ?: emptyMap()

        val workMap = linkedMapOf<String, String>()
        walkFiles(dir, "") { rel, file ->
            workMap[rel] = GitObjects.blobSha(file.readBytes())
        }

        val entries = mutableListOf<StatusEntry>()
        workMap.forEach { (path, sha) ->
            when {
                headMap[path] == sha -> Unit
                headMap.containsKey(path) -> entries += StatusEntry(path, "M")
                else -> entries += StatusEntry(path, "?")
            }
        }
        headMap.keys.forEach { path ->
            if (path !in workMap) entries += StatusEntry(path, "D")
        }
        return entries.sortedBy { it.path }.take(100)
    }

    private fun firstTree(commitBody: ByteArray): String? =
        String(commitBody, Charsets.UTF_8).lineSequence()
            .firstOrNull { it.startsWith("tree ") }
            ?.removePrefix("tree ")
            ?.trim()

    private fun flattenTree(treeSha: String, prefix: String): Map<String, String> {
        val (type, body) = GitObjects.readObject(gitDir, treeSha) ?: return emptyMap()
        if (type != "tree") return emptyMap()
        val map = linkedMapOf<String, String>()
        parseEntries(body).forEach { (mode, name, sha) ->
            val path = if (prefix.isEmpty()) name else "$prefix/$name"
            if (mode == "40000") {
                map.putAll(flattenTree(sha, path))
            } else {
                map[path] = sha
            }
        }
        return map
    }

    private fun parseEntries(body: ByteArray): List<Triple<String, String, String>> {
        val entries = mutableListOf<Triple<String, String, String>>()
        var i = 0
        while (i < body.size) {
            var sp = i
            while (sp < body.size && body[sp] != ' '.code.toByte()) sp++
            var nul = sp
            while (nul < body.size && body[nul] != 0.toByte()) nul++
            if (nul + 21 > body.size) break
            val mode = String(body, i, sp - i, Charsets.US_ASCII)
            val name = String(body, sp + 1, nul - sp - 1, Charsets.UTF_8)
            val sha = buildString {
                for (k in 0 until 20) {
                    append((body[nul + 1 + k].toInt() and 0xff).toString(16).padStart(2, '0'))
                }
            }
            entries += Triple(mode, name, sha)
            i = nul + 21
        }
        return entries
    }

    private fun walkFiles(base: File, prefix: String, onFile: (String, File) -> Unit) {
        (base.listFiles() ?: return).sortedBy { it.name }.forEach { f ->
            if (f.name == ".git" || f.name.startsWith(".")) return@forEach
            val rel = if (prefix.isEmpty()) f.name else "$prefix/${f.name}"
            if (f.isDirectory) {
                walkFiles(f, rel, onFile)
            } else {
                onFile(rel, f)
            }
        }
    }
}
