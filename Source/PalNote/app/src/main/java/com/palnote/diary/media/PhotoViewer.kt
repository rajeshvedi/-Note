package com.palnote.diary.media

import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.Crop
import com.palnote.diary.data.MediaFile
import com.palnote.diary.ui.IconAction
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.currentLocale
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val MOST_ZOOM = 6f
private const val TAP_ZOOM = 2.5f

/** One photo on the whole screen, with its date, size and file type. */
@Composable
fun PhotoViewer(photo: MediaFile, crop: Crop?, reader: PhotoReader, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDiaryColors.current
    val loaded by loadPhoto(photo, crop, reader::full)
    Column(modifier.fillMaxSize()) {
        IconAction(R.drawable.ic_close, stringResource(R.string.back), onClose, color = colors.gold)
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds(), Alignment.Center) {
            val bitmap = loaded.bitmap
            when {
                bitmap != null -> Image(bitmap.asImageBitmap(), stringResource(R.string.photo), Modifier.fillMaxSize().zoomable())
                loaded.isRead -> Text(stringResource(R.string.photo_not_shown), color = colors.gold, style = MaterialTheme.typography.bodyLarge)
                else -> CircularProgressIndicator(color = colors.gold)
            }
        }
        Text(
            details(photo),
            Modifier.fillMaxWidth().padding(12.dp),
            color = colors.gold,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun details(photo: MediaFile): String {
    val format = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT).withLocale(currentLocale())
    return listOfNotNull(
        photo.capturedAt?.let { format.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())) },
        Formatter.formatShortFileSize(LocalContext.current, photo.sizeBytes),
        photo.mimeType.substringAfter('/').uppercase(),
    ).joinToString(" · ")
}

/** Two fingers or a double tap make the photo larger. It never leaves the screen. */
@Composable
private fun Modifier.zoomable(): Modifier {
    var zoom by remember { mutableFloatStateOf(1f) }
    var shift by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    fun move(newZoom: Float, by: Offset) {
        zoom = newZoom.coerceIn(1f, MOST_ZOOM)
        val farthestX = size.width * (zoom - 1) / 2
        val farthestY = size.height * (zoom - 1) / 2
        shift = Offset((shift.x + by.x).coerceIn(-farthestX, farthestX), (shift.y + by.y).coerceIn(-farthestY, farthestY))
    }

    val gestures = rememberTransformableState { zoomChange, panChange, _ -> move(zoom * zoomChange, panChange) }
    return onSizeChanged { size = it }
        .transformable(gestures)
        .pointerInput(Unit) {
            detectTapGestures(onDoubleTap = { move(if (zoom > 1f) 1f else TAP_ZOOM, Offset.Zero) })
        }
        .graphicsLayer {
            scaleX = zoom
            scaleY = zoom
            translationX = shift.x
            translationY = shift.y
        }
}
