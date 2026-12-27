package com.palnote.poc

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Locale
import java.util.Random
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import net.zetetic.database.sqlcipher.SQLiteDatabase

private const val KEYSTORE = "AndroidKeyStore"
private const val CIPHER = "AES/GCM/NoPadding"
private const val IV_SIZE = 12
private const val TAG_BITS = 128
private const val KEY_SIZE = 32

class Page(val id: Long, val day: String, val note: String)

/**
 * An encrypted diary in [folder]. Random keys protect the database and the photos.
 * They are stored encrypted with a key that never leaves the phone's Android Keystore.
 */
class SecureDiary(private val folder: File, private val keystoreAlias: String = "poc-diary") {

    private val databaseFile = File(folder, "diary.db")
    private val keysFile = File(folder, "keys")

    /** The first half opens the database, the second half the photos. */
    private val keys by lazy { if (keysFile.exists()) loadKeys() else createKeys() }

    val exists get() = databaseFile.exists()

    init {
        System.loadLibrary("sqlcipher")
        folder.mkdirs()
    }

    fun open(): SQLiteDatabase {
        // This form gives SQLCipher the key itself, so it skips its slow password step.
        val rawKey = "x'" + keys.copyOf(KEY_SIZE).joinToString("") { "%02x".format(it) } + "'"
        val db = SQLiteDatabase.openOrCreateDatabase(databaseFile, rawKey, null, null)
        db.execSQL("CREATE TABLE IF NOT EXISTS pages (id INTEGER PRIMARY KEY, day TEXT NOT NULL, note TEXT NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS pages_by_day ON pages (day)")
        db.execSQL(
            "CREATE VIRTUAL TABLE IF NOT EXISTS page_search USING fts5(note, content='', tokenize=\"$SEARCH_TOKENIZER\")",
        )
        return db
    }

    fun addPage(db: SQLiteDatabase, id: Long, day: String, note: String) {
        db.execSQL("INSERT INTO pages VALUES (?, ?, ?)", arrayOf<Any>(id, day, note))
        db.execSQL("INSERT INTO page_search (rowid, note) VALUES (?, ?)", arrayOf<Any>(id, normalizeForSearch(note)))
    }

    /** Replaces the diary with made-up pages, the same ones every time. */
    fun fill(pageCount: Int) {
        folder.listFiles()?.filter { it.name.startsWith(databaseFile.name) }?.forEach { it.delete() }
        val random = Random(1)
        open().use { db ->
            db.beginTransaction()
            try {
                for (id in 1L..pageCount) {
                    val day = "%04d-%02d-%02d".format(Locale.ROOT, 2000 + id / 336, id / 28 % 12 + 1, id % 28 + 1)
                    val note = List(60) { WORDS[random.nextInt(WORDS.size)] }.joinToString(" ")
                    addPage(db, id, day, "Page $id. $note")
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun newest(db: SQLiteDatabase, limit: Int = 50) =
        pages(db, "SELECT id, day, note FROM pages ORDER BY day DESC, id DESC LIMIT $limit")

    fun search(db: SQLiteDatabase, input: String, limit: Int = 50): List<Page> {
        val query = searchQuery(input) ?: return emptyList()
        return pages(
            db,
            "SELECT id, day, note FROM pages WHERE id IN (SELECT rowid FROM page_search WHERE page_search MATCH ?) " +
                "ORDER BY day DESC, id DESC LIMIT $limit",
            query,
        )
    }

    private fun pages(db: SQLiteDatabase, sql: String, vararg values: String): List<Page> =
        db.rawQuery(sql, values).use { cursor ->
            List(cursor.count) {
                cursor.moveToPosition(it)
                Page(cursor.getLong(0), cursor.getString(1), cursor.getString(2))
            }
        }

    fun savePhoto(photo: ByteArray): File =
        File(folder, "${UUID.randomUUID()}.photo").apply { writeBytes(encrypt(photo, photoKey())) }

    fun readPhoto(file: File): ByteArray = decrypt(file.readBytes(), photoKey())

    private fun photoKey() = SecretKeySpec(keys, KEY_SIZE, KEY_SIZE, "AES")

    private fun createKeys(): ByteArray {
        // The key is not tied to fingerprints, so adding or removing one does not lose the diary.
        val purpose = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(keystoreAlias, purpose)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
        val newKeys = ByteArray(2 * KEY_SIZE).also { SecureRandom().nextBytes(it) }
        keysFile.writeBytes(encrypt(newKeys, keystoreKey()))
        return newKeys
    }

    private fun loadKeys() = decrypt(keysFile.readBytes(), keystoreKey())

    private fun keystoreKey() =
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.getKey(keystoreAlias, null) as SecretKey

    private fun encrypt(plain: ByteArray, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.ENCRYPT_MODE, key) }
        return cipher.iv + cipher.doFinal(plain)
    }

    private fun decrypt(encrypted: ByteArray, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, encrypted, 0, IV_SIZE))
        return cipher.doFinal(encrypted, IV_SIZE, encrypted.size - IV_SIZE)
    }

    private companion object {
        val WORDS = (
            "आज कल सुबह शाम घर परिवार माँ पिताजी बहन भाई दोस्त यात्रा पहाड़ नदी समुद्र बारिश धूप खाना चाय मिठाई त्योहार " +
                "दिवाली होली जन्मदिन शादी स्कूल किताब कहानी गाना फिल्म बाज़ार मंदिर हिन्दी सम्बन्ध ज़िंदगी ख़ुशी याद फोटो सुंदर लंबा " +
                "today morning evening family friend travel mountain river rain sunny lunch tea sweets festival birthday " +
                "wedding school book story song film market temple photo beautiful happy memory garden train station"
            ).split(" ")
    }
}
