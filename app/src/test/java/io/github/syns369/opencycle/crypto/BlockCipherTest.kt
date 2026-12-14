// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.crypto

import javax.crypto.AEADBadTagException
import org.junit.Test
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertNotEquals

class BlockCipherTest {
    private val master = ByteArray(32) { it.toByte() }
    private val cipher = BlockCipher(master, "openclue-day-v1")

    @Test
    fun sealOpenRoundTrip() {
        val plain = "flow=3;note=héhé".toByteArray()
        val sealed = cipher.seal(plain, dayAad(20_000))
        assertEquals(12 + plain.size + 16, sealed.size)
        assertArrayEquals(plain, cipher.open(sealed, dayAad(20_000)))
    }

    @Test
    fun sealUsesFreshNonce() {
        val a = cipher.seal(byteArrayOf(1), dayAad(1))
        val b = cipher.seal(byteArrayOf(1), dayAad(1))
        assertNotEquals(a.toList(), b.toList())
    }

    @Test
    fun wrongAadFails() {
        val sealed = cipher.seal(byteArrayOf(1, 2, 3), dayAad(20_000))
        assertThrows(AEADBadTagException::class.java) { cipher.open(sealed, dayAad(20_001)) }
    }

    @Test
    fun tamperedFails() {
        for (i in listOf(0, 12, 14, 12 + 3 + 16 - 1)) { // nonce, ciphertext, tag
            val sealed = cipher.seal(byteArrayOf(1, 2, 3), dayAad(20_000))
            sealed[i] = (sealed[i].toInt() xor 1).toByte()
            assertThrows(AEADBadTagException::class.java) { cipher.open(sealed, dayAad(20_000)) }
        }
    }

    @Test
    fun truncatedFailsCleanly() {
        assertThrows(AEADBadTagException::class.java) { cipher.open(ByteArray(5), dayAad(1)) }
    }

    @Test
    fun differentInfoGivesDifferentKey() {
        val sealed = cipher.seal(byteArrayOf(9), dayAad(1))
        val other = BlockCipher(master, "openclue-settings-v1")
        assertThrows(AEADBadTagException::class.java) { other.open(sealed, dayAad(1)) }
    }

    @Test
    fun dayAadIsEightBytesBigEndian() {
        assertArrayEquals(byteArrayOf(0, 0, 0, 0, 0, 0, 1, 2), dayAad(258))
    }

    @Test
    fun hkdfMatchesRfc5869TestCase1() {
        val ikm = ByteArray(22) { 0x0b }
        val salt = ByteArray(13) { it.toByte() }
        val info = ByteArray(10) { (0xf0 + it).toByte() }
        val okm = hkdfSha256(ikm, info, 42, salt)
        assertEquals(
            "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865",
            okm.joinToString("") { "%02x".format(it) },
        )
    }

    @Test
    fun hkdfStringInfoDefaultsTo32Bytes() {
        assertEquals(32, hkdfSha256(master, "x").size)
    }
}
