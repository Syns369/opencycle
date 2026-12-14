// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.importer

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.CharBuffer
import java.util.zip.CRC32
import java.util.zip.DataFormatException
import java.util.zip.Inflater

private const val MAX_OUTPUT = 64L * 1024 * 1024
private const val MAX_INPUT = 32L * 1024 * 1024
private val BOM = 0xFEFF.toChar().toString()
private const val ENTRY = "measurements.json"

/**
 * Returns the text of measurements.json from a Clue export zip (ZipCrypto or plain), or from a bare
 * measurements.json. [password] is only used for an encrypted zip and is not modified.
 * @throws WrongPasswordException (missing = true when a password is needed and none was given)
 * @throws NotAClueExportException not a zip, no measurements.json, unsupported or corrupt
 */
fun openClueZip(input: InputStream, password: CharArray?): String {
    val bytes = input.readBounded(MAX_INPUT)
    val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val eocd = findEocd(buf) ?: return bareJson(bytes)
    val entry = findEntry(buf, eocd) ?: throw NotAClueExportException()
    return extract(buf, entry, password)
}

private fun InputStream.readBounded(limit: Long): ByteArray {
    val out = ByteArrayOutputStream()
    val b = ByteArray(8192)
    while (true) {
        val n = read(b)
        if (n < 0) break
        out.write(b, 0, n)
        if (out.size() > limit) throw NotAClueExportException()
    }
    return out.toByteArray()
}

private fun bareJson(bytes: ByteArray): String {
    val text = String(bytes, Charsets.UTF_8).removePrefix(BOM)
    if (text.trimStart().firstOrNull() != '[') throw NotAClueExportException()
    return text
}

private fun findEocd(b: ByteBuffer): Int? {
    var i = b.limit() - 22
    val stop = maxOf(0, b.limit() - 22 - 65535)
    while (i >= stop) {
        if (b.getInt(i) == 0x06054b50) return i
        i--
    }
    return null
}

private class ZipEntry(
    val flags: Int, val method: Int, val modTime: Int, val crc: Long,
    val compSize: Long, val size: Long, val localOffset: Long,
)

private fun findEntry(b: ByteBuffer, eocd: Int): ZipEntry? {
    try {
        val count = b.getShort(eocd + 10).toInt() and 0xffff
        var p = b.getInt(eocd + 16).toLong() and 0xffffffffL
        var found: ZipEntry? = null
        for (n in 0 until count) {
            if (p + 46 > b.limit() || b.getInt(p.toInt()) != 0x02014b50) return null
            val i = p.toInt()
            val nameLen = b.getShort(i + 28).toInt() and 0xffff
            val extraLen = b.getShort(i + 30).toInt() and 0xffff
            val commentLen = b.getShort(i + 32).toInt() and 0xffff
            if (i + 46 + nameLen > b.limit()) return null
            val name = b.window(i + 46, nameLen).toBytes().toString(Charsets.UTF_8)
            if (name == ENTRY || (found == null && name.endsWith("/$ENTRY"))) {
                val entry = ZipEntry(
                    flags = b.getShort(i + 8).toInt() and 0xffff,
                    method = b.getShort(i + 10).toInt() and 0xffff,
                    modTime = b.getShort(i + 12).toInt() and 0xffff,
                    crc = b.getInt(i + 16).toLong() and 0xffffffffL,
                    compSize = b.getInt(i + 20).toLong() and 0xffffffffL,
                    size = b.getInt(i + 24).toLong() and 0xffffffffL,
                    localOffset = b.getInt(i + 42).toLong() and 0xffffffffL,
                )
                if (name == ENTRY) return entry
                found = entry
            }
            p += 46 + nameLen + extraLen + commentLen
        }
        return found
    } catch (e: IndexOutOfBoundsException) {
        throw NotAClueExportException()
    }
}

