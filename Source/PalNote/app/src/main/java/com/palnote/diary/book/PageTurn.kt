package com.palnote.diary.book

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PageEdges
import com.palnote.diary.ui.ScreenSwipe
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TURN_MS = 450
private const val SETTLE_MS = 260
private const val TEAR_MS = 650
private const val FALL_MS = 380

/** The phone gives this many light ticks while a page is torn out. */
private const val TEAR_TICKS = 14

/** A quick swipe turns the page before it has passed the middle. In screen widths a second. */
private const val QUICK = 0.8f
private val ROLL = 34.dp
private val SHADOW = 26.dp

/** False when the user turned animations off, or the phone is too weak for them. Then pages slide. */
fun canBendPages(context: Context) =
    ValueAnimator.areAnimatorsEnabled() && !context.getSystemService(ActivityManager::class.java).isLowRamDevice

/** The sheet that is on its way. [turned] is 0 when it lies on the right, and 1 when it is turned to the left. */
internal class Turn(val isForward: Boolean) {
    var picture by mutableStateOf<ImageBitmap?>(null)
    val turned = Animatable(if (isForward) 0f else 1f)
}

/**
 * Shows page [index] of [count] and turns it when it is dragged sideways. The pages on both sides are prepared, so
 * that a turn can start at once. During a turn only a picture of the page moves. Two fingers tear the page out. Then
 * [onTorn] must remove it, and until that is done the page below it is shown. Before the first page and after the last
 * one, the drag belongs to [beyond].
 */
@Composable
fun PageTurn(
    index: Int,
    count: Int,
    keyOf: (Int) -> Any,
    onTurned: (Int) -> Unit,
    onTorn: (Int) -> Unit,
    beyond: ScreenSwipe,
    modifier: Modifier = Modifier,
    bends: Boolean = canBendPages(LocalContext.current),
    page: @Composable (index: Int, turner: PageTurner) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(index)
    val total by rememberUpdatedState(count)
    val show by rememberUpdatedState(onTurned)
    val keys by rememberUpdatedState(keyOf)
    val remove by rememberUpdatedState(onTorn)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val turner = remember {
        PageTurner(scope, { current }, { total }, { keys(it) }, { show(it) }, { remove(it) }, beyond, bends, density) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }
    val openKey = keyOf(index)
    LaunchedEffect(openKey) { turner.forgetTear(openKey) }
    val paper = LocalDiaryColors.current.paper

    val drag = rememberDraggableState { turner.dragBy(it) }
    Box(
        modifier
            .clipToBounds()
            .tearWithTwoFingers(turner::startTear, turner::pullTo, turner::letGoOfTear)
            .draggable(drag, Orientation.Horizontal, onDragStarted = { turner.startDrag() }, onDragStopped = { turner.letGo(it) })
            .drawWithContent {
                turner.width = size.width
                val tear = turner.tear
                // The last page of all has nothing below it.
                if (tear != null) drawRect(paper)
                drawContent()
                if (tear != null) drawTear(tear, paper)
                val turn = turner.turn ?: return@drawWithContent
                val picture = turn.picture ?: return@drawWithContent
                if (bends) drawBentPage(picture, turn.turned.value, paper) else drawSlidingPage(picture, turn.turned.value)
            },
    ) {
        for (at in (index - 1).coerceAtLeast(0)..(index + 1).coerceAtMost(count - 1)) {
            val pageKey = keyOf(at)
            key(pageKey) {
                val layer = rememberGraphicsLayer()
                turner.layers[at] = layer
                val isOpen = at == index
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(if (isOpen) 1f else 0f)
                        .then(if (isOpen) Modifier else Modifier.clearAndSetSemantics {})
                        .drawWithContent {
                            layer.record { this@drawWithContent.drawContent() }
                            if (turner.isSeen(at, pageKey)) drawLayer(layer)
                        },
                ) {
                    page(at, turner)
                }
            }
        }
    }
}

