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
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val JPEG_QUALITY = 95

private fun folder(context: Context) = File(context.cacheDir, "clean-copies")

/**
 * Saves the photo as a new JPEG that holds only its pixels, and only the part that the page shows. The rotation is applied, and the place, date and camera
 * details are left out. The original is only read, and older copies are deleted.
 */
fun makeCleanCopy(context: Context, photo: MediaFile, crop: Crop?, reader: PhotoReader): File {
    val bitmap = reader.full(photo, crop) ?: throw IOException("The photo cannot be opened")
    folder(context).deleteRecursively()
    folder(context).mkdirs()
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
