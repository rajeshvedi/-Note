package com.palnote.poc

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_SIDE = 3000
private const val JPEG_QUALITY = 95

fun cleanCopyFolder(context: Context) = File(context.cacheDir, "clean-copies")

/**
 * Saves the photo as a new JPEG that holds only its pixels, and returns the file.
 * Decoding applies the photo's rotation, and saving again leaves out GPS, date and camera details.
 * The original is only read. Older copies are deleted.
 */
fun makeCleanCopy(context: Context, original: Uri): File {
    val source = ImageDecoder.createSource(context.contentResolver, original)
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val scale = MAX_SIDE.toFloat() / max(info.size.width, info.size.height)
        if (scale < 1) {
            decoder.setTargetSize(
                (info.size.width * scale).roundToInt().coerceAtLeast(1),
                (info.size.height * scale).roundToInt().coerceAtLeast(1),
            )
        }
    }

    val folder = cleanCopyFolder(context)
    folder.deleteRecursively()
    folder.mkdirs()
    val copy = File(folder, "${UUID.randomUUID()}.jpg")
    val saved = copy.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
    if (!saved) throw IOException("Could not save the clean copy")
    return copy
}

/** Lets the app chosen in the share sheet read one clean copy. Nothing can be written through it. */
class CleanCopyProvider : ContentProvider() {

    companion object {
        fun uriFor(copy: File): Uri = Uri.parse("content://com.palnote.poc.photos/${copy.name}")
    }

    override fun onCreate() = true

    override fun getType(uri: Uri) = "image/jpeg"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read only")
        return ParcelFileDescriptor.open(find(uri), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor {
        val copy = find(uri)
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val row = columns.map {
            when (it) {
                OpenableColumns.DISPLAY_NAME -> "photo.jpg"
                OpenableColumns.SIZE -> copy.length()
                else -> null
            }
        }
        return MatrixCursor(columns).apply { addRow(row) }
    }

    // Matching against the real file list means a crafted link cannot reach another file.
    private fun find(uri: Uri): File =
        cleanCopyFolder(context!!).listFiles()?.find { it.name == uri.lastPathSegment }
            ?: throw FileNotFoundException("No such photo")

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException()

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException()
}
