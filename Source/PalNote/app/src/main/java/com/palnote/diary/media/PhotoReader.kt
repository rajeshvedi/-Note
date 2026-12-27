package com.palnote.diary.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import com.palnote.diary.data.MediaFile
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

/** Longest side of the copy that is shown on a page, in pixels. */
const val PREVIEW_SIZE = 1280

/** Longest side of the copy that is shown full screen. */
const val FULL_SIZE = 3000

private val EXIF_TIME = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

/** [width] and [height] are as the photo is seen, after its rotation. */
data class PhotoInfo(val mimeType: String, val width: Int, val height: Int, val capturedAt: Long?)

/** Null when Android cannot show the file as a photo. */
fun readInfo(open: () -> InputStream): PhotoInfo? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open().use { BitmapFactory.decodeStream(it, null, bounds) }
    val mimeType = bounds.outMimeType ?: return null
    // The size alone can be read from a damaged file, so the photo is also opened once.
    decode(open, bounds, longestSide = 64) ?: return null
    val exif = open().use { ExifInterface(it) }
    val isSideways = exif.rotationDegrees % 180 != 0
    return PhotoInfo(
        mimeType = mimeType,
        width = if (isSideways) bounds.outHeight else bounds.outWidth,
        height = if (isSideways) bounds.outWidth else bounds.outHeight,
        capturedAt = capturedAt(exif),
    )
}

private fun capturedAt(exif: ExifInterface): Long? {
    val text = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: return null
    return try {
        val time = LocalDateTime.parse(text.trim(), EXIF_TIME)
        val offset = exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL)?.let { ZoneOffset.of(it.trim()) }
        time.atZone(offset ?: ZoneId.systemDefault()).toInstant().toEpochMilli()
    } catch (_: DateTimeException) {
        null
    }
}

fun MediaFile.capturedDay() = capturedAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }

/** Opens photos for the screen, turned the right way up. */
class PhotoReader(private val store: PhotoStore) {

    fun preview(photo: MediaFile): Bitmap? {
        val file = store.preview(photo.path)
        if (file.exists()) store.decrypt(file).use { BitmapFactory.decodeStream(it) }?.let { return it }
        val bitmap = read(photo, PREVIEW_SIZE) ?: return null
        keepPreview(bitmap, file)
        return bitmap
    }

    private fun keepPreview(bitmap: Bitmap, file: File) {
        val unfinished = store.preview("${file.name}.${UUID.randomUUID()}")
        try {
            store.encrypt(unfinished).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            unfinished.renameTo(file)
        } catch (_: IOException) {
            // The phone is full. The photo is shown all the same, and its preview is made another time.
            unfinished.delete()
        }
    }

    fun full(photo: MediaFile): Bitmap? = read(photo, FULL_SIZE)

    private fun read(photo: MediaFile, longestSide: Int): Bitmap? {
        val open = { store.open(photo.path) }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        val bitmap = decode(open, bounds, longestSide) ?: return null
        val exif = open().use { ExifInterface(it) }
        val matrix = Matrix().apply {
            if (exif.isFlipped) postScale(-1f, 1f)
            postRotate(exif.rotationDegrees.toFloat())
        }
        return if (matrix.isIdentity) bitmap
        else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

private fun decode(open: () -> InputStream, bounds: BitmapFactory.Options, longestSide: Int): Bitmap? {
    val side = maxOf(bounds.outWidth, bounds.outHeight)
    if (side <= 0) return null
    val options = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (side / (inSampleSize * 2) >= longestSide) inSampleSize *= 2
    }
    val bitmap = open().use { BitmapFactory.decodeStream(it, null, options) } ?: return null
    val scale = longestSide.toFloat() / maxOf(bitmap.width, bitmap.height)
    if (scale >= 1f) return bitmap
    return bitmap.scale((bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1))
}
