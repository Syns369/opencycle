// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import io.github.syns369.opencycle.backup.PhraseEnvelope

/** Storage encoding of the phrase envelope: version, salt len, salt, iterations, wrapped len, wrapped. */
object EnvelopeCodec {
    private const val VERSION = 1

    fun encode(e: PhraseEnvelope): ByteArray {
        val bo = ByteArrayOutputStream()
        DataOutputStream(bo).use {
            it.writeByte(VERSION)
            it.writeInt(e.salt.size); it.write(e.salt)
            it.writeInt(e.iterations)
            it.writeInt(e.wrappedMaster.size); it.write(e.wrappedMaster)
        }
        return bo.toByteArray()
    }

    /** @throws IllegalArgumentException on any malformed input. */
    fun decode(b: ByteArray): PhraseEnvelope {
        try {
            val d = DataInputStream(ByteArrayInputStream(b))
            require(d.readUnsignedByte() == VERSION) { "unknown envelope version" }
            val salt = ByteArray(d.readInt().also { require(it in 0..1024) }).also { d.readFully(it) }
            val iterations = d.readInt()
            require(iterations in 1..10_000_000) { "iterations out of range" }
            val wrapped = ByteArray(d.readInt().also { require(it in 0..1024) }).also { d.readFully(it) }
            return PhraseEnvelope(salt, iterations, wrapped)
        } catch (e: EOFException) {
            throw IllegalArgumentException("truncated envelope", e)
        }
    }
}
