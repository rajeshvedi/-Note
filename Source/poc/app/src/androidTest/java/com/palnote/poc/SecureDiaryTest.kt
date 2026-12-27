package com.palnote.poc

import android.database.sqlite.SQLiteException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.GeneralSecurityException
import java.util.Random
import net.zetetic.database.sqlcipher.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val SECRET = "A secret note"
private const val HINDI_SECRET = "एक गुप्त बात"

@RunWith(AndroidJUnit4::class)
class SecureDiaryTest {

    private val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "secure-test")
    private val photo = "A readable photo header".toByteArray() + ByteArray(100_000).also { Random(1).nextBytes(it) }

    @Before
    @After
    fun deleteDiary() {
        folder.deleteRecursively()
    }

    @Test
    fun filesHoldNothingReadable() {
        writeNotes()
        diary().savePhoto(photo)

        val files = folder.walk().filter { it.isFile }.toList()
        assertTrue(files.size >= 3)
        for (file in files) {
            val text = String(file.readBytes(), Charsets.ISO_8859_1)
            for (readable in listOf(SECRET, "secret", HINDI_SECRET, "गुप्त", "SQLite format", "A readable photo header")) {
                val bytes = String(readable.toByteArray(), Charsets.ISO_8859_1)
                assertFalse("${file.name} contains $readable", text.contains(bytes))
            }
        }
    }

    @Test
    fun diaryOpensAgainAfterRestart() {
        writeNotes()

        val restarted = diary()

        assertEquals(setOf(SECRET, HINDI_SECRET), restarted.open().use { db -> restarted.newest(db).map { it.note }.toSet() })
    }

    @Test
    fun wrongKeyDoesNotOpenTheDatabase() {
        writeNotes()
        val wrongKey = "x'" + "00".repeat(32) + "'"

        assertThrows(SQLiteException::class.java) {
            SQLiteDatabase.openDatabase(
                File(folder, "diary.db").path, wrongKey, null, SQLiteDatabase.OPEN_READWRITE, null, null,
            ).use { db -> db.rawQuery("SELECT count(*) FROM pages", null).use { it.moveToFirst() } }
        }
    }

    @Test
    fun photoComesBackIdentical() {
        val file = diary().savePhoto(photo)

        assertArrayEquals(photo, diary().readPhoto(file))
    }

    @Test
    fun changedPhotoIsRefused() {
        val file = diary().savePhoto(photo)
        val bytes = file.readBytes()
        bytes[bytes.size / 2] = (bytes[bytes.size / 2] + 1).toByte()
        file.writeBytes(bytes)

        assertThrows(GeneralSecurityException::class.java) { diary().readPhoto(file) }
    }

    @Test
    fun manyPagesCanBeListedAndSearched() {
        val diary = diary()
        diary.fill(1000)

        diary.open().use { db ->
            assertEquals(50, diary.newest(db).size)
            assertEquals(listOf(500L), diary.search(db, "Page 500").map { it.id })
            assertTrue(diary.search(db, "हिंदी").isNotEmpty())
        }
    }

    private fun diary() = SecureDiary(folder, "poc-secure-test")

    private fun writeNotes() {
        val diary = diary()
        diary.open().use { db ->
            diary.addPage(db, 1, "2026-01-01", SECRET)
            diary.addPage(db, 2, "2026-01-02", HINDI_SECRET)
        }
    }
}
