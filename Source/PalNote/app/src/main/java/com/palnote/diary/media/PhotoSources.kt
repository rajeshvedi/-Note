package com.palnote.diary.media

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.util.concurrent.TimeUnit

/** More than fit on a page, because the rest can go on new pages. */
private const val MOST_AT_ONCE = 20

class PhotoSources(val camera: () -> Unit, val gallery: () -> Unit, val file: () -> Unit)

/**
 * Asks the phone's own apps for photos, so पलNote needs no permission. [onPhotos] is not called when the user
 * goes back without choosing. [onNoApp] is called when the phone has no app for it.
 */
@Composable
fun rememberPhotoSources(onPhotos: (List<Uri>) -> Unit, onNoApp: () -> Unit): PhotoSources {
    val context = LocalContext.current
    val onChosen = { photos: List<Uri> -> if (photos.isNotEmpty()) onPhotos(photos) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { taken ->
        if (taken) onPhotos(listOf(cameraUri(context))) else deleteCameraPhoto(context)
    }
    val gallery = rememberLauncherForActivityResult(PickMultipleVisualMedia(MOST_AT_ONCE), onChosen)
    val file = rememberLauncherForActivityResult(OpenMultipleDocuments(), onChosen)

    fun start(launch: () -> Unit) =
        try {
            launch()
        } catch (_: ActivityNotFoundException) {
            onNoApp()
        }
    return PhotoSources(
        camera = { start { camera.launch(cameraUri(context)) } },
        gallery = { start { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) } },
        file = { start { file.launch(arrayOf("image/*")) } },
    )
}

private fun cameraFile(context: Context) = File(File(context.cacheDir, "camera").apply { mkdirs() }, "photo.jpg")

private fun cameraUri(context: Context): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.camera", cameraFile(context))

fun isFromCamera(context: Context, photo: Uri) = photo == cameraUri(context)

/** The camera app writes a photo that is not encrypted. It is deleted once the diary has its own copy. */
fun deleteCameraPhoto(context: Context) {
    cameraFile(context).delete()
}

/** For a photo that stayed behind when the app was closed by force. A newer one may still be on its way. */
fun deleteOldCameraPhoto(context: Context) {
    if (cameraFile(context).lastModified() < System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)) deleteCameraPhoto(context)
}
