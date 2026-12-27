package com.palnote.diary.media

import java.io.DataInputStream
import java.io.File
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.DigestInputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

const val MAX_PHOTO_BYTES = 50L * 1024 * 1024

/** Kept free on the phone, so that the diary itself can always be saved. */
private const val SPARE_BYTES = 20L * 1024 * 1024
/** Marks the smallest copy, which lists show. */
const val SMALL = ".small"
private const val UNFINISHED = ".new"

enum class PhotoProblem { TOO_LARGE, NOT_A_PHOTO, NO_SPACE, UNREADABLE }

class PhotoException(val problem: PhotoProblem, cause: Throwable? = null) : IOException(problem.name, cause)

data class StoredPhoto(val name: String, val sizeBytes: Long, val sha256: String, val info: PhotoInfo)

/**
 * Encrypted originals in [folder]. A file is written once, checked, and never changed after that.
 * [previews] holds smaller encrypted copies, which can be made again.
 */
class PhotoStore(private val folder: File, private val previews: File, keyBytes: () -> ByteArray) {

    private val key by lazy { SecretKeySpec(keyBytes(), "AES") }

    /** Copies a photo into the diary and compares the copy with what was read. */
    fun add(source: InputStream): StoredPhoto {
        folder.mkdirs()
        val name = UUID.randomUUID().toString()
        val unfinished = File(folder, name + UNFINISHED)
        try {
            val digest = sha256()
            val size = DigestInputStream(source, digest).use { copy(it, unfinished) }
            val hash = digest.digest()
            if (!hash.contentEquals(hashOf(unfinished))) throw PhotoException(PhotoProblem.UNREADABLE)
            val info = readInfo { decrypt(unfinished) } ?: throw PhotoException(PhotoProblem.NOT_A_PHOTO)
            if (!unfinished.renameTo(File(folder, name))) throw PhotoException(PhotoProblem.NO_SPACE)
            return StoredPhoto(name, size, hash.toHex(), info)
        } catch (e: PhotoException) {
            throw e
        } catch (e: IOException) {
            // Reading problems are already named, so the phone could not write.
            throw PhotoException(PhotoProblem.NO_SPACE, e)
        } finally {
            unfinished.delete()
        }
    }

    fun open(name: String): InputStream = decrypt(File(folder, name))

    fun delete(name: String) {
        File(folder, name).delete()
        // All copies of a photo begin with its name.
        previews.listFiles { copy -> copy.name.startsWith(name) }?.forEach { it.delete() }
    }

    /** A photo of a backup, which is not in the diary until [acceptStaged]. What stays behind is deleted at a later start. */
    fun stage(name: String): OutputStream {
        folder.mkdirs()
        return object : FilterOutputStream(encrypt(File(folder, name + UNFINISHED))) {
            override fun write(bytes: ByteArray, offset: Int, length: Int) {
                if (folder.usableSpace < SPARE_BYTES) throw PhotoException(PhotoProblem.NO_SPACE)
                try {
                    out.write(bytes, offset, length)
                } catch (e: IOException) {
                    throw PhotoException(PhotoProblem.NO_SPACE, e)
                }
            }
        }
    }

    fun stagedHash(name: String): String = hashOf(File(folder, name + UNFINISHED)).toHex()

    fun acceptStaged(name: String) {
        if (!File(folder, name + UNFINISHED).renameTo(File(folder, name))) throw PhotoException(PhotoProblem.NO_SPACE)
    }

    fun discardStaged(name: String) {
        File(folder, name + UNFINISHED).delete()
    }

    /** For Delete all diary data. */
    fun deleteEverything() {
        folder.deleteRecursively()
        previews.deleteRecursively()
    }

    fun preview(name: String) = File(previews.apply { mkdirs() }, name)

    fun deleteUnfinished(before: Long) {
        folder.listFiles { file -> file.name.endsWith(UNFINISHED) && file.lastModified() < before }
            ?.forEach { it.delete() }
    }

    fun encrypt(file: File): OutputStream = EncryptingStream(file.outputStream().buffered(), key)

    fun decrypt(file: File): InputStream = DecryptingStream(file.inputStream().buffered(), key)

