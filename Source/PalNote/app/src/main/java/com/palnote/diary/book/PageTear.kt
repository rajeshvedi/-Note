package com.palnote.diary.book

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/** How far two fingers pull until the page is torn out completely, in page widths. */
private const val FULL_PULL = 0.6f

/** The part of a page that is torn from the spine. Its left edge is rough. [torn] goes from 0 to 1, and [fallen] too when the sheet drops away. */
class Tear(val pageKey: Any, val beneathKey: Any?) {
    var page: ImageBitmap? = null
    var sheet by mutableStateOf<Bitmap?>(null)
    var pull by mutableStateOf(Offset.Zero)
    val torn = Animatable(0f)
    val fallen = Animatable(0f)
}

/** Two fingers that pull in the same direction tear the page. Moving them apart, as for a photo, does nothing. */
fun Modifier.tearWithTwoFingers(onStart: () -> Boolean, onPull: (Offset) -> Unit, onLetGo: () -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pull = Offset.Zero
        var hadTwoFingers = false
        var isTearing = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val fingers = event.changes.count { it.pressed }
            if (fingers >= 2) {
                hadTwoFingers = true
                pull += event.calculatePan()
                if (!isTearing && pull.getDistance() > 2 * viewConfiguration.touchSlop) {
                    isTearing = onStart()
                    pull = Offset.Zero
                }
                if (isTearing) onPull(pull)
            } else if (isTearing) {
                isTearing = false
                onLetGo()
            }
            // The page must not scroll or turn as well.
            if (hadTwoFingers) event.changes.forEach { it.consume() }
        } while (fingers > 0)
    }
}

/** 0 when the fingers have not moved, and 1 when the page is off. */
fun tornBy(pull: Offset, width: Float) = (pull.getDistance() / (FULL_PULL * width)).coerceIn(0f, 1f)

/** The picture of a page without its strip at the spine. The torn edge shows the white inside of the paper. */
fun tornSheet(page: Bitmap, density: Density): Bitmap {
    val sheet = page.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = android.graphics.Canvas(sheet)
    val fibre = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = with(density) { 4.dp.toPx() }
    }
    val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    canvas.drawPath(stubPath(sheet.height.toFloat(), density).asAndroidPath(), fibre)
    canvas.drawPath(stubPath(sheet.height.toFloat(), density).asAndroidPath(), clear)
    return sheet
}

/** The strip that stays at the spine, down to [height]. Its rough edge is always the same. */
private fun stubPath(height: Float, density: Density): Path = with(density) {
    val step = 5.dp.toPx()
    val random = Random(7)
    Path().apply {
        lineTo(STUB.toPx(), 0f)
        var y = 0f
        while (y < height) {
            y = (y + step).coerceAtMost(height)
            lineTo(STUB.toPx() + random.nextInt(-20, 25) / 10f * density.density, y)
        }
        lineTo(0f, height)
        close()
    }
}

private val STUB = 14.dp
private const val COLUMNS = 8
private const val ROWS = 28

/** The torn sheet over the page below it. The upper part is already off the spine and follows the fingers. */
fun DrawScope.drawTear(tear: Tear, paper: Color) {
    val sheet = tear.sheet ?: return
    val torn = tear.torn.value
    val front = torn * size.height * 1.15f
    clipRect(bottom = front) {
        drawPath(stubPath(size.height, this), paper)
        drawPath(stubPath(size.height, this), Color.Black.copy(alpha = 0.25f), style = Stroke(1.dp.toPx()))
    }

    val direction = tear.pull.let { if (it.getDistance() > 0) it / it.getDistance() else Offset(1f, 0f) }
    val right = size.width * (0.22f + 0.28f * direction.x.coerceAtLeast(0f))
    val down = size.height * 0.10f * direction.y
    val points = FloatArray((COLUMNS + 1) * (ROWS + 1) * 2)
    val shades = IntArray(points.size / 2)
    for (row in 0..ROWS) for (column in 0..COLUMNS) {
        val at = row * (COLUMNS + 1) + column
        val x = sheet.width * column / COLUMNS.toFloat()
        val y = size.height * row / ROWS
        val off = ((front - y) / size.height).coerceIn(0f, 1f)
        points[2 * at] = x + right * off * sqrt(off)
        points[2 * at + 1] = y + down * off * (1f - 0.6f * column / COLUMNS)
        // Darkest just above the tear, where the paper bends.
        val bend = if (off > 0f) (1f - off / 0.3f).coerceAtLeast(0f) * (off / 0.05f).coerceAtMost(1f) else 0f
        val light = (255 * (1f - 0.22f * bend * (1f - column / COLUMNS.toFloat()))).roundToInt()
        shades[at] = android.graphics.Color.rgb(light, light, light)
    }

    val fallen = tear.fallen.value
    withTransform({
        translate(size.width * 1.3f * fallen, size.height * 0.35f * fallen * fallen)
        rotate(24f * fallen, Offset(size.width, size.height))
    }) {
        val outline = outline(points)
        for (step in 1..3) {
            val away = step * 5.dp.toPx() * torn.coerceAtMost(0.3f) / 0.3f
            translate(-away, away / 2) { drawPath(outline, Color.Black.copy(alpha = 0.08f)) }
        }
        drawContext.canvas.nativeCanvas.drawBitmapMesh(sheet, COLUMNS, ROWS, points, 0, shades, 0, null)
    }
    // Below the tear the page is still whole.
    if (front < size.height) tear.page?.let { page -> clipRect(top = front) { drawImage(page) } }
}

private fun DrawScope.outline(points: FloatArray) = Path().apply {
    fun x(row: Int, column: Int) = points[2 * (row * (COLUMNS + 1) + column)] + if (column == 0) STUB.toPx() else 0f
    fun y(row: Int, column: Int) = points[2 * (row * (COLUMNS + 1) + column) + 1]
    moveTo(x(0, 0), y(0, 0))
    for (row in 1..ROWS) lineTo(x(row, 0), y(row, 0))
    for (row in ROWS downTo 0) lineTo(x(row, COLUMNS), y(row, COLUMNS))
    close()
}
