package com.palnote.diary.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.palnote.diary.R

private val PageShape = RoundedCornerShape(topEnd = 12.dp)
/** The edges of the pages below, which stay in place when a page turns. */
val PageEdges = 8.dp
private val SpineWidth = 34.dp
private val SpineShade = Color(0xFF462D19)
private val Stitches = Color(0xFF8B7A72)

/**
 * A page of the diary, with the spine on the left and the edges of the pages below it on the right.
 * [header] and [footer] stay in place when a long page is scrolled. Each [scrollKey] starts at its top.
 * Without [scroll] the content scrolls by itself, such as a long list.
 */
@Composable
fun BookPage(
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    scrollKey: Any? = null,
    scroll: ScrollState? = rememberSaveable(scrollKey, saver = ScrollState.Saver) { ScrollState(0) },
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalDiaryColors.current
    Box(modifier) {
        for (edge in listOf(PageEdges, 4.dp)) {
            PageEdge(edge, colors.writingLine)
            PageEdge(edge - 1.dp, colors.paper)
        }
        Column(
            Modifier
                .padding(end = PageEdges)
                .fillMaxSize()
                .background(colors.paper, PageShape)
                .spine()
                .padding(start = SpineWidth, end = 14.dp),
        ) {
            header?.invoke()
            key(scrollKey) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(if (scroll == null) Modifier else Modifier.verticalScroll(scroll))
                        .padding(
                            top = if (header == null) 14.dp else 4.dp,
                            end = 4.dp,
                            bottom = if (scroll == null) 0.dp else 24.dp,
                        ),
                    content = content,
                )
            }
            footer?.invoke()
        }
    }
}

@Composable
private fun PageEdge(width: Dp, color: Color) =
    Box(Modifier.padding(end = PageEdges - width).fillMaxSize().background(color, PageShape))

private fun Modifier.spine() = drawWithCache {
    val width = SpineWidth.toPx()
    val shade = Brush.horizontalGradient(
        0f to SpineShade.copy(alpha = 0.26f),
        0.38f to SpineShade.copy(alpha = 0.09f),
        1f to Color.Transparent,
        endX = width,
    )
    val dashes = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
    val x = 6.dp.toPx()
    val gap = 22.dp.toPx()
    onDrawBehind {
        drawRect(shade, size = size.copy(width = width))
        drawLine(Stitches, Offset(x, gap), Offset(x, size.height - gap), 2.dp.toPx(), pathEffect = dashes, alpha = 0.55f)
    }
}

/** The height of one line of [text]. */
fun Density.lineGap(text: TextStyle): Dp = (text.fontSize.toPx() * text.lineHeight.value).toDp()

/** Faint lines to write on, as far apart as the lines of [text], so that they grow with the phone's text size. */
@Composable
fun Modifier.writingLines(text: TextStyle): Modifier {
    val color = LocalDiaryColors.current.writingLine
    return drawWithCache {
        val gap = lineGap(text).toPx()
        onDrawBehind {
            var y = gap
            while (y < size.height) {
                drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                y += gap
            }
        }
    }
}

/** The top of a page that was opened from another one. */
@Composable
fun PageHeading(onBack: () -> Unit, action: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconAction(R.drawable.ic_previous, stringResource(R.string.back), onBack)
        action()
    }

@Composable
fun PageTitle(text: String) =
    Text(
        text,
        Modifier.fillMaxWidth().padding(bottom = 12.dp).semantics { heading() },
        style = MaterialTheme.typography.headlineMedium,
    )
