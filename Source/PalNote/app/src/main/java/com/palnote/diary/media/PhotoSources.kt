package com.palnote.diary.media

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.database.SQLException
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.PageStore
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** More than fit on a page, because the rest can go on new pages. */
private const val MOST_AT_ONCE = 20

class PhotoSources(val camera: () -> Unit, val gallery: () -> Unit, val file: () -> Unit)

/** Called when the user goes to the camera, gallery or files for a photo. */
val LocalPhotoVisit = staticCompositionLocalOf<() -> Unit> { {} }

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

    val onVisit = LocalPhotoVisit.current
    fun start(launch: () -> Unit) =
        try {
            launch()
            onVisit()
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

data class PhotoNotAdded(val fileName: String, val problem: PhotoProblem)

/** Copies photos of other apps into the diary. */
suspend fun addPhotos(
    photos: List<Uri>,
    resolver: ContentResolver,
    pages: PageStore,
    onNotAdded: (PhotoNotAdded) -> Unit,
): List<MediaFile> = photos.mapNotNull { photo ->
    try {
        pages.keep(withContext(Dispatchers.IO) { openPhoto(photo, resolver).use { pages.photos.add(it) } })
    } catch (e: PhotoException) {
        onNotAdded(PhotoNotAdded(fileName(photo, resolver), e.problem))
        null
    } catch (_: SQLException) {
        onNotAdded(PhotoNotAdded(fileName(photo, resolver), PhotoProblem.NO_SPACE))
        null
    }
}

fun openPhoto(photo: Uri, resolver: ContentResolver): InputStream =
    try {
        resolver.openInputStream(photo) ?: throw PhotoException(PhotoProblem.UNREADABLE)
    } catch (e: IOException) {
        throw PhotoException(PhotoProblem.UNREADABLE, e)
    } catch (e: SecurityException) {
        throw PhotoException(PhotoProblem.UNREADABLE, e)
    }

private suspend fun fileName(photo: Uri, resolver: ContentResolver): String = withContext(Dispatchers.IO) {
    val name = try {
        resolver.query(photo, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (_: SecurityException) {
        null
    }
    name ?: photo.lastPathSegment.orEmpty()
}