    private fun copy(source: InputStream, target: File): Long {
        var size = 0L
        encrypt(target).use { output ->
            val buffer = ByteArray(PART_SIZE)
            while (true) {
                val count = readOrFail(source, buffer)
                if (count < 0) return size
                size += count
                if (size > MAX_PHOTO_BYTES) throw PhotoException(PhotoProblem.TOO_LARGE)
                if (folder.usableSpace < SPARE_BYTES) throw PhotoException(PhotoProblem.NO_SPACE)
                output.write(buffer, 0, count)
            }
        }
    }

    private fun readOrFail(source: InputStream, buffer: ByteArray) =
        try {
            source.read(buffer)
        } catch (e: IOException) {
            throw PhotoException(PhotoProblem.UNREADABLE, e)
        }

    private fun hashOf(file: File): ByteArray {
        val digest = sha256()
        val buffer = ByteArray(PART_SIZE)
        DigestInputStream(decrypt(file), digest).use { while (it.read(buffer) >= 0) Unit }
        return digest.digest()
    }

    private fun sha256() = MessageDigest.getInstance("SHA-256")

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}

// The file is a random start of 7 bytes, then parts of 64 KB, each encrypted with AES-GCM and its own number.
// The number of the last part is marked, so a file that lost its end is not taken for a whole one.
private const val PART_SIZE = 64 * 1024
private const val START_SIZE = 7
private const val TAG_SIZE = 16

private fun partCipher(mode: Int, key: SecretKeySpec, start: ByteArray, number: Int, isLast: Boolean): Cipher {
    val nonce = ByteBuffer.allocate(12).put(start).putInt(number).put(if (isLast) 1 else 0).array()
    return Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, key, GCMParameterSpec(TAG_SIZE * 8, nonce)) }
}

/** How many bytes a photo or another part of [plainSize] takes when it is encrypted. */
fun encryptedSize(plainSize: Long) = START_SIZE + plainSize + TAG_SIZE * maxOf(1, (plainSize + PART_SIZE - 1) / PART_SIZE)

class EncryptingStream(target: OutputStream, private val key: SecretKeySpec) : FilterOutputStream(target) {

    private val start = ByteArray(START_SIZE).also { SecureRandom().nextBytes(it) }
    private val part = ByteArray(PART_SIZE)
    private var filled = 0
    private var number = 0
    private var closed = false

    init {
        target.write(start)
    }

    override fun write(byte: Int) = write(byteArrayOf(byte.toByte()), 0, 1)

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        var done = 0
        while (done < length) {
            if (filled == PART_SIZE) writePart(isLast = false)
            val count = minOf(length - done, PART_SIZE - filled)
            bytes.copyInto(part, filled, offset + done, offset + done + count)
            filled += count
            done += count
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        out.use { writePart(isLast = true) }
    }

    private fun writePart(isLast: Boolean) {
        out.write(partCipher(Cipher.ENCRYPT_MODE, key, start, number++, isLast).doFinal(part, 0, filled))
        filled = 0
    }
}

class DecryptingStream(source: InputStream, private val key: SecretKeySpec) : InputStream() {

    private val source = DataInputStream(source)
    private val start = ByteArray(START_SIZE).also { this.source.readFully(it) }
    private var next = readPart()
    private var part = ByteArray(0)
    private var position = 0
    private var number = 0

    override fun read(): Int {
        val one = ByteArray(1)
        return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 0xFF
    }

    override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        while (position == part.size) if (!openPart()) return -1
        val count = minOf(length, part.size - position)
        part.copyInto(bytes, offset, position, position + count)
        position += count
        return count
    }

    override fun available() = part.size - position

    override fun close() = source.close()

    private fun openPart(): Boolean {
        val encrypted = next ?: return false
        next = readPart()
        part = partCipher(Cipher.DECRYPT_MODE, key, start, number++, isLast = next == null).doFinal(encrypted)
        position = 0
        return true
    }

    private fun readPart(): ByteArray? {
        val buffer = ByteArray(PART_SIZE + TAG_SIZE)
        var count = 0
        while (count < buffer.size) {
            val read = source.read(buffer, count, buffer.size - count)
            if (read < 0) break
            count += read
        }
        return if (count == 0) null else buffer.copyOf(count)
    }
}