class PageTurner internal constructor(
    private val scope: CoroutineScope,
    private val index: () -> Int,
    private val count: () -> Int,
    private val keyOf: (Int) -> Any,
    private val onTurned: (Int) -> Unit,
    private val onTorn: (Int) -> Unit,
    private val beyond: ScreenSwipe,
    private val bends: Boolean,
    private val density: Density,
    private val onTick: () -> Unit,
) {
    internal val layers = mutableMapOf<Int, GraphicsLayer>()
    internal var width = 1f
    internal var turn by mutableStateOf<Turn?>(null)
        private set
    internal var tear by mutableStateOf<Tear?>(null)
        private set
    private var ticks = 0
    private var dragged by mutableFloatStateOf(0f)
    private var starting: Job? = null
    private var isDragging = false
    private var isLeaving = false

    /** During a turn forward, the open page is only its moving picture, and the next one lies below. */
    internal fun isSeen(at: Int, pageKey: Any): Boolean {
        // By key, because the page below gets another index when the torn one is gone.
        tear?.let { if (it.sheet != null) return pageKey == it.beneathKey }
        val isTurningForward = turn?.let { it.isForward && it.picture != null } == true
        return at == if (isTurningForward) index() + 1 else index()
    }

    internal fun startDrag() {
        isDragging = turn == null && tear == null
        isLeaving = false
        dragged = 0f
    }

    internal fun dragBy(delta: Float) {
        if (!isDragging || delta == 0f) return
        if (turn == null && !isLeaving && !hasPage(isForward = delta < 0)) {
            isLeaving = true
            beyond.startDrag()
        }
        if (isLeaving) {
            beyond.dragBy(delta)
            return
        }
        dragged += delta
        val turn = turn
        if (turn == null) {
            start(isForward = delta < 0)
        } else if (turn.picture != null) {
            scope.launch { turn.turned.snapTo(draggedTo(turn)) }
        }
    }

    internal fun letGo(velocity: Float) {
        if (isLeaving) {
            isDragging = false
            isLeaving = false
            beyond.letGo(velocity)
            return
        }
        val turn = turn
        if (!isDragging || turn == null) return
        isDragging = false
        scope.launch {
            starting?.join()
            val speed = velocity / width * if (turn.isForward) -1 else 1
            val moved = if (turn.isForward) turn.turned.value else 1 - turn.turned.value
            settle(turn, isDone = speed > QUICK || (moved > 0.5f && speed > -QUICK), SETTLE_MS)
        }
    }

    /** For Delete: the page is torn out without fingers. */
    fun tearOut() {
        if (turn != null || tear != null) return
        if (bends && startTear()) finishTear(isDone = true, TEAR_MS) else onTorn(index())
    }

    internal fun startTear(): Boolean {
        val layer = layers[index()]?.takeIf { it.size.width > 0 && it.size.height > 0 }
        if (turn != null || tear != null || layer == null) return false
        val beneath = if (index() < count() - 1) index() + 1 else index() - 1
        val new = Tear(keyOf(index()), if (beneath >= 0) keyOf(beneath) else null)
        tear = new
        ticks = 0
        starting = scope.launch {
            val page = layer.toImageBitmap()
            new.page = page
            new.sheet = withContext(Dispatchers.Default) { tornSheet(page.asAndroidBitmap(), density) }
        }
        return true
    }

    internal fun pullTo(pull: Offset) {
        val tear = tear ?: return
        tear.pull = pull
        val torn = tornBy(pull, width)
        scope.launch { tear.torn.snapTo(torn) }
        tickFor(torn)
    }

    internal fun letGoOfTear() {
        val torn = tear?.let { tornBy(it.pull, width) } ?: return
        finishTear(isDone = torn > 0.5f, SETTLE_MS)
    }

    private fun finishTear(isDone: Boolean, duration: Int) {
        val tear = tear ?: return
        scope.launch {
            starting?.join()
            tear.torn.animateTo(if (isDone) 1f else 0f, tween(duration)) { tickFor(value) }
            if (isDone) {
                tear.fallen.animateTo(1f, tween(FALL_MS, easing = FastOutLinearInEasing))
                onTorn(index())
            } else {
                this@PageTurner.tear = null
            }
        }
    }

    private fun tickFor(torn: Float) {
        val reached = (torn * TEAR_TICKS).toInt()
        if (reached > ticks) onTick()
        ticks = reached
    }

    /** The torn page is no longer in the diary, so the one below is now the open page. */
    internal fun forgetTear(openKey: Any) {
        if (tear?.fallen?.value == 1f && tear?.pageKey != openKey) tear = null
    }

    /** [step] is 1 for the next page and -1 for the previous one. */
    fun turnBy(step: Int) {
        if (turn != null || tear != null) return
        dragged = 0f
        val turn = start(isForward = step > 0)
        if (turn == null) {
            onTurned((index() + step).coerceIn(0, count() - 1))
            return
        }
        scope.launch {
            starting?.join()
            settle(turn, isDone = true, TURN_MS)
        }
    }

    private fun hasPage(isForward: Boolean) = if (isForward) index() < count() - 1 else index() > 0

    private fun start(isForward: Boolean): Turn? {
        if (!hasPage(isForward)) return null
        val sheet = if (isForward) index() else index() - 1
        // A page that was never drawn has no picture yet.
        val layer = layers[sheet]?.takeIf { it.size.width > 0 && it.size.height > 0 } ?: return null
        val new = Turn(isForward)
        turn = new
        starting = scope.launch {
            val picture = layer.toImageBitmap()
            new.turned.snapTo(draggedTo(new))
            new.picture = picture
        }
        return new
    }

    private fun draggedTo(turn: Turn) = (-dragged / width + if (turn.isForward) 0f else 1f).coerceIn(0f, 1f)

    private suspend fun settle(turn: Turn, isDone: Boolean, duration: Int) {
        turn.turned.animateTo(if (isDone == turn.isForward) 1f else 0f, tween(duration))
        if (isDone) onTurned(index() + if (turn.isForward) 1 else -1)
        this.turn = null
    }
}

