package com.palnote.diary.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.palnote.diary.data.Crop
import com.palnote.diary.data.MediaFile
import com.palnote.diary.media.PhotoReader
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val JPEG_QUALITY = 95

private fun folder(context: Context) = File(context.cacheDir, "clean-copies")

/**
 * Saves each photo as a new JPEG that holds only its pixels, and only the part that the page shows. The rotation is applied, and the place, date and camera
 * details are left out. The originals are only read, and older copies are deleted.
 */
fun makeCleanCopies(context: Context, photos: List<MediaFile>, crops: Map<String, Crop>, reader: PhotoReader): List<File> {
    folder(context).deleteRecursively()
    folder(context).mkdirs()
    return photos.map { save(context, reader.full(it, crops[it.id]) ?: throw IOException("The photo cannot be opened")) }
}

fun makeCleanCopy(context: Context, photo: MediaFile, crop: Crop?, reader: PhotoReader): File =
    makeCleanCopies(context, listOf(photo), listOfNotNull(crop).associateBy { photo.id }, reader).single()

/** Null when a photo cannot be read or the copy cannot be saved. */
fun <T : Any> makeCopyOrNull(make: () -> T): T? =
    try {
        make()
    } catch (_: IOException) {
        null
    } catch (_: GeneralSecurityException) {
        null
    }

private fun save(context: Context, bitmap: Bitmap): File {
    val copy = File(folder(context), "${UUID.randomUUID()}.jpg")
    val isSaved = copy.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
    if (!isSaved) throw IOException("The copy cannot be saved")
    return copy
}

fun cleanCopy(context: Context, name: String) = File(folder(context), name)

/** The link lets one app read this copy, and nothing else of the diary. */
fun linkTo(context: Context, copy: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.camera", copy)

/** The AI app may still read a new copy, so only older ones are deleted. */
fun deleteOldCleanCopies(context: Context) {
    val yesterday = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
    folder(context).listFiles { copy -> copy.lastModified() < yesterday }?.forEach { it.delete() }
}
