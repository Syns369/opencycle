// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.crypto

import java.security.SecureRandom
import java.text.Normalizer
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object Phrase {
    const val WORD_COUNT = 6

    // whitespace, commas, hyphen-minus, U+2010..U+2014 dashes, U+2212 minus
    private val SEPARATORS = Regex("[\\s,\\-\u2010-\u2014\u2212]+")

    /** Six words, each drawn uniformly (and independently) from [words]. */
    fun generate(words: List<String>, random: SecureRandom = SecureRandom()): List<String> =
        List(WORD_COUNT) { words[random.nextInt(words.size)] }

    /** NFKD, no combining marks, lowercase, split on whitespace/commas/hyphens, one space. */
    fun normalize(input: String): String =
        Normalizer.normalize(input, Normalizer.Form.NFKD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .replace("\u0153", "oe")
            .replace("\u00e6", "ae")
            .replace("\u00df", "ss")
            .split(SEPARATORS)
            .filter { it.isNotEmpty() }
            .joinToString(" ")

    /** PBKDF2WithHmacSHA256 over the already-normalized phrase, 256 bits. */
    fun deriveKey(normalized: String, salt: ByteArray, iterations: Int = 600_000): ByteArray {
        val spec = PBEKeySpec(normalized.toCharArray(), salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
