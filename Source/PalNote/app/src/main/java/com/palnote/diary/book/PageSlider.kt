package com.palnote.diary.book

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageRef
import com.palnote.diary.data.PageStore
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.SmallPhoto
import com.palnote.diary.ui.ButtonShape
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.raised
import kotlin.math.roundToInt

private val Knob = 24.dp

/**
 * Goes to any page of the diary, from the first at the left to the last at the right. The number of the page is always
 * above the knob. While it is moved, that is the page it would open, and a card shows it. It opens when the finger is
 * lifted. TalkBack reads the page number, and has actions for the next and the previous page.
 *
 * It is not the Material slider, because the page around it would take the finger away from that one and turn.
 */
@Composable
fun PageSlider(index: Int, count: Int, card: @Composable (index: Int) -> Unit, onOpen: (index: Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDiaryColors.current
    val number = stringResource(R.string.page_number, index + 1, count)
    val turns = listOfNotNull(
        turnAction(stringResource(R.string.next_page), index + 1, onOpen).takeIf { index < count - 1 },
        turnAction(stringResource(R.string.previous_page), index - 1, onOpen).takeIf { index > 0 },
    )
    val open by rememberUpdatedState(onOpen)
    var held by remember(index, count) { mutableStateOf<Float?>(null) }
    val passed = held ?: (index / (count - 1f))
    Row(modifier, Arrangement.spacedBy(6.dp), Alignment.Bottom) {
        EndNumber(1)
        Column(Modifier.weight(1f), Arrangement.spacedBy((-8).dp)) {
            held?.let { Box(Modifier.above()) { card(pageAt(it, count)) } }
            PageNumber(pageAt(passed, count) + 1, Modifier.overKnob(passed))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .semantics {
                        stateDescription = number
                        customActions = turns
                        // One step is one page.
                        progressBarRangeInfo = ProgressBarRangeInfo(index.toFloat(), 0f..count - 1f, count - 2)
                        setProgress { wanted ->
                            val page = wanted.roundToInt().coerceIn(0, count - 1)
                            if (page != index) open(page)
                            page != index
                        }
                    }
                    .pointerInput(index, count) {
                        awaitEachGesture {
                            fun hold(at: Offset) {
                                held = ((at.x - Knob.toPx() / 2) / (size.width - Knob.toPx())).coerceIn(0f, 1f)
                            }
                            val down = awaitFirstDown()
                            down.consume()
                            hold(down.position)
                            val up = drag(down.id) {
                                hold(it.position)
                                it.consume()
                            }
                            val chosen = held?.let { pageAt(it, count) }
                            held = null
                            if (up && chosen != null && chosen != index) open(chosen)
                        }
                    },
                Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxWidth().height(6.dp).background(colors.darkShadow, CircleShape)) {
                    Box(Modifier.fillMaxWidth(passed).height(6.dp).background(colors.primary.copy(alpha = 0.55f), CircleShape))
                }
                Box(Modifier.align(BiasAlignment(2 * passed - 1, 0f)).size(Knob).raised(CircleShape), Alignment.Center) {
                    Box(Modifier.size(12.dp).background(colors.primary, CircleShape))
                }
            }
        }
        EndNumber(count)
    }
}

/** TalkBack leaves it out, because the slider itself says which page of how many is open. */
@Composable
private fun EndNumber(number: Int) =
    Text(
        "$number",
        Modifier.height(48.dp).wrapContentHeight().semantics { hideFromAccessibility() },
        color = LocalDiaryColors.current.quiet,
        style = MaterialTheme.typography.labelMedium,
    )

@Composable
private fun PageNumber(number: Int, modifier: Modifier) {
    val colors = LocalDiaryColors.current
    Text(
        "$number",
        modifier.background(colors.primary, CircleShape).padding(horizontal = 9.dp).widthIn(min = 8.dp).semantics { hideFromAccessibility() },
        color = colors.onPrimary,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** Centred over the knob, but never beyond the ends of the slider. */
private fun Modifier.overKnob(passed: Float) = layout { measurable, constraints ->
    val number = measurable.measure(constraints.copy(minWidth = 0))
    val middle = Knob.toPx() / 2 + passed * (constraints.maxWidth - Knob.toPx())
    layout(constraints.maxWidth, number.height) {
        number.place((middle - number.width / 2).roundToInt().coerceIn(0, constraints.maxWidth - number.width), 0)
    }
}

private fun pageAt(passed: Float, count: Int) = (passed * (count - 1)).roundToInt()

private fun turnAction(label: String, to: Int, onOpen: (Int) -> Unit) = CustomAccessibilityAction(label) {
    onOpen(to)
    true
}

/** Lies over what is above it and takes no place itself. */
private fun Modifier.above() = layout { measurable, constraints ->
    val card = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    layout(card.width, 0) { card.place(0, -card.height - 8.dp.roundToPx()) }
}

/** Page [ref] in short: its photo, title or first words, and date. */
@Composable
fun PageCard(ref: PageRef, pages: PageStore, reader: PhotoReader) {
    val colors = LocalDiaryColors.current
    val memory by produceState<Memory?>(null, ref) { value = pages.read(ref.id) }
    Row(
        Modifier.fillMaxWidth().raised().background(colors.slip, ButtonShape).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shown = memory
        shown?.photos?.firstOrNull()?.let { SmallPhoto(it.path, reader, Modifier.size(56.dp).clip(RoundedCornerShape(4.dp)), shown.crops[it.id]) }
        Column(Modifier.weight(1f).heightIn(min = 56.dp), Arrangement.Center) {
            Text(
                shown?.run { title.ifBlank { note } }.orEmpty(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            shown?.let { PageDate(it.day) }
        }
    }
}
