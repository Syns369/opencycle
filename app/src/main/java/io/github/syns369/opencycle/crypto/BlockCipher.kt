// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.crypto

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal const val NONCE_LEN = 12
internal const val TAG_BITS = 128
internal const val TAG_LEN = TAG_BITS / 8

/**
 * AES-256-GCM under a key derived from [master] with HKDF-SHA256 and [info].
 * Sealed layout: nonce(12) || ciphertext || tag(16).
 */
class BlockCipher(master: ByteArray, info: String) {
    private val key = SecretKeySpec(hkdfSha256(master, info), "AES")
    private val random = SecureRandom()

    fun seal(plain: ByteArray, aad: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_LEN).also { random.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
        c.updateAAD(aad)
        return nonce + c.doFinal(plain)
    }

    /** @throws AEADBadTagException on wrong key, wrong [aad], tampering or truncation. */
    fun open(sealed: ByteArray, aad: ByteArray): ByteArray {
        if (sealed.size < NONCE_LEN + TAG_LEN) throw AEADBadTagException("sealed data too short")
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, sealed.copyOfRange(0, NONCE_LEN)))
        c.updateAAD(aad)
        return c.doFinal(sealed, NONCE_LEN, sealed.size - NONCE_LEN)
    }
}

/** Associated data binding a record to its day: 8 bytes big-endian. */
fun dayAad(epochDay: Long): ByteArray = ByteBuffer.allocate(8).putLong(epochDay).array()
