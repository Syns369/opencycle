// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.crypto

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Wraps a small secret with a non-exportable AES-256-GCM key held in the
 * AndroidKeyStore (StrongBox when the device has one). Output: iv || ciphertext+tag.
 * Needs a device; not unit-tested.
 */
class KeyMissingException(message: String) : GeneralSecurityException(message)

class KeystoreWrap(private val alias: String = "opencycle_master_wrap") {
    private val transformation = "AES/GCM/NoPadding"

    fun wrap(secret: ByteArray): ByteArray {
        val c = Cipher.getInstance(transformation)
        c.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        return c.iv + c.doFinal(secret)
    }

    fun unwrap(wrapped: ByteArray): ByteArray {
        if (wrapped.size < NONCE_LEN + TAG_LEN) throw AEADBadTagException("wrapped data too short")
        val key = existingKey() ?: throw KeyMissingException("keystore key '$alias' is missing")
        val c = Cipher.getInstance(transformation)
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, wrapped, 0, NONCE_LEN))
        return c.doFinal(wrapped, NONCE_LEN, wrapped.size - NONCE_LEN)
    }

    private fun existingKey(): SecretKey? =
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.getKey(alias, null) as? SecretKey

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        existingKey()?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                return generate(strongBox = true)
            } catch (_: StrongBoxUnavailableException) {
                // fall through to the regular keystore
            } catch (_: ProviderException) {
                // fall through to the regular keystore
            }
        }
        return generate(strongBox = false)
    }

    private fun generate(strongBox: Boolean): SecretKey {
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .apply {
                if (strongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) setIsStrongBoxBacked(true)
            }
            .build()
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(spec)
        return kg.generateKey()
    }
}
