package com.palnote.diary.owner

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.ui.PaperDialog
import kotlin.math.roundToInt

private const val MOST_ZOOM = 5f
private const val FITTED_SIZE = 640
private val Frame = 220.dp

/** How a photo lies in the frame: [zoom] 1 fills it, and [shift] is in frame widths. */
data class Fit(val zoom: Float = 1f, val shift: Offset = Offset.Zero) {

    /** Moves the photo without leaving an empty part in the frame. */
    fun moved(zoomBy: Float, by: Offset, photo: Bitmap): Fit {
        val newZoom = (zoom * zoomBy).coerceIn(1f, MOST_ZOOM)
        val shorter = minOf(photo.width, photo.height).toFloat()
        val farX = (photo.width / shorter * newZoom - 1) / 2
        val farY = (photo.height / shorter * newZoom - 1) / 2
        return Fit(newZoom, Offset((shift.x + by.x).coerceIn(-farX, farX), (shift.y + by.y).coerceIn(-farY, farY)))
    }

    /** The square part of the photo that is in the frame. */
    fun partOf(photo: Bitmap): Rect {
        val side = minOf(photo.width, photo.height) / zoom
        val left = (photo.width / 2f - shift.x * side - side / 2).roundToInt().coerceAtLeast(0)
        val top = (photo.height / 2f - shift.y * side - side / 2).roundToInt().coerceAtLeast(0)
        return Rect(left, top, (left + side.roundToInt()).coerceAtMost(photo.width), (top + side.roundToInt()).coerceAtMost(photo.height))
    }
}

/** The user moves the photo in the round frame with a finger, and makes it larger with two. */
@Composable
fun FitPhotoDialog(photo: Bitmap, onClose: () -> Unit, onDone: (Bitmap) -> Unit) {
    var fit by remember(photo) { mutableStateOf(Fit()) }
    val picture = remember(photo) { photo.asImageBitmap() }
    val frame = with(LocalDensity.current) { Frame.toPx() }
    PaperDialog(
        title = stringResource(R.string.fit_photo),
        text = "",
        onDismiss = onClose,
        confirm = stringResource(R.string.done),
        onConfirm = { onDone(cut(photo, fit.partOf(photo))) },
    ) {
        Box(
            Modifier
                .size(Frame)
                .clip(CircleShape)
                .pointerInput(photo) { detectTransformGestures { _, pan, zoom, _ -> fit = fit.moved(zoom, pan / frame, photo) } },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val part = fit.partOf(photo)
                drawImage(
                    picture,
                    srcOffset = IntOffset(part.left, part.top),
                    srcSize = IntSize(part.width(), part.height()),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                )
            }
        }
    }
}

private fun cut(photo: Bitmap, part: Rect): Bitmap {
    val square = Bitmap.createBitmap(photo, part.left, part.top, part.width(), part.height())
    if (square.width <= FITTED_SIZE) return square
    return Bitmap.createScaledBitmap(square, FITTED_SIZE, FITTED_SIZE, true)
}