private fun extract(b: ByteBuffer, e: ZipEntry, password: CharArray?): String {
    val encrypted = e.flags and 1 != 0
    if (e.method != 0 && e.method != 8) throw NotAClueExportException()
    if (e.flags and 0x40 != 0 || e.compSize == 0xffffffffL || e.size == 0xffffffffL) throw NotAClueExportException()
    if (e.size > MAX_OUTPUT) throw NotAClueExportException()
    val data: ByteArray
    try {
        val l = e.localOffset.toInt()
        if (b.getInt(l) != 0x04034b50) throw NotAClueExportException()
        val start = l + 30 + (b.getShort(l + 26).toInt() and 0xffff) + (b.getShort(l + 28).toInt() and 0xffff)
        val end = start.toLong() + e.compSize
        if (end > b.limit()) throw NotAClueExportException()
        data = b.window(start, e.compSize.toInt()).toBytes()
    } catch (ex: IndexOutOfBoundsException) {
        throw NotAClueExportException()
    }
    val plain: ByteArray = if (encrypted) {
        if (password == null || password.isEmpty()) throw WrongPasswordException(missing = true)
        val check = if (e.flags and 8 != 0) (e.modTime ushr 8) and 0xff else (e.crc ushr 24).toInt() and 0xff
        if (data.size < 12) throw NotAClueExportException()
        zipDecrypt(data, password, check) ?: throw WrongPasswordException()
    } else {
        data
    }
    val out = try {
        if (e.method == 0) plain else inflate(plain)
    } catch (ex: DataFormatException) {
        throw if (encrypted) WrongPasswordException() else NotAClueExportException()
    } catch (ex: NotAClueExportException) {
        if (encrypted) throw WrongPasswordException() else throw ex
    }
    if (out.size.toLong() != e.size || CRC32().also { it.update(out) }.value != e.crc) {
        throw if (encrypted) WrongPasswordException() else NotAClueExportException()
    }
    return String(out, Charsets.UTF_8).removePrefix(BOM)
}

/** Copies a buffer's remaining bytes (no API 35 absolute bulk get). */
private fun ByteBuffer.toBytes(): ByteArray = ByteArray(remaining()).also { get(it) }

private fun ByteBuffer.window(index: Int, length: Int): ByteBuffer {
    if (index < 0 || length < 0 || index.toLong() + length > limit()) throw IndexOutOfBoundsException()
    val d = duplicate()
    d.position(index)
    d.limit(index + length)
    return d.slice()
}

private fun inflate(data: ByteArray): ByteArray {
    val inf = Inflater(true)
    try {
        inf.setInput(data)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16384)
        while (!inf.finished()) {
            val n = inf.inflate(buf)
            if (n == 0 && (inf.needsInput() || inf.needsDictionary())) throw DataFormatException("truncated")
            out.write(buf, 0, n)
            if (out.size() > MAX_OUTPUT) throw NotAClueExportException()
        }
        return out.toByteArray()
    } finally {
        inf.end()
    }
}

private val crcTable = IntArray(256) { n ->
    var c = n
    repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
    c
}

/** Traditional PKWARE decryption. Returns null when the 12-byte header's check byte does not match. */
private fun zipDecrypt(data: ByteArray, password: CharArray, checkByte: Int): ByteArray? {
    var k0 = 305419896
    var k1 = 591751049
    var k2 = 878082192
    fun update(c: Int) {
        k0 = crcTable[(k0 xor c) and 0xff] xor (k0 ushr 8)
        k1 = (k1 + (k0 and 0xff)) * 134775813 + 1
        k2 = crcTable[(k2 xor (k1 ushr 24)) and 0xff] xor (k2 ushr 8)
    }
    fun next(): Int {
        val t = (k2 or 2) and 0xffff
        return ((t * (t xor 1)) ushr 8) and 0xff
    }
    val encoded = Charsets.UTF_8.encode(CharBuffer.wrap(password))
    val pw = ByteArray(encoded.remaining()).also { encoded.get(it) }
    try {
        for (x in pw) update(x.toInt() and 0xff)
    } finally {
        pw.fill(0)
        if (encoded.hasArray()) encoded.array().fill(0)
    }
    val out = ByteArray(data.size - 12)
    var last = 0
    for (i in data.indices) {
        val c = (data[i].toInt() and 0xff) xor next()
        update(c)
        if (i < 12) last = c else out[i - 12] = c.toByte()
    }
    return if (last == checkByte) out else null
}
