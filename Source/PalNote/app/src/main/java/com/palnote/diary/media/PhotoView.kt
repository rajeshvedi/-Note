package com.palnote.diary.media

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.palnote.diary.R
import com.palnote.diary.data.Crop
import com.palnote.diary.data.MediaFile
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.raised
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [isRead] with no [bitmap] means that the photo cannot be shown. */
data class LoadedPhoto(val bitmap: Bitmap? = null, val isRead: Boolean = false)

@Composable
fun loadPhoto(photo: MediaFile, crop: Crop?, read: (MediaFile, Crop?) -> Bitmap?) = load(photo.id, crop) { read(photo, crop) }

@Composable
private fun load(id: String, crop: Crop?, read: () -> Bitmap?) = produceState(LoadedPhoto(), id, crop) {
    value = LoadedPhoto(withContext(Dispatchers.IO) { readOrNull(read) }, isRead = true)
}

private fun readOrNull(read: () -> Bitmap?) =
    try {
        read()
    } catch (_: IOException) {
        null
    } catch (_: GeneralSecurityException) {
        null
    }

/** Width by height of the part that is shown. */
fun MediaFile.shape(crop: Crop?) = width * (crop?.width ?: 1f) / (height * (crop?.height ?: 1f))

/**
 * How far the photos of one page lean, in degrees, as if stuck in by hand. It comes from the first photo, so it is
 * the same whenever the page is opened. The second photo leans the other way.
 */
fun tilts(photoIds: List<String>): List<Float> {
    val side = if (photoIds.firstOrNull().hashCode() % 2 == 0) 1 else -1
    return photoIds.mapIndexed { index, id ->
        val degrees = 1.5f + (id.hashCode() / 2).mod(26) / 10f
        if (index % 2 == 0) side * degrees else -side * degrees
    }
}

/** The [crop] of a photo, or all of it, held on the page by paper corners and leaning by [tilt] degrees. */
@Composable
fun PhotoView(
    photo: MediaFile,
    crop: Crop?,
    tilt: Float,
    reader: PhotoReader,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 440.dp,
) {
    val colors = LocalDiaryColors.current
    val loaded by loadPhoto(photo, crop, reader::preview)
    val description = stringResource(R.string.photo)
    Box(modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp), Alignment.Center) {
        val shape = photo.shape(crop)
        Box(
            Modifier
                .rotate(tilt)
                .heightIn(max = maxHeight)
                .aspectRatio(shape, matchHeightConstraintsFirst = shape < 0.8f)
                .raised(RoundedCornerShape(2.dp))
                .corners(colors.contentsTab)
                .clickable(onClickLabel = stringResource(R.string.open_photo), role = Role.Image, onClick = onOpen)
                .padding(7.dp),
            Alignment.Center,
        ) {
            val bitmap = loaded.bitmap
            if (bitmap != null) {
                Image(bitmap.asImageBitmap(), description, Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier.fillMaxSize().background(colors.slip).semantics { contentDescription = description },
                    Alignment.Center,
                ) {
                    if (loaded.isRead) {
                        Text(
                            stringResource(R.string.photo_not_shown),
                            Modifier.padding(8.dp),
                            textAlign = TextAlign.Center,
                            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 17.sp),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

/** The cover photo of a page in a list. It says nothing to TalkBack, because the row does. */
@Composable
fun SmallPhoto(path: String, reader: PhotoReader, modifier: Modifier = Modifier, crop: Crop? = null) {
    val loaded by load(path, crop) { reader.small(path, crop) }
    Box(modifier.background(LocalDiaryColors.current.slip), Alignment.Center) {
        loaded.bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

private fun Modifier.corners(color: Color) = drawWithContent {
    drawContent()
    val side = 24.dp.toPx()
    val over = 4.dp.toPx()
    val corner = Path().apply {
        moveTo(-over, -over)
        lineTo(side, -over)
        lineTo(-over, side)
        close()
    }
    for (x in listOf(1f, -1f)) for (y in listOf(1f, -1f)) {
        scale(x, y, Offset(size.width / 2, size.height / 2)) { drawPath(corner, color) }
    }
}
