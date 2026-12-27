package com.palnote.diary.media

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.Crop
import com.palnote.diary.data.MediaFile
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.RaisedButton
import kotlin.math.abs

/** The smallest side of a crop, as a part of the photo. */
private const val SMALLEST = 0.1f
private val WHOLE = Crop(0f, 0f, 1f, 1f)
private val Reach = 36.dp
private val Room = 14.dp

/** The user drags the corners or sides of a frame over [photo]. [onDone] gets null for the whole photo. */
@Composable
fun CropScreen(photo: MediaFile, crop: Crop?, reader: PhotoReader, onDone: (Crop?) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val loaded by loadPhoto(photo, null, reader::preview)
    var frame by rememberSaveable { mutableStateOf(crop ?: WHOLE) }
    BackHandler(onBack = onBack)
    BookPage(
        modifier,
        header = { PageHeading(onBack) },
        footer = {
            Column(Modifier.padding(4.dp, 10.dp), Arrangement.spacedBy(12.dp)) {
                MainButton(stringResource(R.string.done), { onDone(frame.takeIf { it != WHOLE }) }, Modifier.fillMaxWidth())
                RaisedButton(stringResource(R.string.whole_photo), { onDone(null) }, Modifier.fillMaxWidth())
            }
        },
        scroll = null,
    ) {
        PageTitle(stringResource(R.string.crop_title))
        Text(stringResource(R.string.crop_text), style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            val bitmap = loaded.bitmap
            if (bitmap != null) {
                CropFrame(bitmap, frame) { frame = it }
            } else if (loaded.isRead) {
                Text(stringResource(R.string.photo_not_shown), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun CropFrame(bitmap: Bitmap, frame: Crop, onChange: (Crop) -> Unit) {
    val current by rememberUpdatedState(frame)
    val change by rememberUpdatedState(onChange)
    val shape = bitmap.width.toFloat() / bitmap.height
    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth - Room * 2, (maxHeight - Room * 2) * shape)
        // The finger may start a little outside the photo.
        Box(
            Modifier
                .systemGestureExclusion()
                .pointerInput(bitmap) {
                    val room = Room.toPx()
                    val photo = Size(size.width - 2 * room, size.height - 2 * room)
                    var grip = Grip()
                    // Counted here, because several movements can come before the screen is drawn again.
                    var dragged = current
                    detectDragGestures(
                        onDragStart = {
                            dragged = current
                            grip = gripAt(dragged, it - Offset(room, room), photo, Reach.toPx())
                        },
                    ) { _, by ->
                        dragged = dragged.dragged(grip, by.x / photo.width, by.y / photo.height)
                        change(dragged)
                    }
                }
                .padding(Room),
        ) {
            Image(bitmap.asImageBitmap(), stringResource(R.string.photo), Modifier.width(width).aspectRatio(shape))
            FrameLines(frame, Modifier.matchParentSize())
        }
    }
}

/** What lies outside the frame is dark, and the corners are thick because they are what the user drags. */
@Composable
private fun FrameLines(frame: Crop, modifier: Modifier) = Canvas(modifier) {
    val area = Rect(frame.left * size.width, frame.top * size.height, frame.right * size.width, frame.bottom * size.height)
    clipRect(area.left, area.top, area.right, area.bottom, ClipOp.Difference) { drawRect(Color.Black.copy(alpha = 0.6f)) }
    drawRect(Color.White, area.topLeft, area.size, style = Stroke(1.5.dp.toPx()))
    for (third in 1..2) {
        val x = area.left + area.width * third / 3
        val y = area.top + area.height * third / 3
        drawLine(Color.White.copy(alpha = 0.5f), Offset(x, area.top), Offset(x, area.bottom), 1.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.5f), Offset(area.left, y), Offset(area.right, y), 1.dp.toPx())
    }
    val arm = minOf(24.dp.toPx(), area.width / 2, area.height / 2)
    for ((corner, right, down) in listOf(
        Triple(area.topLeft, arm, arm),
        Triple(area.topRight, -arm, arm),
        Triple(area.bottomLeft, arm, -arm),
        Triple(area.bottomRight, -arm, -arm),
    )) {
        for ((wide, color) in listOf(8.dp to Color.Black.copy(alpha = 0.4f), 5.dp to Color.White)) {
            drawLine(color, corner, corner + Offset(right, 0f), wide.toPx(), StrokeCap.Round)
            drawLine(color, corner, corner + Offset(0f, down), wide.toPx(), StrokeCap.Round)
        }
    }
}

/** Which sides move with the finger. Between the sides the whole frame moves. */
data class Grip(val left: Boolean = false, val top: Boolean = false, val right: Boolean = false, val bottom: Boolean = false) {
    val isInside get() = !(left || top || right || bottom)
}

fun gripAt(frame: Crop, at: Offset, photo: Size, reach: Float): Grip {
    val toLeft = abs(at.x - frame.left * photo.width)
    val toRight = abs(at.x - frame.right * photo.width)
    val toTop = abs(at.y - frame.top * photo.height)
    val toBottom = abs(at.y - frame.bottom * photo.height)
    return Grip(
        left = toLeft <= reach && toLeft < toRight,
        top = toTop <= reach && toTop < toBottom,
        right = toRight <= reach && toRight <= toLeft,
        bottom = toBottom <= reach && toBottom <= toTop,
    )
}

/** [x] and [y] are parts of the photo. The frame never leaves the photo and never gets too small. */
fun Crop.dragged(grip: Grip, x: Float, y: Float): Crop {
    if (grip.isInside) {
        val newLeft = (left + x).coerceIn(0f, 1f - width)
        val newTop = (top + y).coerceIn(0f, 1f - height)
        return Crop(newLeft, newTop, (newLeft + width).coerceAtMost(1f), (newTop + height).coerceAtMost(1f))
    }
    return Crop(
        if (grip.left) (left + x).coerceIn(0f, (right - SMALLEST).coerceAtLeast(0f)) else left,
        if (grip.top) (top + y).coerceIn(0f, (bottom - SMALLEST).coerceAtLeast(0f)) else top,
        if (grip.right) (right + x).coerceIn((left + SMALLEST).coerceAtMost(1f), 1f) else right,
        if (grip.bottom) (bottom + y).coerceIn((top + SMALLEST).coerceAtMost(1f), 1f) else bottom,
    )
}
