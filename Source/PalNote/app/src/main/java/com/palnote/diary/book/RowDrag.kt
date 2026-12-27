package com.palnote.diary.book

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.sign

/** The list moves on while the held row is this close to its end, by at most [FASTEST] in one frame. */
private val EDGE = 56.dp
private val FASTEST = 12.dp

/**
 * Moves a row of [list] that was pressed for a moment. Rows are known by their keys. [onPass] is told whenever the
 * held row changes places with another one, and [onDrop] when the finger is lifted.
 */
class RowDrag internal constructor(
    private val list: LazyListState,
    private val isRow: (key: Any) -> Boolean,
    private val onPass: (held: Any, other: Any) -> Unit,
    private val onDrop: (held: Any) -> Unit,
) {
    var held by mutableStateOf<Any?>(null)
        private set

    /** Where the top of the row is shown, whatever place the row has by now. */
    private var top by mutableFloatStateOf(0f)

    /** Where the finger would hold it. */
    private var finger = 0f

    private fun rows() = list.layoutInfo.visibleItemsInfo.filter { isRow(it.key) }

    internal fun lift(key: Any) {
        finger = (rows().find { it.key == key } ?: return).offset.toFloat()
        top = finger
        held = key
    }

    internal fun dragBy(delta: Float) {
        val size = rows().find { it.key == held }?.size ?: return
        finger += delta
        // The row stays in sight when the finger leaves the list.
        top = list.layoutInfo.run { finger.coerceIn(viewportStartOffset.toFloat(), maxOf(viewportStartOffset, viewportEndOffset - size).toFloat()) }
        pass()
    }

    internal fun drop() {
        held?.let(onDrop)
        held = null
    }

    /** How far the held row is away from its place in the list. */
    internal fun away(): Float = rows().find { it.key == held }?.let { top - it.offset } ?: 0f

    private fun pass() {
        val rows = rows()
        val row = rows.find { it.key == held } ?: return
        val middle = top + row.size / 2f
        val other = rows.lastOrNull { it.index > row.index && middle > it.offset + it.size / 2f }
            ?: rows.firstOrNull { it.index < row.index && middle < it.offset + it.size / 2f }
            ?: return
        // Without this the list would follow its first row to the new place.
        if (minOf(row.index, other.index) == list.firstVisibleItemIndex) {
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        }
        onPass(row.key, other.key)
    }

    /** From -1 to 1: how fast the list must move on, because the held row is at its start or end. */
    internal fun pull(edge: Float): Float {
        val row = rows().find { it.key == held } ?: return 0f
        val above = list.layoutInfo.viewportStartOffset + edge - top
        val below = top + row.size - (list.layoutInfo.viewportEndOffset - edge)
        return when {
            above > 0 -> -above / edge
            below > 0 -> below / edge
            else -> 0f
        }.coerceIn(-1f, 1f)
    }

    /** Until the held row leaves the edge, or the list has come to its end. */
    internal suspend fun scrollOn(edge: Float, fastest: Float) {
        do {
            withFrameNanos {}
            val scrolled = list.scrollBy(pull(edge) * fastest)
            pass()
        } while (scrolled != 0f)
    }
}

@Composable
fun rememberRowDrag(list: LazyListState, isRow: (Any) -> Boolean, onPass: (held: Any, other: Any) -> Unit, onDrop: (held: Any) -> Unit): RowDrag {
    val pass by rememberUpdatedState(onPass)
    val dropped by rememberUpdatedState(onDrop)
    val drag = remember(list) { RowDrag(list, isRow, { held, other -> pass(held, other) }, { dropped(it) }) }
    val (edge, fastest) = with(LocalDensity.current) { EDGE.toPx() to FASTEST.toPx() }
    val direction by remember(drag, edge) { derivedStateOf { sign(drag.pull(edge)) } }
    LaunchedEffect(drag, direction) { if (direction != 0f) drag.scrollOn(edge, fastest) }
    return drag
}

/** Goes after a clickable of the row, so that a row that was held does not open too. */
@Composable
fun Modifier.dragRow(drag: RowDrag, key: Any): Modifier {
    val haptics = LocalHapticFeedback.current
    return pointerInput(drag, key) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                drag.lift(key)
            },
            onDragEnd = drag::drop,
            onDragCancel = drag::drop,
        ) { change, moved ->
            change.consume()
            drag.dragBy(moved.y)
        }
    }
}
