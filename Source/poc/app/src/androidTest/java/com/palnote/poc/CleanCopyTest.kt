package com.palnote.poc

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CleanCopyTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var original: File

    /** A 400 x 200 photo, left half red and right half blue, taken with the phone on its side. */
    @Before
    fun createOriginal() {
        original = File.createTempFile("original", ".jpg", context.cacheDir)
        val bitmap = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLUE)
        canvas.drawRect(0f, 0f, 200f, 200f, Paint().apply { color = Color.RED })
        original.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }

        ExifInterface(original.path).apply {
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "23/1,15/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "77/1,24/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "E")
            setAttribute(ExifInterface.TAG_MODEL, "Test camera")
            setAttribute(ExifInterface.TAG_DATETIME, "2026:12:27 10:00:00")
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
    }

    @After
    fun deleteFiles() {
        original.delete()
        cleanCopyFolder(context).deleteRecursively()
    }

    @Test
    fun copyHasNoLocationOrOtherDetails() {
        assertTrue("The test photo must have a location", hasLocation(original))

        val copy = makeCleanCopy(context, Uri.fromFile(original))

        assertFalse(hasLocation(copy))
        val details = ExifInterface(copy.path)
        assertNull(details.getAttribute(ExifInterface.TAG_MODEL))
        assertNull(details.getAttribute(ExifInterface.TAG_DATETIME))
        val bytes = String(copy.readBytes(), Charsets.ISO_8859_1)
        assertFalse("Exif block found", bytes.contains("Exif\u0000\u0000"))
        assertFalse("XMP block found", bytes.contains("http://ns.adobe.com/xap"))
    }

    @Test
    fun originalIsUnchanged() {
        val before = sha256(original)

        makeCleanCopy(context, Uri.fromFile(original))

        assertArrayEquals(before, sha256(original))
    }

    @Test
    fun copyIsTurnedTheRightWayUp() {
        val copy = BitmapFactory.decodeFile(makeCleanCopy(context, Uri.fromFile(original)).path)

        assertEquals(200, copy.width)
        assertEquals(400, copy.height)
        assertTrue("Top must be red", Color.red(copy.getPixel(100, 50)) > 200)
        assertTrue("Bottom must be blue", Color.blue(copy.getPixel(100, 350)) > 200)
    }

    @Test
    fun linkGivesTheCopyReadOnly() {
        val copy = makeCleanCopy(context, Uri.fromFile(original))
        val link = CleanCopyProvider.uriFor(copy)

        val received = context.contentResolver.openInputStream(link)!!.use { it.readBytes() }

        assertArrayEquals(copy.readBytes(), received)
        assertThrows(FileNotFoundException::class.java) {
            context.contentResolver.openFileDescriptor(link, "rw")
        }
        assertThrows(FileNotFoundException::class.java) {
            context.contentResolver.openInputStream(Uri.parse("content://com.palnote.poc.photos/..%2F${original.name}"))
        }
    }

    private fun hasLocation(file: File) = ExifInterface(file.path).getLatLong(FloatArray(2))

    private fun sha256(file: File) = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
}