private const val STRIPS = 14

/**
 * Paper that stays fixed at the spine. It is flat up to the fold, goes round a roll, and its blank back lies over
 * the part that is still flat. [turned] moves the fold from the right edge to beyond the spine.
 */
private fun DrawScope.drawBentPage(picture: ImageBitmap, turned: Float, paper: Color) {
    val sheet = size.width - PageEdges.toPx()
    val height = size.height
    val roll = ROLL.toPx() * sin(PI.toFloat() * (0.12f + 0.88f * turned).coerceAtMost(0.5f))
    val fold = sheet - turned * (sheet + 2 * roll)
    val beyondFold = sheet - fold
    val farthest = fold + if (beyondFold < roll * PI.toFloat() / 2) roll * sin(beyondFold / roll) else roll

    drawShade(farthest, farthest + SHADOW.toPx(), 0.30f)
    if (fold > 0) drawPart(picture, 0f, fold, 0f, fold)

    val rising = minOf(beyondFold, roll * PI.toFloat() / 2)
    repeat(STRIPS) { strip ->
        val from = rising * strip / STRIPS
        val to = rising * (strip + 1) / STRIPS
        val left = fold + roll * sin(from / roll)
        val right = fold + roll * sin(to / roll)
        drawPart(picture, fold + from, fold + to, left, right)
        drawRect(Color.Black.copy(alpha = 0.16f * strip / STRIPS), Offset(left, 0f), Size(right - left + 1, height))
    }

    val seenBack = beyondFold - roll * PI.toFloat() / 2
    if (seenBack <= 0) return
    val falling = minOf(seenBack, roll * PI.toFloat() / 2)
    val edge = fold + roll * cos(falling / roll) - (seenBack - falling)
    drawShade(edge, edge - SHADOW.toPx(), 0.22f)
    drawRect(paper, Offset(edge, 0f), Size(farthest - edge, height))
    // The back is darkest where it comes round, which makes it look bent without any shine.
    drawRect(
        Brush.horizontalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.20f)),
            startX = (fold - roll).coerceAtLeast(edge),
            endX = farthest,
        ),
        Offset(edge, 0f),
        Size(farthest - edge, height),
    )
}

/** Used in place of the bending page, see [canBendPages]. */
private fun DrawScope.drawSlidingPage(picture: ImageBitmap, turned: Float) {
    val sheet = size.width - PageEdges.toPx()
    val left = -turned * sheet
    drawPart(picture, 0f, sheet, left, left + sheet)
    if (turned > 0) drawShade(left + sheet, left + sheet + SHADOW.toPx() / 2, 0.25f)
}

/** Draws the columns [from] to [to] of the picture between [left] and [right]. */
private fun DrawScope.drawPart(picture: ImageBitmap, from: Float, to: Float, left: Float, right: Float) {
    val start = from.roundToInt().coerceIn(0, picture.width - 1)
    val end = ceil(to).toInt().coerceIn(start + 1, picture.width)
    val x = left.roundToInt()
    drawImage(
        picture,
        srcOffset = IntOffset(start, 0),
        srcSize = IntSize(end - start, picture.height),
        dstOffset = IntOffset(x, 0),
        dstSize = IntSize((ceil(right).toInt() - x).coerceAtLeast(1), size.height.roundToInt()),
    )
}

/** A soft shadow that is darkest at [from] and gone at [to]. */
private fun DrawScope.drawShade(from: Float, to: Float, alpha: Float) = drawRect(
    Brush.horizontalGradient(listOf(Color.Black.copy(alpha = alpha), Color.Transparent), startX = from, endX = to),
    Offset(minOf(from, to), 0f),
    Size(abs(to - from), size.height),
)
