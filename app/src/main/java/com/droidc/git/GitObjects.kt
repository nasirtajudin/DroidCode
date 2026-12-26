package com.droidc.git

import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Loose-object primitives for the Phase 8 git engine — real SHA-1 hashing and
 * zlib framing, identical to git's object format, so the files this app
 * writes are read by stock git too.
 *
 * Object format: "<type> <size>\u0000<content>", zlib-deflated, stored at
 * .git/objects/<sha[0..1]>/<sha[2..]>.
 */
object GitObjects {

    fun sha1Hex(data: ByteArray): String = MessageDigest.getInstance("SHA-1")
        .digest(data)
        .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

    fun blobSha(content: ByteArray): String = sha1Hex("blob ${content.size}\u0000".toByteArray() + content)

    /** Write a loose object; returns its hex sha. Existing objects are left untouched. */
    fun writeObject(gitDir: File, type: String, body: ByteArray): String {
        val full = "$type ${body.size}\u0000".toByteArray(Charsets.US_ASCII) + body
        val sha = sha1Hex(full)
        val dir = File(gitDir, "objects/${sha.substring(0, 2)}")
        val file = File(dir, sha.substring(2))
        if (!file.isFile) {
            dir.mkdirs()
            file.writeBytes(deflate(full))
        }
        return sha
    }

    /** Read a loose object; returns (type, body). Null when missing or corrupt. */
    fun readObject(gitDir: File, sha: String): Pair<String, ByteArray>? {
        val file = File(gitDir, "objects/${sha.substring(0, 2)}/${sha.substring(2)}")
        if (!file.isFile) return null
        return try {
            val full = inflate(file.readBytes())
            val nul = full.indexOf(0)
            if (nul <= 0) return null
            val header = String(full, 0, nul, Charsets.US_ASCII)
            val type = header.substringBefore(' ')
            type to full.copyOfRange(nul + 1, full.size)
        } catch (e: Exception) {
            null
        }
    }

    fun deflate(data: ByteArray): ByteArray {
        val deflater = Deflater()
        deflater.setInput(data)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (!deflater.finished()) {
            out.write(buf, 0, deflater.deflate(buf))
        }
        deflater.end()
        return out.toByteArray()
    }

    fun inflate(data: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(data)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        try {
            while (!inflater.finished()) {
                val n = inflater.inflate(buf)
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw IllegalStateException("truncated zlib stream")
                }
                if (n == 0) break
                out.write(buf, 0, n)
            }
        } finally {
            inflater.end()
        }
        return out.toByteArray()
    }

    /** Serialize one tree entry: "<mode> <name>\u0000<20 raw sha bytes>". */
    fun treeEntry(mode: String, name: String, shaHex: String): ByteArray {
        val shaBytes = ByteArray(20)
        for (i in 0 until 20) {
            shaBytes[i] = shaHex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return "$mode $name".toByteArray(Charsets.UTF_8) + 0.toByte() + shaBytes
    }
}
