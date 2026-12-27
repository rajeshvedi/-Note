package com.palnote.diary.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE = "AndroidKeyStore"
private const val CIPHER = "AES/GCM/NoPadding"
private const val IV_SIZE = 12
private const val TAG_BITS = 128
private const val KEY_SIZE = 32

fun photoKeys(context: Context) = DiaryKeys(context, File(context.noBackupFilesDir, "photos.key"), "photos")

/**
 * A random key for the diary database or for the photos. It is stored in [file], encrypted with a key that never
 * leaves the phone's Android Keystore. That key is not tied to fingerprints, so changing them does not lose the diary.
 */
class DiaryKeys(
    context: Context,
    private val file: File = File(context.noBackupFilesDir, "diary.key"),
    private val keystoreAlias: String = "diary",
) {

    /** The key in the form that SQLCipher uses as it is, without its slow password step. */
    fun databaseKey(): ByteArray =
        "x'${key().joinToString("") { "%02x".format(it) }}'".toByteArray()

    val exists get() = file.exists()

    @Synchronized
    fun key(): ByteArray =
        if (file.exists()) decrypt(file.readBytes()) else ByteArray(KEY_SIZE).also { SecureRandom().nextBytes(it) }.also(::save)

    /** Keeps [key] from now on. */
    @Synchronized
    fun save(key: ByteArray) {
        // Written under another name first, so a stop halfway cannot leave a damaged key file.
        val temporary = File(file.path + ".new")
        temporary.writeBytes(encrypt(key))
        check(temporary.renameTo(file)) { "The diary key could not be saved" }
    }

    fun delete() {
        file.delete()
    }

    private fun keystoreKey() =
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.getKey(keystoreAlias, null) as SecretKey?

    private fun newKeystoreKey(): SecretKey {
        val purpose = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(keystoreAlias, purpose)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }

    private fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.ENCRYPT_MODE, keystoreKey() ?: newKeystoreKey()) }
        return cipher.iv + cipher.doFinal(plain)
    }

    private fun decrypt(encrypted: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(TAG_BITS, encrypted, 0, IV_SIZE))
        return cipher.doFinal(encrypted, IV_SIZE, encrypted.size - IV_SIZE)
    }
}
