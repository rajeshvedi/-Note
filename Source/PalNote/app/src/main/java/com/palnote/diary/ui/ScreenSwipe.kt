package com.palnote.diary.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val SETTLE_MS = 260

/** A quick swipe changes the screen before it has passed the middle. In screen widths a second. */
private const val QUICK = 0.8f

/** Moves from one screen of the diary to the one beside it, in the order of the tabs. */
class ScreenSwipe internal constructor(
    private val scope: CoroutineScope,
    private val open: () -> IndexTab,
    private val onOpen: (IndexTab) -> Unit,
    private val onStart: () -> Unit,
    private val slides: Boolean,
) {
    internal var width = 1f

    /** How far the open screen has moved. Below 0 it leaves to the left, and the next screen comes in. */
    private var moved by mutableFloatStateOf(0f)
    private var isDragging = false

    /** -1 when the next screen is wanted, 1 for the one before, and 0 until the finger has moved. */
    private var side = 0f

    internal val beside get() = if (slides && moved != 0f) neighbour(moved) else null

    private fun neighbour(towards: Float) = IndexTab.entries.getOrNull(open().ordinal - sign(towards).toInt())

    internal fun placeOf(tab: IndexTab) = when {
        !slides -> 0
        tab == open() -> moved.roundToInt()
        else -> (moved - sign(moved) * width).roundToInt()
    }

    fun startDrag() {
        isDragging = moved == 0f
        side = 0f
    }

    fun dragBy(delta: Float) {
        if (!isDragging || delta == 0f) return
        if (side == 0f) {
            side = sign(delta)
            if (neighbour(side) == null) {
                isDragging = false
                return
            }
            onStart()
        }
        moved = if (side < 0) (moved + delta).coerceIn(-width, 0f) else (moved + delta).coerceIn(0f, width)
    }

    fun letGo(velocity: Float) {
        if (!isDragging) return
        isDragging = false
        val next = neighbour(side)?.takeIf { side != 0f } ?: return
        val speed = velocity / width * side
        val isDone = speed > QUICK || (abs(moved) > width / 2 && speed > -QUICK)
        scope.launch {
            if (slides) animate(moved, if (isDone) side * width else 0f, animationSpec = tween(SETTLE_MS)) { at, _ -> moved = at }
            if (isDone) onOpen(next)
            moved = 0f
        }
    }
}

@Composable
fun rememberScreenSwipe(open: IndexTab, onOpen: (IndexTab) -> Unit): ScreenSwipe {
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(open)
    val show by rememberUpdatedState(onOpen)
    val focus = LocalFocusManager.current
    return remember { ScreenSwipe(scope, { current }, { show(it) }, { focus.clearFocus() }, slides = ValueAnimator.areAnimatorsEnabled()) }
}

/** The [open] screen, and during a swipe also the one beside it. */
@Composable
fun Screens(open: IndexTab, swipe: ScreenSwipe, modifier: Modifier = Modifier, screen: @Composable (IndexTab) -> Unit) =
    Box(
        modifier
            .clipToBounds()
            .onSizeChanged { swipe.width = it.width.toFloat() }
            .draggable(
                rememberDraggableState(swipe::dragBy),
                Orientation.Horizontal,
                onDragStarted = { swipe.startDrag() },
                onDragStopped = { swipe.letGo(it) },
            ),
    ) {
        for (tab in listOfNotNull(open, swipe.beside)) key(tab) {
            Box(
                Modifier
                    .fillMaxSize()
                    .offset { IntOffset(swipe.placeOf(tab), 0) }
                    .then(if (tab == open) Modifier else Modifier.clearAndSetSemantics {}),
            ) {
                screen(tab)
            }
        }
    }
