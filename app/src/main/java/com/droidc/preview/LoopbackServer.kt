package com.droidc.preview

import java.io.File
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.URLDecoder
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/**
 * A tiny loopback HTTP server in pure Kotlin — the honest Phase 7 runtime.
 * Android ships no python, so a real uvicorn dev server cannot run on-device
 * until the Bionic userspace lands (Phase 5 b); until then this serves the
 * active project's real files (index.html, assets, directory listings) over
 * http://127.0.0.1 so the preview screen renders them in a WebView.
 *
 * Security: binds 127.0.0.1 only and refuses any resolved path outside the
 * project root (canonical-path guard, same rule as the file mutations).
 */
class LoopbackServer(
    private val port: Int,
    private val rootProvider: () -> File,
    private val onLog: (String) -> Unit,
) {

    private var serverSocket: ServerSocket? = null
    private val clients = CopyOnWriteArrayList<Socket>()

    @Volatile
    var running: Boolean = false
        private set

    companion object {
        /** Loopback preview port (engine owns 4096, uvicorn convention 8000). */
        const val DEFAULT_PORT = 8123
    }

    fun start() {
        if (running) return
        thread(isDaemon = true, name = "droidc-preview-server") {
            try {
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress("127.0.0.1", port))
                serverSocket = ss
                running = true
                onLog("serving ${rootProvider().name} at http://127.0.0.1:$port")
                while (running) {
                    val client = try {
                        ss.accept()
                    } catch (e: SocketException) {
                        break // stop() closed the socket
                    }
                    clients += client
                    thread(isDaemon = true, name = "droidc-preview-conn") {
                        try {
                            handle(client)
                        } catch (e: Exception) {
                            onLog("connection error: ${e.message ?: "unknown"}")
                        } finally {
                            clients -= client
                        }
                    }
                }
            } catch (e: Exception) {
                if (running || serverSocket == null) onLog("server error: ${e.message ?: "bind failed"}")
            } finally {
                running = false
            }
        }
    }

    fun stop() {
        running = false
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            // already closed
        }
        serverSocket = null
        clients.forEach { runCatching { it.close() } }
        clients.clear()
    }

    private fun handle(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 5000
            val reader = client.getInputStream().bufferedReader()
            val requestLine = reader.readLine() ?: return
            // Drain headers up to the blank line (no request bodies expected).
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
            }
            val parts = requestLine.split(" ")
            if (parts.size < 2 || parts[0] != "GET") {
                respond(client, 405, "text/plain", "method not allowed".toByteArray())
                onLog("${parts.getOrElse(0) { "?" }} → 405")
                return
            }
            val rawPath = parts[1].substringBefore('?').ifEmpty { "/" }
            val path = URLDecoder.decode(rawPath, "UTF-8")
            val root = rootProvider()
            val target = resolve(root, path)

            when {
                target == null -> {
                    respond(client, 403, "text/plain", "forbidden".toByteArray())
                    onLog("GET $path → 403")
                }
                target.isFile -> {
                    val bytes = target.readBytes()
                    respond(client, 200, contentType(target.name), bytes)
                    onLog("GET $path → 200 · ${bytes.size} B")
                }
                target.isDirectory -> {
                    val html = directoryListing(root, target, path)
                    respond(client, 200, "text/html", html.toByteArray())
                    onLog("GET $path → 200 · listing")
                }
                else -> {
                    respond(client, 404, "text/plain", "not found".toByteArray())
                    onLog("GET $path → 404")
                }
            }
        }
    }

    /** Canonical-path guard: null when the target escapes the project root. */
    private fun resolve(root: File, path: String): File? {
        val rel = when {
            path == "/" || path.isEmpty() -> "index.html"
            path.startsWith("/") -> path.removePrefix("/")
            else -> path
        }
        val file = File(root, rel)
        val rootCanon = root.canonicalFile
        val fileCanon = try {
            file.canonicalFile
        } catch (e: Exception) {
            return null
        }
        if (!fileCanon.path.startsWith(rootCanon.path)) return null
        // "/" resolves to index.html when present, else a directory listing.
        if (path == "/" && !fileCanon.isFile) return rootCanon
        return fileCanon
    }

    private fun directoryListing(root: File, dir: File, path: String): String {
        val base = if (path == "/") "" else path.removeSuffix("/")
        val rows = (dir.listFiles()?.filter { !it.name.startsWith(".") } ?: emptyList())
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .joinToString("") { f ->
                val href = "$base/${f.name}"
                val tag = if (f.isDirectory) "[dir]" else "[${f.length()} B]"
                "<li><a href=\"$href\">${f.name}</a> <small>$tag</small></li>"
            }
        val parent = if (base.isNotEmpty()) "<li><a href=\"${base.substringBeforeLast("/", "")}/\">../</a></li>" else ""
        return """
            <!doctype html><html><head><meta charset="utf-8">
            <title>${dir.name} — DroidCode preview</title>
            <style>body{font-family:monospace;background:#101311;color:#f3f4f1;padding:24px}
            a{color:#a8bcff}small{color:#818780}li{margin:6px 0;list-style:none}</style>
            </head><body><h2>/${if (path == "/") "" else path.removePrefix("/")}</h2><ul>$parent$rows</ul>
            <p><small>served by DroidCode loopback preview</small></p></body></html>
        """.trimIndent()
    }

    private fun contentType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html; charset=utf-8"
        "css" -> "text/css; charset=utf-8"
        "js", "mjs" -> "text/javascript; charset=utf-8"
        "json" -> "application/json"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "ico" -> "image/x-icon"
        "md", "txt", "py", "log", "toml", "yaml", "yml" -> "text/plain; charset=utf-8"
        else -> "application/octet-stream"
    }

    private fun respond(socket: Socket, code: Int, type: String, body: ByteArray) {
        val head = "HTTP/1.0 $code ${if (code == 200) "OK" else if (code == 404) "Not Found" else if (code == 403) "Forbidden" else "Error"}\r\n" +
            "Content-Type: $type\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Connection: close\r\n\r\n"
        socket.getOutputStream().apply {
            write(head.toByteArray())
            write(body)
            flush()
        }
    }
}
