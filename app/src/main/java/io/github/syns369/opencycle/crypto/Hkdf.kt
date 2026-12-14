// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.crypto

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private const val HASH_LEN = 32

/** HKDF-SHA256 (RFC 5869) with a 32-zero-byte salt, info given as text. */
fun hkdfSha256(ikm: ByteArray, info: String, length: Int = 32): ByteArray =
    hkdfSha256(ikm, info.toByteArray(Charsets.UTF_8), length)

/** The salt is a parameter only so the RFC 5869 vectors can be checked. */
internal fun hkdfSha256(
    ikm: ByteArray,
    info: ByteArray,
    length: Int,
    salt: ByteArray = ByteArray(HASH_LEN),
): ByteArray {
    require(length in 1..255 * HASH_LEN) { "bad HKDF length" }
    val prk = hmac(salt, ikm)
    val out = ByteArray(length)
    var t = ByteArray(0)
    var pos = 0
    var counter = 1
    while (pos < length) {
        t = hmac(prk, t + info + byteArrayOf(counter.toByte()))
        val n = minOf(HASH_LEN, length - pos)
        t.copyInto(out, pos, 0, n)
        pos += n
        counter++
    }
    return out
}

private fun hmac(key: ByteArray, data: ByteArray): ByteArray {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(key, "HmacSHA256"))
    return mac.doFinal(data)
}
