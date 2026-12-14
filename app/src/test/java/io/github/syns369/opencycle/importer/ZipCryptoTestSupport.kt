// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.importer

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.Deflater

/** Test-only ZIP writer with traditional PKWARE (ZipCrypto) encryption; independent of the code under test. */
object ZipCryptoTestSupport {
    private val table = IntArray(256) { n ->
        var c = n
        repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
        c
    }

    private class Keys(password: ByteArray) {
        var k0 = 305419896
        var k1 = 591751049
        var k2 = 878082192
        init { password.forEach { update(it.toInt() and 0xff) } }
        fun update(b: Int) {
            k0 = table[(k0 xor b) and 0xff] xor (k0 ushr 8)
            k1 = (k1 + (k0 and 0xff)) * 134775813 + 1
            k2 = table[(k2 xor (k1 ushr 24)) and 0xff] xor (k2 ushr 8)
        }
        fun stream(): Int {
            val t = (k2 or 2) and 0xffff
            return ((t * (t xor 1)) ushr 8) and 0xff
        }
        fun encrypt(p: Int): Int { val c = p xor stream(); update(p); return c }
    }

    /**
     * One-entry zip. [password] null = unencrypted. [method] 0 stored or 8 deflate.
     * [descriptorFlag] sets general-purpose bit 3 (check byte then comes from the mod time, local CRC is 0).
     */
    fun zip(
        name: String,
        content: ByteArray,
        password: String?,
        method: Int = 8,
        descriptorFlag: Boolean = false,
        modTime: Int = 0x6B21,
    ): ByteArray {
        val crc = CRC32().also { it.update(content) }.value.toInt()
        val data = if (method == 8) deflate(content) else content
        val body: ByteArray = if (password == null) data else {
            val keys = Keys(password.toByteArray(Charsets.UTF_8))
            val header = ByteArray(12) { (it * 7 + 3).toByte() }
            header[11] = (if (descriptorFlag) (modTime ushr 8) and 0xff else (crc ushr 24) and 0xff).toByte()
            val out = ByteArray(12 + data.size)
            for (i in 0 until 12) out[i] = keys.encrypt(header[i].toInt() and 0xff).toByte()
            for (i in data.indices) out[12 + i] = keys.encrypt(data[i].toInt() and 0xff).toByte()
            out
        }
        val flags = (if (password != null) 1 else 0) or (if (descriptorFlag) 8 else 0)
        val nameBytes = name.toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        fun le(size: Int, f: ByteBuffer.() -> Unit) {
            out.write(ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).also(f).array())
        }
        le(30) {
            putInt(0x04034b50); putShort(20); putShort(flags.toShort()); putShort(method.toShort())
            putShort(modTime.toShort()); putShort(0x5A21); putInt(if (descriptorFlag) 0 else crc)
            putInt(body.size); putInt(content.size); putShort(nameBytes.size.toShort()); putShort(0)
        }
        out.write(nameBytes)
        out.write(body)
        val cdStart = out.size()
        le(46) {
            putInt(0x02014b50); putShort(20); putShort(20); putShort(flags.toShort()); putShort(method.toShort())
            putShort(modTime.toShort()); putShort(0x5A21); putInt(crc); putInt(body.size); putInt(content.size)
            putShort(nameBytes.size.toShort()); putShort(0); putShort(0); putShort(0); putShort(0); putInt(0); putInt(0)
        }
        out.write(nameBytes)
        val cdSize = out.size() - cdStart
        le(22) {
            putInt(0x06054b50); putShort(0); putShort(0); putShort(1); putShort(1)
            putInt(cdSize); putInt(cdStart); putShort(0)
        }
        return out.toByteArray()
    }

    private fun deflate(b: ByteArray): ByteArray {
        val d = Deflater(Deflater.DEFAULT_COMPRESSION, true)
        d.setInput(b); d.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!d.finished()) out.write(buf, 0, d.deflate(buf))
        d.end()
        return out.toByteArray()
    }
}
