package com.droidc.terminal

import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

/**
 * One app-scoped shell session over real process pipes — the Phase 5
 * runtime until the Bionic engine ships its PTY. Each command runs through
 * `/system/bin/sh -c` with a persistent working directory, so `cd` behaves
 * like a real session. The Bionic userspace dir is prepended to PATH so
 * engine-era binaries resolve the moment they land at filesDir/usr/bin.
 */
class ShellSession(
    val home: File,
    val usrBin: File,
) {

    private val executor = Executors.newCachedThreadPool()
    private val current = AtomicReference<Process?>(null)

    @Volatile
    var cwd: File = home
        private set

    /**
     * Execute one command in [cwd]. [onLine] is called on a worker thread as
     * output arrives; [onExit] closes the block with the exit code.
     */
    fun run(command: String, onLine: (String) -> Unit, onExit: (Int) -> Unit) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return

        // Persistent working directory: handle `cd` inside the session.
        if (trimmed == "cd" || trimmed.startsWith("cd ")) {
            val target = trimmed.removePrefix("cd").trim()
            val dir = when {
                target.isEmpty() -> home
                target == "~" || target == "~/" -> home
                target.startsWith("~/") -> File(home, target.removePrefix("~/"))
                target.startsWith("/") -> File(target)
                else -> File(cwd, target)
            }
            cwd = if (dir.isDirectory) dir.canonicalFile else cwd
            if (!dir.isDirectory) {
                onLine("cd: no such directory: $target")
                onExit(1)
            } else {
                onExit(0)
            }
            return
        }

        executor.execute {
            try {
                val process = ProcessBuilder("sh", "-c", trimmed)
                    .directory(cwd)
                    .redirectErrorStream(true)
                    .apply {
                        environment()["PATH"] = "${usrBin.absolutePath}:/system/bin:/system/xbin:/vendor/bin"
                        environment()["HOME"] = home.absolutePath
                        environment()["PWD"] = cwd.absolutePath
                        environment()["TMPDIR"] = System.getProperty("java.io.tmpdir") ?: "/data/local/tmp"
                    }
                    .start()
                current.set(process)
                process.inputStream.bufferedReader().use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        onLine(line)
                        line = reader.readLine()
                    }
                }
                val code = process.waitFor()
                current.set(null)
                onExit(code)
            } catch (e: Exception) {
                current.set(null)
                onLine("sh: ${e.message ?: "command failed"}")
                onExit(127)
            }
        }
    }

    /** Abort the running command; the session itself stays alive. */
    fun abort() {
        current.getAndSet(null)?.destroy()
    }

    /** Reset the working directory to the project home. */
    fun reset() {
        abort()
        cwd = home
    }
}
