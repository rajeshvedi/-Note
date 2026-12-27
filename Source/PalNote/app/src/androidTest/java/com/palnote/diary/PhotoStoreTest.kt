package com.palnote.diary

import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.SyncFields
import com.palnote.diary.media.capturedDay
import com.palnote.diary.media.FULL_SIZE
import com.palnote.diary.media.MAX_PHOTO_BYTES
import com.palnote.diary.media.PhotoException
import com.palnote.diary.media.PhotoProblem
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.PhotoStore
import com.palnote.diary.media.StoredPhoto
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.time.LocalDate
import kotlin.random.Random
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhotoStoreTest {

    private val files = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "test-photos")
    private val folder = File(files, "photos")
    private val store = PhotoStore(folder, File(files, "previews")) { ByteArray(32) { it.toByte() } }

    @Before
    @After
    fun deleteFiles() {
        files.deleteRecursively()
        folder.mkdirs()
    }

    @Test
    fun theOriginalIsUnchanged() {
        val original = testPhoto(1)

        val stored = store.add(original.inputStream())

        assertArrayEquals(original, store.open(stored.name).readBytes())
        assertEquals(sha256(original), stored.sha256)
        assertEquals(original.size.toLong(), stored.sizeBytes)
        assertEquals("image/jpeg", stored.info.mimeType)
        assertEquals(400 to 300, stored.info.width to stored.info.height)
    }

    @Test
    fun theFileShowsNothingOfThePhoto() {
        val original = testPhoto(1)
        val stored = store.add(original.inputStream())
        val photo = mediaFile(stored)
        PhotoReader(store).preview(photo)

        for (file in listOf(File(folder, stored.name), store.preview(stored.name))) {
            val content = file.readBytes().toString(Charsets.ISO_8859_1)
            assertTrue(file.exists())
            assertFalse(content.contains("JFIF"))
            assertFalse(content.contains(original.copyOfRange(100, 130).toString(Charsets.ISO_8859_1)))
        }
    }

    @Test
    fun encryptionWorksForEverySize() {
        val part = 64 * 1024
        for (size in listOf(0, 1, part - 1, part, part + 1, 3 * part, 3 * part + 7)) {
            val content = Random(size).nextBytes(size)
            val file = File(files, "size")
            store.encrypt(file).use { it.write(content) }

            assertArrayEquals("$size bytes", content, store.decrypt(file).use { it.readBytes() })
        }
    }

    @Test
    fun aChangedOrShortenedFileIsRefused() {
        val file = File(files, "changed")
        store.encrypt(file).use { it.write(Random(1).nextBytes(200_000)) }
        val encrypted = file.readBytes()

        file.writeBytes(encrypted.copyOf().also { it[70_000] = (it[70_000] + 1).toByte() })
        assertThrows(Exception::class.java) { store.decrypt(file).use { it.readBytes() } }

        file.writeBytes(encrypted.copyOf(7 + 2 * (64 * 1024 + 16)))
        assertThrows(Exception::class.java) { store.decrypt(file).use { it.readBytes() } }
    }

    @Test
    fun filesThatCannotBeUsedLeaveNothingBehind() {
        assertProblem(PhotoProblem.NOT_A_PHOTO, "This is text".byteInputStream())
        assertProblem(PhotoProblem.NOT_A_PHOTO, ByteArray(0).inputStream())
        assertProblem(PhotoProblem.NOT_A_PHOTO, testPhoto(1).copyOf(300).inputStream())
        assertProblem(PhotoProblem.TOO_LARGE, Zeros(MAX_PHOTO_BYTES + 1))
        assertProblem(PhotoProblem.UNREADABLE, object : InputStream() {
            override fun read(): Int = throw IOException("card removed")
        })
    }

    @Test
    fun theDayAndRotationOfThePhotoAreRead() {
        val file = File(files, "sideways.jpg").apply { writeBytes(testPhoto(1)) }
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2025:03:09 23:55:00")
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val stored = store.add(file.inputStream())
        val photo = mediaFile(stored)
        val shown = PhotoReader(store).preview(photo)!!

        assertEquals(LocalDate.of(2025, 3, 9), photo.capturedDay())
        assertEquals(300 to 400, photo.width to photo.height)
        assertEquals(300 to 400, shown.width to shown.height)
        assertArrayEquals(file.readBytes(), store.open(stored.name).readBytes())
    }

    @Test
    fun aLargePhotoIsShownSmaller() {
        val photo = mediaFile(store.add(testPhoto(2, width = 6000, height = 4000).inputStream()))

        val shown = PhotoReader(store).full(photo)!!

        assertEquals(FULL_SIZE to FULL_SIZE * 2 / 3, shown.width to shown.height)
        assertTrue(Color.alpha(shown.getPixel(10, 100)) == 255)
    }

    private fun assertProblem(problem: PhotoProblem, source: InputStream) {
        val error = assertThrows(PhotoException::class.java) { store.add(source) }
        assertEquals(problem, error.problem)
        assertEquals(emptyList<String>(), folder.list().orEmpty().toList())
    }

    private fun mediaFile(stored: StoredPhoto) = MediaFile(
        "1", stored.name, stored.info.mimeType, stored.sizeBytes, stored.sha256, stored.info.width, stored.info.height,
        stored.info.capturedAt, SyncFields(1, 1, 1, "phone"),
    )

    private fun sha256(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private class Zeros(private var left: Long) : InputStream() {
        override fun read(): Int = if (left-- > 0) 0 else -1
        override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
            if (left <= 0) return -1
            val count = minOf(length.toLong(), left).toInt()
            left -= count
            return count
        }
    }
}
