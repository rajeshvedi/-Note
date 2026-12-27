package com.palnote.diary.backup

import com.palnote.diary.media.DecryptingStream
import com.palnote.diary.media.EncryptingStream
import com.palnote.diary.media.encryptedSize
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private const val SECRET_SIZE = 16
private const val GROUP = 4

/** Letters and digits that are hard to confuse on paper: no I, L, O or U. */
private const val SIGNS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
private const val BITS = 5

/**
 * Opens an encrypted backup on any phone. The user keeps it, because पलNote has no server that could help when it is
 * lost.
 */
class RecoveryKey private constructor(val secret: ByteArray) {

    private val contentKey = SecretKeySpec(derive("content"), "AES")
    private val nameKey = SecretKeySpec(derive("names"), "HmacSHA256")

    /** Shows whether a backup belongs to this key, and gives nothing of the key away. */
    val id = derive("id").copyOf(8).toHex()

    /** As the user reads and writes it: seven groups of four signs. The last two signs find typing mistakes. */
    val text: String get() = (encode(secret) + checkSigns(secret)).chunked(GROUP).joinToString("-")

    fun encrypt(target: OutputStream): OutputStream = EncryptingStream(target, contentKey)

    fun decrypt(source: InputStream): InputStream = DecryptingStream(source, contentKey)

    fun sizeOf(plainSize: Long) = encryptedSize(plainSize)

    /** A name in the cloud that does not say which photo it is. */
    fun nameOf(sha256: String) = Mac.getInstance("HmacSHA256").apply { init(nameKey) }.doFinal(sha256.toByteArray()).toHex()

    private fun derive(purpose: String) =
        Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(secret, "HmacSHA256")) }.doFinal("PalNote $purpose".toByteArray())

    companion object {
        fun create() = RecoveryKey(ByteArray(SECRET_SIZE).also { SecureRandom().nextBytes(it) })

        fun from(secret: ByteArray): RecoveryKey {
            require(secret.size == SECRET_SIZE)
            return RecoveryKey(secret)
        }

        /** Null when something was typed wrongly. Spaces, small letters and signs that look alike do not matter. */
        fun read(typed: String): RecoveryKey? {
            val signs = typed.uppercase().replace('O', '0').replace('I', '1').replace('L', '1').filter { it.isLetterOrDigit() }
            val checkSize = 2
            if (signs.length != encodedSize + checkSize || signs.any { it !in SIGNS }) return null
            val secret = decode(signs.dropLast(checkSize))
            return if (checkSigns(secret) == signs.takeLast(checkSize)) RecoveryKey(secret) else null
        }

        private const val encodedSize = (SECRET_SIZE * 8 + BITS - 1) / BITS

        private fun checkSigns(secret: ByteArray) =
            encode(MessageDigest.getInstance("SHA-256").digest(secret).copyOf(2)).take(2)

        private fun encode(bytes: ByteArray): String {
            val bits = bytes.joinToString("") { (it.toInt() and 0xFF).toString(2).padStart(8, '0') }
            return bits.chunked(BITS).joinToString("") { SIGNS[it.padEnd(BITS, '0').toInt(2)].toString() }
        }

        private fun decode(signs: String): ByteArray {
            val bits = signs.map { SIGNS.indexOf(it).toString(2).padStart(BITS, '0') }.joinToString("")
            return ByteArray(SECRET_SIZE) { bits.substring(it * 8, it * 8 + 8).toInt(2).toByte() }
        }
    }
}

