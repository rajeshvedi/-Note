package com.palnote.poc

import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Random

private const val IMAGES_PER_PAGE = 2
private const val BMP_HEADER_SIZE = 54

fun databaseFile(diary: File) = File(diary, "diary.db")

fun imagesFolder(diary: File) = File(diary, "images")

fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

/**
 * A made-up diary that is the same on every phone, so a restored copy can be compared exactly.
 * The pictures are uncompressed BMP files, because JPEG files differ between Android versions.
 */
class TestDiary(val pageCount: Int = 50, private val imageSide: Int = 408) {

    val imageCount = pageCount * IMAGES_PER_PAGE

    data class Match(val pages: Int, val images: Int)

    fun make(diary: File) {
        diary.deleteRecursively()
        imagesFolder(diary).mkdirs()
        SQLiteDatabase.openOrCreateDatabase(databaseFile(diary), null).use { db ->
            db.execSQL("CREATE TABLE pages (id INTEGER PRIMARY KEY, title TEXT NOT NULL, note TEXT NOT NULL)")
            db.execSQL(
                "CREATE TABLE images (page_id INTEGER NOT NULL, position INTEGER NOT NULL, " +
                    "file_name TEXT NOT NULL, PRIMARY KEY (page_id, position))",
            )
            for (page in 1..pageCount) {
                db.execSQL("INSERT INTO pages VALUES (?, ?, ?)", arrayOf<Any>(page, title(page), note(page)))
                for (position in 1..IMAGES_PER_PAGE) {
                    val temporary = File(diary, "new.bmp")
                    temporary.writeBytes(image(page, position))
                    val name = "${sha256(temporary)}.bmp"
                    check(temporary.renameTo(File(imagesFolder(diary), name)))
                    db.execSQL("INSERT INTO images VALUES (?, ?, ?)", arrayOf<Any>(page, position, name))
                }
            }
        }
    }

    /** Counts the pages and pictures that are exactly as [make] creates them. */
    fun compare(diary: File): Match {
        if (!databaseFile(diary).exists()) return Match(0, 0)
        var pages = 0
        var images = 0
        SQLiteDatabase.openDatabase(databaseFile(diary).path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            for (page in 1..pageCount) {
                db.rawQuery("SELECT title, note FROM pages WHERE id = ?", arrayOf("$page")).use {
                    if (it.moveToFirst() && it.getString(0) == title(page) && it.getString(1) == note(page)) pages++
                }
                for (position in 1..IMAGES_PER_PAGE) {
                    db.rawQuery(
                        "SELECT file_name FROM images WHERE page_id = ? AND position = ?",
                        arrayOf("$page", "$position"),
                    ).use {
                        if (it.moveToFirst()) {
                            val file = File(imagesFolder(diary), it.getString(0))
                            if (file.exists() && file.readBytes().contentEquals(image(page, position))) images++
                        }
                    }
                }
            }
        }
        return Match(pages, images)
    }

    private fun title(page: Int) = "Page $page - पन्ना $page"

    private fun note(page: Int) = "Test note $page. यह परीक्षण के लिए लिखा गया नोट है।\nIt has two lines."

    private fun image(page: Int, position: Int): ByteArray {
        val rowSize = (imageSide * 3 + 3) / 4 * 4
        val pixels = ByteArray(rowSize * imageSide)
        Random(page * 10L + position).nextBytes(pixels)
        return ByteBuffer.allocate(BMP_HEADER_SIZE + pixels.size).order(ByteOrder.LITTLE_ENDIAN)
            .put('B'.code.toByte()).put('M'.code.toByte())
            .putInt(BMP_HEADER_SIZE + pixels.size).putInt(0).putInt(BMP_HEADER_SIZE)
            .putInt(40).putInt(imageSide).putInt(imageSide)
            .putShort(1).putShort(24).putInt(0).putInt(pixels.size)
            .putInt(2835).putInt(2835).putInt(0).putInt(0)
            .put(pixels)
            .array()
    }
}
