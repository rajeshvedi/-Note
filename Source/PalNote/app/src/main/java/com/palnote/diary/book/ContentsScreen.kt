package com.palnote.diary.book

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.palnote.diary.R
import com.palnote.diary.data.PageRow
import com.palnote.diary.data.PageStore
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.SmallPhoto
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ButtonShape
import com.palnote.diary.ui.DateDialog
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.raised
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlinx.coroutines.launch

/** Every page in the order of the book. Rows can be moved. [onOpen] may get a message to show on the page. */
@Composable
fun ContentsScreen(
    pages: PageStore,
    reader: PhotoReader,
    onOpen: (pageId: String, message: String?) -> Unit,
    modifier: Modifier = Modifier,
    heading: (@Composable () -> Unit)? = null,
) {
    val rows by remember(pages) { pages.rows() }.collectAsState(null)
    val all = rows
    if (all.isNullOrEmpty()) {
        BookPage(modifier, header = heading) {
            PageTitle(stringResource(R.string.contents))
            if (all != null) Text(stringResource(R.string.contents_empty), style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    // During a drag this is ahead of the database.
    var shown by remember(all) { mutableStateOf(all) }
    fun save(pageId: String) {
        val at = shown.indexOfFirst { it.id == pageId }
        if (at == all.indexOfFirst { it.id == pageId }) return
        scope.launch { pages.move(pageId, after = shown.getOrNull(at - 1)?.id, before = shown.getOrNull(at + 1)?.id) }
    }
    val drag = rememberRowDrag(
        list,
        isRow = { it != TITLE },
        onPass = { held, other -> shown = shown.moved(shown.indexOfFirst { it.id == held }, shown.indexOfFirst { it.id == other }) },
        onDrop = { save(it as String) },
    )
    var isChoosingDate by rememberSaveable { mutableStateOf(false) }
    BookPage(modifier, header = heading, scroll = null) {
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = TITLE) {
                Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f)) { PageTitle(stringResource(R.string.contents)) }
                    DateSearch { isChoosingDate = true }
                }
            }
            itemsIndexed(shown, key = { _, row -> row.id }) { index, row ->
                val isHeld = drag.held == row.id
                ContentsRow(
                    row,
                    index + 1,
                    shown.size,
                    reader,
                    onMove = { to ->
                        shown = shown.moved(index, to)
                        save(row.id)
                    },
                    if (isHeld) {
                        Modifier.zIndex(1f).graphicsLayer { translationY = drag.away() }.rotate(-1f).raised().background(LocalDiaryColors.current.slip, ButtonShape)
                    } else {
                        Modifier.animateItem()
                    }.clickable(role = Role.Button) { onOpen(row.id, null) }.dragRow(drag, row.id),
                )
            }
        }
    }
    if (isChoosingDate) {
        val resources = LocalResources.current
        val locale = currentLocale()
        DateDialog(
            LocalDate.parse(all.maxOf { it.day }),
            onChange = { day ->
                val nearest = nearest(all, day)
                val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(day)
                val message = resources.getString(R.string.nearest_page, date).takeIf { nearest.day != day.toString() }
                onOpen(nearest.id, message)
            },
            onClose = { isChoosingDate = false },
        )
    }
}

private const val TITLE = "title"

private fun List<PageRow>.moved(from: Int, to: Int) = toMutableList().apply { add(to, removeAt(from)) }

/** The first page of [day], or else of the day that is closest to it. */
private fun nearest(rows: List<PageRow>, day: LocalDate) =
    rows.minBy { abs(ChronoUnit.DAYS.between(day, LocalDate.parse(it.day))) }

/** As high as the letters beside it. */
@Composable
private fun DateSearch(onClick: () -> Unit) {
    val letters = with(LocalDensity.current) { MaterialTheme.typography.headlineMedium.fontSize.toDp() }
    IconButton(onClick, Modifier.size(maxOf(48.dp, letters))) {
        Icon(painterResource(R.drawable.ic_search), stringResource(R.string.go_to_date), Modifier.size(letters), tint = LocalDiaryColors.current.primary)
    }
}

/** Photo, title, dots and page number, like a line in the contents of a book. TalkBack reads the date too. */
@Composable
private fun ContentsRow(row: PageRow, number: Int, count: Int, reader: PhotoReader, onMove: (to: Int) -> Unit, modifier: Modifier) {
    val colors = LocalDiaryColors.current
    val day = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(currentLocale()).format(LocalDate.parse(row.day))
    val spoken = "$day, " + stringResource(R.string.page_number, number, count)
    val moves = listOfNotNull(
        moveAction(stringResource(R.string.move_up)) { onMove(number - 2) }.takeIf { number > 1 },
        moveAction(stringResource(R.string.move_down)) { onMove(number) }.takeIf { number < count },
    )
    Row(
        modifier.fillMaxWidth().semantics { customActions = moves }.heightIn(min = 60.dp).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val photo = Modifier.size(48.dp).clip(RoundedCornerShape(4.dp))
        if (row.coverPath != null) {
            SmallPhoto(row.coverPath, reader, photo, row.coverCrop)
        } else {
            Box(photo.background(colors.slip), Alignment.Center) { Icon(painterResource(R.drawable.ic_text), null, Modifier.size(20.dp), tint = colors.quiet) }
        }
        var titleEnd by remember { mutableFloatStateOf(0f) }
        Text(
            row.title.ifBlank { row.firstWords.orEmpty().trim() }.ifBlank { day },
            Modifier.weight(1f).dots(colors.quiet) { titleEnd }.padding(end = 32.dp),
            color = colors.pen,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { titleEnd = it.getLineRight(0) },
            style = MaterialTheme.typography.headlineSmall,
        )
        Text("$number", Modifier.semantics { contentDescription = spoken }, color = colors.quiet, style = MaterialTheme.typography.labelLarge)
    }
}

private fun moveAction(label: String, onMove: () -> Unit) = CustomAccessibilityAction(label) {
    onMove()
    true
}

/** Leads from the end of the title, at [from], to the page number. */
private fun Modifier.dots(color: Color, from: () -> Float) = drawBehind {
    val y = size.height * 0.68f
    val gaps = PathEffect.dashPathEffect(floatArrayOf(0.1f, 6.dp.toPx()))
    drawLine(color, Offset(from() + 8.dp.toPx(), y), Offset(size.width, y), 1.6.dp.toPx(), StrokeCap.Round, gaps)
}
